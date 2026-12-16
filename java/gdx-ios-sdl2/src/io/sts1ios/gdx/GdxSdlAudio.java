package io.sts1ios.gdx;

import com.badlogic.gdx.Audio;
import com.badlogic.gdx.audio.AudioDevice;
import com.badlogic.gdx.audio.AudioRecorder;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.GdxRuntimeException;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.Locale;

public class GdxSdlAudio implements Audio {
    private boolean initialized;

    public GdxSdlAudio() {
        try {
            initialized = GdxSdlNatives.areNativesAvailable() && nativeAudioInit();
        } catch (Throwable t) {
            initialized = false;
        }
    }

    public void pause() {
        if (initialized) {
            try { nativeAudioPause(); } catch (Throwable ignored) {}
        }
    }

    public void resume() {
        if (initialized) {
            try { nativeAudioResume(); } catch (Throwable ignored) {}
        }
    }

    public void dispose() {
        if (initialized) {
            try { nativeAudioDispose(); } catch (Throwable ignored) {}
            initialized = false;
        }
    }

    private static int formatHint(FileHandle file) {
        if (file == null) return 2;
        String ext = file.extension().toLowerCase(Locale.ROOT);
        if ("wav".equals(ext)) return 0;
        if ("ogg".equals(ext)) return 1;
        return 2;
    }

    private static byte[] readAll(FileHandle file) {
        if (file == null || !file.exists()) return new byte[0];
        try (InputStream in = file.read(); ByteArrayOutputStream out = new ByteArrayOutputStream(32768)) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            return out.toByteArray();
        } catch (Exception e) {
            return new byte[0];
        }
    }

    @Override
    public AudioDevice newAudioDevice(int samplingRate, boolean isMono) {
        return new AudioDevice() {
            @Override public boolean isMono() { return isMono; }
            @Override public void writeSamples(short[] samples, int offset, int numSamples) {}
            @Override public void writeSamples(float[] samples, int offset, int numSamples) {}
            @Override public int getLatency() { return 0; }
            @Override public void dispose() {}
            @Override public void setVolume(float volume) {}
        };
    }

    @Override
    public AudioRecorder newAudioRecorder(int samplingRate, boolean isMono) {
        return new AudioRecorder() {
            @Override public void read(short[] samples, int offset, int numSamples) {}
            @Override public void dispose() {}
        };
    }

    @Override
    public Sound newSound(FileHandle fileHandle) {
        if (!initialized || fileHandle == null) return new NoOpSound();
        byte[] bytes = readAll(fileHandle);
        if (bytes.length == 0) return new NoOpSound();
        int bufId = nativeLoadSound(bytes, formatHint(fileHandle));
        if (bufId <= 0) return new NoOpSound();
        return new NativeSound(bufId);
    }

    @Override
    public Music newMusic(FileHandle fileHandle) {
        if (!initialized || fileHandle == null) return new NoOpMusic();
        byte[] bytes = readAll(fileHandle);
        if (bytes.length == 0) return new NoOpMusic();
        long handle = nativeOpenMusicMemory(bytes, formatHint(fileHandle));
        if (handle == 0L) return new NoOpMusic();
        return new NativeMusic(handle);
    }

    private static final class NativeSound implements Sound {
        private int bufferId;
        private boolean disposed;

        NativeSound(int bufferId) {
            this.bufferId = bufferId;
        }

        @Override public long play() { return play(1f, 1f, 0f); }
        @Override public long play(float volume) { return play(volume, 1f, 0f); }
        @Override public long play(float volume, float pitch, float pan) {
            return (!disposed && bufferId > 0) ? nativePlaySound(bufferId, volume, pitch, pan, false) : -1L;
        }
        @Override public long loop() { return loop(1f, 1f, 0f); }
        @Override public long loop(float volume) { return loop(volume, 1f, 0f); }
        @Override public long loop(float volume, float pitch, float pan) {
            return (!disposed && bufferId > 0) ? nativePlaySound(bufferId, volume, pitch, pan, true) : -1L;
        }
        @Override public void stop() { if (!disposed && bufferId > 0) nativeStopAllBuffer(bufferId); }
        @Override public void pause() {}
        @Override public void resume() {}
        @Override public void dispose() {
            if (!disposed && bufferId > 0) {
                nativeUnloadSound(bufferId);
                bufferId = 0;
                disposed = true;
            }
        }
        @Override public void stop(long soundId) { if (!disposed) nativeStopSource(soundId); }
        @Override public void pause(long soundId) {}
        @Override public void resume(long soundId) {}
        @Override public void setLooping(long soundId, boolean looping) { if (!disposed) nativeSetSourceLooping(soundId, looping); }
        @Override public void setPitch(long soundId, float pitch) { if (!disposed) nativeSetSourcePitch(soundId, pitch); }
        @Override public void setVolume(long soundId, float volume) { if (!disposed) nativeSetSourceVolume(soundId, volume); }
        @Override public void setPan(long soundId, float pan, float volume) { if (!disposed) nativeSetSourceVolume(soundId, volume); }
    }

    private static final class NativeMusic implements Music {
        private long handle;
        private boolean looping;
        private float volume = 1f;
        private boolean disposed;
        private OnCompletionListener completionListener;

        NativeMusic(long handle) { this.handle = handle; }
        @Override public void play() { if (!disposed && handle != 0) nativeMusicPlay(handle, looping, volume); }
        @Override public void pause() { if (!disposed && handle != 0) nativeMusicPause(handle); }
        @Override public void stop() { if (!disposed && handle != 0) nativeMusicStop(handle); }
        @Override public boolean isPlaying() { return !disposed && handle != 0 && nativeMusicIsPlaying(handle); }
        @Override public void setLooping(boolean isLooping) { this.looping = isLooping; }
        @Override public boolean isLooping() { return looping; }
        @Override public void setVolume(float volume) {
            this.volume = volume;
            if (!disposed && handle != 0) nativeMusicSetVolume(handle, volume);
        }
        @Override public float getVolume() { return volume; }
        @Override public void setPan(float pan, float volume) { setVolume(volume); }
        @Override public void setPosition(float position) {}
        @Override public float getPosition() { return 0f; }
        @Override public void dispose() {
            if (!disposed && handle != 0) {
                nativeMusicClose(handle);
                handle = 0;
                disposed = true;
            }
        }
        @Override public void setOnCompletionListener(OnCompletionListener listener) { this.completionListener = listener; }
    }

    private static final class NoOpSound implements Sound {
        @Override public long play() { return -1; }
        @Override public long play(float v) { return -1; }
        @Override public long play(float v, float p, float pan) { return -1; }
        @Override public long loop() { return -1; }
        @Override public long loop(float v) { return -1; }
        @Override public long loop(float v, float p, float pan) { return -1; }
        @Override public void stop() {}
        @Override public void pause() {}
        @Override public void resume() {}
        @Override public void dispose() {}
        @Override public void stop(long s) {}
        @Override public void pause(long s) {}
        @Override public void resume(long s) {}
        @Override public void setLooping(long s, boolean l) {}
        @Override public void setPitch(long s, float p) {}
        @Override public void setVolume(long s, float v) {}
        @Override public void setPan(long s, float pan, float v) {}
    }

    private static final class NoOpMusic implements Music {
        @Override public void play() {}
        @Override public void pause() {}
        @Override public void stop() {}
        @Override public boolean isPlaying() { return false; }
        @Override public void setLooping(boolean l) {}
        @Override public boolean isLooping() { return false; }
        @Override public void setVolume(float v) {}
        @Override public float getVolume() { return 1f; }
        @Override public void setPan(float p, float v) {}
        @Override public void setPosition(float p) {}
        @Override public float getPosition() { return 0f; }
        @Override public void dispose() {}
        @Override public void setOnCompletionListener(OnCompletionListener l) {}
    }

    public static native boolean nativeAudioInit();
    public static native void nativeAudioPause();
    public static native void nativeAudioResume();
    public static native void nativeAudioDispose();
    public static native int nativeLoadSound(byte[] data, int formatHint);
    public static native void nativeUnloadSound(int bufId);
    public static native long nativePlaySound(int bufId, float vol, float pitch, float pan, boolean loop);
    public static native void nativeStopSource(long srcId);
    public static native void nativeStopAllBuffer(int bufId);
    public static native void nativeSetSourceVolume(long srcId, float vol);
    public static native void nativeSetSourcePitch(long srcId, float pitch);
    public static native void nativeSetSourceLooping(long srcId, boolean loop);
    public static native long nativeOpenMusicMemory(byte[] data, int formatHint);
    public static native void nativeMusicPlay(long handle, boolean loop, float vol);
    public static native void nativeMusicPause(long handle);
    public static native void nativeMusicStop(long handle);
    public static native void nativeMusicSetVolume(long handle, float vol);
    public static native boolean nativeMusicIsPlaying(long handle);
    public static native void nativeMusicClose(long handle);
}
