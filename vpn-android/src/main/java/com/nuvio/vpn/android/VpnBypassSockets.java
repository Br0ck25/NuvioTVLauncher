package com.nuvio.vpn.android;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.Arrays;
import java.util.List;
import javax.net.SocketFactory;

/**
 * Sockets that skip the VPN tunnel. Used for OneTube's YouTube traffic: the video links are tied
 * to the address that asked for them, so the lookup and the video must leave from the same
 * address. With no tunnel running, these are ordinary sockets.
 */
public final class VpnBypassSockets {
    /** YouTube's video, image and API hosts. */
    private static final List<String> HOST_SUFFIXES = Arrays.asList(
            "googlevideo.com", "ytimg.com", "ggpht.com", "youtube.com", "youtu.be", "youtube-nocookie.com");
    private static final List<String> HOSTS = Arrays.asList(
            "youtubei.googleapis.com", "youtube.googleapis.com");

    private VpnBypassSockets() {}

    /** True for the hosts OneTube reaches (and the trailers, which use the same YouTube hosts). */
    public static boolean isYouTubeHost(String host) {
        if (host == null) return false;
        String h = host.toLowerCase(java.util.Locale.ROOT);
        if (HOSTS.contains(h)) return true;
        for (String suffix : HOST_SUFFIXES) {
            if (h.equals(suffix) || h.endsWith("." + suffix)) return true;
        }
        return false;
    }

    /** A factory whose sockets are exempt from the tunnel before they connect. */
    public static SocketFactory factory(SocketFactory base) {
        return new SocketFactory() {
            private Socket protectedSocket() throws IOException {
                Socket socket = base.createSocket();
                VpnConnectionService.protectSocket(socket);
                return socket;
            }

            @Override public Socket createSocket() throws IOException {
                return protectedSocket();
            }

            @Override public Socket createSocket(String host, int port) throws IOException {
                Socket socket = protectedSocket();
                socket.connect(new InetSocketAddress(host, port));
                return socket;
            }

            @Override public Socket createSocket(String host, int port, InetAddress localHost, int localPort) throws IOException {
                Socket socket = protectedSocket();
                socket.bind(new InetSocketAddress(localHost, localPort));
                socket.connect(new InetSocketAddress(host, port));
                return socket;
            }

            @Override public Socket createSocket(InetAddress host, int port) throws IOException {
                Socket socket = protectedSocket();
                socket.connect(new InetSocketAddress(host, port));
                return socket;
            }

            @Override public Socket createSocket(InetAddress address, int port, InetAddress localAddress, int localPort) throws IOException {
                Socket socket = protectedSocket();
                socket.bind(new InetSocketAddress(localAddress, localPort));
                socket.connect(new InetSocketAddress(address, port));
                return socket;
            }
        };
    }
}
