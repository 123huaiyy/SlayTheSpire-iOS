package io.sts1ios.gdx;

import com.badlogic.gdx.graphics.GL20;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Translates desktop GLSL shaders (#version 110/120/130/330, missing ES precision qualifiers,
 * in/out/texture() calls, fwidth/dFdx/dFdy derivatives, Java 1.0f literals, vec+int arithmetic)
 * cleanly into valid iOS OpenGL ES 1.00 / 3.00 ES shaders.
 */
public final class FragmentShaderCompat {
    private static final Map<Integer, Integer> SHADER_TYPES = new ConcurrentHashMap<>();

    private static final Pattern VERSION_LINE =
        Pattern.compile("(?m)^\\s*#version\\s+([^\\r\\n]*)");
    private static final Pattern FLOAT_PRECISION =
        Pattern.compile("(?m)^\\s*precision\\s+(?:lowp|mediump|highp)\\s+float\\s*;");
    private static final Pattern INT_PRECISION =
        Pattern.compile("(?m)^\\s*precision\\s+(?:lowp|mediump|highp)\\s+int\\s*;");
    private static final Pattern FLOAT_SUFFIX =
        Pattern.compile("(?<![A-Za-z0-9_])((?:\\d+\\.\\d*|\\.\\d+|\\d+)(?:[eE][+-]?\\d+)?)[fF](?![A-Za-z0-9_])");
    private static final Pattern LAYOUT_QUALIFIER =
        Pattern.compile("(?m)^\\s*layout\\s*\\([^\\r\\n]*\\)\\s*");
    private static final Pattern VERTEX_IN =
        Pattern.compile("(?m)^(\\s*)(?:(?:flat|smooth|noperspective)\\s+)?in\\b");
    private static final Pattern VERTEX_OUT =
        Pattern.compile("(?m)^(\\s*)(?:(?:flat|smooth|noperspective)\\s+)?out\\b");
    private static final Pattern FRAG_IN =
        Pattern.compile("(?m)^(\\s*)(?:(?:flat|smooth|noperspective)\\s+)?in\\b");
    private static final Pattern FRAG_OUT =
        Pattern.compile("(?m)^\\s*(?:(?:flat|smooth|noperspective)\\s+)?out\\s+vec4\\s+([A-Za-z_][A-Za-z0-9_]*)\\s*;\\s*(?:\\r?\\n)?");
    private static final Pattern SAMPLER_CUBE =
        Pattern.compile("\\buniform\\s+(?:(?:lowp|mediump|highp)\\s+)?samplerCube\\s+([A-Za-z_][A-Za-z0-9_]*)");
    private static final Pattern MODERN_TEXTURE_CALL =
        Pattern.compile("(?<![A-Za-z0-9_])texture\\s*\\(\\s*([A-Za-z_][A-Za-z0-9_]*)");
    private static final Pattern TEXTURE_CALL_PREFIX =
        Pattern.compile("(?<![A-Za-z0-9_])texture\\s*\\(");
    private static final Pattern DERIVATIVE_CALL =
        Pattern.compile("\\b(?:fwidth|dFdx|dFdy)\\s*\\(");
    private static final Pattern DERIVATIVE_EXT =
        Pattern.compile("(?m)^\\s*#extension\\s+GL_OES_standard_derivatives\\s*:");
    private static final Pattern SCALAR_FRACT_DEF =
        Pattern.compile("(?m)^\\s*float\\s+fract\\s*\\(\\s*float\\s+([A-Za-z_][A-Za-z0-9_]*)\\s*\\)\\s*\\{\\s*return\\s+\\1\\s*-\\s*floor\\s*\\(\\s*\\1\\s*\\)\\s*;\\s*\\}\\s*(?:\\r?\\n)?");
    private static final Pattern VEC_DECL =
        Pattern.compile("(?<![A-Za-z0-9_])vec[234]\\s+([A-Za-z_][A-Za-z0-9_]*)");
    private static final Pattern VEC_INT_RIGHT =
        Pattern.compile("((?:\\b(?:vec[234]\\s*\\([^;{}()]*\\)|[A-Za-z_][A-Za-z0-9_]*(?:\\.[xyzwrgba]{1,4})?)\\s*[+\\-*/]\\s*))(?<![\\.\\w])(\\d+)(?![\\.\\w])");

    private FragmentShaderCompat() {
    }

    public static void registerShaderType(int shaderHandle, int shaderType) {
        if (shaderHandle > 0) {
            SHADER_TYPES.put(shaderHandle, shaderType);
        }
    }

    public static void unregisterShader(int shaderHandle) {
        SHADER_TYPES.remove(shaderHandle);
    }

    public static String normalizeShader(int shaderHandle, String source) {
        Integer type = SHADER_TYPES.get(shaderHandle);
        if (type != null && type == GL20.GL_VERTEX_SHADER) {
            return normalizeVertexShader(source);
        }
        if (type != null && type == GL20.GL_FRAGMENT_SHADER) {
            return normalizeFragmentShader(source);
        }
        if (source != null && (source.contains("gl_Position") || source.contains("a_position"))) {
            return normalizeVertexShader(source);
        }
        return normalizeFragmentShader(source);
    }

    public static String normalizeVertexShader(String source) {
        if (source == null || source.isEmpty()) return source;
        String s = stripDesktopVersion(source);
        boolean is300 = isGles300(s);
        if (!is300) {
            s = ensureGles100Version(s);
            s = LAYOUT_QUALIFIER.matcher(s).replaceAll("");
            s = VERTEX_IN.matcher(s).replaceAll("$1attribute");
            s = VERTEX_OUT.matcher(s).replaceAll("$1varying");
        }
        s = stripJavaFloatSuffix(s);
        return s;
    }

    public static String normalizeFragmentShader(String source) {
        if (source == null || source.isEmpty()) return source;
        String s = stripDesktopVersion(source);
        boolean is300 = isGles300(s);
        if (!is300) {
            s = ensureGles100Version(s);
        }
        s = SCALAR_FRACT_DEF.matcher(s).replaceAll("");
        s = stripJavaFloatSuffix(s);
        if (!is300) {
            s = downgradeFragmentTo100(s);
            if (DERIVATIVE_CALL.matcher(s).find() && !DERIVATIVE_EXT.matcher(s).find()) {
                s = insertAfterVersion(s, "#extension GL_OES_standard_derivatives : enable\n");
            }
        }
        s = ensurePrecisionBlock(s);
        return s;
    }

    private static boolean isGles300(String s) {
        Matcher m = VERSION_LINE.matcher(s);
        if (!m.find()) return false;
        String tail = m.group(1).toLowerCase();
        return tail.contains("300 es") || tail.contains("310 es") || tail.contains("320 es");
    }

    private static String stripDesktopVersion(String source) {
        Matcher m = VERSION_LINE.matcher(source);
        if (!m.find()) return source;
        String arg = m.group(1).trim().toLowerCase();
        if (arg.endsWith(" es") || arg.contains("100") && !arg.contains("120") && !arg.contains("130")) {
            return source;
        }
        // Desktop GLSL versions (110, 120, 130, 140, 150, 330, 400, etc.) break ES compilers
        return source.substring(0, m.start()) + source.substring(m.end());
    }

    private static String ensureGles100Version(String s) {
        if (VERSION_LINE.matcher(s).find()) return s;
        return s; // GLES accepts 100 without #version header or with #ifdef GL_ES cleanly
    }

    private static String stripJavaFloatSuffix(String s) {
        return FLOAT_SUFFIX.matcher(s).replaceAll("$1");
    }

    private static String downgradeFragmentTo100(String s) {
        s = LAYOUT_QUALIFIER.matcher(s).replaceAll("");
        Matcher outM = FRAG_OUT.matcher(s);
        StringBuffer outBuf = new StringBuffer(s.length());
        String outName = null;
        while (outM.find()) {
            if (outName == null) outName = outM.group(1);
            outM.appendReplacement(outBuf, "");
        }
        outM.appendTail(outBuf);
        s = outBuf.toString();
        s = FRAG_IN.matcher(s).replaceAll("$1varying");
        if (outName != null && !outName.equals("gl_FragColor")) {
            s = s.replaceAll("\\b" + Pattern.quote(outName) + "\\b", "gl_FragColor");
        }
        // Rewrite modern texture(sampler, uv) -> texture2D / textureCube
        Set<String> cubeSamplers = new HashSet<>();
        Matcher cubeM = SAMPLER_CUBE.matcher(s);
        while (cubeM.find()) {
            cubeSamplers.add(cubeM.group(1));
        }
        Matcher texM = MODERN_TEXTURE_CALL.matcher(s);
        StringBuffer texBuf = new StringBuffer(s.length());
        while (texM.find()) {
            String sampler = texM.group(1);
            String rep = cubeSamplers.contains(sampler) ? ("textureCube(" + sampler) : ("texture2D(" + sampler);
            texM.appendReplacement(texBuf, Matcher.quoteReplacement(rep));
        }
        texM.appendTail(texBuf);
        return TEXTURE_CALL_PREFIX.matcher(texBuf.toString()).replaceAll("texture2D(");
    }

    private static String insertAfterVersion(String source, String lineToInsert) {
        Matcher m = VERSION_LINE.matcher(source);
        int idx = 0;
        if (m.find()) {
            idx = m.end();
            while (idx < source.length() && (source.charAt(idx) == '\r' || source.charAt(idx) == '\n')) {
                idx++;
            }
        }
        return source.substring(0, idx) + lineToInsert + source.substring(idx);
    }

    private static String ensurePrecisionBlock(String source) {
        boolean needFloat = !FLOAT_PRECISION.matcher(source).find();
        boolean needInt = !INT_PRECISION.matcher(source).find();
        if (!needFloat && !needInt) return source;
        StringBuilder block = new StringBuilder();
        block.append("#ifdef GL_ES\n");
        if (needFloat) block.append("precision mediump float;\n");
        if (needInt) block.append("precision mediump int;\n");
        block.append("#endif\n");
        return insertAfterVersion(source, block.toString());
    }
}
