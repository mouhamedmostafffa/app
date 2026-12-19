package com.example.dynamicisland.ui

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.telecom.TelecomManager
import android.telephony.TelephonyManager
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.material3.Slider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dynamicisland.core.CallInfo
import com.example.dynamicisland.core.IslandBus
import com.example.dynamicisland.core.LrcLine
import com.example.dynamicisland.core.Lyrics
import com.example.dynamicisland.core.MediaData
import com.example.dynamicisland.core.Reply
import com.example.dynamicisland.core.TimerEngine
import com.example.dynamicisland.core.TimerKind
import com.example.dynamicisland.core.TimerStatus
import com.example.dynamicisland.data.IslandSettings
import com.example.dynamicisland.data.Cfg

private val Grey = Color(0xFFAAAAAA)

@Composable
private fun PrivacyGlyph(camera: Boolean, tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(20.dp)) {
        val sw = 1.8.dp.toPx()
        if (camera) {
            drawRoundRect(
                tint,
                topLeft = Offset(size.width * 0.10f, size.height * 0.27f),
                size = Size(size.width * 0.80f, size.height * 0.58f),
                cornerRadius = CornerRadius(size.width * 0.12f),
                style = Stroke(sw)
            )
            val lens = Path().apply {
                moveTo(size.width * 0.27f, size.height * 0.27f)
                lineTo(size.width * 0.39f, size.height * 0.13f)
                lineTo(size.width * 0.62f, size.height * 0.13f)
                lineTo(size.width * 0.72f, size.height * 0.27f)
            }
            drawPath(lens, tint, style = Stroke(sw, cap = StrokeCap.Round))
            drawCircle(tint, radius = size.minDimension * 0.13f, center = Offset(size.width * 0.51f, size.height * 0.56f), style = Stroke(sw))
        } else {
            drawRoundRect(
                tint,
                topLeft = Offset(size.width * 0.37f, size.height * 0.08f),
                size = Size(size.width * 0.26f, size.height * 0.54f),
                cornerRadius = CornerRadius(size.width * 0.16f),
                style = Stroke(sw)
            )
            drawArc(
                tint, 0f, 180f, false,
                topLeft = Offset(size.width * 0.20f, size.height * 0.28f),
                size = Size(size.width * 0.60f, size.height * 0.53f),
                style = Stroke(sw, cap = StrokeCap.Round)
            )
            drawLine(tint, Offset(size.width * 0.50f, size.height * 0.80f), Offset(size.width * 0.50f, size.height * 0.94f), sw, StrokeCap.Round)
            drawLine(tint, Offset(size.width * 0.34f, size.height * 0.94f), Offset(size.width * 0.66f, size.height * 0.94f), sw, StrokeCap.Round)
        }
    }
}

@Composable
private fun PhoneGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(22.dp)) {
        val p = Path().apply {
            moveTo(size.width * 0.24f, size.height * 0.13f)
            cubicTo(size.width * 0.15f, size.height * 0.18f, size.width * 0.18f, size.height * 0.40f, size.width * 0.38f, size.height * 0.61f)
            cubicTo(size.width * 0.58f, size.height * 0.82f, size.width * 0.80f, size.height * 0.85f, size.width * 0.87f, size.height * 0.74f)
            lineTo(size.width * 0.73f, size.height * 0.57f)
            lineTo(size.width * 0.57f, size.height * 0.65f)
            cubicTo(size.width * 0.47f, size.height * 0.60f, size.width * 0.39f, size.height * 0.52f, size.width * 0.34f, size.height * 0.42f)
            lineTo(size.width * 0.42f, size.height * 0.27f)
            close()
        }
        drawPath(p, tint)
    }
}

@Composable
private fun PhoneActionButton(answer: Boolean, onClick: () -> Unit) {
    val fill = if (answer) Color(0xFF25D366) else Color(0xFFFF3B45)
    Box(
        Modifier.size(43.dp).clip(CircleShape).background(fill).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { PhoneGlyph(Color.White, Modifier.rotate(if (answer) 0f else 135f)) }
}

@Composable
private fun HotspotGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(20.dp)) {
        val stroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
        val center = Offset(size.width * 0.5f, size.height * 0.78f)
        drawArc(tint, 220f, 100f, false, Offset(size.width * .10f, size.height * .18f), Size(size.width * .80f, size.height * .72f), style = stroke)
        drawArc(tint, 225f, 90f, false, Offset(size.width * .27f, size.height * .38f), Size(size.width * .46f, size.height * .48f), style = stroke)
        drawCircle(tint, radius = 1.8.dp.toPx(), center = center)
    }
}

@Composable
private fun TimerActionButton(kind: Int, onClick: () -> Unit) {
    Box(
        Modifier.size(30.dp).clip(CircleShape)
            .background(if (kind == 2) Color(0xFF28282E) else Color(0xFFFFB547).copy(alpha = 0.18f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(13.dp)) {
            val c = if (kind == 2) Color.White.copy(alpha = 0.86f) else Color(0xFFFFB547)
            val sw = 1.8.dp.toPx()
            when (kind) {
                0 -> {
                    drawRoundRect(c, Offset(size.width * .18f, size.height * .12f), Size(size.width * .18f, size.height * .76f), cornerRadius = CornerRadius(1.dp.toPx()))
                    drawRoundRect(c, Offset(size.width * .64f, size.height * .12f), Size(size.width * .18f, size.height * .76f), cornerRadius = CornerRadius(1.dp.toPx()))
                }
                1 -> {
                    val path = Path().apply { moveTo(size.width * .27f, size.height * .12f); lineTo(size.width * .84f, size.height * .5f); lineTo(size.width * .27f, size.height * .88f); close() }
                    drawPath(path, c)
                }
                else -> {
                    drawLine(c, Offset(size.width * .2f, size.height * .2f), Offset(size.width * .8f, size.height * .8f), sw, StrokeCap.Round)
                    drawLine(c, Offset(size.width * .8f, size.height * .2f), Offset(size.width * .2f, size.height * .8f), sw, StrokeCap.Round)
                }
            }
        }
    }
}

// =============== الحجم المصغّر ===============

@Composable
internal fun CompactView(id: String, mini: Boolean, s: IslandSettings) {
    when (id) {
        "call" -> CallCompact(mini)
        "timer" -> TimerCompact(mini)
        "notif" -> NotifCompact(mini)
        "transient" -> TransientCompact(mini)
        "prayer" -> PrayerCompact(mini)
        "privacy" -> PrivacyCompact(mini)
        "rec" -> RecCompact(mini)
        "media" -> MediaCompact(mini)
        "volume" -> VolumeCompact(mini)
        "hotspot" -> HotspotCompact(mini)
    }
}

/** Two concurrent activities in a single, balanced glass capsule. */
@Composable
internal fun DualCompactView(firstId: String, secondId: String, s: IslandSettings, overflowCount: Int = 0) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 5.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ActivityGlassSegment(firstId, s, Modifier.weight(1f))
        Box(
            Modifier
                .width(1.dp)
                .fillMaxHeight(0.56f)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.20f))
        )
        ActivityGlassSegment(secondId, s, Modifier.weight(1f))
        if (overflowCount > 0) {
            Box(
                Modifier.padding(start = 2.dp).clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.10f)).padding(horizontal = 5.dp, vertical = 3.dp)
            ) {
                Text("+$overflowCount", color = Color.White.copy(alpha = 0.82f), fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun ActivityGlassSegment(id: String, s: IslandSettings, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(15.dp)
    val tint = activityAccent(id, s)
    Box(
        modifier
            .fillMaxHeight()
            .clip(shape)
            .background(Color(0xFF17171B).copy(alpha = 0.96f))
            .border(0.8.dp, tint.copy(alpha = 0.38f), shape)
    ) {
        // Keep the existing activity-specific renderer so timers, calls and media
        // continue to update live without duplicating their business logic.
        CompactView(id, mini = true, s = s)
    }
}

/** A compact live summary for the second activity while the first is expanded. */
@Composable
internal fun SecondaryActivityPill(id: String, s: IslandSettings, overflowCount: Int = 0) {
    val shape = RoundedCornerShape(15.dp)
    val tint = activityAccent(id, s)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
            .clip(shape)
            .background(Color(0xFF17171B).copy(alpha = 0.96f))
            .border(0.8.dp, tint.copy(alpha = 0.42f), shape),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.weight(1f)) {
            CompactView(id, mini = true, s = s)
        }
        if (overflowCount > 0) {
            Text(
                "+$overflowCount",
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(end = 10.dp)
            )
        }
    }
}

@Composable
private fun CRow(activityId: String, content: @Composable RowScope.() -> Unit) {
    val settings by Cfg.flow.collectAsState()
    val tint = activityAccent(activityId, settings)
    val badge = when (activityId) {
        "call" -> "C"
        "timer" -> "T"
        "notif" -> "N"
        "transient" -> "E"
        "prayer" -> "P"
        "privacy" -> "S"
        "rec" -> "R"
        "volume" -> "V"
        "media" -> "M"
        else -> "•"
    }
    val monogram = when (activityId) {
        "call" -> "CL"
        "timer" -> "TM"
        "notif" -> "NT"
        "transient" -> "EV"
        "prayer" -> "PR"
        "privacy" -> "SC"
        "rec" -> "RC"
        "volume" -> "VL"
        "media" -> "MD"
        else -> "DI"
    }
    Row(
        Modifier.fillMaxSize().padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (activityId == "privacy" || activityId == "hotspot") {
            Spacer(Modifier.width(4.dp))
        } else when (settings.iconStyle) {
            1 -> Box(
                Modifier.size(18.dp).clip(CircleShape).background(tint.copy(alpha = 0.92f)),
                contentAlignment = Alignment.Center
            ) { Text(badge, color = Color(0xFF101014), fontSize = 9.sp, fontWeight = FontWeight.Black) }
            2 -> Box(
                Modifier.clip(RoundedCornerShape(6.dp))
                    .background(tint.copy(alpha = 0.16f))
                    .border(0.8.dp, tint.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) { Text(monogram, color = tint, fontSize = 7.sp, fontWeight = FontWeight.Bold) }
            else -> Box(
                Modifier.size(18.dp).clip(RoundedCornerShape(6.dp))
                    .background(tint.copy(alpha = 0.12f))
                    .border(0.8.dp, tint.copy(alpha = 0.42f), RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center
            ) { Text(badge, color = tint, fontSize = 9.sp, fontWeight = FontWeight.Bold) }
        }
        Spacer(Modifier.width(6.dp))
        Row(Modifier.weight(1f).fillMaxHeight(), verticalAlignment = Alignment.CenterVertically, content = content)
    }
}

@Composable
private fun CText(t: String, mini: Boolean, modifier: Modifier = Modifier) {
    Text(
        t, color = Color.White, fontSize = if (mini) 11.sp else 12.sp, maxLines = 1,
        overflow = TextOverflow.Ellipsis, modifier = modifier
    )
}

@Composable
private fun CallCompact(mini: Boolean) {
    val ctx = LocalContext.current
    val st by IslandBus.callState.collectAsState()
    val info by IslandBus.callInfo.collectAsState()
    // Snapshot the delegated value: a stable local can be smart-cast by Kotlin.
    val callIcon = info?.icon
    val start by IslandBus.callStart.collectAsState()
    val locked by IslandBus.keyguardLocked.collectAsState()
    val now by rememberNow()
    val ringing = st == TelephonyManager.CALL_STATE_RINGING

    // Keep caller avatar on the left and call actions on the right, like the
    // supplied iPhone reference, even when the rest of the app is Arabic/RTL.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        if (ringing && !mini) {
            Row(
                Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                if (!locked && callIcon != null) Thumb(callIcon, 42.dp, 50.dp)
                else Box(Modifier.size(38.dp).clip(CircleShape).background(Color.White.copy(alpha = .10f)), contentAlignment = Alignment.Center) { PhoneGlyph(Color.White) }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Phone", color = Grey, fontSize = 10.sp, maxLines = 1)
                    Text(
                        if (locked) tr("مكالمة واردة", "Incoming call") else info?.name?.ifBlank { null } ?: tr("مكالمة واردة", "Incoming call"),
                        color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
                PhoneActionButton(answer = false) { endCall(ctx, info) }
                PhoneActionButton(answer = true) { answerCall(ctx, info) }
            }
        } else {
            val label = if (ringing) tr("مكالمة واردة", "Incoming call")
            else if (start > 0) fmt(now - start) else tr("مكالمة", "Call")
            CRow("call") {
                PhoneGlyph(Color(0xFF34C759), Modifier.size(18.dp))
                Spacer(Modifier.width(7.dp))
                CText(label, mini, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun TimerCompact(mini: Boolean) {
    val t by TimerEngine.state.collectAsState()
    val now by rememberNow(500)
    val e = TimerEngine.elapsedAt(t, now)
    val shown = if (t.kind == TimerKind.STOPWATCH) e else (t.totalMs - e).coerceAtLeast(0)
    if (mini) {
        CRow("timer") {
            Text("T", color = Color(0xFFFFB547), fontSize = 9.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(6.dp))
            CText(fmt(shown), true, Modifier.weight(1f))
        }
    } else {
        val running = t.status == TimerStatus.RUNNING
        Row(
            Modifier.fillMaxSize().padding(3.dp).clip(CircleShape)
                .background(Color(0xFF0B0B0D))
                .border(1.25.dp, Color(0xFFFFB547).copy(alpha = .90f), CircleShape)
                .padding(horizontal = 6.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TimerActionButton(if (running) 0 else 1) { if (running) TimerEngine.pause() else TimerEngine.start() }
            TimerActionButton(2) { TimerEngine.reset() }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                Text(if (t.kind == TimerKind.STOPWATCH) tr("Stopwatch", "Stopwatch") else tr("مؤقت", "Timer"), color = Color(0xFFFFC36B), fontSize = 8.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                Text(fmt(shown), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        }
    }
}

@Composable
private fun NotifCompact(mini: Boolean) {
    val n by IslandBus.notif.collectAsState()
    n?.let {
        CRow("notif") {
            Thumb(it.icon, if (mini) 16.dp else 20.dp, 6.dp)
            Spacer(Modifier.width(8.dp))
            CText(it.title.ifBlank { it.appName }, mini, Modifier.weight(1f))
        }
    }
}

@Composable
private fun TransientCompact(mini: Boolean) {
    val t by IslandBus.transient.collectAsState()
    val pulse = androidx.compose.animation.core.rememberInfiniteTransition(label = "transient-pulse")
    val pulseAlpha = pulse.animateFloat(
        initialValue = 0.42f,
        targetValue = 1f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(820),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
        ),
        label = "transient-alpha"
    ).value
    t?.let {
        CRow("transient") {
            if (it.id == "plug") {
                Text("CHG", color = Color(0xFF63E6A3).copy(alpha = pulseAlpha), fontSize = 8.sp, fontWeight = FontWeight.Bold)
            } else if (it.id == "network") {
                Text("NET", color = Color(0xFF80B9FF), fontSize = 8.sp, fontWeight = FontWeight.Bold)
            } else {
                Text("•", color = Color(0xFFB77BFF), fontSize = 18.sp)
            }
            Spacer(Modifier.width(6.dp))
            CText(it.title, mini, Modifier.weight(1f))
        }
    }
}

@Composable
private fun PrayerCompact(mini: Boolean) {
    val p by IslandBus.prayerSoon.collectAsState()
    val wall by rememberWall()
    p?.let {
        CRow("prayer") {
            Text(tr("صلاة", "PRAYER"), color = Color(0xFFD5C1FF), fontSize = 8.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(6.dp))
            val prayer = localizedPrayer(it.name)
            CText(if (it.now) tr("حان وقت $prayer", "Time for $prayer") else "$prayer ${fmt(it.atMs - wall)}", mini, Modifier.weight(1f))
        }
    }
}

@Composable
private fun PrivacyCompact(mini: Boolean) {
    val p by IslandBus.privacy.collectAsState()
    p?.let {
        CRow("privacy") {
            if (it.cam) PrivacyGlyph(camera = true, tint = Color(0xFF70D7A3))
            if (it.cam && it.mic) Spacer(Modifier.width(5.dp))
            if (it.mic) PrivacyGlyph(camera = false, tint = Color(0xFFFFB36E))
        }
    }
}

@Composable
private fun RecCompact(mini: Boolean) {
    val r by IslandBus.rec.collectAsState()
    val now by rememberNow()
    r?.let { record ->
        if (mini) {
            CRow("rec") {
                Box(Modifier.size(7.dp).clip(CircleShape).background(Color(0xFFFF453A)))
                Spacer(Modifier.width(6.dp))
                CText(fmt(now - record.since), true, Modifier.weight(1f))
            }
        } else {
            Row(
                Modifier.fillMaxSize().padding(horizontal = 11.dp, vertical = 5.dp)
                    .clip(CircleShape).background(Color(0xFF0B0B0D))
                    .border(1.dp, Color(0xFFFF453A).copy(alpha = .76f), CircleShape)
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(Color(0xFFFF453A)))
                Text(tr("تسجيل الشاشة", "Screen Recording"), color = Color.White, fontSize = 10.sp, maxLines = 1, modifier = Modifier.weight(1f))
                Text(fmt(now - record.since), color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Box(Modifier.size(27.dp).clip(CircleShape).background(Color(0xFF26262B)).clickable {
                    runCatching { record.stop?.send() }
                }, contentAlignment = Alignment.Center) {
                    Box(Modifier.size(9.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFFFF453A)))
                }
            }
        }
    }
}

@Composable
private fun HotspotCompact(mini: Boolean) {
    CRow("hotspot") {
        HotspotGlyph(Color.White, Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        CText(tr("نقطة اتصال", "Hotspot"), mini, Modifier.weight(1f))
    }
}

@Composable
private fun HotspotExpanded() {
    val ctx = LocalContext.current
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.Center) {
        Text(tr("نقطة الاتصال الشخصية", "Personal Hotspot"), fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        Text(tr("إدارة نقطة الاتصال من إعدادات أندرويد", "Manage hotspot from Android settings"), fontSize = 12.sp, color = Grey)
        Spacer(Modifier.height(14.dp))
        Pill(tr("فتح إعدادات نقطة الاتصال", "Open hotspot settings")) {
            runCatching { ctx.startActivity(Intent("android.settings.TETHER_SETTINGS").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                .onFailure { runCatching { ctx.startActivity(Intent(android.provider.Settings.ACTION_WIRELESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
        }
    }
}

@Composable
private fun VolumeCompact(mini: Boolean) {
    val volume by IslandBus.volume.collectAsState()
    val v = volume ?: return
    val pct = (v.level * 100 / v.max.coerceAtLeast(1)).coerceIn(0, 100)
    CRow("volume") {
        Text("VOL", color = Color(0xFFD8C2F5), fontSize = 9.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.width(8.dp))
        CText("$pct%", mini, Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
            repeat(5) { i ->
                Box(
                    Modifier.width(3.dp).height((5 + i * 2).dp)
                        .clip(CircleShape)
                        .background(if (pct > i * 20) Color(0xFFD8C2F5) else Color.White.copy(alpha = 0.22f))
                )
            }
        }
    }
}

@Composable
private fun VolumeExpanded() {
    val ctx = LocalContext.current
    val volume by IslandBus.volume.collectAsState()
    val v = volume ?: return
    val audio = remember(ctx) { ctx.getSystemService(AudioManager::class.java) }
    var level by remember(v.level, v.max, v.streamType) { mutableFloatStateOf(v.level.toFloat()) }
    val max = v.max.coerceAtLeast(1)
    Column(
        Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(tr("مستوى الصوت", "VOLUME"), color = Grey, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text("${level.toInt() * 100 / max}%", fontSize = 34.sp, fontWeight = FontWeight.Bold)
        Slider(
            value = level.coerceIn(0f, max.toFloat()),
            onValueChange = {
                level = it
                try {
                    audio.setStreamVolume(v.streamType, it.toInt(), AudioManager.FLAG_REMOVE_SOUND_AND_VIBRATE)
                } catch (_: SecurityException) {
                }
            },
            valueRange = 0f..max.toFloat()
        )
        Text(tr("اسحب للتحكم في مستوى الصوت", "Slide to adjust volume"), color = Grey, fontSize = 11.sp)
    }
}

@Composable
private fun MediaCompact(mini: Boolean) {
    val m by IslandBus.media.collectAsState()
    m?.let {
        CRow("media") {
            Thumb(it.art, if (mini) 18.dp else 22.dp, 6.dp)
            Spacer(Modifier.width(6.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                Text(
                    it.title.ifBlank { tr("تشغيل الموسيقى", "Now playing") },
                    color = Color.White,
                    fontSize = if (mini) 8.sp else 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!mini) {
                    Text(
                        it.artist,
                        color = Grey,
                        fontSize = 8.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(4.dp))
            Bars(it.playing, Color(0xFFD3A2FF))
        }
    }
}

// =============== الحجم الموسّع ===============

@Composable
internal fun ExpandedView(id: String, s: IslandSettings) {
    CompositionLocalProvider(LocalContentColor provides Color.White) {
        when (id) {
            "call" -> CallExpanded()
            "timer" -> TimerExpanded(s)
            "notif" -> NotifExpanded(s)
            "transient" -> TransientExpanded()
            "prayer" -> PrayerExpanded()
            "privacy" -> PrivacyExpanded()
            "rec" -> RecExpanded()
            "media" -> MediaExpanded(s)
            "volume" -> VolumeExpanded()
            "hotspot" -> HotspotExpanded()
        }
    }
}


private fun localizedPrayer(name: String): String = when (name) {
    "الفجر" -> tr("الفجر", "Fajr")
    "الشروق" -> tr("الشروق", "Sunrise")
    "الظهر" -> tr("الظهر", "Dhuhr")
    "العصر" -> tr("العصر", "Asr")
    "المغرب" -> tr("المغرب", "Maghrib")
    "العشاء" -> tr("العشاء", "Isha")
    else -> name
}

private fun answerCall(ctx: Context, info: CallInfo?) {
    try {
        ctx.getSystemService(TelecomManager::class.java).acceptRingingCall()
    } catch (_: Exception) {
        try {
            info?.answer?.send()
        } catch (_: Exception) {
        }
    }
}

private fun endCall(ctx: Context, info: CallInfo?) {
    try {
        val ok = ctx.getSystemService(TelecomManager::class.java).endCall()
        if (!ok) info?.decline?.send()
    } catch (_: Exception) {
        try {
            info?.decline?.send()
        } catch (_: Exception) {
        }
    }
}

@Composable
private fun CallExpanded() {
    val ctx = LocalContext.current
    val st by IslandBus.callState.collectAsState()
    val info by IslandBus.callInfo.collectAsState()
    // Snapshot the delegated value: a stable local can be smart-cast by Kotlin.
    val callIcon = info?.icon
    val start by IslandBus.callStart.collectAsState()
    val locked by IslandBus.keyguardLocked.collectAsState()
    val now by rememberNow()
    val ringing = st == TelephonyManager.CALL_STATE_RINGING
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 17.dp), verticalArrangement = Arrangement.SpaceBetween) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (!locked && callIcon != null) Thumb(callIcon, 52.dp, 50.dp)
            else Box(Modifier.size(48.dp).clip(CircleShape).background(Color.White.copy(alpha = .10f)), contentAlignment = Alignment.Center) { PhoneGlyph(Color.White) }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("Phone", color = Grey, fontSize = 11.sp)
                Text(
                    if (locked) tr("مكالمة", "Call") else info?.name?.ifBlank { null } ?: tr("مكالمة", "Call"),
                    fontSize = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Text(if (ringing) tr("مكالمة واردة", "Incoming call") else if (start > 0) fmt(now - start) else tr("جارية", "In progress"), fontSize = 12.sp, color = Grey)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
            if (ringing) {
                PhoneActionButton(answer = false) { endCall(ctx, info) }
                Spacer(Modifier.width(14.dp))
                PhoneActionButton(answer = true) { answerCall(ctx, info) }
            } else {
                PhoneActionButton(answer = false) { endCall(ctx, info) }
            }
        }
    }
}

@Composable
private fun TimerExpanded(s: IslandSettings) {
    Box(Modifier.fillMaxSize().padding(12.dp), contentAlignment = Alignment.Center) {
        TimerPanel(s, big = false)
    }
}

@Composable
private fun NotifExpanded(s: IslandSettings) {
    val ctx = LocalContext.current
    val n by IslandBus.notif.collectAsState()
    val data = n ?: return
    val defaultRepliesAr = "تمام|ثواني وأرد|مشغول دلوقتي|شكراً"
    val legacyDefaultRepliesAr = "تمام 👍|ثواني وأرد|مشغول دلوقتي|شكراً"
    val repliesRaw = if (AppLanguageState.language == "en" && s.quickReplies in setOf(defaultRepliesAr, legacyDefaultRepliesAr)) "Okay|One moment|Busy right now|Thanks" else s.quickReplies
    val replies = repliesRaw.split('|').map { it.trim() }.filter { it.isNotEmpty() }
    Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Thumb(data.icon, 34.dp, 10.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(data.appName, color = Grey, fontSize = 11.sp, maxLines = 1)
                Text(
                    data.title, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
            if (data.intent != null) {
                Text(
                    tr("فتح", "Open"), color = Color(s.accent), fontSize = 13.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            try {
                                data.intent.send()
                            } catch (_: Exception) {
                            }
                            IslandBus.collapse()
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
        Text(
            data.text, color = Color(0xFFDDDDDD), fontSize = 13.sp,
            maxLines = if (data.reply != null) 2 else 4, overflow = TextOverflow.Ellipsis
        )
        if (data.reply != null) {
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                replies.forEach { r ->
                    Pill(r) { if (Reply.send(ctx, data.reply, r)) IslandBus.collapse() }
                }
                Pill(tr("رد", "Reply")) {
                    IslandBus.replyAction = data.reply
                    IslandBus.replyTitle = data.title
                    try {
                        ctx.startActivity(
                            Intent(ctx, QuickInputActivity::class.java)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).putExtra("mode", "reply")
                        )
                    } catch (_: Exception) {
                    }
                    IslandBus.collapse()
                }
            }
        }
    }
}

@Composable
private fun TransientExpanded() {
    val t by IslandBus.transient.collectAsState()
    t?.let {
        Row(Modifier.fillMaxSize().padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("•", color = Color(0xFFB77BFF), fontSize = 32.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(14.dp))
            Column {
                Text(it.title, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 3, overflow = TextOverflow.Ellipsis)
                if (it.sub.isNotEmpty()) Text(it.sub, fontSize = 13.sp, color = Grey, maxLines = 2)
            }
        }
    }
}

@Composable
private fun PrayerExpanded() {
    val p by IslandBus.prayerSoon.collectAsState()
    val wall by rememberWall()
    p?.let {
        Row(Modifier.fillMaxSize().padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("PRAYER", color = Color(0xFFD5C1FF), fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(14.dp))
            Column {
                Text(
                    if (it.now) tr("حان وقت صلاة ${localizedPrayer(it.name)}", "Time for ${localizedPrayer(it.name)}") else tr("صلاة ${localizedPrayer(it.name)}", "${localizedPrayer(it.name)} prayer"),
                    fontSize = 18.sp, fontWeight = FontWeight.Bold
                )
                if (!it.now) Text(tr("باقي ${fmt(it.atMs - wall)}", "In ${fmt(it.atMs - wall)}"), fontSize = 15.sp, color = Grey)
            }
        }
    }
}

@Composable
private fun PrivacyExpanded() {
    val p by IslandBus.privacy.collectAsState()
    p?.let {
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 16.dp), verticalArrangement = Arrangement.Center) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                if (it.cam) PrivacyGlyph(camera = true, tint = Color(0xFF70D7A3), modifier = Modifier.size(28.dp))
                if (it.mic) PrivacyGlyph(camera = false, tint = Color(0xFFFFB36E), modifier = Modifier.size(28.dp))
            }

        }
    }
}

@Composable
private fun RecExpanded() {
    val r by IslandBus.rec.collectAsState()
    val now by rememberNow()
    r?.let { record ->
        Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                Box(Modifier.size(12.dp).clip(CircleShape).background(Color(0xFFFF453A)))
                Column {
                    Text(tr("تسجيل الشاشة", "Screen Recording"), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Text(fmt(now - record.since), fontSize = 25.sp, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                Box(
                    Modifier.size(48.dp).clip(CircleShape).background(Color(0xFFFF453A)).clickable {
                        runCatching { record.stop?.send() }
                    }, contentAlignment = Alignment.Center
                ) {
                    Box(Modifier.size(15.dp).clip(RoundedCornerShape(3.dp)).background(Color.White))
                }
            }
        }
    }
}

@Composable
private fun MediaExpanded(s: IslandSettings) {
    val m by IslandBus.media.collectAsState()
    val data: MediaData = m ?: return
    val now by rememberNow(300)
    val pos = if (data.playing) data.pos + ((now - data.posTime) * data.speed).toLong() else data.pos
    val frac = if (data.duration > 0) (pos.toFloat() / data.duration).coerceIn(0f, 1f) else 0f
    val ctrl = IslandBus.mediaController

    val lines by produceState<List<LrcLine>>(emptyList(), data.title, data.artist) {
        value = if (s.modLyrics) Lyrics.fetch(data.title, data.artist, data.duration) else emptyList()
    }
    val line = if (lines.isEmpty()) "" else lines.lastOrNull { it.ms <= pos + 250 }?.text.orEmpty()

    Column(Modifier.fillMaxSize().padding(horizontal = 17.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Thumb(data.art, 54.dp, 11.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(data.title, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(data.artist, color = Grey, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Bars(data.playing, Color(0xFFD3A2FF))
        }
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            if (line.isNotBlank()) Text(line, color = Color(0xFFE5D4F6), fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.fillMaxWidth())
            else Text(tr("يتم الآن تشغيل", "NOW PLAYING"), color = Color(0xFF8E839C), fontSize = 9.sp, letterSpacing = 1.4.sp)
        }
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(3.dp)).background(Color(0x40FFFFFF))) {
                Box(Modifier.fillMaxWidth(frac).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(Color.White))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(fmt(pos), color = Grey, fontSize = 9.sp)
                Text("-${fmt((data.duration - pos).coerceAtLeast(0))}", color = Grey, fontSize = 9.sp)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            MediaControlButton(PlaybackGlyph.PREVIOUS) { ctrl?.transportControls?.skipToPrevious() }
            Spacer(Modifier.width(22.dp))
            MediaControlButton(if (data.playing) PlaybackGlyph.PAUSE else PlaybackGlyph.PLAY, primary = true) {
                if (data.playing) ctrl?.transportControls?.pause() else ctrl?.transportControls?.play()
            }
            Spacer(Modifier.width(22.dp))
            MediaControlButton(PlaybackGlyph.NEXT) { ctrl?.transportControls?.skipToNext() }
        }
    }
}

// =============== لوحة المؤقت (مشتركة مع الداشبورد) ===============

@Composable
internal fun TimerPanel(s: IslandSettings, big: Boolean) {
    val t by TimerEngine.state.collectAsState()
    val now by rememberNow(250)
    val e = TimerEngine.elapsedAt(t, now)
    val countdown = t.kind != TimerKind.STOPWATCH
    val shown = if (countdown) (t.totalMs - e).coerceAtLeast(0) else e
    val running = t.status == TimerStatus.RUNNING
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            when (t.kind) {
                TimerKind.FOCUS -> tr("تركيز", "Focus")
                TimerKind.BREAK -> tr("استراحة", "Break")
                TimerKind.STOPWATCH -> tr("ساعة إيقاف", "Stopwatch")
            } + if (t.status == TimerStatus.DONE) tr(" — انتهى", " — done") else "",
            fontSize = 13.sp, color = Grey
        )
        Text(fmt(shown), fontSize = if (big) 46.sp else 36.sp, fontWeight = FontWeight.Bold)
        if (countdown) {
            val f = if (t.totalMs > 0) (e.toFloat() / t.totalMs).coerceIn(0f, 1f) else 0f
            Box(Modifier.fillMaxWidth(0.8f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color(0x40FFFFFF))) {
                Box(Modifier.fillMaxWidth(f).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(Color(0xFFFFB547)))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill(if (running) tr("إيقاف مؤقت", "Pause") else tr("ابدأ", "Start"), Color(0xFFFFB547), Color(0xFF171717)) {
                if (running) TimerEngine.pause() else TimerEngine.start()
            }
            Pill(tr("إعادة", "Reset")) { TimerEngine.reset() }
        }
        if (big) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Pill(tr("تركيز", "Focus")) { TimerEngine.select(TimerKind.FOCUS, s.focusMin * 60_000L) }
                Pill(tr("راحة", "Break")) { TimerEngine.select(TimerKind.BREAK, s.breakMin * 60_000L) }
                Pill(tr("إيقاف", "Stopwatch")) { TimerEngine.select(TimerKind.STOPWATCH, 0L) }
            }
        }
    }
}
