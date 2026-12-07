package com.nuvio.tv.core.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import com.nuvio.vpn.android.VpnConnectionService
import com.nuvio.vpn.android.VpnPlaybackProtection
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.UnknownHostException
import javax.net.SocketFactory
import okhttp3.Dns

/**
 * Looks up server names over the device's own network, never the VPN's, so the name lookup for a
 * request doesn't go through the tunnel either. With the VPN off, it uses the normal lookup; with the
 * VPN on and no direct network to look up over, the lookup fails rather than using the tunnel.
 */
object VpnBypassDns : Dns {
    @Volatile private var appContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    override fun lookup(hostname: String): List<InetAddress> {
        val cm = appContext?.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val network = cm?.let { plainNetwork(it) }
        if (network != null) {
            val found = runCatching { network.getAllByName(hostname).toList() }.getOrNull()
            if (!found.isNullOrEmpty()) return found
        }
        // With the VPN on, the normal lookup would go through its tunnel, so fail instead.
        if (VpnPlaybackProtection.isOn()) throw UnknownHostException("No direct network for $hostname while the VPN is on")
        return Dns.SYSTEM.lookup(hostname)
    }

    /** The first internet network that isn't a VPN (Ethernet or Wi-Fi on a TV), or null. */
    private fun plainNetwork(cm: ConnectivityManager): Network? {
        @Suppress("DEPRECATION")
        val networks = runCatching { cm.allNetworks.toList() }.getOrDefault(emptyList())
        return networks.firstOrNull { n ->
            val caps = runCatching { cm.getNetworkCapabilities(n) }.getOrNull() ?: return@firstOrNull false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                !caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
        }
    }
}

/**
 * Makes sockets that skip the built-in VPN tunnel, so a request leaves from the device's own address.
 * The score sites refuse requests from a VPN address, so the sports scores use this client.
 * Without a running tunnel, the sockets are ordinary ones.
 */
class VpnBypassSocketFactory : SocketFactory() {

    private val base: SocketFactory = SocketFactory.getDefault()

    private fun protectedSocket(): Socket = base.createSocket().also {
        // With the tunnel up, a socket that couldn't be kept out of it fails here rather than sending the request through the VPN.
        if (!VpnConnectionService.protectSocket(it)) {
            it.close()
            throw java.io.IOException("Couldn't keep this request off the VPN")
        }
    }

    override fun createSocket(): Socket = protectedSocket()

    override fun createSocket(host: String, port: Int): Socket =
        protectedSocket().apply { connect(InetSocketAddress(host, port)) }

    override fun createSocket(host: String, port: Int, localHost: InetAddress, localPort: Int): Socket =
        protectedSocket().apply {
            bind(InetSocketAddress(localHost, localPort))
            connect(InetSocketAddress(host, port))
        }

    override fun createSocket(host: InetAddress, port: Int): Socket =
        protectedSocket().apply { connect(InetSocketAddress(host, port)) }

    override fun createSocket(address: InetAddress, port: Int, localAddress: InetAddress, localPort: Int): Socket =
        protectedSocket().apply {
            bind(InetSocketAddress(localAddress, localPort))
            connect(InetSocketAddress(address, port))
        }
}
