package com.nuvio.tv.ui.screens.addon

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.ui.components.NuvioMenuDialog
import com.nuvio.tv.ui.components.NuvioMenuRow
import com.nuvio.tv.ui.components.NuvioRowCard
import com.nuvio.tv.ui.theme.NuvioTheme

private val AUTO_REFRESH_CHOICES = listOf(0, 1, 3, 6, 12, 24)

/** How often add-ons refresh on their own; OK picks from a menu. */
@Composable
internal fun AutoRefreshAddonsCard(viewModel: AddonManagerViewModel, modifier: Modifier = Modifier) {
    val hours by viewModel.autoRefreshHours.collectAsState(initial = 0)
    var picking by remember { mutableStateOf(false) }

    NuvioRowCard(
        onClick = { picking = true },
        modifier = modifier.fillMaxWidth().semantics { role = Role.Button },
        shape = RoundedCornerShape(NuvioTheme.radii.xxl),
        lift = true
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.lg),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.addon_auto_refresh),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = NuvioTheme.colors.TextPrimary
                )
                Text(
                    stringResource(R.string.addon_auto_refresh_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = NuvioTheme.colors.TextSecondary
                )
            }
            Text(choiceLabel(hours), style = MaterialTheme.typography.titleSmall, color = NuvioTheme.colors.TextSecondary)
        }
    }

    if (picking) {
        NuvioMenuDialog(
            title = stringResource(R.string.addon_auto_refresh),
            onDismiss = { picking = false },
            // Opened by a press, not a hold: there is no key release to swallow.
            suppressFirstKeyUp = false
        ) {
            AUTO_REFRESH_CHOICES.forEach { choice ->
                NuvioMenuRow(
                    choiceLabel(choice),
                    value = if (choice == hours) "✓" else null, // theme-check: ok: a symbol, not text
                    onClick = { viewModel.setAutoRefreshHours(choice); picking = false }
                )
            }
        }
    }
}

@Composable
private fun choiceLabel(hours: Int): String =
    if (hours <= 0) stringResource(R.string.addon_auto_refresh_off)
    else pluralStringResource(R.plurals.addon_auto_refresh_hours, hours, hours)
