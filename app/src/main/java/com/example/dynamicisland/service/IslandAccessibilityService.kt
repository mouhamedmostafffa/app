package com.example.dynamicisland.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.media.AudioManager
import android.accessibilityservice.AccessibilityServiceInfo
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import com.example.dynamicisland.core.IslandBus
import com.example.dynamicisland.core.IslandMonitors
import com.example.dynamicisland.core.Store
import com.example.dynamicisland.core.TimerEngine
import com.example.dynamicisland.core.VolumeData
import com.example.dynamicisland.data.Cfg
import com.example.dynamicisland.overlay.OverlayController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * قلب المشروع: الجزيرة والمراقبات بتعيش هنا مش في Activity،
 * فقفل التطبيق أو مسحه من Recents مالوش تأثير، والسيستم نفسه بيرجّع الخدمة لو وقعت.
 */
class IslandAccessibilityService : AccessibilityService() {
    private var controller: OverlayController? = null
    private var serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    var monitors: IslandMonitors? = null
        private set
    private var heldVolumeKey: Int? = null
    private var volumeRepeatJob: Job? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        serviceScope.cancel()
        serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        Cfg.init(applicationContext)
        serviceScope.launch {
            Cfg.flow.collect { cfg ->
                try {
                    val info = serviceInfo ?: return@collect
                    val wantsVolumeKeys = cfg.modVolumeHud && cfg.replaceSystemVolumeUi
                    val nextFlags = if (wantsVolumeKeys) {
                        info.flags or AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS
                    } else {
                        info.flags and AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS.inv()
                    }
                    if (nextFlags != info.flags) {
                        info.flags = nextFlags
                        setServiceInfo(info)
                    }
                } catch (_: Exception) {
                }
            }
        }
        Store.init(applicationContext)
        TimerEngine.init(applicationContext)
        controller?.hide()
        controller = OverlayController(this).also { it.show() }
        monitors?.stop()
        monitors = IslandMonitors(applicationContext).also { it.start() }
        KeepAliveService.start(this)
        WatchdogWorker.schedule(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val e = event ?: return
        if (e.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = e.packageName?.toString() ?: return
        val cls = e.className?.toString().orEmpty()
        if (pkg == packageName || pkg == "com.android.systemui") return
        if (pkg.contains("inputmethod") || pkg.contains("keyboard")) return
        if (cls.startsWith("android.widget.") || cls.startsWith("android.view.") ||
            cls.startsWith("android.inputmethodservice")
        ) return
        IslandBus.foregroundPkg.value = pkg
    }

    override fun onInterrupt() {}

    /**
     * Optional volume-key replacement. This only consumes volume keys when the
     * user explicitly enables the replacement toggle; all other keys pass through.
     */
    override fun onKeyEvent(event: KeyEvent): Boolean {
        val keyCode = event.keyCode
        val isVolumeKey = keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN
        if (!isVolumeKey) return false

        // Always consume the matching key-up once we consumed its key-down, even if
        // settings changed while the key was held. This keeps the key stream balanced.
        if (event.action == KeyEvent.ACTION_UP && heldVolumeKey == keyCode) {
            heldVolumeKey = null
            volumeRepeatJob?.cancel()
            volumeRepeatJob = null
            return true
        }

        val cfg = Cfg.value
        if (!cfg.modVolumeHud || !cfg.replaceSystemVolumeUi) return false
        if (event.action != KeyEvent.ACTION_DOWN) return false

        // Start with one immediate step, then keep repeating while the physical key
        // stays down. Framework repeat events are ignored to avoid double stepping.
        if (event.repeatCount == 0 && heldVolumeKey != keyCode) {
            volumeRepeatJob?.cancel()
            heldVolumeKey = keyCode
            val direction = if (keyCode == KeyEvent.KEYCODE_VOLUME_UP) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
            adjustVolume(direction)
            volumeRepeatJob = serviceScope.launch {
                delay(360L)
                while (isActive && heldVolumeKey == keyCode) {
                    adjustVolume(direction)
                    delay(105L)
                }
            }
        }
        return true
    }

    private fun adjustVolume(direction: Int) {
        try {
            val audio = getSystemService(AudioManager::class.java)
            val stream = when {
                audio.mode == AudioManager.MODE_IN_CALL || audio.mode == AudioManager.MODE_IN_COMMUNICATION -> AudioManager.STREAM_VOICE_CALL
                audio.isMusicActive -> AudioManager.STREAM_MUSIC
                else -> AudioManager.STREAM_RING
            }
            audio.adjustStreamVolume(stream, direction, 0)
            val max = audio.getStreamMaxVolume(stream).coerceAtLeast(1)
            val level = audio.getStreamVolume(stream)
            IslandBus.postVolume(VolumeData(stream, level, max, android.os.SystemClock.elapsedRealtime()))
        } catch (_: Exception) {
            // Do not crash the accessibility service if the audio route disappears.
        }
    }

    fun refreshMonitors() {
        monitors?.restart()
    }

    private fun teardown() {
        heldVolumeKey = null
        volumeRepeatJob?.cancel()
        volumeRepeatJob = null
        serviceScope.cancel()
        controller?.hide()
        controller = null
        monitors?.stop()
        monitors = null
        instance = null
    }

    override fun onUnbind(intent: Intent?): Boolean {
        teardown()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        teardown()
        super.onDestroy()
    }

    companion object {
        @Volatile
        var instance: IslandAccessibilityService? = null
    }
}
