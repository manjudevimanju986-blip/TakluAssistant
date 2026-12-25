package com.example.takluassistant

import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.*
import android.provider.*
import android.speech.*
import android.speech.tts.*
import android.telephony.SmsManager
import android.view.Gravity
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object SmartActionHelper {
    private val APPS = mapOf(
        "whatsapp" to "com.whatsapp", "व्हाट्सएप" to "com.whatsapp", "वाट्सएप" to "com.whatsapp", "वटसप" to "com.whatsapp",
        "instagram" to "com.instagram.android", "insta" to "com.instagram.android", "इंस्टाग्राम" to "com.instagram.android", "इंस्टा" to "com.instagram.android",
        "facebook" to "com.facebook.katana", "fb" to "com.facebook.katana", "फेसबुक" to "com.facebook.katana",
        "chrome" to "com.android.chrome", "क्रोम" to "com.android.chrome",
        "maps" to "com.google.android.apps.maps", "मैप" to "com.google.android.apps.maps", "मैप्स" to "com.google.android.apps.maps",
        "spotify" to "com.spotify.music", "स्पॉटिफाई" to "com.spotify.music",
        "jiosaavn" to "com.jio.media.jiobeats", "सावन" to "com.jio.media.jiobeats",
        "telegram" to "org.telegram.messenger", "टेलीग्राम" to "org.telegram.messenger",
        "paytm" to "net.one97.paytm", "पेटीएम" to "net.one97.paytm",
        "phonepe" to "com.phonepe.app", "फोनपे" to "com.phonepe.app",
        "gpay" to "com.google.android.apps.nbu.paisa.user", "google pay" to "com.google.android.apps.nbu.paisa.user",
        "play store" to "com.android.vending", "प्ले स्टोर" to "com.android.vending"
    )
    private val ALIAS = mapOf(
        "बाबूजी" to listOf("babuji","papa","dad","father","pitaji"), "पापा" to listOf("papa","babuji","dad","father"),
        "पिताजी" to listOf("pitaji","papa","dad","father"), "मम्मी" to listOf("mummy","mom","maa","mother","ammi"),
        "माँ" to listOf("maa","mummy","mom"), "मां" to listOf("maa","mummy","mom"),
        "भाई" to listOf("bhai","bhaiya","bro","brother"), "भैया" to listOf("bhaiya","bhai","bro"),
        "दीदी" to listOf("didi","sis","sister"), "चाचा" to listOf("chacha","uncle"), "मामा" to listOf("mama","uncle"),
        "दादा" to listOf("dada","grandpa"), "दादी" to listOf("dadi","grandma"), "दोस्त" to listOf("dost","friend"),
        "घर" to listOf("ghar","home"), "जीजा" to listOf("jija"), "भाभी" to listOf("bhabhi"), "बॉस" to listOf("boss")
    )
    private val HITS = mapOf(
        "kesariya" to "BddP6PYo2gs", "केसरिया" to "BddP6PYo2gs", "apna bana le" to "ElZfdU54Cp8", "अपना बना ले" to "ElZfdU54Cp8",
        "tum hi ho" to "Umqb9KENgmk", "तुम ही हो" to "Umqb9KENgmk", "chaleya" to "VAdGW7QDJiU", "चलेया" to "VAdGW7QDJiU",
        "raataan" to "gvyUuxdRdR4", "रातां" to "gvyUuxdRdR4", "hanuman chalisa" to "AETFvQonfV8", "हनुमान चालीसा" to "AETFvQonfV8",
        "tere vaaste" to "X7WXHhokylc", "तेरे वास्ते" to "X7WXHhokylc"
    )
    private val C_MAP = mapOf(
        'क' to "k",'ख' to "k",'ग' to "g",'घ' to "g",'च' to "c",'छ' to "c",'ज' to "j",'झ' to "j",
        'ट' to "t",'ठ' to "t",'ड' to "d",'ढ' to "d",'ण' to "n",'त' to "t",'थ' to "t",'द' to "d",'ध' to "d",'न' to "n",
        'प' to "p",'फ' to "f",'ब' to "b",'भ' to "b",'म' to "m",'य' to "y",'र' to "r",'ल' to "l",'व' to "v",
        'श' to "s",'ष' to "s",'स' to "s",'ह' to "h",'ं' to "n",'ँ' to "n"
    )
    private val YT = listOf("youtube","you tube","yutube","yt","यूट्यूब","यू ट्यूब","यूटूब","युट्युब","युट्यूब")
    private val SONG = listOf("गाना","गाने","gana","gaana","gane","song","songs","सॉन्ग","music","म्यूजिक","गीत","भजन","चालीसा","आरती","वीडियो","video","बजाओ","बजा","सुनाओ","सुना","चलाओ","चला","play","प्ले","निकालो","निकाल","निकल")
    private val CALL = listOf("कॉल","call","फोन","फ़ोन","phone","मिलाओ","मिला","डायल","dial")
    private val OPEN = listOf("खोलो","खोलिए","खोल","kholo","khol","ओपन","open","चालू","launch","start","स्टार्ट")
    private val SKIP_SONG = setOf("टकलू","हे","ओरा","aura","ai","you","tube","यू","ट्यूब","youtube","yt","यूट्यूब","युट्युब","गाना","गाने","gana","gaana","gane","song","songs","सॉन्ग","music","म्यूजिक","निकाल","निकालो","निकल","लगा","लगाओ","चला","चलाओ","बजा","बजाओ","सुना","सुनाओ","play","प्ले","start","स्टार्ट","ओपन","open","खोल","खोलो","खोलिए","khol","kholo","कर","करो","दो","दे","कोई","एक","अच्छा","बढ़िया","सा","में","पर","का","की","के","मुझे","वाला","जी","जरा","चालू","अभी","सुनना","सुन","लगादो")
    private val SKIP_CALL = setOf("हे","टकलू","ओरा","aura","ai","कॉल","call","फोन","फ़ोन","phone","लगा","लगाओ","कर","करो","करके","दो","दे","मिला","मिलाओ","को","पर","का","की","के","नंबर","से","बात","कराओ","करवाओ","जरा","जी","अभी","डायल","dial","एक","प्लीज")

    private fun skel(s: String): String {
        val sb = StringBuilder()
        var i = 0
        val low = s.lowercase(Locale.getDefault()).replace("ph","f").replace("sh","s").replace("ch","c").replace("kh","k").replace("gh","g").replace("bh","b").replace("dh","d").replace("th","t").replace("zh","j")
        while (i < low.length) {
            val ch = low[i++]
            val out = C_MAP[ch] ?: when (ch) {
                'w' -> "v"; 'z' -> "j"; 'q' -> "k"
                in 'a'..'z' -> if (ch in "aeiou") "" else ch.toString()
                else -> ""
            }
            if (out.isNotEmpty() && (sb.isEmpty() || sb.last() != out[0])) sb.append(out)
        }
        return sb.toString()
    }

    private fun findContact(c: Context, rawWho: String): Pair<String, String>? {
        val who = rawWho.trim().lowercase(Locale.getDefault())
        if (who.isBlank()) return null
        val alias = ALIAS[who] ?: emptyList()
        val wSk = skel(who)
        var best: Pair<String, String>? = null
        var bestScore = 0
        try {
            c.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME, ContactsContract.CommonDataKinds.Phone.NUMBER),
                null, null, null
            )?.use {
                val ni = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val pi = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                while (ni >= 0 && pi >= 0 && it.moveToNext()) {
                    val name = it.getString(ni) ?: continue
                    val num = it.getString(pi) ?: continue
                    val nl = name.lowercase(Locale.getDefault())
                    val nSk = skel(nl)
                    val score = when {
                        nl == who -> 100
                        nl.contains(who) || who.contains(nl) -> 85
                        alias.any { a -> nl == a || nl.contains(a) } -> 80
                        wSk.length >= 2 && nSk == wSk -> 75
                        wSk.length >= 2 && nl.split(Regex("\\s+")).any { part -> skel(part) == wSk } -> 70
                        wSk.length >= 3 && (nSk.contains(wSk) || wSk.contains(nSk)) -> 55
                        else -> 0
                    }
                    if (score > bestScore) { bestScore = score; best = name to num }
                }
            }
        } catch (_: Exception) {}
        return best
    }

    private fun findVideoId(q: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            val u = URL("https://www.youtube.com/results?search_query=${Uri.encode(q)}&sp=EgIQAQ%3D%3D")
            conn = (u.openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000; readTimeout = 6000; requestMethod = "GET"
                setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36")
                setRequestProperty("Accept-Language", "hi-IN,hi;q=0.9,en-US;q=0.8")
            }
            val re1 = Regex("\"videoRenderer\"\\s*:\\s*\\{\\s*\"videoId\"\\s*:\\s*\"([a-zA-Z0-9_-]{11})\"")
            val re2 = Regex("\"watchEndpoint\"\\s*:\\s*\\{\\s*\"videoId\"\\s*:\\s*\"([a-zA-Z0-9_-]{11})\"")
            val buf = CharArray(32768)
            var tail = ""
            var fb: String? = null
            var total = 0
            conn.inputStream.bufferedReader().use { r ->
                while (total < 1800000) {
                    val n = r.read(buf); if (n <= 0) break; total += n
                    val chunk = tail + String(buf, 0, n)
                    re1.find(chunk)?.groupValues?.get(1)?.let { return it }
                    if (fb == null) fb = re2.find(chunk)?.groupValues?.get(1)
                    tail = if (chunk.length > 200) chunk.takeLast(200) else chunk
                }
            }
            fb
        } catch (_: Exception) { null } finally { try { conn?.disconnect() } catch (_: Exception) {} }
    }

    private fun launchVid(c: Context, vid: String): Boolean {
        val list = listOf(
            Intent(Intent.ACTION_VIEW, Uri.parse("vnd.youtube:$vid")).setPackage("com.google.android.youtube"),
            Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/watch?v=$vid")).setPackage("com.google.android.youtube"),
            Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/watch?v=$vid"))
        )
        for (i in list) try { i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); c.startActivity(i); return true } catch (_: Exception) {}
        return false
    }

    fun playSong(c: Context, raw: String, onDone: ((String) -> Unit)? = null): String {
        val low = raw.lowercase(Locale.getDefault())
        if (low.contains("spotify") || low.contains("स्पॉटिफाई")) {
            val q = low.replace("spotify","").replace("स्पॉटिफाई","").split(Regex("\\s+")).filter { it.isNotBlank() && it !in SKIP_SONG }.joinToString(" ")
            return try {
                c.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("spotify:search:${Uri.encode(q.ifBlank { "hindi hit" })}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                "Spotify पर चला रही हूँ।"
            } catch (_: Exception) { "Spotify नहीं मिला।" }
        }
        val words = low.split(Regex("\\s+")).filter { it.isNotBlank() && it !in SKIP_SONG }
        val base = if (words.isNotEmpty()) words.joinToString(" ") else listOf("Kesariya Arijit Singh","Apna Bana Le","Chaleya Jawan","Raataan Lambiyan").random()
        val keepRaw = listOf("भजन","चालीसा","आरती","रामायण","न्यूज़","news","कहानी","वीडियो","video","कॉमेडी","song").any { base.contains(it) }
        val q = if (keepRaw) base else "$base song"
        val appCtx = c.applicationContext
        val mh = Handler(Looper.getMainLooper())
        Thread {
            val vid = findVideoId(q) ?: HITS.entries.firstOrNull { base.contains(it.key) }?.value ?: HITS.values.random()
            mh.post {
                val ok = launchVid(appCtx, vid) || try {
                    appCtx.startActivity(Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH).apply {
                        setPackage("com.google.android.youtube")
                        putExtra(MediaStore.EXTRA_MEDIA_FOCUS, "vnd.android.cursor.item/*")
                        putExtra(SearchManager.QUERY, q)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }); true
                } catch (_: Exception) { false }
                onDone?.invoke(if (ok) "गाना चालू हो गया: $q" else "YouTube चालू नहीं हुआ: ऊपर दिखाएं परमिशन ON करें।")
            }
        }.start()
        return "YouTube पर '$q' चला रही हूँ..."
    }

    fun openYT(c: Context): String = try {
        val i = c.packageManager.getLaunchIntentForPackage("com.google.android.youtube")
        if (i != null) { c.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)); "YouTube खोल रही हूँ।" }
        else { c.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://m.youtube.com")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); "ब्राउज़र में YouTube खोल रही हूँ।" }
    } catch (_: Exception) { "YouTube खोलने में रोक आई।" }

    private fun dial(c: Context, name: String, num: String): String = try {
        val act = if (ContextCompat.checkSelfPermission(c, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED) Intent.ACTION_CALL else Intent.ACTION_DIAL
        c.startActivity(Intent(act, Uri.parse("tel:${Uri.encode(num)}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        "$name को कॉल लगा रही हूँ।"
    } catch (_: Exception) { "कॉल नहीं लग पाई।" }

    @Suppress("DEPRECATION")
    private fun sendMsg(c: Context, whoRaw: String, body: String, sms: Boolean): String {
        val digits = whoRaw.replace(Regex("\\D"), "")
        val found = if (digits.length >= 10) whoRaw to digits else findContact(c, whoRaw)
        val phone = found?.second?.replace(Regex("[^+\\d]"), "") ?: ""
        val label = found?.first ?: whoRaw
        if (sms) {
            if (phone.isNotBlank() && body.isNotBlank() && ContextCompat.checkSelfPermission(c, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED) {
                return try {
                    val sm = if (Build.VERSION.SDK_INT >= 31) c.getSystemService(SmsManager::class.java) else SmsManager.getDefault()
                    val parts = sm?.divideMessage(body) ?: arrayListOf(body)
                    sm?.sendMultipartTextMessage(phone, null, parts, null, null)
                    "$label को SMS भेज दिया है।"
                } catch (_: Exception) { "SMS नहीं भेजा जा सका।" }
            }
            return try {
                c.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(phone)}")).putExtra("sms_body", body).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                "$label के लिए SMS तैयार है।"
            } catch (_: Exception) { "SMS ऐप नहीं खुला।" }
        }
        val d = phone.replace(Regex("\\D"), "")
        val wa = when { d.length == 10 -> "91$d"; d.length == 11 && d.startsWith("0") -> "91${d.drop(1)}"; else -> d }
        val url = if (wa.length >= 10) "https://api.whatsapp.com/send?phone=$wa&text=${Uri.encode(body)}" else "https://api.whatsapp.com/send?text=${Uri.encode(body)}"
        for (pkg in listOf("com.whatsapp", "com.whatsapp.w4b", null)) {
            try {
                val i = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (pkg != null) i.setPackage(pkg)
                c.startActivity(i)
                return if (wa.length >= 10) "$label की WhatsApp चैट खुल गई, बस Send दबाएं।" else "WhatsApp खुल गया, नाम चुनकर Send दबाएं।"
            } catch (_: Exception) {}
        }
        return "WhatsApp नहीं मिला।"
    }

    private fun setTorch(c: Context, on: Boolean): String = try {
        val cm = c.getSystemService(CameraManager::class.java)
        val id = cm.cameraIdList.firstOrNull { cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true }
        if (id != null) { cm.setTorchMode(id, on); if (on) "फ्लैशलाइट चालू कर दी।" else "फ्लैशलाइट बंद कर दी।" } else "इस फोन में फ्लैशलाइट नहीं मिली।"
    } catch (_: Exception) { "फ्लैशलाइट बदलने में दिक्कत आई।" }

    private fun volume(c: Context, cmd: String): String {
        val am = c.getSystemService(AudioManager::class.java)
        return try {
            when {
                cmd.contains("फुल") || cmd.contains("full") || cmd.contains("ज्यादा") -> { am.setStreamVolume(AudioManager.STREAM_MUSIC, am.getStreamMaxVolume(AudioManager.STREAM_MUSIC), AudioManager.FLAG_SHOW_UI); "आवाज़ फुल कर दी।" }
                cmd.contains("बढ़ा") || cmd.contains("तेज") || cmd.contains("up") -> { am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI); am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_RAISE, 0); "आवाज़ बढ़ा दी।" }
                cmd.contains("कम") || cmd.contains("धीमी") || cmd.contains("down") -> { am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI); am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_LOWER, 0); "आवाज़ कम कर दी।" }
                cmd.contains("अनम्यूट") || cmd.contains("रिंग") || cmd.contains("unmute") -> { am.ringerMode = AudioManager.RINGER_MODE_NORMAL; "फोन रिंग मोड पर कर दिया।" }
                else -> { am.setStreamVolume(AudioManager.STREAM_MUSIC, 0, AudioManager.FLAG_SHOW_UI); "आवाज़ म्यूट कर दी।" }
            }
        } catch (_: Exception) { "साउंड मोड बदलने के लिए DND परमिशन दें।" }
    }

    private fun alarmOrTimer(c: Context, cmd: String): String {
        val nums = Regex("\\d+").findAll(cmd).map { it.value.toInt() }.toList()
        if (nums.isEmpty()) return "कितने बजे या कितने मिनट का लगाना है, फिर बोलें।"
        return try {
            if (cmd.contains("टाइमर") || cmd.contains("timer")) {
                val sec = if (cmd.contains("सेकंड") || cmd.contains("second")) nums[0] else nums[0] * 60
                c.startActivity(Intent(AlarmClock.ACTION_SET_TIMER).putExtra(AlarmClock.EXTRA_LENGTH, sec).putExtra(AlarmClock.EXTRA_SKIP_UI, false).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                "${nums[0]} ${if (cmd.contains("सेकंड")) "सेकंड" else "मिनट"} का टाइमर लगा रही हूँ।"
            } else {
                var hr = nums[0]; val min = if (nums.size > 1) nums[1].coerceIn(0, 59) else 0
                if ((cmd.contains("शाम") || cmd.contains("रात") || cmd.contains("दोपहर") || cmd.contains("pm")) && hr < 12) hr += 12
                if (cmd.contains("सुबह") && hr == 12) hr = 0
                hr = hr.coerceIn(0, 23)
                c.startActivity(Intent(AlarmClock.ACTION_SET_ALARM).putExtra(AlarmClock.EXTRA_HOUR, hr).putExtra(AlarmClock.EXTRA_MINUTES, min).putExtra(AlarmClock.EXTRA_SKIP_UI, false).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                "$hr:$min का अलार्म सेट कर रही हूँ।"
            }
        } catch (_: Exception) { "घड़ी ऐप नहीं मिला।" }
    }

    private fun openApp(c: Context, cmd: String): String? {
        val pm = c.packageManager
        for ((k, pkg) in APPS) if (cmd.contains(k)) pm.getLaunchIntentForPackage(pkg)?.let {
            return try { c.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); "$k खोल रही हूँ।" } catch (_: Exception) { null }
        }
        var name = cmd
        for (w in OPEN) name = name.replace(w, " ")
        name = name.replace("करो"," ").replace("कर"," ").replace("दो"," ").replace("ऐप"," ").replace("app"," ").trim()
        if (name.length < 2) return null
        val nSk = skel(name)
        for (a in pm.getInstalledApplications(0)) {
            val lbl = pm.getApplicationLabel(a).toString()
            if (lbl.contains(name, true) || (nSk.length >= 3 && skel(lbl) == nSk)) {
                pm.getLaunchIntentForPackage(a.packageName)?.let {
                    return try { c.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); "$lbl खोल रही हूँ।" } catch (_: Exception) { null }
                }
            }
        }
        return null
    }

    fun run(c: Context, rawList: List<String>, onDone: ((String) -> Unit)? = null): Pair<String, Boolean> {
        val list = rawList.map { it.lowercase(Locale.getDefault()).trim() }.filter { it.isNotBlank() }
        if (list.isEmpty()) return "" to false
        for (s in list) {
            if (s.contains("बैटरी") || s.contains("battery") || s.contains("चार्ज")) {
                val bi = c.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
          
