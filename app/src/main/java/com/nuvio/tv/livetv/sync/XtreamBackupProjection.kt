package com.nuvio.tv.livetv.sync

import com.nuvio.tv.livetv.model.PlaylistSource
import org.json.JSONArray
import org.json.JSONObject

/** A synced setup to write here, with the backup hosts an older version left out of it kept from [local], this device's own. */
internal fun withLocalBackupHosts(data: JSONObject, local: JSONObject): JSONObject {
    fun records(from: JSONObject) = JSONArray(from.optJSONObject("playlists")?.optString("v").orEmpty().ifBlank { "[]" })
    val incoming = records(data)
    val own = records(local).let { a -> (0 until a.length()).map(a::getJSONObject).associateBy { it.optString("id") } }
    var changed = false
    for (i in 0 until incoming.length()) {
        val record = incoming.optJSONObject(i) ?: continue
        own[record.optString("id")]?.let { if (PlaylistLoginMerge.keepHosts(record, it)) changed = true }
    }
    if (!changed) return data
    return JSONObject(data.toString()).apply { getJSONObject("playlists").put("v", incoming.toString()) }
}

/** Backup hosts belong to Setup Sync. Other backup formats retain the ordinary playlist fields. */
internal fun projectXtreamBackupHosts(
    data: JSONObject,
    localPlaylists: List<PlaylistSource> = emptyList(),
): JSONObject {
    val entry = data.optJSONObject("playlists") ?: return data
    val raw = entry.optString("v")
    if (raw.isBlank()) return data
    val records = JSONArray(raw)
    val local = localPlaylists.filter { it.xtreamBackupHosts.isNotEmpty() }.associateBy { it.id }
    var changed = false
    for (i in 0 until records.length()) {
        val record = records.optJSONObject(i) ?: continue
        val retained = local[record.optString("id")]?.takeIf {
            it.xtreamServer == record.optString("xtreamServer") &&
                it.xtreamUsername == record.optString("xtreamUsername") &&
                it.xtreamPassword == record.optString("xtreamPassword")
        }
        if (record.remove("xtreamBackupHosts") != null) changed = true
        if (retained != null) {
            record.put("xtreamBackupHosts", JSONArray(retained.xtreamBackupHosts))
            changed = true
        }
    }
    if (!changed) return data
    return JSONObject(data.toString()).apply { getJSONObject("playlists").put("v", records.toString()) }
}
