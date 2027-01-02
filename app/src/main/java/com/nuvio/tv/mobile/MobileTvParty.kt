package com.nuvio.tv.mobile

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Share
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.core.tvlink.OnTvParty
import com.nuvio.tv.core.tvlink.PartyChange
import com.nuvio.tv.core.tvlink.PhoneSays
import com.nuvio.tv.core.tvlink.TvState
import com.nuvio.tv.core.util.knownText
import com.nuvio.tv.music.MusicArtwork
import com.nuvio.tv.music.MusicLook
import com.nuvio.tv.music.rememberMusicQr
import com.nuvio.tv.ui.components.NuvioActionButton
import com.nuvio.tv.ui.components.skinCard
import com.nuvio.tv.ui.screens.party.PartyAvatar
import com.nuvio.tv.ui.screens.party.partyColorOf
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.util.spokenHeading
import com.nuvio.tv.youtube.shareLink

/**
 * The remote's Listening Party tab: starting the party in the TV's Music; then what guests need to join, in plain view and
 * large until the first one is there, over the queue with who added what.
 */
@Composable
internal fun ColumnScope.TvListeningPartyPage(state: PhoneTvState, party: OnTvParty, send: (PhoneSays) -> Unit) {
    var isAdding by remember { mutableStateOf(false) }
    var options by remember { mutableStateOf(false) }
    var isLarge by remember { mutableStateOf(false) }
    val now = state.now
    fun change(what: PartyChange) = send(PhoneSays.Party(what))
    if (!party.running) return StartParty(party, now, ::change)
    if (isAdding) return TvAddSongsPage(now, send) { isAdding = false }
    val nobody = party.guests.isEmpty()
    // Held sideways a phone is too low for the large code, unless it is asked for.
    val startsLarge = nobody && !isSideways()
    val showsLarge = startsLarge || isLarge
    val head: @Composable ColumnScope.() -> Unit = {
        if (showsLarge) {
            LargeInvite(party, if (startsLarge) null else ({ isLarge = false }))
            Row(Modifier.fillMaxWidth().padding(start = NuvioTheme.spacing.lg, end = NuvioTheme.spacing.sm), Arrangement.spacedBy(NuvioTheme.spacing.md), Alignment.CenterVertically) {
                if (nobody) Icon(Icons.Outlined.PersonAdd, null, Modifier.size(24.dp), tint = NuvioTheme.colors.TextSecondary)
                Guests(party, Modifier.weight(1f))
                TapButton(Icons.Default.MoreVert, stringResource(R.string.music_party_options)) { options = true }
            }
        } else SmallInvite(party, onLarger = { isLarge = true }) { options = true }
        PartyProblem(party)
        OnNow(now, send)
        Line()
        Spacer(Modifier.height(NuvioTheme.spacing.sm))
    }
    // Large, it scrolls away with the queue: a small phone has no room for both.
    if (showsLarge && !isSideways()) TvSongQueue(now, send, above = head) { isAdding = true }
    else TvPageParts(head) { TvSongQueue(now, send) { isAdding = true } }
    if (options) MobileSheet({ options = false }) { close ->
        Text(
            stringResource(R.string.music_sidebar_party), Modifier.fillMaxWidth().padding(bottom = NuvioTheme.spacing.sm).spokenHeading(), style = MaterialTheme.typography.titleLarge,
            color = NuvioTheme.colors.TextPrimary, textAlign = TextAlign.Center
        )
        PartyOption(Icons.AutoMirrored.Filled.PlaylistAdd, stringResource(R.string.tv_link_party_open), on = !party.locked) { change(if (party.locked) PartyChange.UNLOCK else PartyChange.LOCK) }
        PartyOption(Icons.Default.ClearAll, stringResource(R.string.music_party_clear_up_next)) { close { change(PartyChange.CLEAR) } }
        PartyOption(Icons.Default.StopCircle, stringResource(R.string.music_party_end)) { close { change(PartyChange.END) } }
    }
}

@Composable
private fun OnNow(now: TvState, send: (PhoneSays) -> Unit) = Row(
    Modifier.fillMaxWidth().padding(horizontal = NuvioTheme.spacing.lg, vertical = NuvioTheme.spacing.sm), Arrangement.spacedBy(NuvioTheme.spacing.md), Alignment.CenterVertically
) {
    MusicArtwork(now.picture, Modifier.size(52.dp), cornerRadius = NuvioTheme.radii.sm, iconSize = 16.dp, name = now.title)
    if (now.title.isEmpty()) TvTitle(stringResource(R.string.music_party_waiting_first), "", Modifier.weight(1f))
    else {
        TvTitle(now.title, now.detail, Modifier.weight(1f))
        PlayPause(now, 48.dp, filled = true, send = send)
        SkipButton(now, forward = true, send)
    }
}

/** Who has joined, by their pictures and how many they are. */
@Composable
private fun Guests(party: OnTvParty, modifier: Modifier, faces: Boolean = true) = Row(modifier, Arrangement.spacedBy(NuvioTheme.spacing.sm), Alignment.CenterVertically) {
    if (faces && party.guests.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(-NuvioTheme.spacing.sm)) {
        party.guests.take(FACES).forEach { Box(Modifier.background(NuvioTheme.colors.Background, CircleShape).padding(2.dp)) { PartyAvatar(it, null, partyColorOf(it), size = 28.dp) } }
    }
    Text(
        when {
            party.locked -> stringResource(R.string.music_party_locked_status)
            party.guests.isEmpty() -> stringResource(R.string.music_party_nobody_yet)
            // A TV with an older version only names them.
            else -> stringResource(R.string.music_party_joined_count, maxOf(party.joined, party.guests.size))
        },
        Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = NuvioTheme.colors.TextSecondary, maxLines = 2
    )
}

/** A song from Spotify that can't be played, or that none come through. */
@Composable
private fun PartyProblem(party: OnTvParty) {
    val text = if (party.spotifyFails) stringResource(R.string.music_party_spotify_fails) else party.missing?.let { stringResource(R.string.music_party_add_failed, it) } ?: return
    Text(text, Modifier.padding(horizontal = NuvioTheme.spacing.lg, vertical = NuvioTheme.spacing.sm), style = MaterialTheme.typography.bodyMedium, color = NuvioTheme.colors.Error)
}

@Composable
private fun Modifier.inviteCard() = fillMaxWidth().padding(horizontal = NuvioTheme.spacing.lg, vertical = NuvioTheme.spacing.sm).skinCard(RoundedCornerShape(NuvioTheme.radii.xl), NuvioTheme.colors.BackgroundCard)

@Composable
private fun NoWifi() = Box(Modifier.inviteCard().padding(NuvioTheme.spacing.lg)) { PartyNote(stringResource(R.string.music_party_connect_wifi)) }

/** The code to scan and its link to send, as large as they get. [onSmaller]: a tap on the code makes room for the queue again. */
@Composable
private fun LargeInvite(party: OnTvParty, onSmaller: (() -> Unit)?) {
    val url = party.url ?: return NoWifi()
    Column(Modifier.inviteCard().padding(NuvioTheme.spacing.lg), Arrangement.spacedBy(NuvioTheme.spacing.md), Alignment.CenterHorizontally) {
        Text(stringResource(R.string.music_party_invite), Modifier.spokenHeading(), style = MaterialTheme.typography.titleLarge, color = NuvioTheme.colors.TextPrimary, textAlign = TextAlign.Center)
        JoinCode(url, 196.dp, stringResource(R.string.music_party_code_smaller), onSmaller)
        TvTitle(stringResource(R.string.music_party_scan_join), stringResource(if (party.locked) R.string.music_party_locked_status else R.string.music_party_everyone), centered = true, underLines = 3)
        val share = rememberShare(url)
        NuvioActionButton(stringResource(R.string.music_party_share_link), share, icon = Icons.Outlined.Share, primary = true, lift = false, maxLines = 2)
    }
}

@Composable
private fun SmallInvite(party: OnTvParty, onLarger: () -> Unit, onOptions: () -> Unit) {
    val url = party.url ?: return NoWifi()
    Row(Modifier.inviteCard().padding(start = NuvioTheme.spacing.md, top = NuvioTheme.spacing.md, bottom = NuvioTheme.spacing.md), verticalAlignment = Alignment.CenterVertically) {
        JoinCode(url, 96.dp, stringResource(R.string.music_party_code_larger), onLarger)
        // The buttons are level with the guests, so that the words over them have the whole width.
        BoxWithConstraints(Modifier.weight(1f).padding(start = NuvioTheme.spacing.md)) {
            val faces = maxWidth >= ROOM_FOR_FACES
            Column {
                TvTitle(stringResource(R.string.music_party_scan_join), "", Modifier.padding(end = NuvioTheme.spacing.md))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Guests(party, Modifier.weight(1f), faces)
                    TapButton(Icons.Outlined.Share, stringResource(R.string.music_party_share_link), onClick = rememberShare(url))
                    TapButton(Icons.Default.MoreVert, stringResource(R.string.music_party_options), onClick = onOptions)
                }
            }
        }
    }
}

/** The code on paper as a camera needs it; a tap, when [onTap] is there, does what [label] says. */
@Composable
private fun JoinCode(url: String, size: Dp, label: String, onTap: (() -> Unit)?) {
    val code = rememberMusicQr(url) ?: return
    Box(
        Modifier.size(size).clip(RoundedCornerShape(NuvioTheme.radii.md)).background(MusicLook.QrPaper)
            .then(if (onTap == null) Modifier else Modifier.clickable(onClickLabel = label, role = Role.Button, onClick = onTap)).padding(size / 16)
    ) { Image(code, stringResource(R.string.music_party_qr), Modifier.fillMaxSize()) }
}

@Composable
private fun rememberShare(url: String): () -> Unit {
    val context = LocalContext.current
    val words = stringResource(R.string.party_share_listening)
    val party = stringResource(R.string.music_sidebar_party)
    return { context.shareLink("$words\n$url", party) }
}

private const val FACES = 3
/** Less than this beside the small code, and only the number of guests fits. */
private val ROOM_FOR_FACES = 230.dp

@Composable
private fun isSideways() = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

/** What a party is over its start; beside each other on a phone held sideways, so that the button is in view. */
@Composable
private fun ColumnScope.StartParty(party: OnTvParty, now: TvState, change: (PartyChange) -> Unit) =
    if (isSideways()) Row(Modifier.weight(1f)) {
        StartPart(Modifier.weight(1f).fillMaxHeight()) { AboutParty() }
        StartPart(Modifier.weight(1f).fillMaxHeight()) { StartButton(party, now, change) }
    } else StartPart(Modifier.weight(1f).fillMaxWidth()) {
        AboutParty()
        StartButton(party, now, change)
    }

@Composable
private fun StartPart(modifier: Modifier, content: @Composable ColumnScope.() -> Unit) = Column(
    modifier.verticalScroll(rememberScrollState()).padding(horizontal = NuvioTheme.spacing.lg, vertical = NuvioTheme.spacing.sm),
    Arrangement.spacedBy(NuvioTheme.spacing.md, Alignment.CenterVertically), Alignment.CenterHorizontally, content
)

@Composable
private fun AboutParty() {
    Box(Modifier.size(84.dp).skinCard(CircleShape, NuvioTheme.colors.BackgroundCard), Alignment.Center) { Icon(Icons.Default.Groups, null, Modifier.size(42.dp), tint = NuvioTheme.colors.TextPrimary) }
    Text(stringResource(R.string.music_sidebar_party), Modifier.spokenHeading(), style = MaterialTheme.typography.headlineSmall, color = NuvioTheme.colors.TextPrimary, textAlign = TextAlign.Center)
    PartyNote(stringResource(R.string.music_party_start_short), TextAlign.Center)
}

@Composable
private fun StartButton(party: OnTvParty, now: TvState, change: (PartyChange) -> Unit) {
    if (now.title.isNotEmpty()) Row(
        Modifier.fillMaxWidth().padding(top = NuvioTheme.spacing.md).skinCard(RoundedCornerShape(NuvioTheme.radii.xl), NuvioTheme.colors.BackgroundCard).padding(NuvioTheme.spacing.md),
        Arrangement.spacedBy(NuvioTheme.spacing.md), Alignment.CenterVertically
    ) {
        MusicArtwork(now.picture, Modifier.size(52.dp), cornerRadius = NuvioTheme.radii.sm, iconSize = 16.dp, name = now.title)
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.music_party_starts_label), style = MaterialTheme.typography.bodySmall, color = NuvioTheme.colors.TextSecondary)
            TvTitle(now.title, if (party.queued > 0) pluralStringResource(R.plurals.music_party_more_queued, party.queued, party.queued) else now.detail)
        }
    }
    NuvioActionButton(
        stringResource(R.string.music_party_start_title), { change(PartyChange.START) }, Modifier.fillMaxWidth(), primary = true, lift = false,
        textModifier = Modifier.fillMaxWidth(), maxLines = 2 // In the middle
    )
    party.error?.let { Text(knownText(it), style = MaterialTheme.typography.bodyMedium, color = NuvioTheme.colors.Error, textAlign = TextAlign.Center) }
}

/** The page to invite people to a party on the TV. [content] gets how large a code may be. */
@Composable
internal fun ColumnScope.PartyInvitePage(onClose: () -> Unit, content: @Composable ColumnScope.(Dp) -> Unit) {
    BackHandler(onBack = onClose)
    Row(Modifier.fillMaxWidth().padding(start = NuvioTheme.spacing.sm, end = NuvioTheme.spacing.lg), verticalAlignment = Alignment.CenterVertically) {
        TapButton(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back), onClick = onClose)
        TvTitle(stringResource(R.string.party_open_seat), "", Modifier.weight(1f), large = true)
    }
    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
        // All of the code is in view, on a phone held sideways too.
        val code = minOf(CODE, maxHeight - NuvioTheme.spacing.lg * 2)
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = NuvioTheme.spacing.lg), Arrangement.spacedBy(NuvioTheme.spacing.md), Alignment.CenterHorizontally) { content(code) }
    }
}

private val CODE = 220.dp

/** The code of a web page for guests on this Wi-Fi, and a button that sends its address with [words] before it. */
@Composable
internal fun GuestCode(url: String, spoken: String, title: String, help: String, words: String, party: String, size: Dp = CODE) {
    val context = LocalContext.current
    rememberMusicQr(url)?.let { code ->
        Box(Modifier.size(size).clip(RoundedCornerShape(NuvioTheme.radii.lg)).background(MusicLook.QrPaper).padding(NuvioTheme.spacing.md)) {
            Image(code, spoken, Modifier.fillMaxSize())
        }
    }
    TvTitle(title, help, Modifier.padding(horizontal = NuvioTheme.spacing.xl), centered = true, underLines = 3)
    NuvioActionButton(stringResource(R.string.nutube_share), { context.shareLink("$words\n$url", party) }, icon = Icons.Outlined.Share, compact = true, lift = false)
}

@Composable
private fun Line() = Spacer(Modifier.fillMaxWidth().height(1.dp).background(NuvioTheme.colors.Border))
