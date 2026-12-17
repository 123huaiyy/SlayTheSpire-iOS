// Auto-generated explicit JNI RegisterNatives table for all 17 statically-linked LibGDX & iOS bridge classes.
// Bypasses dlopen(NULL, RTLD_FIRST) guest symbol lookup restrictions under LiveContainer on iOS.
#include <jni.h>
#include "sts1_host.h"
#include <stdio.h>

extern void Java_com_badlogic_gdx_graphics_g2d_Gdx2DPixmap_clear(void);
extern void Java_com_badlogic_gdx_graphics_g2d_Gdx2DPixmap_drawCircle(void);
extern void Java_com_badlogic_gdx_graphics_g2d_Gdx2DPixmap_drawLine(void);
extern void Java_com_badlogic_gdx_graphics_g2d_Gdx2DPixmap_drawPixmap(void);
extern void Java_com_badlogic_gdx_graphics_g2d_Gdx2DPixmap_drawRect(void);
extern void Java_com_badlogic_gdx_graphics_g2d_Gdx2DPixmap_fillCircle(void);
extern void Java_com_badlogic_gdx_graphics_g2d_Gdx2DPixmap_fillRect(void);
extern void Java_com_badlogic_gdx_graphics_g2d_Gdx2DPixmap_fillTriangle(void);
extern void Java_com_badlogic_gdx_graphics_g2d_Gdx2DPixmap_free(void);
extern void Java_com_badlogic_gdx_graphics_g2d_Gdx2DPixmap_getFailureReason(void);
extern void Java_com_badlogic_gdx_graphics_g2d_Gdx2DPixmap_getPixel(void);
extern void Java_com_badlogic_gdx_graphics_g2d_Gdx2DPixmap_load(void);
extern void Java_com_badlogic_gdx_graphics_g2d_Gdx2DPixmap_newPixmap(void);
extern void Java_com_badlogic_gdx_graphics_g2d_Gdx2DPixmap_setBlend(void);
extern void Java_com_badlogic_gdx_graphics_g2d_Gdx2DPixmap_setPixel(void);
extern void Java_com_badlogic_gdx_graphics_g2d_Gdx2DPixmap_setScale(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Bitmap_getBuffer(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Bitmap_getNumGray(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Bitmap_getPitch(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Bitmap_getPixelMode(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Bitmap_getRows(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Bitmap_getWidth(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Face_doneFace(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Face_getAscender(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Face_getCharIndex(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Face_getDescender(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Face_getFaceFlags(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Face_getGlyph(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Face_getHeight(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Face_getKerning(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Face_getMaxAdvanceHeight(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Face_getMaxAdvanceWidth(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Face_getNumGlyphs(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Face_getSize(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Face_getStyleFlags(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Face_getUnderlinePosition(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Face_getUnderlineThickness(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Face_hasKerning(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Face_loadChar(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Face_loadGlyph(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Face_selectSize(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Face_setCharSize(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Face_setPixelSizes(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024GlyphMetrics_getHeight(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024GlyphMetrics_getHoriAdvance(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024GlyphMetrics_getHoriBearingX(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024GlyphMetrics_getHoriBearingY(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024GlyphMetrics_getVertAdvance(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024GlyphMetrics_getVertBearingX(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024GlyphMetrics_getVertBearingY(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024GlyphMetrics_getWidth(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024GlyphSlot_getAdvanceX(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024GlyphSlot_getAdvanceY(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024GlyphSlot_getBitmap(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024GlyphSlot_getBitmapLeft(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024GlyphSlot_getBitmapTop(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024GlyphSlot_getFormat(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024GlyphSlot_getGlyph(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024GlyphSlot_getLinearHoriAdvance(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024GlyphSlot_getLinearVertAdvance(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024GlyphSlot_getMetrics(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024GlyphSlot_renderGlyph(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Glyph_done(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Glyph_getBitmap(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Glyph_getLeft(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Glyph_getTop(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Glyph_strokeBorder(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Glyph_toBitmap(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Library_doneFreeType(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Library_newMemoryFace(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Library_strokerNew(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024SizeMetrics_getAscender(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024SizeMetrics_getDescender(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024SizeMetrics_getHeight(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024SizeMetrics_getMaxAdvance(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024SizeMetrics_getXppem(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024SizeMetrics_getXscale(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024SizeMetrics_getYppem(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024SizeMetrics_getYscale(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Size_getMetrics(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Stroker_done(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Stroker_set(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_getLastErrorCode(void);
extern void Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_initFreeTypeJni(void);
extern void Java_com_badlogic_gdx_graphics_glutils_ETC1_decodeImage(void);
extern void Java_com_badlogic_gdx_graphics_glutils_ETC1_encodeImage(void);
extern void Java_com_badlogic_gdx_graphics_glutils_ETC1_encodeImagePKM(void);
extern void Java_com_badlogic_gdx_graphics_glutils_ETC1_formatHeader(void);
extern void Java_com_badlogic_gdx_graphics_glutils_ETC1_getCompressedDataSize(void);
extern void Java_com_badlogic_gdx_graphics_glutils_ETC1_getHeightPKM(void);
extern void Java_com_badlogic_gdx_graphics_glutils_ETC1_getWidthPKM(void);
extern void Java_com_badlogic_gdx_graphics_glutils_ETC1_isValidPKM(void);
extern void Java_com_badlogic_gdx_math_Matrix4_det(void);
extern void Java_com_badlogic_gdx_math_Matrix4_inv(void);
extern void Java_com_badlogic_gdx_math_Matrix4_mul(void);
extern void Java_com_badlogic_gdx_math_Matrix4_mulVec___3F_3F(void);
extern void Java_com_badlogic_gdx_math_Matrix4_mulVec___3F_3FIII(void);
extern void Java_com_badlogic_gdx_math_Matrix4_prj___3F_3F(void);
extern void Java_com_badlogic_gdx_math_Matrix4_prj___3F_3FIII(void);
extern void Java_com_badlogic_gdx_math_Matrix4_rot___3F_3F(void);
extern void Java_com_badlogic_gdx_math_Matrix4_rot___3F_3FIII(void);
extern void Java_com_badlogic_gdx_utils_BufferUtils_clear(void);
extern void Java_com_badlogic_gdx_utils_BufferUtils_copyJni__Ljava_nio_Buffer_2ILjava_nio_Buffer_2II(void);
extern void Java_com_badlogic_gdx_utils_BufferUtils_copyJni___3BILjava_nio_Buffer_2II(void);
extern void Java_com_badlogic_gdx_utils_BufferUtils_copyJni___3CILjava_nio_Buffer_2II(void);
extern void Java_com_badlogic_gdx_utils_BufferUtils_copyJni___3DILjava_nio_Buffer_2II(void);
extern void Java_com_badlogic_gdx_utils_BufferUtils_copyJni___3FILjava_nio_Buffer_2II(void);
extern void Java_com_badlogic_gdx_utils_BufferUtils_copyJni___3FLjava_nio_Buffer_2II(void);
extern void Java_com_badlogic_gdx_utils_BufferUtils_copyJni___3IILjava_nio_Buffer_2II(void);
extern void Java_com_badlogic_gdx_utils_BufferUtils_copyJni___3JILjava_nio_Buffer_2II(void);
extern void Java_com_badlogic_gdx_utils_BufferUtils_copyJni___3SILjava_nio_Buffer_2II(void);
extern void Java_com_badlogic_gdx_utils_BufferUtils_find__Ljava_nio_Buffer_2IILjava_nio_Buffer_2II(void);
extern void Java_com_badlogic_gdx_utils_BufferUtils_find__Ljava_nio_Buffer_2IILjava_nio_Buffer_2IIF(void);
extern void Java_com_badlogic_gdx_utils_BufferUtils_find__Ljava_nio_Buffer_2II_3FII(void);
extern void Java_com_badlogic_gdx_utils_BufferUtils_find__Ljava_nio_Buffer_2II_3FIIF(void);
extern void Java_com_badlogic_gdx_utils_BufferUtils_find___3FIILjava_nio_Buffer_2II(void);
extern void Java_com_badlogic_gdx_utils_BufferUtils_find___3FIILjava_nio_Buffer_2IIF(void);
extern void Java_com_badlogic_gdx_utils_BufferUtils_find___3FII_3FII(void);
extern void Java_com_badlogic_gdx_utils_BufferUtils_find___3FII_3FIIF(void);
extern void Java_com_badlogic_gdx_utils_BufferUtils_freeMemory(void);
extern void Java_com_badlogic_gdx_utils_BufferUtils_getBufferAddress(void);
extern void Java_com_badlogic_gdx_utils_BufferUtils_newDisposableByteBuffer(void);
extern void Java_com_badlogic_gdx_utils_BufferUtils_transformV2M3Jni__Ljava_nio_Buffer_2II_3FI(void);
extern void Java_com_badlogic_gdx_utils_BufferUtils_transformV2M3Jni___3FII_3FI(void);
extern void Java_com_badlogic_gdx_utils_BufferUtils_transformV2M4Jni__Ljava_nio_Buffer_2II_3FI(void);
extern void Java_com_badlogic_gdx_utils_BufferUtils_transformV2M4Jni___3FII_3FI(void);
extern void Java_com_badlogic_gdx_utils_BufferUtils_transformV3M3Jni__Ljava_nio_Buffer_2II_3FI(void);
extern void Java_com_badlogic_gdx_utils_BufferUtils_transformV3M3Jni___3FII_3FI(void);
extern void Java_com_badlogic_gdx_utils_BufferUtils_transformV3M4Jni__Ljava_nio_Buffer_2II_3FI(void);
extern void Java_com_badlogic_gdx_utils_BufferUtils_transformV3M4Jni___3FII_3FI(void);
extern void Java_com_badlogic_gdx_utils_BufferUtils_transformV4M4Jni__Ljava_nio_Buffer_2II_3FI(void);
extern void Java_com_badlogic_gdx_utils_BufferUtils_transformV4M4Jni___3FII_3FI(void);
extern void Java_io_sts1ios_gdx_GdxSdlAudio_nativeAudioDispose(void);
extern void Java_io_sts1ios_gdx_GdxSdlAudio_nativeAudioInit(void);
extern void Java_io_sts1ios_gdx_GdxSdlAudio_nativeAudioPause(void);
extern void Java_io_sts1ios_gdx_GdxSdlAudio_nativeAudioResume(void);
extern void Java_io_sts1ios_gdx_GdxSdlAudio_nativeLoadSound(void);
extern void Java_io_sts1ios_gdx_GdxSdlAudio_nativeMusicClose(void);
extern void Java_io_sts1ios_gdx_GdxSdlAudio_nativeMusicIsPlaying(void);
extern void Java_io_sts1ios_gdx_GdxSdlAudio_nativeMusicPause(void);
extern void Java_io_sts1ios_gdx_GdxSdlAudio_nativeMusicPlay(void);
extern void Java_io_sts1ios_gdx_GdxSdlAudio_nativeMusicSetVolume(void);
extern void Java_io_sts1ios_gdx_GdxSdlAudio_nativeMusicStop(void);
extern void Java_io_sts1ios_gdx_GdxSdlAudio_nativeOpenMusicMemory(void);
extern void Java_io_sts1ios_gdx_GdxSdlAudio_nativePlaySound(void);
extern void Java_io_sts1ios_gdx_GdxSdlAudio_nativeSetSourceLooping(void);
extern void Java_io_sts1ios_gdx_GdxSdlAudio_nativeSetSourcePitch(void);
extern void Java_io_sts1ios_gdx_GdxSdlAudio_nativeSetSourceVolume(void);
extern void Java_io_sts1ios_gdx_GdxSdlAudio_nativeStopAllBuffer(void);
extern void Java_io_sts1ios_gdx_GdxSdlAudio_nativeStopSource(void);
extern void Java_io_sts1ios_gdx_GdxSdlAudio_nativeUnloadSound(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glActiveTexture(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glAttachShader(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glBindAttribLocation(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glBindBuffer(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glBindFramebuffer(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glBindRenderbuffer(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glBindTexture(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glBindVertexArray(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glBlendColor(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glBlendEquation(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glBlendEquationSeparate(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glBlendFunc(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glBlendFuncSeparate(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glBufferData(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glBufferSubData(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glCheckFramebufferStatus(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glClear(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glClearColor(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glClearDepthf(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glClearStencil(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glColorMask(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glCompileShader(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glCompressedTexImage2D(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glCompressedTexSubImage2D(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glCopyTexImage2D(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glCopyTexSubImage2D(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glCreateProgram(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glCreateShader(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glCullFace(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glDeleteBuffer(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glDeleteBuffers(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glDeleteFramebuffer(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glDeleteFramebuffers(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glDeleteProgram(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glDeleteRenderbuffer(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glDeleteRenderbuffers(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glDeleteShader(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glDeleteTexture(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glDeleteTextures(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glDeleteVertexArrays(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glDepthFunc(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glDepthMask(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glDepthRangef(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glDetachShader(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glDisable(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glDisableVertexAttribArray(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glDrawArrays(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glDrawElementsBuf(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glDrawElementsOff(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glEnable(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glEnableVertexAttribArray(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glFinish(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glFlush(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glFramebufferRenderbuffer(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glFramebufferTexture2D(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glFrontFace(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glGenBuffer(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glGenBuffers(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glGenFramebuffer(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glGenFramebuffers(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glGenRenderbuffer(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glGenRenderbuffers(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glGenTexture(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glGenTextures(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glGenVertexArrays(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glGenerateMipmap(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetActiveAttrib(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetActiveUniform(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetAttachedShaders(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetAttribLocation(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetBooleanv(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetBufferParameteriv(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetError(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetFloatv(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetFramebufferAttachmentParameteriv(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetIntegerv(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetProgramInfoLog(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetProgramiv(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetRenderbufferParameteriv(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetShaderInfoLog(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetShaderPrecisionFormat(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetShaderiv(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetString(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetTexParameterfv(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetTexParameteriv(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetUniformLocation(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetUniformfv(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetUniformiv(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetVertexAttribfv(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetVertexAttribiv(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glHint(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glIsBuffer(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glIsEnabled(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glIsFramebuffer(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glIsProgram(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glIsRenderbuffer(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glIsShader(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glIsTexture(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glLineWidth(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glLinkProgram(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glPixelStorei(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glPolygonOffset(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glReadPixels(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glReleaseShaderCompiler(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glRenderbufferStorage(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glSampleCoverage(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glScissor(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glShaderBinary(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glShaderSource(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glStencilFunc(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glStencilFuncSeparate(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glStencilMask(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glStencilMaskSeparate(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glStencilOp(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glStencilOpSeparate(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glTexImage2D(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glTexParameterf(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glTexParameterfv(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glTexParameteri(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glTexParameteriv(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glTexSubImage2D(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glUniform1f(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glUniform1fv(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glUniform1i(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glUniform1iv(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glUniform2f(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glUniform2fv(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glUniform2i(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glUniform2iv(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glUniform3f(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glUniform3fv(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glUniform3i(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glUniform3iv(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glUniform4f(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glUniform4fv(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glUniform4i(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glUniform4iv(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glUniformMatrix2fv(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glUniformMatrix3fv(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glUniformMatrix4fv(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glUseProgram(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glValidateProgram(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glVertexAttrib1f(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glVertexAttrib1fv(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glVertexAttrib2f(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glVertexAttrib2fv(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glVertexAttrib3f(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glVertexAttrib3fv(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glVertexAttrib4f(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glVertexAttrib4fv(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glVertexAttribPointerBuf(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glVertexAttribPointerOff(void);
extern void Java_io_sts1ios_gdx_GdxSdlGL20Native_glViewport(void);
extern void Java_io_sts1ios_gdx_GdxSdlNatives_nativeGetClipboard(void);
extern void Java_io_sts1ios_gdx_GdxSdlNatives_nativeGetDefaultFramebuffer(void);
extern void Java_io_sts1ios_gdx_GdxSdlNatives_nativeGetDisplayScale(void);
extern void Java_io_sts1ios_gdx_GdxSdlNatives_nativeGetDrawableHeight(void);
extern void Java_io_sts1ios_gdx_GdxSdlNatives_nativeGetDrawableWidth(void);
extern void Java_io_sts1ios_gdx_GdxSdlNatives_nativeGetMemoryFootprintBytes(void);
extern void Java_io_sts1ios_gdx_GdxSdlNatives_nativeGetSafeInsets(void);
extern void Java_io_sts1ios_gdx_GdxSdlNatives_nativeHideKeyboard(void);
extern void Java_io_sts1ios_gdx_GdxSdlNatives_nativeInitGlContext(void);
extern void Java_io_sts1ios_gdx_GdxSdlNatives_nativeLog(void);
extern void Java_io_sts1ios_gdx_GdxSdlNatives_nativeMakeGlCurrent(void);
extern void Java_io_sts1ios_gdx_GdxSdlNatives_nativePollEvent(void);
extern void Java_io_sts1ios_gdx_GdxSdlNatives_nativeSetClipboard(void);
extern void Java_io_sts1ios_gdx_GdxSdlNatives_nativeSetLoadingProgress(void);
extern void Java_io_sts1ios_gdx_GdxSdlNatives_nativeShowFatalError(void);
extern void Java_io_sts1ios_gdx_GdxSdlNatives_nativeShowKeyboard(void);
extern void Java_io_sts1ios_gdx_GdxSdlNatives_nativeSwapBuffers(void);
extern void Java_io_sts1ios_gdx_GdxSdlNatives_nativeWaitVsync(void);

static const JNINativeMethod g_methods_0[] = {
    { "nativeInitGlContext", "()I", (void *)&Java_io_sts1ios_gdx_GdxSdlNatives_nativeInitGlContext },
    { "nativeMakeGlCurrent", "()I", (void *)&Java_io_sts1ios_gdx_GdxSdlNatives_nativeMakeGlCurrent },
    { "nativeSwapBuffers", "()V", (void *)&Java_io_sts1ios_gdx_GdxSdlNatives_nativeSwapBuffers },
    { "nativeWaitVsync", "()V", (void *)&Java_io_sts1ios_gdx_GdxSdlNatives_nativeWaitVsync },
    { "nativeGetDrawableWidth", "()I", (void *)&Java_io_sts1ios_gdx_GdxSdlNatives_nativeGetDrawableWidth },
    { "nativeGetDrawableHeight", "()I", (void *)&Java_io_sts1ios_gdx_GdxSdlNatives_nativeGetDrawableHeight },
    { "nativeGetDisplayScale", "()F", (void *)&Java_io_sts1ios_gdx_GdxSdlNatives_nativeGetDisplayScale },
    { "nativeGetSafeInsets", "([I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlNatives_nativeGetSafeInsets },
    { "nativeGetDefaultFramebuffer", "()I", (void *)&Java_io_sts1ios_gdx_GdxSdlNatives_nativeGetDefaultFramebuffer },
    { "nativePollEvent", "([I[F)Z", (void *)&Java_io_sts1ios_gdx_GdxSdlNatives_nativePollEvent },
    { "nativeShowKeyboard", "(Ljava/lang/String;)V", (void *)&Java_io_sts1ios_gdx_GdxSdlNatives_nativeShowKeyboard },
    { "nativeHideKeyboard", "()V", (void *)&Java_io_sts1ios_gdx_GdxSdlNatives_nativeHideKeyboard },
    { "nativeGetClipboard", "()Ljava/lang/String;", (void *)&Java_io_sts1ios_gdx_GdxSdlNatives_nativeGetClipboard },
    { "nativeSetClipboard", "(Ljava/lang/String;)V", (void *)&Java_io_sts1ios_gdx_GdxSdlNatives_nativeSetClipboard },
    { "nativeSetLoadingProgress", "(ILjava/lang/String;)V", (void *)&Java_io_sts1ios_gdx_GdxSdlNatives_nativeSetLoadingProgress },
    { "nativeShowFatalError", "(Ljava/lang/String;Ljava/lang/String;)V", (void *)&Java_io_sts1ios_gdx_GdxSdlNatives_nativeShowFatalError },
    { "nativeLog", "(Ljava/lang/String;)V", (void *)&Java_io_sts1ios_gdx_GdxSdlNatives_nativeLog },
    { "nativeGetMemoryFootprintBytes", "()J", (void *)&Java_io_sts1ios_gdx_GdxSdlNatives_nativeGetMemoryFootprintBytes },
};

static const JNINativeMethod g_methods_1[] = {
    { "glActiveTexture", "(I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glActiveTexture },
    { "glBindTexture", "(II)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glBindTexture },
    { "glBlendFunc", "(II)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glBlendFunc },
    { "glClear", "(I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glClear },
    { "glClearColor", "(FFFF)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glClearColor },
    { "glClearDepthf", "(F)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glClearDepthf },
    { "glClearStencil", "(I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glClearStencil },
    { "glColorMask", "(ZZZZ)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glColorMask },
    { "glCompressedTexImage2D", "(IIIIIIILjava/nio/Buffer;I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glCompressedTexImage2D },
    { "glCompressedTexSubImage2D", "(IIIIIIIILjava/nio/Buffer;I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glCompressedTexSubImage2D },
    { "glCopyTexImage2D", "(IIIIIIII)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glCopyTexImage2D },
    { "glCopyTexSubImage2D", "(IIIIIIII)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glCopyTexSubImage2D },
    { "glCullFace", "(I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glCullFace },
    { "glDeleteTextures", "(ILjava/nio/Buffer;I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glDeleteTextures },
    { "glDeleteTexture", "(I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glDeleteTexture },
    { "glDepthFunc", "(I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glDepthFunc },
    { "glDepthMask", "(Z)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glDepthMask },
    { "glDepthRangef", "(FF)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glDepthRangef },
    { "glDisable", "(I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glDisable },
    { "glDrawArrays", "(III)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glDrawArrays },
    { "glDrawElementsBuf", "(IIILjava/nio/Buffer;I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glDrawElementsBuf },
    { "glDrawElementsOff", "(IIII)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glDrawElementsOff },
    { "glEnable", "(I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glEnable },
    { "glFinish", "()V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glFinish },
    { "glFlush", "()V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glFlush },
    { "glFrontFace", "(I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glFrontFace },
    { "glGenTextures", "(ILjava/nio/Buffer;I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glGenTextures },
    { "glGenTexture", "()I", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glGenTexture },
    { "glGetError", "()I", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetError },
    { "glGetIntegerv", "(ILjava/nio/Buffer;I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetIntegerv },
    { "glGetString", "(I)Ljava/lang/String;", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetString },
    { "glHint", "(II)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glHint },
    { "glLineWidth", "(F)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glLineWidth },
    { "glPixelStorei", "(II)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glPixelStorei },
    { "glPolygonOffset", "(FF)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glPolygonOffset },
    { "glReadPixels", "(IIIIIILjava/nio/Buffer;I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glReadPixels },
    { "glScissor", "(IIII)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glScissor },
    { "glStencilFunc", "(III)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glStencilFunc },
    { "glStencilMask", "(I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glStencilMask },
    { "glStencilOp", "(III)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glStencilOp },
    { "glTexImage2D", "(IIIIIIIILjava/nio/Buffer;I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glTexImage2D },
    { "glTexParameterf", "(IIF)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glTexParameterf },
    { "glTexSubImage2D", "(IIIIIIIILjava/nio/Buffer;I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glTexSubImage2D },
    { "glViewport", "(IIII)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glViewport },
    { "glAttachShader", "(II)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glAttachShader },
    { "glBindAttribLocation", "(IILjava/lang/String;)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glBindAttribLocation },
    { "glBindBuffer", "(II)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glBindBuffer },
    { "glBindFramebuffer", "(II)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glBindFramebuffer },
    { "glBindRenderbuffer", "(II)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glBindRenderbuffer },
    { "glBlendColor", "(FFFF)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glBlendColor },
    { "glBlendEquation", "(I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glBlendEquation },
    { "glBlendEquationSeparate", "(II)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glBlendEquationSeparate },
    { "glBlendFuncSeparate", "(IIII)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glBlendFuncSeparate },
    { "glBufferData", "(IILjava/nio/Buffer;II)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glBufferData },
    { "glBufferSubData", "(IIILjava/nio/Buffer;I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glBufferSubData },
    { "glCheckFramebufferStatus", "(I)I", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glCheckFramebufferStatus },
    { "glCompileShader", "(I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glCompileShader },
    { "glCreateProgram", "()I", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glCreateProgram },
    { "glCreateShader", "(I)I", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glCreateShader },
    { "glDeleteBuffer", "(I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glDeleteBuffer },
    { "glDeleteBuffers", "(ILjava/nio/Buffer;I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glDeleteBuffers },
    { "glDeleteFramebuffer", "(I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glDeleteFramebuffer },
    { "glDeleteFramebuffers", "(ILjava/nio/Buffer;I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glDeleteFramebuffers },
    { "glDeleteProgram", "(I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glDeleteProgram },
    { "glDeleteRenderbuffer", "(I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glDeleteRenderbuffer },
    { "glDeleteRenderbuffers", "(ILjava/nio/Buffer;I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glDeleteRenderbuffers },
    { "glDeleteShader", "(I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glDeleteShader },
    { "glDetachShader", "(II)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glDetachShader },
    { "glDisableVertexAttribArray", "(I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glDisableVertexAttribArray },
    { "glEnableVertexAttribArray", "(I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glEnableVertexAttribArray },
    { "glFramebufferRenderbuffer", "(IIII)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glFramebufferRenderbuffer },
    { "glFramebufferTexture2D", "(IIIII)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glFramebufferTexture2D },
    { "glGenBuffer", "()I", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glGenBuffer },
    { "glGenBuffers", "(ILjava/nio/Buffer;I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glGenBuffers },
    { "glGenerateMipmap", "(I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glGenerateMipmap },
    { "glGenFramebuffer", "()I", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glGenFramebuffer },
    { "glGenFramebuffers", "(ILjava/nio/Buffer;I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glGenFramebuffers },
    { "glGenRenderbuffer", "()I", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glGenRenderbuffer },
    { "glGenRenderbuffers", "(ILjava/nio/Buffer;I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glGenRenderbuffers },
    { "glGetActiveAttrib", "(IILjava/nio/Buffer;ILjava/nio/Buffer;I)Ljava/lang/String;", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetActiveAttrib },
    { "glGetActiveUniform", "(IILjava/nio/Buffer;ILjava/nio/Buffer;I)Ljava/lang/String;", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetActiveUniform },
    { "glGetAttachedShaders", "(IILjava/nio/Buffer;ILjava/nio/Buffer;I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetAttachedShaders },
    { "glGetAttribLocation", "(ILjava/lang/String;)I", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetAttribLocation },
    { "glGetBooleanv", "(ILjava/nio/Buffer;I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetBooleanv },
    { "glGetBufferParameteriv", "(IILjava/nio/Buffer;I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetBufferParameteriv },
    { "glGetFloatv", "(ILjava/nio/Buffer;I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetFloatv },
    { "glGetFramebufferAttachmentParameteriv", "(IIILjava/nio/Buffer;I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetFramebufferAttachmentParameteriv },
    { "glGetProgramiv", "(IILjava/nio/Buffer;I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetProgramiv },
    { "glGetProgramInfoLog", "(I)Ljava/lang/String;", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetProgramInfoLog },
    { "glGetRenderbufferParameteriv", "(IILjava/nio/Buffer;I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetRenderbufferParameteriv },
    { "glGetShaderiv", "(IILjava/nio/Buffer;I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetShaderiv },
    { "glGetShaderInfoLog", "(I)Ljava/lang/String;", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetShaderInfoLog },
    { "glGetShaderPrecisionFormat", "(IILjava/nio/Buffer;ILjava/nio/Buffer;I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetShaderPrecisionFormat },
    { "glGetTexParameterfv", "(IILjava/nio/Buffer;I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetTexParameterfv },
    { "glGetTexParameteriv", "(IILjava/nio/Buffer;I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetTexParameteriv },
    { "glGetUniformfv", "(IILjava/nio/Buffer;I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetUniformfv },
    { "glGetUniformiv", "(IILjava/nio/Buffer;I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetUniformiv },
    { "glGetUniformLocation", "(ILjava/lang/String;)I", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetUniformLocation },
    { "glGetVertexAttribfv", "(IILjava/nio/Buffer;I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetVertexAttribfv },
    { "glGetVertexAttribiv", "(IILjava/nio/Buffer;I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glGetVertexAttribiv },
    { "glIsBuffer", "(I)Z", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glIsBuffer },
    { "glIsEnabled", "(I)Z", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glIsEnabled },
    { "glIsFramebuffer", "(I)Z", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glIsFramebuffer },
    { "glIsProgram", "(I)Z", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glIsProgram },
    { "glIsRenderbuffer", "(I)Z", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glIsRenderbuffer },
    { "glIsShader", "(I)Z", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glIsShader },
    { "glIsTexture", "(I)Z", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glIsTexture },
    { "glLinkProgram", "(I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glLinkProgram },
    { "glReleaseShaderCompiler", "()V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glReleaseShaderCompiler },
    { "glRenderbufferStorage", "(IIII)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glRenderbufferStorage },
    { "glSampleCoverage", "(FZ)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glSampleCoverage },
    { "glShaderBinary", "(ILjava/nio/Buffer;IILjava/nio/Buffer;II)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glShaderBinary },
    { "glShaderSource", "(ILjava/lang/String;)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glShaderSource },
    { "glStencilFuncSeparate", "(IIII)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glStencilFuncSeparate },
    { "glStencilMaskSeparate", "(II)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glStencilMaskSeparate },
    { "glStencilOpSeparate", "(IIII)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glStencilOpSeparate },
    { "glTexParameterfv", "(IILjava/nio/Buffer;I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glTexParameterfv },
    { "glTexParameteri", "(III)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glTexParameteri },
    { "glTexParameteriv", "(IILjava/nio/Buffer;I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glTexParameteriv },
    { "glUniform1f", "(IF)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glUniform1f },
    { "glUniform1fv", "(IILjava/nio/Buffer;I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glUniform1fv },
    { "glUniform1i", "(II)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glUniform1i },
    { "glUniform1iv", "(IILjava/nio/Buffer;I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glUniform1iv },
    { "glUniform2f", "(IFF)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glUniform2f },
    { "glUniform2fv", "(IILjava/nio/Buffer;I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glUniform2fv },
    { "glUniform2i", "(III)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glUniform2i },
    { "glUniform2iv", "(IILjava/nio/Buffer;I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glUniform2iv },
    { "glUniform3f", "(IFFF)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glUniform3f },
    { "glUniform3fv", "(IILjava/nio/Buffer;I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glUniform3fv },
    { "glUniform3i", "(IIII)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glUniform3i },
    { "glUniform3iv", "(IILjava/nio/Buffer;I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glUniform3iv },
    { "glUniform4f", "(IFFFF)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glUniform4f },
    { "glUniform4fv", "(IILjava/nio/Buffer;I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glUniform4fv },
    { "glUniform4i", "(IIIII)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glUniform4i },
    { "glUniform4iv", "(IILjava/nio/Buffer;I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glUniform4iv },
    { "glUniformMatrix2fv", "(IIZLjava/nio/Buffer;I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glUniformMatrix2fv },
    { "glUniformMatrix3fv", "(IIZLjava/nio/Buffer;I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glUniformMatrix3fv },
    { "glUniformMatrix4fv", "(IIZLjava/nio/Buffer;I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glUniformMatrix4fv },
    { "glUseProgram", "(I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glUseProgram },
    { "glValidateProgram", "(I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glValidateProgram },
    { "glVertexAttrib1f", "(IF)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glVertexAttrib1f },
    { "glVertexAttrib1fv", "(ILjava/nio/Buffer;I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glVertexAttrib1fv },
    { "glVertexAttrib2f", "(IFF)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glVertexAttrib2f },
    { "glVertexAttrib2fv", "(ILjava/nio/Buffer;I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glVertexAttrib2fv },
    { "glVertexAttrib3f", "(IFFF)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glVertexAttrib3f },
    { "glVertexAttrib3fv", "(ILjava/nio/Buffer;I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glVertexAttrib3fv },
    { "glVertexAttrib4f", "(IFFFF)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glVertexAttrib4f },
    { "glVertexAttrib4fv", "(ILjava/nio/Buffer;I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glVertexAttrib4fv },
    { "glVertexAttribPointerBuf", "(IIIZILjava/nio/Buffer;I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glVertexAttribPointerBuf },
    { "glVertexAttribPointerOff", "(IIIZII)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glVertexAttribPointerOff },
    { "glGenVertexArrays", "(ILjava/nio/Buffer;I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glGenVertexArrays },
    { "glBindVertexArray", "(I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glBindVertexArray },
    { "glDeleteVertexArrays", "(ILjava/nio/Buffer;I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlGL20Native_glDeleteVertexArrays },
};

static const JNINativeMethod g_methods_2[] = {
    { "nativeAudioInit", "()Z", (void *)&Java_io_sts1ios_gdx_GdxSdlAudio_nativeAudioInit },
    { "nativeAudioPause", "()V", (void *)&Java_io_sts1ios_gdx_GdxSdlAudio_nativeAudioPause },
    { "nativeAudioResume", "()V", (void *)&Java_io_sts1ios_gdx_GdxSdlAudio_nativeAudioResume },
    { "nativeAudioDispose", "()V", (void *)&Java_io_sts1ios_gdx_GdxSdlAudio_nativeAudioDispose },
    { "nativeLoadSound", "([BI)I", (void *)&Java_io_sts1ios_gdx_GdxSdlAudio_nativeLoadSound },
    { "nativeUnloadSound", "(I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlAudio_nativeUnloadSound },
    { "nativePlaySound", "(IFFFZ)J", (void *)&Java_io_sts1ios_gdx_GdxSdlAudio_nativePlaySound },
    { "nativeStopSource", "(J)V", (void *)&Java_io_sts1ios_gdx_GdxSdlAudio_nativeStopSource },
    { "nativeStopAllBuffer", "(I)V", (void *)&Java_io_sts1ios_gdx_GdxSdlAudio_nativeStopAllBuffer },
    { "nativeSetSourceVolume", "(JF)V", (void *)&Java_io_sts1ios_gdx_GdxSdlAudio_nativeSetSourceVolume },
    { "nativeSetSourcePitch", "(JF)V", (void *)&Java_io_sts1ios_gdx_GdxSdlAudio_nativeSetSourcePitch },
    { "nativeSetSourceLooping", "(JZ)V", (void *)&Java_io_sts1ios_gdx_GdxSdlAudio_nativeSetSourceLooping },
    { "nativeOpenMusicMemory", "([BI)J", (void *)&Java_io_sts1ios_gdx_GdxSdlAudio_nativeOpenMusicMemory },
    { "nativeMusicPlay", "(JZF)V", (void *)&Java_io_sts1ios_gdx_GdxSdlAudio_nativeMusicPlay },
    { "nativeMusicPause", "(J)V", (void *)&Java_io_sts1ios_gdx_GdxSdlAudio_nativeMusicPause },
    { "nativeMusicStop", "(J)V", (void *)&Java_io_sts1ios_gdx_GdxSdlAudio_nativeMusicStop },
    { "nativeMusicSetVolume", "(JF)V", (void *)&Java_io_sts1ios_gdx_GdxSdlAudio_nativeMusicSetVolume },
    { "nativeMusicIsPlaying", "(J)Z", (void *)&Java_io_sts1ios_gdx_GdxSdlAudio_nativeMusicIsPlaying },
    { "nativeMusicClose", "(J)V", (void *)&Java_io_sts1ios_gdx_GdxSdlAudio_nativeMusicClose },
};

static const JNINativeMethod g_methods_3[] = {
    { "load", "([J[BII)Ljava/nio/ByteBuffer;", (void *)&Java_com_badlogic_gdx_graphics_g2d_Gdx2DPixmap_load },
    { "newPixmap", "([JIII)Ljava/nio/ByteBuffer;", (void *)&Java_com_badlogic_gdx_graphics_g2d_Gdx2DPixmap_newPixmap },
    { "free", "(J)V", (void *)&Java_com_badlogic_gdx_graphics_g2d_Gdx2DPixmap_free },
    { "clear", "(JI)V", (void *)&Java_com_badlogic_gdx_graphics_g2d_Gdx2DPixmap_clear },
    { "setPixel", "(JIII)V", (void *)&Java_com_badlogic_gdx_graphics_g2d_Gdx2DPixmap_setPixel },
    { "getPixel", "(JII)I", (void *)&Java_com_badlogic_gdx_graphics_g2d_Gdx2DPixmap_getPixel },
    { "drawLine", "(JIIIII)V", (void *)&Java_com_badlogic_gdx_graphics_g2d_Gdx2DPixmap_drawLine },
    { "drawRect", "(JIIIII)V", (void *)&Java_com_badlogic_gdx_graphics_g2d_Gdx2DPixmap_drawRect },
    { "drawCircle", "(JIIII)V", (void *)&Java_com_badlogic_gdx_graphics_g2d_Gdx2DPixmap_drawCircle },
    { "fillRect", "(JIIIII)V", (void *)&Java_com_badlogic_gdx_graphics_g2d_Gdx2DPixmap_fillRect },
    { "fillCircle", "(JIIII)V", (void *)&Java_com_badlogic_gdx_graphics_g2d_Gdx2DPixmap_fillCircle },
    { "fillTriangle", "(JIIIIIII)V", (void *)&Java_com_badlogic_gdx_graphics_g2d_Gdx2DPixmap_fillTriangle },
    { "drawPixmap", "(JJIIIIIIII)V", (void *)&Java_com_badlogic_gdx_graphics_g2d_Gdx2DPixmap_drawPixmap },
    { "setBlend", "(I)V", (void *)&Java_com_badlogic_gdx_graphics_g2d_Gdx2DPixmap_setBlend },
    { "setScale", "(I)V", (void *)&Java_com_badlogic_gdx_graphics_g2d_Gdx2DPixmap_setScale },
    { "getFailureReason", "()Ljava/lang/String;", (void *)&Java_com_badlogic_gdx_graphics_g2d_Gdx2DPixmap_getFailureReason },
};

static const JNINativeMethod g_methods_4[] = {
    { "getLastErrorCode", "()I", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_getLastErrorCode },
    { "initFreeTypeJni", "()J", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_initFreeTypeJni },
};

static const JNINativeMethod g_methods_5[] = {
    { "getRows", "(J)I", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Bitmap_getRows },
    { "getWidth", "(J)I", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Bitmap_getWidth },
    { "getPitch", "(J)I", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Bitmap_getPitch },
    { "getBuffer", "(J)Ljava/nio/ByteBuffer;", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Bitmap_getBuffer },
    { "getNumGray", "(J)I", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Bitmap_getNumGray },
    { "getPixelMode", "(J)I", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Bitmap_getPixelMode },
};

static const JNINativeMethod g_methods_6[] = {
    { "doneFace", "(J)V", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Face_doneFace },
    { "getFaceFlags", "(J)I", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Face_getFaceFlags },
    { "getStyleFlags", "(J)I", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Face_getStyleFlags },
    { "getNumGlyphs", "(J)I", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Face_getNumGlyphs },
    { "getAscender", "(J)I", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Face_getAscender },
    { "getDescender", "(J)I", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Face_getDescender },
    { "getHeight", "(J)I", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Face_getHeight },
    { "getMaxAdvanceWidth", "(J)I", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Face_getMaxAdvanceWidth },
    { "getMaxAdvanceHeight", "(J)I", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Face_getMaxAdvanceHeight },
    { "getUnderlinePosition", "(J)I", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Face_getUnderlinePosition },
    { "getUnderlineThickness", "(J)I", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Face_getUnderlineThickness },
    { "selectSize", "(JI)Z", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Face_selectSize },
    { "setCharSize", "(JIIII)Z", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Face_setCharSize },
    { "setPixelSizes", "(JII)Z", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Face_setPixelSizes },
    { "loadGlyph", "(JII)Z", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Face_loadGlyph },
    { "loadChar", "(JII)Z", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Face_loadChar },
    { "getGlyph", "(J)J", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Face_getGlyph },
    { "getSize", "(J)J", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Face_getSize },
    { "hasKerning", "(J)Z", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Face_hasKerning },
    { "getKerning", "(JIII)I", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Face_getKerning },
    { "getCharIndex", "(JI)I", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Face_getCharIndex },
};

static const JNINativeMethod g_methods_7[] = {
    { "done", "(J)V", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Glyph_done },
    { "strokeBorder", "(JJZ)J", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Glyph_strokeBorder },
    { "toBitmap", "(JI)J", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Glyph_toBitmap },
    { "getBitmap", "(J)J", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Glyph_getBitmap },
    { "getLeft", "(J)I", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Glyph_getLeft },
    { "getTop", "(J)I", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Glyph_getTop },
};

static const JNINativeMethod g_methods_8[] = {
    { "getWidth", "(J)I", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024GlyphMetrics_getWidth },
    { "getHeight", "(J)I", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024GlyphMetrics_getHeight },
    { "getHoriBearingX", "(J)I", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024GlyphMetrics_getHoriBearingX },
    { "getHoriBearingY", "(J)I", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024GlyphMetrics_getHoriBearingY },
    { "getHoriAdvance", "(J)I", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024GlyphMetrics_getHoriAdvance },
    { "getVertBearingX", "(J)I", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024GlyphMetrics_getVertBearingX },
    { "getVertBearingY", "(J)I", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024GlyphMetrics_getVertBearingY },
    { "getVertAdvance", "(J)I", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024GlyphMetrics_getVertAdvance },
};

static const JNINativeMethod g_methods_9[] = {
    { "getMetrics", "(J)J", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024GlyphSlot_getMetrics },
    { "getLinearHoriAdvance", "(J)I", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024GlyphSlot_getLinearHoriAdvance },
    { "getLinearVertAdvance", "(J)I", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024GlyphSlot_getLinearVertAdvance },
    { "getAdvanceX", "(J)I", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024GlyphSlot_getAdvanceX },
    { "getAdvanceY", "(J)I", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024GlyphSlot_getAdvanceY },
    { "getFormat", "(J)I", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024GlyphSlot_getFormat },
    { "getBitmap", "(J)J", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024GlyphSlot_getBitmap },
    { "getBitmapLeft", "(J)I", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024GlyphSlot_getBitmapLeft },
    { "getBitmapTop", "(J)I", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024GlyphSlot_getBitmapTop },
    { "renderGlyph", "(JI)Z", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024GlyphSlot_renderGlyph },
    { "getGlyph", "(J)J", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024GlyphSlot_getGlyph },
};

static const JNINativeMethod g_methods_10[] = {
    { "doneFreeType", "(J)V", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Library_doneFreeType },
    { "newMemoryFace", "(JLjava/nio/ByteBuffer;II)J", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Library_newMemoryFace },
    { "strokerNew", "(J)J", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Library_strokerNew },
};

static const JNINativeMethod g_methods_11[] = {
    { "getMetrics", "(J)J", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Size_getMetrics },
};

static const JNINativeMethod g_methods_12[] = {
    { "getXppem", "(J)I", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024SizeMetrics_getXppem },
    { "getYppem", "(J)I", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024SizeMetrics_getYppem },
    { "getXscale", "(J)I", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024SizeMetrics_getXscale },
    { "getYscale", "(J)I", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024SizeMetrics_getYscale },
    { "getAscender", "(J)I", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024SizeMetrics_getAscender },
    { "getDescender", "(J)I", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024SizeMetrics_getDescender },
    { "getHeight", "(J)I", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024SizeMetrics_getHeight },
    { "getMaxAdvance", "(J)I", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024SizeMetrics_getMaxAdvance },
};

static const JNINativeMethod g_methods_13[] = {
    { "set", "(JIIII)V", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Stroker_set },
    { "done", "(J)V", (void *)&Java_com_badlogic_gdx_graphics_g2d_freetype_FreeType_00024Stroker_done },
};

static const JNINativeMethod g_methods_14[] = {
    { "getCompressedDataSize", "(II)I", (void *)&Java_com_badlogic_gdx_graphics_glutils_ETC1_getCompressedDataSize },
    { "formatHeader", "(Ljava/nio/ByteBuffer;III)V", (void *)&Java_com_badlogic_gdx_graphics_glutils_ETC1_formatHeader },
    { "getWidthPKM", "(Ljava/nio/ByteBuffer;I)I", (void *)&Java_com_badlogic_gdx_graphics_glutils_ETC1_getWidthPKM },
    { "getHeightPKM", "(Ljava/nio/ByteBuffer;I)I", (void *)&Java_com_badlogic_gdx_graphics_glutils_ETC1_getHeightPKM },
    { "isValidPKM", "(Ljava/nio/ByteBuffer;I)Z", (void *)&Java_com_badlogic_gdx_graphics_glutils_ETC1_isValidPKM },
    { "decodeImage", "(Ljava/nio/ByteBuffer;ILjava/nio/ByteBuffer;IIII)V", (void *)&Java_com_badlogic_gdx_graphics_glutils_ETC1_decodeImage },
    { "encodeImage", "(Ljava/nio/ByteBuffer;IIII)Ljava/nio/ByteBuffer;", (void *)&Java_com_badlogic_gdx_graphics_glutils_ETC1_encodeImage },
    { "encodeImagePKM", "(Ljava/nio/ByteBuffer;IIII)Ljava/nio/ByteBuffer;", (void *)&Java_com_badlogic_gdx_graphics_glutils_ETC1_encodeImagePKM },
};

static const JNINativeMethod g_methods_15[] = {
    { "mul", "([F[F)V", (void *)&Java_com_badlogic_gdx_math_Matrix4_mul },
    { "mulVec", "([F[F)V", (void *)&Java_com_badlogic_gdx_math_Matrix4_mulVec___3F_3F },
    { "mulVec", "([F[FIII)V", (void *)&Java_com_badlogic_gdx_math_Matrix4_mulVec___3F_3FIII },
    { "prj", "([F[F)V", (void *)&Java_com_badlogic_gdx_math_Matrix4_prj___3F_3F },
    { "prj", "([F[FIII)V", (void *)&Java_com_badlogic_gdx_math_Matrix4_prj___3F_3FIII },
    { "rot", "([F[F)V", (void *)&Java_com_badlogic_gdx_math_Matrix4_rot___3F_3F },
    { "rot", "([F[FIII)V", (void *)&Java_com_badlogic_gdx_math_Matrix4_rot___3F_3FIII },
    { "inv", "([F)Z", (void *)&Java_com_badlogic_gdx_math_Matrix4_inv },
    { "det", "([F)F", (void *)&Java_com_badlogic_gdx_math_Matrix4_det },
};

static const JNINativeMethod g_methods_16[] = {
    { "freeMemory", "(Ljava/nio/ByteBuffer;)V", (void *)&Java_com_badlogic_gdx_utils_BufferUtils_freeMemory },
    { "newDisposableByteBuffer", "(I)Ljava/nio/ByteBuffer;", (void *)&Java_com_badlogic_gdx_utils_BufferUtils_newDisposableByteBuffer },
    { "getBufferAddress", "(Ljava/nio/Buffer;)J", (void *)&Java_com_badlogic_gdx_utils_BufferUtils_getBufferAddress },
    { "clear", "(Ljava/nio/ByteBuffer;I)V", (void *)&Java_com_badlogic_gdx_utils_BufferUtils_clear },
    { "copyJni", "([FLjava/nio/Buffer;II)V", (void *)&Java_com_badlogic_gdx_utils_BufferUtils_copyJni___3FLjava_nio_Buffer_2II },
    { "copyJni", "([BILjava/nio/Buffer;II)V", (void *)&Java_com_badlogic_gdx_utils_BufferUtils_copyJni___3BILjava_nio_Buffer_2II },
    { "copyJni", "([CILjava/nio/Buffer;II)V", (void *)&Java_com_badlogic_gdx_utils_BufferUtils_copyJni___3CILjava_nio_Buffer_2II },
    { "copyJni", "([SILjava/nio/Buffer;II)V", (void *)&Java_com_badlogic_gdx_utils_BufferUtils_copyJni___3SILjava_nio_Buffer_2II },
    { "copyJni", "([IILjava/nio/Buffer;II)V", (void *)&Java_com_badlogic_gdx_utils_BufferUtils_copyJni___3IILjava_nio_Buffer_2II },
    { "copyJni", "([JILjava/nio/Buffer;II)V", (void *)&Java_com_badlogic_gdx_utils_BufferUtils_copyJni___3JILjava_nio_Buffer_2II },
    { "copyJni", "([FILjava/nio/Buffer;II)V", (void *)&Java_com_badlogic_gdx_utils_BufferUtils_copyJni___3FILjava_nio_Buffer_2II },
    { "copyJni", "([DILjava/nio/Buffer;II)V", (void *)&Java_com_badlogic_gdx_utils_BufferUtils_copyJni___3DILjava_nio_Buffer_2II },
    { "copyJni", "(Ljava/nio/Buffer;ILjava/nio/Buffer;II)V", (void *)&Java_com_badlogic_gdx_utils_BufferUtils_copyJni__Ljava_nio_Buffer_2ILjava_nio_Buffer_2II },
    { "transformV4M4Jni", "(Ljava/nio/Buffer;II[FI)V", (void *)&Java_com_badlogic_gdx_utils_BufferUtils_transformV4M4Jni__Ljava_nio_Buffer_2II_3FI },
    { "transformV4M4Jni", "([FII[FI)V", (void *)&Java_com_badlogic_gdx_utils_BufferUtils_transformV4M4Jni___3FII_3FI },
    { "transformV3M4Jni", "(Ljava/nio/Buffer;II[FI)V", (void *)&Java_com_badlogic_gdx_utils_BufferUtils_transformV3M4Jni__Ljava_nio_Buffer_2II_3FI },
    { "transformV3M4Jni", "([FII[FI)V", (void *)&Java_com_badlogic_gdx_utils_BufferUtils_transformV3M4Jni___3FII_3FI },
    { "transformV2M4Jni", "(Ljava/nio/Buffer;II[FI)V", (void *)&Java_com_badlogic_gdx_utils_BufferUtils_transformV2M4Jni__Ljava_nio_Buffer_2II_3FI },
    { "transformV2M4Jni", "([FII[FI)V", (void *)&Java_com_badlogic_gdx_utils_BufferUtils_transformV2M4Jni___3FII_3FI },
    { "transformV3M3Jni", "(Ljava/nio/Buffer;II[FI)V", (void *)&Java_com_badlogic_gdx_utils_BufferUtils_transformV3M3Jni__Ljava_nio_Buffer_2II_3FI },
    { "transformV3M3Jni", "([FII[FI)V", (void *)&Java_com_badlogic_gdx_utils_BufferUtils_transformV3M3Jni___3FII_3FI },
    { "transformV2M3Jni", "(Ljava/nio/Buffer;II[FI)V", (void *)&Java_com_badlogic_gdx_utils_BufferUtils_transformV2M3Jni__Ljava_nio_Buffer_2II_3FI },
    { "transformV2M3Jni", "([FII[FI)V", (void *)&Java_com_badlogic_gdx_utils_BufferUtils_transformV2M3Jni___3FII_3FI },
    { "find", "(Ljava/nio/Buffer;IILjava/nio/Buffer;II)J", (void *)&Java_com_badlogic_gdx_utils_BufferUtils_find__Ljava_nio_Buffer_2IILjava_nio_Buffer_2II },
    { "find", "([FIILjava/nio/Buffer;II)J", (void *)&Java_com_badlogic_gdx_utils_BufferUtils_find___3FIILjava_nio_Buffer_2II },
    { "find", "(Ljava/nio/Buffer;II[FII)J", (void *)&Java_com_badlogic_gdx_utils_BufferUtils_find__Ljava_nio_Buffer_2II_3FII },
    { "find", "([FII[FII)J", (void *)&Java_com_badlogic_gdx_utils_BufferUtils_find___3FII_3FII },
    { "find", "(Ljava/nio/Buffer;IILjava/nio/Buffer;IIF)J", (void *)&Java_com_badlogic_gdx_utils_BufferUtils_find__Ljava_nio_Buffer_2IILjava_nio_Buffer_2IIF },
    { "find", "([FIILjava/nio/Buffer;IIF)J", (void *)&Java_com_badlogic_gdx_utils_BufferUtils_find___3FIILjava_nio_Buffer_2IIF },
    { "find", "(Ljava/nio/Buffer;II[FIIF)J", (void *)&Java_com_badlogic_gdx_utils_BufferUtils_find__Ljava_nio_Buffer_2II_3FIIF },
    { "find", "([FII[FIIF)J", (void *)&Java_com_badlogic_gdx_utils_BufferUtils_find___3FII_3FIIF },
};

void sts1_register_all_gdx_natives(JNIEnv *env) {
    if (!env) return;
    jclass clsClass = (*env)->FindClass(env, "java/lang/Class");
    jclass clClass = (*env)->FindClass(env, "java/lang/ClassLoader");
    if (!clsClass || !clClass) {
        if ((*env)->ExceptionCheck(env)) (*env)->ExceptionClear(env);
        return;
    }
    jmethodID getSysCL = (*env)->GetStaticMethodID(env, clClass, "getSystemClassLoader", "()Ljava/lang/ClassLoader;");
    jmethodID forName = (*env)->GetStaticMethodID(env, clsClass, "forName", "(Ljava/lang/String;ZLjava/lang/ClassLoader;)Ljava/lang/Class;");
    if (!getSysCL || !forName) {
        if ((*env)->ExceptionCheck(env)) (*env)->ExceptionClear(env);
        return;
    }
    jobject sysCL = (*env)->CallStaticObjectMethod(env, clClass, getSysCL);
    if ((*env)->ExceptionCheck(env)) { (*env)->ExceptionClear(env); sysCL = NULL; }

    typedef struct { const char *dotName; const JNINativeMethod *methods; jint count; } RegEntry;
    const RegEntry entries[] = {
        { "io.sts1ios.gdx.GdxSdlNatives", g_methods_0, 18 },
        { "io.sts1ios.gdx.GdxSdlGL20Native", g_methods_1, 153 },
        { "io.sts1ios.gdx.GdxSdlAudio", g_methods_2, 19 },
        { "com.badlogic.gdx.graphics.g2d.Gdx2DPixmap", g_methods_3, 16 },
        { "com.badlogic.gdx.graphics.g2d.freetype.FreeType", g_methods_4, 2 },
        { "com.badlogic.gdx.graphics.g2d.freetype.FreeType$Bitmap", g_methods_5, 6 },
        { "com.badlogic.gdx.graphics.g2d.freetype.FreeType$Face", g_methods_6, 21 },
        { "com.badlogic.gdx.graphics.g2d.freetype.FreeType$Glyph", g_methods_7, 6 },
        { "com.badlogic.gdx.graphics.g2d.freetype.FreeType$GlyphMetrics", g_methods_8, 8 },
        { "com.badlogic.gdx.graphics.g2d.freetype.FreeType$GlyphSlot", g_methods_9, 11 },
        { "com.badlogic.gdx.graphics.g2d.freetype.FreeType$Library", g_methods_10, 3 },
        { "com.badlogic.gdx.graphics.g2d.freetype.FreeType$Size", g_methods_11, 1 },
        { "com.badlogic.gdx.graphics.g2d.freetype.FreeType$SizeMetrics", g_methods_12, 8 },
        { "com.badlogic.gdx.graphics.g2d.freetype.FreeType$Stroker", g_methods_13, 2 },
        { "com.badlogic.gdx.graphics.glutils.ETC1", g_methods_14, 8 },
        { "com.badlogic.gdx.math.Matrix4", g_methods_15, 9 },
        { "com.badlogic.gdx.utils.BufferUtils", g_methods_16, 31 },
    };
    int ok = 0, fail = 0;
    for (size_t i = 0; i < sizeof(entries) / sizeof(entries[0]); i++) {
        jstring jname = (*env)->NewStringUTF(env, entries[i].dotName);
        jclass target = (jclass)(*env)->CallStaticObjectMethod(env, clsClass, forName, jname, JNI_FALSE, sysCL);
        (*env)->DeleteLocalRef(env, jname);
        if ((*env)->ExceptionCheck(env) || !target) {
            if ((*env)->ExceptionCheck(env)) (*env)->ExceptionClear(env);
            if (target) (*env)->DeleteLocalRef(env, target);
            char msg[256]; snprintf(msg, sizeof(msg), "RegisterNatives FindClass failed: %s", entries[i].dotName);
            sts1_bridge_log(msg); fail++; continue;
        }
        jint rc = (*env)->RegisterNatives(env, target, entries[i].methods, entries[i].count);
        if ((*env)->ExceptionCheck(env) || rc != JNI_OK) {
            if ((*env)->ExceptionCheck(env)) (*env)->ExceptionClear(env);
            char msg[256]; snprintf(msg, sizeof(msg), "RegisterNatives failed (%d): %s", (int)rc, entries[i].dotName);
            sts1_bridge_log(msg); fail++;
        } else {
            ok++;
        }
        (*env)->DeleteLocalRef(env, target);
    }
    if (sysCL) (*env)->DeleteLocalRef(env, sysCL);
    (*env)->DeleteLocalRef(env, clsClass);
    (*env)->DeleteLocalRef(env, clClass);
    char summary[128]; snprintf(summary, sizeof(summary), "Registered static JNI tables: %d classes ok, %d failed (322 methods)", ok, fail);
    sts1_bridge_log(summary);
}
