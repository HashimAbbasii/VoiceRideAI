package com.voiceride.ai

import android.Manifest
import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

/**
 * Home screen. The top half is for the driver (the orb speaks the status, the big buttons
 * open the ride apps). The cards below are for the helper who sets the phone up.
 */
class MainActivity : Activity() {

    private var voice: UrduVoice? = null
    private lateinit var orb: OrbView
    private lateinit var headline: TextView
    private lateinit var notificationStep: TextView
    private lateinit var screenStep: TextView
    private lateinit var voiceStep: TextView
    private lateinit var captureStatus: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(12), dp(20), dp(24))
        }
        addDriverArea(column)
        addSetupCard(column)
        addTestCard(column)
        setContentView(ScrollView(this).apply {
            fitsSystemWindows = true
            clipToPadding = false
            addView(column)
        })
        if (savedInstanceState == null) animateIn(column)
    }

    private fun addDriverArea(column: LinearLayout) {
        column.addView(label(getString(R.string.app_name), 30f, bold = true).centered())
        column.addView(label(getString(R.string.tagline), 14f, MUTED).centered())

        orb = OrbView(this).apply {
            contentDescription = getString(R.string.speak_status)
            setOnClickListener { speakStatus() }
        }
        column.addView(orb, LinearLayout.LayoutParams(MATCH, dp(260)))

        headline = label("", 20f, bold = true).centered()
        column.addView(headline)

        column.addView(pill(getString(R.string.open_yango), RED, 22f) { open(RideApp.YANGO) }, spaced(18))
        column.addView(pill(getString(R.string.open_indrive), GREEN, 22f) { open(RideApp.INDRIVE) }, spaced(12))
        column.addView(pill(getString(R.string.play_sample), GLASS, 16f) { speakSample() }, spaced(10))
        column.addView(pill(getString(R.string.change_voice), GLASS, 16f) { nextVoice() }, spaced(10))
    }

    // Each press moves to the next voice and lets the driver hear it.
    private fun nextVoice() {
        val options = voice?.options().orEmpty()
        if (options.isEmpty()) {
            beep()
            return
        }
        val next = (options.indexOfFirst { it.name == VoiceChoice.name(this) } + 1) % options.size
        VoiceChoice.save(this, options[next])
        val language = if (VoiceChoice.isHindi(this)) "Hindi" else "Urdu"
        toast(getString(R.string.voice_selected, next + 1, options.size, language))
        speak(R.string.sample_ride, times = 1)
    }

    private fun addSetupCard(column: LinearLayout) {
        val card = card(column, R.string.section_setup)
        notificationStep = step(card) {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }
        screenStep = step(card) {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        voiceStep = step(card) { startActivity(Intent("com.android.settings.TTS_SETTINGS")) }
        // Battery saving can stop the app; the helper sets "Unrestricted" on this page.
        step(card) {
            startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
            )
        }.text = getString(R.string.step_battery)
    }

    private fun addTestCard(column: LinearLayout) {
        val card = card(column, R.string.section_test)
        card.addView(Switch(this).apply {
            setText(R.string.capture_switch)
            setTextColor(Color.WHITE)
            textSize = 16f
            setPadding(0, dp(8), 0, dp(8))
            isChecked = CaptureStore.isEnabled(context)
            setOnCheckedChangeListener { _, checked -> CaptureStore.setEnabled(context, checked) }
        })
        card.addView(pill(getString(R.string.test_notification), GLASS, 15f) { sendTestNotification() }, spaced(8))
        card.addView(pill(getString(R.string.export_capture), GLASS, 15f) { export() }, spaced(8))
        card.addView(pill(getString(R.string.delete_capture), GLASS, 15f) {
            CaptureStore.clear(this)
            toast(getString(R.string.deleted))
            refresh()
        }, spaced(8))
        captureStatus = label("", 14f, MUTED)
        card.addView(captureStatus, spaced(10))
    }

    override fun onStart() {
        super.onStart()
        // Recreated each time, so a voice installed in settings is picked up.
        voice = UrduVoice(
            this,
            onReady = { refresh() },
            onUnavailable = { refresh() },
            onError = { toast(getString(R.string.status_failed)) },
            onSpeaking = { orb.speaking = it },
        )
    }

    override fun onResume() {
        super.onResume()
        refresh()
        // Only started from here: Android refuses to start it once the app is in the background.
        if (notificationGranted() && screenGranted()) AssistantService.start(this)
    }

    override fun onStop() {
        voice?.shutdown()
        voice = null
        orb.speaking = false
        super.onStop()
    }

    private fun notificationGranted() = getSystemService(NotificationManager::class.java)
        .isNotificationListenerAccessGranted(ComponentName(this, RideNotificationListener::class.java))

    private fun screenGranted() = Settings.Secure
        .getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
        .orEmpty()
        .split(':')
        .any { ComponentName.unflattenFromString(it) == ComponentName(this, ScreenReaderService::class.java) }

    private fun refresh() {
        val notifications = notificationGranted()
        val screen = screenGranted()
        val speech = voice?.isReady == true
        showStep(notificationStep, notifications, R.string.step_notification)
        showStep(screenStep, screen, R.string.step_screen)
        showStep(voiceStep, speech, R.string.step_voice)

        val ready = notifications && screen && speech
        orb.ready = ready
        headline.setText(if (ready) R.string.headline_ready else R.string.headline_setup)

        captureStatus.text = getString(
            R.string.capture_status,
            CaptureStore.count(this, "NOTIFICATION"),
            CaptureStore.count(this, "SCREEN"),
        )
    }

    private fun showStep(view: TextView, done: Boolean, text: Int) {
        view.text = getString(if (done) R.string.step_done else R.string.step_pending, getString(text))
        view.setTextColor(if (done) GREEN_LIGHT else AMBER)
    }

    private fun speakStatus() =
        speak(if (orb.ready) R.string.spoken_ready else R.string.spoken_setup, times = 1)

    private fun speakSample() = speak(R.string.sample_ride, times = 2)

    private fun speak(textId: Int, times: Int) {
        val current = voice
        if (current == null || !current.isReady) {
            beep() // The driver cannot read, so make the failure audible.
            return
        }
        current.speak(Spoken.text(this, textId), times)
    }

    private fun open(app: RideApp) {
        val intent = packageManager.getLaunchIntentForPackage(app.packageName)
        if (intent == null) {
            beep()
            toast(getString(R.string.app_missing))
        } else {
            startActivity(intent)
        }
    }

    private fun export() {
        val name = CaptureStore.export(this)
        toast(
            if (name == null) getString(R.string.nothing_to_export)
            else getString(R.string.exported, name)
        )
    }

    private fun sendTestNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
            return
        }
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel("test", "Test", NotificationManager.IMPORTANCE_DEFAULT)
        )
        manager.cancel(2)
        // Delayed so that the removal of the previous one is handled first.
        captureStatus.postDelayed({
            manager.notify(
                2,
                Notification.Builder(this, "test")
                    .setSmallIcon(R.drawable.ic_speaker)
                    .setContentTitle("Test ride")
                    .setContentText("Rs 500, 3 km, 0300 1234567")
                    .build()
            )
        }, 400)
        captureStatus.postDelayed({ refresh() }, 2000)
    }

    private fun beep() {
        val tone = ToneGenerator(AudioManager.STREAM_MUSIC, 100)
        tone.startTone(ToneGenerator.TONE_PROP_NACK, 400)
        orb.postDelayed({ tone.release() }, 600)
    }

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_LONG).show()

    // --- Small view helpers ---

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private fun label(text: String, size: Float, color: Int = Color.WHITE, bold: Boolean = false) =
        TextView(this).apply {
            this.text = text
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
        }

    private fun TextView.centered() = apply { gravity = Gravity.CENTER }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
    }

    private fun touchable(color: Int, radius: Int) = RippleDrawable(
        ColorStateList.valueOf(0x55FFFFFF), rounded(color, radius), rounded(Color.WHITE, radius)
    )

    private fun pill(text: String, color: Int, size: Float, onClick: () -> Unit) =
        label(text, size, bold = true).centered().apply {
            background = touchable(color, 32)
            minHeight = dp(if (size > 20f) 72 else 52)
            setPadding(dp(16), dp(10), dp(16), dp(10))
            setOnClickListener { onClick() }
        }

    private fun card(column: LinearLayout, title: Int): LinearLayout {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(0x14FFFFFF, 24).apply { setStroke(dp(1), 0x22FFFFFF) }
            setPadding(dp(18), dp(16), dp(18), dp(18))
        }
        card.addView(label(getString(title), 17f, bold = true))
        column.addView(card, spaced(22))
        return card
    }

    private fun step(card: LinearLayout, onClick: () -> Unit): TextView {
        val row = label("", 16f).apply {
            background = touchable(0x12FFFFFF, 14)
            minHeight = dp(52)
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(10), dp(14), dp(10))
            setOnClickListener { onClick() }
        }
        card.addView(row, spaced(10))
        return row
    }

    private fun spaced(top: Int) = LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(top) }

    private fun animateIn(column: LinearLayout) {
        for (i in 0 until column.childCount) {
            val child: View = column.getChildAt(i)
            child.alpha = 0f
            child.translationY = dp(36).toFloat()
            child.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(i * 70L)
                .setDuration(450)
                .setInterpolator(DecelerateInterpolator())
                .start()
        }
    }

    private companion object {
        const val MATCH = LinearLayout.LayoutParams.MATCH_PARENT
        const val WRAP = LinearLayout.LayoutParams.WRAP_CONTENT
        val RED = Color.rgb(220, 55, 55)
        val GREEN = Color.rgb(22, 163, 112)
        val GREEN_LIGHT = Color.rgb(110, 231, 183)
        val AMBER = Color.rgb(251, 191, 36)
        val MUTED = Color.rgb(160, 180, 195)
        const val GLASS = 0x22FFFFFF
    }
}
