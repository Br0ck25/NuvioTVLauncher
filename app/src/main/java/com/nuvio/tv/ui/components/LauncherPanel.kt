@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.nuvio.tv.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.nuvio.tv.ui.theme.NuvioTheme

/*
 * Launcher: the panel look for the launcher's own menus and settings (the Launcher settings page, the app menu,
 * Change icon). One rounded row per option: an icon, a short label and, at the right, its value in small capitals.
 * Choices change in place with ‹ › (Left/Right), switches read ON or OFF. A row may carry one short line under its
 * label saying what it does.
 */

private val RowShape = RoundedCornerShape(14.dp)
private val RowFill = Color.White.copy(alpha = 0.05f)
private val RowEdge = Color.White.copy(alpha = 0.07f)
private val ValueColor = Color(0xFFAEB7C3)
private val OverlineColor = Color(0xFF8D97A4)

/** The panel's title, with an optional small overline (APPEARANCE, APP) and something at its left (an app icon). */
@Composable
fun LauncherPanelHeader(title: String, overline: String? = null, leading: (@Composable () -> Unit)? = null) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        leading?.invoke()
        Column {
            Text(title, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (overline != null) {
                Text(overline.uppercase(), color = OverlineColor, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.2.sp)
            }
        }
    }
}

/** A small heading over a group of rows. */
@Composable
fun LauncherSectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        color = OverlineColor,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 1.2.sp,
        modifier = modifier.padding(start = 4.dp, top = 14.dp, bottom = 2.dp)
    )
}

/** One option. [value] shows at the right in small capitals; [chevron] marks a row that opens something. */
@Composable
fun LauncherRow(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    value: String? = null,
    chevron: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    /** One short line under the label: what the option does. */
    description: String? = null,
    valueContent: (@Composable () -> Unit)? = null
) {
    Surface(
        onClick = onClick,
        onLongClick = onLongClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth().heightIn(min = 52.dp),
        shape = ClickableSurfaceDefaults.shape(RowShape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = RowFill,
            contentColor = NuvioTheme.colors.TextPrimary,
            focusedContainerColor = NuvioTheme.colors.FocusRing.copy(alpha = 0.14f),
            focusedContentColor = Color.White,
            disabledContainerColor = RowFill.copy(alpha = 0.025f)
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(BorderStroke(1.dp, RowEdge), shape = RowShape),
            focusedBorder = Border(BorderStroke(2.dp, NuvioTheme.colors.FocusRing), shape = RowShape)
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 12.dp, vertical = if (description != null) 9.dp else 0.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (icon != null) {
                Box(
                    Modifier.size(32.dp).background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) { Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp)) }
            } else {
                Spacer(Modifier.width(4.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    label,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (description != null) {
                    Text(description, color = ValueColor, fontSize = 12.5.sp, lineHeight = 16.sp, modifier = Modifier.padding(top = 2.dp))
                }
            }
            when {
                valueContent != null -> valueContent()
                value != null -> ValueText(value)
            }
            if (chevron) Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = ValueColor, modifier = Modifier.size(20.dp))
        }
    }
}

/**
 * A choice among a few [options], changed in place: Left and Right step through them (wrapping round), OK steps
 * forward. Shown as ‹ VALUE ›.
 */
@Composable
fun <T> LauncherChoiceRow(
    label: String,
    options: List<T>,
    selected: T,
    optionLabel: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    description: String? = null
) {
    val index = options.indexOf(selected).coerceAtLeast(0)
    fun step(by: Int) {
        if (options.isEmpty()) return
        onSelect(options[(index + by + options.size) % options.size])
    }
    LauncherRow(
        label = label,
        icon = icon,
        description = description,
        onClick = { step(1) },
        modifier = modifier.onPreviewKeyEvent { event ->
            if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
            when (event.key) {
                Key.DirectionLeft -> { step(-1); true }
                Key.DirectionRight -> { step(1); true }
                else -> false
            }
        },
        valueContent = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ValueText("‹")
                ValueText(options.getOrNull(index)?.let { optionLabel(it) } ?: "")
                ValueText("›")
            }
        }
    )
}

/** A switch, shown as ON or OFF. */
@Composable
fun LauncherToggleRow(
    label: String,
    checked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    description: String? = null,
    onText: String = "On",
    offText: String = "Off"
) {
    LauncherRow(
        label = label,
        icon = icon,
        description = description,
        onClick = onToggle,
        modifier = modifier,
        valueContent = {
            Box(
                Modifier
                    .background(if (checked) NuvioTheme.colors.FocusRing.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f), RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    (if (checked) onText else offText).uppercase(),
                    color = if (checked) Color.White else ValueColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.sp
                )
            }
        }
    )
}

@Composable
private fun ValueText(text: String) {
    Text(text.uppercase(), color = ValueColor, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp, maxLines = 1)
}
