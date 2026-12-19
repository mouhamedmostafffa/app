package com.example.dynamicisland.ui

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.telecom.TelecomManager
import android.telephony.TelephonyManager
import androidx.compose.animation.core.animateFloat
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.105f),
                        Color.White.copy(alpha = 0.045f),
                        tint.copy(alpha = 0.095f)
                    )
                )
            )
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
            .background(
                Brush.horizontalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.105f),
                        Color.White.copy(alpha = 0.045f),
                        tint.copy(alpha = 0.10f)
                    )
                )
            )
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
        when (settings.iconStyle) {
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
    val st by IslandBus.callState.collectAsState()
    val info by IslandBus.callInfo.collectAsState()
    val start by IslandBus.callStart.collectAsState()
    val now by rememberNow()
    val label = if (st == TelephonyManager.CALL_STATE_RINGING) (info?.name?.ifBlank { null } ?: tr("مكالمة واردة", "Incoming call"))
    else if (start > 0) fmt(now - start) else tr("مكالمة", "Call")
    CRow("call") {
        Text(tr("اتصال", "CALL"), color = Color(0xFF75D6A1), fontSize = 9.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.width(7.dp))
        CText(label, mini, Modifier.weight(1f))
        Text("●", color = Color(0xFF34C759), fontSize = 10.sp)
    }
}


@Composable
private fun TimerCompact(mini: Boolean) {
    val t by TimerEngine.state.collectAsState()
    val now by rememberNow(500)
    val e = TimerEngine.elapsedAt(t, now)
    val shown = if (t.kind == TimerKind.STOPWATCH) e else t.totalMs - e
    CRow("timer") {
        Text(tr("مؤقت", "TIMER"), color = Color(0xFFC8A2F4), fontSize = 8.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.width(6.dp))
        CText(if (t.status == TimerStatus.DONE) tr("انتهى", "Done") else fmt(shown), mini, Modifier.weight(1f))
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
            if (it.cam) Text("CAM", color = Color(0xFF70D7A3), fontSize = 8.sp, fontWeight = FontWeight.Bold)
            if (it.mic) Text("MIC", color = Color(0xFFFFB36E), fontSize = 8.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(6.dp))
            CText(if (it.cam && it.mic) tr("كاميرا + مايك", "Camera + mic") else if (it.cam) tr("الكاميرا", "Camera") else tr("المايك", "Microphone"), mini, Modifier.weight(1f))
        }
    }
}

@Composable
private fun RecCompact(mini: Boolean) {
    val r by IslandBus.rec.collectAsState()
    val now by rememberNow()
    r?.let {
        CRow("rec") {
            Text("●", color = Color(0xFFFF453A), fontSize = 11.sp)
            Spacer(Modifier.width(6.dp))
            CText(fmt(now - it.since), mini, Modifier.weight(1f))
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
    val start by IslandBus.callStart.collectAsState()
    val now by rememberNow()
    val ringing = st == TelephonyManager.CALL_STATE_RINGING
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("CALL", color = Color(0xFF75D6A1), fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    info?.name?.ifBlank { null } ?: tr("مكالمة", "Call"), fontSize = 18.sp, fontWeight = FontWeight.Bold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Text(
                    if (ringing) tr("مكالمة واردة...", "Incoming call...") else if (start > 0) fmt(now - start) else tr("جارية", "In progress"),
                    fontSize = 13.sp, color = Grey
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            if (ringing) {
                BigBtn(tr("رفض", "Decline"), Color(0xFFFF3B30)) { endCall(ctx, info) }
                BigBtn(tr("رد", "Answer"), Color(0xFF34C759)) { answerCall(ctx, info) }
            } else {
                BigBtn(tr("إنهاء", "End call"), Color(0xFFFF3B30)) { endCall(ctx, info) }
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
        Row(Modifier.fillMaxSize().padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(if (it.cam) "CAM" else "MIC", color = Color(0xFFD5C1FF), fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(14.dp))
            Column {
                Text(
                    if (it.cam && it.mic) tr("الكاميرا والمايك شغالين", "Camera and microphone active") else if (it.cam) tr("الكاميرا شغالة", "Camera active") else tr("المايك شغال", "Microphone active"),
                    fontSize = 17.sp, fontWeight = FontWeight.Bold
                )
                Text(tr("غالبًا بواسطة: ${it.app}", "Likely used by: ${it.app}"), fontSize = 13.sp, color = Grey, maxLines = 1)
            }
        }
    }
}

@Composable
private fun RecExpanded() {
    val r by IslandBus.rec.collectAsState()
    val now by rememberNow()
    r?.let {
        Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("●", color = Color(0xFFFF453A), fontSize = 24.sp)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(tr("تسجيل الشاشة", "Screen recording"), fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text(fmt(now - it.since), fontSize = 15.sp, color = Grey)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                BigBtn(tr("إيقاف التسجيل", "Stop recording"), Color(0xFFFF3B30)) {
                    try {
                        it.stop?.send()
                    } catch (_: Exception) {
                    }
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
                Box(Modifier.fillMaxWidth(f).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(Color(s.accent)))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill(if (running) tr("إيقاف مؤقت", "Pause") else tr("ابدأ", "Start"), Color(s.accent), Color.White) {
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
