// Native OpenAL-Soft + stb_vorbis + dr_mp3 + WAV audio backend for StS1-iOS.
// Offloads all OGG/MP3/WAV decoding and mixing from the interpreted JVM to native arm64 C.

#include <AL/al.h>
#include <AL/alc.h>
#include <jni.h>
#include <pthread.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <unistd.h>

#define STB_VORBIS_MAX_CHANNELS 2
#include "stb_vorbis.c"

#define DR_MP3_IMPLEMENTATION
#include "dr_mp3.h"

#include "sts1_host.h"

static ALCdevice *g_al_device = NULL;
static ALCcontext *g_al_context = NULL;
static pthread_mutex_t g_al_lock = PTHREAD_MUTEX_INITIALIZER;

#define MAX_SFX_SOURCES 48
typedef struct {
    ALuint source;
    int in_use;
} StS1SfxVoice;
static StS1SfxVoice g_sfx_voices[MAX_SFX_SOURCES];
static uint32_t g_next_voice_idx = 0;

// ---- WAV Minimal Parser -----------------------------------------------------

static uint16_t wav_u16(const uint8_t *p) { return (uint16_t)p[0] | ((uint16_t)p[1] << 8); }
static uint32_t wav_u32(const uint8_t *p) {
    return (uint32_t)p[0] | ((uint32_t)p[1] << 8) | ((uint32_t)p[2] << 16) | ((uint32_t)p[3] << 24);
}

static int decode_wav_memory(const uint8_t *data, size_t len, int16_t **out_pcm,
                             int *out_channels, int *out_rate, size_t *out_frames) {
    if (!data || len < 44 || memcmp(data, "RIFF", 4) != 0 || memcmp(data + 8, "WAVE", 4) != 0) {
        return -1;
    }
    int channels = 0, rate = 0, bits = 0, fmt_tag = 0;
    const uint8_t *pcm_ptr = NULL;
    size_t pcm_bytes = 0;
    size_t pos = 12;
    while (pos + 8 <= len) {
        uint32_t csize = wav_u32(data + pos + 4);
        if (memcmp(data + pos, "fmt ", 4) == 0 && pos + 8 + 16 <= len) {
            fmt_tag = wav_u16(data + pos + 8);
            channels = wav_u16(data + pos + 10);
            rate = (int)wav_u32(data + pos + 12);
            bits = wav_u16(data + pos + 22);
        } else if (memcmp(data + pos, "data", 4) == 0) {
            size_t avail = len - (pos + 8);
            pcm_ptr = data + pos + 8;
            pcm_bytes = csize < avail ? csize : avail;
        }
        pos += 8 + csize + (csize & 1u);
    }
    if (!pcm_ptr || pcm_bytes == 0 || fmt_tag != 1 || (channels != 1 && channels != 2) || rate <= 0) {
        return -2;
    }
    size_t samples = pcm_bytes / (bits == 8 ? 1u : 2u);
    int16_t *pcm = (int16_t *)malloc(samples * sizeof(int16_t));
    if (!pcm) return -3;
    if (bits == 16) {
        memcpy(pcm, pcm_ptr, samples * sizeof(int16_t));
    } else if (bits == 8) {
        for (size_t i = 0; i < samples; i++) pcm[i] = (int16_t)(((int)pcm_ptr[i] - 128) << 8);
    } else {
        free(pcm);
        return -4;
    }
    *out_pcm = pcm;
    *out_channels = channels;
    *out_rate = rate;
    *out_frames = samples / (size_t)channels;
    return 0;
}

// ---- SFX API ----------------------------------------------------------------

JNIEXPORT jboolean JNICALL Java_io_sts1ios_gdx_GdxSdlAudio_nativeAudioInit(JNIEnv *env, jclass cls) {
    (void)env; (void)cls;
    pthread_mutex_lock(&g_al_lock);
    if (!g_al_device) {
        sts1_configure_ios_audio_session();
        g_al_device = alcOpenDevice(NULL);
        if (g_al_device) {
            g_al_context = alcCreateContext(g_al_device, NULL);
            if (g_al_context) {
                alcMakeContextCurrent(g_al_context);
                for (int i = 0; i < MAX_SFX_SOURCES; i++) {
                    alGenSources(1, &g_sfx_voices[i].source);
                    g_sfx_voices[i].in_use = (g_sfx_voices[i].source != 0);
                }
            }
        }
    }
    int ok = (g_al_context != NULL);
    pthread_mutex_unlock(&g_al_lock);
    return ok ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlAudio_nativeAudioPause(JNIEnv *env, jclass cls) {
    (void)env; (void)cls;
    pthread_mutex_lock(&g_al_lock);
    if (g_al_context) alcSuspendContext(g_al_context);
    pthread_mutex_unlock(&g_al_lock);
}

JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlAudio_nativeAudioResume(JNIEnv *env, jclass cls) {
    (void)env; (void)cls;
    pthread_mutex_lock(&g_al_lock);
    if (g_al_context) {
        sts1_configure_ios_audio_session();
        alcProcessContext(g_al_context);
        alcMakeContextCurrent(g_al_context);
    }
    pthread_mutex_unlock(&g_al_lock);
}

JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlAudio_nativeAudioDispose(JNIEnv *env, jclass cls) {
    (void)env; (void)cls;
    pthread_mutex_lock(&g_al_lock);
    for (int i = 0; i < MAX_SFX_SOURCES; i++) {
        if (g_sfx_voices[i].source) {
            alSourceStop(g_sfx_voices[i].source);
            alDeleteSources(1, &g_sfx_voices[i].source);
            g_sfx_voices[i].source = 0;
        }
    }
    if (g_al_context) {
        alcMakeContextCurrent(NULL);
        alcDestroyContext(g_al_context);
        g_al_context = NULL;
    }
    if (g_al_device) {
        alcCloseDevice(g_al_device);
        g_al_device = NULL;
    }
    pthread_mutex_unlock(&g_al_lock);
}

JNIEXPORT jint JNICALL Java_io_sts1ios_gdx_GdxSdlAudio_nativeLoadSound(JNIEnv *env, jclass cls, jbyteArray dataArr, jint formatHint) {
    (void)cls;
    if (!dataArr || !g_al_context) return 0;
    jsize len = (*env)->GetArrayLength(env, dataArr);
    if (len <= 0) return 0;
    uint8_t *raw = (uint8_t *)malloc((size_t)len);
    if (!raw) return 0;
    (*env)->GetByteArrayRegion(env, dataArr, 0, len, (jbyte *)raw);

    int16_t *pcm = NULL;
    int channels = 0, rate = 0;
    size_t frames = 0;

    if (formatHint == 0 || (len >= 4 && memcmp(raw, "RIFF", 4) == 0)) {
        decode_wav_memory(raw, (size_t)len, &pcm, &channels, &rate, &frames);
    }
    if (!pcm && (formatHint == 1 || (len >= 4 && memcmp(raw, "OggS", 4) == 0))) {
        int s = stb_vorbis_decode_memory(raw, (int)len, &channels, &rate, &pcm);
        if (s > 0) frames = (size_t)s;
        else { free(pcm); pcm = NULL; }
    }
    if (!pcm) {
        drmp3_config cfg;
        drmp3_uint64 totalFrames = 0;
        drmp3_int16 *mp3pcm = drmp3_open_memory_and_read_pcm_frames_s16(raw, (size_t)len, &cfg, &totalFrames, NULL);
        if (mp3pcm && totalFrames > 0) {
            pcm = (int16_t *)mp3pcm;
            channels = (int)cfg.channels;
            rate = (int)cfg.sampleRate;
            frames = (size_t)totalFrames;
        }
    }
    free(raw);
    if (!pcm || frames == 0) return 0;

    ALenum alFmt = (channels == 1) ? AL_FORMAT_MONO16 : AL_FORMAT_STEREO16;
    ALuint buf = 0;
    pthread_mutex_lock(&g_al_lock);
    alGenBuffers(1, &buf);
    if (buf) {
        alBufferData(buf, alFmt, pcm, (ALsizei)(frames * (size_t)channels * sizeof(int16_t)), (ALsizei)rate);
    }
    pthread_mutex_unlock(&g_al_lock);
    free(pcm);
    return (jint)buf;
}

JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlAudio_nativeUnloadSound(JNIEnv *env, jclass cls, jint bufId) {
    (void)env; (void)cls;
    if (bufId <= 0) return;
    ALuint b = (ALuint)bufId;
    pthread_mutex_lock(&g_al_lock);
    for (int i = 0; i < MAX_SFX_SOURCES; i++) {
        ALuint src = g_sfx_voices[i].source;
        if (!src) continue;
        ALint attached = 0;
        alGetSourcei(src, AL_BUFFER, &attached);
        if (attached == (ALint)b) {
            alSourceStop(src);
            alSourcei(src, AL_BUFFER, 0);
        }
    }
    alDeleteBuffers(1, &b);
    pthread_mutex_unlock(&g_al_lock);
}

static ALuint pick_sfx_source_locked(void) {
    for (int pass = 0; pass < MAX_SFX_SOURCES; pass++) {
        int idx = (int)((g_next_voice_idx + (uint32_t)pass) % MAX_SFX_SOURCES);
        ALuint src = g_sfx_voices[idx].source;
        if (!src) continue;
        ALint state = 0;
        alGetSourcei(src, AL_SOURCE_STATE, &state);
        if (state != AL_PLAYING && state != AL_PAUSED) {
            g_next_voice_idx = (uint32_t)((idx + 1) % MAX_SFX_SOURCES);
            return src;
        }
    }
    int idx = (int)(g_next_voice_idx % MAX_SFX_SOURCES);
    g_next_voice_idx = (uint32_t)((idx + 1) % MAX_SFX_SOURCES);
    ALuint src = g_sfx_voices[idx].source;
    if (src) alSourceStop(src);
    return src;
}

JNIEXPORT jlong JNICALL Java_io_sts1ios_gdx_GdxSdlAudio_nativePlaySound(
    JNIEnv *env, jclass cls, jint bufId, jfloat volume, jfloat pitch, jfloat pan, jboolean loop) {
    (void)env; (void)cls;
    if (bufId <= 0 || !g_al_context) return -1;
    pthread_mutex_lock(&g_al_lock);
    ALuint src = pick_sfx_source_locked();
    if (!src) {
        pthread_mutex_unlock(&g_al_lock);
        return -1;
    }
    alSourceStop(src);
    alSourcei(src, AL_BUFFER, (ALint)bufId);
    alSourcef(src, AL_GAIN, volume);
    alSourcef(src, AL_PITCH, pitch > 0.05f ? pitch : 1.0f);
    alSourcei(src, AL_LOOPING, loop ? AL_TRUE : AL_FALSE);
    alSource3f(src, AL_POSITION, pan, 0.0f, -1.0f);
    alSourcePlay(src);
    pthread_mutex_unlock(&g_al_lock);
    return (jlong)src;
}

JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlAudio_nativeStopSource(JNIEnv *env, jclass cls, jlong srcId) {
    (void)env; (void)cls;
    if (srcId <= 0) return;
    pthread_mutex_lock(&g_al_lock);
    alSourceStop((ALuint)srcId);
    pthread_mutex_unlock(&g_al_lock);
}

JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlAudio_nativeStopAllBuffer(JNIEnv *env, jclass cls, jint bufId) {
    (void)env; (void)cls;
    pthread_mutex_lock(&g_al_lock);
    for (int i = 0; i < MAX_SFX_SOURCES; i++) {
        ALuint src = g_sfx_voices[i].source;
        if (!src) continue;
        ALint attached = 0;
        alGetSourcei(src, AL_BUFFER, &attached);
        if (attached == (ALint)bufId) alSourceStop(src);
    }
    pthread_mutex_unlock(&g_al_lock);
}

JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlAudio_nativeSetSourceVolume(JNIEnv *env, jclass cls, jlong srcId, jfloat vol) {
    (void)env; (void)cls;
    if (srcId <= 0) return;
    pthread_mutex_lock(&g_al_lock);
    alSourcef((ALuint)srcId, AL_GAIN, vol);
    pthread_mutex_unlock(&g_al_lock);
}

JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlAudio_nativeSetSourcePitch(JNIEnv *env, jclass cls, jlong srcId, jfloat pitch) {
    (void)env; (void)cls;
    if (srcId <= 0) return;
    pthread_mutex_lock(&g_al_lock);
    alSourcef((ALuint)srcId, AL_PITCH, pitch);
    pthread_mutex_unlock(&g_al_lock);
}

JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlAudio_nativeSetSourceLooping(JNIEnv *env, jclass cls, jlong srcId, jboolean loop) {
    (void)env; (void)cls;
    if (srcId <= 0) return;
    pthread_mutex_lock(&g_al_lock);
    alSourcei((ALuint)srcId, AL_LOOPING, loop ? AL_TRUE : AL_FALSE);
    pthread_mutex_unlock(&g_al_lock);
}

// ---- Streaming Music Player (runs light decoder thread per active music) ----

#define MUSIC_BUF_COUNT 3
#define MUSIC_CHUNK_FRAMES 8192

typedef struct {
    int kind; // 1=OGG, 2=MP3, 3=WAV(predecoded)
    uint8_t *file_bytes;
    size_t file_size;
    stb_vorbis *ogg;
    drmp3 mp3;
    int mp3_open;
    int16_t *wav_pcm;
    size_t wav_frames;
    size_t wav_cursor;
    int channels;
    int sample_rate;
    ALuint source;
    ALuint buffers[MUSIC_BUF_COUNT];
    volatile int playing;
    volatile int looping;
    volatile int stop_thread;
    volatile float volume;
    pthread_t thread;
    int thread_started;
    pthread_mutex_t lock;
} StS1MusicStream;

static size_t music_read_chunk_locked(StS1MusicStream *m, int16_t *dst, size_t maxFrames) {
    if (m->kind == 1 && m->ogg) {
        int got = stb_vorbis_get_samples_short_interleaved(m->ogg, m->channels, dst, (int)(maxFrames * (size_t)m->channels));
        if (got == 0 && m->looping) {
            stb_vorbis_seek_start(m->ogg);
            got = stb_vorbis_get_samples_short_interleaved(m->ogg, m->channels, dst, (int)(maxFrames * (size_t)m->channels));
        }
        return (size_t)(got > 0 ? got : 0);
    } else if (m->kind == 2 && m->mp3_open) {
        drmp3_uint64 got = drmp3_read_pcm_frames_s16(&m->mp3, (drmp3_uint64)maxFrames, dst);
        if (got == 0 && m->looping) {
            drmp3_seek_to_pcm_frame(&m->mp3, 0);
            got = drmp3_read_pcm_frames_s16(&m->mp3, (drmp3_uint64)maxFrames, dst);
        }
        return (size_t)got;
    } else if (m->kind == 3 && m->wav_pcm) {
        if (m->wav_cursor >= m->wav_frames) {
            if (!m->looping) return 0;
            m->wav_cursor = 0;
        }
        size_t remain = m->wav_frames - m->wav_cursor;
        size_t take = remain < maxFrames ? remain : maxFrames;
        memcpy(dst, m->wav_pcm + m->wav_cursor * (size_t)m->channels, take * (size_t)m->channels * sizeof(int16_t));
        m->wav_cursor += take;
        return take;
    }
    return 0;
}

static void *music_stream_thread(void *arg) {
    StS1MusicStream *m = (StS1MusicStream *)arg;
    int16_t *scratch = (int16_t *)malloc(MUSIC_CHUNK_FRAMES * 2 * sizeof(int16_t));
    if (!scratch) return NULL;
    ALenum fmt = (m->channels == 1) ? AL_FORMAT_MONO16 : AL_FORMAT_STEREO16;

    while (!m->stop_thread) {
        pthread_mutex_lock(&m->lock);
        if (m->playing && g_al_context) {
            pthread_mutex_lock(&g_al_lock);
            alSourcef(m->source, AL_GAIN, m->volume);
            ALint processed = 0;
            alGetSourcei(m->source, AL_BUFFERS_PROCESSED, &processed);
            while (processed > 0) {
                ALuint buf = 0;
                alSourceUnqueueBuffers(m->source, 1, &buf);
                processed--;
                size_t got = music_read_chunk_locked(m, scratch, MUSIC_CHUNK_FRAMES);
                if (got > 0) {
                    alBufferData(buf, fmt, scratch, (ALsizei)(got * (size_t)m->channels * sizeof(int16_t)), m->sample_rate);
                    alSourceQueueBuffers(m->source, 1, &buf);
                }
            }
            ALint queued = 0, state = 0;
            alGetSourcei(m->source, AL_BUFFERS_QUEUED, &queued);
            alGetSourcei(m->source, AL_SOURCE_STATE, &state);
            if (queued > 0 && state != AL_PLAYING) {
                alSourcePlay(m->source);
            } else if (queued == 0 && !m->looping) {
                m->playing = 0;
            }
            pthread_mutex_unlock(&g_al_lock);
        }
        pthread_mutex_unlock(&m->lock);
        usleep(25000);
    }
    free(scratch);
    return NULL;
}

JNIEXPORT jlong JNICALL Java_io_sts1ios_gdx_GdxSdlAudio_nativeOpenMusicMemory(
    JNIEnv *env, jclass cls, jbyteArray dataArr, jint formatHint) {
    (void)cls;
    if (!dataArr || !g_al_context) return 0;
    jsize len = (*env)->GetArrayLength(env, dataArr);
    if (len <= 0) return 0;
    uint8_t *raw = (uint8_t *)malloc((size_t)len);
    if (!raw) return 0;
    (*env)->GetByteArrayRegion(env, dataArr, 0, len, (jbyte *)raw);

    StS1MusicStream *m = (StS1MusicStream *)calloc(1, sizeof(StS1MusicStream));
    if (!m) { free(raw); return 0; }
    m->file_bytes = raw;
    m->file_size = (size_t)len;
    m->volume = 1.0f;
    pthread_mutex_init(&m->lock, NULL);

    if (formatHint == 1 || (len >= 4 && memcmp(raw, "OggS", 4) == 0)) {
        int err = 0;
        m->ogg = stb_vorbis_open_memory(raw, (int)len, &err, NULL);
        if (m->ogg) {
            stb_vorbis_info info = stb_vorbis_get_info(m->ogg);
            m->kind = 1;
            m->channels = info.channels > 2 ? 2 : info.channels;
            m->sample_rate = (int)info.sample_rate;
        }
    }
    if (m->kind == 0 && (formatHint == 0 || (len >= 4 && memcmp(raw, "RIFF", 4) == 0))) {
        if (decode_wav_memory(raw, (size_t)len, &m->wav_pcm, &m->channels, &m->sample_rate, &m->wav_frames) == 0) {
            m->kind = 3;
        }
    }
    if (!m->ogg && !m->wav_pcm) {
        if (drmp3_init_memory(&m->mp3, raw, (size_t)len, NULL)) {
            m->mp3_open = 1;
            m->kind = 2;
            m->channels = (int)(m->mp3.channels > 2 ? 2 : m->mp3.channels);
            m->sample_rate = (int)m->mp3.sampleRate;
        }
    }
    if (!m->ogg && !m->wav_pcm && !m->mp3_open) {
        free(m->file_bytes);
        pthread_mutex_destroy(&m->lock);
        free(m);
        return 0;
    }

    pthread_mutex_lock(&g_al_lock);
    alGenSources(1, &m->source);
    alGenBuffers(MUSIC_BUF_COUNT, m->buffers);
    pthread_mutex_unlock(&g_al_lock);
    return (jlong)(uintptr_t)m;
}

JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlAudio_nativeMusicPlay(JNIEnv *env, jclass cls, jlong handle, jboolean looping, jfloat volume) {
    (void)env; (void)cls;
    StS1MusicStream *m = (StS1MusicStream *)(uintptr_t)handle;
    if (!m) return;
    pthread_mutex_lock(&m->lock);
    m->looping = looping ? 1 : 0;
    m->volume = volume;
    if (!m->playing) {
        int16_t *scratch = (int16_t *)malloc(MUSIC_CHUNK_FRAMES * 2 * sizeof(int16_t));
        ALenum fmt = (m->channels == 1) ? AL_FORMAT_MONO16 : AL_FORMAT_STEREO16;
        pthread_mutex_lock(&g_al_lock);
        alSourceStop(m->source);
        ALint queued = 0;
        alGetSourcei(m->source, AL_BUFFERS_QUEUED, &queued);
        if (queued > 0) {
            ALuint tmp[MUSIC_BUF_COUNT];
            alSourceUnqueueBuffers(m->source, queued, tmp);
        }
        if (scratch) {
            for (int i = 0; i < MUSIC_BUF_COUNT; i++) {
                size_t got = music_read_chunk_locked(m, scratch, MUSIC_CHUNK_FRAMES);
                if (got > 0) {
                    alBufferData(m->buffers[i], fmt, scratch, (ALsizei)(got * (size_t)m->channels * sizeof(int16_t)), m->sample_rate);
                    alSourceQueueBuffers(m->source, 1, &m->buffers[i]);
                }
            }
            free(scratch);
        }
        alSourcef(m->source, AL_GAIN, m->volume);
        alSourcePlay(m->source);
        pthread_mutex_unlock(&g_al_lock);
        m->playing = 1;
        if (!m->thread_started) {
            m->thread_started = 1;
            pthread_create(&m->thread, NULL, music_stream_thread, m);
        }
    }
    pthread_mutex_unlock(&m->lock);
}

JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlAudio_nativeMusicPause(JNIEnv *env, jclass cls, jlong handle) {
    (void)env; (void)cls;
    StS1MusicStream *m = (StS1MusicStream *)(uintptr_t)handle;
    if (!m) return;
    pthread_mutex_lock(&m->lock);
    m->playing = 0;
    pthread_mutex_lock(&g_al_lock);
    alSourcePause(m->source);
    pthread_mutex_unlock(&g_al_lock);
    pthread_mutex_unlock(&m->lock);
}

JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlAudio_nativeMusicStop(JNIEnv *env, jclass cls, jlong handle) {
    (void)env; (void)cls;
    StS1MusicStream *m = (StS1MusicStream *)(uintptr_t)handle;
    if (!m) return;
    pthread_mutex_lock(&m->lock);
    m->playing = 0;
    if (m->kind == 1 && m->ogg) stb_vorbis_seek_start(m->ogg);
    else if (m->kind == 2 && m->mp3_open) drmp3_seek_to_pcm_frame(&m->mp3, 0);
    else if (m->kind == 3) m->wav_cursor = 0;
    pthread_mutex_lock(&g_al_lock);
    alSourceStop(m->source);
    pthread_mutex_unlock(&g_al_lock);
    pthread_mutex_unlock(&m->lock);
}

JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlAudio_nativeMusicSetVolume(JNIEnv *env, jclass cls, jlong handle, jfloat vol) {
    (void)env; (void)cls;
    StS1MusicStream *m = (StS1MusicStream *)(uintptr_t)handle;
    if (!m) return;
    m->volume = vol;
    pthread_mutex_lock(&g_al_lock);
    alSourcef(m->source, AL_GAIN, vol);
    pthread_mutex_unlock(&g_al_lock);
}

JNIEXPORT jboolean JNICALL Java_io_sts1ios_gdx_GdxSdlAudio_nativeMusicIsPlaying(JNIEnv *env, jclass cls, jlong handle) {
    (void)env; (void)cls;
    StS1MusicStream *m = (StS1MusicStream *)(uintptr_t)handle;
    return (m && m->playing) ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT void JNICALL Java_io_sts1ios_gdx_GdxSdlAudio_nativeMusicClose(JNIEnv *env, jclass cls, jlong handle) {
    (void)env; (void)cls;
    StS1MusicStream *m = (StS1MusicStream *)(uintptr_t)handle;
    if (!m) return;
    m->stop_thread = 1;
    if (m->thread_started) pthread_join(m->thread, NULL);
    pthread_mutex_lock(&g_al_lock);
    alSourceStop(m->source);
    ALint queued = 0;
    alGetSourcei(m->source, AL_BUFFERS_QUEUED, &queued);
    if (queued > 0) {
        ALuint tmp[MUSIC_BUF_COUNT];
        alSourceUnqueueBuffers(m->source, queued, tmp);
    }
    alDeleteSources(1, &m->source);
    alDeleteBuffers(MUSIC_BUF_COUNT, m->buffers);
    pthread_mutex_unlock(&g_al_lock);
    if (m->ogg) stb_vorbis_close(m->ogg);
    if (m->mp3_open) drmp3_uninit(&m->mp3);
    free(m->wav_pcm);
    free(m->file_bytes);
    pthread_mutex_destroy(&m->lock);
    free(m);
}
