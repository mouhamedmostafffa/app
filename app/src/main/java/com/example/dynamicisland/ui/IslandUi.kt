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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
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

internal fun activityAccent(id: String, s: IslandSettings): Color {
    if (!s.perActivityThemes) return Color(s.accent)
    return when (id) {
        "call" -> Color(0xFF55D6A2)
        "timer" -> Color(0xFFC6A0FF)
        "notif" -> Color(0xFF79B9FF)
        "media" -> Color(0xFFDD9CFF)
        "volume" -> Color(0xFF9DB7FF)
        "privacy" -> Color(0xFFFFB86B)
        "rec" -> Color(0xFFFF6961)
        "prayer" -> Color(0xFFD7C3FF)
        else -> Color(s.accent)
    }
}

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
    val layoutDirection = LocalLayoutDirection.current

    val notif by IslandBus.notif.collectAsState()
    val media by IslandBus.media.collectAsState()
    val callState by IslandBus.callState.collectAsState()
    val priv by IslandBus.privacy.collectAsState()
    val rec by IslandBus.rec.collectAsState()
    val trans by IslandBus.transient.collectAsState()
    val prayer by IslandBus.prayerSoon.collectAsState()
    val volume by IslandBus.volume.collectAsState()
    val timer by TimerEngine.state.collectAsState()
    val expanded by IslandBus.expanded.collectAsState()
    val dash by IslandBus.dashboard.collectAsState()
    val sel by IslandBus.selected.collectAsState()

    // الأولوية: مكالمة > تايمر بينتهي > إشعار > حدث > صلاة > خصوصية > تسجيل شاشة > تايمر شغال > ميديا
    val acts = buildList<ActItem> {
        if (callState != TelephonyManager.CALL_STATE_IDLE && s.modCall) add(ActItem("call", 1000))
        if (volume != null && s.modVolumeHud) add(ActItem("volume", 92))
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
    }.map { item ->
        val boostedId = when (s.priorityMode) {
            1 -> "media"
            2 -> "notif"
            3 -> "timer"
            else -> null
        }
        val boost = if (item.id == boostedId && item.id != "call") 35 else 0
        item.copy(prio = item.prio + boost)
    }.sortedByDescending { it.prio }

    val primary = acts.firstOrNull { it.id == sel }?.id ?: acts.firstOrNull()?.id
    val secondary = acts.firstOrNull { it.id != primary }?.id
    val actKey = acts.joinToString(",") { it.id }

    LaunchedEffect(acts.isEmpty()) {
        if (acts.isEmpty()) IslandBus.expanded.value = false
    }

    val quickPeek by IslandBus.quickPeek.collectAsState()
    LaunchedEffect(expanded, dash, primary, s.autoCollapseSeconds, quickPeek) {
        val seconds = if (quickPeek) 2 else s.autoCollapseSeconds.coerceIn(0, 30)
        if (expanded && !dash && seconds > 0) {
            kotlinx.coroutines.delay(seconds * 1000L)
            if (IslandBus.expanded.value && !IslandBus.dashboard.value) {
                IslandBus.expanded.value = false
                IslandBus.quickPeek.value = false
                if (primary == "volume") IslandBus.volume.value = null
            }
        }
    }

    val mode = when {
        dash -> Mode.DASH
        acts.isEmpty() -> Mode.IDLE
        expanded -> Mode.EXPANDED
        else -> Mode.COMPACT
    }
    val split = mode == Mode.COMPACT && secondary != null

    // Keep a small, consistent edge inset. Adaptive expanded mode grows with
    // the display instead of being capped by a fixed phone-sized width.
    val safeScreenWidth = (screenW - 4).coerceAtLeast(180)
    val (tw, th) = when (mode) {
        Mode.IDLE -> minOf(if (s.shape == 2) s.idleH else s.idleW, safeScreenWidth) to s.idleH
        Mode.COMPACT -> {
            val adaptiveCompact = if (split) (screenW * 0.68f).toInt() else (screenW * 0.54f).toInt()
            val compactWidth = if (s.adaptiveWidth) maxOf(s.compactW, adaptiveCompact) else s.compactW
            minOf(compactWidth, safeScreenWidth) to if (split) maxOf(s.compactH, 44) else s.compactH
        }
        Mode.EXPANDED -> {
            val expandedWidth = if (s.adaptiveWidth) maxOf(s.expandedW, (screenW * 0.96f).toInt()) else s.expandedW
            minOf(expandedWidth, safeScreenWidth) to s.expandedH
        }
        Mode.DASH -> {
            val dashWidth = if (s.adaptiveWidth) maxOf(s.expandedW, (screenW * 0.96f).toInt()) else maxOf(s.expandedW, 370)
            minOf(dashWidth, safeScreenWidth) to 440
        }
    }

    val spec = when (s.animationPreset) {
        1 -> spring<Dp>(dampingRatio = 0.48f, stiffness = Spring.StiffnessHigh)
        2 -> spring<Dp>(dampingRatio = 0.92f, stiffness = Spring.StiffnessLow)
        else -> spring<Dp>(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow)
    }
    val w by animateDpAsState(tw.dp, spec, label = "w")
    val h by animateDpAsState(th.dp, spec, label = "h")

    val shape = islandShape(s, h / 2)
    val bg = Color(s.bgColor).copy(alpha = s.opacity)
    val accent = primary?.let { activityAccent(it, s) } ?: Color(s.accent)
    val gradientAccent = when (s.gradientPreset) {
        1 -> Color(0xFF9B6BFF)
        2 -> Color(0xFF64A9FF)
        3 -> Color(0xFF43D7A0)
        4 -> Color(0xFFFFB45F)
        else -> Color(s.accent)
    }
    val surfaceBrush = if (s.glassGradient) {
        Brush.linearGradient(
            listOf(
                bg.copy(alpha = s.opacity),
                gradientAccent.copy(alpha = if (s.glassEnabled) 0.34f else 0.14f),
                bg.copy(alpha = s.opacity * 0.94f),
                gradientAccent.copy(alpha = if (s.glassEnabled) 0.14f else 0.06f)
            )
        )
    } else androidx.compose.ui.graphics.SolidColor(bg)
    val glowElevation = (s.glassGlow.coerceIn(0, 100) / 14f).dp
    val edgeAlpha = (s.glassBorder.coerceIn(0, 100) / 220f + s.glassGlow.coerceIn(0, 100) / 380f).coerceIn(0f, 0.85f)

    val gestures = if (mode == Mode.DASH) {
        Modifier
    } else {
        val onDouble: ((Offset) -> Unit)? =
            if (s.gDouble != GA.NONE) fun(o: Offset) { perform(s.gDouble, ctx, acts, primary) } else null
        Modifier
            .pointerInput(s.gTap, s.gLong, s.gDouble, mode, actKey, primary, secondary, layoutDirection) {
                detectTapGestures(
                    onTap = { tapOffset ->
                        if (mode == Mode.COMPACT && secondary != null && primary != null && s.gTap == GA.TOGGLE) {
                            val firstSegmentIsRight = layoutDirection == LayoutDirection.Rtl
                            val tappedPrimary = if (firstSegmentIsRight) {
                                tapOffset.x >= size.width / 2f
                            } else {
                                tapOffset.x < size.width / 2f
                            }
                            IslandBus.selected.value = if (tappedPrimary) primary else secondary
                            IslandBus.expanded.value = true
                        } else {
                            perform(s.gTap, ctx, acts, primary)
                        }
                    },
                    onLongPress = { perform(s.gLong, ctx, acts, primary) },
                    onDoubleTap = onDouble,
                )
            }
            .pointerInput(s.gSwipeUp, s.gSwipeDown, s.gSwipeSide, s.gestureThresholdDp, mode, actKey, primary) {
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
                        val thr = s.gestureThresholdDp.coerceIn(16, 100).dp.toPx()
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
            .shadow(if (s.glassEnabled) glowElevation else 0.dp, shape, clip = false)
            .clip(shape)
            .background(surfaceBrush)
            .border(
                (0.5f + s.glassBorder.coerceIn(0, 100) / 100f).dp,
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = edgeAlpha * 0.52f),
                        accent.copy(alpha = edgeAlpha),
                        Color.White.copy(alpha = edgeAlpha * 0.34f)
                    )
                ),
                shape
            )
            .then(gestures)
    ) {
        AnimatedContent(
            targetState = Triple(
                mode,
                if (mode == Mode.DASH) null else primary,
                if (mode == Mode.DASH) null else secondary
            ),
            transitionSpec = {
                val fadeInMs = if (s.animationPreset == 2) 300 else 190
                val fadeOutMs = if (s.animationPreset == 2) 210 else 120
                (fadeIn(tween(fadeInMs)) + scaleIn(
                    initialScale = if (s.animationPreset == 1) 0.94f else 0.975f,
                    animationSpec = when (s.animationPreset) {
                        1 -> spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessHigh)
                        2 -> spring(dampingRatio = 0.95f, stiffness = Spring.StiffnessLow)
                        else -> spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)
                    }
                )) togetherWith fadeOut(tween(fadeOutMs))
            },
            label = "dynamic-island-content"
        ) { (shownMode, shownPrimary, shownSecondary) ->
            when (shownMode) {
                Mode.IDLE -> {}
                Mode.DASH -> Dashboard(s)
                Mode.COMPACT -> {
                    val shownPair = listOfNotNull(shownPrimary, shownSecondary).take(2)
                    if (shownPair.size >= 2) {
                        DualCompactView(shownPair[0], shownPair[1], s, (acts.size - 2).coerceAtLeast(0))
                    } else if (shownPrimary != null) {
                        CompactView(shownPrimary, false, s)
                    }
                }
                Mode.EXPANDED -> {
                    Box(Modifier.fillMaxSize()) {
                        if (shownPrimary != null) {
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .padding(bottom = if (shownSecondary != null) 42.dp else 0.dp)
                            ) {
                                ExpandedView(shownPrimary, s)
                            }
                        }
                        if (shownSecondary != null) {
                            Column(
                                Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 5.dp)
                            ) {
                                SecondaryActivityPill(
                                    id = shownSecondary,
                                    s = s,
                                    overflowCount = (acts.size - 2).coerceAtLeast(0)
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
            IslandBus.quickPeek.value = false
            IslandBus.dashboard.value = !IslandBus.dashboard.value
        }
        GA.PEEK -> {
            if (Cfg.value.quickPeekEnabled && acts.isNotEmpty()) {
                IslandBus.quickPeek.value = true
                IslandBus.expanded.value = true
            }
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
