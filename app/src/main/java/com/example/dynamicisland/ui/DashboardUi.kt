package com.example.dynamicisland.ui

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.provider.CalendarContract
import android.provider.Settings
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.net.TrafficStats
import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dynamicisland.core.Calc
import com.example.dynamicisland.core.InfoRepo
import com.example.dynamicisland.core.IslandBus
import com.example.dynamicisland.core.Store
import com.example.dynamicisland.core.Translate
import com.example.dynamicisland.data.IslandSettings
import com.example.dynamicisland.data.Cfg
import com.example.dynamicisland.util.BatteryInfo
import com.example.dynamicisland.util.SysStats
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Grey = Color(0xFFAAAAAA)

/** لوحة الأدوات: بتفتح من الجزيرة الخاملة (ضغطة) أو بسحب لتحت. */
@Composable
internal fun Dashboard(s: IslandSettings) {
    var tab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        tr("مؤقت", "Timer"), tr("حاسبة", "Calc"), tr("النظام", "System"),
        tr("معلومات", "Info"), tr("الحافظة", "Clips"), tr("ملاحظات", "Notes"),
        tr("تحكم", "Controls"), tr("الأجندة", "Agenda")
    )
    CompositionLocalProvider(LocalContentColor provides Color.White) {
        Column(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tabs.forEachIndexed { i, label ->
                        Box(
                            Modifier.clip(RoundedCornerShape(9.dp))
                                .background(if (i == tab) Color(s.accent).copy(alpha = 0.24f) else Color(0xFF202027))
                                .clickable { tab = i }
                                .padding(horizontal = 9.dp, vertical = 7.dp)
                        ) {
                            Text(label, fontSize = 10.sp, color = if (i == tab) Color.White else Grey, fontWeight = if (i == tab) FontWeight.SemiBold else FontWeight.Normal)
                        }
                    }
                }
                Spacer(Modifier.width(7.dp))
                Box(
                    Modifier.size(29.dp).clip(CircleShape).background(Color(0xFF26232D))
                        .clickable { IslandBus.collapse() }, contentAlignment = Alignment.Center
                ) { Text("×", fontSize = 18.sp, color = Grey) }
            }
            Spacer(Modifier.height(11.dp))
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (tab) {
                    0 -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { TimerPanel(s, big = true) }
                    1 -> CalcPanel(s)
                    2 -> SystemPanel()
                    3 -> InfoPanel()
                    4 -> ClipPanel()
                    5 -> NotesPanel(s)
                    6 -> QuickControlsPanel()
                    7 -> AgendaPanel()
                }
            }
        }
    }
}

// ---------------- الحاسبة ----------------

@Composable
private fun CalcPanel(s: IslandSettings) {
    var expr by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("") }
    val rows = listOf(
        listOf("C", "⌫", "%", "÷"),
        listOf("7", "8", "9", "×"),
        listOf("4", "5", "6", "−"),
        listOf("1", "2", "3", "+"),
        listOf("0", ".", "="),
    )
    val calcError = tr("خطأ", "Error")
    fun press(k: String) {
        when (k) {
            "C" -> {
                expr = ""
                result = ""
            }
            "⌫" -> expr = expr.dropLast(1)
            "=" -> {
                val r = Calc.eval(expr)
                if (r != null) {
                    result = Calc.fmt(r)
                    expr = result
                } else {
                    result = calcError
                }
            }
            else -> {
                expr += k
                result = ""
            }
        }
    }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            if (result.isNotEmpty()) result else expr.ifEmpty { "0" },
            fontSize = 24.sp, fontWeight = FontWeight.Bold, maxLines = 1,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp)
        )
        rows.forEach { r ->
            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                r.forEach { k ->
                    val op = k in listOf("÷", "×", "−", "+", "=")
                    Box(
                        Modifier
                            .weight(if (k == "0") 2f else 1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (op) Color(s.accent) else Color(0xFF2C2C2E))
                            .clickable { press(k) },
                        contentAlignment = Alignment.Center
                    ) { Text(k, fontSize = 17.sp) }
                }
            }
        }
    }
}

// ---------------- النظام ----------------

private fun speed(b: Long): String =
    if (b >= 1_000_000) String.format(Locale.US, "%.1f MB/s", b / 1_000_000.0)
    else String.format(Locale.US, "%.0f KB/s", b / 1000.0)

@Composable
private fun SystemPanel() {
    val ctx = LocalContext.current
    var rx by remember { mutableStateOf(0L) }
    var tx by remember { mutableStateOf(0L) }
    var batt by remember { mutableStateOf(BatteryInfo.read(ctx)) }
    var ram by remember { mutableStateOf(SysStats.ram(ctx)) }
    var cpu by remember { mutableIntStateOf(-1) }

    LaunchedEffect(Unit) {
        var pRx = TrafficStats.getTotalRxBytes()
        var pTx = TrafficStats.getTotalTxBytes()
        var pT = SystemClock.elapsedRealtime()
        while (true) {
            delay(1000)
            val t = SystemClock.elapsedRealtime()
            val r = TrafficStats.getTotalRxBytes()
            val x = TrafficStats.getTotalTxBytes()
            val dt = (t - pT).coerceAtLeast(1) / 1000.0
            rx = if (r >= 0 && pRx >= 0) ((r - pRx) / dt).toLong().coerceAtLeast(0) else 0
            tx = if (x >= 0 && pTx >= 0) ((x - pTx) / dt).toLong().coerceAtLeast(0) else 0
            pRx = r
            pTx = x
            pT = t
            batt = BatteryInfo.read(ctx)
            ram = SysStats.ram(ctx)
            cpu = SysStats.cpu()
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("↓  RX  ${speed(rx)}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text("↑  TX  ${speed(tx)}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
        Text(tr("الاتصال: ${networkLabel(ctx)}", "Connection: ${networkLabel(ctx)}"), fontSize = 12.sp, color = Grey)
        Text(
            tr("البطارية", "Battery") + "  ${batt.level}%" +
                (if (batt.charging) "  •  " + String.format(Locale.US, "%.1f W", batt.watt) else "") +
                "  •  " + tr("الحرارة", "Temp") + " " + String.format(Locale.US, "%.1f°C", batt.tempC),
            fontSize = 14.sp
        )
        if (batt.tempC >= 42f) Text(tr("حرارة الجهاز مرتفعة", "Device temperature is high"), color = Color(0xFFFF9F0A), fontSize = 12.sp)
        val used = ram.first / 1_073_741_824.0
        val total = ram.second / 1_073_741_824.0
        Text(String.format(Locale.US, "RAM  %.1f / %.1f GB", used, total), fontSize = 13.sp)
        Bar(if (total > 0) (used / total).toFloat() else 0f)
        Text(if (cpu >= 0) "CPU · $cpu%" else tr("CPU · غير متاح على الجهاز", "CPU · unavailable on this device"), fontSize = 13.sp)
        if (cpu >= 0) Bar(cpu / 100f)
    }
}

@Composable
private fun Bar(f: Float) {
    Box(Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)).background(Color(0x33FFFFFF))) {
        Box(
            Modifier.fillMaxWidth(f.coerceIn(0f, 1f)).fillMaxHeight().clip(RoundedCornerShape(3.dp))
                .background(if (f > 0.85f) Color(0xFFFF453A) else Color(0xFF34C759))
        )
    }
}

// ---------------- طقس / صلاة / خطوات / منبه ----------------

@Composable
private fun InfoPanel() {
    val ctx = LocalContext.current
    val w by IslandBus.weather.collectAsState()
    val pr by IslandBus.prayer.collectAsState()
    val steps by IslandBus.steps.collectAsState()
    val wall by rememberWall(1000)
    val displayLocale = if (AppLanguageState.language == "en") Locale.US else Locale.getDefault()
    val tf = remember(displayLocale) { SimpleDateFormat("h:mm a", displayLocale) }
    val alarm = remember(wall / 60_000) {
        ctx.getSystemService(AlarmManager::class.java).nextAlarmClock?.triggerTime
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val ww = w
        if (ww != null) {
            Text(
                tr("الطقس", "WEATHER") + "  ${ww.temp}°C" +
                    (if (ww.rainChance >= 30) "   •   " + tr("احتمال المطر", "Rain chance") + " ${ww.rainChance}%" else ""),
                fontSize = 18.sp, fontWeight = FontWeight.Bold
            )
        } else {
            Text(tr("الطقس: جارٍ التحميل… (يتطلب اتصال إنترنت)", "Weather is loading… (internet required)"), fontSize = 12.sp, color = Grey)
        }
        val p = pr
        if (p != null) {
            val all = p.times + p.tomorrowFajr
            val nextIdx = all.indexOfFirst { it > wall }.let { if (it < 0) 0 else it }
            p.names.forEachIndexed { i, n ->
                val hl = i == nextIdx
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
                        .background(if (hl) Color(0x33FFFFFF) else Color.Transparent)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val prayerLabel = when (n) {
                        "الفجر" -> tr("الفجر", "Fajr")
                        "الشروق" -> tr("الشروق", "Sunrise")
                        "الظهر" -> tr("الظهر", "Dhuhr")
                        "العصر" -> tr("العصر", "Asr")
                        "المغرب" -> tr("المغرب", "Maghrib")
                        "العشاء" -> tr("العشاء", "Isha")
                        else -> n
                    }
                    Text(prayerLabel, fontSize = 13.sp, fontWeight = if (hl) FontWeight.Bold else FontWeight.Normal)
                    Text(
                        tf.format(Date(p.times[i])) + if (hl) "  (${fmtLong(p.times[i] - wall, AppLanguageState.language == "en" )})" else "",
                        fontSize = 14.sp
                    )
                }
            }
            if (nextIdx == 5) {
                Text(tr("القادم: الفجر ${fmtLong(p.tomorrowFajr - wall, AppLanguageState.language == "en" )}", "Next: Fajr in ${fmtLong(p.tomorrowFajr - wall, AppLanguageState.language == "en" )}"), fontSize = 11.sp, color = Grey)
            }
        }
        Text(tr("الخطوات اليوم: $steps", "Steps today: $steps"), fontSize = 13.sp)
        Text(
            if (alarm != null) tr("المنبه القادم: ", "Next alarm: ") + SimpleDateFormat("EEE h:mm a", displayLocale).format(Date(alarm))
            else tr("لا يوجد منبه قادم", "No upcoming alarm"),
            fontSize = 14.sp
        )
    }
}

private fun fmtLong(ms: Long, english: Boolean): String {
    val m = (ms.coerceAtLeast(0) / 60_000)
    return if (english) {
        if (m >= 60) "${m / 60}h ${m % 60}m" else "${m}m"
    } else {
        if (m >= 60) "${m / 60}س ${m % 60}د" else "${m}د"
    }
}

// ---------------- أدوات النظام السريعة ----------------

private fun networkLabel(ctx: Context): String {
    return try {
        val cm = ctx.getSystemService(ConnectivityManager::class.java)
        val network = cm.activeNetwork ?: return tr("غير متصل", "Offline")
        val caps = cm.getNetworkCapabilities(network) ?: return tr("غير متصل", "Offline")
        when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> tr("بيانات الهاتف", "Mobile data")
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
            else -> tr("متصل", "Connected")
        }
    } catch (_: Exception) {
        tr("غير معروف", "Unknown")
    }
}

@Composable
private fun QuickControlsPanel() {
    val ctx = LocalContext.current
    val cameraManager = remember(ctx) { ctx.getSystemService(CameraManager::class.java) }
    val notificationManager = remember(ctx) { ctx.getSystemService(NotificationManager::class.java) }
    val hotspotState by IslandBus.hotspotOn.collectAsState()
    var torchOn by remember { mutableStateOf(false) }
    var dndOn by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    val cameraGranted = ctx.checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    val dndGranted = notificationManager.isNotificationPolicyAccessGranted

    LaunchedEffect(Unit) {
        while (true) {
            dndOn = notificationManager.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
            delay(1000)
        }
    }

    fun toggleTorch() {
        if (!cameraGranted) {
            status = tr("افتح التطبيق وامنح إذن الكاميرا لتشغيل الفلاش.", "Open the app and grant Camera permission to use the flashlight.")
            launch(ctx, MainActivity::class.java)
            return
        }
        try {
            val id = cameraManager.cameraIdList.firstOrNull { cameraId ->
                cameraManager.getCameraCharacteristics(cameraId).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
            if (id == null) {
                status = tr("الفلاش غير متاح على هذا الجهاز.", "Flashlight is unavailable on this device.")
                return
            }
            torchOn = !torchOn
            cameraManager.setTorchMode(id, torchOn)
            status = if (torchOn) tr("الفلاش يعمل", "Flashlight on") else tr("الفلاش متوقف", "Flashlight off")
        } catch (_: SecurityException) {
            torchOn = false
            status = tr("تعذر الوصول للفلاش. تحقق من الإذن.", "Could not access the flashlight. Check permission.")
        } catch (_: Exception) {
            torchOn = false
            status = tr("تعذر تشغيل الفلاش الآن.", "Could not toggle flashlight right now.")
        }
    }

    fun toggleDnd() {
        if (!notificationManager.isNotificationPolicyAccessGranted) {
            status = tr("اسمح للتطبيق بإدارة وضع عدم الإزعاج من إعدادات أندرويد.", "Allow Do Not Disturb access in Android settings.")
            try {
                ctx.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (_: Exception) {
                launch(ctx, MainActivity::class.java)
            }
            return
        }
        try {
            val target = if (notificationManager.currentInterruptionFilter == NotificationManager.INTERRUPTION_FILTER_ALL) {
                NotificationManager.INTERRUPTION_FILTER_PRIORITY
            } else {
                NotificationManager.INTERRUPTION_FILTER_ALL
            }
            notificationManager.setInterruptionFilter(target)
            dndOn = target != NotificationManager.INTERRUPTION_FILTER_ALL
            status = if (dndOn) tr("تم تفعيل عدم الإزعاج", "Do Not Disturb enabled") else tr("تم إيقاف عدم الإزعاج", "Do Not Disturb disabled")
        } catch (_: SecurityException) {
            status = tr("أندرويد رفض تغيير وضع عدم الإزعاج.", "Android denied the Do Not Disturb change.")
        }
    }

    val shortcuts = remember(Cfg.value.quickAppList) {
        Cfg.value.quickAppList.split(',').filter { it.isNotBlank() }.take(12)
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Text(tr("تحكم سريع", "QUICK CONTROLS"), fontSize = 11.sp, color = Grey, fontWeight = FontWeight.Bold)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ControlTile(
                title = tr("الكشاف", "Flashlight"), subtitle = if (torchOn) tr("يعمل", "On") else tr("متوقف", "Off"),
                active = torchOn, modifier = Modifier.weight(1f), onClick = { toggleTorch() }
            )
            ControlTile(
                title = tr("عدم الإزعاج", "Do Not Disturb"), subtitle = if (!dndGranted) tr("إذن مطلوب", "Permission needed") else if (dndOn) tr("مفعّل", "On") else tr("متوقف", "Off"),
                active = dndOn, modifier = Modifier.weight(1f), onClick = { toggleDnd() }
            )
        }
        ControlTile(
            title = tr("نقطة الاتصال", "Hotspot"),
            subtitle = when (hotspotState) { true -> tr("تعمل", "On"); false -> tr("متوقفة", "Off"); null -> tr("إدارة الإعدادات", "Open settings") },
            active = hotspotState == true,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                val tether = Intent("android.settings.TETHER_SETTINGS").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                try { ctx.startActivity(tether) } catch (_: Exception) {
                    try { ctx.startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    catch (_: Exception) { status = tr("تعذر فتح إعدادات نقطة الاتصال", "Could not open hotspot settings") }
                }
            }
        )
        Text(tr("الشبكة الحالية: ${networkLabel(ctx)}", "Current network: ${networkLabel(ctx)}"), fontSize = 12.sp, color = Grey)
        if (status.isNotBlank()) Text(status, fontSize = 11.sp, color = Color(0xFFD9C5F0))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(tr("اختصارات التطبيقات", "APP SHORTCUTS"), fontSize = 11.sp, color = Grey, fontWeight = FontWeight.Bold)
            Text(tr("تعديل من الإعدادات", "Edit in settings"), fontSize = 9.sp, color = Color(0xFFD0B1F2))
        }
        if (shortcuts.isEmpty()) {
            Text(tr("لم تضف اختصارات بعد. أضف تطبيقات من تبويب المزيد.", "No shortcuts yet. Add apps from the More tab."), fontSize = 11.sp, color = Grey)
        } else {
            shortcuts.chunked(3).forEach { rowApps ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    rowApps.forEach { pkg ->
                        val label = remember(pkg) {
                            runCatching { ctx.packageManager.getApplicationLabel(ctx.packageManager.getApplicationInfo(pkg, 0)).toString() }.getOrDefault(pkg)
                        }
                        ControlTile(title = label, subtitle = pkg.substringAfterLast('.').take(12), active = false, modifier = Modifier.weight(1f)) {
                            val intent = ctx.packageManager.getLaunchIntentForPackage(pkg)
                            if (intent != null) runCatching { ctx.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                            else status = tr("التطبيق غير مثبت أو لا يمكن فتحه.", "App is not installed or cannot be launched.")
                        }
                    }
                    repeat((3 - rowApps.size).coerceAtLeast(0)) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        OutlinedButton(onClick = { launch(ctx, MainActivity::class.java) }) {
            Text(tr("إدارة الأذونات والاختصارات", "Manage permissions and shortcuts"))
        }
    }
}

@Composable
private fun ControlTile(
    title: String,
    subtitle: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier.clip(RoundedCornerShape(13.dp))
            .background(if (active) Color(0xFF3A2D4B) else Color(0xFF26262E))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 11.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(title, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(subtitle, fontSize = 9.sp, color = if (active) Color(0xFFE2C8FF) else Grey, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private data class CalendarEntry(val title: String, val begin: Long, val end: Long, val location: String, val allDay: Boolean)

@Composable
private fun AgendaPanel() {
    val ctx = LocalContext.current
    var items by remember { mutableStateOf<List<CalendarEntry>>(emptyList()) }
    var lastError by remember { mutableStateOf(false) }
    val granted = ctx.checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED
    LaunchedEffect(granted) {
        if (granted) {
            while (true) {
                try {
                    val start = System.currentTimeMillis()
                    val finish = start + 7L * 24 * 60 * 60 * 1000
                    val uri = CalendarContract.Instances.CONTENT_URI.buildUpon()
                        .appendPath(start.toString()).appendPath(finish.toString()).build()
                    val projection = arrayOf(
                        CalendarContract.Instances.TITLE,
                        CalendarContract.Instances.BEGIN,
                        CalendarContract.Instances.END,
                        CalendarContract.Instances.EVENT_LOCATION,
                        CalendarContract.Instances.ALL_DAY
                    )
                    val found = mutableListOf<CalendarEntry>()
                    ctx.contentResolver.query(uri, projection, null, null, "${CalendarContract.Instances.BEGIN} ASC")?.use { cursor ->
                        val titleCol = cursor.getColumnIndexOrThrow(CalendarContract.Instances.TITLE)
                        val beginCol = cursor.getColumnIndexOrThrow(CalendarContract.Instances.BEGIN)
                        val endCol = cursor.getColumnIndexOrThrow(CalendarContract.Instances.END)
                        val locationCol = cursor.getColumnIndexOrThrow(CalendarContract.Instances.EVENT_LOCATION)
                        val allDayCol = cursor.getColumnIndexOrThrow(CalendarContract.Instances.ALL_DAY)
                        while (cursor.moveToNext() && found.size < 12) {
                            found += CalendarEntry(
                                cursor.getString(titleCol).orEmpty(), cursor.getLong(beginCol), cursor.getLong(endCol),
                                cursor.getString(locationCol).orEmpty(), cursor.getInt(allDayCol) == 1
                            )
                        }
                    }
                    items = found
                    lastError = false
                } catch (_: SecurityException) {
                    lastError = true
                } catch (_: Exception) {
                    lastError = true
                }
                delay(60_000)
            }
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(tr("الأيام السبعة القادمة", "NEXT 7 DAYS"), fontSize = 11.sp, color = Grey, fontWeight = FontWeight.Bold)
        when {
            !granted -> {
                Text(tr("التقويم يحتاج إذن القراءة. افتح التطبيق وامنح إذن التقويم من الصفحة الرئيسية.", "Calendar access is needed. Open the app and grant Calendar permission on the overview page."), fontSize = 12.sp, color = Grey)
                OutlinedButton(onClick = { launch(ctx, MainActivity::class.java) }) { Text(tr("فتح إعدادات الأذونات", "Open permission settings")) }
            }
            lastError -> Text(tr("تعذر قراءة التقويم. تحقق من الأذونات والتقويم الافتراضي.", "Could not read the calendar. Check permissions and the default calendar."), fontSize = 12.sp, color = Grey)
            items.isEmpty() -> Text(tr("لا توجد مواعيد قادمة خلال أسبوع.", "No upcoming events in the next seven days."), fontSize = 12.sp, color = Grey)
            else -> items.forEach { item ->
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(11.dp)).background(Color(0xFF24242B)).padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(item.title.ifBlank { tr("حدث بدون عنوان", "Untitled event") }, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    val locale = if (AppLanguageState.language == "en") Locale.US else Locale.getDefault()
                    val time = if (item.allDay) tr("طوال اليوم", "All day") else java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.MEDIUM, java.text.DateFormat.SHORT, locale).format(Date(item.begin))
                    Text(time, fontSize = 10.sp, color = Color(0xFFD8C2F5))
                    if (item.location.isNotBlank()) Text(item.location, fontSize = 10.sp, color = Grey, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

// ---------------- الكليب بورد + الترجمة ----------------

@Composable
private fun ClipPanel() {
    val ctx = LocalContext.current
    val clips by Store.clips.collectAsState()
    val translations = remember { mutableStateMapOf<String, String>() }
    val translationError = tr("تعذّرت الترجمة (يتطلب إنترنت أول مرة)", "Translation failed (internet required the first time)")
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(tr("آخر ما نسخته", "RECENT CLIPS"), fontSize = 11.sp, color = Grey, letterSpacing = 1.sp)
            if (clips.isNotEmpty()) Text(tr("مسح", "Clear"), fontSize = 11.sp, color = Color(0xFFFF6B6B), modifier = Modifier.clickable { Store.clearClips() })
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (clips.isEmpty()) Text(tr("لا يوجد نص منسوخ بعد", "Nothing copied yet"), fontSize = 12.sp, color = Grey)
            clips.take(12).forEach { c ->
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0xFF2C2C2E)).padding(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            c, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).clickable {
                                try {
                                    ctx.getSystemService(ClipboardManager::class.java)
                                        .setPrimaryClip(ClipData.newPlainText("clip", c))
                                } catch (_: Exception) {
                                }
                            }
                        )
                        Text(
                            "TR", fontSize = 10.sp, color = Color(0xFFBFA0E9),
                            modifier = Modifier.clickable {
                                translations[c] = "..."
                                Translate.translate(c) { r -> translations[c] = r ?: translationError }
                            }.padding(start = 8.dp)
                        )
                    }
                    val t = translations[c]
                    if (t != null) Text(t, fontSize = 13.sp, color = Color(0xFF4DA3FF))
                }
            }
        }
    }
}

// ---------------- الملاحظات ----------------

object NotePlayer {
    private var mp: MediaPlayer? = null
    private var path: String? = null

    fun toggle(p: String) {
        try {
            val cur = mp
            if (cur != null && path == p) {
                cur.release()
                mp = null
                path = null
                return
            }
            cur?.release()
            val m = MediaPlayer()
            m.setDataSource(p)
            m.prepare()
            m.setOnCompletionListener {
                it.release()
                mp = null
                path = null
            }
            m.start()
            mp = m
            path = p
        } catch (_: Exception) {
            mp = null
            path = null
        }
    }
}

private fun launch(ctx: Context, cls: Class<*>, mode: String? = null) {
    try {
        val i = Intent(ctx, cls).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (mode != null) i.putExtra("mode", mode)
        ctx.startActivity(i)
        IslandBus.collapse()
    } catch (_: Exception) {
    }
}

@Composable
private fun NotesPanel(s: IslandSettings) {
    val ctx = LocalContext.current
    val notes by Store.notes.collectAsState()
    Column(Modifier.fillMaxSize()) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill(tr("تسجيل صوتي", "Record audio"), Color(s.accent)) { launch(ctx, RecordActivity::class.java) }
            Pill(tr("ملاحظة جديدة", "New note")) { launch(ctx, QuickInputActivity::class.java, "note") }
        }
        Spacer(Modifier.height(8.dp))
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (notes.isEmpty()) Text(tr("لا توجد ملاحظات", "No notes yet"), fontSize = 12.sp, color = Grey)
            notes.forEach { n ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0xFF2C2C2E)).padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val a = n.audio
                    if (a != null) {
                        Text(tr("تشغيل التسجيل الصوتي", "Play voice recording"), fontSize = 12.sp, modifier = Modifier.weight(1f).clickable { NotePlayer.toggle(a) })
                    } else {
                        Text(n.text, fontSize = 13.sp, maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    }
                    Spacer(Modifier.width(8.dp))
                    Text("×", color = Color(0xFFFF6B6B), fontSize = 18.sp, modifier = Modifier.clickable { Store.deleteNote(n.id) })
                }
            }
        }
    }
}
