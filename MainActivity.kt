package com.example.takluassistant

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.SearchManager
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
import android.provider.MediaStore
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import java.util.Locale

object SmartActionHelper {
    fun callContactByName(context: Context, spokenName: String): String? {
        try {
            val cursor = context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER
                ), null, null, null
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
        } catch (e: Exception) {
            return null
        }
        return null
    }

    fun openAppByName(context: Context, appName: String): Boolean {
        val pm = context.packageManager
        for (app in pm.getInstalledApplications(0)) {
            if (pm.getApplicationLabel(app).toString().contains(appName, true)) {
                pm.getLaunchIntentForPackage(app.packageName)?.let {
                    it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(it)
                    return true
                }
            }
        }
        return false
    }

    fun playSongOnYouTube(context: Context, songQuery: String) {
        val q = if (songQuery.isBlank()) "Arijit Singh hit Hindi song" else songQuery
        try {
            context.startActivity(Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH).apply {
                setPackage("com.google.android.youtube")
                putExtra(MediaStore.EXTRA_MEDIA_FOCUS, "vnd.android.cursor.item/*")
                putExtra(SearchManager.QUERY, q)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
        } catch (e: Exception) {
            context.startActivity(Intent(Intent.ACTION_VIEW,
                Uri.parse("https://www.youtube.com/results?search_query=${Uri.encode(q)}")
            ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
        }
    }
}

class TakluVoiceService : Service(), TextToSpeech.OnInitListener {
    private var speechRecognizer: SpeechRecognizer? = null
    private lateinit var recognizerIntent: Intent
    private var tts: TextToSpeech? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var isRunning = false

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
            .setContentTitle("जी सुनिए असिस्टेंट चालू है")
            .setContentText("बोलें: हेलो, YouTube ओपन, गाना लगा दो या कॉल बाबूजी")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            startForeground(101, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
        } else {
            startForeground(101, notif)
        }
        tts = TextToSpeech(this, this)
        setupRecognizer()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        listenDelayed(500)
        return START_STICKY
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale("hi", "IN")
            tts?.setSpeechRate(1.1f)
            tts?.setPitch(1.08f)
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) {}
                override fun onDone(id: String?) { listenDelayed(400) }
                @Deprecated("Deprecated in Java")
                override fun onError(id: String?) { listenDelayed(600) }
            })
            speak("जी सर, मैं तैयार हूँ! बताइए क्या काम है?")
        }
    }

    private fun speak(text: String) {
        val p = Bundle().apply { putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, "r") }
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, p, "r")
    }

    private fun setupRecognizer() {
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)
        recognizerIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
        }
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(p: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(v: Float) {}
            override fun onBufferReceived(b: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onError(e: Int) { if (isRunning) listenDelayed(800) }
            override fun onPartialResults(p: Bundle?) {}
            override fun onEvent(t: Int, p: Bundle?) {}
            override fun onResults(r: Bundle?) {
                val txt = r?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()?.lowercase(Locale.getDefault()) ?: ""
                if (txt.isNotBlank()) handleCommand(txt) else listenDelayed(500)
            }
        })
    }

    private fun listenDelayed(ms: Long) {
        if (!isRunning) return
        mainHandler.removeCallbacksAndMessages(null)
        mainHandler.postDelayed({
            try { speechRecognizer?.startListening(recognizerIntent) }
            catch (e: Exception) { listenDelayed(1500) }
        }, ms)
    }

    private fun handleCommand(cmd: String) {
        if (cmd.contains("हेलो") || cmd.contains("hello") || (cmd.contains("टकलू") && cmd.length < 15)) {
            speak("हां बोलिए सर! बताइए क्या काम है?"); return
        }
        if (cmd.contains("कॉल") || cmd.contains("call") || cmd.contains("फोन")) {
            val name = cmd.replace("हे टकलू", "").replace("कॉल", "").replace("call", "")
                .replace("फोन", "").replace("लगाओ", "").replace("करो", "").replace("को", "").trim()
            if (name.isNotBlank()) {
                val called = SmartActionHelper.callContactByName(this, name)
                if (called != null) speak("जी सर, अभी $called को कॉल लगा रही हूँ।")
                else speak("माफ़ कीजिए सर, $name कॉन्टैक्ट्स में नहीं मिला।")
                return
            }
        }
        if (cmd.contains("गाना") || cmd.contains("song") || cmd.contains("सॉन्ग")) {
            val q = cmd.replace("youtube", "").replace("यूट्यूब", "").replace("में", "")
                .replace("पर", "").replace("कोई", "").replace("एक", "").replace("बढ़िया", "")
                .replace("गाना", "").replace("लगा दो", "").replace("चलाओ", "").trim()
            speak("जी सर, अभी YouTube पर गाना लगा रही हूँ।")
            SmartActionHelper.playSongOnYouTube(this, q); return
        }
        if (cmd.contains("youtube") || cmd.contains("यूट्यूब")) {
            speak("जी सर, YouTube खोल रही हूँ।")
            SmartActionHelper.openAppByName(this, "YouTube"); return
        }
        if (cmd.contains("whatsapp") || cmd.contains("व्हाट्सएप") || cmd.contains("वाट्सएप")) {
            speak("जी सर, WhatsApp खोल रही हूँ।")
            SmartActionHelper.openAppByName(this, "WhatsApp"); return
        }
        if (cmd.contains("ओपन") || cmd.contains("open") || cmd.contains("खोल")) {
            val app = cmd.replace("ओपन", "").replace("open", "").replace("खोलो", "")
                .replace("खोलिए", "").replace("खोल", "").replace("करो", "").trim()
            if (app.isNotBlank() && SmartActionHelper.openAppByName(this, app))
                speak("जी सर, $app खोल रही हूँ।")
            else speak("सर, $app ऐप आपके फोन में नहीं मिला।")
            return
        }
        listenDelayed(500)
    }

    override fun onDestroy() {
        isRunning = false
        mainHandler.removeCallbacksAndMessages(null)
        speechRecognizer?.destroy()
        tts?.stop(); tts?.shutdown()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}

class MainActivity : AppCompatActivity() {
    private val reqCode = 1001
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#111022"))
            setPadding(60, 60, 60, 60)
        }
        val title = TextView(this).apply {
            text = "जी सुनिए — वॉइस असिस्टेंट"
            textSize = 22f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }
        val sub = TextView(this).apply {
            text = "\nबोलें: 'हेलो', 'YouTube ओपन', 'गाना लगा दो', या 'कॉल बाबूजी'\n"
            textSize = 14f
            setTextColor(Color.parseColor("#CBD5E1"))
            gravity = Gravity.CENTER
        }
        val startBtn = Button(this).apply {
            text = "▶ असिस्टेंट चालू करें"
            setBackgroundColor(Color.parseColor("#E11D48"))
            setTextColor(Color.WHITE)
            setOnClickListener {
                if (hasPerms()) startVoiceService()
                else ActivityCompat.requestPermissions(this@MainActivity, perms(), reqCode)
            }
        }
        val stopBtn = Button(this).apply {
            text = "⏹ असिस्टेंट बंद करें"
            setBackgroundColor(Color.parseColor("#334155"))
            setTextColor(Color.WHITE)
            setOnClickListener {
                stopService(Intent(this@MainActivity, TakluVoiceService::class.java))
                Toast.makeText(this@MainActivity, "असिस्टेंट बंद हो गया", Toast.LENGTH_SHORT).show()
            }
        }
        val lp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { setMargins(0, 24, 0, 0) }
        layout.addView(title); layout.addView(sub)
        layout.addView(startBtn, lp); layout.addView(stopBtn, lp)
        setContentView(layout)
    }

    private fun perms(): Array<String> {
        val l = mutableListOf(
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.READ_CONTACTS,
            Manifest.permission.CALL_PHONE
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) l.add(Manifest.permission.POST_NOTIFICATIONS)
        return l.toTypedArray()
    }

    private fun hasPerms() = perms().all {
        ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
    }

    private fun startVoiceService() {
        val i = Intent(this, TakluVoiceService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(i) else startService(i)
        Toast.makeText(this, "असिस्टेंट चालू हो गया! अब बोलें...", Toast.LENGTH_SHORT).show()
    }

    override fun onRequestPermissionsResult(rc: Int, p: Array<out String>, gr: IntArray) {
        super.onRequestPermissionsResult(rc, p, gr)
        if (rc == reqCode && hasPerms()) startVoiceService()
        else Toast.makeText(this, "कृपया माइक, कॉन्टैक्ट और कॉल की परमिशन दें", Toast.LENGTH_LONG).show()
    }
}
