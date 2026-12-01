package dev.caraalink.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.caraalink.R
import dev.caraalink.ui.theme.Dash

/**
 * Picture of what to tap in Android Auto: the ⋮ button, then [highlight] in its menu.
 * [compact] is the smaller version that sits inside a card (Setup, Help).
 */
@Composable
fun MenuHint(highlight: String, modifier: Modifier = Modifier, compact: Boolean = false) {
    val spoken = stringResource(R.string.menu_hint_spoken, highlight)
    val chip = RoundedCornerShape(if (compact) 10.dp else 12.dp)
    Row(
        // Read as one sentence; the chips and the arrow mean nothing on their own.
        modifier = modifier.clearAndSetSemantics { contentDescription = spoken },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp),
    ) {
        Box(
            Modifier.background(Dash.Tile, chip).border(1.dp, Dash.TileBorder, chip)
                .padding(horizontal = if (compact) 6.dp else 8.dp, vertical = if (compact) 4.dp else 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.MoreVert, contentDescription = null, tint = Color.White, modifier = Modifier.size(if (compact) 20.dp else 24.dp))
        }
        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = Dash.Muted, modifier = Modifier.size(if (compact) 18.dp else 20.dp))
        Text(
            highlight,
            modifier = Modifier.background(Dash.GlowTeal, chip)
                .padding(horizontal = if (compact) 12.dp else 14.dp, vertical = if (compact) 7.dp else 9.dp),
            color = Dash.Teal,
            style = MaterialTheme.typography.labelLarge,
            fontSize = if (compact) 13.sp else 14.sp,
        )
    }
}
