package com.nuvio.tv.livetv.sync

import org.json.JSONObject

/** Which link, login and backup servers a playlist keeps when two devices' copies of it are combined. */
internal object PlaylistLoginMerge {
    private const val HOSTS = "xtreamBackupHosts"
    private const val CHANGED = "loginChangedMs"
    private val ACCOUNT = listOf("url", "xtreamServer", "xtreamUsername", "xtreamPassword")
    private val LOGIN = ACCOUNT + listOf("stalkerConfig", "sourceType")

    /**
     * [merged] is one playlist as combined setting by setting. With nothing synced before ([base] null), or when both
     * devices changed the login since, the login typed in last wins as a whole: an older one never comes back over it.
     */
    fun settle(merged: JSONObject, base: JSONObject?, local: JSONObject, remote: JSONObject): JSONObject {
        val out = JSONObject(merged.toString())
        fun changedSince(side: JSONObject) = base != null && !same(side, base, LOGIN)
        if (base == null || (changedSince(local) && changedSince(remote))) {
            val newest = when {
                stamp(local) > stamp(remote) -> local
                stamp(remote) > stamp(local) -> remote
                else -> null
            }
            if (newest != null) (LOGIN + HOSTS + CHANGED).forEach { copy(it, newest, out) }
        }
        // Versions up to 1.3.0-beta.4 dropped backup servers while syncing. Only a later change of the login takes them out.
        if (!out.has(HOSTS)) {
            listOf(local to remote, remote to local).firstOrNull { (has, other) ->
                has.has(HOSTS) && same(has, out, ACCOUNT) && stamp(other) <= stamp(has)
            }?.let { (has, _) -> copy(HOSTS, has, out) }
        }
        // The same content is the same copy: another order of the settings is not news to save.
        return listOf(remote, local).firstOrNull { equal(it, out) } ?: out
    }

    /** Backup servers a copy from an older version came without, for a login this device has unchanged. */
    fun keepHosts(incoming: JSONObject, local: JSONObject): Boolean {
        if (incoming.has(HOSTS) || !local.has(HOSTS) || !same(incoming, local, ACCOUNT) || stamp(incoming) > stamp(local)) return false
        copy(HOSTS, local, incoming)
        return true
    }

    private fun stamp(o: JSONObject) = o.optLong(CHANGED)
    private fun same(a: JSONObject, b: JSONObject, keys: Iterable<String>) = keys.all { a.opt(it)?.toString().orEmpty() == b.opt(it)?.toString().orEmpty() }
    private fun equal(a: JSONObject, b: JSONObject) = a.length() == b.length() && same(a, b, a.keys().asSequence().toList())
    private fun copy(key: String, from: JSONObject, to: JSONObject) {
        if (from.has(key)) to.put(key, from.get(key)) else to.remove(key)
    }
}
