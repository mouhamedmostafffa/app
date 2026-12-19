package com.example.dynamicisland.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

internal enum class PlaybackGlyph { PREVIOUS, PLAY, PAUSE, NEXT }

/** Small platform-style playback symbols drawn as vector paths, not emoji/text glyphs. */
@Composable
internal fun MediaControlButton(
    glyph: PlaybackGlyph,
    primary: Boolean = false,
    onClick: () -> Unit
) {
    val foreground = if (primary) Color(0xFF111116) else Color.White
    Box(
        Modifier.size(if (primary) 44.dp else 38.dp)
            .clip(CircleShape)
            .background(if (primary) Color.White else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(20.dp)) {
            val w = size.width
            val h = size.height
            when (glyph) {
                PlaybackGlyph.PLAY -> {
                    val p = Path().apply {
                        moveTo(w * .24f, h * .12f)
                        lineTo(w * .82f, h * .5f)
                        lineTo(w * .24f, h * .88f)
                        close()
                    }
                    drawPath(p, foreground)
                }
                PlaybackGlyph.PAUSE -> {
                    drawRoundRect(foreground, topLeft = androidx.compose.ui.geometry.Offset(w * .2f, h * .12f), size = androidx.compose.ui.geometry.Size(w * .2f, h * .76f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * .04f))
                    drawRoundRect(foreground, topLeft = androidx.compose.ui.geometry.Offset(w * .6f, h * .12f), size = androidx.compose.ui.geometry.Size(w * .2f, h * .76f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * .04f))
                }
                PlaybackGlyph.PREVIOUS, PlaybackGlyph.NEXT -> {
                    val forward = glyph == PlaybackGlyph.NEXT
                    val first = Path().apply {
                        if (forward) {
                            moveTo(w * .18f, h * .12f); lineTo(w * .62f, h * .5f); lineTo(w * .18f, h * .88f)
                        } else {
                            moveTo(w * .82f, h * .12f); lineTo(w * .38f, h * .5f); lineTo(w * .82f, h * .88f)
                        }
                        close()
                    }
                    val second = Path().apply {
                        if (forward) {
                            moveTo(w * .53f, h * .12f); lineTo(w * .91f, h * .5f); lineTo(w * .53f, h * .88f)
                        } else {
                            moveTo(w * .47f, h * .12f); lineTo(w * .09f, h * .5f); lineTo(w * .47f, h * .88f)
                        }
                        close()
                    }
                    drawPath(first, foreground)
                    drawPath(second, foreground)
                }
            }
        }
    }
}
