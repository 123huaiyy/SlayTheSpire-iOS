// OpenGL ES 3.0 + Host Utility JNI Bridge for StS1-iOS.
// Implements static JNI_OnLoad_gdx / JNI_OnLoad_gdx_freetype / JNI_OnLoad_sts1ios,
// translates FBO 0 -> iOS default CAEAGLLayer FBO, and exposes display/input/memory utilities.

#include <OpenGLES/ES3/gl.h>
#include <OpenGLES/ES3/glext.h>
#include <jni.h>
#include <mach/mach.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>

#include "sts1_host.h"

extern uint64_t sts1_native_footprint_bytes(void);

JNIEXPORT jint JNICALL JNI_OnLoad_gdx(JavaVM *vm, void *reserved) {
    (void)vm; (void)reserved;
    return JNI_VERSION_1_6;
}

JNIEXPORT jint JNICALL JNI_OnLoad_gdx_freetype(JavaVM *vm, void *reserved) {
    (void)vm; (void)reserved;
    return JNI_VERSION_1_6;
}

JNIEXPORT jint JNICALL JNI_OnLoad_sts1ios(JavaVM *vm, void *reserved) {
    (void)vm; (void)reserved;
    return JNI_VERSION_1_6;
}

// ---- Host / Display / Input / Memory JNI (io.sts1ios.gdx.GdxSdlNatives) -----

JNIEXPORT jint JNICALL Java_io_sts1ios_gdx_GdxSdlNatives_nativeInitGlContext(JNIEnv *e, jclass c) {
    (void)e; (void)c;
    return sts1_host_init_gl_context();
}

JNIEXPORT jint JNICALL Java_io_sts1ios_gdx_GdxSdlNatives_nativeMakeGlCurrent(JNIEnv *e, jclass c) {
    (void)e; (void)c;
    return sts1_host_make_gl_current();
}

JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlNatives_nativeSwapBuffers(JNIEnv *e, jclass c) {
    (void)e; (void)c;
    sts1_host_swap_buffers();
}

JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlNatives_nativeWaitVsync(JNIEnv *e, jclass c) {
    (void)e; (void)c;
    sts1_host_wait_vsync();
}

JNIEXPORT jint JNICALL Java_io_sts1ios_gdx_GdxSdlNatives_nativeGetDrawableWidth(JNIEnv *e, jclass c) {
    (void)e; (void)c;
    int w = 1280, h = 720;
    sts1_host_get_drawable_size(&w, &h);
    return w;
}

JNIEXPORT jint JNICALL Java_io_sts1ios_gdx_GdxSdlNatives_nativeGetDrawableHeight(JNIEnv *e, jclass c) {
    (void)e; (void)c;
    int w = 1280, h = 720;
    sts1_host_get_drawable_size(&w, &h);
    return h;
}

JNIEXPORT jfloat JNICALL Java_io_sts1ios_gdx_GdxSdlNatives_nativeGetDisplayScale(JNIEnv *e, jclass c) {
    (void)e; (void)c;
    return sts1_host_get_display_scale();
}

JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlNatives_nativeGetSafeInsets(JNIEnv *e, jclass c, jintArray out4) {
    (void)c;
    if (!out4) return;
    jint v[4] = {0, 0, 0, 0};
    sts1_host_get_safe_insets(&v[0], &v[1], &v[2], &v[3]);
    (*e)->SetIntArrayRegion(e, out4, 0, 4, v);
}

JNIEXPORT jint JNICALL Java_io_sts1ios_gdx_GdxSdlNatives_nativeGetDefaultFramebuffer(JNIEnv *e, jclass c) {
    (void)e; (void)c;
    return (jint)sts1_host_get_default_fbo();
}

JNIEXPORT jboolean JNICALL Java_io_sts1ios_gdx_GdxSdlNatives_nativePollEvent(
    JNIEnv *e, jclass c, jintArray outInts, jfloatArray outFloats) {
    (void)c;
    StS1InputEvent evt;
    if (!sts1_host_poll_event(&evt)) return JNI_FALSE;
    jint iv[5] = { evt.type, evt.pointer_id, evt.button, evt.key_code, evt.unicode };
    jfloat fv[3] = { evt.x, evt.y, evt.scroll_y };
    (*e)->SetIntArrayRegion(e, outInts, 0, 5, iv);
    (*e)->SetFloatArrayRegion(e, outFloats, 0, 3, fv);
    return JNI_TRUE;
}

JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlNatives_nativeShowKeyboard(JNIEnv *e, jclass c, jstring initText) {
    (void)c;
    const char *s = initText ? (*e)->GetStringUTFChars(e, initText, NULL) : NULL;
    sts1_show_native_keyboard(s);
    if (initText && s) (*e)->ReleaseStringUTFChars(e, initText, s);
}

JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlNatives_nativeHideKeyboard(JNIEnv *e, jclass c) {
    (void)e; (void)c;
    sts1_hide_native_keyboard();
}

JNIEXPORT jstring JNICALL Java_io_sts1ios_gdx_GdxSdlNatives_nativeGetClipboard(JNIEnv *e, jclass c) {
    (void)c;
    const char *s = sts1_get_clipboard_text();
    return (*e)->NewStringUTF(e, s ? s : "");
}

JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlNatives_nativeSetClipboard(JNIEnv *e, jclass c, jstring text) {
    (void)c;
    if (!text) return;
    const char *s = (*e)->GetStringUTFChars(e, text, NULL);
    sts1_set_clipboard_text(s);
    if (s) (*e)->ReleaseStringUTFChars(e, text, s);
}

JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlNatives_nativeSetLoadingProgress(
    JNIEnv *e, jclass c, jint pct, jstring msg) {
    (void)c;
    const char *s = msg ? (*e)->GetStringUTFChars(e, msg, NULL) : NULL;
    if (sts1_swift_set_loading_progress) sts1_swift_set_loading_progress((int)pct, s ? s : "");
    if (msg && s) (*e)->ReleaseStringUTFChars(e, msg, s);
}

JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlNatives_nativeShowFatalError(
    JNIEnv *e, jclass c, jstring title, jstring msg) {
    (void)c;
    const char *ts = title ? (*e)->GetStringUTFChars(e, title, NULL) : "Error";
    const char *ms = msg ? (*e)->GetStringUTFChars(e, msg, NULL) : "";
    if (sts1_swift_show_fatal_error) sts1_swift_show_fatal_error(ts, ms);
    if (title && ts) (*e)->ReleaseStringUTFChars(e, title, ts);
    if (msg && ms) (*e)->ReleaseStringUTFChars(e, msg, ms);
}

JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlNatives_nativeLog(JNIEnv *e, jclass c, jstring msg) {
    (void)c;
    if (!msg) return;
    const char *s = (*e)->GetStringUTFChars(e, msg, NULL);
    if (s) {
        sts1_bridge_log(s);
        (*e)->ReleaseStringUTFChars(e, msg, s);
    }
}

JNIEXPORT jlong JNICALL Java_io_sts1ios_gdx_GdxSdlNatives_nativeGetMemoryFootprintBytes(JNIEnv *e, jclass c) {
    (void)e; (void)c;
    return (jlong)sts1_native_footprint_bytes();
}

// ---- Helper for direct Buffer + byte offset ---------------------------------

static inline const void *buf_ptr(JNIEnv *e, jobject buf, jint byteOffset) {
    if (!buf) return (const void *)(uintptr_t)(uint32_t)byteOffset;
    const uint8_t *base = (const uint8_t *)(*e)->GetDirectBufferAddress(e, buf);
    if (!base) return NULL;
    return base + byteOffset;
}

static inline void *mut_buf_ptr(JNIEnv *e, jobject buf, jint byteOffset) {
    if (!buf) return NULL;
    uint8_t *base = (uint8_t *)(*e)->GetDirectBufferAddress(e, buf);
    if (!base) return NULL;
    return base + byteOffset;
}

// ---- OpenGL ES 3.0 JNI (io.sts1ios.gdx.GdxSdlGL20Native) --------------



JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glActiveTexture(JNIEnv *e, jclass c, jint t) { (void)e; (void)c; glActiveTexture((GLenum)t); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glBindTexture(JNIEnv *e, jclass c, jint target, jint tex) { (void)e; (void)c; glBindTexture((GLenum)target, (GLuint)tex); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glBlendFunc(JNIEnv *e, jclass c, jint s, jint d) { (void)e; (void)c; glBlendFunc((GLenum)s, (GLenum)d); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glClear(JNIEnv *e, jclass c, jint mask) { (void)e; (void)c; glClear((GLbitfield)mask); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glClearColor(JNIEnv *e, jclass c, jfloat r, jfloat g, jfloat b, jfloat a) { (void)e; (void)c; glClearColor(r, g, b, a); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glClearDepthf(JNIEnv *e, jclass c, jfloat d) { (void)e; (void)c; glClearDepthf(d); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glClearStencil(JNIEnv *e, jclass c, jint s) { (void)e; (void)c; glClearStencil(s); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glColorMask(JNIEnv *e, jclass c, jboolean r, jboolean g, jboolean b, jboolean a) { (void)e; (void)c; glColorMask(r, g, b, a); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glCullFace(JNIEnv *e, jclass c, jint mode) { (void)e; (void)c; glCullFace((GLenum)mode); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glDepthFunc(JNIEnv *e, jclass c, jint f) { (void)e; (void)c; glDepthFunc((GLenum)f); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glDepthMask(JNIEnv *e, jclass c, jboolean f) { (void)e; (void)c; glDepthMask(f); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glDepthRangef(JNIEnv *e, jclass c, jfloat n, jfloat f) { (void)e; (void)c; glDepthRangef(n, f); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glDisable(JNIEnv *e, jclass c, jint cap) { (void)e; (void)c; glDisable((GLenum)cap); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glDrawArrays(JNIEnv *e, jclass c, jint mode, jint first, jint count) { (void)e; (void)c; glDrawArrays((GLenum)mode, first, count); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glEnable(JNIEnv *e, jclass c, jint cap) { (void)e; (void)c; glEnable((GLenum)cap); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glFinish(JNIEnv *e, jclass c) { (void)e; (void)c; glFinish(); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glFlush(JNIEnv *e, jclass c) { (void)e; (void)c; glFlush(); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glFrontFace(JNIEnv *e, jclass c, jint mode) { (void)e; (void)c; glFrontFace((GLenum)mode); }
JNIEXPORT jint JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetError(JNIEnv *e, jclass c) { (void)e; (void)c; return (jint)glGetError(); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glHint(JNIEnv *e, jclass c, jint target, jint mode) { (void)e; (void)c; glHint((GLenum)target, (GLenum)mode); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glLineWidth(JNIEnv *e, jclass c, jfloat w) { (void)e; (void)c; glLineWidth(w); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glPixelStorei(JNIEnv *e, jclass c, jint pname, jint param) { (void)e; (void)c; glPixelStorei((GLenum)pname, param); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glPolygonOffset(JNIEnv *e, jclass c, jfloat f, jfloat u) { (void)e; (void)c; glPolygonOffset(f, u); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glScissor(JNIEnv *e, jclass c, jint x, jint y, jint w, jint h) { (void)e; (void)c; glScissor(x, y, w, h); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glStencilFunc(JNIEnv *e, jclass c, jint f, jint ref, jint mask) { (void)e; (void)c; glStencilFunc((GLenum)f, ref, (GLuint)mask); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glStencilMask(JNIEnv *e, jclass c, jint mask) { (void)e; (void)c; glStencilMask((GLuint)mask); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glStencilOp(JNIEnv *e, jclass c, jint fail, jint zfail, jint zpass) { (void)e; (void)c; glStencilOp((GLenum)fail, (GLenum)zfail, (GLenum)zpass); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glViewport(JNIEnv *e, jclass c, jint x, jint y, jint w, jint h) { (void)e; (void)c; glViewport(x, y, w, h); }

JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glTexParameterf(JNIEnv *e, jclass c, jint target, jint pname, jfloat param) { (void)e; (void)c; glTexParameterf((GLenum)target, (GLenum)pname, param); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glTexParameteri(JNIEnv *e, jclass c, jint target, jint pname, jint param) { (void)e; (void)c; glTexParameteri((GLenum)target, (GLenum)pname, param); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glCopyTexImage2D(JNIEnv *e, jclass c, jint t, jint l, jint ifmt, jint x, jint y, jint w, jint h, jint b) { (void)e; (void)c; glCopyTexImage2D((GLenum)t, l, (GLenum)ifmt, x, y, w, h, b); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glCopyTexSubImage2D(JNIEnv *e, jclass c, jint t, jint l, jint xo, jint yo, jint x, jint y, jint w, jint h) { (void)e; (void)c; glCopyTexSubImage2D((GLenum)t, l, xo, yo, x, y, w, h); }

JNIEXPORT jint JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glGenTexture(JNIEnv *e, jclass c) { (void)e; (void)c; GLuint id = 0; glGenTextures(1, &id); return (jint)id; }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glDeleteTexture(JNIEnv *e, jclass c, jint tex) { (void)e; (void)c; GLuint id = (GLuint)tex; glDeleteTextures(1, &id); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glGenTextures(JNIEnv *e, jclass c, jint n, jobject buf, jint off) { (void)c; glGenTextures(n, (GLuint *)mut_buf_ptr(e, buf, off)); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glDeleteTextures(JNIEnv *e, jclass c, jint n, jobject buf, jint off) { (void)c; glDeleteTextures(n, (const GLuint *)buf_ptr(e, buf, off)); }

JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glTexImage2D(JNIEnv *e, jclass c, jint t, jint l, jint ifmt, jint w, jint h, jint b, jint fmt, jint type, jobject buf, jint off) {
    (void)c;
    // OpenGL ES handles RGBA internal format compat cleanly
    GLint internal = ifmt;
    if (internal == 0x8058 /* GL_RGBA8 */ && fmt == GL_RGBA && type == GL_UNSIGNED_BYTE) internal = GL_RGBA;
    glTexImage2D((GLenum)t, l, internal, w, h, b, (GLenum)fmt, (GLenum)type, buf ? buf_ptr(e, buf, off) : NULL);
}
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glTexSubImage2D(JNIEnv *e, jclass c, jint t, jint l, jint xo, jint yo, jint w, jint h, jint fmt, jint type, jobject buf, jint off) {
    (void)c;
    glTexSubImage2D((GLenum)t, l, xo, yo, w, h, (GLenum)fmt, (GLenum)type, buf ? buf_ptr(e, buf, off) : NULL);
}
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glCompressedTexImage2D(JNIEnv *e, jclass c, jint t, jint l, jint ifmt, jint w, jint h, jint b, jint imageSize, jobject buf, jint off) {
    (void)c; glCompressedTexImage2D((GLenum)t, l, (GLenum)ifmt, w, h, b, imageSize, buf_ptr(e, buf, off));
}
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glCompressedTexSubImage2D(JNIEnv *e, jclass c, jint t, jint l, jint xo, jint yo, jint w, jint h, jint fmt, jint imageSize, jobject buf, jint off) {
    (void)c; glCompressedTexSubImage2D((GLenum)t, l, xo, yo, w, h, (GLenum)fmt, imageSize, buf_ptr(e, buf, off));
}

JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glReadPixels(JNIEnv *e, jclass c, jint x, jint y, jint w, jint h, jint fmt, jint type, jobject buf, jint off) {
    (void)c; glReadPixels(x, y, w, h, (GLenum)fmt, (GLenum)type, mut_buf_ptr(e, buf, off));
}

JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glDrawElementsBuf(JNIEnv *e, jclass c, jint mode, jint count, jint type, jobject buf, jint off) {
    (void)c; glDrawElements((GLenum)mode, count, (GLenum)type, buf_ptr(e, buf, off));
}
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glDrawElementsOff(JNIEnv *e, jclass c, jint mode, jint count, jint type, jint indices) {
    (void)e; (void)c; glDrawElements((GLenum)mode, count, (GLenum)type, (const void *)(uintptr_t)(uint32_t)indices);
}

JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glAttachShader(JNIEnv *e, jclass c, jint p, jint s) { (void)e; (void)c; glAttachShader((GLuint)p, (GLuint)s); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glBindAttribLocation(JNIEnv *e, jclass c, jint p, jint idx, jstring name) {
    (void)c; const char *s = (*e)->GetStringUTFChars(e, name, NULL); glBindAttribLocation((GLuint)p, (GLuint)idx, s); (*e)->ReleaseStringUTFChars(e, name, s);
}
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glBindBuffer(JNIEnv *e, jclass c, jint target, jint buf) { (void)e; (void)c; glBindBuffer((GLenum)target, (GLuint)buf); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glBindFramebuffer(JNIEnv *e, jclass c, jint target, jint fb) {
    (void)e; (void)c;
    // CRITICAL iOS CAEAGLLayer FBO redirect: 0 -> g_default_fbo
    if (fb == 0 && (target == GL_FRAMEBUFFER || target == GL_DRAW_FRAMEBUFFER || target == GL_READ_FRAMEBUFFER)) {
        fb = (jint)sts1_host_get_default_fbo();
    }
    glBindFramebuffer((GLenum)target, (GLuint)fb);
}
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glBindRenderbuffer(JNIEnv *e, jclass c, jint target, jint rb) { (void)e; (void)c; glBindRenderbuffer((GLenum)target, (GLuint)rb); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glBlendColor(JNIEnv *e, jclass c, jfloat r, jfloat g, jfloat b, jfloat a) { (void)e; (void)c; glBlendColor(r, g, b, a); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glBlendEquation(JNIEnv *e, jclass c, jint mode) { (void)e; (void)c; glBlendEquation((GLenum)mode); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glBlendEquationSeparate(JNIEnv *e, jclass c, jint rgb, jint a) { (void)e; (void)c; glBlendEquationSeparate((GLenum)rgb, (GLenum)a); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glBlendFuncSeparate(JNIEnv *e, jclass c, jint sr, jint dr, jint sa, jint da) { (void)e; (void)c; glBlendFuncSeparate((GLenum)sr, (GLenum)dr, (GLenum)sa, (GLenum)da); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glBufferData(JNIEnv *e, jclass c, jint target, jint size, jobject buf, jint off, jint usage) { (void)c; glBufferData((GLenum)target, (GLsizeiptr)size, buf ? buf_ptr(e, buf, off) : NULL, (GLenum)usage); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glBufferSubData(JNIEnv *e, jclass c, jint target, jint offset, jint size, jobject buf, jint off) { (void)c; glBufferSubData((GLenum)target, (GLintptr)offset, (GLsizeiptr)size, buf_ptr(e, buf, off)); }
JNIEXPORT jint JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glCheckFramebufferStatus(JNIEnv *e, jclass c, jint t) { (void)e; (void)c; return (jint)glCheckFramebufferStatus((GLenum)t); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glCompileShader(JNIEnv *e, jclass c, jint s) { (void)e; (void)c; glCompileShader((GLuint)s); }
JNIEXPORT jint JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glCreateProgram(JNIEnv *e, jclass c) { (void)e; (void)c; return (jint)glCreateProgram(); }
JNIEXPORT jint JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glCreateShader(JNIEnv *e, jclass c, jint type) { (void)e; (void)c; return (jint)glCreateShader((GLenum)type); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glDeleteBuffer(JNIEnv *e, jclass c, jint b) { (void)e; (void)c; GLuint id = (GLuint)b; glDeleteBuffers(1, &id); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glDeleteBuffers(JNIEnv *e, jclass c, jint n, jobject buf, jint off) { (void)c; glDeleteBuffers(n, (const GLuint *)buf_ptr(e, buf, off)); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glDeleteFramebuffer(JNIEnv *e, jclass c, jint fb) { (void)e; (void)c; GLuint id = (GLuint)fb; glDeleteFramebuffers(1, &id); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glDeleteFramebuffers(JNIEnv *e, jclass c, jint n, jobject buf, jint off) { (void)c; glDeleteFramebuffers(n, (const GLuint *)buf_ptr(e, buf, off)); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glDeleteProgram(JNIEnv *e, jclass c, jint p) { (void)e; (void)c; glDeleteProgram((GLuint)p); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glDeleteRenderbuffer(JNIEnv *e, jclass c, jint rb) { (void)e; (void)c; GLuint id = (GLuint)rb; glDeleteRenderbuffers(1, &id); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glDeleteRenderbuffers(JNIEnv *e, jclass c, jint n, jobject buf, jint off) { (void)c; glDeleteRenderbuffers(n, (const GLuint *)buf_ptr(e, buf, off)); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glDeleteShader(JNIEnv *e, jclass c, jint s) { (void)e; (void)c; glDeleteShader((GLuint)s); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glDetachShader(JNIEnv *e, jclass c, jint p, jint s) { (void)e; (void)c; glDetachShader((GLuint)p, (GLuint)s); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glDisableVertexAttribArray(JNIEnv *e, jclass c, jint i) { (void)e; (void)c; glDisableVertexAttribArray((GLuint)i); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glEnableVertexAttribArray(JNIEnv *e, jclass c, jint i) { (void)e; (void)c; glEnableVertexAttribArray((GLuint)i); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glFramebufferRenderbuffer(JNIEnv *e, jclass c, jint t, jint att, jint rbt, jint rb) { (void)e; (void)c; glFramebufferRenderbuffer((GLenum)t, (GLenum)att, (GLenum)rbt, (GLuint)rb); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glFramebufferTexture2D(JNIEnv *e, jclass c, jint t, jint att, jint tt, jint tex, jint lvl) { (void)e; (void)c; glFramebufferTexture2D((GLenum)t, (GLenum)att, (GLenum)tt, (GLuint)tex, lvl); }
JNIEXPORT jint JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glGenBuffer(JNIEnv *e, jclass c) { (void)e; (void)c; GLuint id = 0; glGenBuffers(1, &id); return (jint)id; }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glGenBuffers(JNIEnv *e, jclass c, jint n, jobject buf, jint off) { (void)c; glGenBuffers(n, (GLuint *)mut_buf_ptr(e, buf, off)); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glGenerateMipmap(JNIEnv *e, jclass c, jint t) { (void)e; (void)c; glGenerateMipmap((GLenum)t); }
JNIEXPORT jint JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glGenFramebuffer(JNIEnv *e, jclass c) { (void)e; (void)c; GLuint id = 0; glGenFramebuffers(1, &id); return (jint)id; }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glGenFramebuffers(JNIEnv *e, jclass c, jint n, jobject buf, jint off) { (void)c; glGenFramebuffers(n, (GLuint *)mut_buf_ptr(e, buf, off)); }
JNIEXPORT jint JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glGenRenderbuffer(JNIEnv *e, jclass c) { (void)e; (void)c; GLuint id = 0; glGenRenderbuffers(1, &id); return (jint)id; }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glGenRenderbuffers(JNIEnv *e, jclass c, jint n, jobject buf, jint off) { (void)c; glGenRenderbuffers(n, (GLuint *)mut_buf_ptr(e, buf, off)); }

JNIEXPORT jstring JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetActiveAttrib(JNIEnv *e, jclass c, jint prog, jint idx, jobject sizeBuf, jint sizeOff, jobject typeBuf, jint typeOff) {
    (void)c; char name[256] = {0}; GLsizei len = 0; GLint sz = 0; GLenum tp = 0;
    glGetActiveAttrib((GLuint)prog, (GLuint)idx, sizeof(name), &len, &sz, &tp, name);
    if (sizeBuf) *(GLint *)mut_buf_ptr(e, sizeBuf, sizeOff) = sz;
    if (typeBuf) *(GLint *)mut_buf_ptr(e, typeBuf, typeOff) = (GLint)tp;
    return (*e)->NewStringUTF(e, name);
}
JNIEXPORT jstring JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetActiveUniform(JNIEnv *e, jclass c, jint prog, jint idx, jobject sizeBuf, jint sizeOff, jobject typeBuf, jint typeOff) {
    (void)c; char name[256] = {0}; GLsizei len = 0; GLint sz = 0; GLenum tp = 0;
    glGetActiveUniform((GLuint)prog, (GLuint)idx, sizeof(name), &len, &sz, &tp, name);
    if (sizeBuf) *(GLint *)mut_buf_ptr(e, sizeBuf, sizeOff) = sz;
    if (typeBuf) *(GLint *)mut_buf_ptr(e, typeBuf, typeOff) = (GLint)tp;
    return (*e)->NewStringUTF(e, name);
}
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetAttachedShaders(JNIEnv *e, jclass c, jint p, jint maxCount, jobject countBuf, jint countOff, jobject shBuf, jint shOff) {
    (void)c; glGetAttachedShaders((GLuint)p, maxCount, (GLsizei *)mut_buf_ptr(e, countBuf, countOff), (GLuint *)mut_buf_ptr(e, shBuf, shOff));
}
JNIEXPORT jint JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetAttribLocation(JNIEnv *e, jclass c, jint p, jstring name) {
    (void)c; const char *s = (*e)->GetStringUTFChars(e, name, NULL); jint r = (jint)glGetAttribLocation((GLuint)p, s); (*e)->ReleaseStringUTFChars(e, name, s); return r;
}
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetBooleanv(JNIEnv *e, jclass c, jint pn, jobject buf, jint off) { (void)c; glGetBooleanv((GLenum)pn, (GLboolean *)mut_buf_ptr(e, buf, off)); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetBufferParameteriv(JNIEnv *e, jclass c, jint t, jint pn, jobject buf, jint off) { (void)c; glGetBufferParameteriv((GLenum)t, (GLenum)pn, (GLint *)mut_buf_ptr(e, buf, off)); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetFloatv(JNIEnv *e, jclass c, jint pn, jobject buf, jint off) { (void)c; glGetFloatv((GLenum)pn, (GLfloat *)mut_buf_ptr(e, buf, off)); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetFramebufferAttachmentParameteriv(JNIEnv *e, jclass c, jint t, jint a, jint pn, jobject buf, jint off) { (void)c; glGetFramebufferAttachmentParameteriv((GLenum)t, (GLenum)a, (GLenum)pn, (GLint *)mut_buf_ptr(e, buf, off)); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetIntegerv(JNIEnv *e, jclass c, jint pn, jobject buf, jint off) { (void)c; glGetIntegerv((GLenum)pn, (GLint *)mut_buf_ptr(e, buf, off)); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetProgramiv(JNIEnv *e, jclass c, jint p, jint pn, jobject buf, jint off) { (void)c; glGetProgramiv((GLuint)p, (GLenum)pn, (GLint *)mut_buf_ptr(e, buf, off)); }
JNIEXPORT jstring JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetProgramInfoLog(JNIEnv *e, jclass c, jint p) {
    (void)c; GLint len = 0; glGetProgramiv((GLuint)p, GL_INFO_LOG_LENGTH, &len);
    if (len <= 1) return (*e)->NewStringUTF(e, "");
    char *log = (char *)calloc((size_t)len + 1, 1); glGetProgramInfoLog((GLuint)p, len, NULL, log);
    jstring r = (*e)->NewStringUTF(e, log); free(log); return r;
}
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetRenderbufferParameteriv(JNIEnv *e, jclass c, jint t, jint pn, jobject buf, jint off) { (void)c; glGetRenderbufferParameteriv((GLenum)t, (GLenum)pn, (GLint *)mut_buf_ptr(e, buf, off)); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetShaderiv(JNIEnv *e, jclass c, jint s, jint pn, jobject buf, jint off) { (void)c; glGetShaderiv((GLuint)s, (GLenum)pn, (GLint *)mut_buf_ptr(e, buf, off)); }
JNIEXPORT jstring JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetShaderInfoLog(JNIEnv *e, jclass c, jint s) {
    (void)c; GLint len = 0; glGetShaderiv((GLuint)s, GL_INFO_LOG_LENGTH, &len);
    if (len <= 1) return (*e)->NewStringUTF(e, "");
    char *log = (char *)calloc((size_t)len + 1, 1); glGetShaderInfoLog((GLuint)s, len, NULL, log);
    jstring r = (*e)->NewStringUTF(e, log); free(log); return r;
}
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetShaderPrecisionFormat(JNIEnv *e, jclass c, jint st, jint pt, jobject rBuf, jint rOff, jobject pBuf, jint pOff) {
    (void)c; glGetShaderPrecisionFormat((GLenum)st, (GLenum)pt, (GLint *)mut_buf_ptr(e, rBuf, rOff), (GLint *)mut_buf_ptr(e, pBuf, pOff));
}
JNIEXPORT jstring JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetString(JNIEnv *e, jclass c, jint name) {
    (void)c; const char *s = (const char *)glGetString((GLenum)name);
    return (*e)->NewStringUTF(e, s ? s : "");
}
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetTexParameterfv(JNIEnv *e, jclass c, jint t, jint pn, jobject buf, jint off) { (void)c; glGetTexParameterfv((GLenum)t, (GLenum)pn, (GLfloat *)mut_buf_ptr(e, buf, off)); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetTexParameteriv(JNIEnv *e, jclass c, jint t, jint pn, jobject buf, jint off) { (void)c; glGetTexParameteriv((GLenum)t, (GLenum)pn, (GLint *)mut_buf_ptr(e, buf, off)); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetUniformfv(JNIEnv *e, jclass c, jint p, jint loc, jobject buf, jint off) { (void)c; glGetUniformfv((GLuint)p, loc, (GLfloat *)mut_buf_ptr(e, buf, off)); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetUniformiv(JNIEnv *e, jclass c, jint p, jint loc, jobject buf, jint off) { (void)c; glGetUniformiv((GLuint)p, loc, (GLint *)mut_buf_ptr(e, buf, off)); }
JNIEXPORT jint JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetUniformLocation(JNIEnv *e, jclass c, jint p, jstring name) {
    (void)c; const char *s = (*e)->GetStringUTFChars(e, name, NULL); jint r = (jint)glGetUniformLocation((GLuint)p, s); (*e)->ReleaseStringUTFChars(e, name, s); return r;
}
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetVertexAttribfv(JNIEnv *e, jclass c, jint idx, jint pn, jobject buf, jint off) { (void)c; glGetVertexAttribfv((GLuint)idx, (GLenum)pn, (GLfloat *)mut_buf_ptr(e, buf, off)); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetVertexAttribiv(JNIEnv *e, jclass c, jint idx, jint pn, jobject buf, jint off) { (void)c; glGetVertexAttribiv((GLuint)idx, (GLenum)pn, (GLint *)mut_buf_ptr(e, buf, off)); }

JNIEXPORT jboolean JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glIsBuffer(JNIEnv *e, jclass c, jint b) { (void)e; (void)c; return glIsBuffer((GLuint)b) ? JNI_TRUE : JNI_FALSE; }
JNIEXPORT jboolean JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glIsEnabled(JNIEnv *e, jclass c, jint cap) { (void)e; (void)c; return glIsEnabled((GLenum)cap) ? JNI_TRUE : JNI_FALSE; }
JNIEXPORT jboolean JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glIsFramebuffer(JNIEnv *e, jclass c, jint fb) { (void)e; (void)c; return glIsFramebuffer((GLuint)fb) ? JNI_TRUE : JNI_FALSE; }
JNIEXPORT jboolean JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glIsProgram(JNIEnv *e, jclass c, jint p) { (void)e; (void)c; return glIsProgram((GLuint)p) ? JNI_TRUE : JNI_FALSE; }
JNIEXPORT jboolean JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glIsRenderbuffer(JNIEnv *e, jclass c, jint rb) { (void)e; (void)c; return glIsRenderbuffer((GLuint)rb) ? JNI_TRUE : JNI_FALSE; }
JNIEXPORT jboolean JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glIsShader(JNIEnv *e, jclass c, jint s) { (void)e; (void)c; return glIsShader((GLuint)s) ? JNI_TRUE : JNI_FALSE; }
JNIEXPORT jboolean JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glIsTexture(JNIEnv *e, jclass c, jint t) { (void)e; (void)c; return glIsTexture((GLuint)t) ? JNI_TRUE : JNI_FALSE; }

JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glLinkProgram(JNIEnv *e, jclass c, jint p) { (void)e; (void)c; glLinkProgram((GLuint)p); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glReleaseShaderCompiler(JNIEnv *e, jclass c) { (void)e; (void)c; glReleaseShaderCompiler(); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glRenderbufferStorage(JNIEnv *e, jclass c, jint t, jint ifmt, jint w, jint h) { (void)e; (void)c; glRenderbufferStorage((GLenum)t, (GLenum)ifmt, w, h); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glSampleCoverage(JNIEnv *e, jclass c, jfloat val, jboolean inv) { (void)e; (void)c; glSampleCoverage(val, inv); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glShaderBinary(JNIEnv *e, jclass c, jint n, jobject sBuf, jint sOff, jint binFmt, jobject binBuf, jint binOff, jint len) {
    (void)c; glShaderBinary(n, (const GLuint *)buf_ptr(e, sBuf, sOff), (GLenum)binFmt, buf_ptr(e, binBuf, binOff), len);
}
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glShaderSource(JNIEnv *e, jclass c, jint shader, jstring src) {
    (void)c;
    if (!src) return;
    const char *s = (*e)->GetStringUTFChars(e, src, NULL);
    if (s) {
        glShaderSource((GLuint)shader, 1, &s, NULL);
        (*e)->ReleaseStringUTFChars(e, src, s);
    }
}
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glStencilFuncSeparate(JNIEnv *e, jclass c, jint face, jint func, jint ref, jint mask) { (void)e; (void)c; glStencilFuncSeparate((GLenum)face, (GLenum)func, ref, (GLuint)mask); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glStencilMaskSeparate(JNIEnv *e, jclass c, jint face, jint mask) { (void)e; (void)c; glStencilMaskSeparate((GLenum)face, (GLuint)mask); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glStencilOpSeparate(JNIEnv *e, jclass c, jint face, jint fail, jint zf, jint zp) { (void)e; (void)c; glStencilOpSeparate((GLenum)face, (GLenum)fail, (GLenum)zf, (GLenum)zp); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glTexParameterfv(JNIEnv *e, jclass c, jint t, jint pn, jobject buf, jint off) { (void)c; glTexParameterfv((GLenum)t, (GLenum)pn, (const GLfloat *)buf_ptr(e, buf, off)); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glTexParameteriv(JNIEnv *e, jclass c, jint t, jint pn, jobject buf, jint off) { (void)c; glTexParameteriv((GLenum)t, (GLenum)pn, (const GLint *)buf_ptr(e, buf, off)); }

JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glUniform1f(JNIEnv *e, jclass c, jint l, jfloat x) { (void)e; (void)c; glUniform1f(l, x); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glUniform1i(JNIEnv *e, jclass c, jint l, jint x) { (void)e; (void)c; glUniform1i(l, x); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glUniform2f(JNIEnv *e, jclass c, jint l, jfloat x, jfloat y) { (void)e; (void)c; glUniform2f(l, x, y); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glUniform2i(JNIEnv *e, jclass c, jint l, jint x, jint y) { (void)e; (void)c; glUniform2i(l, x, y); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glUniform3f(JNIEnv *e, jclass c, jint l, jfloat x, jfloat y, jfloat z) { (void)e; (void)c; glUniform3f(l, x, y, z); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glUniform3i(JNIEnv *e, jclass c, jint l, jint x, jint y, jint z) { (void)e; (void)c; glUniform3i(l, x, y, z); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glUniform4f(JNIEnv *e, jclass c, jint l, jfloat x, jfloat y, jfloat z, jfloat w) { (void)e; (void)c; glUniform4f(l, x, y, z, w); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glUniform4i(JNIEnv *e, jclass c, jint l, jint x, jint y, jint z, jint w) { (void)e; (void)c; glUniform4i(l, x, y, z, w); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glUniform1fv(JNIEnv *e, jclass c, jint l, jint count, jobject buf, jint off) { (void)c; glUniform1fv(l, count, (const GLfloat *)buf_ptr(e, buf, off)); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glUniform1iv(JNIEnv *e, jclass c, jint l, jint count, jobject buf, jint off) { (void)c; glUniform1iv(l, count, (const GLint *)buf_ptr(e, buf, off)); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glUniform2fv(JNIEnv *e, jclass c, jint l, jint count, jobject buf, jint off) { (void)c; glUniform2fv(l, count, (const GLfloat *)buf_ptr(e, buf, off)); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glUniform2iv(JNIEnv *e, jclass c, jint l, jint count, jobject buf, jint off) { (void)c; glUniform2iv(l, count, (const GLint *)buf_ptr(e, buf, off)); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glUniform3fv(JNIEnv *e, jclass c, jint l, jint count, jobject buf, jint off) { (void)c; glUniform3fv(l, count, (const GLfloat *)buf_ptr(e, buf, off)); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glUniform3iv(JNIEnv *e, jclass c, jint l, jint count, jobject buf, jint off) { (void)c; glUniform3iv(l, count, (const GLint *)buf_ptr(e, buf, off)); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glUniform4fv(JNIEnv *e, jclass c, jint l, jint count, jobject buf, jint off) { (void)c; glUniform4fv(l, count, (const GLfloat *)buf_ptr(e, buf, off)); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glUniform4iv(JNIEnv *e, jclass c, jint l, jint count, jobject buf, jint off) { (void)c; glUniform4iv(l, count, (const GLint *)buf_ptr(e, buf, off)); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glUniformMatrix2fv(JNIEnv *e, jclass c, jint l, jint count, jboolean tr, jobject buf, jint off) { (void)c; glUniformMatrix2fv(l, count, tr, (const GLfloat *)buf_ptr(e, buf, off)); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glUniformMatrix3fv(JNIEnv *e, jclass c, jint l, jint count, jboolean tr, jobject buf, jint off) { (void)c; glUniformMatrix3fv(l, count, tr, (const GLfloat *)buf_ptr(e, buf, off)); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glUniformMatrix4fv(JNIEnv *e, jclass c, jint l, jint count, jboolean tr, jobject buf, jint off) { (void)c; glUniformMatrix4fv(l, count, tr, (const GLfloat *)buf_ptr(e, buf, off)); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glUseProgram(JNIEnv *e, jclass c, jint p) { (void)e; (void)c; glUseProgram((GLuint)p); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glValidateProgram(JNIEnv *e, jclass c, jint p) { (void)e; (void)c; glValidateProgram((GLuint)p); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glVertexAttrib1f(JNIEnv *e, jclass c, jint i, jfloat x) { (void)e; (void)c; glVertexAttrib1f((GLuint)i, x); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glVertexAttrib2f(JNIEnv *e, jclass c, jint i, jfloat x, jfloat y) { (void)e; (void)c; glVertexAttrib2f((GLuint)i, x, y); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glVertexAttrib3f(JNIEnv *e, jclass c, jint i, jfloat x, jfloat y, jfloat z) { (void)e; (void)c; glVertexAttrib3f((GLuint)i, x, y, z); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glVertexAttrib4f(JNIEnv *e, jclass c, jint i, jfloat x, jfloat y, jfloat z, jfloat w) { (void)e; (void)c; glVertexAttrib4f((GLuint)i, x, y, z, w); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glVertexAttrib1fv(JNIEnv *e, jclass c, jint i, jobject buf, jint off) { (void)c; glVertexAttrib1fv((GLuint)i, (const GLfloat *)buf_ptr(e, buf, off)); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glVertexAttrib2fv(JNIEnv *e, jclass c, jint i, jobject buf, jint off) { (void)c; glVertexAttrib2fv((GLuint)i, (const GLfloat *)buf_ptr(e, buf, off)); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glVertexAttrib3fv(JNIEnv *e, jclass c, jint i, jobject buf, jint off) { (void)c; glVertexAttrib3fv((GLuint)i, (const GLfloat *)buf_ptr(e, buf, off)); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glVertexAttrib4fv(JNIEnv *e, jclass c, jint i, jobject buf, jint off) { (void)c; glVertexAttrib4fv((GLuint)i, (const GLfloat *)buf_ptr(e, buf, off)); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glVertexAttribPointerBuf(JNIEnv *e, jclass c, jint i, jint size, jint type, jboolean norm, jint stride, jobject buf, jint off) {
    (void)c; glVertexAttribPointer((GLuint)i, size, (GLenum)type, norm, stride, buf_ptr(e, buf, off));
}
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glVertexAttribPointerOff(JNIEnv *e, jclass c, jint i, jint size, jint type, jboolean norm, jint stride, jint ptrOff) {
    (void)e; (void)c; glVertexAttribPointer((GLuint)i, size, (GLenum)type, norm, stride, (const void *)(uintptr_t)(uint32_t)ptrOff);
}

// ---- GLES 3.0 VAO helpers ---------------------------------------------------
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glGenVertexArrays(JNIEnv *e, jclass c, jint n, jobject buf, jint off) { (void)c; glGenVertexArrays(n, (GLuint *)mut_buf_ptr(e, buf, off)); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glBindVertexArray(JNIEnv *e, jclass c, jint arr) { (void)e; (void)c; glBindVertexArray((GLuint)arr); }
JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlGL20Native_glDeleteVertexArrays(JNIEnv *e, jclass c, jint n, jobject buf, jint off) { (void)c; glDeleteVertexArrays(n, (const GLuint *)buf_ptr(e, buf, off)); }
