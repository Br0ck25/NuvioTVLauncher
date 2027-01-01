package com.nuvio.tv.data.mediaserver

/**
 * The rows of the Add-ons list beside the add-ons themselves: built-in Usenet, and each media server. A server's place is
 * kept as the rows above it ([ServerConnection.addonsAbove]), as built-in Usenet's is: it follows the lowest of those still
 * there, so add-ons removed or moved on another device leave it close to where it was put.
 */
internal object SourceRows {
    const val USENET = "built-in-usenet"
    private const val SERVER = "server:"

    fun isAddon(row: String) = row != USENET && !row.startsWith(SERVER)

    /** The same on every device, which a connection's id isn't. */
    fun key(connection: ServerConnection): String =
        SERVER + serverKey(connection.providerId, connection.remoteServerId, connection.remoteUserId)

    /**
     * [rows] (the add-ons, with built-in Usenet at its place) with [servers] put in. One that was never moved is last, or
     * first when its titles use the add-ons' details: where its results were listed before servers could be moved.
     */
    fun place(rows: List<String>, servers: List<ServerConnection>): List<String> {
        val (moved, unmoved) = servers.partition { it.addonsAbove != null }
        val (first, last) = unmoved.partition { it.useCatalogMetadata }
        val out = (first.map(::key) + rows + last.map(::key)).toMutableList()
        // Fewest above first: a server another one stands below is in the list by then.
        moved.sortedBy { it.addonsAbove.orEmpty().size }.forEach { server ->
            val above = server.addonsAbove.orEmpty().mapTo(HashSet(), ::same)
            out.add(out.indexOfLast { same(it) in above } + 1, key(server))
        }
        return out
    }

    private fun same(row: String) = row.trim().trimEnd('/').lowercase()
}
