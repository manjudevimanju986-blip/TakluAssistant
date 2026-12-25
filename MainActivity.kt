package com.example.takluassistant

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.ContactsContract
import android.provider.Settings
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import java.util.Locale

object SmartActionHelper {
    private data class AppEntry(val keywords: List<String>, val pkg: String, val label: String)

    private val APP_ENTRIES = listOf(
        AppEntry(listOf("whatsapp", "what's app", "व्हाट्सएप", "वाट्सएप", "वटसप", "व्हाट्सऐप"), "com.whatsapp", "WhatsApp"),
        AppEntry(listOf("instagram", "insta", "इंस्टाग्राम", "इंस्टा"), "com.instagram.android", "Instagram"),
        AppEntry(listOf("facebook", "fb", "फेसबुक"), "com.facebook.katana", "Facebook"),
        AppEntry(listOf("chrome", "क्रोम"), "com.android.chrome", "Chrome"),
        AppEntry(listOf("maps", "google map", "मैप", "मैप्स", "नक्शा"), "com.google.android.apps.maps", "Google Maps"),
        AppEntry(listOf("spotify", "स्पॉटिफाई"), "com.spotify.music", "Spotify"),
        AppEntry(listOf("telegram", "टेलीग्राम"), "org.telegram.messenger", "Telegram"),
        AppEntry(listOf("paytm", "पेटीएम"), "net.one97.paytm", "Paytm"),
        AppEntry(listOf("phonepe", "phone pe", "फोनपे", "फ़ोनपे"), "com.phonepe.app", "PhonePe"),
        AppEntry(listOf("google pay", "gpay", "गूगल पे"), "com.google.android.apps.nbu.paisa.user", "Google Pay"),
        AppEntry(listOf("play store", "playstore", "प्ले स्टोर"), "com.android.vending", "Play Store")
    )

    private val YOUTUBE_WORDS = listOf("youtube", "you tube", "yutube", "youtoob", "yt", "यूट्यूब", "यू ट्यूब", "यूटूब", "युट्युब", "यू ट्युब", "युट्यूब")
    private val SONG_WORDS = listOf("गाना", "गाने", "गानों", "gana", "gaana", "gane", "song", "songs", "सॉन्ग", "सॉन्ग्स", "music", "म्यूजिक", "म्यूज़िक", "गीत", "geet", "भजन", "bhajan", "बजाओ", "बजा", "सुनाओ", "सुना", "निकालो", "निकाल", "निकल")
    private val CALL_WORDS = listOf("कॉल", "call", "फोन", "फ़ोन", "phone", "मिलाओ", "मिला")
    private val OPEN_WORDS = listOf("खोलो", "खोलिए", "खोल", "kholo", "khol", "ओपन", "open", "चालू", "chalu", "launch", "start")
    private val MULTI_FILLERS = listOf("हे टकलू", "you tube", "यू ट्यूब", "यू ट्युब", "लगा दो", "चला दो", "बजा दो", "सुना दो", "खोल दो", "कर दो", "निकाल दो")
    private val SINGLE_FILLERS = setOf(
        "टकलू", "youtube", "yutube", "youtoob", "yt", "यूट्यूब", "यूटूब", "युट्युब", "युट्यूब",
        "गाना", "गाने", "गानों", "gana", "gaana", "gane", "song", "songs", "सॉन्ग", "सॉन्ग्स",
        "music", "म्यूजिक", "म्यूज़िक", "निकालो", "निकालना", "निकाल", "निकल",
        "लगाओ", "लगा", "चलाओ", "चला", "बजाओ", "बजा", "सुनाओ", "सुना",
        "ओपन", "open", "खोलो", "खोलिए", "खोल", "kholo", "khol",
        "करो", "करके", "कर", "प्ले", "play", "सर्च", "search",
        "कोई", "एक", "अच्छा", "बढ़िया", "सा", "में", "पर", "का", "की", "के",
        "मुझे", "दे", "दो", "वाला", "वाली", "वाले", "जी", "ज़रा", "जरा"
    )

    fun openYouTube(context: Context): String {
        val launchIntent = context.packageManager.getLaunchIntentForPackage("com.google.android.youtube")
        if (launchIntent != null) {
            return try {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                context.startActivity(launchIntent)
                "जी सर, YouTube खोल रही हूँ।"
            } catch (e: Exception) {
                "YouTube खोलने में रोक आई: ${e.localizedMessage ?: "परमिशन चेक करें"}"
            }
        }
        return try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://m.youtube.com")).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
            "जी सर, ब्राउज़र में YouTube खोल रही हूँ।"
        } catch (e: Exception) {
            "सर, YouTube या ब्राउज़र नहीं खुल पाया।"
        }
    }

    fun playSongOnYouTube(context: Context, rawCmd: String): String {
        var clean = rawCmd.lowercase(Locale.getDefault())
        for (phrase in MULTI_FILLERS) clean = clean.replace(phrase, " ")
        val words = clean.split(Regex("\\s+")).filter { it.isNotBlank() && !SINGLE_FILLERS.contains(it) }
        val query = if (words.isNotEmpty()) words.joinToString(" ") else "Arijit Singh hit Hindi songs"
        val ytUrl = "https://www.youtube.com/results?search_query=${Uri.encode(query)}"
        return try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(ytUrl)).apply {
                setPackage("com.google.android.youtube")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
            "जी सर, YouTube पर '$query' निकाल रही हूँ।"
        } catch (e: Exception) {
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(ytUrl)).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
                "जी सर, '$query' खोल रही हूँ।"
            } catch (e2: Exception) {
                "गाना खोलने में रोक आई: ऊपर दिखाने की परमिशन ON करें।"
            }
        }
    }

    fun callContactByName(context: Context, spokenName: String): String? {
        return try {
            val cursor = context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME, ContactsContract.CommonDataKinds.Phone.NUMBER),
                null, null, null
            )
            cursor?.use {
                val nIdx = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val pIdx = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                if (nIdx < 0 || pIdx < 0) return null
                while (it.moveToNext()) {
                    val name = it.getString(nIdx) ?: continue
                    val num = it.getString(pIdx) ?: continue
                    if (name.contains(spokenName, true) || spokenName.contains(name, true)) {
                        context.startActivity(Intent(Intent.ACTION_CALL).apply {
                            data = Uri.parse("tel:${Uri.encode(num)}")
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        })
                        return name
                    }
                }
            }
            null
        } catch (e: Exception) { null }
    }

    fun openAppByName(context: Context, cmdLower: String): String? {
        val pm = context.packageManager
        for (entry in APP_ENTRIES) {
            if (entry.keywords.any { cmdLower.contains(it) }) {
                val intent = pm.getLaunchIntentForPackage(entry.pkg)
                if (intent != null) {
                    return try {
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(intent)
                        "जी सर, ${entry.label} खोल रही हूँ।"
                    } catch (e: Exception) { "${entry.label} खोलने में दिक्कत आई।" }
                }
            }
        }
        var cleaned = cmdLower
        for (w in OPEN_WORDS) cleaned = cleaned.replace(w, " ")
        cleaned = cleaned.replace("करो", " ").replace("दो", " ").replace("ऐप", " ").trim()
        if (cleaned.length < 2) return null
        for (app in pm.getInstalledApplications(0)) {
            val label = pm.getApplicationLabel(app).toString()
            if (label.contains(cleaned, true)) {
                val launch = pm.getLaunchIntentForPackage(app.packageName)
                if (launch != null) {
                    return try {
                        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(launch)
                        "जी सर, $label खोल रही हूँ।"
                    } catch (e: Exception) { "$label खोलने में रोक आई।" }
                }
            }
        }
        return null
    }

    fun processCommandCandidates(context: Context, candidates: List<String>): Pair<String, Boolean> {
        val list = candidates.map { it.lowercase(Locale.getDefault()).trim() }.filter { it.isNotBlank() }
        if (list.isEmpty()) return Pair("", false)
        for (cmd in list) {
            if (CALL_WORDS.any { cmd.contains(it) }) {
                val name = cmd.replace("हे टकलू", "").replace("कॉल", "").replace("call", "")
                    .replace("फोन", "").replace("फ़ोन", "").replace("phone", "")
                    .replace("लगाओ", "").replace("करो", "").replace("को", "").replace("मिलाओ", "").trim()
                if (name.isNotBlank()) {
                    val called = callContactByName(context, name)
                    return if (called != null) Pair("जी सर, अभी $called को कॉल लगा रही हूँ।", true)
                    else Pair("माफ़ कीजिए सर, '$name' कॉन्टैक्ट्स में नहीं मिला।", true)
                }
            }
        }
        for (cmd in list) {
            if (SONG_WORDS.any { cmd.contains(it) }) return Pair(playSongOnYouTube(context, cmd), true)
        }
        for (cmd in list) {
            if (YOUTUBE_WORDS.any { cmd.contains(it) }) return Pair(openYouTube(context), true)
        }
        for (cmd in list) {
            if (OPEN_WORDS.any { cmd.contains(it) } || APP_ENTRIES.any { e -> e.keywords.any { cmd.contains(it) } }) {
                val res = openAppByName(context, cmd)
                if (res != null) return Pair(res, true)
            }
        }
        val first = list.first()
        if (first.contains("हेलो") || first.contains("hello") || first.contains("नमस्ते") || (first.contains("टकलू") && first.length < 18)) {
            return Pair("हां बोलिए सर! बताइए क्या काम है?", true)
        }
        return Pair("समझ नहीं आया: '$first' - बोलें 'YouTube खोल' या 'गाना निकाल'", false)
    }
}

class TakluVoiceService : Service(), TextToSpeech.OnInitListener {
    companion object {
        var statusListener: ((String) -> Unit)? = null
    }
    private var speechRecognizer: SpeechRecognizer? = null
    private lateinit var recognizerIntent: Intent
    private var tts: TextToSpeech? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var isRunning = false
    private var isSpeaking = false
    private val resumeListenRunnable = Runnable { isSpeaking = false; startListeningNow() }

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        val chId = "taklu_voice_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(chId, "वॉइस असिस्टेंट", NotificationManager.IMPORTANCE_LOW)
            )
        }
        val notif = NotificationCompat.Builder(this, chId)
            .setContentTitle("वॉइस असिस्टेंट चालू है")
            .setContentText("बोलें: YouTube खोल, गाना निकाल, या कॉल बाबूजी")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setOngoing(true)
            .build()
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) startForeground(101, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
            else startForeground(101, notif)
        } catch (e: Exception) {
            postStatus("माइक सर्विस शुरू नहीं हो सकी: ${e.localizedMessage}")
            stopSelf()
            return
        }
        tts = TextToSpeech(this, this)
        setupRecognizer()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!Settings.canDrawOverlays(this)) {
            postStatus("बैकग्राउंड से YouTube खोलने के लिए 'ऊपर दिखाएं' परमिशन ON करें।")
        }
        listenDelayed(700)
        return START_STICKY
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale("hi", "IN")
            tts?.setSpeechRate(1.08f)
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) { isSpeaking = true }
                override fun onDone(id: String?) { isSpeaking = false; mainHandler.removeCallbacks(resumeListenRunnable); listenDelayed(450) }
                @Deprecated("Deprecated in Java")
                override fun onError(id: String?) { isSpeaking = false; mainHandler.removeCallbacks(resumeListenRunnable); listenDelayed(600) }
            })
            speak("जी सर, मैं सुन रही हूँ!")
        } else listenDelayed(600)
    }

    private fun postStatus(msg: String) { mainHandler.post { statusListener?.invoke(msg) } }

    private fun speak(text: String) {
        if (text.isBlank()) { listenDelayed(400); return }
        isSpeaking = true
        try { speechRecognizer?.cancel() } catch (_: Exception) {}
        val id = "r_${System.currentTimeMillis()}"
        val p = Bundle().apply { putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, id) }
        val res = tts?.speak(text, TextToSpeech.QUEUE_FLUSH, p, id)
        mainHandler.removeCallbacks(resumeListenRunnable)
        mainHandler.postDelayed(resumeListenRunnable, if (res == TextToSpeech.SUCCESS) 5000L else 600L)
    }

    private fun setupRecognizer() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            postStatus("इस फोन में Google Voice Recognition उपलब्ध नहीं है।")
            return
        }
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)
        recognizerIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "hi-IN")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
        }
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(p: Bundle?) { postStatus("सुन रही हूँ... बोलें ('YouTube खोल' या 'गाना निकाल')") }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(v: Float) {}
            override fun onBufferReceived(b: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onPartialResults(p: Bundle?) {}
            override fun onEvent(t: Int, p: Bundle?) {}
            override fun onError(e: Int) {
                if (!isRunning || isSpeaking) return
                when (e) {
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> { try { speechRecognizer?.cancel() } catch (_: Exception) {}; listenDelayed(1200) }
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> postStatus("माइक की परमिशन नहीं है!")
                    else -> listenDelayed(750)
                }
            }
            override fun onResults(r: Bundle?) {
                val list = r?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION) ?: arrayListOf<String>()
                if (list.isEmpty()) { listenDelayed(500); return }
                val (reply, matched) = SmartActionHelper.processCommandCandidates(this@TakluVoiceService, list)
                postStatus("सुना: \"${list.first()}\"\n-> $reply")
                if (matched) speak(reply) else listenDelayed(600)
            }
        })
    }

    private fun startListeningNow() {
        if (!isRunning || isSpeaking) return
        try { speechRecognizer?.startListening(recognizerIntent) } catch (e: Exception) { listenDelayed(1500) }
    }

    private fun listenDelayed(ms: Long) {
        if (!isRunning || isSpeaking) return
        mainHandler.postDelayed({ startListeningNow() }, ms)
    }

    override fun onDestroy() {
        isRunning = false
        mainHandler.removeCallbacksAndMessages(null)
        try { speechRecognizer?.destroy() } catch (_: Exception) {}
        try { tts?.stop(); tts?.shutdown() } catch (_: Exception) {}
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}

class MainActivity : AppCompatActivity() {
    private val REQ_PERMS = 1001
    private val REQ_DIRECT_MIC = 2002
    private lateinit var statusTv: TextView
    private lateinit var overlayBtn: Button
    private var localTts: TextToSpeech? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        localTts = TextToSpeech(this) { s ->
            if (s == TextToSpeech.SUCCESS) { localTts?.language = Locale("hi", "IN"); localTts?.setSpeechRate(1.08f) }
        }
        val scroll = ScrollView(this).apply { setBackgroundColor(Color.parseColor("#111022")); isFillViewport = true }
        val layout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL; setPadding(52, 68, 52, 68) }
        val title = TextView(this).apply { text = "स्मार्ट वॉइस असिस्टेंट"; textSize = 24f; setTextColor(Color.WHITE); gravity = Gravity.CENTER }
        val sub = TextView(this).apply {
            text = "बोलें: 'YouTube खोल', 'गाना निकाल', 'केसरिया गाना', या 'कॉल बाबूजी'"
            textSize = 14f; setTextColor(Color.parseColor("#CBD5E1")); gravity = Gravity.CENTER; setPadding(0, 16, 0, 28)
        }
        statusTv = TextView(this).apply {
            text = "तैयार! नीचे 'अभी बोलकर चलाएं' बटन दबाकर टेस्ट करें।"
            textSize = 14f; setTextColor(Color.parseColor("#FDE68A")); setBackgroundColor(Color.parseColor("#1E1B4B"))
            setPadding(36, 30, 36, 30); gravity = Gravity.CENTER
        }
        val directMicBtn = Button(this).apply {
            text = "अभी बोलकर चलाएं (100% पक्का)"; setBackgroundColor(Color.parseColor("#E11D48")); setTextColor(Color.WHITE); textSize = 15f
            setOnClickListener { openDirectGoogleMic() }
        }
        val startBtn = Button(this).apply {
            text = "बैकग्राउंड असिस्टेंट चालू करें"; setBackgroundColor(Color.parseColor("#7C3AED")); setTextColor(Color.WHITE)
            setOnClickListener { if (hasAllPerms()) startBgService() else ActivityCompat.requestPermissions(this@MainActivity, requiredPerms(), REQ_PERMS) }
        }
        val stopBtn = Button(this).apply {
            text = "बैकग्राउंड बंद करें"; setBackgroundColor(Color.parseColor("#334155")); setTextColor(Color.WHITE)
            setOnClickListener { stopService(Intent(this@MainActivity, TakluVoiceService::class.java)); statusTv.text = "बैकग्राउंड असिस्टेंट बंद हो गया।" }
        }
        overlayBtn = Button(this).apply { setTextColor(Color.WHITE); setOnClickListener { openOverlaySettings() } }
        val testRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        val testYtBtn = Button(this).apply {
            text = "टेस्ट YouTube"; setBackgroundColor(Color.parseColor("#B91C1C")); setTextColor(Color.WHITE)
            setOnClickListener { statusTv.text = SmartActionHelper.openYouTube(this@MainActivity) }
        }
        val testSongBtn = Button(this).apply {
            text = "टेस्ट गाना"; setBackgroundColor(Color.parseColor("#0F766E")); setTextColor(Color.WHITE)
            setOnClickListener { statusTv.text = SmartActionHelp
