package io.sts1ios.gdx;

import com.badlogic.gdx.Net;
import com.badlogic.gdx.net.NetJavaImpl;
import com.badlogic.gdx.net.NetJavaServerSocketImpl;
import com.badlogic.gdx.net.NetJavaSocketImpl;
import com.badlogic.gdx.net.ServerSocket;
import com.badlogic.gdx.net.ServerSocketHints;
import com.badlogic.gdx.net.Socket;
import com.badlogic.gdx.net.SocketHints;

public class GdxSdlNet implements Net {
    private final NetJavaImpl impl = new NetJavaImpl();

    @Override public void sendHttpRequest(HttpRequest httpRequest, HttpResponseListener listener) { impl.sendHttpRequest(httpRequest, listener); }
    @Override public void cancelHttpRequest(HttpRequest httpRequest) { impl.cancelHttpRequest(httpRequest); }
    @Override public ServerSocket newServerSocket(Protocol protocol, String hostname, int port, ServerSocketHints hints) {
        return new NetJavaServerSocketImpl(protocol, hostname, port, hints);
    }
    @Override public ServerSocket newServerSocket(Protocol protocol, int port, ServerSocketHints hints) {
        return new NetJavaServerSocketImpl(protocol, port, hints);
    }
    @Override public Socket newClientSocket(Protocol protocol, String host, int port, SocketHints hints) {
        return new NetJavaSocketImpl(protocol, host, port, hints);
    }
    @Override public boolean openURI(String URI) {
        GdxSdlNatives.log("openURI ignored cleanly in embedded runtime: " + URI);
        return false;
    }
}
