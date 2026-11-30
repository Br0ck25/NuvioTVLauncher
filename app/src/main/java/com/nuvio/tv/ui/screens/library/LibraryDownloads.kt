package com.nuvio.tv.ui.screens.library

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.nuvio.tv.R
import com.nuvio.tv.core.downloads.VodDownloads
import com.nuvio.tv.ui.theme.NuvioTheme
import java.io.File

/**
 * The Downloads view of Library: titles saved to this device, as posters.
 *
 * A title still saving shows its progress over its own artwork, the way a streaming app does,
 * rather than living in a separate management screen. Only a download has artwork to show, which
 * is why recordings are not part of this view.
 */
@Composable
internal fun LibraryDownloadsHeader(count: Int, activeCount: Int = 0) {
    Column(verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.xs)) {
        Text(
            text = stringResource(R.string.library_downloads_title),
            style = MaterialTheme.typography.headlineSmall,
            color = NuvioTheme.colors.TextPrimary
        )
        Text(
            text = when {
                count == 0 && activeCount == 0 -> stringResource(R.string.library_downloads_empty)
                activeCount > 0 -> stringResource(R.string.library_downloads_summary_active, count, activeCount)
                else -> stringResource(R.string.library_downloads_summary, count)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = NuvioTheme.colors.TextSecondary
        )
    }
}

/**
 * One poster per download.
 *
 * While it is still saving, the artwork is dimmed and a ring in the middle shows how far along it
 * is, with the percentage under it: the same card, rather than a row in another screen.
 *
 * The picture is the copy saved with the download when there is one, so it still draws after the
 * image cache is cleared or the add-on has gone; the stored URL is the fallback, and the title is
 * the last resort.
 */
@Composable
internal fun LibraryDownloadCard(
    item: VodDownloads.Item,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    focusModifier: Modifier = Modifier
) {
    val posterModel = downloadPosterModel(item)
    val saving = item.status == VodDownloads.Status.DOWNLOADING
    Column(
        modifier = focusModifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.xs)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(12.dp))
        ) {
            if (posterModel != null) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(posterModel)
                        .crossfade(false)
                        .build(),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                // No artwork: the title on its own, rather than an empty tile.
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = NuvioTheme.colors.TextSecondary,
                        textAlign = TextAlign.Center,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(NuvioTheme.spacing.sm)
                    )
                }
            }
            if (saving) {
                SavingOverlay(item)
            }
        }
        Text(
            text = item.title,
            style = MaterialTheme.typography.bodyMedium,
            color = NuvioTheme.colors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * The ring and percentage over a poster that is still saving.
 *
 * The percentage is percent of bytes when the server said how large the file is, and otherwise
 * how much has arrived, so it never sits at a fake number: with no size there is simply no
 * percentage and only the ring moves.
 */
@Composable
private fun SavingOverlay(item: VodDownloads.Item) {
    val total = item.totalBytes?.takeIf { it > 0L }
    val fraction = total?.let { (item.bytesDownloaded.toFloat() / it.toFloat()).coerceIn(0f, 1f) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.xs)
        ) {
            DownloadProgressRing(fraction = fraction, modifier = Modifier.size(56.dp))
            Text(
                text = if (fraction != null) "${(fraction * 100).toInt()}%"
                else stringResource(R.string.library_downloads_saving),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )
        }
    }
}

/** A ring that fills clockwise as [fraction] goes from 0 to 1; a turning arc when it is null. */
@Composable
private fun DownloadProgressRing(fraction: Float?, modifier: Modifier = Modifier) {
    // Only runs while there is no size to show: the arc turns so it never looks frozen. A ring
    // with a real fraction is redrawn on each progress update instead.
    val spin: Float = if (fraction == null) {
        val transition = androidx.compose.animation.core.rememberInfiniteTransition(label = "download-ring")
        val angle by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                animation = androidx.compose.animation.core.tween(
                    durationMillis = 1100,
                    easing = androidx.compose.animation.core.LinearEasing
                )
            ),
            label = "download-ring-angle"
        )
        angle
    } else {
        0f
    }
    val accent = NuvioTheme.colors.FocusBackground

    Canvas(modifier = modifier) {
        val stroke = size.minDimension * 0.12f
        val inset = stroke / 2f
        val arcSize = androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke)
        drawArc(
            color = Color.White.copy(alpha = 0.28f),
            startAngle = -90f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = androidx.compose.ui.geometry.Offset(inset, inset),
            size = arcSize,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke)
        )
        val sweep = if (fraction != null) 360f * fraction else 90f
        val start = if (fraction != null) -90f else spin - 90f
        if (sweep > 0f) {
            drawArc(
                color = accent,
                startAngle = start,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = androidx.compose.ui.geometry.Offset(inset, inset),
                size = arcSize,
                style = androidx.compose.ui.graphics.drawscope.Stroke(
                    width = stroke,
                    cap = androidx.compose.ui.graphics.StrokeCap.Round
                )
            )
        }
    }
}

/** The saved artwork if it is still there, else its URL, else nothing. */
internal fun downloadPosterModel(item: VodDownloads.Item): Any? =
    item.posterFile?.takeIf { runCatching { File(it).exists() }.getOrDefault(false) }
        ?: item.poster?.takeIf { it.isNotBlank() }
