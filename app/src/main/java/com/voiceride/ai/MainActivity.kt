package com.voiceride.ai

import android.Manifest
import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import java.util.Locale

/** Test screen: speaks a sample ride in Urdu, and controls the Yango capture test. */
class MainActivity : Activity() {

    private var tts: TextToSpeech? = null
    private var ready = false
    private lateinit var status: TextView
    private lateinit var captureStatus: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        status = TextView(this).apply {
            textSize = 18f
            gravity = Gravity.CENTER
            setText(R.string.status_loading)
        }
        val play = Button(this).apply {
            setText(R.string.play_sample)
            textSize = 96f
            setBackgroundColor(Color.rgb(46, 125, 50))
            setOnClickListener { speakSample() }
        }
        val settings = Button(this).apply {
            setText(R.string.voice_settings)
            setOnClickListener { startActivity(Intent("com.android.settings.TTS_SETTINGS")) }
        }

        val pad = (24 * resources.displayMetrics.density).toInt()
        val playHeight = (220 * resources.displayMetrics.density).toInt()
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
            addView(status)
            addView(play, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, playHeight))
            addView(settings)
        }
        addCaptureControls(column)
        setContentView(ScrollView(this).apply {
            fitsSystemWindows = true
            addView(column)
        })
    }

    private fun addCaptureControls(column: LinearLayout) {
        fun button(label: Int, onClick: () -> Unit) = Button(this).apply {
            setText(label)
            setOnClickListener { onClick() }
        }.also(column::addView)

        column.addView(TextView(this).apply {
            textSize = 20f
            setText(R.string.section_test)
        })
        button(R.string.notification_access) {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }
        button(R.string.accessibility_access) {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        column.addView(Switch(this).apply {
            setText(R.string.capture_switch)
            isChecked = CaptureStore.isEnabled(context)
            setOnCheckedChangeListener { _, checked -> CaptureStore.setEnabled(context, checked) }
        })
        button(R.string.test_notification) { sendTestNotification() }
        button(R.string.export_capture) {
            val name = CaptureStore.export(this)
            toast(
                if (name == null) getString(R.string.nothing_to_export)
                else getString(R.string.exported, name)
            )
        }
        button(R.string.delete_capture) {
            CaptureStore.clear(this)
            toast(getString(R.string.deleted))
            showCaptureStatus()
        }
        captureStatus = TextView(this).apply { textSize = 16f }
        column.addView(captureStatus)
    }

    override fun onResume() {
        super.onResume()
        showCaptureStatus()
    }

    private fun showCaptureStatus() {
        val notifications = getSystemService(NotificationManager::class.java)
            .isNotificationListenerAccessGranted(
                ComponentName(this, RideNotificationListener::class.java)
            )
        val screen = Settings.Secure
            .getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
            .orEmpty()
            .split(':')
            .any {
                ComponentName.unflattenFromString(it) ==
                    ComponentName(this, ScreenReaderService::class.java)
            }
        captureStatus.text = getString(
            R.string.capture_status,
            getString(if (notifications) R.string.yes else R.string.no),
            getString(if (screen) R.string.yes else R.string.no),
            CaptureStore.count(this, "NOTIFICATION"),
            CaptureStore.count(this, "SCREEN"),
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
        manager.notify(
            1,
            Notification.Builder(this, "test")
                .setSmallIcon(android.R.drawable.ic_lock_silent_mode_off)
                .setContentTitle("Test ride")
                .setContentText("Rs 500, 3 km, 0300 1234567")
                .build()
        )
        status.postDelayed({ showCaptureStatus() }, 1500)
    }

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_LONG).show()

    // Reload on return, so a voice installed in settings is picked up.
    override fun onStart() {
        super.onStart()
        loadVoice(engine = null)
    }

    override fun onStop() {
        releaseVoice()
        super.onStop()
    }

    /** Tries the phone's default engine first, then Google's if the default has no Urdu. */
    private fun loadVoice(engine: String?) {
        releaseVoice()
        status.setText(R.string.status_loading)
        var created: TextToSpeech? = null
        val onInit = TextToSpeech.OnInitListener { result ->
            // Posted so that "created" is assigned even if init reports back immediately.
            status.post {
                val current = created ?: return@post
                if (current !== tts) return@post
                val hasUrdu = result == TextToSpeech.SUCCESS &&
                    current.setLanguage(Locale.forLanguageTag("ur-PK")) >= TextToSpeech.LANG_AVAILABLE
                when {
                    hasUrdu -> onVoiceReady(current, engine ?: current.defaultEngine)
                    engine == null -> loadVoice(GOOGLE_ENGINE)
                    else -> status.setText(R.string.status_no_urdu)
                }
            }
        }
        created = TextToSpeech(this, onInit, engine)
        tts = created
    }

    private fun onVoiceReady(voice: TextToSpeech, engine: String) {
        voice.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String) = Unit
            override fun onDone(utteranceId: String) = Unit

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String) {
                runOnUiThread { status.setText(R.string.status_failed) }
            }
        })
        ready = true
        status.text = getString(R.string.status_ready, engine)
    }

    private fun speakSample() {
        val voice = tts
        if (!ready || voice == null) {
            beep() // The driver cannot read the status line, so make the failure audible.
            return
        }
        val text = getString(R.string.sample_ride)
        voice.speak(text, TextToSpeech.QUEUE_FLUSH, null, "ride-1")
        voice.playSilentUtterance(1200, TextToSpeech.QUEUE_ADD, "pause")
        voice.speak(text, TextToSpeech.QUEUE_ADD, null, "ride-2")
    }

    private fun beep() {
        val tone = ToneGenerator(AudioManager.STREAM_MUSIC, 100)
        tone.startTone(ToneGenerator.TONE_PROP_NACK, 400)
        status.postDelayed({ tone.release() }, 600)
    }

    private fun releaseVoice() {
        ready = false
        tts?.shutdown()
        tts = null
    }

    private companion object {
        const val GOOGLE_ENGINE = "com.google.android.tts"
    }
}
