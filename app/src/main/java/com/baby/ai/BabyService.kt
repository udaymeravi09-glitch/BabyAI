package com.baby.ai

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.telecom.TelecomManager
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class BabyService : Service(), TextToSpeech.OnInitListener {

    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var running = false
    private var speaking = false
    private val handler = Handler(Looper.getMainLooper())

    private val apps = mapOf(
        "youtube" to "com.google.android.youtube", "यूट्यूब" to "com.google.android.youtube",
        "instagram" to "com.instagram.android", "इंस्टाग्राम" to "com.instagram.android",
        "facebook" to "com.facebook.katana", "फेसबुक" to "com.facebook.katana",
        "twitter" to "com.twitter.android", "ट्विटर" to "com.twitter.android",
        "whatsapp" to "com.whatsapp", "व्हाट्सएप" to "com.whatsapp", "व्हाट्सऐप" to "com.whatsapp"
    )
    private val love = listOf(
        "जी जानू, बोलो ना, मैं सुन रही हूँ।",
        "हाँ मेरी जान, क्या चाहिए?",
        "तुम्हारे लिए तो कुछ भी, बोलो!"
    )

    override fun onCreate() {
        super.onCreate()
        val channelId = "baby_ai"
        val nm = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(NotificationChannel(channelId, "Baby AI", NotificationManager.IMPORTANCE_LOW))
        }
        val n: Notification = Notification.Builder(this, channelId)
            .setContentTitle("Baby AI sun rahi hai 💕")
            .setContentText("\"Baby\" bolke command do")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .build()
        if (Build.VERSION.SDK_INT >= 29)
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
        else startForeground(1, n)
        tts = TextToSpeech(this, this)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale("hi", "IN")
            ttsReady = true
            running = true
            speak("हाय जानू, मैं बेबी हूँ। बोलो, क्या करना है?")
        }
    }

    private fun speak(text: String) {
        if (!ttsReady) return
        speaking = true
        recognizer?.cancel()
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "baby")
        handler.postDelayed({ speaking = false; listen() }, 800L + text.length * 90L)
    }

    private fun listen() {
        if (!running || speaking) return
        handler.post {
            recognizer?.destroy()
            if (!SpeechRecognizer.isRecognitionAvailable(this)) return@post
            recognizer = SpeechRecognizer.createSpeechRecognizer(this).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onResults(r: android.os.Bundle?) {
                        val t = r?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                        if (t != null) onHeard(t.lowercase()) else listen()
                    }
                    override fun onError(e: Int) { handler.postDelayed({ listen() }, 700) }
                    override fun onReadyForSpeech(p: android.os.Bundle?) {}
                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(v: Float) {}
                    override fun onBufferReceived(b: ByteArray?) {}
                    override fun onEndOfSpeech() {}
                    override fun onPartialResults(p: android.os.Bundle?) {}
                    override fun onEvent(t: Int, p: android.os.Bundle?) {}
                })
            }
            val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
            }
            recognizer?.startListening(i)
        }
    }

    private fun onHeard(text: String) {
        if (!(text.contains("baby") || text.contains("बेबी") || text.contains("बेबि"))) { listen(); return }
        val cmd = text.replace("baby", "").replace("बेबी", "").replace("बेबि", "").trim()
        if (cmd.isEmpty()) { speak(love.random()); return }
        handle(cmd)
    }

    private fun openApp(pkg: String): Boolean {
        val i = packageManager.getLaunchIntentForPackage(pkg) ?: return false
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(i)
        return true
    }

    private fun handle(cmd: String) {
        val openWords = listOf("खोल", "kholo", "khol", "open", "चालू", "चला")
        // YouTube search
        if ((cmd.contains("youtube") || cmd.contains("यूट्यूब")) &&
            (cmd.contains("search") || cmd.contains("सर्च") || cmd.contains("play") || cmd.contains("गाना"))) {
            val q = cmd.replace(Regex("youtube|यूट्यूब|search|सर्च|play|पर|में|गाना|चला"), "").trim()
            val url = "https://www.youtube.com/results?search_query=" + URLEncoder.encode(q, "UTF-8")
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            speak("ये लो जानू, यूट्यूब पर ढूँढ रही हूँ।"); return
        }
        if (openWords.any { cmd.contains(it) }) {
            for ((k, pkg) in apps) {
                if (cmd.contains(k)) {
                    speak(if (openApp(pkg)) "ठीक है जानू, खोल रही हूँ।" else "ये ऐप फोन में नहीं मिला जानू।")
                    return
                }
            }
        }
        if (listOf("कॉल उठा", "फोन उठा", "call utha", "attend", "रिसीव", "उठा लो").any { cmd.contains(it) }) {
            try {
                (getSystemService(Context.TELECOM_SERVICE) as TelecomManager).acceptRingingCall()
                speak("कॉल उठा लिया जानू।")
            } catch (e: Exception) { speak("कॉल उठा नहीं पाई, परमिशन चेक करो।") }
            return
        }
        if (listOf("कॉल काट", "फोन काट", "call kat", "reject").any { cmd.contains(it) }) {
            try {
                if (Build.VERSION.SDK_INT >= 28) (getSystemService(Context.TELECOM_SERVICE) as TelecomManager).endCall()
                speak("कॉल काट दिया।")
            } catch (e: Exception) { speak("कॉल काट नहीं पाई।") }
            return
        }
        if (cmd.contains("आवाज़") || cmd.contains("आवाज") || cmd.contains("volume")) {
            val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val up = cmd.contains("बढ़ा") || cmd.contains("badha") || cmd.contains("up")
            am.adjustStreamVolume(AudioManager.STREAM_MUSIC,
                if (up) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI)
            speak("हो गया जानू।"); return
        }
        if (cmd.contains("समय") || cmd.contains("time") || cmd.contains("टाइम")) {
            speak("अभी " + SimpleDateFormat("hh:mm", Locale.US).format(Date()) + " बजे हैं जानू।"); return
        }
        if (cmd.contains("बंद हो जा") || cmd.contains("bye") || cmd.contains("बाय")) {
            running = false
            speak("ठीक है जानू, जल्दी वापस आना। बाय!")
            handler.postDelayed({ stopSelf() }, 4000); return
        }
        speak(love.random())
    }

    override fun onDestroy() {
        running = false
        recognizer?.destroy()
        tts?.shutdown()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
