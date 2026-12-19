package com.example.dynamicisland.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.dynamicisland.core.IslandBus
import com.example.dynamicisland.data.Cfg

/** iOS-inspired vertical volume HUD, intentionally hosted in its own non-touchable overlay. */
@Composable
internal fun VolumeHud() {
    val cfg by Cfg.flow.collectAsState()
    val volume by IslandBus.volume.collectAsState()
    val visible = cfg.modVolumeHud && cfg.replaceSystemVolumeUi && volume != null
    val v = volume
    val target = if (v == null) 0f else (v.level.toFloat() / v.max.coerceAtLeast(1)).coerceIn(0f, 1f)
    val fraction by animateFloatAsState(target, animationSpec = tween(130), label = "volume-level")

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(130)) + slideInHorizontally(initialOffsetX = { -it / 2 }, animationSpec = tween(170)),
            exit = fadeOut(tween(180)) + slideOutHorizontally(targetOffsetX = { -it / 2 }, animationSpec = tween(180))
        ) {
            Column(
                Modifier.width(42.dp).height(154.dp)
                    .clip(CircleShape)
                    .background(Color(0xE817171B))
                    .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    Modifier.width(7.dp).height(94.dp).clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Box(
                        Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(fraction)
                            .clip(CircleShape).background(Color.White)
                    )
                }
                SpeakerGlyph()
            }
        }
    }
}

@Composable
private fun SpeakerGlyph() {
    Canvas(Modifier.size(18.dp)) {
        val c = Color.White.copy(alpha = 0.92f)
        val sw = 1.7.dp.toPx()
        val w = size.width
        val h = size.height
        val speaker = androidx.compose.ui.graphics.Path().apply {
            moveTo(w * .12f, h * .39f)
            lineTo(w * .32f, h * .39f)
            lineTo(w * .57f, h * .18f)
            lineTo(w * .57f, h * .82f)
            lineTo(w * .32f, h * .61f)
            lineTo(w * .12f, h * .61f)
            close()
        }
        drawPath(speaker, c)
        drawArc(c, -48f, 96f, false, Offset(w * .39f, h * .20f), Size(w * .54f, h * .60f), style = Stroke(sw, cap = StrokeCap.Round))
    }
}
