package com.example.takluassistant

import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.*
import android.graphics.Color
import android.net.Uri
import android.os.*
import android.provider.*
import android.speech.*
import android.speech.tts.*
import android.view.Gravity
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import java.util.Locale

object SmartActionHelper {
    private val APPS = mapOf(
        "whatsapp" to "com.whatsapp", "व्हाट्सएप" to "com.whatsapp", "वाट्सएप" to "com.whatsapp",
        "instagram" to "com.instagram.android", "insta" to "com.instagram.android", "इंस्टाग्राम" to "com.instagram.android",
        "facebook" to "com.facebook.katana", "fb" to "com.facebook.katana", "फेसबुक" to "com.facebook.katana",
        "chrome" to "com.android.chrome", "क्रोम" to "com.android.chrome",
        "maps" to "com.google.android.apps.maps", "मैप" to "com.google.android.apps.maps",
        "spotify" to "com.spotify.music", "telegram" to "org.telegram.messenger",
        "paytm" to "net.one97.paytm", "phonepe" to "com.phonepe.app", "play store" to "com.android.vending"
    )
    private val YT = listOf("youtube", "you tube", "yutube", "yt", "यूट्यूब", "यू ट्यूब", "यूटूब", "युट्युब", "युट्यूब")
    private val SONG = listOf("गाना", "गाने", "gana", "gaana", "song", "music", "म्यूजिक", "गीत", "भजन", "बजाओ", "सुनाओ", "निकालो", "निकाल", "निकल")
    private val CALL = listOf("कॉल", "call", "फोन", "फ़ोन", "phone", "मिलाओ")
    private val OPEN = listOf("खोलो", "खोलिए", "खोल", "kholo", "khol", "ओपन", "open", "चालू", "launch")
    private val SKIP = setOf("टकलू","हे","you","tube","यू","ट्यूब","youtube","yt","यूट्यूब","युट्युब","गाना","गाने","gana","gaana","song","music","म्यूजिक","निकाल","निकालो","निकल","लगा","लगाओ","चला","चलाओ","बजा","बजाओ","सुना","सुनाओ","ओपन","open","खोल","खोलो","खोलिए","khol","kholo","कर","करो","दो","दे","कोई","एक","अच्छा","बढ़िया","सा","में","पर","का","की","के","मुझे","वाला","जी","जरा")

    fun openYT(c: Context): String {
        val i = c.packageManager.getLaunchIntentForPackage("com.google.android.youtube")
        return try {
            if (i != null) {
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                c.startActivity(i)
                "YouTube खोल रही हूँ।"
            } else {
                c.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://m.youtube.com")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                "ब्राउज़र में YouTube खोल रही हूँ।"
            }
        } catch (e: Exception) {
            "YouTube खोलने में रोक आई: ${e.localizedMessage}"
        }
    }

    fun playSong(c: Context, raw: String): String {
        val words = raw.lowercase(Locale.getDefault()).split(Regex("\\s+")).filter { it.isNotBlank() && it !in SKIP }
        val q = if (words.isNotEmpty()) words.joinToString(" ") else "Arijit Singh hit Hindi songs"
        val url = Uri.parse("https://www.youtube.com/results?search_query=${Uri.encode(q)}")
        return try {
            c.startActivity(Intent(Intent.ACTION_VIEW, url).setPackage("com.google.android.youtube").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            "YouTube पर '$q' निकाल रही हूँ।"
        } catch (e: Exception) {
            try {
                c.startActivity(Intent(Intent.ACTION_VIEW, url).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                "'$q' खोल रही हूँ।"
            } catch (e2: Exception) {
                "गाना खोलने में रोक आई: ऊपर दिखाएं परमिशन ON करें।"
            }
        }
    }

    private fun callName(c: Context, who: String): String? = try {
        c.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME, ContactsContract.CommonDataKinds.Phone.NUMBER),
            null, null, null
        )?.use {
            val ni = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val pi = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
            while (ni >= 0 && pi >= 0 && it.moveToNext()) {
                val n = it.getString(ni) ?: continue
                val p = it.getString(pi) ?: continue
                if (n.contains(who, true) || who.contains(n, true)) {
                    c.startActivity(Intent(Intent.ACTION_CALL, Uri.parse("tel:${Uri.encode(p)}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    return n
                }
            }
        }
        null
    } catch (e: Exception) {
        null
    }

    private fun openApp(c: Context, cmd: String): String? {
        val pm = c.packageManager
        for ((k, pkg) in APPS) {
            if (cmd.contains(k)) {
                pm.getLaunchIntentForPackage(pkg)?.let {
                    return try {
                        it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        c.startActivity(it)
                        "$k खोल रही हूँ।"
                    } catch (e: Exception) {
                        "$k नहीं खुला।"
                    }
                }
            }
        }
        var name = cmd
        for (w in OPEN) name = name.replace(w, " ")
        name = name.replace("करो", " ").replace("दो", " ").replace("ऐप", " ").trim()
        if (name.length < 2) return null
        for (a in pm.getInstalledApplications(0)) {
            val lbl = pm.getApplicationLabel(a).toString()
            if (lbl.contains(name, true)) {
                pm.getLaunchIntentForPackage(a.packageName)?.let {
                    return try {
                        it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        c.startActivity(it)
                        "$lbl खोल रही हूँ।"
                    } catch (e: Exception) {
                        "$lbl नहीं खुला।"
                    }
                }
            }
        }
        return null
    }

    fun run(c: Context, rawList: List<String>): Pair<String, Boolean> {
        val list = rawList.map { it.lowercase(Locale.getDefault()).trim() }.filter { it.isNotBlank() }
        if (list.isEmpty()) return "" to false
        for (s in list) {
            if (CALL.any { s.contains(it) }) {
                val who = s.split(Regex("\\s+")).filter { it !in setOf("हे","टकलू","कॉल","call","फोन","फ़ोन","phone","लगाओ","करो","को","मिलाओ") }.joinToString(" ").trim()
                if (who.isNotBlank()) return (callName(c, who)?.let { "$it को कॉल लगा रही हूँ।" } ?: "'$who' नंबर नहीं मिला।") to true
            }
        }
        for (s in list) if (SONG.any { s.contains(it) }) return playSong(c, s) to true
        for (s in list) if (YT.any { s.contains(it) }) return openYT(c) to true
        for (s in list) if (OPEN.any { s.contains(it) } || APPS.keys.any { s.contains(it) }) {
            openApp(c, s)?.let { return it to true }
        }
        val f = list.first()
        if (f.contains("हेलो") || f.contains("hello") || f.contains("नमस्ते")) return "हां बोलिए सर! क्या काम है?" to true
        return "समझ नहीं आया: '$f'" to false
    }
}

class TakluVoiceService : Service(), TextToSpeech.OnInitListener {
    companion object { var onStatus: ((String) -> Unit)? = null }
    private var sr: SpeechRecognizer? = null
    private lateinit var ri: Intent
    private var tts: TextToSpeech? = null
    private val h = Handler(Looper.getMainLooper())
    private var alive = false
    private var speaking = false
    private val resume = Runnable { speaking = false; listen() }

    override fun onCreate() {
        super.onCreate()
        alive = true
        if (Build.VERSION.SDK_INT >= 26) {
            getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel("tv", "Voice", NotificationManager.IMPORTANCE_LOW)
            )
        }
        val n = NotificationCompat.Builder(this, "tv")
            .setContentTitle("वॉइस असिस्टेंट चालू")
            .setContentText("बोलें: YouTube खोल या गाना निकाल")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setOngoing(true).build()
        try {
            if (Build.VERSION.SDK_INT >= 30) startForeground(101, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
            else startForeground(101, n)
        } catch (e: Exception) {
            post("सर्विस रुकी: ${e.localizedMessage}")
            stopSelf()
            return
        }
        tts = TextToSpeech(this, this)
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            post("Google Voice उपलब्ध नहीं है।")
            return
        }
        sr = SpeechRecognizer.createSpeechRecognizer(this)
        ri = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
        }
        sr?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(p: Bundle?) { post("सुन रही हूँ... बोलें") }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(v: Float) {}
            override fun onBufferReceived(b: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onPartialResults(p: Bundle?) {}
            override fun onEvent(t: Int, p: Bundle?) {}
            override fun onError(e: Int) {
                if (!alive || speaking) return
                if (e == 8) try { sr?.cancel() } catch (_: Exception) {}
                later(900)
            }
            override fun onResults(r: Bundle?) {
                val list = r?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION) ?: emptyList<String>()
                if (list.isEmpty()) { later(500); return }
                val (msg, ok) = SmartActionHelper.run(this@TakluVoiceService, list)
                post("सुना: ${list.first()}\n-> $msg")
                if (ok) say(msg) else later(600)
            }
        })
    }

    override fun onStartCommand(i: Intent?, f: Int, id: Int): Int {
        if (!Settings.canDrawOverlays(this)) post("ऊपर दिखाएं परमिशन ON करें।")
        later(700)
        return START_STICKY
    }

    override fun onInit(s: Int) {
        if (s == TextToSpeech.SUCCESS) {
            tts?.language = Locale("hi", "IN")
            tts?.setSpeechRate(1.08f)
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) { speaking = true }
                override fun onDone(id: String?) { speaking = false; h.removeCallbacks(resume); later(450) }
                @Deprecated("Deprecated in Java")
                override fun onError(id: String?) { speaking = false; h.removeCallbacks(resume); later(600) }
            })
            say("जी सर, मैं सुन रही हूँ!")
        } else later(600)
    }

    private fun post(m: String) { h.post { onStatus?.invoke(m) } }
    private fun say(t: String) {
        speaking = true
        try { sr?.cancel() } catch (_: Exception) {}
        val ok = tts?.speak(t, TextToSpeech.QUEUE_FLUSH, Bundle(), "u${System.currentTimeMillis()}")
        h.removeCallbacks(resume)
        h.postDelayed(resume, if (ok == TextToSpeech.SUCCESS) 5000L else 600L)
    }
    private fun listen() { if (alive && !speaking) try { sr?.startListening(ri) } catch (_: Exception) { later(1500) } }
    private fun later(ms: Long) { if (alive && !speaking) h.postDelayed({ listen() }, ms) }
    override fun onDestroy() {
        alive = false
        h.removeCallbacksAndMessages(null)
        try { sr?.destroy() } catch (_: Exception) {}
        try { tts?.stop(); tts?.shutdown() } catch (_: Exception) {}
        super.onDestroy()
    }
    override fun onBind(i: Intent?): IBinder? = null
}

class MainActivity : AppCompatActivity() {
    private lateinit var tv: TextView
    private lateinit var ovBtn: Button
    private var tts: TextToSpeech? = null

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        tts = TextToSpeech(this) { if (it == TextToSpeech.SUCCESS) tts?.language = Locale("hi", "IN") }
        val sv = ScrollView(this).apply { setBackgroundColor(Color.parseColor("#111022")); isFillViewport = true }
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL; setPadding(48, 64, 48, 64) }
        tv = TextView(this).apply {
            text = "तैयार! नीचे वाला लाल बटन दबाकर बोलें।"
            textSize = 15f; setTextColor(Color.parseColor("#FDE68A")); setBackgroundColor(Color.parseColor("#1E1B4B"))
            setPadding(32, 28, 32, 28); gravity = Gravity.CENTER
        }
        fun mkBtn(label: String, hex: String, fn: () -> Unit) = Button(this).apply {
            text = label; setBackgroundColor(Color.parseColor(hex)); setTextColor(Color.WHITE); setOnClickListener { fn() }
        }
        val lp = LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 20, 0, 0) }
        ovBtn = mkBtn("परमिशन: अन्य ऐप्स के ऊपर दिखाएं", "#D97706") {
            try { startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))) }
            catch (_: Exception) { Toast.makeText(this, "Settings से Display over other apps ON करें", Toast.LENGTH_LONG).show() }
        }
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val hlp = LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(6, 0, 6, 0) }
        row.addView(mkBtn("टेस्ट YouTube", "#B91C1C") { tv.text = SmartActionHelper.openYT(this) }, hlp)
        row.addView(mkBtn("टेस्ट गाना", "#0F766E") { tv.text = SmartActionHelper.playSong(this, "गाना निकाल") }, hlp)
        box.addView(TextView(this).apply { text = "स्मार्ट वॉइस असिस्टेंट"; textSize = 23f; setTextColor(Color.WHITE); gravity = Gravity.CENTER })
        box.addView(tv, lp)
        box.addView(mkBtn("अभी बोलकर चलाएं (100% पक्का)", "#E11D48") { directMic() }, lp)
        box.addView(ovBtn, lp)
        box.addView(mkBtn("बैकग्राउंड चालू करें", "#7C3AED") { if (okPerms()) startBg() else ActivityCompat.requestPermissions(this, perms(), 1) }, lp)
        box.addView(mkBtn("बैकग्राउंड बंद करें", "#334155") { stopService(Intent(this, TakluVoiceService::class.java)); tv.text = "बंद हो गया।" }, lp)
        box.addView(row, lp)
        sv.addView(box); setContentView(sv)
        TakluVoiceService.onStatus = { tv.text = it }
        refreshOv()
    }

    override fun onResume() { super.onResume(); refreshOv() }
    private fun refreshOv() {
        ovBtn.text = if (Settings.canDrawOverlays(this)) "ON: बैकग्राउंड YouTube चालू है" else "परमिशन दें: अन्य ऐप्स के ऊपर दिखाएं"
        ovBtn.setBackgroundColor(Color.parseColor(if (Settings.canDrawOverlays(this)) "#15803D" else "#D97706"))
    }
    private fun perms(): Array<String> = if (Build.VERSION.SDK_INT >= 33)
        arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.READ_CONTACTS, Manifest.permission.CALL_PHONE, Manifest.permission.POST_NOTIFICATIONS)
    else arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.READ_CONTACTS, Manifest.permission.CALL_PHONE)
    private fun okPerms() = perms().all { ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED }
    private fun startBg() {
        val i = Intent(this, TakluVoiceService::class.java)
        try { if (Build.VERSION.SDK_INT >= 26) startForegroundService(i) else startService(i); tv.text = "बैकग्राउंड चालू!" }
        catch (e: Exception) { tv.text = "दिक्कत: ${e.localizedMessage}" }
    }
    private fun directMic() {
        if (!okPerms()) { ActivityCompat.requestPermissions(this, perms(), 1); return }
        stopService(Intent(this, TakluVoiceService::class.java))
        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
            .putExtra(RecognizerIntent.EXTRA_PROMPT, "बोलें: YouTube खोल या गाना निकाल")
            .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
        try { @Suppress("DEPRECATION") startActivityForResult(i, 2) }
        catch (_: Exception) { Toast.makeText(this, "Google माइक नहीं मिला", Toast.LENGTH_LONG).show() }
    }
    @Deprecated("Deprecated in Java")
    override fun onActivityResult(rc: Int, res: Int, d: Intent?) {
        super.onActivityResult(rc, res, d)
        if (rc == 2 && res == RESULT_OK) {
            val m = d?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS) ?: emptyList<String>()
            if (m.isNotEmpty()) {
                val (r, _) = SmartActionHelper.run(this, m)
                tv.text = "सुना: ${m.first()}\n-> $r"
                tts?.speak(r, TextToSpeech.QUEUE_FLUSH, null, "d")
            }
        }
    }
    override fun onRequestPermissionsResult(rc: Int, p: Array<out String>, gr: IntArray) {
        super.onRequestPermissionsResult(rc, p, gr)
        if (rc == 1 && okPerms()) tv.text = "परमिशन मिल गईं! अब बोलें।"
        else Toast.makeText(this, "सभी परमिशन Allow करें", Toast.LENGTH_LONG).show()
    }
    override fun onDestroy() {
        TakluVoiceService.onStatus = null
        try { tts?.stop(); tts?.shutdown() } catch (_: Exception) {}
        super.onDestroy()
    }
}
