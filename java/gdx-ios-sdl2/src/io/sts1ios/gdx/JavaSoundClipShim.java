package io.sts1ios.gdx;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;

/**
 * Drop-in non-AWT audio clip bridge used by ModCompatRewriter when a desktop mod
 * calls javax.sound.sampled.AudioSystem.getClip() / AudioInputStream.
 */
public final class JavaSoundClipShim {
    private JavaSoundClipShim() {}

    public static SafeClip getClip() {
        return new SafeClip();
    }

    public static byte[] readStreamBytes(Object streamOrUrlOrFile) {
        if (streamOrUrlOrFile == null) return new byte[0];
        try {
            InputStream in = null;
            if (streamOrUrlOrFile instanceof InputStream) {
                in = (InputStream) streamOrUrlOrFile;
            } else if (streamOrUrlOrFile instanceof URL) {
                in = ((URL) streamOrUrlOrFile).openStream();
            } else if (streamOrUrlOrFile instanceof File) {
                in = java.nio.file.Files.newInputStream(((File) streamOrUrlOrFile).toPath());
            }
            if (in == null) return new byte[0];
            ByteArrayOutputStream out = new ByteArrayOutputStream(16384);
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            return out.toByteArray();
        } catch (IOException ignored) {
            return new byte[0];
        }
    }

    public static final class SafeClip {
        private int openAlBufferId;
        private long activeSourceId = -1L;
        private float volume = 1.0f;

        public void open(Object ignoredStream) {
            if (ignoredStream != null && GdxSdlNatives.areNativesAvailable()) {
                byte[] data = readStreamBytes(ignoredStream);
                if (data.length > 0) {
                    openAlBufferId = GdxSdlAudio.nativeLoadSound(data, 0);
                }
            }
        }

        public void start() {
            if (openAlBufferId > 0 && GdxSdlNatives.areNativesAvailable()) {
                activeSourceId = GdxSdlAudio.nativePlaySound(openAlBufferId, volume, 1.0f, 0.0f, false);
            }
        }

        public void loop(int count) {
            if (openAlBufferId > 0 && GdxSdlNatives.areNativesAvailable()) {
                activeSourceId = GdxSdlAudio.nativePlaySound(openAlBufferId, volume, 1.0f, 0.0f, count != 0);
            }
        }

        public void stop() {
            if (activeSourceId > 0 && GdxSdlNatives.areNativesAvailable()) {
                GdxSdlAudio.nativeStopSource(activeSourceId);
                activeSourceId = -1L;
            }
        }

        public void close() {
            stop();
            if (openAlBufferId > 0 && GdxSdlNatives.areNativesAvailable()) {
                GdxSdlAudio.nativeUnloadSound(openAlBufferId);
                openAlBufferId = 0;
            }
        }

        public void setFramePosition(int frames) {}
        public void setMicrosecondPosition(long us) {}
        public boolean isRunning() { return false; }
        public boolean isActive() { return false; }
        public boolean isOpen() { return openAlBufferId > 0; }
    }
}
