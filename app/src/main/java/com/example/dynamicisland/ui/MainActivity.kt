package com.example.dynamicisland.ui

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.dynamicisland.core.InfoRepo
import com.example.dynamicisland.core.IslandBus
import com.example.dynamicisland.core.TransientData
import com.example.dynamicisland.data.Cfg
import com.example.dynamicisland.data.GA
import com.example.dynamicisland.data.ISLAND_THEMES
import com.example.dynamicisland.data.IslandSettings
import com.example.dynamicisland.data.SWATCHES
import com.example.dynamicisland.data.settingsFromJson
import com.example.dynamicisland.data.toJson
import com.example.dynamicisland.service.IslandAccessibilityService
import com.example.dynamicisland.service.KeepAliveService
import com.example.dynamicisland.service.WatchdogWorker
import com.example.dynamicisland.util.Health
import com.example.dynamicisland.util.OemHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val Ink = Color(0xFF09090D)
private val PanelColor = Color(0xFF15151B)
private val PanelRaised = Color(0xFF1D1D25)
private val Edge = Color(0x20FFFFFF)
private val Accent = Color(0xFFB77BFF)
private val Muted = Color(0xFF9B9BA8)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        KeepAliveService.start(this)
        WatchdogWorker.schedule(this)
        setContent {
            val cfg by Cfg.flow.collectAsState()
            AppLanguageState.language = cfg.language
            val direction = if (cfg.language == "en") LayoutDirection.Ltr else LayoutDirection.Rtl
            CompositionLocalProvider(
                LocalAppLanguage provides cfg.language,
                LocalLayoutDirection provides direction
            ) {
                MaterialTheme(
                    colorScheme = darkColorScheme(
                        primary = Accent,
                        secondary = Color(0xFFE3B6FF),
                        background = Ink,
                        surface = PanelColor,
                        onBackground = Color.White,
                        onSurface = Color.White
                    )
                ) {
                    Surface(Modifier.fillMaxSize(), color = Ink) { MainScreen() }
                }
            }
        }
    }
}

private fun Context.go(intent: Intent) {
    try {
        startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) {
    } catch (_: SecurityException) {
    }
}

private data class HealthItem(
    val title: String,
    val desc: String,
    val ok: Boolean,
    val action: String,
    val run: () -> Unit
)

private data class Perm(val nameAr: String, val nameEn: String, val descAr: String, val descEn: String, val permission: String)

private val PERMS = listOf(
    Perm("حالة الهاتف", "Phone state", "عرض حالة المكالمة", "Show call state", Manifest.permission.READ_PHONE_STATE),
    Perm("الرد وإنهاء المكالمات", "Answer calls", "أزرار الرد والرفض والإنهاء", "Answer, decline and end calls", Manifest.permission.ANSWER_PHONE_CALLS),
    Perm("الميكروفون", "Microphone", "التسجيل وموجات الصوت", "Voice recording and audio visualizer", Manifest.permission.RECORD_AUDIO),
    Perm("النشاط البدني", "Physical activity", "عداد الخطوات", "Step counter", Manifest.permission.ACTIVITY_RECOGNITION),
    Perm("الموقع التقريبي", "Approximate location", "الطقس ومواقيت الصلاة", "Weather and prayer times", Manifest.permission.ACCESS_COARSE_LOCATION),
    Perm("البلوتوث", "Bluetooth", "اسم السماعة المتصلة", "Connected headset name", Manifest.permission.BLUETOOTH_CONNECT),
    Perm("الكاميرا / الفلاش", "Camera / flashlight", "لتشغيل فلاش الجهاز من لوحة التحكم", "To control the device flashlight", Manifest.permission.CAMERA),
    Perm("التقويم", "Calendar", "لعرض الأحداث والمواعيد القادمة", "To show upcoming calendar events", Manifest.permission.READ_CALENDAR),
)

private var lastGrantedCount = -1

@Composable
private fun MainScreen() {
    val ctx = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val cfg by Cfg.flow.collectAsState()
    fun update(n: IslandSettings) = Cfg.save(ctx, n)

    var tick by remember { mutableIntStateOf(0) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var showApps by remember { mutableStateOf(false) }
    var showNotifApps by remember { mutableStateOf(false) }
    var showQuickApps by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                tick++
                val granted = PERMS.count { Health.granted(ctx, it.permission) }
                if (lastGrantedCount != -1 && granted != lastGrantedCount) {
                    IslandAccessibilityService.instance?.refreshMonitors()
                }
                lastGrantedCount = granted
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { tick++ }
    val multiPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        tick++
        IslandAccessibilityService.instance?.refreshMonitors()
    }

    val checks = remember(tick, cfg.language) {
        listOf(
            HealthItem(
                tr("إذن الإشعارات", "Notifications"),
                tr("مطلوب لإظهار إشعار بقاء الخدمة", "Required for the persistent service notification"),
                Health.isNotifPermissionGranted(ctx), tr("سماح", "Allow")
            ) { notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS) },
            HealthItem(
                tr("خدمة إمكانية الوصول", "Accessibility service"),
                tr("المسؤولة عن رسم الجزيرة فوق التطبيقات", "Draws the island over other apps"),
                Health.isAccessibilityEnabled(ctx), tr("فتح", "Open")
            ) { ctx.go(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
            HealthItem(
                tr("الوصول للإشعارات", "Notification access"),
                tr("قراءة إشعارات التطبيقات والميديا", "Read app notifications and media sessions"),
                Health.isNotifListenerEnabled(ctx), tr("فتح", "Open")
            ) { ctx.go(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) },
            HealthItem(
                tr("استثناء البطارية", "Battery optimization"),
                tr("يساعد على منع إيقاف الخدمة في الخلفية", "Helps prevent background service shutdown"),
                Health.isBatteryExempt(ctx), tr("استثناء", "Exclude")
            ) { ctx.go(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${ctx.packageName}"))) },
            HealthItem(
                tr("خدمة البقاء", "Keep-alive service"),
                tr("الخدمة الأمامية المسؤولة عن استمرار التشغيل", "Foreground service that supports background operation"),
                Health.isKeepAliveRunning(ctx), tr("تشغيل", "Start")
            ) {
                KeepAliveService.start(ctx)
                scope.launch { delay(650); tick++ }
            }
        )
    }
    val readyCount = checks.count { it.ok }
    val permissionStates = remember(tick) { PERMS.map { Health.granted(ctx, it.permission) } }

    Column(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xFF111018), Ink, Ink))
        ).statusBarsPadding().padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            AppMark()
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("DYNAMIC ISLAND", fontSize = 17.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                Text(tr("مركز التحكم", "CONTROL CENTER"), color = Muted, fontSize = 10.sp, letterSpacing = 1.8.sp)
            }
            Row(
                Modifier.clip(RoundedCornerShape(50)).background(PanelRaised).border(1.dp, Edge, CircleShape).padding(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LanguageOption("AR", cfg.language == "ar") { update(cfg.copy(language = "ar")) }
                LanguageOption("EN", cfg.language == "en") { update(cfg.copy(language = "en")) }
            }
        }
        Spacer(Modifier.height(16.dp))

        Panel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(tr("حالة الجزيرة", "ISLAND STATUS"), color = Muted, fontSize = 10.sp, letterSpacing = 1.5.sp)
                    Text(
                        if (cfg.enabled) tr("الجزيرة مفعّلة", "Island is enabled") else tr("الجزيرة متوقفة", "Island is disabled"),
                        fontSize = 18.sp, fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        tr("$readyCount من ${checks.size} خدمات جاهزة", "$readyCount of ${checks.size} services ready"),
                        fontSize = 12.sp, color = Muted
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(if (cfg.enabled) Color(0xFF52D49A) else Color(0xFF777781)))
                    Switch(checked = cfg.enabled, onCheckedChange = { update(cfg.copy(enabled = it)) })
                }
            }
        }
        Spacer(Modifier.height(14.dp))

        val tabNames = listOf(
            tr("الرئيسية", "Overview"),
            tr("المظهر", "Appearance"),
            tr("الميزات", "Features"),
            tr("الإيماءات", "Gestures"),
            tr("المزيد", "More")
        )
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            tabNames.forEachIndexed { index, label ->
                Box(
                    Modifier.clip(RoundedCornerShape(13.dp))
                        .background(if (selectedTab == index) Color(0xFF30223D) else PanelColor)
                        .border(1.dp, if (selectedTab == index) Color(0x997D4E9F) else Edge, RoundedCornerShape(13.dp))
                        .clickable { selectedTab = index }
                        .padding(horizontal = 13.dp, vertical = 10.dp)
                ) {
                    Text(label, fontSize = 12.sp, color = if (selectedTab == index) Color(0xFFE7C9FF) else Muted, fontWeight = if (selectedTab == index) FontWeight.SemiBold else FontWeight.Medium)
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    SectionHeading(tr("حالة الخدمات", "SERVICE HEALTH"), tr("راجع المتطلبات الأساسية لتشغيل مستقر.", "Check the essentials for reliable operation."))
                    Panel {
                        checks.forEachIndexed { index, item ->
                            HealthRow(item)
                            if (index != checks.lastIndex) ThinDivider()
                        }
                    }
                    SectionHeading(tr("أذونات الميزات", "FEATURE PERMISSIONS"), tr("فعّل الأذونات اللازمة للوظائف التي تستخدمها.", "Enable permissions for the features you use."))
                    Panel {
                        PERMS.forEachIndexed { index, permission ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(7.dp).clip(CircleShape).background(if (permissionStates[index]) Color(0xFF52D49A) else Color(0xFFFFA45E)))
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(if (cfg.language == "en") permission.nameEn else permission.nameAr, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                    Text(if (cfg.language == "en") permission.descEn else permission.descAr, fontSize = 11.sp, color = Muted)
                                }
                                Text(if (permissionStates[index]) "OK" else tr("مطلوب", "Needed"), fontSize = 10.sp, color = if (permissionStates[index]) Color(0xFF52D49A) else Color(0xFFFFB36E))
                            }
                        }
                        if (permissionStates.any { !it }) {
                            Spacer(Modifier.height(8.dp))
                            PrimaryAction(tr("السماح بكل الأذونات", "Grant missing permissions")) {
                                multiPermission.launch(PERMS.filter { !Health.granted(ctx, it.permission) }.map { it.permission }.toTypedArray())
                            }
                        }
                    }
                    Panel {
                        Text(tr("إعدادات أندرويد المقيدة", "Restricted Android settings"), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(5.dp))
                        Text(
                            tr(
                                "في بعض إصدارات أندرويد، قد تحتاج إلى فتح معلومات التطبيق ثم السماح بالإعدادات المقيّدة قبل تفعيل خدمات الوصول.",
                                "On some Android versions, open App info, use the three-dot menu, and allow restricted settings before enabling accessibility."
                            ), fontSize = 12.sp, color = Muted
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(onClick = { ctx.go(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}"))) }) {
                            Text(tr("فتح معلومات التطبيق", "Open app info"))
                        }
                    }
                    Panel {
                        Text(tr("منع النظام من إيقاف التطبيق", "Prevent background restrictions"), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(5.dp))
                        Text(if (cfg.language == "en") "Set battery usage to Unrestricted and enable Autostart for this app in your device settings." else OemHelper.tips(), fontSize = 12.sp, color = Muted)
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { OemHelper.open(ctx) }) { Text(tr("التشغيل التلقائي", "Autostart")) }
                            if (OemHelper.isXiaomi()) OutlinedButton(onClick = { OemHelper.openXiaomiBattery(ctx) }) { Text(tr("توفير البطارية", "Battery saver")) }
                        }
                    }
                }
                1 -> {
                    SectionHeading(tr("المظهر والتخصيص", "LOOK & FEEL"), tr("تحكم في شكل الجزيرة ومقاساتها وألوانها.", "Fine-tune the island shape, dimensions and colors."))
                    AppearanceLivePreview(cfg)
                    Panel {
                        SettingTitle(tr("الثيمات", "PRESETS"))
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            val themeNamesAr = listOf("كلاسيك", "منتصف الليل", "بنفسجي", "أخضر", "أحمر", "زجاجي", "نوتش")
                            val themeNamesEn = listOf("Classic", "Midnight", "Violet", "Emerald", "Crimson", "Frost", "Notch")
                            ISLAND_THEMES.forEachIndexed { index, theme ->
                                val label = if (cfg.language == "en") themeNamesEn.getOrElse(index) { theme.name } else themeNamesAr.getOrElse(index) { theme.name }
                                ChoiceChip(label, false) {
                                    update(cfg.copy(bgColor = theme.bg, accent = theme.accent, opacity = theme.opacity, shape = theme.shape))
                                }
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        SettingTitle(tr("شكل الجزيرة", "ISLAND SHAPE"))
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            listOf(tr("كبسولة", "Pill"), tr("مستطيل", "Rounded"), tr("دائرة", "Circle"), tr("نوتش", "Notch"), tr("مخصص", "Custom")).forEachIndexed { i, name ->
                                ChoiceChip(name, cfg.shape == i) { update(cfg.copy(shape = i)) }
                            }
                        }
                        if (cfg.shape == 1 || cfg.shape == 3) SliderSetting(tr("استدارة الحواف", "Corner radius"), cfg.cornerRadius, 0..60) { update(cfg.copy(cornerRadius = it)) }
                        if (cfg.shape == 4) {
                            SliderSetting(tr("استدارة الأعلى", "Top radius"), cfg.customTop, 0..60) { update(cfg.copy(customTop = it)) }
                            SliderSetting(tr("استدارة الأسفل", "Bottom radius"), cfg.customBottom, 0..60) { update(cfg.copy(customBottom = it)) }
                        }
                        Spacer(Modifier.height(12.dp))
                        SettingTitle(tr("لون الخلفية", "BACKGROUND"))
                        Swatches(cfg.bgColor) { update(cfg.copy(bgColor = it)) }
                        Spacer(Modifier.height(12.dp))
                        SettingTitle(tr("لون التمييز", "ACCENT"))
                        Swatches(cfg.accent) { update(cfg.copy(accent = it)) }
                        Spacer(Modifier.height(12.dp))
                        SettingTitle(tr("أسلوب الحركة", "ANIMATION STYLE"))
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            listOf(tr("Fluid", "Fluid"), tr("سريع", "Snappy"), tr("هادئ", "Calm")).forEachIndexed { i, name ->
                                ChoiceChip(name, cfg.animationPreset == i) { update(cfg.copy(animationPreset = i)) }
                            }
                        }
                    }
                    Panel {
                        SettingTitle(tr("الأحجام والموقع", "SIZE & POSITION"))
                        ToggleSetting(tr("العرض التكيفي", "Adaptive width"), tr("يضبط عرض الجزيرة حسب حجم الشاشة والنشاط", "Adjusts island width to display size and activity type"), cfg.adaptiveWidth) { update(cfg.copy(adaptiveWidth = it)) }
                        SliderSetting(tr("العرض — خامل", "Idle width"), cfg.idleW, 40..220) { update(cfg.copy(idleW = it)) }
                        SliderSetting(tr("الارتفاع — خامل", "Idle height"), cfg.idleH, 20..60) { update(cfg.copy(idleH = it)) }
                        SliderSetting(tr("العرض — مصغّر", "Compact width"), cfg.compactW, 100..360) { update(cfg.copy(compactW = it)) }
                        SliderSetting(tr("الارتفاع — مصغّر", "Compact height"), cfg.compactH, 24..80) { update(cfg.copy(compactH = it)) }
                        SliderSetting(tr("العرض — موسّع", "Expanded width"), cfg.expandedW, 200..420) { update(cfg.copy(expandedW = it)) }
                        SliderSetting(tr("الارتفاع — موسّع", "Expanded height"), cfg.expandedH, 90..260) { update(cfg.copy(expandedH = it)) }
                        SliderSetting(tr("الإزاحة الأفقية", "Horizontal offset"), cfg.offsetX, -200..200) { update(cfg.copy(offsetX = it)) }
                        SliderSetting(tr("الإزاحة الرأسية", "Vertical offset"), cfg.offsetY, 0..120) { update(cfg.copy(offsetY = it)) }
                        SliderSetting(tr("الشفافية", "Opacity"), (cfg.opacity * 100).roundToInt(), 20..100, "%") { update(cfg.copy(opacity = it / 100f)) }
                        ThinDivider()
                        SettingTitle(tr("زجاج حي", "LIVE GLASS"))
                        ToggleSetting(tr("تفعيل تأثير الزجاج", "Enable glass effect"), tr("شفافية وتدرج مع تمويه الخلفية المدعوم من النظام", "Translucency and gradient with system-supported background blur"), cfg.glassEnabled) { update(cfg.copy(glassEnabled = it)) }
                        ToggleSetting(tr("تدرج لوني", "Gradient fill"), tr("مزج لون الخلفية مع لون التمييز", "Blend the surface and accent colors"), cfg.glassGradient) { update(cfg.copy(glassGradient = it)) }
                        if (cfg.glassGradient) {
                            SettingTitle(tr("نمط التدرج", "GRADIENT PRESET"))
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                listOf(tr("حسب اللون", "Accent"), tr("بنفسجي", "Violet"), tr("أزرق", "Blue"), tr("أخضر", "Emerald"), tr("ذهبي", "Amber")).forEachIndexed { i, name ->
                                    ChoiceChip(name, cfg.gradientPreset == i) { update(cfg.copy(gradientPreset = i)) }
                                }
                            }
                        }
                        ToggleSetting(tr("ألوان حسب النشاط", "Per-activity colors"), tr("لون مختلف للموسيقى والمؤقت والمكالمات", "Distinct color accents for media, timer and calls"), cfg.perActivityThemes) { update(cfg.copy(perActivityThemes = it)) }
                        SettingTitle(tr("نمط الأيقونات", "ICON STYLE"))
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            listOf(tr("بسيط", "Minimal"), tr("ممتلئ", "Solid"), tr("اختصار", "Monogram")).forEachIndexed { i, name ->
                                ChoiceChip(name, cfg.iconStyle == i) { update(cfg.copy(iconStyle = i)) }
                            }
                        }
                        SliderSetting(tr("تمويه الخلفية", "Background blur"), cfg.glassBlur, 0..48, " px") { update(cfg.copy(glassBlur = it)) }
                        SliderSetting(tr("قوة الإطار", "Border strength"), cfg.glassBorder, 0..100, "%") { update(cfg.copy(glassBorder = it)) }
                        SliderSetting(tr("التوهج", "Glow strength"), cfg.glassGlow, 0..100, "%") { update(cfg.copy(glassGlow = it)) }
                        SettingTitle(tr("أولوية النشاط", "ACTIVITY PRIORITY"))
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            listOf(tr("ذكي", "Smart"), tr("الموسيقى", "Media"), tr("الإشعارات", "Notifications"), tr("المؤقت", "Timer")).forEachIndexed { i, name ->
                                ChoiceChip(name, cfg.priorityMode == i) { update(cfg.copy(priorityMode = i)) }
                            }
                        }
                    }
                }
                2 -> {
                    SectionHeading(tr("الميزات والوحدات", "FEATURES & MODULES"), tr("فعّل الوحدات التي تريد ظهورها داخل الجزيرة.", "Choose which modules can appear in the island."))
                    Panel {
                        SettingTitle(tr("إخفاء الجزيرة", "VISIBILITY RULES"))
                        ToggleSetting(tr("إخفاء أثناء ملء الشاشة", "Hide in fullscreen"), tr("فيديوهات وألعاب", "Videos and games"), cfg.hideFullscreen) { update(cfg.copy(hideFullscreen = it)) }
                        ThinDivider()
                        ToggleSetting(tr("إخفاء في الوضع الأفقي", "Hide in landscape"), tr("عند تدوير الهاتف", "When the phone is rotated"), cfg.hideLandscape) { update(cfg.copy(hideLandscape = it)) }
                        Spacer(Modifier.height(12.dp))
                        SettingTitle(tr("قواعد التطبيقات", "APP RULES"))
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            listOf(tr("بدون", "Off"), tr("إخفاء المختارة", "Hide selected"), tr("المختارة فقط", "Selected only")).forEachIndexed { i, label ->
                                ChoiceChip(label, cfg.appRule == i) { update(cfg.copy(appRule = i)) }
                            }
                        }
                        if (cfg.appRule != 0) {
                            val selectedCount = cfg.appList.split(',').count { it.isNotBlank() }
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(onClick = { showApps = true }) { Text(tr("اختيار التطبيقات", "Choose apps") + " ($selectedCount)") }
                        }
                    }
                    Panel {
                        SettingTitle(tr("الوحدات", "MODULES"))
                        ToggleSetting(tr("المكالمات", "Calls"), tr("معلومات المكالمة وأزرار التحكم", "Caller information and call controls"), cfg.modCall) { update(cfg.copy(modCall = it)) }
                        ToggleSetting(tr("الميديا", "Media"), tr("الأغنية والتحكم في التشغيل", "Track details and playback controls"), cfg.modMedia) { update(cfg.copy(modMedia = it)) }
                        ToggleSetting(tr("الإشعارات", "Notifications"), tr("عرض إشعارات التطبيقات", "App notification previews"), cfg.modNotif) { update(cfg.copy(modNotif = it)) }
                        ToggleSetting(tr("الردود السريعة", "Quick replies"), tr("إظهار الردود على الإشعارات الداعمة", "Show replies for supported notifications"), cfg.modQuickReply) { update(cfg.copy(modQuickReply = it)) }
                        ToggleSetting(tr("المؤقت", "Timer"), tr("التركيز والاستراحة وساعة الإيقاف", "Focus, breaks and stopwatch"), cfg.modTimer) { update(cfg.copy(modTimer = it)) }
                        ToggleSetting(tr("الكاميرا والميكروفون", "Camera & microphone"), tr("مؤشرات الخصوصية", "Privacy indicators"), cfg.modPrivacy) { update(cfg.copy(modPrivacy = it)) }
                        ToggleSetting(tr("تسجيل الشاشة", "Screen recording"), tr("حالة التسجيل والتحكم به", "Recording status and controls"), cfg.modRec) { update(cfg.copy(modRec = it)) }
                        ToggleSetting(tr("الشحن", "Charging"), tr("حالة البطارية والطاقة", "Battery and charging status"), cfg.modCharge) { update(cfg.copy(modCharge = it)) }
                        ToggleSetting(tr("السماعات والبلوتوث", "Headphones & Bluetooth"), tr("حالة الاتصال", "Connection status"), cfg.modHeadset) { update(cfg.copy(modHeadset = it)) }
                        ToggleSetting(tr("وضع الصامت", "Silent mode"), tr("تغيير حالة الرنين", "Ringer state changes"), cfg.modRinger) { update(cfg.copy(modRinger = it)) }
                        ToggleSetting(tr("تحذير السخونة", "Overheat warning"), tr("تنبيه عند ارتفاع الحرارة", "Alert when device temperature rises"), cfg.modHeat) { update(cfg.copy(modHeat = it)) }
                        ToggleSetting(tr("مواقيت الصلاة", "Prayer times"), tr("عرض الصلاة القادمة", "Upcoming prayer"), cfg.modPrayer) { update(cfg.copy(modPrayer = it)) }
                        ToggleSetting(tr("الطقس", "Weather"), tr("الطقس واحتمال المطر", "Weather and rain chance"), cfg.modWeather) { update(cfg.copy(modWeather = it)) }
                        ToggleSetting(tr("مدير الحافظة", "Clipboard manager"), tr("آخر النصوص المنسوخة", "Recently copied text"), cfg.modClipboard) { update(cfg.copy(modClipboard = it)) }
                        ToggleSetting(tr("ترجمة تلقائية", "Auto translate"), tr("ترجمة النص المنسوخ", "Translate copied text"), cfg.autoTranslate) { update(cfg.copy(autoTranslate = it)) }
                        ToggleSetting(tr("كلمات الأغاني", "Lyrics"), tr("عرض الكلمات عند توفرها", "Show lyrics when available"), cfg.modLyrics) { update(cfg.copy(modLyrics = it)) }
                        ToggleSetting(tr("موجات الصوت", "Audio visualizer"), tr("مؤشر متحرك أثناء التشغيل", "Animated playback indicator"), cfg.modVisualizer) { update(cfg.copy(modVisualizer = it)) }
                        ToggleSetting(tr("مؤشر مستوى الصوت", "Volume HUD"), tr("يعرض مستوى الصوت داخل الجزيرة", "Shows the current volume inside the island"), cfg.modVolumeHud) { update(cfg.copy(modVolumeHud = it)) }
                        ToggleSetting(tr("استبدال لوحة صوت النظام", "Replace system volume panel"), tr("يلتقط أزرار الصوت عبر خدمة الوصول. قد لا يعمل إذا كانت خدمة أخرى تستخدم تصفية المفاتيح.", "Filters hardware volume keys through Accessibility. May be unavailable when another service owns key filtering."), cfg.replaceSystemVolumeUi) { update(cfg.copy(replaceSystemVolumeUi = it)) }
                    }
                    Panel {
                        SettingTitle(tr("فلترة الإشعارات", "NOTIFICATION FILTER"))
                        Text(tr("حدد التطبيقات التي يُسمح لها بالظهور في الجزيرة. مكالمات النظام وتسجيل الشاشة تظل لها الأولوية.", "Choose which apps may appear in the island. System calls and screen recording remain prioritized."), color = Muted, fontSize = 11.sp)
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            listOf(tr("الكل", "All apps"), tr("المحددة فقط", "Selected only"), tr("استبعاد المحددة", "Exclude selected")).forEachIndexed { i, label ->
                                ChoiceChip(label, cfg.notifFilterMode == i) { update(cfg.copy(notifFilterMode = i)) }
                            }
                        }
                        if (cfg.notifFilterMode != 0) {
                            val selectedCount = cfg.notifPackages.split(',').count { it.isNotBlank() }
                            OutlinedButton(onClick = { showNotifApps = true }) { Text(tr("اختيار تطبيقات الإشعارات", "Choose notification apps") + " ($selectedCount)") }
                        }
                    }
                    Panel {
                        SettingTitle(tr("الموقع والصلاة", "LOCATION & PRAYER"))
                        ToggleSetting(tr("استخدام موقعي التقريبي", "Use approximate location"), tr("للطقس ومواقيت الصلاة", "For weather and prayer times"), cfg.useGps) { update(cfg.copy(useGps = it)) }
                        var latText by remember(cfg.lat) { mutableStateOf(cfg.lat.toString()) }
                        var lonText by remember(cfg.lon) { mutableStateOf(cfg.lon.toString()) }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = latText, onValueChange = { latText = it; it.toFloatOrNull()?.let { v -> update(cfg.copy(lat = v)) } }, label = { Text(tr("خط العرض", "Latitude")) }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                            OutlinedTextField(value = lonText, onValueChange = { lonText = it; it.toFloatOrNull()?.let { v -> update(cfg.copy(lon = v)) } }, label = { Text(tr("خط الطول", "Longitude")) }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                        }
                        Spacer(Modifier.height(8.dp))
                        SettingTitle(tr("طريقة حساب الصلاة", "PRAYER CALCULATION"))
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            listOf(tr("الهيئة المصرية", "Egyptian Authority"), tr("أم القرى", "Umm al-Qura"), tr("رابطة العالم", "Muslim World League"), tr("كراتشي", "Karachi")).forEachIndexed { i, label ->
                                ChoiceChip(label, cfg.prayerMethod == i) {
                                    update(cfg.copy(prayerMethod = i))
                                    scope.launch { delay(300); InfoRepo.refreshPrayer(ctx) }
                                }
                            }
                        }
                    }
                }
                3 -> {
                    SectionHeading(tr("اختصارات الإيماءات", "GESTURE SHORTCUTS"), tr("عيّن وظيفة لكل حركة على الجزيرة. اسحب لمسافة واضحة لتجنب التفعيل بالخطأ.", "Assign an action to each gesture. Swipe far enough to avoid accidental triggers."))
                    Panel {
                        ActionPicker(tr("ضغطة واحدة", "Single tap"), cfg.gTap) { update(cfg.copy(gTap = it)) }
                        ThinDivider()
                        ActionPicker(tr("ضغط مطوّل", "Long press"), cfg.gLong) { update(cfg.copy(gLong = it)) }
                        ThinDivider()
                        ActionPicker(tr("ضغطتان", "Double tap"), cfg.gDouble) { update(cfg.copy(gDouble = it)) }
                        ThinDivider()
                        ActionPicker(tr("سحب لأعلى", "Swipe up"), cfg.gSwipeUp) { update(cfg.copy(gSwipeUp = it)) }
                        ThinDivider()
                        ActionPicker(tr("سحب لأسفل", "Swipe down"), cfg.gSwipeDown) { update(cfg.copy(gSwipeDown = it)) }
                        ThinDivider()
                        ActionPicker(tr("سحب أفقي", "Horizontal swipe"), cfg.gSwipeSide) { update(cfg.copy(gSwipeSide = it)) }
                        Spacer(Modifier.height(8.dp))
                        SliderSetting(tr("حساسية السحب", "Swipe threshold"), cfg.gestureThresholdDp, 16..100, " dp") { update(cfg.copy(gestureThresholdDp = it)) }
                    }
                    Panel {
                        Text(tr("اقتراح عملي", "SUGGESTED SETUP"), color = Accent, fontSize = 10.sp, letterSpacing = 1.4.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(7.dp))
                        Text(tr("ضغطة: توسيع / تصغير", "Tap: Expand / collapse"), fontSize = 13.sp)
                        Text(tr("ضغط مطوّل: فتح التطبيق", "Long press: Open app"), fontSize = 13.sp)
                        Text(tr("سحب لأسفل: لوحة الأدوات", "Swipe down: Toolbox"), fontSize = 13.sp)
                        Text(tr("سحب أفقي: التنقل بين الأحداث", "Horizontal swipe: Cycle events"), fontSize = 13.sp)
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(onClick = {
                            update(cfg.copy(gTap = GA.TOGGLE, gLong = GA.OPEN_APP, gDouble = GA.NONE, gSwipeUp = GA.DISMISS, gSwipeDown = GA.DASH, gSwipeSide = GA.CYCLE))
                        }) { Text(tr("تطبيق الإعداد المقترح", "Apply suggested setup")) }
                    }
                }
                else -> {
                    SectionHeading(tr("إعدادات إضافية", "MORE SETTINGS"), tr("إعدادات المؤقت والنسخ الاحتياطي وتجربة الجزيرة.", "Timer defaults, backup and island preview."))
                    Panel {
                        SettingTitle(tr("القيم الافتراضية", "DEFAULT VALUES"))
                        SliderSetting(tr("مدة التركيز", "Focus duration"), cfg.focusMin, 5..90, tr("د", "min")) { update(cfg.copy(focusMin = it)) }
                        SliderSetting(tr("مدة الراحة", "Break duration"), cfg.breakMin, 1..30, tr("د", "min")) { update(cfg.copy(breakMin = it)) }
                        SliderSetting(tr("مدة ظهور الإشعار", "Notification duration"), cfg.notifSeconds, 2..15, tr("ث", "sec")) { update(cfg.copy(notifSeconds = it)) }
                        SliderSetting(tr("طيّ اللوحة تلقائيًا (0 = إيقاف)", "Auto-collapse (0 = off)"), cfg.autoCollapseSeconds, 0..30, tr("ث", "sec")) { update(cfg.copy(autoCollapseSeconds = it)) }
                        var quickReplies by remember(cfg.quickReplies) { mutableStateOf(cfg.quickReplies) }
                        OutlinedTextField(
                            value = quickReplies,
                            onValueChange = { quickReplies = it; update(cfg.copy(quickReplies = it)) },
                            label = { Text(tr("ردود سريعة — افصل بينها بعلامة |", "Quick replies — separate with |")) },
                            modifier = Modifier.fillMaxWidth(), minLines = 2
                        )
                    }
                    Panel {
                        SettingTitle(tr("النسخ الاحتياطي", "BACKUP"))
                        Text(tr("انسخ إعداداتك أو استعدها لاحقًا من نص JSON.", "Copy your settings or restore them later from JSON text."), color = Muted, fontSize = 12.sp)
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = {
                                ctx.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("island", cfg.toJson()))
                                Toast.makeText(ctx, tr("تم نسخ الإعدادات", "Settings copied"), Toast.LENGTH_SHORT).show()
                            }) { Text(tr("تصدير", "Export")) }
                            OutlinedButton(onClick = {
                                val clipText = ctx.getSystemService(ClipboardManager::class.java).primaryClip?.getItemAt(0)?.coerceToText(ctx)?.toString().orEmpty()
                                if (clipText.trim().startsWith("{")) {
                                    update(settingsFromJson(clipText))
                                    Toast.makeText(ctx, tr("تم استيراد الإعدادات", "Settings restored"), Toast.LENGTH_SHORT).show()
                                } else Toast.makeText(ctx, tr("لا توجد إعدادات في الحافظة", "No settings JSON in clipboard"), Toast.LENGTH_SHORT).show()
                            }) { Text(tr("استيراد", "Import")) }
                        }
                    }
                    Panel {
                        SettingTitle(tr("اختصارات سريعة", "QUICK SHORTCUTS"))
                        Text(tr("اختر التطبيقات التي تظهر في تبويب التحكم داخل الجزيرة.", "Choose apps to show in the island control dashboard."), color = Muted, fontSize = 12.sp)
                        Spacer(Modifier.height(8.dp))
                        val quickCount = cfg.quickAppList.split(',').count { it.isNotBlank() }
                        OutlinedButton(onClick = { showQuickApps = true }) { Text(tr("إدارة الاختصارات", "Manage shortcuts") + " ($quickCount)") }
                    }
                    Panel {
                        SettingTitle(tr("نظرة سريعة", "QUICK PEEK"))
                        ToggleSetting(tr("السماح بالنظرة السريعة", "Enable quick peek"), tr("إضافة نظرة سريعة إلى قائمة الإيماءات", "Add quick peek to the gesture actions"), cfg.quickPeekEnabled) { update(cfg.copy(quickPeekEnabled = it)) }
                    }
                    Panel {
                        SettingTitle(tr("تجربة", "PREVIEW"))
                        Text(tr("اعرض إشعارًا تجريبيًا أو افتح لوحة الأدوات.", "Show a sample notification or open the toolbox."), color = Muted, fontSize = 12.sp)
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PrimaryAction(tr("إشعار", "Notification")) {
                                IslandBus.postNotif(com.example.dynamicisland.core.NotifData("test", ctx.packageName, "Dynamic Island", tr("إشعار تجريبي", "Sample notification"), tr("الجزيرة تعمل بشكل صحيح", "The island is working"), null, null))
                            }
                            OutlinedButton(onClick = { IslandBus.postTransient(TransientData("t", "•", tr("حدث تجريبي", "Sample event"), tr("كل شيء جاهز", "Everything is ready")), 4000) }) { Text(tr("حدث", "Event")) }
                            OutlinedButton(onClick = { IslandBus.dashboard.value = true }) { Text(tr("لوحة الأدوات", "Toolbox")) }
                        }
                    }
                    Panel {
                        SettingTitle(tr("إعادة الضبط", "RESET"))
                        Text(tr("إرجاع كل الإعدادات إلى القيم الافتراضية.", "Restore all settings to their defaults."), color = Muted, fontSize = 12.sp)
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(onClick = { update(IslandSettings(language = cfg.language)) }) { Text(tr("إعادة ضبط الإعدادات", "Reset settings")) }
                    }
                }
            }
        }
    }

    if (showApps) {
        AppPicker(
            selected = cfg.appList.split(',').filter { it.isNotBlank() }.toSet(),
            onDone = { update(cfg.copy(appList = it.joinToString(","))); showApps = false },
            onDismiss = { showApps = false }
        )
    }
    if (showNotifApps) {
        AppPicker(
            selected = cfg.notifPackages.split(',').filter { it.isNotBlank() }.toSet(),
            onDone = { update(cfg.copy(notifPackages = it.joinToString(","))); showNotifApps = false },
            onDismiss = { showNotifApps = false }
        )
    }
    if (showQuickApps) {
        AppPicker(
            selected = cfg.quickAppList.split(',').filter { it.isNotBlank() }.toSet(),
            onDone = { update(cfg.copy(quickAppList = it.joinToString(","))); showQuickApps = false },
            onDismiss = { showQuickApps = false }
        )
    }
}

@Composable
private fun AppearanceLivePreview(s: IslandSettings) {
    Panel {
        SettingTitle(tr("معاينة مباشرة", "LIVE PREVIEW"))
        Box(
            Modifier.fillMaxWidth().height(106.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF25232D), Color(0xFF101015))))
                .border(1.dp, Edge, RoundedCornerShape(18.dp)),
            contentAlignment = Alignment.TopCenter
        ) {
            Box(
                Modifier.padding(top = 15.dp)
                    .width(s.compactW.coerceIn(110, 330).dp)
                    .height(s.compactH.coerceIn(28, 68).dp)
                    .clip(RoundedCornerShape(s.cornerRadius.coerceIn(12, 40).dp))
                    .background(
                        if (s.glassGradient) Brush.linearGradient(
                            listOf(
                                Color(s.bgColor).copy(alpha = s.opacity),
                                (when (s.gradientPreset) {
                                    1 -> Color(0xFF9B6BFF)
                                    2 -> Color(0xFF64A9FF)
                                    3 -> Color(0xFF43D7A0)
                                    4 -> Color(0xFFFFB45F)
                                    else -> Color(s.accent)
                                }).copy(alpha = 0.30f),
                                Color(s.bgColor).copy(alpha = s.opacity)
                            )
                        ) else Brush.verticalGradient(listOf(Color(s.bgColor), Color(s.bgColor)))
                    )
                    .border((0.5f + s.glassBorder / 100f).dp, Color(s.accent).copy(alpha = (s.glassBorder / 130f).coerceIn(0f, 0.85f)), RoundedCornerShape(s.cornerRadius.coerceIn(12, 40).dp)),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(Color(s.accent)))
                    Text(tr("Dynamic Island", "Dynamic Island"), color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                }
            }
            Text(tr("تتحدّث المعاينة مع تغييراتك", "Preview updates with your changes"), color = Muted, fontSize = 9.sp, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp))
        }
    }
}

@Composable
private fun AppMark() {
    Box(
        Modifier.size(43.dp).clip(RoundedCornerShape(14.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF3A2452), Color(0xFF14111C))))
            .border(1.dp, Color(0x665C3F7B), RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.width(27.dp).height(10.dp).clip(CircleShape).background(Color.Black).border(1.dp, Color(0xFFB77BFF), CircleShape))
        Box(Modifier.padding(start = 17.dp).size(3.dp).clip(CircleShape).background(Color(0xFFE8C8FF)))
    }
}

@Composable
private fun LanguageOption(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.clip(CircleShape).background(if (selected) Color(0xFF69478A) else Color.Transparent)
            .clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 6.dp)
    ) { Text(label, color = if (selected) Color.White else Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold) }
}

@Composable
private fun Panel(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(PanelColor)
            .border(1.dp, Edge, RoundedCornerShape(20.dp)).padding(15.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp), content = content
    )
}

@Composable
private fun SectionHeading(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.padding(top = 2.dp, bottom = 1.dp)) {
        Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Text(subtitle, fontSize = 11.sp, color = Muted)
    }
}

@Composable
private fun SettingTitle(text: String) {
    Text(text, fontSize = 10.sp, color = Accent, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp, modifier = Modifier.padding(bottom = 7.dp, top = 2.dp))
}

@Composable
private fun ThinDivider() {
    Box(Modifier.fillMaxWidth().padding(vertical = 7.dp).height(1.dp).background(Edge))
}

@Composable
private fun HealthRow(item: HealthItem) {
    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(30.dp).clip(CircleShape).background(if (item.ok) Color(0x1F52D49A) else Color(0x1FFFAB64)), contentAlignment = Alignment.Center) {
            Text(if (item.ok) "✓" else "!", color = if (item.ok) Color(0xFF52D49A) else Color(0xFFFFB36E), fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(item.title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(item.desc, fontSize = 10.sp, color = Muted)
        }
        if (!item.ok) {
            Text(item.action, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFE2C2FF),
                modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(Color(0xFF30223D)).clickable(onClick = item.run).padding(horizontal = 11.dp, vertical = 8.dp))
        } else Text(tr("جاهز", "READY"), fontSize = 9.sp, color = Color(0xFF52D49A), fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun PrimaryAction(label: String, onClick: () -> Unit) {
    Text(label, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp,
        modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(Color(0xFF69478A)).clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 10.dp))
}

@Composable
private fun ChoiceChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(Modifier.clip(RoundedCornerShape(11.dp)).background(if (selected) Color(0xFF39284A) else PanelRaised)
        .border(1.dp, if (selected) Color(0x997D5AA2) else Edge, RoundedCornerShape(11.dp))
        .clickable(onClick = onClick).padding(horizontal = 11.dp, vertical = 8.dp)) {
        Text(label, fontSize = 11.sp, color = if (selected) Color(0xFFE8D2FF) else Color(0xFFD1D1D8))
    }
}

@Composable
private fun ToggleSetting(label: String, description: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(description, fontSize = 10.sp, color = Muted)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun SliderSetting(label: String, value: Int, range: IntRange, unit: String = "", onChange: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, fontSize = 12.sp)
            Text("$value$unit", fontSize = 11.sp, color = Accent, fontWeight = FontWeight.SemiBold)
        }
        Slider(
            value = value.toFloat().coerceIn(range.first.toFloat(), range.last.toFloat()),
            onValueChange = { onChange(it.roundToInt()) },
            valueRange = range.first.toFloat()..range.last.toFloat()
        )
    }
}

@Composable
private fun Swatches(current: Int, onPick: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        SWATCHES.forEach { color ->
            Box(Modifier.size(31.dp).clip(CircleShape).background(Color(color))
                .border(if (color == current) 3.dp else 1.dp, if (color == current) Color.White else Color(0x44777777), CircleShape)
                .clickable { onPick(color) })
        }
    }
}

@Composable
private fun ActionPicker(label: String, value: Int, onPick: (Int) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val arNames = GA.names
    val enNames = listOf("None", "Expand / collapse", "Open app", "Dismiss current event", "Play / pause media", "Next track", "Open event source", "Cycle events", "Open toolbox", "Quick peek")
    val names = if (LocalAppLanguage.current == "en") enNames else arNames
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), fontSize = 13.sp)
        Box {
            Text(names.getOrElse(value) { "—" }, fontSize = 11.sp, color = Color(0xFFE5CBFF),
                modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(PanelRaised).clickable { expanded = true }.padding(horizontal = 11.dp, vertical = 9.dp))
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                names.forEachIndexed { index, name -> DropdownMenuItem(text = { Text(name, fontSize = 13.sp) }, onClick = { onPick(index); expanded = false }) }
            }
        }
    }
}

@Composable
private fun AppPicker(selected: Set<String>, onDone: (Set<String>) -> Unit, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    var apps by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var selection by remember { mutableStateOf(selected) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        apps = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val pm = ctx.packageManager
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
                .map { it.loadLabel(pm).toString() to it.activityInfo.packageName }
                .distinctBy { it.second }.sortedBy { it.first.lowercase() }
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = { onDone(selection) }) { Text(tr("حفظ", "Save")) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("إلغاء", "Cancel")) } },
        title = { Text(tr("اختيار التطبيقات", "Choose apps")) },
        text = {
            LazyColumn(Modifier.heightIn(max = 400.dp)) {
                items(apps) { (label, packageName) ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = packageName in selection, onCheckedChange = { checked -> selection = if (checked) selection + packageName else selection - packageName })
                        Text(label, fontSize = 13.sp)
                    }
                }
            }
        }
    )
}
