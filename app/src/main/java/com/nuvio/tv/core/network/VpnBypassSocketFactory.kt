package com.nuvio.tv.core.network

import com.nuvio.vpn.android.VpnConnectionService
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import javax.net.SocketFactory

/**
 * Makes sockets that skip the built-in VPN tunnel, so a request leaves from the device's own address.
 * The score sites refuse requests from a VPN address, so the sports scores use this client.
 * Without a running tunnel, the sockets are ordinary ones.
 */
class VpnBypassSocketFactory : SocketFactory() {

    private val base: SocketFactory = SocketFactory.getDefault()

    private fun protectedSocket(): Socket = base.createSocket().also { VpnConnectionService.protectSocket(it) }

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
