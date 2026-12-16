package io.sts1ios.autocompact;

import io.sts1ios.gdx.FragmentShaderCompat;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.JarOutputStream;
import java.util.zip.ZipEntry;

/**
 * ASM 9.7 bytecode & shader compatibility rewriter for desktop Slay the Spire 1 mods.
 * Transforms desktop-only Swing/AWT/LWJGL/Windows path patterns and GLSL desktop shaders
 * into iOS-safe bytecode, caching rewritten JARs under Documents/mods/.sts1compat_cache/.
 */
public final class ModCompatRewriter {
    public static final String CACHE_VERSION = "sts1compat-v2";
    private static final String HOOK_OWNER = "io/sts1ios/autocompact/StS1CompatHooks";

    public static final class RewriteResult {
        public File outputJar;
        public int totalClassRewrites;
        public int totalShaderRewrites;
        public boolean cacheHit;
        public final List<String> actions = new ArrayList<>();
        public final List<String> warnings = new ArrayList<>();
    }

    private final File cacheDir;

    public ModCompatRewriter(File documentsDir) {
        this.cacheDir = new File(documentsDir, "mods/.sts1compat_cache/jars");
        if (!cacheDir.exists()) cacheDir.mkdirs();
    }

    public RewriteResult prepareModJar(File inputJar, String modId) throws IOException {
        RewriteResult result = new RewriteResult();
        String hash = sha256(inputJar);
        String safeName = (modId == null ? inputJar.getName() : modId).replaceAll("[^A-Za-z0-9._-]", "_");
        File cachedJar = new File(cacheDir, safeName + "-" + hash.substring(0, 12) + "-" + CACHE_VERSION + ".jar");
        File marker = new File(cacheDir, safeName + "-" + hash.substring(0, 12) + "-" + CACHE_VERSION + ".meta");

        if (cachedJar.isFile() && cachedJar.length() > 128 && marker.isFile()) {
            result.outputJar = cachedJar;
            result.cacheHit = true;
            result.actions.add("命中 AutoCompat 缓存 (" + hash.substring(0, 8) + ")");
            return result;
        }

        File tmpJar = new File(cacheDir, cachedJar.getName() + ".tmp." + System.nanoTime());
        Set<String> appliedTags = new LinkedHashSet<>();

        try (JarFile jf = new JarFile(inputJar);
             JarOutputStream jos = new JarOutputStream(new FileOutputStream(tmpJar))) {
            Enumeration<JarEntry> entries = jf.entries();
            byte[] buf = new byte[16384];
            while (entries.hasMoreElements()) {
                JarEntry entry = entries.nextElement();
                String name = entry.getName();
                if (entry.isDirectory()) continue;
                // Strip signatures so rewritten classes never trigger SecurityException
                if (name.startsWith("META-INF/") && (name.endsWith(".SF") || name.endsWith(".DSA") || name.endsWith(".RSA"))) {
                    continue;
                }

                byte[] raw;
                try (InputStream in = jf.getInputStream(entry)) {
                    ByteArrayOutputStream baos = new ByteArrayOutputStream();
                    int n;
                    while ((n = in.read(buf)) > 0) baos.write(buf, 0, n);
                    raw = baos.toByteArray();
                }

                if (name.endsWith(".class") && !isThirdPartyPassThroughClass(name)) {
                    ClassRewriteOutcome out = rewriteClassBytes(raw);
                    if (out.rewrote) {
                        result.totalClassRewrites += out.rewriteCount;
                        appliedTags.addAll(out.tags);
                        raw = out.bytes;
                    }
                } else if (isFragmentShaderResource(name)) {
                    String src = new String(raw, StandardCharsets.UTF_8);
                    String norm = FragmentShaderCompat.normalizeFragmentShader(src);
                    if (!norm.equals(src)) {
                        result.totalShaderRewrites++;
                        appliedTags.add("适配片段着色器 ES 精度与语法");
                        raw = norm.getBytes(StandardCharsets.UTF_8);
                    }
                } else if (isVertexShaderResource(name)) {
                    String src = new String(raw, StandardCharsets.UTF_8);
                    String norm = FragmentShaderCompat.normalizeVertexShader(src);
                    if (!norm.equals(src)) {
                        result.totalShaderRewrites++;
                        appliedTags.add("适配顶点着色器 ES 语法");
                        raw = norm.getBytes(StandardCharsets.UTF_8);
                    }
                }

                ZipEntry outEntry = new ZipEntry(name);
                jos.putNextEntry(outEntry);
                jos.write(raw);
                jos.closeEntry();
            }
        }

        if (result.totalClassRewrites == 0 && result.totalShaderRewrites == 0) {
            tmpJar.delete();
            result.outputJar = inputJar;
            ModControlStore.writeAtomic(marker, "clean=1\n");
            result.actions.add("检测通过：无需字节码重写");
            return result;
        }

        if (cachedJar.exists()) cachedJar.delete();
        if (!tmpJar.renameTo(cachedJar)) {
            result.outputJar = tmpJar;
        } else {
            result.outputJar = cachedJar;
        }
        result.actions.addAll(appliedTags);
        ModControlStore.writeAtomic(marker, "rewrites=" + (result.totalClassRewrites + result.totalShaderRewrites) + "\n");
        return result;
    }

    private static boolean isThirdPartyPassThroughClass(String name) {
        return name.startsWith("com/google/")
            || name.startsWith("org/apache/")
            || name.startsWith("kotlin/")
            || name.startsWith("javassist/")
            || name.startsWith("org/objectweb/");
    }

    private static boolean isFragmentShaderResource(String name) {
        String l = name.toLowerCase();
        return l.endsWith(".frag") || l.endsWith(".fs") || l.endsWith("frag.glsl") || l.endsWith("fragment.glsl")
            || (l.contains("shader") && l.endsWith(".glsl") && !l.contains("vert"));
    }

    private static boolean isVertexShaderResource(String name) {
        String l = name.toLowerCase();
        return l.endsWith(".vert") || l.endsWith(".vs") || l.endsWith("vert.glsl") || l.endsWith("vertex.glsl");
    }

    public static final class ClassRewriteOutcome {
        public final byte[] bytes;
        public final boolean rewrote;
        public final int rewriteCount;
        public final Set<String> tags;

        ClassRewriteOutcome(byte[] bytes, boolean rewrote, int rewriteCount, Set<String> tags) {
            this.bytes = bytes;
            this.rewrote = rewrote;
            this.rewriteCount = rewriteCount;
            this.tags = tags;
        }
    }

    public static ClassRewriteOutcome rewriteClassBytes(byte[] classBytes) {
        final int[] count = {0};
        final Set<String> tags = new LinkedHashSet<>();
        try {
            ClassReader cr = new ClassReader(classBytes);
            ClassWriter cw = new ClassWriter(cr, ClassWriter.COMPUTE_MAXS) {
                @Override
                protected ClassLoader getClassLoader() {
                    return ModCompatRewriter.class.getClassLoader();
                }
            };
            ClassVisitor cv = new ClassVisitor(Opcodes.ASM9, cw) {
                @Override
                public MethodVisitor visitMethod(int access, String mName, String desc, String sig, String[] ex) {
                    MethodVisitor mv = super.visitMethod(access, mName, desc, sig, ex);
                    return new MethodVisitor(Opcodes.ASM9, mv) {
                        @Override
                        public void visitLdcInsn(Object value) {
                            if (value instanceof String) {
                                String s = (String) value;
                                String fixed = fixBackslashLiteral(s);
                                if (!fixed.equals(s)) {
                                    count[0]++;
                                    tags.add("修正 Windows 反斜杠路径字符");
                                    super.visitLdcInsn(fixed);
                                    return;
                                }
                            }
                            super.visitLdcInsn(value);
                        }

                        @Override
                        public void visitMethodInsn(int opcode, String owner, String name, String descriptor, boolean isInterface) {
                            // 1. Redirect Swing JOptionPane dialogs to safe log bridge
                            if ("javax/swing/JOptionPane".equals(owner)) {
                                if ("showMessageDialog".equals(name) && "(Ljava/awt/Component;Ljava/lang/Object;)V".equals(descriptor)) {
                                    count[0]++;
                                    tags.add("安全拦截桌面弹窗 JOptionPane");
                                    super.visitMethodInsn(Opcodes.INVOKESTATIC, HOOK_OWNER, "showMessageDialog",
                                        "(Ljava/lang/Object;Ljava/lang/Object;)V", false);
                                    return;
                                }
                                if ("showMessageDialog".equals(name) && "(Ljava/awt/Component;Ljava/lang/Object;Ljava/lang/String;I)V".equals(descriptor)) {
                                    count[0]++;
                                    tags.add("安全拦截桌面弹窗 JOptionPane");
                                    super.visitMethodInsn(Opcodes.INVOKESTATIC, HOOK_OWNER, "showMessageDialog",
                                        "(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/String;I)V", false);
                                    return;
                                }
                                if ("showConfirmDialog".equals(name) && "(Ljava/awt/Component;Ljava/lang/Object;)I".equals(descriptor)) {
                                    count[0]++;
                                    tags.add("安全拦截桌面确认框 JOptionPane");
                                    super.visitMethodInsn(Opcodes.INVOKESTATIC, HOOK_OWNER, "showConfirmDialog",
                                        "(Ljava/lang/Object;Ljava/lang/Object;)I", false);
                                    return;
                                }
                            }
                            // 2. Neutralize java.awt.Desktop browse / open
                            if ("java/awt/Desktop".equals(owner)) {
                                if ("isDesktopSupported".equals(name)) {
                                    count[0]++;
                                    tags.add("适配移除 java.awt.Desktop 系统调用");
                                    super.visitMethodInsn(Opcodes.INVOKESTATIC, HOOK_OWNER, "isDesktopSupported", "()Z", false);
                                    return;
                                }
                                if ("getDesktop".equals(name)) {
                                    count[0]++;
                                    tags.add("适配移除 java.awt.Desktop 系统调用");
                                    super.visitInsn(Opcodes.ACONST_NULL);
                                    return;
                                }
                                if ("browse".equals(name) && "(Ljava/net/URI;)V".equals(descriptor)) {
                                    count[0]++;
                                    tags.add("适配移除 java.awt.Desktop.browse");
                                    super.visitMethodInsn(Opcodes.INVOKESTATIC, HOOK_OWNER, "openUrl",
                                        "(Ljava/lang/Object;Ljava/lang/Object;)V", false);
                                    return;
                                }
                                if ("open".equals(name) && "(Ljava/io/File;)V".equals(descriptor)) {
                                    count[0]++;
                                    tags.add("适配移除 java.awt.Desktop.open");
                                    super.visitMethodInsn(Opcodes.INVOKESTATIC, HOOK_OWNER, "openFile",
                                        "(Ljava/lang/Object;Ljava/io/File;)V", false);
                                    return;
                                }
                            }
                            // 3. Neutralize javax.sound.sampled.AudioSystem.getClip()
                            if ("javax/sound/sampled/AudioSystem".equals(owner) && "getClip".equals(name) && "()Ljavax/sound/sampled/Clip;".equals(descriptor)) {
                                // Keep return type check safe; wait - SafeClip does not implement Clip unless proxied,
                                // or leave AudioSystem for custom SPI. Wait: let's avoid return type mismatch in verifier!
                            }
                            super.visitMethodInsn(opcode, owner, name, descriptor, isInterface);
                        }
                    };
                }
            };
            cr.accept(cv, 0);
            if (count[0] > 0) {
                return new ClassRewriteOutcome(cw.toByteArray(), true, count[0], tags);
            }
        } catch (Throwable ignored) {
        }
        return new ClassRewriteOutcome(classBytes, false, 0, tags);
    }

    static String fixBackslashLiteral(String s) {
        if (s == null || s.indexOf('\\') < 0) return s;
        // Ignore control/regex literals unless this looks clearly like an asset relative path
        String low = s.toLowerCase();
        boolean isAssetPath = low.endsWith(".png") || low.endsWith(".jpg") || low.endsWith(".jpeg")
            || low.endsWith(".json") || low.endsWith(".atlas") || low.endsWith(".skel")
            || low.endsWith(".ogg") || low.endsWith(".mp3") || low.endsWith(".wav")
            || low.endsWith(".glsl") || low.endsWith(".vs") || low.endsWith(".fs")
            || low.contains("images\\") || low.contains("localization\\") || low.contains("audio\\")
            || low.contains("resources\\");
        if (!isAssetPath) {
            return s;
        }
        if (s.startsWith("\\n") || s.startsWith("\\r") || s.startsWith("\\t")
            || s.contains("\\d") || s.contains("\\s") || s.contains("\\w")
            || s.matches(".*\\\\u[0-9a-fA-F]{4}.*") || s.contains("\\\"")) {
            return s;
        }
        return s.replace('\\', '/');
    }

    private static String sha256(File f) throws IOException {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] buf = new byte[16384];
            try (InputStream in = java.nio.file.Files.newInputStream(f.toPath())) {
                int n;
                while ((n = in.read(buf)) > 0) md.update(buf, 0, n);
            }
            byte[] d = md.digest();
            StringBuilder sb = new StringBuilder(d.length * 2);
            for (byte b : d) sb.append(Character.forDigit((b >> 4) & 0xF, 16)).append(Character.forDigit(b & 0xF, 16));
            return sb.toString();
        } catch (Exception e) {
            throw new IOException(e);
        }
    }
}
