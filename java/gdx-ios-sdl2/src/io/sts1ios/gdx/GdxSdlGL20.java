package io.sts1ios.gdx;

import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.utils.BufferUtils;
import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.CharBuffer;
import java.nio.DoubleBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.LongBuffer;
import java.nio.ShortBuffer;

public class GdxSdlGL20 implements GL20 {
    private static final int DEFAULT_SCRATCH_BYTES = 64 * 1024;
    private final boolean useUnsafeBufferUtils;
    private ByteBuffer scratchBuf;
    private ByteBuffer scratchBuf2;

    public GdxSdlGL20() {
        this(true);
    }

    /** Host-JVM test constructor that avoids native BufferUtils JNI calls. */
    public static GdxSdlGL20 createForHostTest() {
        return new GdxSdlGL20(false);
    }

    private GdxSdlGL20(boolean useUnsafeBufferUtils) {
        this.useUnsafeBufferUtils = useUnsafeBufferUtils;
        this.scratchBuf = allocDirect(DEFAULT_SCRATCH_BYTES);
    }

    public static final class DirectSlice {
        public final Buffer direct;
        public final int byteOffset;
        DirectSlice(Buffer direct, int byteOffset) {
            this.direct = direct;
            this.byteOffset = byteOffset;
        }
    }

    private ByteBuffer allocDirect(int bytes) {
        if (useUnsafeBufferUtils) {
            return BufferUtils.newUnsafeByteBuffer(bytes);
        }
        return ByteBuffer.allocateDirect(bytes).order(ByteOrder.nativeOrder());
    }

    private void freeDirect(ByteBuffer buf) {
        if (buf != null && useUnsafeBufferUtils) {
            BufferUtils.disposeUnsafeByteBuffer(buf);
        }
    }

    private ByteBuffer ensureScratch(int minBytes, boolean secondary) {
        ByteBuffer cur = secondary ? scratchBuf2 : scratchBuf;
        int capNeeded = Math.max(minBytes, DEFAULT_SCRATCH_BYTES);
        if (cur == null || cur.capacity() < minBytes) {
            ByteBuffer next = allocDirect(capNeeded);
            freeDirect(cur);
            cur = next;
            if (secondary) {
                scratchBuf2 = cur;
            } else {
                scratchBuf = cur;
            }
        }
        if (cur.order() != ByteOrder.nativeOrder()) {
            cur.order(ByteOrder.nativeOrder());
        }
        cur.clear();
        return cur;
    }

    private DirectSlice toDirect(Buffer buf) {
        return toDirect(buf, false);
    }

    private DirectSlice toDirect(Buffer buf, boolean secondary) {
        if (buf == null) return new DirectSlice(null, 0);
        int elemShift = elementShift(buf);
        int byteOff = buf.position() << elemShift;
        if (buf.isDirect()) {
            return new DirectSlice(buf, byteOff);
        }
        int remainingBytes = buf.remaining() << elemShift;
        if (remainingBytes <= 0) {
            ByteBuffer dst = ensureScratch(0, secondary);
            dst.position(0).limit(0);
            return new DirectSlice(dst, 0);
        }
        // BufferUtils.copy(Buffer, Buffer, int) calls GetDirectBufferAddress on src and segfaults
        // on non-direct heap buffers (e.g. FloatBuffer.wrap). Copy in Java via duplicate/array instead.
        ByteBuffer dst = ensureScratch(remainingBytes, secondary);
        copyNonDirectToDirect(buf, dst);
        dst.position(0).limit(remainingBytes);
        return new DirectSlice(dst, 0);
    }

    private DirectSlice floatArrayToDirect(float[] v, int off, int count) {
        if (v == null) return new DirectSlice(null, 0);
        if (count <= 0) {
            ByteBuffer dst = ensureScratch(0, false);
            dst.position(0).limit(0);
            return new DirectSlice(dst, 0);
        }
        int bytes = count << 2;
        ByteBuffer dst = ensureScratch(bytes, false);
        dst.asFloatBuffer().put(v, off, count);
        dst.position(0).limit(bytes);
        return new DirectSlice(dst, 0);
    }

    private DirectSlice intArrayToDirect(int[] v, int off, int count) {
        if (v == null) return new DirectSlice(null, 0);
        if (count <= 0) {
            ByteBuffer dst = ensureScratch(0, false);
            dst.position(0).limit(0);
            return new DirectSlice(dst, 0);
        }
        int bytes = count << 2;
        ByteBuffer dst = ensureScratch(bytes, false);
        dst.asIntBuffer().put(v, off, count);
        dst.position(0).limit(bytes);
        return new DirectSlice(dst, 0);
    }

    static void copyNonDirectToDirect(Buffer src, ByteBuffer dst) {
        if (dst.order() != ByteOrder.nativeOrder()) {
            dst.order(ByteOrder.nativeOrder());
        }
        dst.clear();
        if (src instanceof ByteBuffer) {
            ByteBuffer bs = (ByteBuffer) src;
            if (bs.hasArray()) {
                dst.put(bs.array(), bs.arrayOffset() + bs.position(), bs.remaining());
            } else {
                dst.put(bs.duplicate());
            }
        } else if (src instanceof FloatBuffer) {
            FloatBuffer fs = (FloatBuffer) src;
            if (fs.hasArray()) {
                dst.asFloatBuffer().put(fs.array(), fs.arrayOffset() + fs.position(), fs.remaining());
            } else {
                dst.asFloatBuffer().put(fs.duplicate());
            }
        } else if (src instanceof IntBuffer) {
            IntBuffer is = (IntBuffer) src;
            if (is.hasArray()) {
                dst.asIntBuffer().put(is.array(), is.arrayOffset() + is.position(), is.remaining());
            } else {
                dst.asIntBuffer().put(is.duplicate());
            }
        } else if (src instanceof ShortBuffer) {
            ShortBuffer ss = (ShortBuffer) src;
            if (ss.hasArray()) {
                dst.asShortBuffer().put(ss.array(), ss.arrayOffset() + ss.position(), ss.remaining());
            } else {
                dst.asShortBuffer().put(ss.duplicate());
            }
        } else if (src instanceof DoubleBuffer) {
            DoubleBuffer ds = (DoubleBuffer) src;
            if (ds.hasArray()) {
                dst.asDoubleBuffer().put(ds.array(), ds.arrayOffset() + ds.position(), ds.remaining());
            } else {
                dst.asDoubleBuffer().put(ds.duplicate());
            }
        } else if (src instanceof LongBuffer) {
            LongBuffer ls = (LongBuffer) src;
            if (ls.hasArray()) {
                dst.asLongBuffer().put(ls.array(), ls.arrayOffset() + ls.position(), ls.remaining());
            } else {
                dst.asLongBuffer().put(ls.duplicate());
            }
        } else if (src instanceof CharBuffer) {
            CharBuffer cs = (CharBuffer) src;
            if (cs.hasArray()) {
                dst.asCharBuffer().put(cs.array(), cs.arrayOffset() + cs.position(), cs.remaining());
            } else {
                dst.asCharBuffer().put(cs.duplicate());
            }
        } else {
            throw new IllegalArgumentException("Unsupported non-direct Buffer type: " + src.getClass().getName());
        }
    }

    private static int elementShift(Buffer b) {
        if (b instanceof ByteBuffer) return 0;
        if (b instanceof ShortBuffer || b instanceof CharBuffer) return 1;
        if (b instanceof IntBuffer || b instanceof FloatBuffer) return 2;
        if (b instanceof LongBuffer || b instanceof DoubleBuffer) return 3;
        return 0;
    }

    static void copyBackIfNonDirect(Buffer dst, Buffer srcDirect) {
        if (dst == null || dst.isDirect() || srcDirect == null) return;
        int pos = dst.position();
        srcDirect.rewind();
        if (!(srcDirect instanceof ByteBuffer)) return;
        ByteBuffer sb = (ByteBuffer) srcDirect;
        if (sb.order() != ByteOrder.nativeOrder()) {
            sb.order(ByteOrder.nativeOrder());
        }
        if (dst instanceof IntBuffer) {
            IntBuffer ib = sb.asIntBuffer();
            int n = Math.min(dst.remaining(), ib.remaining());
            for (int i = 0; i < n; i++) ((IntBuffer) dst).put(pos + i, ib.get(i));
        } else if (dst instanceof FloatBuffer) {
            FloatBuffer fb = sb.asFloatBuffer();
            int n = Math.min(dst.remaining(), fb.remaining());
            for (int i = 0; i < n; i++) ((FloatBuffer) dst).put(pos + i, fb.get(i));
        } else if (dst instanceof ShortBuffer) {
            ShortBuffer shb = sb.asShortBuffer();
            int n = Math.min(dst.remaining(), shb.remaining());
            for (int i = 0; i < n; i++) ((ShortBuffer) dst).put(pos + i, shb.get(i));
        } else if (dst instanceof ByteBuffer) {
            int n = Math.min(dst.remaining(), sb.remaining());
            for (int i = 0; i < n; i++) ((ByteBuffer) dst).put(pos + i, sb.get(i));
        }
    }

    public DirectSlice toDirectSliceForTest(Buffer buf, boolean secondary) {
        return toDirect(buf, secondary);
    }

    public DirectSlice floatArrayToDirectForTest(float[] v, int off, int count) {
        return floatArrayToDirect(v, off, count);
    }

    public DirectSlice intArrayToDirectForTest(int[] v, int off, int count) {
        return intArrayToDirect(v, off, count);
    }

    public static void copyBackForTest(Buffer dst, Buffer srcDirect) {
        copyBackIfNonDirect(dst, srcDirect);
    }

    // ---- LibGDX GL20 Interface ----

    @Override public void glActiveTexture(int texture) { GdxSdlGL20Native.glActiveTexture(texture); }
    @Override public void glBindTexture(int target, int texture) { GdxSdlGL20Native.glBindTexture(target, texture); }
    @Override public void glBlendFunc(int sfactor, int dfactor) { GdxSdlGL20Native.glBlendFunc(sfactor, dfactor); }
    @Override public void glClear(int mask) { GdxSdlGL20Native.glClear(mask); }
    @Override public void glClearColor(float red, float green, float blue, float alpha) { GdxSdlGL20Native.glClearColor(red, green, blue, alpha); }
    @Override public void glClearDepthf(float depth) { GdxSdlGL20Native.glClearDepthf(depth); }
    @Override public void glClearStencil(int s) { GdxSdlGL20Native.glClearStencil(s); }
    @Override public void glColorMask(boolean r, boolean g, boolean b, boolean a) { GdxSdlGL20Native.glColorMask(r, g, b, a); }
    @Override public void glCompressedTexImage2D(int target, int level, int ifmt, int w, int h, int b, int size, Buffer data) {
        DirectSlice s = toDirect(data);
        GdxSdlGL20Native.glCompressedTexImage2D(target, level, ifmt, w, h, b, size, s.direct, s.byteOffset);
    }
    @Override public void glCompressedTexSubImage2D(int t, int l, int xo, int yo, int w, int h, int fmt, int size, Buffer data) {
        DirectSlice s = toDirect(data);
        GdxSdlGL20Native.glCompressedTexSubImage2D(t, l, xo, yo, w, h, fmt, size, s.direct, s.byteOffset);
    }
    @Override public void glCopyTexImage2D(int t, int l, int ifmt, int x, int y, int w, int h, int b) { GdxSdlGL20Native.glCopyTexImage2D(t, l, ifmt, x, y, w, h, b); }
    @Override public void glCopyTexSubImage2D(int t, int l, int xo, int yo, int x, int y, int w, int h) { GdxSdlGL20Native.glCopyTexSubImage2D(t, l, xo, yo, x, y, w, h); }
    @Override public void glCullFace(int mode) { GdxSdlGL20Native.glCullFace(mode); }
    @Override public void glDeleteTextures(int n, IntBuffer textures) {
        DirectSlice s = toDirect(textures);
        GdxSdlGL20Native.glDeleteTextures(n, s.direct, s.byteOffset);
    }
    @Override public void glDeleteTexture(int texture) { GdxSdlGL20Native.glDeleteTexture(texture); }
    @Override public void glDepthFunc(int func) { GdxSdlGL20Native.glDepthFunc(func); }
    @Override public void glDepthMask(boolean flag) { GdxSdlGL20Native.glDepthMask(flag); }
    @Override public void glDepthRangef(float zNear, float zFar) { GdxSdlGL20Native.glDepthRangef(zNear, zFar); }
    @Override public void glDisable(int cap) { GdxSdlGL20Native.glDisable(cap); }
    @Override public void glDrawArrays(int mode, int first, int count) { GdxSdlGL20Native.glDrawArrays(mode, first, count); }
    @Override public void glDrawElements(int mode, int count, int type, Buffer indices) {
        DirectSlice s = toDirect(indices);
        GdxSdlGL20Native.glDrawElementsBuf(mode, count, type, s.direct, s.byteOffset);
    }
    @Override public void glDrawElements(int mode, int count, int type, int indices) { GdxSdlGL20Native.glDrawElementsOff(mode, count, type, indices); }
    @Override public void glEnable(int cap) { GdxSdlGL20Native.glEnable(cap); }
    @Override public void glFinish() { GdxSdlGL20Native.glFinish(); }
    @Override public void glFlush() { GdxSdlGL20Native.glFlush(); }
    @Override public void glFrontFace(int mode) { GdxSdlGL20Native.glFrontFace(mode); }
    @Override public void glGenTextures(int n, IntBuffer textures) {
        DirectSlice s = toDirect(textures);
        GdxSdlGL20Native.glGenTextures(n, s.direct, s.byteOffset);
        copyBackIfNonDirect(textures, s.direct);
    }
    @Override public int glGenTexture() { return GdxSdlGL20Native.glGenTexture(); }
    @Override public int glGetError() { return GdxSdlGL20Native.glGetError(); }
    @Override public void glGetIntegerv(int pname, IntBuffer params) {
        DirectSlice s = toDirect(params);
        GdxSdlGL20Native.glGetIntegerv(pname, s.direct, s.byteOffset);
        copyBackIfNonDirect(params, s.direct);
    }
    @Override public String glGetString(int name) { return GdxSdlGL20Native.glGetString(name); }
    @Override public void glHint(int target, int mode) { GdxSdlGL20Native.glHint(target, mode); }
    @Override public void glLineWidth(float width) { GdxSdlGL20Native.glLineWidth(width); }
    @Override public void glPixelStorei(int pname, int param) { GdxSdlGL20Native.glPixelStorei(pname, param); }
    @Override public void glPolygonOffset(float factor, float units) { GdxSdlGL20Native.glPolygonOffset(factor, units); }
    @Override public void glReadPixels(int x, int y, int w, int h, int fmt, int type, Buffer pixels) {
        DirectSlice s = toDirect(pixels);
        GdxSdlGL20Native.glReadPixels(x, y, w, h, fmt, type, s.direct, s.byteOffset);
        copyBackIfNonDirect(pixels, s.direct);
    }
    @Override public void glScissor(int x, int y, int width, int height) { GdxSdlGL20Native.glScissor(x, y, width, height); }
    @Override public void glStencilFunc(int func, int ref, int mask) { GdxSdlGL20Native.glStencilFunc(func, ref, mask); }
    @Override public void glStencilMask(int mask) { GdxSdlGL20Native.glStencilMask(mask); }
    @Override public void glStencilOp(int fail, int zfail, int zpass) { GdxSdlGL20Native.glStencilOp(fail, zfail, zpass); }
    @Override public void glTexImage2D(int t, int l, int ifmt, int w, int h, int b, int fmt, int type, Buffer pixels) {
        DirectSlice s = toDirect(pixels);
        GdxSdlGL20Native.glTexImage2D(t, l, ifmt, w, h, b, fmt, type, s.direct, s.byteOffset);
    }
    @Override public void glTexParameterf(int t, int pn, float param) { GdxSdlGL20Native.glTexParameterf(t, pn, param); }
    @Override public void glTexSubImage2D(int t, int l, int xo, int yo, int w, int h, int fmt, int type, Buffer pixels) {
        DirectSlice s = toDirect(pixels);
        GdxSdlGL20Native.glTexSubImage2D(t, l, xo, yo, w, h, fmt, type, s.direct, s.byteOffset);
    }
    @Override public void glViewport(int x, int y, int width, int height) { GdxSdlGL20Native.glViewport(x, y, width, height); }

    @Override public void glAttachShader(int p, int s) { GdxSdlGL20Native.glAttachShader(p, s); }
    @Override public void glBindAttribLocation(int p, int idx, String name) { GdxSdlGL20Native.glBindAttribLocation(p, idx, name); }
    @Override public void glBindBuffer(int target, int buffer) { GdxSdlGL20Native.glBindBuffer(target, buffer); }
    @Override public void glBindFramebuffer(int target, int fb) { GdxSdlGL20Native.glBindFramebuffer(target, fb); }
    @Override public void glBindRenderbuffer(int target, int rb) { GdxSdlGL20Native.glBindRenderbuffer(target, rb); }
    @Override public void glBlendColor(float r, float g, float b, float a) { GdxSdlGL20Native.glBlendColor(r, g, b, a); }
    @Override public void glBlendEquation(int mode) { GdxSdlGL20Native.glBlendEquation(mode); }
    @Override public void glBlendEquationSeparate(int modeRGB, int modeAlpha) { GdxSdlGL20Native.glBlendEquationSeparate(modeRGB, modeAlpha); }
    @Override public void glBlendFuncSeparate(int sr, int dr, int sa, int da) { GdxSdlGL20Native.glBlendFuncSeparate(sr, dr, sa, da); }
    @Override public void glBufferData(int target, int size, Buffer data, int usage) {
        DirectSlice s = toDirect(data);
        GdxSdlGL20Native.glBufferData(target, size, s.direct, s.byteOffset, usage);
    }
    @Override public void glBufferSubData(int target, int offset, int size, Buffer data) {
        DirectSlice s = toDirect(data);
        GdxSdlGL20Native.glBufferSubData(target, offset, size, s.direct, s.byteOffset);
    }
    @Override public int glCheckFramebufferStatus(int target) { return GdxSdlGL20Native.glCheckFramebufferStatus(target); }
    @Override public void glCompileShader(int shader) { GdxSdlGL20Native.glCompileShader(shader); }
    @Override public int glCreateProgram() { return GdxSdlGL20Native.glCreateProgram(); }
    @Override public int glCreateShader(int type) {
        int id = GdxSdlGL20Native.glCreateShader(type);
        FragmentShaderCompat.registerShaderType(id, type);
        return id;
    }
    @Override public void glDeleteBuffer(int b) { GdxSdlGL20Native.glDeleteBuffer(b); }
    @Override public void glDeleteBuffers(int n, IntBuffer bufs) { DirectSlice s = toDirect(bufs); GdxSdlGL20Native.glDeleteBuffers(n, s.direct, s.byteOffset); }
    @Override public void glDeleteFramebuffer(int fb) { GdxSdlGL20Native.glDeleteFramebuffer(fb); }
    @Override public void glDeleteFramebuffers(int n, IntBuffer fbs) { DirectSlice s = toDirect(fbs); GdxSdlGL20Native.glDeleteFramebuffers(n, s.direct, s.byteOffset); }
    @Override public void glDeleteProgram(int p) { GdxSdlGL20Native.glDeleteProgram(p); }
    @Override public void glDeleteRenderbuffer(int rb) { GdxSdlGL20Native.glDeleteRenderbuffer(rb); }
    @Override public void glDeleteRenderbuffers(int n, IntBuffer rbs) { DirectSlice s = toDirect(rbs); GdxSdlGL20Native.glDeleteRenderbuffers(n, s.direct, s.byteOffset); }
    @Override public void glDeleteShader(int shader) { FragmentShaderCompat.unregisterShader(shader); GdxSdlGL20Native.glDeleteShader(shader); }
    @Override public void glDetachShader(int p, int s) { GdxSdlGL20Native.glDetachShader(p, s); }
    @Override public void glDisableVertexAttribArray(int index) { GdxSdlGL20Native.glDisableVertexAttribArray(index); }
    @Override public void glEnableVertexAttribArray(int index) { GdxSdlGL20Native.glEnableVertexAttribArray(index); }
    @Override public void glFramebufferRenderbuffer(int t, int att, int rbt, int rb) { GdxSdlGL20Native.glFramebufferRenderbuffer(t, att, rbt, rb); }
    @Override public void glFramebufferTexture2D(int t, int att, int tt, int tex, int lvl) { GdxSdlGL20Native.glFramebufferTexture2D(t, att, tt, tex, lvl); }
    @Override public int glGenBuffer() { return GdxSdlGL20Native.glGenBuffer(); }
    @Override public void glGenBuffers(int n, IntBuffer bufs) { DirectSlice s = toDirect(bufs); GdxSdlGL20Native.glGenBuffers(n, s.direct, s.byteOffset); copyBackIfNonDirect(bufs, s.direct); }
    @Override public void glGenerateMipmap(int t) { GdxSdlGL20Native.glGenerateMipmap(t); }
    @Override public int glGenFramebuffer() { return GdxSdlGL20Native.glGenFramebuffer(); }
    @Override public void glGenFramebuffers(int n, IntBuffer fbs) { DirectSlice s = toDirect(fbs); GdxSdlGL20Native.glGenFramebuffers(n, s.direct, s.byteOffset); copyBackIfNonDirect(fbs, s.direct); }
    @Override public int glGenRenderbuffer() { return GdxSdlGL20Native.glGenRenderbuffer(); }
    @Override public void glGenRenderbuffers(int n, IntBuffer rbs) { DirectSlice s = toDirect(rbs); GdxSdlGL20Native.glGenRenderbuffers(n, s.direct, s.byteOffset); copyBackIfNonDirect(rbs, s.direct); }
    @Override public String glGetActiveAttrib(int p, int i, IntBuffer size, Buffer type) {
        DirectSlice ss = toDirect(size, false); DirectSlice st = toDirect(type, true);
        String r = GdxSdlGL20Native.glGetActiveAttrib(p, i, ss.direct, ss.byteOffset, st.direct, st.byteOffset);
        copyBackIfNonDirect(size, ss.direct); copyBackIfNonDirect(type, st.direct);
        return r;
    }
    @Override public String glGetActiveUniform(int p, int i, IntBuffer size, Buffer type) {
        DirectSlice ss = toDirect(size, false); DirectSlice st = toDirect(type, true);
        String r = GdxSdlGL20Native.glGetActiveUniform(p, i, ss.direct, ss.byteOffset, st.direct, st.byteOffset);
        copyBackIfNonDirect(size, ss.direct); copyBackIfNonDirect(type, st.direct);
        return r;
    }
    @Override public void glGetAttachedShaders(int p, int max, Buffer count, IntBuffer sh) {
        DirectSlice sc = toDirect(count, false); DirectSlice ssh = toDirect(sh, true);
        GdxSdlGL20Native.glGetAttachedShaders(p, max, sc.direct, sc.byteOffset, ssh.direct, ssh.byteOffset);
        copyBackIfNonDirect(count, sc.direct); copyBackIfNonDirect(sh, ssh.direct);
    }
    @Override public int glGetAttribLocation(int p, String name) { return GdxSdlGL20Native.glGetAttribLocation(p, name); }
    @Override public void glGetBooleanv(int pn, Buffer params) { DirectSlice s = toDirect(params); GdxSdlGL20Native.glGetBooleanv(pn, s.direct, s.byteOffset); copyBackIfNonDirect(params, s.direct); }
    @Override public void glGetBufferParameteriv(int t, int pn, IntBuffer params) { DirectSlice s = toDirect(params); GdxSdlGL20Native.glGetBufferParameteriv(t, pn, s.direct, s.byteOffset); copyBackIfNonDirect(params, s.direct); }
    @Override public void glGetFloatv(int pn, FloatBuffer params) { DirectSlice s = toDirect(params); GdxSdlGL20Native.glGetFloatv(pn, s.direct, s.byteOffset); copyBackIfNonDirect(params, s.direct); }
    @Override public void glGetFramebufferAttachmentParameteriv(int t, int a, int pn, IntBuffer params) { DirectSlice s = toDirect(params); GdxSdlGL20Native.glGetFramebufferAttachmentParameteriv(t, a, pn, s.direct, s.byteOffset); copyBackIfNonDirect(params, s.direct); }
    @Override public void glGetProgramiv(int p, int pn, IntBuffer params) { DirectSlice s = toDirect(params); GdxSdlGL20Native.glGetProgramiv(p, pn, s.direct, s.byteOffset); copyBackIfNonDirect(params, s.direct); }
    @Override public String glGetProgramInfoLog(int p) { return GdxSdlGL20Native.glGetProgramInfoLog(p); }
    @Override public void glGetRenderbufferParameteriv(int t, int pn, IntBuffer params) { DirectSlice s = toDirect(params); GdxSdlGL20Native.glGetRenderbufferParameteriv(t, pn, s.direct, s.byteOffset); copyBackIfNonDirect(params, s.direct); }
    @Override public void glGetShaderiv(int sh, int pn, IntBuffer params) { DirectSlice s = toDirect(params); GdxSdlGL20Native.glGetShaderiv(sh, pn, s.direct, s.byteOffset); copyBackIfNonDirect(params, s.direct); }
    @Override public String glGetShaderInfoLog(int sh) { return GdxSdlGL20Native.glGetShaderInfoLog(sh); }
    @Override public void glGetShaderPrecisionFormat(int st, int pt, IntBuffer r, IntBuffer p) {
        DirectSlice sr = toDirect(r, false); DirectSlice sp = toDirect(p, true);
        GdxSdlGL20Native.glGetShaderPrecisionFormat(st, pt, sr.direct, sr.byteOffset, sp.direct, sp.byteOffset);
        copyBackIfNonDirect(r, sr.direct); copyBackIfNonDirect(p, sp.direct);
    }
    @Override public void glGetTexParameterfv(int t, int pn, FloatBuffer params) { DirectSlice s = toDirect(params); GdxSdlGL20Native.glGetTexParameterfv(t, pn, s.direct, s.byteOffset); copyBackIfNonDirect(params, s.direct); }
    @Override public void glGetTexParameteriv(int t, int pn, IntBuffer params) { DirectSlice s = toDirect(params); GdxSdlGL20Native.glGetTexParameteriv(t, pn, s.direct, s.byteOffset); copyBackIfNonDirect(params, s.direct); }
    @Override public void glGetUniformfv(int p, int loc, FloatBuffer params) { DirectSlice s = toDirect(params); GdxSdlGL20Native.glGetUniformfv(p, loc, s.direct, s.byteOffset); copyBackIfNonDirect(params, s.direct); }
    @Override public void glGetUniformiv(int p, int loc, IntBuffer params) { DirectSlice s = toDirect(params); GdxSdlGL20Native.glGetUniformiv(p, loc, s.direct, s.byteOffset); copyBackIfNonDirect(params, s.direct); }
    @Override public int glGetUniformLocation(int p, String name) { return GdxSdlGL20Native.glGetUniformLocation(p, name); }
    @Override public void glGetVertexAttribfv(int idx, int pn, FloatBuffer params) { DirectSlice s = toDirect(params); GdxSdlGL20Native.glGetVertexAttribfv(idx, pn, s.direct, s.byteOffset); copyBackIfNonDirect(params, s.direct); }
    @Override public void glGetVertexAttribiv(int idx, int pn, IntBuffer params) { DirectSlice s = toDirect(params); GdxSdlGL20Native.glGetVertexAttribiv(idx, pn, s.direct, s.byteOffset); copyBackIfNonDirect(params, s.direct); }
    @Override public void glGetVertexAttribPointerv(int idx, int pn, Buffer ptr) { /* unsupported in GLES 2 core query */ }
    @Override public boolean glIsBuffer(int b) { return GdxSdlGL20Native.glIsBuffer(b); }
    @Override public boolean glIsEnabled(int cap) { return GdxSdlGL20Native.glIsEnabled(cap); }
    @Override public boolean glIsFramebuffer(int fb) { return GdxSdlGL20Native.glIsFramebuffer(fb); }
    @Override public boolean glIsProgram(int p) { return GdxSdlGL20Native.glIsProgram(p); }
    @Override public boolean glIsRenderbuffer(int rb) { return GdxSdlGL20Native.glIsRenderbuffer(rb); }
    @Override public boolean glIsShader(int s) { return GdxSdlGL20Native.glIsShader(s); }
    @Override public boolean glIsTexture(int t) { return GdxSdlGL20Native.glIsTexture(t); }
    @Override public void glLinkProgram(int p) { GdxSdlGL20Native.glLinkProgram(p); }
    @Override public void glReleaseShaderCompiler() { GdxSdlGL20Native.glReleaseShaderCompiler(); }
    @Override public void glRenderbufferStorage(int t, int ifmt, int w, int h) { GdxSdlGL20Native.glRenderbufferStorage(t, ifmt, w, h); }
    @Override public void glSampleCoverage(float v, boolean inv) { GdxSdlGL20Native.glSampleCoverage(v, inv); }
    @Override public void glShaderBinary(int n, IntBuffer sh, int fmt, Buffer bin, int len) {
        DirectSlice ss = toDirect(sh, false); DirectSlice sb = toDirect(bin, true);
        GdxSdlGL20Native.glShaderBinary(n, ss.direct, ss.byteOffset, fmt, sb.direct, sb.byteOffset, len);
    }
    @Override public void glShaderSource(int shader, String string) {
        String normalized = FragmentShaderCompat.normalizeShader(shader, string);
        GdxSdlGL20Native.glShaderSource(shader, normalized);
    }
    @Override public void glStencilFuncSeparate(int f, int fn, int ref, int m) { GdxSdlGL20Native.glStencilFuncSeparate(f, fn, ref, m); }
    @Override public void glStencilMaskSeparate(int f, int m) { GdxSdlGL20Native.glStencilMaskSeparate(f, m); }
    @Override public void glStencilOpSeparate(int f, int fail, int zf, int zp) { GdxSdlGL20Native.glStencilOpSeparate(f, fail, zf, zp); }
    @Override public void glTexParameterfv(int t, int pn, FloatBuffer p) { DirectSlice s = toDirect(p); GdxSdlGL20Native.glTexParameterfv(t, pn, s.direct, s.byteOffset); }
    @Override public void glTexParameteri(int t, int pn, int p) { GdxSdlGL20Native.glTexParameteri(t, pn, p); }
    @Override public void glTexParameteriv(int t, int pn, IntBuffer p) { DirectSlice s = toDirect(p); GdxSdlGL20Native.glTexParameteriv(t, pn, s.direct, s.byteOffset); }
    @Override public void glUniform1f(int l, float x) { GdxSdlGL20Native.glUniform1f(l, x); }
    @Override public void glUniform1fv(int l, int count, FloatBuffer v) { DirectSlice s = toDirect(v); GdxSdlGL20Native.glUniform1fv(l, count, s.direct, s.byteOffset); }
    @Override public void glUniform1fv(int l, int count, float[] v, int off) { DirectSlice s = floatArrayToDirect(v, off, count); GdxSdlGL20Native.glUniform1fv(l, count, s.direct, s.byteOffset); }
    @Override public void glUniform1i(int l, int x) { GdxSdlGL20Native.glUniform1i(l, x); }
    @Override public void glUniform1iv(int l, int count, IntBuffer v) { DirectSlice s = toDirect(v); GdxSdlGL20Native.glUniform1iv(l, count, s.direct, s.byteOffset); }
    @Override public void glUniform1iv(int l, int count, int[] v, int off) { DirectSlice s = intArrayToDirect(v, off, count); GdxSdlGL20Native.glUniform1iv(l, count, s.direct, s.byteOffset); }
    @Override public void glUniform2f(int l, float x, float y) { GdxSdlGL20Native.glUniform2f(l, x, y); }
    @Override public void glUniform2fv(int l, int count, FloatBuffer v) { DirectSlice s = toDirect(v); GdxSdlGL20Native.glUniform2fv(l, count, s.direct, s.byteOffset); }
    @Override public void glUniform2fv(int l, int count, float[] v, int off) { DirectSlice s = floatArrayToDirect(v, off, count * 2); GdxSdlGL20Native.glUniform2fv(l, count, s.direct, s.byteOffset); }
    @Override public void glUniform2i(int l, int x, int y) { GdxSdlGL20Native.glUniform2i(l, x, y); }
    @Override public void glUniform2iv(int l, int count, IntBuffer v) { DirectSlice s = toDirect(v); GdxSdlGL20Native.glUniform2iv(l, count, s.direct, s.byteOffset); }
    @Override public void glUniform2iv(int l, int count, int[] v, int off) { DirectSlice s = intArrayToDirect(v, off, count * 2); GdxSdlGL20Native.glUniform2iv(l, count, s.direct, s.byteOffset); }
    @Override public void glUniform3f(int l, float x, float y, float z) { GdxSdlGL20Native.glUniform3f(l, x, y, z); }
    @Override public void glUniform3fv(int l, int count, FloatBuffer v) { DirectSlice s = toDirect(v); GdxSdlGL20Native.glUniform3fv(l, count, s.direct, s.byteOffset); }
    @Override public void glUniform3fv(int l, int count, float[] v, int off) { DirectSlice s = floatArrayToDirect(v, off, count * 3); GdxSdlGL20Native.glUniform3fv(l, count, s.direct, s.byteOffset); }
    @Override public void glUniform3i(int l, int x, int y, int z) { GdxSdlGL20Native.glUniform3i(l, x, y, z); }
    @Override public void glUniform3iv(int l, int count, IntBuffer v) { DirectSlice s = toDirect(v); GdxSdlGL20Native.glUniform3iv(l, count, s.direct, s.byteOffset); }
    @Override public void glUniform3iv(int l, int count, int[] v, int off) { DirectSlice s = intArrayToDirect(v, off, count * 3); GdxSdlGL20Native.glUniform3iv(l, count, s.direct, s.byteOffset); }
    @Override public void glUniform4f(int l, float x, float y, float z, float w) { GdxSdlGL20Native.glUniform4f(l, x, y, z, w); }
    @Override public void glUniform4fv(int l, int count, FloatBuffer v) { DirectSlice s = toDirect(v); GdxSdlGL20Native.glUniform4fv(l, count, s.direct, s.byteOffset); }
    @Override public void glUniform4fv(int l, int count, float[] v, int off) { DirectSlice s = floatArrayToDirect(v, off, count * 4); GdxSdlGL20Native.glUniform4fv(l, count, s.direct, s.byteOffset); }
    @Override public void glUniform4i(int l, int x, int y, int z, int w) { GdxSdlGL20Native.glUniform4i(l, x, y, z, w); }
    @Override public void glUniform4iv(int l, int count, IntBuffer v) { DirectSlice s = toDirect(v); GdxSdlGL20Native.glUniform4iv(l, count, s.direct, s.byteOffset); }
    @Override public void glUniform4iv(int l, int count, int[] v, int off) { DirectSlice s = intArrayToDirect(v, off, count * 4); GdxSdlGL20Native.glUniform4iv(l, count, s.direct, s.byteOffset); }
    @Override public void glUniformMatrix2fv(int l, int count, boolean tr, FloatBuffer v) { DirectSlice s = toDirect(v); GdxSdlGL20Native.glUniformMatrix2fv(l, count, tr, s.direct, s.byteOffset); }
    @Override public void glUniformMatrix2fv(int l, int count, boolean tr, float[] v, int off) { DirectSlice s = floatArrayToDirect(v, off, count * 4); GdxSdlGL20Native.glUniformMatrix2fv(l, count, tr, s.direct, s.byteOffset); }
    @Override public void glUniformMatrix3fv(int l, int count, boolean tr, FloatBuffer v) { DirectSlice s = toDirect(v); GdxSdlGL20Native.glUniformMatrix3fv(l, count, tr, s.direct, s.byteOffset); }
    @Override public void glUniformMatrix3fv(int l, int count, boolean tr, float[] v, int off) { DirectSlice s = floatArrayToDirect(v, off, count * 9); GdxSdlGL20Native.glUniformMatrix3fv(l, count, tr, s.direct, s.byteOffset); }
    @Override public void glUniformMatrix4fv(int l, int count, boolean tr, FloatBuffer v) { DirectSlice s = toDirect(v); GdxSdlGL20Native.glUniformMatrix4fv(l, count, tr, s.direct, s.byteOffset); }
    @Override public void glUniformMatrix4fv(int l, int count, boolean tr, float[] v, int off) { DirectSlice s = floatArrayToDirect(v, off, count * 16); GdxSdlGL20Native.glUniformMatrix4fv(l, count, tr, s.direct, s.byteOffset); }
    @Override public void glUseProgram(int p) { GdxSdlGL20Native.glUseProgram(p); }
    @Override public void glValidateProgram(int p) { GdxSdlGL20Native.glValidateProgram(p); }
    @Override public void glVertexAttrib1f(int i, float x) { GdxSdlGL20Native.glVertexAttrib1f(i, x); }
    @Override public void glVertexAttrib1fv(int i, FloatBuffer v) { DirectSlice s = toDirect(v); GdxSdlGL20Native.glVertexAttrib1fv(i, s.direct, s.byteOffset); }
    @Override public void glVertexAttrib2f(int i, float x, float y) { GdxSdlGL20Native.glVertexAttrib2f(i, x, y); }
    @Override public void glVertexAttrib2fv(int i, FloatBuffer v) { DirectSlice s = toDirect(v); GdxSdlGL20Native.glVertexAttrib2fv(i, s.direct, s.byteOffset); }
    @Override public void glVertexAttrib3f(int i, float x, float y, float z) { GdxSdlGL20Native.glVertexAttrib3f(i, x, y, z); }
    @Override public void glVertexAttrib3fv(int i, FloatBuffer v) { DirectSlice s = toDirect(v); GdxSdlGL20Native.glVertexAttrib3fv(i, s.direct, s.byteOffset); }
    @Override public void glVertexAttrib4f(int i, float x, float y, float z, float w) { GdxSdlGL20Native.glVertexAttrib4f(i, x, y, z, w); }
    @Override public void glVertexAttrib4fv(int i, FloatBuffer v) { DirectSlice s = toDirect(v); GdxSdlGL20Native.glVertexAttrib4fv(i, s.direct, s.byteOffset); }
    @Override public void glVertexAttribPointer(int i, int size, int type, boolean norm, int stride, Buffer ptr) {
        DirectSlice s = toDirect(ptr);
        GdxSdlGL20Native.glVertexAttribPointerBuf(i, size, type, norm, stride, s.direct, s.byteOffset);
    }
    @Override public void glVertexAttribPointer(int i, int size, int type, boolean norm, int stride, int ptr) {
        GdxSdlGL20Native.glVertexAttribPointerOff(i, size, type, norm, stride, ptr);
    }

    }
