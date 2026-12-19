package com.example.dynamicisland.core

import android.media.session.MediaController
import android.telephony.TelephonyManager
import com.example.dynamicisland.data.Cfg
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

/** ناقل الحالة المشترك بين الخدمات والواجهة. */
object IslandBus {
    val notif = MutableStateFlow<NotifData?>(null)
    val media = MutableStateFlow<MediaData?>(null)
    val callInfo = MutableStateFlow<CallInfo?>(null)
    val callState = MutableStateFlow(TelephonyManager.CALL_STATE_IDLE)
    val callStart = MutableStateFlow(0L)
    val privacy = MutableStateFlow<PrivacyData?>(null)
    val rec = MutableStateFlow<RecData?>(null)
    val transient = MutableStateFlow<TransientData?>(null)
    val prayerSoon = MutableStateFlow<PrayerSoon?>(null)
    val prayer = MutableStateFlow<PrayerDay?>(null)
    val weather = MutableStateFlow<WeatherData?>(null)
    val steps = MutableStateFlow(0)
    val bands = MutableStateFlow<FloatArray?>(null)
    val volume = MutableStateFlow<VolumeData?>(null)
    val hotspotOn = MutableStateFlow<Boolean?>(null)
    val keyguardLocked = MutableStateFlow(false)

    val expanded = MutableStateFlow(false)
    val dashboard = MutableStateFlow(false)
    val selected = MutableStateFlow<String?>(null)
    val quickPeek = MutableStateFlow(false)
    val hidden = MutableStateFlow(false)
    val foregroundPkg = MutableStateFlow("")

    @Volatile
    var mediaController: MediaController? = null

    @Volatile
    var selfRecording: Boolean = false

    @Volatile
    var replyAction: android.app.Notification.Action? = null

    @Volatile
    var replyTitle: String = ""

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var clearJob: Job? = null
    private var transJob: Job? = null
    private var volumeJob: Job? = null

    fun postNotif(n: NotifData) {
        notif.value = n
        clearJob?.cancel()
        clearJob = scope.launch {
            delay(Cfg.value.notifSeconds.coerceIn(2, 30) * 1000L)
            if (!expanded.value) notif.value = null
        }
    }

    fun postTransient(t: TransientData, ms: Long = 3500) {
        transient.value = t
        transJob?.cancel()
        transJob = scope.launch {
            delay(ms)
            transient.value = null
        }
    }

    fun postVolume(v: VolumeData, ms: Long = 2200) {
        volume.value = v
        volumeJob?.cancel()
        volumeJob = scope.launch {
            delay(ms)
            if (volume.value?.changedAt == v.changedAt) volume.value = null
        }
    }

    fun clearNotif(key: String) {
        if (notif.value?.key == key) notif.value = null
    }

    fun dismiss(id: String?) {
        when (id) {
            "notif" -> notif.value = null
            "transient" -> transient.value = null
            "timer" -> TimerEngine.dismissDone()
            "volume" -> volume.value = null
        }
    }

    fun collapse() {
        expanded.value = false
        dashboard.value = false
        selected.value = null
        quickPeek.value = false
        notif.value = null
        transient.value = null
        volume.value = null
    }
}
