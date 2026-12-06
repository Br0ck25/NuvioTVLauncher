package com.nuvio.tv.mobile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text

/** Home on a phone: the hero's "View Details" button and the page dots under it, like the official app. */
@Composable
fun MobileHomeHeroActions(canOpen: Boolean, onOpen: () -> Unit, count: Int, index: Int, modifier: Modifier = Modifier) {
    if (!rememberIsMobileView()) return
    Column(modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (canOpen) {
            Box(
                Modifier
                    .height(44.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color.White.copy(alpha = 0.18f))
                    .mobileTap(onClick = onOpen)
                    .padding(horizontal = 28.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("View Details", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        if (count > 1) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                val shown = minOf(count, 6)
                val active = index.coerceIn(0, shown - 1)
                repeat(shown) { i ->
                    Box(
                        Modifier
                            .size(if (i == active) 8.dp else 6.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = if (i == active) 1f else 0.4f))
                    )
                }
            }
        }
    }
}
