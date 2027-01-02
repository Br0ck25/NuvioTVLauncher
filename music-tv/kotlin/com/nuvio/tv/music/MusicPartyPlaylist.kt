package com.nuvio.tv.music

import android.util.Log
import com.music.bitchord.data.Http
import com.music.bitchord.data.YtMusicRepository
import com.music.bitchord.data.model.Song
import com.nuvio.tv.music.spotifyweb.SpotifyTrack
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import org.jsoup.Jsoup

/**
 * A party guest's own playlist or album, read from the link their music app shares: what anyone sees who opens it, so no
 * account is needed, and a private one can't be read. Songs of an app other than Spotify and YouTube Music carry an
 * [isElsewhere] id, and [MusicSpotifyStore.matched] finds them.
 */
internal class MusicPartyPlaylist(val name: String, val songs: List<Song>) {
    private enum class App(val label: String, link: String) {
        SPOTIFY("Spotify", """(?:open\.spotify\.com/(?:intl-[\w-]+/)?|spotify:)(playlist|album)[/:]([A-Za-z0-9]{22})"""),
        APPLE("Apple Music", """music\.apple\.com/([\w-]+/(?:playlist|album)/[^\s?#"<>]+)"""),
        YOUTUBE("YouTube Music", """(?:(?:music|www|m)\.)?youtu(?:be\.com|\.be)/[^\s#]*[?&]list=([\w-]+)"""),
        TIDAL("Tidal", """(?:listen\.)?tidal\.com/(?:browse/)?(playlist|album)/(?:[^\s/?#]+/)?([\da-f-]{36}|\d+)(?![\w-])"""),
        DEEZER("Deezer", """(?:www\.)?deezer\.com/(?:[a-z-]{2,5}/)?(playlist|album)/(\d+)"""),
        DEEZER_SHORT("Deezer", """link\.deezer\.com/s/([\w-]+)""");

        /** Not in the middle of another address. */
        val link = Regex("""(?<![\w./-])(?:https?://)?$link""")
    }

    companion object {
        private val DATA = Regex("""<script id="__NEXT_DATA__"[^>]*>(.*?)</script>""", RegexOption.DOT_MATCHES_ALL)
        private val APPLE_DATA = Regex("""id="?serialized-server-data"?[^>]*>(.*?)</script>""", RegexOption.DOT_MATCHES_ALL)
        private val TIDAL_DATA = Regex("""tidalMediaSessionMetadata\s*=\s*(?=\{)""")
        private const val COVER = 300
        /** A hundred songs each. */
        private const val MOST_PAGES = 5

        /** The apps whose links can be read, by name. */
        val apps: String = App.entries.map { it.label }.distinct().joinToString()

        private fun find(link: String): Pair<App, List<String>>? = App.entries.firstNotNullOfOrNull { app -> app.link.find(link)?.let { app to it.groupValues.drop(1) } }

        /** Whether [link] is one of a playlist or an album, from an app that can be read. */
        fun knows(link: String): Boolean = find(link) != null

        /** The page or answer that lists the songs behind [link]; null for YouTube Music, which is asked itself, and for what isn't known. */
        fun pageOf(link: String): String? = find(link)?.let { (app, parts) ->
            when (app) {
                App.SPOTIFY -> "https://open.spotify.com/embed/${parts[0]}/${parts[1]}"
                App.APPLE -> "https://music.apple.com/${parts[0]}"
                App.YOUTUBE -> null
                App.TIDAL -> "https://embed.tidal.com/${parts[0]}s/${parts[1]}"
                App.DEEZER -> "https://api.deezer.com/${parts[0]}/${parts[1]}"
                App.DEEZER_SHORT -> "https://link.deezer.com/s/${parts[0]}"
            }
        }

        suspend fun read(link: String): MusicPartyPlaylist? = try {
            withContext(Dispatchers.IO) {
                val (app, parts) = find(link) ?: return@withContext null
                if (app == App.YOUTUBE) return@withContext youTube(parts[0])
                Http.client.newCall(Request.Builder().url(pageOf(link)!!).build()).execute().use { answer ->
                    // A short link leads to the real one.
                    if (app == App.DEEZER_SHORT) return@withContext answer.request.url.toString().takeIf { find(it)?.first == App.DEEZER }?.let { read(it) }
                    if (answer.isSuccessful) parse(link, answer.body?.string().orEmpty()) else null
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("MusicParty", "A guest's playlist didn't open", e)
            null
        }

        /** The playlist in [page], the answer to [pageOf] for [link]. */
        fun parse(link: String, page: String): MusicPartyPlaylist? = when (find(link)?.first) {
            App.SPOTIFY -> spotify(page)
            App.APPLE -> apple(page)
            App.TIDAL -> tidal(page)
            App.DEEZER -> deezer(page)
            else -> null
        }?.takeIf { it.songs.isNotEmpty() }

        private suspend fun youTube(id: String): MusicPartyPlaylist? {
            var page = YtMusicRepository.browseSongs("VL$id").getOrThrow()
            val name = page.header?.title.orEmpty()
            val songs = page.songs.toMutableList()
            repeat(MOST_PAGES - 1) {
                page = page.continuation?.let { YtMusicRepository.moreSongs(it).getOrNull() } ?: return@repeat
                songs += page.songs
            }
            return MusicPartyPlaylist(name, songs.distinctBy { it.videoId }).takeIf { songs.isNotEmpty() }
        }

        private fun spotify(page: String): MusicPartyPlaylist? {
            val data = DATA.find(page)?.groupValues?.get(1) ?: return null
            val list = JSONObject(data).at("props", "pageProps", "state", "data", "entity") ?: return null
            return MusicPartyPlaylist(list.optString("name"), list.optJSONArray("trackList").objects().mapNotNull { row ->
                val id = row.optString("uri").substringAfter("spotify:track:", "").ifEmpty { return@mapNotNull null }
                // The artists come with hard spaces between them.
                SpotifyTrack(id, row.optString("title"), row.optString("subtitle").replace('\u00A0', ' '), durationMs = row.optInt("duration")).toPendingSong()
            })
        }

        private fun apple(page: String): MusicPartyPlaylist? {
            val data = APPLE_DATA.find(page)?.groupValues?.get(1) ?: return null
            val sections = JSONObject(data).optJSONArray("data").objects().firstOrNull()?.at("data")?.optJSONArray("sections").objects()
            fun rows(kind: String) = sections.filter { it.optString("itemKind") == kind }.flatMap { it.optJSONArray("items").objects() }
            val head = rows("containerDetailHeaderLockup").firstOrNull()
            return MusicPartyPlaylist(head?.text("title").orEmpty(), rows("trackLockup").mapNotNull { row ->
                // An album names its cover once, over its songs.
                val cover = (row.at("artwork", "dictionary") ?: head?.at("artwork", "dictionary"))?.text("url")?.replace("{w}x{h}", "${COVER}x$COVER")?.replace("{f}", "jpg")
                val album = row.optJSONArray("tertiaryLinks").objects().firstOrNull()?.text("title")
                val id = row.at("contentDescriptor", "identifiers")?.text("storeAdamID") ?: return@mapNotNull null
                elsewhere("apple", id, row.text("title"), row.text("artistName"), album, row.optInt("duration"), cover)
            })
        }

        private fun tidal(page: String): MusicPartyPlaylist {
            val html = Jsoup.parse(page)
            // The covers and albums, by the songs' ids; the songs themselves are in order in the page.
            val facts = TIDAL_DATA.find(page)?.let { org.json.JSONTokener(page.substring(it.range.last + 1)).nextValue() as? JSONObject }
            return MusicPartyPlaylist(html.selectFirst("h1")?.text().orEmpty(), html.select("list-item[product-type=track]").mapNotNull { row ->
                val id = row.attr("product-id")
                val fact = facts?.optJSONObject(id)
                val time = row.selectFirst("[slot=duration]")?.text().orEmpty().split(':').mapNotNull { it.toIntOrNull() }.fold(0) { all, part -> all * 60 + part }
                val cover = fact?.optJSONArray("artwork").objects().firstOrNull { it.optString("sizes").startsWith("320") }?.text("src")
                val artist = row.select("[slot=artist] a").joinToString { it.text() }.ifBlank { fact?.text("artist").orEmpty() }
                elsewhere("tidal", id, fact?.text("title") ?: row.selectFirst("[slot=title]")?.text(), artist, fact?.text("album"), time * 1000, cover)
            })
        }

        private fun deezer(answer: String): MusicPartyPlaylist {
            val list = JSONObject(answer)
            return MusicPartyPlaylist(list.text("title").orEmpty(), list.at("tracks")?.optJSONArray("data").objects().mapNotNull { row ->
                val album = row.at("album")
                elsewhere("deezer", row.optString("id"), row.text("title"), row.at("artist")?.text("name"), album?.text("title"), row.optInt("duration") * 1000, album?.text("cover_medium") ?: list.text("cover_medium"))
            })
        }

        private fun elsewhere(app: String, id: String, title: String?, artist: String?, album: String?, durationMs: Int, cover: String?): Song? =
            if (title.isNullOrBlank()) null else SpotifyTrack("", title, artist.orEmpty(), album, durationMs, cover).toPendingSong().copy(videoId = "$ELSEWHERE$app:$id")

        private fun JSONObject.at(vararg path: String): JSONObject? = path.fold(this as JSONObject?) { from, key -> from?.optJSONObject(key) }
        private fun JSONObject.text(key: String): String? = if (isNull(key)) null else optString(key).ifBlank { null }
        private fun JSONArray?.objects(): List<JSONObject> = if (this == null) emptyList() else (0 until length()).mapNotNull { optJSONObject(it) }
    }
}

private const val ELSEWHERE = "elsewhere:"

/** A song of another music app, known by its names alone. */
internal val Song.isElsewhere: Boolean get() = videoId.startsWith(ELSEWHERE)
