package com.badlogic.gdx.backends.lwjgl;

import com.badlogic.gdx.Files.FileType;
import io.sts1ios.gdx.GdxSdlFileHandle;
import java.io.File;

public final class LwjglFileHandle extends GdxSdlFileHandle {
    public LwjglFileHandle(String fileName, FileType type) {
        super(fileName, type);
    }

    public LwjglFileHandle(File file, FileType type) {
        super(file, type);
    }
}
