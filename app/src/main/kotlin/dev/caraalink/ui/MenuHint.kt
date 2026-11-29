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
import dev.caraalink.R
import dev.caraalink.ui.theme.Dash

/** Picture of what to tap in Android Auto: the ⋮ button, then [highlight] in its menu. */
@Composable
fun MenuHint(highlight: String, modifier: Modifier = Modifier) {
    val spoken = stringResource(R.string.menu_hint_spoken, highlight)
    val chip = RoundedCornerShape(12.dp)
    Row(
        // Read as one sentence; the chips and the arrow mean nothing on their own.
        modifier = modifier.clearAndSetSemantics { contentDescription = spoken },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier.background(Dash.Tile, chip).border(1.dp, Dash.TileBorder, chip).padding(horizontal = 8.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.MoreVert, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
        }
        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = Dash.Muted, modifier = Modifier.size(20.dp))
        Text(
            highlight,
            modifier = Modifier.background(Dash.GlowTeal, chip).padding(horizontal = 14.dp, vertical = 9.dp),
            color = Dash.Teal,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}
