package com.nuvio.tv.livetv.data

import android.content.Context
import android.util.Log
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.nuvio.tv.data.local.readShadowCopy
import com.nuvio.tv.livetv.sync.LiveTvCloudSync

/** What Live TV does with a settings file that can't be read any more, such as one a power cut left full of zeros. */
internal object LiveTvStoreRecovery {
    /** The main Live TV settings: playlists, favorites, groups and the rest. */
    const val FILE = "live_tv"
    private const val TAG = "LiveTvStoreRecovery"

    /** The settings from their copy, or none when there is no copy. */
    fun restored(context: Context) = ReplaceFileCorruptionHandler<Preferences> { damage ->
        Log.e(TAG, "The Live TV settings can't be read: ${damage.message}")
        readShadowCopy(context, FILE) ?: emptyPreferences().also {
            // Compared with the last synced copy, settings that are gone look like ones taken out here, and the other
            // devices would lose them too. Without that copy this device gets everything back, as a new one does.
            LiveTvCloudSync.forgetLastSynced(context)
        }
    }

    /** For what can be worked out again (quality badges, import times). */
    fun emptied() = ReplaceFileCorruptionHandler<Preferences> { damage ->
        Log.e(TAG, "This device's Live TV notes can't be read: ${damage.message}")
        emptyPreferences()
    }
}
