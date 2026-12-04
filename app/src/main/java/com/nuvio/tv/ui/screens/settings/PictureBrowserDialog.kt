@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.nuvio.tv.ui.screens.settings

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.nuvio.tv.R
import com.nuvio.tv.ui.components.NuvioDialog
import com.nuvio.tv.ui.screens.detail.requestFocusAfterFrames
import com.nuvio.tv.ui.theme.NuvioTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val MAX_PICTURES = 400

private fun imagePermission(): String =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) Manifest.permission.READ_MEDIA_IMAGES
    else Manifest.permission.READ_EXTERNAL_STORAGE

private fun hasImagePermission(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.M ||
        ContextCompat.checkSelfPermission(context, imagePermission()) == PackageManager.PERMISSION_GRANTED

/** The newest pictures the TV (and any USB drive it has indexed) knows about, newest first. */
private suspend fun queryPictures(context: Context): List<Uri> = withContext(Dispatchers.IO) {
    runCatching {
        val out = ArrayList<Uri>()
        context.contentResolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            arrayOf(MediaStore.Images.Media._ID),
            null,
            null,
            "${MediaStore.Images.Media.DATE_ADDED} DESC"
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            while (cursor.moveToNext() && out.size < MAX_PICTURES) {
                out += ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cursor.getLong(idCol))
            }
        }
        out
    }.getOrDefault(emptyList())
}

/**
 * Launcher: a picture picker that works with a remote. The system pickers on TV boxes are either missing or phone-style
 * (touch-only) screens, so this lists the pictures the box has indexed (Pictures, Downloads, Screenshots, USB drives) as a
 * D-pad grid. Own file; used by the Apps row wallpaper.
 */
@Composable
fun PictureBrowserDialog(
    title: String,
    onDismiss: () -> Unit,
    onPicked: (Uri) -> Unit
) {
    val context = LocalContext.current
    var granted by remember { mutableStateOf(hasImagePermission(context)) }
    var denied by remember { mutableStateOf(false) }
    var pictures by remember { mutableStateOf<List<Uri>?>(null) }
    val firstFocus = remember { FocusRequester() }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        granted = ok
        denied = !ok
    }

    LaunchedEffect(Unit) { if (!granted) permissionLauncher.launch(imagePermission()) }
    LaunchedEffect(granted) { if (granted) pictures = queryPictures(context) }
    val list = pictures
    LaunchedEffect(list) { if (!list.isNullOrEmpty()) firstFocus.requestFocusAfterFrames() }

    NuvioDialog(
        onDismiss = onDismiss,
        title = title,
        subtitle = stringResource(R.string.picture_browser_subtitle),
        width = 860.dp,
        usePlatformDefaultWidth = false,
        suppressFirstKeyUp = false
    ) {
        when {
            !granted -> {
                Text(
                    text = stringResource(if (denied) R.string.picture_browser_denied else R.string.picture_browser_asking),
                    style = MaterialTheme.typography.bodyLarge,
                    color = NuvioTheme.colors.TextSecondary
                )
                if (denied) {
                    SettingsActionRow(
                        title = stringResource(R.string.picture_browser_allow),
                        subtitle = null,
                        onClick = { permissionLauncher.launch(imagePermission()) }
                    )
                }
            }
            list == null -> Text(
                text = stringResource(R.string.picture_browser_loading),
                style = MaterialTheme.typography.bodyLarge,
                color = NuvioTheme.colors.TextSecondary
            )
            list.isEmpty() -> Text(
                text = stringResource(R.string.picture_browser_empty),
                style = MaterialTheme.typography.bodyLarge,
                color = NuvioTheme.colors.TextSecondary
            )
            else -> LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(420.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(list, key = { it.toString() }) { uri ->
                    val isFirst = uri == list.first()
                    Card(
                        onClick = { onPicked(uri) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .then(if (isFirst) Modifier.focusRequester(firstFocus) else Modifier),
                        shape = CardDefaults.shape(RoundedCornerShape(10.dp)),
                        colors = CardDefaults.colors(containerColor = NuvioTheme.colors.BackgroundCard),
                        scale = CardDefaults.scale(focusedScale = 1.05f)
                    ) {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            AsyncImage(
                                model = ImageRequest.Builder(context).data(uri).size(480, 270).build(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .padding(0.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
