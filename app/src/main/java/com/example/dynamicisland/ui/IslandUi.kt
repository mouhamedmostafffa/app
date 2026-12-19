package com.example.dynamicisland.ui

import android.content.Context
import android.content.Intent
import android.media.session.PlaybackState
import android.telephony.TelephonyManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp
import com.example.dynamicisland.core.IslandBus
import com.example.dynamicisland.core.TimerEngine
import com.example.dynamicisland.core.TimerStatus
import com.example.dynamicisland.data.Cfg
import com.example.dynamicisland.data.GA
import com.example.dynamicisland.data.IslandSettings
import kotlin.math.abs

internal enum class Mode { IDLE, COMPACT, EXPANDED, DASH }
internal data class ActItem(val id: String, val prio: Int)

@Composable
fun IslandRoot() {
    val s by Cfg.flow.collectAsState()
    val hidden by IslandBus.hidden.collectAsState()
    AppLanguageState.language = s.language
    val direction = if (s.language == "en") LayoutDirection.Ltr else LayoutDirection.Rtl
    CompositionLocalProvider(LocalLayoutDirection provides direction) {
        if (s.enabled && !hidden) IslandBody(s)
    }
}

private fun islandShape(s: IslandSettings, maxR: Dp): Shape = when (s.shape) {
    1 -> RoundedCornerShape(minOf(s.cornerRadius.dp, maxR).coerceAtLeast(0.dp))
    3 -> RoundedCornerShape(
        topStart = 0.dp, topEnd = 0.dp,
        bottomEnd = minOf(s.cornerRadius.dp, maxR).coerceAtLeast(0.dp),
        bottomStart = minOf(s.cornerRadius.dp, maxR).coerceAtLeast(0.dp)
    )
    4 -> RoundedCornerShape(
        topStart = minOf(s.customTop.dp, maxR).coerceAtLeast(0.dp),
        topEnd = minOf(s.customTop.dp, maxR).coerceAtLeast(0.dp),
        bottomEnd = minOf(s.customBottom.dp, maxR).coerceAtLeast(0.dp),
        bottomStart = minOf(s.customBottom.dp, maxR).coerceAtLeast(0.dp)
    )
    else -> RoundedCornerShape(minOf(maxR, 44.dp).coerceAtLeast(0.dp))
}

@Composable
private fun IslandBody(s: IslandSettings) {
    val ctx = LocalContext.current
    val screenW = LocalConfiguration.current.screenWidthDp

    val notif by IslandBus.notif.collectAsState()
    val media by IslandBus.media.collectAsState()
    val callState by IslandBus.callState.collectAsState()
    val priv by IslandBus.privacy.collectAsState()
    val rec by IslandBus.rec.collectAsState()
    val trans by IslandBus.transient.collectAsState()
    val prayer by IslandBus.prayerSoon.collectAsState()
    val timer by TimerEngine.state.collectAsState()
    val expanded by IslandBus.expanded.collectAsState()
    val dash by IslandBus.dashboard.collectAsState()
    val sel by IslandBus.selected.collectAsState()

    // الأولوية: مكالمة > تايمر بينتهي > إشعار > حدث > صلاة > خصوصية > تسجيل شاشة > تايمر شغال > ميديا
    val acts = buildList<ActItem> {
        if (callState != TelephonyManager.CALL_STATE_IDLE && s.modCall) add(ActItem("call", 100))
        if (timer.status == TimerStatus.DONE && s.modTimer) add(ActItem("timer", 95))
        if (notif != null && s.modNotif) add(ActItem("notif", 90))
        if (trans != null) add(ActItem("transient", 85))
        if (prayer != null) add(ActItem("prayer", 80))
        if (priv != null && s.modPrivacy) add(ActItem("privacy", 70))
        if (rec != null && s.modRec) add(ActItem("rec", 65))
        if ((timer.status == TimerStatus.RUNNING || timer.status == TimerStatus.PAUSED) && s.modTimer) {
            add(ActItem("timer", 60))
        }
        if (media != null && s.modMedia) add(ActItem("media", 50))
    }.sortedByDescending { it.prio }

    val primary = acts.firstOrNull { it.id == sel }?.id ?: acts.firstOrNull()?.id
    val secondary = acts.firstOrNull { it.id != primary }?.id
    val actKey = acts.joinToString(",") { it.id }

    LaunchedEffect(acts.isEmpty()) {
        if (acts.isEmpty()) IslandBus.expanded.value = false
    }

    val mode = when {
        dash -> Mode.DASH
        acts.isEmpty() -> Mode.IDLE
        expanded -> Mode.EXPANDED
        else -> Mode.COMPACT
    }
    val split = mode == Mode.COMPACT && secondary != null

    val (tw, th) = when (mode) {
        Mode.IDLE -> (if (s.shape == 2) s.idleH else s.idleW) to s.idleH
        Mode.COMPACT -> (if (split) s.compactW + 70 else s.compactW) to s.compactH
        Mode.EXPANDED -> minOf(maxOf(s.expandedW, 320), screenW - 16) to s.expandedH
        Mode.DASH -> minOf(maxOf(s.expandedW, 370), screenW - 16) to 392
    }

    val spec = spring<Dp>(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow)
    val w by animateDpAsState(tw.dp, spec, label = "w")
    val h by animateDpAsState(th.dp, spec, label = "h")

    val shape = islandShape(s, h / 2)
    val bg = Color(s.bgColor).copy(alpha = s.opacity)

    val gestures = if (mode == Mode.DASH) {
        Modifier
    } else {
        val onDouble: ((Offset) -> Unit)? =
            if (s.gDouble != GA.NONE) fun(o: Offset) { perform(s.gDouble, ctx, acts, primary) } else null
        Modifier
            .pointerInput(s.gTap, s.gLong, s.gDouble, mode, actKey, primary) {
                detectTapGestures(
                    onTap = { perform(s.gTap, ctx, acts, primary) },
                    onLongPress = { perform(s.gLong, ctx, acts, primary) },
                    onDoubleTap = onDouble,
                )
            }
            .pointerInput(s.gSwipeUp, s.gSwipeDown, s.gSwipeSide, mode, actKey, primary) {
                var dx = 0f
                var dy = 0f
                detectDragGestures(
                    onDragStart = {
                        dx = 0f
                        dy = 0f
                    },
                    onDrag = { change, amount ->
                        change.consume()
                        dx += amount.x
                        dy += amount.y
                    },
                    onDragEnd = {
                        val thr = 40.dp.toPx()
                        if (abs(dy) >= abs(dx)) {
                            if (dy < -thr) perform(s.gSwipeUp, ctx, acts, primary)
                            else if (dy > thr) perform(s.gSwipeDown, ctx, acts, primary)
                        } else if (abs(dx) > thr) {
                            perform(s.gSwipeSide, ctx, acts, primary)
                        }
                    },
                )
            }
    }

    Box(
        modifier = Modifier
            .size(w.coerceAtLeast(0.dp), h.coerceAtLeast(0.dp))
            .clip(shape)
            .background(bg)
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(
                        Color(0xFF5B3C75).copy(alpha = 0.55f),
                        Color(s.accent).copy(alpha = 0.52f),
                        Color(0xFF4A315F).copy(alpha = 0.42f)
                    )
                ),
                shape
            )
            .then(gestures)
    ) {
        AnimatedContent(
            targetState = mode to if (mode == Mode.DASH) null else primary,
            transitionSpec = {
                (fadeIn(tween(190)) + scaleIn(initialScale = 0.975f, animationSpec = tween(190))) togetherWith fadeOut(tween(120))
            },
            label = "dynamic-island-content"
        ) { (shownMode, shownPrimary) ->
            when (shownMode) {
                Mode.IDLE -> {}
                Mode.DASH -> Dashboard(s)
                Mode.COMPACT -> {
                    val shownSecondary = acts.firstOrNull { it.id != shownPrimary }?.id
                    val shownSplit = shownSecondary != null
                    if (shownSplit && shownPrimary != null && shownSecondary != null) {
                        Row(Modifier.fillMaxSize()) {
                            Box(Modifier.weight(1f).fillMaxHeight()) { CompactView(shownPrimary, true, s) }
                            Box(Modifier.weight(1f).fillMaxHeight()) { CompactView(shownSecondary, true, s) }
                        }
                    } else if (shownPrimary != null) {
                        CompactView(shownPrimary, false, s)
                    }
                }
                Mode.EXPANDED -> Box(Modifier.fillMaxSize()) {
                    if (shownPrimary != null) ExpandedView(shownPrimary, s)
                    if (acts.size > 1) {
                        Row(
                            Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            acts.forEach { a ->
                                Box(
                                    Modifier.size(5.dp).clip(CircleShape)
                                        .background(if (a.id == shownPrimary) Color.White else Color(0x55FFFFFF))
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------------- الإيماءات ----------------

private fun perform(a: Int, ctx: Context, acts: List<ActItem>, primary: String?) {
    when (a) {
        GA.TOGGLE -> {
            if (IslandBus.dashboard.value) IslandBus.collapse()
            else if (acts.isEmpty()) IslandBus.dashboard.value = true
            else if (IslandBus.expanded.value) IslandBus.collapse()
            else IslandBus.expanded.value = true
        }
        GA.OPEN_APP -> openApp(ctx)
        GA.DISMISS -> {
            IslandBus.dismiss(primary)
            IslandBus.collapse()
        }
        GA.PLAY -> {
            val c = IslandBus.mediaController
            if (c != null) {
                if (c.playbackState?.state == PlaybackState.STATE_PLAYING) c.transportControls.pause()
                else c.transportControls.play()
            }
        }
        GA.NEXT -> IslandBus.mediaController?.transportControls?.skipToNext()
        GA.SOURCE -> openSource(ctx, primary)
        GA.CYCLE -> {
            if (acts.size >= 2) {
                val i = acts.indexOfFirst { it.id == primary }
                IslandBus.selected.value = acts[(i + 1).mod(acts.size)].id
            }
        }
        GA.DASH -> {
            IslandBus.expanded.value = false
            IslandBus.dashboard.value = !IslandBus.dashboard.value
        }
    }
}

private fun openSource(ctx: Context, primary: String?) {
    try {
        when (primary) {
            "notif" -> {
                IslandBus.notif.value?.intent?.send()
                IslandBus.collapse()
            }
            "media" -> {
                val pkg = IslandBus.media.value?.pkg
                val i = if (pkg != null) ctx.packageManager.getLaunchIntentForPackage(pkg) else null
                if (i != null) ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            "rec" -> IslandBus.rec.value?.open?.send()
            else -> openApp(ctx)
        }
    } catch (_: Exception) {
    }
}

internal fun openApp(ctx: Context) {
    try {
        ctx.startActivity(Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Exception) {
    }
}
