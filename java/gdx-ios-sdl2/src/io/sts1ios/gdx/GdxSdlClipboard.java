package io.sts1ios.gdx;

import com.badlogic.gdx.Net;
import com.badlogic.gdx.net.NetJavaImpl;
import com.badlogic.gdx.net.ServerSocket;
import com.badlogic.gdx.net.ServerSocketHints;
import com.badlogic.gdx.net.Socket;
import com.badlogic.gdx.net.SocketHints;
import com.badlogic.gdx.utils.Clipboard;

public class GdxSdlClipboard implements Clipboard {
    @Override
    public String getContents() {
        return GdxSdlNatives.areNativesAvailable() ? GdxSdlNatives.nativeGetClipboard() : "";
    }

    @Override
    public void setContents(String content) {
        if (GdxSdlNatives.areNativesAvailable() && content != null) {
            GdxSdlNatives.nativeSetClipboard(content);
        }
    }
}
