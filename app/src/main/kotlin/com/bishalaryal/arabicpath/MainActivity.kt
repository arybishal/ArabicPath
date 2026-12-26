package com.bishalaryal.arabicpath

import android.app.Activity
import android.app.Dialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.MediaRecorder
import android.media.MediaPlayer
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.RecognitionListener
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.spec.GCMParameterSpec
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.*

val GREEN = Color.parseColor("#22B573"); val GREENDARK = Color.parseColor("#178A56")
val GREENSOFT = Color.parseColor("#DCF5E8"); val INK = Color.parseColor("#232D28")
val MUTED = Color.parseColor("#6E7D76"); val BORDER = Color.parseColor("#E8EEEB")
val YELLOW = Color.parseColor("#FFC53D"); val ORANGE = Color.parseColor("#FF963C")
val RED = Color.parseColor("#FF5A5F"); val TEAL = Color.parseColor("#2BB3B0")
val SAND = Color.parseColor("#F2C98C"); val WHITE = Color.WHITE

data class Phrase(val ar: String, val roman: String, val ne: String, val tip: String = "", val neSpeak: String = "")
data class AudioStep(val text: String, val lang: String, val pitch: Float, val gapAfter: Long, val itemIdx: Int, val status: String)
data class Lesson(val title: String, val unit: String, val items: List<Phrase>)

val NUMBER_CATS = listOf("1–100" to "1-100", "101–200" to "101-200", "201–300" to "201-300",
    "301–400" to "301-400", "401–500" to "401-500", "Big · 1,000 & 10,000" to "big")
val LESSONS = listOf(
    Lesson("Greetings & Basics", "Unit 1 · Survival", listOf(
        Phrase("مرحبا", "Marhaba", "नमस्ते / Hello", "'Mar' soft, then 'haba'."),
        Phrase("السلام عليكم", "As-salamu alaykum", "शान्ति तपाईंसँग होस्", "Slow: as-sa-LA-mu a-LAY-kum."),
        Phrase("شكرا لك", "Shukran lak", "धन्यवाद", "'Sh' like Nepali श, then soft 'kran'."),
        Phrase("من فضلك", "Min fadlak", "कृपया", "'Fad' with teeth on lower lip."),
        Phrase("آسف", "Aasif", "माफ गर्नुहोस्", "Long 'aa' at start."))),
    Lesson("Yes, No & Help", "Unit 1 · Survival", listOf(
        Phrase("نعم", "Na'am", "हो / Yes", "Small stop in the middle: na-'am."),
        Phrase("لا", "La", "होइन / No", "Short and clear."),
        Phrase("لا أفهم", "La afham", "म बुझ्दिनँ", "'Af-ham', h from throat."),
        Phrase("ساعدني", "Sa'idni", "मलाई मद्दत गर्नुहोस्", "'Sa' long, then 'idni'."),
        Phrase("أين الحمام؟", "Ayna al-hammam?", "शौचालय कहाँ छ?", "'Ayna' = where."))),
    Lesson("At the Shop", "Unit 2 · Daily Life", listOf(
        Phrase("كم السعر؟", "Kam as-si'r?", "कति हो? / मूल्य कति?", "'Kam' = how much."),
        Phrase("أريد ماء", "Uridu ma'", "मलाई पानी चाहियो", "'Uridu' = I want."),
        Phrase("غالي جدا", "Ghali jiddan", "धेरै महँगो", "'Gh' deep in throat, like gargling."),
        Phrase("أريد هذا", "Uridu hadha", "मलाई यो चाहियो", "'Hadha' = this."),
        Phrase("شكرا، هذا كل شيء", "Shukran, hadha kullu shay'", "धन्यवाद, यति नै हो", "Polite closing at shop."))),
    Lesson("Numbers & Money", "Unit 2 · Daily Life", listOf(
        Phrase("واحد", "Wahid", "एक / १", "'Wa-hid'."),
        Phrase("اثنان", "Ithnan", "दुई / २", "'Th' tongue between teeth."),
        Phrase("خمسة", "Khamsa", "पाँच / ५", "'Kh' like Nepali ख, rougher."),
        Phrase("عشرة", "Ashara", "दश / १०", "'A-sha-ra'."),
        Phrase("كم المجموع؟", "Kam al-majmu'?", "जम्मा कति भयो?", "Ask total at counter."))),
    Lesson("Work & Boss", "Unit 3 · Work", listOf(
        Phrase("أنا جاهز", "Ana jahiz", "म तयार छु", "'Ana' = I."),
        Phrase("متى نبدأ؟", "Mata nabda'?", "कहिले सुरु गर्ने?", "'Mata' = when."),
        Phrase("انتهيت", "Intahaytu", "मैले सकेँ", "'In-ta-hay-tu'."),
        Phrase("أحتاج إجازة", "Ahtaju ijaza", "मलाई बिदा चाहियो", "'Ijaza' = leave."),
        Phrase("غدا إن شاء الله", "Ghadan in sha Allah", "भोलि, भगवानले चाहेमा", "Common Gulf reply."))),
    Lesson("Taxi & Directions", "Unit 3 · Work", listOf(
        Phrase("إلى أين؟", "Ila ayn?", "कहाँ जाने?", "Driver will ask this."),
        Phrase("إلى اليمين", "Ila al-yamin", "दायाँतिर", "'Yamin' = right."),
        Phrase("إلى اليسار", "Ila al-yasar", "बायाँतिर", "'Yasar' = left."),
        Phrase("قف هنا", "Qif huna", "यहाँ रोक्नुहोस्", "'Qif' deep q sound."),
        Phrase("كم الأجرة؟", "Kam al-ujra?", "भाडा कति?", "'Ujra' = fare."))),
    Lesson("Food & Drink", "Unit 4 · Daily Life", listOf(
        Phrase("أنا جائع", "Ana ja'i'", "मलाई भोक लाग्यो", "'Ja-i' with stop."),
        Phrase("بدون سكر", "Bidun sukkar", "चिनी बिना", "'Bidun' = without."),
        Phrase("قليل من الملح", "Qalil min al-milh", "थोरै नुन", "'Qalil' = a little."),
        Phrase("لذيذ", "Ladhidh", "मिठो छ", "'Dh' tongue between teeth."),
        Phrase("الفاتورة من فضلك", "Al-fatura min fadlak", "बिल दिनुहोस् कृपया", "'Fatura' = bill."))),
    Lesson("Time & Days", "Unit 4 · Daily Life", listOf(
        Phrase("اليوم", "Al-yawm", "आज", "'Yawm' = day."),
        Phrase("غدا", "Ghadan", "भोलि", "'Gha' deep throat."),
        Phrase("الآن", "Al-an", "अहिले", "Long 'aa'."),
        Phrase("في الصباح", "Fi as-sabah", "बिहान", "'Sabah' = morning."),
        Phrase("في الليل", "Fi al-layl", "राति", "'Layl' = night."))),
    Lesson("Health & Hospital", "Unit 5 · Important", listOf(
        Phrase("أنا مريض", "Ana marid", "म बिरामी छु", "'Marid' = sick."),
        Phrase("عندي ألم هنا", "Indi alam huna", "मलाई यहाँ दुख्छ", "Point while saying 'huna'."),
        Phrase("أحتاج طبيب", "Ahtaju tabib", "मलाई डाक्टर चाहियो", "'Tabib' = doctor."),
        Phrase("أين المستشفى؟", "Ayna al-mustashfa?", "अस्पताल कहाँ छ?", "'Mustashfa' = hospital."),
        Phrase("أنا بخير الآن", "Ana bi-khayr al-an", "म अहिले ठीक छु", "'Bi-khayr' = fine."))),
    Lesson("Phone & Room", "Unit 5 · Important", listOf(
        Phrase("ما رقمك؟", "Ma raqmak?", "तपाईंको नम्बर के हो?", "'Raqm' = number."),
        Phrase("اتصل بي", "Ittasil bi", "मलाई फोन गर्नुहोस्", "'Ittasil' = call."),
        Phrase("أين الغرفة؟", "Ayna al-ghurfa?", "कोठा कहाँ छ?", "'Ghurfa' = room."),
        Phrase("المفتاح من فضلك", "Al-miftah min fadlak", "साँचो दिनुहोस् कृपया", "'Miftah' = key."),
        Phrase("إلى اللقاء", "Ila al-liqa'", "फेरि भेटौंला / बिदा", "Polite goodbye."))),
    Lesson("Family & People", "Unit 6 · People", listOf(
        Phrase("عائلتي في نيبال", "A'ilati fi Nibal", "मेरो परिवार नेपालमा छ", "'A'ila' = family."),
        Phrase("أمي", "Ummi", "मेरी आमा", "'Umm' = mother."),
        Phrase("أبي", "Abi", "मेरा बुबा", "'Ab' = father."),
        Phrase("عندي أخ", "Indi akh", "मेरो दाजु/भाइ छ", "'Akh' = brother."),
        Phrase("أنا متزوج", "Ana mutazawwij", "म विवाहित छु", "For male speaker."))),
    Lesson("Weather & Routine", "Unit 6 · People", listOf(
        Phrase("الجو حار اليوم", "Al-jaww harr al-yawm", "आज मौसम तातो छ", "'Harr' = hot."),
        Phrase("أستيقظ مبكرا", "Astayqizu mubakkiran", "म बिहानै उठ्छु", "'Mubakkiran' = early."),
        Phrase("أذهب إلى العمل", "Adhhabu ila al-amal", "म काममा जान्छु", "'Amal' = work."),
        Phrase("أعود في المساء", "A'udu fi al-masa'", "म बेलुका फर्कन्छु", "'Masa' = evening."),
        Phrase("أنا تعبان", "Ana ta'ban", "म थाकेको छु", "'Ta'ban' = tired."))
    )
)


class MascotView(ctx: android.content.Context) : View(ctx) {
    override fun onDraw(c: android.graphics.Canvas) {
        super.onDraw(c); val w = width.toFloat(); val h = height.toFloat()
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        paint.color = SAND
        // small side ears (camel, not bear)
        c.drawOval(android.graphics.RectF(w*0.08f, h*0.30f, w*0.24f, h*0.46f), paint)
        c.drawOval(android.graphics.RectF(w*0.76f, h*0.30f, w*0.92f, h*0.46f), paint)
        paint.color = Color.parseColor("#FFB3A7")
        c.drawOval(android.graphics.RectF(w*0.13f, h*0.34f, w*0.21f, h*0.43f), paint)
        c.drawOval(android.graphics.RectF(w*0.79f, h*0.34f, w*0.87f, h*0.43f), paint)
        paint.color = SAND; c.drawCircle(w/2, h*0.48f, w*0.36f, paint)
        // head tuft
        paint.color = Color.parseColor("#D9A45B")
        c.drawCircle(w*0.44f, h*0.13f, w*0.07f, paint); c.drawCircle(w*0.54f, h*0.11f, w*0.08f, paint)
        c.drawCircle(w*0.62f, h*0.15f, w*0.06f, paint)
        paint.color = Color.parseColor("#FFF3D6")
        // longer camel muzzle
        c.drawOval(android.graphics.RectF(w*0.28f, h*0.52f, w*0.72f, h*0.88f), paint)
        paint.color = INK
        c.drawCircle(w*0.38f, h*0.44f, w*0.045f, paint); c.drawCircle(w*0.62f, h*0.44f, w*0.045f, paint)
        c.drawCircle(w*0.45f, h*0.64f, w*0.025f, paint); c.drawCircle(w*0.55f, h*0.64f, w*0.025f, paint)
        paint.style = android.graphics.Paint.Style.STROKE; paint.strokeWidth = w*0.03f; paint.strokeCap = android.graphics.Paint.Cap.ROUND
        c.drawArc(android.graphics.RectF(w*0.40f, h*0.58f, w*0.60f, h*0.78f), 20f, 140f, false, paint)
        paint.style = android.graphics.Paint.Style.FILL; paint.color = GREEN
        c.drawRoundRect(android.graphics.RectF(w*0.24f, h*0.84f, w*0.76f, h*0.98f), h*0.07f, h*0.07f, paint)
    }
}
class PathLineView(ctx: android.content.Context, val points: List<Pair<Float,Float>>) : View(ctx) {
    override fun onDraw(c: android.graphics.Canvas) {
        super.onDraw(c)
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = BORDER; style = android.graphics.Paint.Style.STROKE
            strokeWidth = 10f * resources.displayMetrics.density; strokeCap = android.graphics.Paint.Cap.ROUND }
        for (i in 0 until points.size - 1) c.drawLine(points[i].first, points[i].second, points[i+1].first, points[i+1].second, paint)
    }
}
class MainActivity : Activity(), TextToSpeech.OnInitListener {
    var screen = "learn"; lateinit var root: FrameLayout; lateinit var content: LinearLayout
    var store = JSONObject(); var tts: TextToSpeech? = null; var ttsReady = false
    var lessonIdx = 0; var itemIdx = 0; var selected = -1; var answered = false
    var speakScore = -1; var favFilter = "All"; var vocabCat = "All"; var vocabQuery = ""
    var audioLesson = 0; var audioItem = 0; var audioRepeat = 0; var audioPlaying = false; var handsFree = true
    var repeatCount = 3; var numberCat = 0; var audioPaused = false; var audioSteps: List<AudioStep> = emptyList()
    var audioStepIdx = 0; var audioGen = 0; var activeAudioKey = ""; var currentTtsId = ""; var nepaliWarned = false
    var pausedBundled = false; var waitingGap = false; val rowPlayBtns = mutableMapOf<String, Button>()
    var statusTv: TextView? = null; var arTv: TextView? = null; var subTv: TextView? = null
    var countTv: TextView? = null; var progBar: ProgressBar? = null; var mainPlayBtn: Button? = null
    val handler = Handler(Looper.getMainLooper())
    val history = mutableListOf<String>(); var scrollView: ScrollView? = null
    val scrollPos = mutableMapOf<String, Int>(); var navigatingBack = false
    val appVersion = "0.4.1"
    var recorder: MediaRecorder? = null; var recordFile: File? = null; var recording = false

    fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    fun lp(top: Int = 0, bottom: Int = 0) = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(top); bottomMargin = dp(bottom) }
    fun bg(color: Int, radius: Int, edge: Int = 0): GradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE; setColor(color); cornerRadius = dp(radius).toFloat()
        if (color == WHITE) setStroke(dp(1), BORDER)
        if (edge != 0) setStroke(dp(2), edge)
    }
    fun tv(text: String, size: Float = 15f, bold: Boolean = false, color: Int = INK): TextView = TextView(this).apply {
        this.text = text; textSize = size * 0.78f; setTextColor(color)
        typeface = if (bold && size >= 16f) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        setLineSpacing(0f, 1.15f)
    }
    fun materialIcon(name: String, tint: Int, sizeDp: Int = 20): android.graphics.drawable.Drawable? {
        val id = resources.getIdentifier(name, "drawable", packageName)
        if (id == 0) return null
        val d = getDrawable(id)?.mutate() ?: return null
        d.setTint(tint); d.setBounds(0, 0, dp(sizeDp), dp(sizeDp)); return d
    }
    fun btn(rawText: String, fill: Int = GREEN, fg: Int = WHITE, h: Int = 48, click: () -> Unit): Button = Button(this).apply {
        // Material Symbols (filled, rounded) instead of emoji/text icons in UI chrome.
        val text = rawText.replace(Regex("^[\\u2190-\\u2BFF\\uD83C-\\uDBFF\\uDC00-\\uDFFF\\uFE0F\\u25B6\\u23F8\\u2699\\u2764\\u2665\\u2661\\s]+"), "").trim()
            .ifEmpty { rawText.trim() }
        this.text = text; textSize = 13.5f; setTextColor(fg); isAllCaps = false
        typeface = Typeface.DEFAULT_BOLD; background = bg(fill, 28)
        stateListAnimator = null; minHeight = dp(h); setOnClickListener { click() }
        contentDescription = text
        val lower = text.lowercase()
        val iconName = when {
            lower.contains("play") || lower.contains("listen") || lower.contains("resume") -> "ic_m_play"
            lower.contains("pause") -> "ic_m_pause"
            lower.contains("audio") || lower.contains("hands-free") -> "ic_m_headphones"
            lower.contains("vocabulary") -> "ic_m_book"
            lower.contains("conversation ai") || lower.contains("api settings") -> "ic_m_bot"
            lower.contains("conversation") -> "ic_m_chat"
            lower.contains("voice") || lower.contains("speak") || lower.contains("record") -> "ic_m_mic"
            lower.contains("search") -> "ic_m_search"
            lower.contains("settings") || lower.contains("update") -> "ic_m_settings"
            lower.contains("download") -> "ic_m_download"
            lower.contains("send") -> "ic_m_send"
            lower.contains("check") || lower.contains("test model") -> "ic_m_check"
            lower.contains("load") || lower.contains("refresh") || lower.contains("again") -> "ic_m_refresh"
            lower.contains("save") -> "ic_m_favorite"
            else -> null
        }
        if (iconName != null) {
            compoundDrawablePadding = dp(8)
            setCompoundDrawables(materialIcon(iconName, fg), null, null, null)
        }
    }
    fun card(fill: Int = WHITE, radius: Int = 20, pad: Int = 14): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; background = bg(fill, radius)
        setPadding(dp(pad), dp(pad), dp(pad), dp(pad))
    }
    fun row(): LinearLayout = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
    fun add(parent: LinearLayout, v: View, top: Int = 0) { parent.addView(v, lp(top)) }
    fun toast(msg: String) { Toast.makeText(this, msg, Toast.LENGTH_LONG).show() }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b); load(); repeatCount = store.optInt("repeatCount", 3).coerceIn(2, 3)
        root = FrameLayout(this); root.setBackgroundColor(WHITE); setContentView(root)
        root.setOnApplyWindowInsetsListener { v, insets ->
            v.setPadding(0, insets.systemWindowInsetTop, 0, insets.systemWindowInsetBottom); insets }
        root.requestApplyInsets()
        tts = TextToSpeech(this, this)
        if (store.optBoolean("autoUpdate", true)) checkForUpdate(false)
        show("learn")
    }
    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val r = tts?.setLanguage(Locale("ar", "AE"))
            ttsReady = r != TextToSpeech.LANG_MISSING_DATA && r != TextToSpeech.LANG_NOT_SUPPORTED
                try {
                    val offline = tts?.voices?.firstOrNull { v ->
                        v.locale.language == "ar" && !v.isNetworkConnectionRequired }
                    if (offline != null) tts?.voice = offline
                } catch (e: Exception) {}
            tts?.setSpeechRate(0.75f)
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) {}
                override fun onError(id: String?) { if (id == currentTtsId) scheduleNextStep(audioGen, 300) }
                override fun onDone(id: String?) { if (id == currentTtsId) scheduleNextStep(audioGen, audioSteps.getOrNull(audioStepIdx)?.gapAfter ?: 600) }
            })
        }
    }
    override fun onDestroy() { stopAudio(); tts?.shutdown(); handler.removeCallbacksAndMessages(null); super.onDestroy() }

    fun load() {
        val f = File(filesDir, "store.json")
        store = if (f.exists()) try { JSONObject(f.readText()) } catch (e: Exception) { JSONObject() } else JSONObject()
        if (!store.has("xp")) { store.put("xp", 0); store.put("hearts", 5); store.put("done", JSONArray())
            store.put("favs", JSONArray()); store.put("streak", 0); store.put("lastDay", "") }
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        if (store.optString("lastDay") != today) {
            val cal = Calendar.getInstance(); cal.add(Calendar.DAY_OF_YEAR, -1)
            val yesterday = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
            store.put("streak", if (store.optString("lastDay") == yesterday) store.optInt("streak") + 1 else 1)
            store.put("lastDay", today); save()
        }
    }
    fun save() { File(filesDir, "store.json").writeText(store.toString()) }
    fun doneSet(): MutableSet<Int> { val s = mutableSetOf<Int>(); val a = store.optJSONArray("done") ?: JSONArray()
        for (i in 0 until a.length()) s.add(a.optInt(i)); return s }
    fun favSet(): MutableSet<String> { val s = mutableSetOf<String>(); val a = store.optJSONArray("favs") ?: JSONArray()
        for (i in 0 until a.length()) s.add(a.optString(i)); return s }
    fun toggleFav(key: String) { val s = favSet(); if (s.contains(key)) s.remove(key) else s.add(key)
        store.put("favs", JSONArray(s.toList())); save() }
    var bundledPlayer: MediaPlayer? = null
    fun md5Hex(text: String): String {
        val d = java.security.MessageDigest.getInstance("MD5").digest(text.toByteArray())
        return d.joinToString("") { "%02x".format(it) }.substring(0, 16)
    }
    fun speakArabic(text: String, id: String = "word") {
        startSteps(listOf(AudioStep(text, "ar", 1.0f, 0, -1, "Playing Arabic")), "single")
    }
    fun nepaliText(p: Phrase): String =
        (if (p.neSpeak.isNotEmpty()) p.neSpeak else p.ne).substringBefore(" /").trim()
    fun itemSteps(p: Phrase, idx: Int, pitch: Float = 1.0f, withTranslation: Boolean = true): List<AudioStep> {
        val steps = mutableListOf<AudioStep>()
        for (r in 1..repeatCount)
            steps.add(AudioStep(p.ar, "ar", pitch, if (r < repeatCount) 700 else 900, idx, "Arabic $r of $repeatCount"))
        if (withTranslation)
            steps.add(AudioStep(nepaliText(p), "ne", 1.0f, if (handsFree) 1200 else 700, idx, "Nepali translation"))
        return steps
    }
    fun selectionKey() = "sel:$audioLesson:$numberCat"
    fun fullSteps(fromItem: Int): List<AudioStep> {
        val items = audioItems(); if (items.isEmpty()) return emptyList()
        val start = fromItem.coerceIn(0, items.size - 1)
        if (audioLesson <= -2) {
            // Conversation: two speakers play the whole Arabic dialogue 2-3 times, then Nepali translation.
            val steps = mutableListOf<AudioStep>()
            for (r in 1..repeatCount) for ((i, p) in items.withIndex())
                steps.add(AudioStep(p.ar, "ar", if (p.tip == "You") 1.12f else 0.88f,
                    if (i < items.size - 1) 550 else 900, i, "Conversation Arabic $r of $repeatCount · ${p.tip}"))
            for ((i, p) in items.withIndex())
                steps.add(AudioStep(nepaliText(p), "ne", 1.0f, 700, i, "Nepali translation · ${p.tip}"))
            return steps
        }
        if (!handsFree) return itemSteps(items[start], start)
        return (start until items.size).flatMap { itemSteps(items[it], it) }
    }
    fun startSteps(steps: List<AudioStep>, key: String) {
        if (steps.isEmpty()) return
        audioGen++; try { bundledPlayer?.release() } catch (e: Exception) {}; bundledPlayer = null
        try { tts?.stop() } catch (e: Exception) {}
        audioSteps = steps; audioStepIdx = 0; activeAudioKey = key
        audioPlaying = true; audioPaused = false; pausedBundled = false
        playStep()
    }
    fun playStep() {
        waitingGap = false
        if (audioStepIdx >= audioSteps.size) { finishAudio(); return }
        val step = audioSteps[audioStepIdx]; val gen = audioGen
        if (step.itemIdx >= 0) audioItem = step.itemIdx
        updateAudioUi(step.status)
        if (step.lang == "ar") {
            try {
                val afd = assets.openFd("audio/" + md5Hex(step.text) + ".mp3")
                val mp = MediaPlayer(); bundledPlayer = mp; pausedBundled = false
                mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length); afd.close()
                if (step.pitch != 1.0f) mp.playbackParams = mp.playbackParams.setPitch(step.pitch)
                mp.setOnCompletionListener {
                    try { it.release() } catch (e: Exception) {}
                    if (bundledPlayer === it) bundledPlayer = null
                    scheduleNextStep(gen, step.gapAfter)
                }
                mp.setOnErrorListener { _, _, _ -> scheduleNextStep(gen, 300); true }
                mp.prepare(); mp.start(); return
            } catch (e: Exception) { /* no bundled file: phone Arabic voice below, labelled in UI */ }
        }
        // Phone voice: Nepali translation always, Arabic only where no bundled file exists.
        val locale = if (step.lang == "ne") Locale("ne", "NP") else Locale("ar", "AE")
        val r = tts?.setLanguage(locale) ?: TextToSpeech.ERROR
        if (!ttsReady || r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
            if (step.lang == "ne" && !nepaliWarned) { nepaliWarned = true
                toast("Nepali voice not installed on this phone, so translation is shown as text only. Install Nepali TTS in phone Settings to hear it.") }
            if (step.lang == "ar") toast("Arabic voice not ready on this phone for this item.")
            scheduleNextStep(gen, 400); return
        }
        tts?.setPitch(step.pitch); tts?.setSpeechRate(if (step.lang == "ne") 0.9f else 0.75f)
        currentTtsId = "step-$gen-$audioStepIdx"
        tts?.speak(step.text, TextToSpeech.QUEUE_FLUSH, null, currentTtsId)
    }
    fun scheduleNextStep(gen: Int, gap: Long) {
        if (gen == audioGen) waitingGap = true
        handler.postDelayed({
            if (gen == audioGen && audioPlaying && !audioPaused) { audioStepIdx++; playStep() }
        }, gap)
    }
    fun finishAudio() {
        val wasSelection = activeAudioKey.startsWith("sel:")
        audioPlaying = false; audioPaused = false; activeAudioKey = ""; pausedBundled = false
        updateAudioUi("Finished")
        if (wasSelection && handsFree && audioLesson >= 0 && audioLesson < LESSONS.size - 1) {
            audioLesson++; audioItem = 0
            if (screen == "audio") show("audio")
            startSteps(fullSteps(0), selectionKey())
        } else if (wasSelection) toast("Audio finished. Great work!")
    }
    fun pauseAudio() {
        if (!audioPlaying || audioPaused) return
        audioPaused = true
        val mp = bundledPlayer
        if (mp != null) { try { if (mp.isPlaying) { mp.pause(); pausedBundled = true } } catch (e: Exception) {} }
        if (!pausedBundled) { audioGen++; try { tts?.stop() } catch (e: Exception) {}
            if (waitingGap) { audioStepIdx++; waitingGap = false } }
        updateAudioUi("Paused")
    }
    fun resumeAudio() {
        if (!audioPlaying || !audioPaused) return
        audioPaused = false
        val mp = bundledPlayer
        if (pausedBundled && mp != null) {
            pausedBundled = false
            try { mp.start(); updateAudioUi(audioSteps.getOrNull(audioStepIdx)?.status ?: "Playing"); return }
            catch (e: Exception) { bundledPlayer = null }
        }
        playStep()
    }
    fun stopAudio() {
        audioGen++; audioPlaying = false; audioPaused = false; activeAudioKey = ""; pausedBundled = false
        try { bundledPlayer?.release() } catch (e: Exception) {}; bundledPlayer = null
        try { tts?.stop() } catch (e: Exception) {}
        updateAudioUi("Stopped")
    }
    fun toggleSteps(steps: () -> List<AudioStep>, key: String) {
        if (audioPlaying && activeAudioKey == key) { if (audioPaused) resumeAudio() else pauseAudio() }
        else startSteps(steps(), key)
    }
    fun togglePhraseRow(p: Phrase, key: String, withTranslation: Boolean = true) =
        toggleSteps({ itemSteps(p, -1, 1.0f, withTranslation) }, key)
    fun playPauseLabel(key: String): String = when {
        audioPlaying && activeAudioKey == key && !audioPaused -> "Pause"
        audioPlaying && activeAudioKey == key && audioPaused -> "Resume"
        else -> "Play" }
    fun updateAudioUi(status: String? = null) {
        runOnUiThread {
            if (status != null) statusTv?.text = status
            mainPlayBtn?.let { b ->
                val label = playPauseLabel(selectionKey()); b.text = label
                b.setCompoundDrawables(materialIcon(if (label == "Pause") "ic_m_pause" else "ic_m_play", WHITE), null, null, null) }
            for ((key, b) in rowPlayBtns) {
                val label = playPauseLabel(key); b.text = label
                b.setCompoundDrawables(materialIcon(if (label == "Pause") "ic_m_pause" else "ic_m_play", WHITE), null, null, null)
            }
            if (screen == "audio") {
                val items = audioItems(); val p = items.getOrNull(audioItem.coerceIn(0, maxOf(0, items.size - 1)))
                if (p != null) {
                    arTv?.text = p.ar
                    subTv?.text = (if (p.tip.isNotEmpty()) p.tip + " · " else "") + "${p.roman} · ${p.ne}"
                    countTv?.text = "${audioItem + 1} of ${items.size}"
                    progBar?.max = items.size; progBar?.progress = audioItem + 1
                }
            }
        }
    }

    fun show(s: String) {
        rowPlayBtns.clear(); statusTv = null; arTv = null; subTv = null; countTv = null; progBar = null; mainPlayBtn = null
        scrollView?.let { scrollPos[screen] = it.scrollY }
        if (!navigatingBack && s != screen && history.lastOrNull() != screen) history.add(screen)
        navigatingBack = false; screen = s; root.removeAllViews()
        val scroll = ScrollView(this); scrollView = scroll; scroll.setBackgroundColor(WHITE)
        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(100)) }
        scroll.addView(content); root.addView(scroll)
        when (s) {
            "learn" -> learnScreen(); "lesson" -> lessonScreen(); "speak" -> speakScreen()
            "audio" -> audioScreen(); "saved" -> savedScreen(); "more" -> moreScreen(); "vocab" -> vocabScreen(); "ai" -> aiChatScreen(); "aisettings" -> aiSettingsScreen()
            else -> learnScreen()
        }
        scroll.post { scroll.scrollTo(0, scrollPos[s] ?: 0) }
        root.addView(bottomNav(), FrameLayout.LayoutParams(-1, dp(58)).apply {
            gravity = Gravity.BOTTOM; leftMargin = dp(16); rightMargin = dp(16); bottomMargin = dp(12) })
    }
    fun goBack() {
        if (history.isEmpty()) { if (screen != "learn") { navigatingBack = true; show("learn") } else finish(); return }
        navigatingBack = true; show(history.removeAt(history.size - 1))
    }
    override fun onBackPressed() { goBack() }
    fun bottomNav(): LinearLayout {
        val nav = row().apply { background = bg(INK, 32); setPadding(dp(10), dp(6), dp(10), dp(6)) }
        val items = listOf("learn" to "Learn", "vocab" to "Words", "audio" to "Audio", "ai" to "Talk", "saved" to "Saved", "more" to "Settings")
        val icons = listOf("ic_m_home", "ic_m_book", "ic_m_headphones", "ic_m_chat", "ic_m_favorite", "ic_m_settings")
        for ((i, pair) in items.withIndex()) {
            val sel = screen == pair.first || (pair.first == "learn" && (screen == "lesson" || screen == "speak"))
            val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                setOnClickListener { if (screen != pair.first) show(pair.first) }
                contentDescription = pair.second }
            val circle = FrameLayout(this).apply { if (sel) background = bg(WHITE, 999) }
            val icon = ImageView(this).apply {
                setImageResource(resources.getIdentifier(icons[i], "drawable", packageName))
                setColorFilter(if (sel) INK else WHITE); contentDescription = pair.second }
            circle.addView(icon, FrameLayout.LayoutParams(dp(20), dp(20), Gravity.CENTER))
            col.addView(circle, LinearLayout.LayoutParams(dp(34), dp(34)))
            col.addView(tv(pair.second, 11f, true, WHITE).apply { gravity = Gravity.CENTER })
            nav.addView(col, LinearLayout.LayoutParams(0, dp(46), 1f))
        }
        return nav
    }
    fun topBar() {
        val r = row().apply { gravity = Gravity.CENTER_VERTICAL }
        r.addView(tv("Streak ${store.optInt("streak")}", 16.5f, true, ORANGE), LinearLayout.LayoutParams(0, -2, 1f))
        r.addView(tv("XP ${store.optInt("xp")}", 16.5f, true, Color.parseColor("#B8860B")).apply { gravity = Gravity.CENTER },
            LinearLayout.LayoutParams(0, -2, 1f))
        r.addView(tv("♥ ${store.optInt("hearts")}", 16.5f, true, RED).apply { gravity = Gravity.END },
            LinearLayout.LayoutParams(0, -2, 1f))
        add(content, r); r.layoutParams = LinearLayout.LayoutParams(-1, dp(48))
    }
    fun mascotBubble(text: String): LinearLayout {
        val r = row()
        r.addView(MascotView(this).apply { contentDescription = "Sathi the camel" },
            LinearLayout.LayoutParams(dp(64), dp(64)).apply { rightMargin = dp(12) })
        val bubble = card(WHITE, 18, 12); bubble.setPadding(dp(16), dp(12), dp(16), dp(12)); bubble.addView(tv(text, 17.6f))
        r.addView(bubble, LinearLayout.LayoutParams(0, -2, 1f)); return r
    }

    fun learnScreen() {
        topBar()
        val done = doneSet(); val current = (0 until LESSONS.size).firstOrNull { !done.contains(it) } ?: LESSONS.size - 1
        val banner = card(GREEN, 20, 16)
        banner.addView(tv(LESSONS[current].unit.uppercase(), 12.9f, true, WHITE))
        banner.addView(tv(LESSONS[current].title, 23.5f, true, WHITE), lp(4))
        add(content, banner, 14); banner.layoutParams = LinearLayout.LayoutParams(-1, dp(76))
        add(content, mascotBubble("Namaste! Start"), 14)
        add(content, tv("Unit 1 · Survival path", 15.3f, true, GREENDARK), 20)
        val screenW = resources.displayMetrics.widthPixels - dp(40)
        // One offset per lesson (12 lessons). Indexing is modulo-guarded so adding
        // lessons can never crash the home screen again (v0.4.0 crash: 10 offsets, 12 lessons).
        val offsetDp = listOf(0, -70, 40, -70, 40, -70, 40, -70, 40, -70, 40, -70)
        fun offsetFor(i: Int) = offsetDp[i % offsetDp.size]
        val rowH = dp(78); val nodeSize = dp(54)
        val points = LESSONS.indices.map { i -> Pair(screenW / 2f + dp(offsetFor(i)), (i * rowH + nodeSize / 2).toFloat()) }
        val path = FrameLayout(this)
        path.addView(PathLineView(this, points), FrameLayout.LayoutParams(-1, rowH * LESSONS.size))
        for ((i, lesson) in LESSONS.withIndex()) {
            val isDone = done.contains(i); val isCurrent = i == current && !isDone
            val locked = i > current && !isDone
            val node = tv(if (isDone) "✓" else if (isCurrent) "★" else "${i + 1}", 20f, true,
                if (locked) MUTED else WHITE).apply {
                gravity = Gravity.CENTER
                background = bg(if (locked) BORDER else GREEN, 999, if (isCurrent) YELLOW else 0)
                contentDescription = lesson.title
                setOnClickListener {
                    if (locked) toast("Finish the earlier lesson first.")
                    else { lessonIdx = i; itemIdx = 0; selected = -1; answered = false; show("lesson") }
                } }
            path.addView(node, FrameLayout.LayoutParams(nodeSize, nodeSize).apply {
                leftMargin = (screenW / 2 + dp(offsetFor(i)) - nodeSize / 2); topMargin = i * rowH })
            val labelCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            labelCol.addView(tv(lesson.title, 18.8f, !locked, if (locked) MUTED else INK).apply {
                maxLines = 2 })
            labelCol.addView(tv("Lesson ${i + 1} · 5 phrases", 15.3f, false, MUTED).apply {
                maxLines = 2 })
            val nodeCx = screenW / 2 + dp(offsetFor(i))
            var labelLeft = if (offsetFor(i) <= 0) nodeCx + nodeSize / 2 + dp(14) else dp(0)
            var labelW = if (offsetFor(i) <= 0) screenW - labelLeft else nodeCx - nodeSize / 2 - dp(14)
            if (labelW < dp(175)) { // flip to open side so full label stays inside padding
                if (offsetFor(i) <= 0) { labelW = nodeCx - nodeSize / 2 - dp(14); labelLeft = dp(0) }
                else { labelLeft = nodeCx + nodeSize / 2 + dp(14); labelW = screenW - labelLeft }
            }
            path.addView(labelCol, FrameLayout.LayoutParams(labelW.coerceAtLeast(dp(80)), -2).apply {
                leftMargin = labelLeft; topMargin = i * rowH + dp(10) })
        }
        add(content, path, 16)
        add(content, btn("📚  Vocabulary · 5,000-word library", GREEN, WHITE) { show("vocab") }, 10)
        add(content, btn("🤖  Conversation AI", INK, WHITE) { show("ai") }, 10)
        add(content, btn("🎧  Hands-free Audio Class", TEAL, WHITE) { show("audio") }, 10)
    }
    fun progressHeader() {
        val r = row()
        r.addView(btn("✕", WHITE, MUTED, 40) { goBack() }, LinearLayout.LayoutParams(dp(34), dp(34)).apply { rightMargin = dp(12) })
        val bar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = LESSONS[lessonIdx].items.size; progress = itemIdx
            progressTintList = android.content.res.ColorStateList.valueOf(GREEN) }
        r.addView(bar, LinearLayout.LayoutParams(0, dp(14), 1f).apply { rightMargin = dp(12) })
        r.addView(tv("♥ ${store.optInt("hearts")}", 15f, true, RED))
        add(content, r)
    }
    fun favHeart(key: String): ImageView {
        val fav = favSet().contains(key)
        return ImageView(this).apply {
            setImageDrawable(materialIcon("ic_m_favorite", if (fav) RED else MUTED, 26))
            scaleType = ImageView.ScaleType.CENTER
            contentDescription = "Save to favourites"
            setOnClickListener { toggleFav(key); show(screen) } }
    }
    fun lessonScreen() {
        val lesson = LESSONS[lessonIdx]; val p = lesson.items[itemIdx]
        progressHeader()
        add(content, tv(lesson.title, 15.3f, true, GREENDARK), 16)
        add(content, tv("What does this mean?", 25.9f, true), 8)
        val cardFrame = FrameLayout(this).apply { background = bg(GREENSOFT, 24) }
        val card = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(16), dp(20), dp(16)) }
        cardFrame.addView(card, FrameLayout.LayoutParams(-1, -1))
        cardFrame.addView(favHeart("$lessonIdx:$itemIdx"),
            FrameLayout.LayoutParams(dp(48), dp(48), Gravity.TOP or Gravity.END).apply {
                topMargin = dp(6); rightMargin = dp(6) })
        card.addView(tv(p.ar, 65.9f, true).apply { gravity = Gravity.CENTER; setLineSpacing(dp(16).toFloat(), 1f); includeFontPadding = true }, lp(0))
        card.addView(tv(p.roman, 20f, true, GREENDARK).apply { gravity = Gravity.CENTER }, lp(8))
        val listenRow = row()
        val listenKey = "lesson:$lessonIdx:$itemIdx"
        val listenBtn = btn(playPauseLabel(listenKey), GREEN, WHITE, 48) {
            togglePhraseRow(p, listenKey, withTranslation = false) }
        rowPlayBtns[listenKey] = listenBtn
        listenRow.addView(listenBtn, LinearLayout.LayoutParams(dp(150), dp(48)))
        card.addView(listenRow, lp(12))
        add(content, cardFrame, 20); cardFrame.layoutParams = LinearLayout.LayoutParams(-1, dp(190))
        val options = mutableListOf(p.ne)
        var j = 1
        while (options.size < 3) { val other = LESSONS[(lessonIdx + j) % LESSONS.size].items[(itemIdx + j) % 5].ne
            if (!options.contains(other)) options.add(other); j++ }
        val shuffled = options.shuffled(Random((lessonIdx * 100 + itemIdx).toLong()))
        for ((oi, opt) in shuffled.withIndex()) {
            val isSel = selected == oi
            val fill = if (answered && opt == p.ne) GREENSOFT else if (isSel) GREENSOFT else WHITE
            val edge = if (isSel || (answered && opt == p.ne)) GREEN else 0
            val b = btn(opt, fill, INK, 60) { if (!answered) { selected = oi; show("lesson") } }
            b.background = bg(fill, 18, edge); b.textSize = 17f; b.setPadding(dp(18), 0, dp(18), 0); b.gravity = Gravity.CENTER_VERTICAL or Gravity.START
            b.setPadding(dp(18), 0, dp(18), 0)
            add(content, b, 12)
        }
        if (answered) {
            val correct = selected >= 0 && shuffled[selected] == p.ne
            val fb = card(if (correct) GREENSOFT else Color.parseColor("#FFE3E4"), 20, 16)
            fb.addView(tv(if (correct) "✓ Correct! +10 XP" else "Not quite. Correct: ${p.ne}", 16f, true,
                if (correct) GREENDARK else RED))
            if (p.tip.isNotEmpty()) fb.addView(tv("Tip: ${p.tip}", 13f, false, MUTED), lp(6))
            add(content, fb, 16)
            add(content, btn(if (itemIdx < lesson.items.size - 1) "Continue" else "Finish lesson") {
                if (itemIdx < lesson.items.size - 1) { itemIdx++; selected = -1; answered = false; show("lesson") }
                else { val d = doneSet(); d.add(lessonIdx); store.put("done", JSONArray(d.toList()))
                    store.put("xp", store.optInt("xp") + 20); save(); toast("Lesson done! +20 XP"); show("learn") }
            }, 14)
            add(content, btn("🎤  Say it out loud", WHITE, GREENDARK, 52) { speakScore = -1; show("speak") }, 10)
        } else {
            add(content, btn("CHECK", if (selected >= 0) GREEN else BORDER, if (selected >= 0) WHITE else MUTED) {
                if (selected < 0) { toast("Choose one answer first."); return@btn }
                answered = true
                if (shuffled[selected] == p.ne) store.put("xp", store.optInt("xp") + 10)
                else store.put("hearts", maxOf(0, store.optInt("hearts") - 1))
                save(); show("lesson")
            }, 20)
            add(content, tv("+10 XP for correct answer", 12f, false, MUTED).apply { gravity = Gravity.CENTER }, 10)
        }
    }
    fun speakScreen() {
        val p = LESSONS[lessonIdx].items[itemIdx]
        progressHeader()
        add(content, tv("Say it out loud", 24f, true), 16)
        val r = row()
        r.addView(MascotView(this), LinearLayout.LayoutParams(dp(72), dp(72)).apply { rightMargin = dp(12) })
        val bubble = card(WHITE, 20, 16)
        bubble.addView(tv(p.ar, 34f, true).apply { gravity = Gravity.CENTER })
        bubble.addView(tv(p.roman, 15f, true, GREENDARK).apply { gravity = Gravity.CENTER }, lp(4))
        r.addView(bubble, LinearLayout.LayoutParams(0, -2, 1f))
        add(content, r, 16)
        add(content, tv("${p.ne}", 16f, true).apply { gravity = Gravity.CENTER }, 14)
        val speakKey = "speak:$lessonIdx:$itemIdx"
        val speakBtn = btn(playPauseLabel(speakKey), GREEN, WHITE, 52) {
            togglePhraseRow(p, speakKey, withTranslation = false) }
        rowPlayBtns[speakKey] = speakBtn
        add(content, speakBtn, 14)
        if (speakScore >= 0) {
            val ring = tv("$speakScore%\n${if (speakScore >= 80) "Great try!" else if (speakScore >= 50) "Good, keep going" else "Try again slowly"}",
                26f, true, GREENDARK).apply { gravity = Gravity.CENTER; background = bg(GREENSOFT, 999) }
            val wrap = row(); wrap.gravity = Gravity.CENTER
            wrap.addView(ring, LinearLayout.LayoutParams(dp(150), dp(150)))
            add(content, wrap, 18)
        }
        if (p.tip.isNotEmpty()) {
            val tip = card(Color.parseColor("#FFF3D6"), 20, 16)
            tip.addView(tv("Mouth tip", 13f, true, Color.parseColor("#B8860B")))
            tip.addView(tv(p.tip, 14f), lp(4)); add(content, tip, 16)
        }
        val mic = tv(if (recording) "■" else "🎤", 36f, true, WHITE).apply {
            gravity = Gravity.CENTER; background = bg(if (recording) RED else GREEN, 999)
            contentDescription = "Tap and speak"
            setOnClickListener { startSpeaking(p) } }
        val wrap2 = row(); wrap2.gravity = Gravity.CENTER
        wrap2.addView(mic, LinearLayout.LayoutParams(dp(96), dp(96)))
        add(content, wrap2, 22)
        add(content, tv("Tap and speak Arabic", 13f, false, MUTED).apply { gravity = Gravity.CENTER }, 8)
        add(content, btn("Record & compare instead", WHITE, GREENDARK, 52) { toggleRecord() }, 16)
        if (recordFile?.exists() == true && !recording)
            add(content, btn("▶  Play my voice", TEAL, WHITE, 52) {
                try { MediaPlayer().apply { setDataSource(recordFile!!.absolutePath); prepare(); start() } }
                catch (e: Exception) { toast("Could not play recording.") } }, 10)
    }
    fun normalizeAr(s: String): String = s.replace(Regex("[\\u064B-\\u0652\\u0640]"), "")
        .replace("أ", "ا").replace("إ", "ا").replace("آ", "ا").replace("ة", "ه").trim()
    fun scoreSpeech(heard: String, target: String): Int {
        val a = normalizeAr(heard); val b = normalizeAr(target)
        if (a.isEmpty() || b.isEmpty()) return 0
        val dpArr = Array(a.length + 1) { IntArray(b.length + 1) }
        for (i in 0..a.length) dpArr[i][0] = i
        for (j in 0..b.length) dpArr[0][j] = j
        for (i in 1..a.length) for (j in 1..b.length) {
            val cost = if (a[i - 1] == b[j - 1]) 0 else 1
            dpArr[i][j] = minOf(dpArr[i - 1][j] + 1, dpArr[i][j - 1] + 1, dpArr[i - 1][j - 1] + cost)
        }
        val dist = dpArr[a.length][b.length]
        return maxOf(0, (100.0 * (1.0 - dist.toDouble() / maxOf(a.length, b.length))).toInt())
    }
    fun startSpeaking(p: Phrase) {
        try {
            val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-AE")
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                putExtra(RecognizerIntent.EXTRA_PROMPT, p.roman) }
            startActivityForResult(i, 400)
        } catch (e: Exception) { toast("Speech recognition not available. Use Record & compare.") }
    }
    fun toggleRecord() {
        if (recording) {
            try { recorder?.stop() } catch (e: Exception) {}
            recorder?.release(); recorder = null; recording = false; show("speak"); return
        }
        if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(android.Manifest.permission.RECORD_AUDIO), 401); return
        }
        try {
            recordFile = File(cacheDir, "myvoice.m4a")
            recorder = MediaRecorder().apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setOutputFile(recordFile!!.absolutePath); prepare(); start() }
            recording = true; show("speak"); toast("Recording… tap ■ to stop")
        } catch (e: Exception) { toast("Recording failed: ${e.message}") }
    }

    fun roleplayScenes(): List<JSONObject> {
        return try {
            val arr = JSONObject(assets.open("roleplay.json").bufferedReader().readText()).optJSONArray("scenes") ?: JSONArray()
            (0 until arr.length()).map { arr.getJSONObject(it) }
        } catch (e: Exception) { emptyList() }
    }
    fun audioItems(): List<Phrase> {
        if (audioLesson >= 0) return LESSONS[audioLesson].items
        if (audioLesson <= -2) {
            val scene = roleplayScenes().getOrNull(-audioLesson - 2) ?: return emptyList()
            val lines = scene.optJSONArray("lines") ?: JSONArray()
            return (0 until lines.length()).map { val o = lines.getJSONObject(it)
                Phrase(o.optString("ar"), o.optString("roman"), o.optString("ne"), o.optString("speaker")) }
        }
        return try {
            val arr = JSONObject(assets.open("numbers.json").bufferedReader().readText()).optJSONArray("numbers") ?: JSONArray()
            val cat = NUMBER_CATS[numberCat].second
            (0 until arr.length()).map { arr.getJSONObject(it) }
                .filter { it.optString("cat") == cat }
                .map { o -> Phrase(o.optString("ar"), o.optString("roman"),
                    "${o.optInt("n")} · ${o.optString("ne")} · ${o.optString("en")}", "", o.optString("ne")) }
        } catch (e: Exception) { emptyList() }
    }
    fun audioTitle(): String = when {
        audioLesson >= 0 -> "Lesson ${audioLesson + 1} · ${LESSONS[audioLesson].title}"
        audioLesson == -1 -> "Numbers ${NUMBER_CATS[numberCat].first}"
        else -> roleplayScenes().getOrNull(-audioLesson - 2)?.let { it.optString("icon") + " " + it.optString("title") } ?: "Conversation" }
    fun pickerRow(parent: LinearLayout, label: String, selected: Boolean, key: String,
                  select: () -> Unit, play: () -> Unit) {
        val r = row(); r.background = bg(if (selected) GREENSOFT else WHITE, 16)
        r.setPadding(dp(12), dp(6), dp(6), dp(6))
        val labelTv = tv(label, 14f, selected).apply { setOnClickListener { select() } }
        r.addView(labelTv, LinearLayout.LayoutParams(0, -2, 1f))
        val b = btn(playPauseLabel(key), GREEN, WHITE, 44) { play() }
        rowPlayBtns[key] = b
        r.addView(b, LinearLayout.LayoutParams(dp(104), dp(44)))
        parent.addView(r, lp(8))
    }
    fun audioScreen() {
        add(content, tv("Audio Class", 26f, true))
        add(content, tv("Arabic $repeatCount times · short gap · then Nepali translation", 13f, false, MUTED), 4)
        val note = card(GREENSOFT, 16, 12)
        note.addView(tv("Honest audio: Arabic uses the offline voice inside the app (new numbers above 100 use your phone Arabic voice). Nepali translation uses your phone Nepali voice — if it is silent, install Nepali TTS in phone Settings; the translation text is always shown.", 12f, false, MUTED))
        add(content, note, 12)
        val repRow = row()
        repRow.addView(tv("Arabic repeat:", 14f, true), LinearLayout.LayoutParams(0, -2, 1f))
        for (n in listOf(2, 3)) {
            repRow.addView(btn("$n times", if (repeatCount == n) GREEN else WHITE, if (repeatCount == n) WHITE else INK, 44) {
                repeatCount = n; store.put("repeatCount", n); save(); show("audio") },
                LinearLayout.LayoutParams(dp(96), dp(44)).apply { leftMargin = dp(8) })
        }
        add(content, repRow, 14)
        val toggle = card(WHITE, 20, 16); val tr = row()
        val tc = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        tc.addView(tv("Hands-free mode", 15f, true))
        tc.addView(tv("Auto-next after the Nepali translation", 12f, false, MUTED))
        tr.addView(tc, LinearLayout.LayoutParams(0, -2, 1f))
        tr.addView(Switch(this).apply { isChecked = handsFree; contentDescription = "Hands-free mode"
            setOnCheckedChangeListener { _, v -> handsFree = v } })
        toggle.addView(tr); add(content, toggle, 12)
        val items = audioItems(); val p = items[audioItem.coerceIn(0, maxOf(0, items.size - 1))]
        val wrap = row(); wrap.gravity = Gravity.CENTER
        wrap.addView(MascotView(this), LinearLayout.LayoutParams(dp(110), dp(110)))
        add(content, wrap, 14)
        add(content, tv(audioTitle(), 20f, true).apply { gravity = Gravity.CENTER }, 8)
        arTv = tv(p.ar, 36f, true).apply { gravity = Gravity.CENTER }; add(content, arTv!!, 8)
        subTv = tv((if (p.tip.isNotEmpty()) p.tip + " · " else "") + "${p.roman} · ${p.ne}", 14f, false, MUTED)
            .apply { gravity = Gravity.CENTER }; add(content, subTv!!, 6)
        progBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = items.size; progress = audioItem + 1
            progressTintList = android.content.res.ColorStateList.valueOf(GREEN) }
        add(content, progBar!!, 14)
        countTv = tv("${audioItem + 1} of ${items.size}", 12f, false, MUTED).apply { gravity = Gravity.CENTER }
        add(content, countTv!!, 6)
        statusTv = tv(when { audioPlaying && audioPaused -> "Paused"; audioPlaying -> "Playing"; else -> "Tap Play, or Play on any row below" },
            13f, true, GREENDARK).apply { gravity = Gravity.CENTER }
        add(content, statusTv!!, 8)
        val controls = row(); controls.gravity = Gravity.CENTER
        controls.addView(btn("Prev", WHITE, INK, 56) {
            val was = audioPlaying && !audioPaused; stopAudio()
            audioItem = maxOf(0, audioItem - 1); show("audio")
            if (was) startSteps(fullSteps(audioItem), selectionKey()) },
            LinearLayout.LayoutParams(dp(84), dp(56)).apply { rightMargin = dp(12) })
        mainPlayBtn = btn(playPauseLabel(selectionKey()), GREEN, WHITE, 64) {
            toggleSteps({ fullSteps(audioItem) }, selectionKey()) }
        controls.addView(mainPlayBtn!!, LinearLayout.LayoutParams(dp(140), dp(64)).apply { rightMargin = dp(12) })
        controls.addView(btn("Next", WHITE, INK, 56) {
            val was = audioPlaying && !audioPaused; stopAudio()
            audioItem = minOf(items.size - 1, audioItem + 1); show("audio")
            if (was) startSteps(fullSteps(audioItem), selectionKey()) },
            LinearLayout.LayoutParams(dp(84), dp(56)))
        add(content, controls, 14)
        add(content, tv("Pause is exact for in-app Arabic; a phone-voice line restarts that line on Resume.", 11f, false, MUTED)
            .apply { gravity = Gravity.CENTER }, 8)
        val picker = card(WHITE, 20, 16)
        picker.addView(tv("Numbers", 16f, true))
        for ((ci, cat) in NUMBER_CATS.withIndex()) {
            val key = "sel:-1:$ci"
            pickerRow(picker, "Numbers ${cat.first}", audioLesson == -1 && numberCat == ci, key,
                { stopAudio(); audioLesson = -1; numberCat = ci; audioItem = 0; show("audio") },
                { if (!(audioLesson == -1 && numberCat == ci)) { audioLesson = -1; numberCat = ci; audioItem = 0; show("audio") }
                  toggleSteps({ fullSteps(0) }, key) })
        }
        picker.addView(tv("Conversations · two speakers, then translation", 16f, true), lp(16))
        for ((si, scene) in roleplayScenes().withIndex()) {
            val key = "sel:${-si - 2}:$numberCat"
            pickerRow(picker, "${scene.optString("icon")} ${scene.optString("title")}", audioLesson == -si - 2, key,
                { stopAudio(); audioLesson = -si - 2; audioItem = 0; show("audio") },
                { if (audioLesson != -si - 2) { audioLesson = -si - 2; audioItem = 0; show("audio") }
                  toggleSteps({ fullSteps(0) }, key) })
        }
        picker.addView(tv("Lessons", 16f, true), lp(16))
        for ((i, l) in LESSONS.withIndex()) {
            val key = "sel:$i:$numberCat"
            pickerRow(picker, "${i + 1}. ${l.title}", i == audioLesson, key,
                { stopAudio(); audioLesson = i; audioItem = 0; show("audio") },
                { if (audioLesson != i) { audioLesson = i; audioItem = 0; show("audio") }
                  toggleSteps({ fullSteps(0) }, key) })
        }
        add(content, picker, 18)
        val rowsCard = card(WHITE, 20, 16)
        rowsCard.addView(tv("${audioTitle()} · rows", 16f, true))
        rowsCard.addView(tv("Play on a row: Arabic $repeatCount times, then Nepali. Pause on the same row.", 12f, false, MUTED), lp(4))
        for ((i, item) in items.withIndex()) {
            val key = "item:$audioLesson:$numberCat:$i"
            val r = row(); r.setPadding(0, dp(8), 0, dp(8))
            val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            if (item.tip.isNotEmpty()) col.addView(tv(item.tip, 11f, true, GREENDARK))
            col.addView(tv(item.ar, 20f, true))
            col.addView(tv("${item.roman} · ${item.ne}", 12f, false, MUTED))
            r.addView(col, LinearLayout.LayoutParams(0, -2, 1f))
            val pitch = if (audioLesson <= -2) (if (item.tip == "You") 1.12f else 0.88f) else 1.0f
            val b = btn(playPauseLabel(key), GREEN, WHITE, 44) {
                audioItem = i; toggleSteps({ itemSteps(item, i, pitch) }, key) }
            rowPlayBtns[key] = b
            r.addView(b, LinearLayout.LayoutParams(dp(104), dp(44)))
            rowsCard.addView(r)
        }
        add(content, rowsCard, 18)
    }

    fun loadVocab(): List<JSONObject> {
        return try {
            val text = assets.open("vocab.json").bufferedReader().readText()
            val arr = JSONObject(text).optJSONArray("words") ?: JSONArray()
            (0 until arr.length()).map { arr.getJSONObject(it) }
        } catch (e: Exception) { emptyList() }
    }
    fun vocabScreen() {
        val words = loadVocab()
        add(content, tv("Vocabulary", 24f, true))
        add(content, tv("${words.size} words now · library designed for 5,000", 12f, false, MUTED), 4)
        val search = EditText(this).apply {
            hint = "Search English, Nepali, Arabic or Roman…"; setText(vocabQuery)
            textSize = 14f; background = bg(WHITE, 999); setPadding(dp(18), dp(12), dp(18), dp(12))
            setSingleLine(true) }
        add(content, search, 14)
        add(content, btn("Search", GREEN, WHITE, 44) { vocabQuery = search.text.toString().trim(); show("vocab") }, 8)
        val cats = listOf("All") + words.map { it.optString("category") }.distinct()
        var rowView = row(); var count = 0
        for (cat in cats) {
            if (count == 3) { add(content, rowView, 8); rowView = row(); count = 0 }
            rowView.addView(btn(cat, if (vocabCat == cat) INK else BORDER, if (vocabCat == cat) WHITE else INK, 40) {
                vocabCat = cat; show("vocab") },
                LinearLayout.LayoutParams(0, dp(40), 1f).apply { rightMargin = dp(6) })
            count++
        }
        add(content, rowView, 8)
        val q = vocabQuery.lowercase()
        val filtered = words.filter { w ->
            (vocabCat == "All" || w.optString("category") == vocabCat) &&
            (q.isEmpty() || listOf("en","ne","ar","roman").any { w.optString(it).lowercase().contains(q) }) }
        add(content, tv("${filtered.size} words shown", 12f, true, GREENDARK), 14)
        if (filtered.isEmpty()) add(content, mascotBubble("No word found. Try another search."), 16)
        for (w in filtered.take(120)) {
            val c = card(WHITE, 18, 12); val r = row()
            r.addView(tv(w.optString("icon"), 28f).apply { gravity = Gravity.CENTER; background = bg(GREENSOFT, 16) },
                LinearLayout.LayoutParams(dp(56), dp(56)).apply { rightMargin = dp(12) })
            val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            col.addView(tv(w.optString("ar"), 24f, true))
            col.addView(tv("${w.optString("roman")} · ${w.optString("en")} · ${w.optString("ne")}", 12f, false, MUTED))
            col.addView(tv(w.optString("category"), 11f, true, GREENDARK))
            r.addView(col, LinearLayout.LayoutParams(0, -2, 1f))
            val vKey = "vocab:" + w.optString("ar")
            val vBtn = btn(playPauseLabel(vKey), GREEN, WHITE, 44) {
                togglePhraseRow(Phrase(w.optString("ar"), w.optString("roman"), w.optString("ne")), vKey) }
            rowPlayBtns[vKey] = vBtn
            r.addView(vBtn, LinearLayout.LayoutParams(dp(104), dp(44)).apply { rightMargin = dp(6) })
            r.addView(favHeart("vocab:" + w.optString("ar")), LinearLayout.LayoutParams(dp(44), dp(44)))
            c.addView(r); add(content, c, 10)
        }
        if (filtered.size > 120) add(content, tv("Showing first 120. Search to narrow down.", 12f, false, MUTED), 12)
    }

    // ---------- Conversation AI ----------
    data class Provider(val name: String, val base: String, val curated: List<String>)
    val PROVIDERS = listOf(
        Provider("OpenAI", "https://api.openai.com/v1", listOf("gpt-5","gpt-5-mini","gpt-4.1","gpt-4.1-mini","gpt-4o","gpt-4o-mini","o4-mini","o3","gpt-4-turbo","gpt-3.5-turbo")),
        Provider("Google Gemini", "https://generativelanguage.googleapis.com/v1beta/openai", listOf("gemini-2.5-pro","gemini-2.5-flash","gemini-2.5-flash-lite","gemini-2.0-flash","gemini-2.0-flash-lite","gemini-1.5-pro","gemini-1.5-flash","gemini-1.5-flash-8b","gemma-3-27b-it","gemma-3-12b-it")),
        Provider("Anthropic", "https://api.anthropic.com/v1", listOf("claude-sonnet-4-5","claude-opus-4-1","claude-opus-4-0","claude-sonnet-4-0","claude-3-7-sonnet-latest","claude-3-5-sonnet-latest","claude-3-5-haiku-latest","claude-3-opus-latest","claude-3-sonnet-20240229","claude-3-haiku-20240307")),
        Provider("Meta Llama (via OpenRouter)", "https://openrouter.ai/api/v1", listOf("meta-llama/llama-3.3-70b-instruct","meta-llama/llama-3.1-405b-instruct","meta-llama/llama-3.1-70b-instruct","meta-llama/llama-3.1-8b-instruct","meta-llama/llama-3.2-3b-instruct","meta-llama/llama-3.2-1b-instruct","meta-llama/llama-4-maverick","meta-llama/llama-4-scout","meta-llama/llama-3-70b-instruct","meta-llama/llama-3-8b-instruct")),
        Provider("Mistral", "https://api.mistral.ai/v1", listOf("mistral-large-latest","mistral-medium-latest","mistral-small-latest","codestral-latest","ministral-8b-latest","ministral-3b-latest","open-mistral-nemo","open-mistral-7b","open-mixtral-8x7b","open-mixtral-8x22b")),
        Provider("DeepSeek", "https://api.deepseek.com/v1", listOf("deepseek-chat","deepseek-reasoner")),
        Provider("xAI", "https://api.x.ai/v1", listOf("grok-4","grok-3","grok-3-mini","grok-2-latest","grok-2-vision-latest","grok-beta","grok-vision-beta")),
        Provider("Groq", "https://api.groq.com/openai/v1", listOf("llama-3.3-70b-versatile","llama-3.1-8b-instant","openai/gpt-oss-120b","openai/gpt-oss-20b","qwen/qwen3-32b","moonshotai/kimi-k2-instruct","meta-llama/llama-4-scout-17b-16e-instruct","meta-llama/llama-4-maverick-17b-128e-instruct","gemma2-9b-it","deepseek-r1-distill-llama-70b")),
        Provider("OpenRouter", "https://openrouter.ai/api/v1", listOf("openai/gpt-4o-mini","anthropic/claude-sonnet-4","google/gemini-2.5-flash","meta-llama/llama-3.3-70b-instruct","deepseek/deepseek-chat-v3-0324","qwen/qwen3-235b-a22b","mistralai/mistral-large","x-ai/grok-3-mini","openai/gpt-4.1-mini","google/gemini-2.0-flash-001")),
        Provider("Together", "https://api.together.xyz/v1", listOf("meta-llama/Llama-3.3-70B-Instruct-Turbo","meta-llama/Meta-Llama-3.1-405B-Instruct-Turbo","meta-llama/Meta-Llama-3.1-70B-Instruct-Turbo","meta-llama/Meta-Llama-3.1-8B-Instruct-Turbo","Qwen/Qwen2.5-72B-Instruct-Turbo","deepseek-ai/DeepSeek-V3","mistralai/Mixtral-8x7B-Instruct-v0.1","google/gemma-2-27b-it","NousResearch/Hermes-3-Llama-3.1-70B","microsoft/WizardLM-2-8x22B")))
    var aiProviderIdx = 0; var aiModels: List<String> = emptyList(); var aiModel = ""
    var aiStatus = ""; val aiChat = mutableListOf<Pair<Boolean, String>>()
    fun aiPrefs() = getSharedPreferences("ai", MODE_PRIVATE)
    fun keyAlias() = "arabicpath_ai_key"
    fun encryptKey(plain: String): String {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        if (!ks.containsAlias(keyAlias())) {
            val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
            gen.init(KeyGenParameterSpec.Builder(keyAlias(), KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
            gen.generateKey()
        }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, (ks.getEntry(keyAlias(), null) as KeyStore.SecretKeyEntry).secretKey)
        return Base64.encodeToString(cipher.iv, Base64.NO_WRAP) + ":" +
            Base64.encodeToString(cipher.doFinal(plain.toByteArray()), Base64.NO_WRAP)
    }
    fun decryptKey(stored: String): String {
        return try {
            val parts = stored.split(":"); val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, (ks.getEntry(keyAlias(), null) as KeyStore.SecretKeyEntry).secretKey,
                GCMParameterSpec(128, Base64.decode(parts[0], Base64.NO_WRAP)))
            String(cipher.doFinal(Base64.decode(parts[1], Base64.NO_WRAP)))
        } catch (e: Exception) { "" }
    }
    fun aiKey(): String { val enc = aiPrefs().getString("key_enc", "") ?: ""; return if (enc.isEmpty()) "" else decryptKey(enc) }
    fun aiLoadSaved() {
        aiProviderIdx = aiPrefs().getInt("provider", 0).coerceIn(0, PROVIDERS.size - 1)
        aiModel = aiPrefs().getString("model", "") ?: ""
        if (aiModels.isEmpty()) aiModels = PROVIDERS[aiProviderIdx].curated
        if (aiModel.isEmpty()) aiModel = aiModels.firstOrNull() ?: ""
    }
    fun httpJson(url: String, method: String, body: String?, headers: Map<String, String>): Pair<Int, String> {
        val conn = java.net.URL(url).openConnection() as java.net.HttpURLConnection
        conn.requestMethod = method; conn.connectTimeout = 20000; conn.readTimeout = 60000
        headers.forEach { (k, v) -> conn.setRequestProperty(k, v) }
        if (body != null) { conn.doOutput = true; conn.setRequestProperty("Content-Type", "application/json")
            conn.outputStream.use { it.write(body.toByteArray()) } }
        val code = conn.responseCode
        val text = try { (if (code in 200..299) conn.inputStream else conn.errorStream)?.bufferedReader()?.readText() ?: "" }
            catch (e: Exception) { "" }
        return code to text
    }
    fun aiHeaders(provider: Provider, key: String): Map<String, String> =
        if (provider.name == "Anthropic") mapOf("x-api-key" to key, "anthropic-version" to "2023-06-01")
        else mapOf("Authorization" to "Bearer $key")
    fun loadModels() {
        val provider = PROVIDERS[aiProviderIdx]; val key = aiKey()
        if (key.isEmpty()) { aiStatus = "Enter and save your API key first."; show("aisettings"); return }
        aiStatus = "Loading models from ${provider.name}…"; show("aisettings")
        Thread {
            var models: List<String> = emptyList(); var note = ""
            try {
                val (code, text) = httpJson(provider.base + "/models", "GET", null, aiHeaders(provider, key))
                if (code in 200..299) {
                    val arr = JSONObject(text).optJSONArray("data") ?: JSONArray()
                    models = (0 until arr.length()).map { arr.getJSONObject(it).optString("id") }
                        .filter { it.isNotEmpty() }.distinct()
                    // Prefer curated order when present, then fill from API list
                    val preferred = provider.curated.filter { models.contains(it) }
                    models = (preferred + models.filter { !preferred.contains(it) }).take(10)
                    note = "Loaded ${models.size} models from ${provider.name} API."
                } else note = "Model list failed (HTTP $code). Using curated list."
            } catch (e: Exception) { note = "Model list failed: ${e.message}. Using curated list." }
            if (models.isEmpty()) models = provider.curated.take(10)
            runOnUiThread { aiModels = models; if (!models.contains(aiModel)) aiModel = models.firstOrNull() ?: ""
                aiPrefs().edit().putString("model", aiModel).apply(); aiStatus = note; show("aisettings") }
        }.start()
    }
    fun aiComplete(userText: String, onResult: (Boolean, String) -> Unit) {
        val provider = PROVIDERS[aiProviderIdx]; val key = aiKey()
        if (key.isEmpty()) { onResult(false, "No API key saved. Open Conversation AI settings and add your own key."); return }
        if (aiModel.isEmpty()) { onResult(false, "No model selected."); return }
        Thread {
            try {
                val system = "You are a kind Arabic teacher for a complete Nepali beginner living in the UAE. " +
                    "Conversation continues line by line: the user gives ONE line in Nepali or English (sometimes Roman Nepali or Arabic). " +
                    "Reply with the SAME meaning first, then continue the conversation naturally with one short next line or question, " +
                    "so the user can answer the next line. Use this exact format:\n" +
                    "Arabic: <user's line in simple Gulf-friendly Arabic>\nRoman: <pronunciation>\nNepali: <same meaning in Nepali Devanagari>\n" +
                    "Next Arabic: <one short next conversation line or question in Arabic>\nNext Roman: <pronunciation>\nNext Nepali: <Nepali meaning>\n" +
                    "Keep every line short and beginner-simple. Remember earlier lines in this conversation."
                val (code, text) = if (provider.name == "Anthropic") {
                    val hist = JSONArray()
                    for ((mine, msg) in aiChat.takeLast(12)) if (msg != "Thinking…")
                        hist.put(JSONObject().put("role", if (mine) "user" else "assistant").put("content", msg))
                    if (hist.length() == 0 || hist.optJSONObject(hist.length() - 1)?.optString("content") != userText)
                        hist.put(JSONObject().put("role", "user").put("content", userText))
                    val body = JSONObject().put("model", aiModel).put("max_tokens", 400).put("system", system)
                        .put("messages", hist).toString()
                    httpJson(provider.base + "/messages", "POST", body, aiHeaders(provider, key))
                } else {
                    val msgs = JSONArray().put(JSONObject().put("role", "system").put("content", system))
                    for ((mine, msg) in aiChat.takeLast(12)) if (msg != "Thinking…")
                        msgs.put(JSONObject().put("role", if (mine) "user" else "assistant").put("content", msg))
                    if (msgs.optJSONObject(msgs.length() - 1)?.optString("content") != userText)
                        msgs.put(JSONObject().put("role", "user").put("content", userText))
                    val body = JSONObject().put("model", aiModel).put("messages", msgs).put("max_tokens", 400).toString()
                    httpJson(provider.base + "/chat/completions", "POST", body, aiHeaders(provider, key))
                }
                if (code !in 200..299) { runOnUiThread { onResult(false, "Error HTTP $code: ${text.take(220)}") }; return@Thread }
                val reply = if (provider.name == "Anthropic") {
                    val arr = JSONObject(text).optJSONArray("content") ?: JSONArray()
                    (0 until arr.length()).joinToString("") { arr.getJSONObject(it).optString("text") }
                } else JSONObject(text).optJSONArray("choices")?.optJSONObject(0)
                    ?.optJSONObject("message")?.optString("content") ?: ""
                runOnUiThread { onResult(reply.isNotBlank(), if (reply.isBlank()) "Empty reply from model." else reply.trim()) }
            } catch (e: Exception) { runOnUiThread { onResult(false, "Network error: ${e.message}") } }
        }.start()
    }
    fun spinner(items: List<String>, selected: Int, onPick: (Int) -> Unit): Spinner {
        val sp = Spinner(this)
        sp.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, items)
        sp.setSelection(selected.coerceIn(0, maxOf(0, items.size - 1)))
        sp.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, pos: Int, id: Long) { onPick(pos) }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
        return sp
    }
    fun aiSettingsScreen() {
        aiLoadSaved()
        add(content, tv("Conversation AI settings", 22f, true))
        add(content, tv("Your API key is stored encrypted on this phone only. It is never sent to us or GitHub, only to the company you choose.", 12f, false, MUTED), 6)
        val card = card(WHITE, 20, 16)
        card.addView(tv("AI company", 13f, true))
        card.addView(spinner(PROVIDERS.map { it.name }, aiProviderIdx) { pos ->
            if (pos != aiProviderIdx) { aiProviderIdx = pos; aiModels = PROVIDERS[pos].curated
                aiModel = aiModels.firstOrNull() ?: ""
                aiPrefs().edit().putInt("provider", pos).putString("model", aiModel).apply() } }, lp(8))
        card.addView(tv("Your API key", 13f, true), lp(14))
        val keyInput = EditText(this).apply { hint = if (aiKey().isEmpty()) "Paste your API key" else "Key saved •••••••• (paste to replace)"
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
            textSize = 14f; background = bg(BORDER, 14); setPadding(dp(14), dp(12), dp(14), dp(12)) }
        card.addView(keyInput, lp(8))
        card.addView(btn("Save key encrypted on device", GREEN, WHITE, 46) {
            val k = keyInput.text.toString().trim()
            if (k.isEmpty()) { toast("Paste a key first"); return@btn }
            aiPrefs().edit().putString("key_enc", encryptKey(k)).putInt("provider", aiProviderIdx).apply()
            aiStatus = "Key saved encrypted. Now load models."; show("aisettings") }, lp(10))
        card.addView(btn("Load top 10 models", TEAL, WHITE, 46) { loadModels() }, lp(8))
        card.addView(tv("Model", 13f, true), lp(14))
        card.addView(spinner(aiModels, aiModels.indexOf(aiModel).coerceAtLeast(0)) { pos ->
            aiModel = aiModels.getOrNull(pos) ?: ""; aiPrefs().edit().putString("model", aiModel).apply() }, lp(8))
        card.addView(btn("Test model", INK, WHITE, 46) {
            aiStatus = "Testing $aiModel…"; show("aisettings")
            aiComplete("Say hello in Arabic for a Nepali beginner.") { ok, msg ->
                aiStatus = if (ok) "✅ Model works: ${msg.take(160)}" else "❌ $msg"; show("aisettings") } }, lp(10))
        if (aiStatus.isNotEmpty()) card.addView(tv(aiStatus, 13f, false, GREENDARK), lp(12))
        add(content, card, 14)
        add(content, btn("Open Conversation AI", GREEN, WHITE) { show("ai") }, 12)
    }
    fun aiChatScreen() {
        aiLoadSaved()
        add(content, tv("Conversation AI", 22f, true))
        add(content, tv("${PROVIDERS[aiProviderIdx].name} · $aiModel", 12f, false, MUTED), 4)
        add(content, btn("⚙ API settings", BORDER, INK, 42) { show("aisettings") }, 10)
        if (aiChat.isEmpty()) add(content, mascotBubble("Give one line in Nepali or English. I reply the same meaning in Arabic + Roman + Nepali, then the next conversation line."), 14)
        for ((mine, msg) in aiChat) {
            val c = card(if (mine) GREENSOFT else WHITE, 18, 12)
            c.addView(tv(if (mine) "You" else "Arabic teacher", 11f, true, GREENDARK))
            c.addView(tv(msg, 15f), lp(4))
            if (!mine && msg != "Thinking…") {
                val arabic = msg.lineSequence().firstOrNull { it.startsWith("Arabic:") }
                    ?.removePrefix("Arabic:")?.trim() ?: msg
                val actions = row()
                actions.addView(btn("▶ Play audio", GREEN, WHITE, 42) { speakArabic(arabic) },
                    LinearLayout.LayoutParams(0, dp(42), 1f).apply { rightMargin = dp(8) })
                actions.addView(favHeart("ai:" + arabic), LinearLayout.LayoutParams(dp(48), dp(42)))
                c.addView(actions, lp(8))
            }
            add(content, c, 10)
        }
        val input = EditText(this).apply { hint = "Nepali, English or Arabic…"; textSize = 15f
            background = bg(WHITE, 18); setPadding(dp(16), dp(14), dp(16), dp(14)); minLines = 2 }
        add(content, input, 14)
        val r = row()
        r.addView(btn("🎤 Voice", TEAL, WHITE, 48) { startAiVoice(input) },
            LinearLayout.LayoutParams(0, dp(48), 1f).apply { rightMargin = dp(8) })
        r.addView(btn("Send", GREEN, WHITE, 48) {
            val text = input.text.toString().trim(); if (text.isEmpty()) return@btn
            aiChat.add(true to text); aiChat.add(false to "Thinking…"); show("ai")
            aiComplete(text) { ok, msg ->
                if (aiChat.isNotEmpty() && aiChat.last().second == "Thinking…") aiChat.removeAt(aiChat.size - 1)
                aiChat.add(false to msg); show("ai")
                if (ok) { val arabic = msg.lineSequence().firstOrNull { it.startsWith("Arabic:") }
                    ?.removePrefix("Arabic:")?.trim(); if (!arabic.isNullOrEmpty()) speakArabic(arabic) } }
        }, LinearLayout.LayoutParams(0, dp(48), 1f))
        add(content, r, 10)
    }
    fun startAiVoice(input: EditText) {
        if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(android.Manifest.permission.RECORD_AUDIO), 7); return }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) { toast("Speech recognition not available on this phone"); return }
        val rec = SpeechRecognizer.createSpeechRecognizer(this)
        rec.setRecognitionListener(object : RecognitionListener {
            override fun onResults(results: Bundle?) {
                val heard = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull() ?: ""
                if (heard.isNotEmpty()) input.setText(heard); rec.destroy() }
            override fun onError(error: Int) { toast("Voice error $error"); rec.destroy() }
            override fun onReadyForSpeech(p: Bundle?) {}; override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(v: Float) {}; override fun onBufferReceived(b: ByteArray?) {}
            override fun onEndOfSpeech() {}; override fun onPartialResults(p: Bundle?) {}
            override fun onEvent(t: Int, p: Bundle?) {}
        })
        rec.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ne-NP") })
        toast("Listening… speak Nepali or English")
    }
    fun savedScreen() {
        add(content, tv("♥ Favourites", 26f, true, RED))
        add(content, tv("Words you loved, ready to replay", 13f, false, MUTED), 4)
        val chips = row()
        for (f in listOf("All", "Words", "Sentences", "Roleplay")) {
            chips.addView(btn(f, if (favFilter == f) INK else BORDER, if (favFilter == f) WHITE else INK, 44) {
                favFilter = f; show("saved") }, LinearLayout.LayoutParams(0, dp(44), 1f).apply { rightMargin = dp(6) })
        }
        add(content, chips, 16)
        val favs = favSet()
        val items = mutableListOf<Triple<Int, Int, Phrase>>()
        for (key in favs) { val parts = key.split(":"); if (parts.size == 2) {
            val li = parts[0].toIntOrNull() ?: continue; val ii = parts[1].toIntOrNull() ?: continue
            if (li in LESSONS.indices && ii in LESSONS[li].items.indices) items.add(Triple(li, ii, LESSONS[li].items[ii])) } }
        val filtered = items.filter { when (favFilter) {
            "Words" -> !it.third.ar.contains(" "); "Sentences" -> it.third.ar.contains(" ")
            "Roleplay" -> it.first in listOf(2, 4, 5); else -> true } }
        if (filtered.isEmpty()) {
            add(content, mascotBubble("Tap ♡ on any word to save it here."), 24)
        } else {
            for ((li, ii, p) in filtered.sortedWith(compareBy({ it.first }, { it.second }))) {
                val c = card(WHITE, 20, 16); val r = row()
                val fKey = "fav:$li:$ii"
                val fBtn = btn(playPauseLabel(fKey), GREEN, WHITE, 52) { togglePhraseRow(p, fKey) }
                rowPlayBtns[fKey] = fBtn
                r.addView(fBtn, LinearLayout.LayoutParams(dp(104), dp(52)).apply { rightMargin = dp(12) })
                val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
                col.addView(tv(p.ar, 26f, true))
                col.addView(tv("${p.roman} · ${p.ne}", 13f, false, MUTED))
                r.addView(col, LinearLayout.LayoutParams(0, -2, 1f))
                r.addView(favHeart("$li:$ii"), LinearLayout.LayoutParams(dp(52), dp(52)))
                c.addView(r); add(content, c, 12)
            }
            val allBtn = btn(playPauseLabel("favall"), GREEN, WHITE) {
                toggleSteps({ filtered.flatMap { itemSteps(it.third, -1) } }, "favall") }
            rowPlayBtns["favall"] = allBtn
            add(content, allBtn, 18)
        }
    }
    fun moreScreen() {
        add(content, tv("More", 26f, true))
        topBar()
        val prog = card(GREENSOFT, 24, 18)
        prog.addView(tv("Your progress", 16f, true))
        prog.addView(tv("Lessons done: ${doneSet().size} of ${LESSONS.size}\nXP: ${store.optInt("xp")} · Streak: ${store.optInt("streak")} days · Hearts: ${store.optInt("hearts")}",
            14f, false, MUTED), lp(6))
        prog.addView(btn("Refill hearts with review", GREEN, WHITE, 52) {
            store.put("hearts", 5); save(); toast("Hearts refilled. Review a done lesson!"); show("more") }, lp(12))
        add(content, prog, 16)
        val u = card(WHITE, 24, 18)
        u.addView(tv("App update", 16f, true))
        u.addView(tv("Current version: v$appVersion\nUpdates come directly from GitHub (arybishal/ArabicPath releases). The app checks in the background when it opens.",
            13f, false, MUTED), lp(6))
        val ur = row(); val uc = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        uc.addView(tv("Check on app open", 14f, true))
        uc.addView(tv("Popup only if a new version exists", 12f, false, MUTED))
        ur.addView(uc, LinearLayout.LayoutParams(0, -2, 1f))
        ur.addView(Switch(this).apply { isChecked = store.optBoolean("autoUpdate", true)
            contentDescription = "Check for updates on app open"
            setOnCheckedChangeListener { _, v -> store.put("autoUpdate", v); save() } })
        u.addView(ur, lp(12))
        u.addView(btn("Check for updates now", GREEN, WHITE, 52) { toast("Checking GitHub…"); checkForUpdate(true) }, lp(12))
        u.addView(tv("Privacy: internet is used only for update check/download and optional speech recognition. Lessons, progress and favourites stay on this device.",
            12f, false, MUTED), lp(12))
        add(content, u, 14)
        val a = card(WHITE, 24, 18)
        a.addView(tv("About", 16f, true))
        a.addView(tv("Arabic Path v$appVersion\nArabic for Nepali beginners in the Gulf. Offline lessons, speaking practice and hands-free audio. No account needed.",
            13f, false, MUTED), lp(6))
        add(content, a, 14)
    }
    fun versionNewer(latest: String, current: String): Boolean {
        val a = latest.removePrefix("v").split(".").map { it.filter { c -> c.isDigit() }.toIntOrNull() ?: 0 }
        val b = current.split(".").map { it.toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(a.size, b.size)) { val x = a.getOrElse(i) { 0 }; val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y }
        return false
    }
    fun checkForUpdate(manual: Boolean) {
        Thread {
            try {
                val conn = URL("https://api.github.com/repos/arybishal/ArabicPath/releases/latest").openConnection() as HttpURLConnection
                conn.setRequestProperty("Accept", "application/vnd.github+json")
                conn.setRequestProperty("User-Agent", "ArabicPath")
                conn.connectTimeout = 8000; conn.readTimeout = 8000
                if (conn.responseCode != 200) throw Exception("GitHub release not found yet")
                val json = JSONObject(conn.inputStream.bufferedReader().readText())
                val tag = json.optString("tag_name"); val notes = json.optString("body", "New version available.")
                var apkUrl = ""; val assets = json.optJSONArray("assets") ?: JSONArray()
                for (i in 0 until assets.length()) { val asset = assets.getJSONObject(i)
                    if (asset.optString("name").endsWith(".apk")) apkUrl = asset.optString("browser_download_url") }
                runOnUiThread {
                    if (!versionNewer(tag, appVersion)) { if (manual) toast("You are on the latest version ($appVersion).") }
                    else if (!manual && store.optString("skipVersion") == tag) { }
                    else if (apkUrl.isEmpty()) { if (manual) toast("Update $tag found, but no APK attached yet.") }
                    else showUpdateCard(tag, notes, apkUrl)
                }
            } catch (e: Exception) { runOnUiThread { if (manual) toast("Update check failed: ${e.message}") } }
        }.start()
    }
    fun showUpdateCard(tag: String, notes: String, apkUrl: String) {
        val d = Dialog(this); d.window?.setBackgroundDrawable(bg(WHITE, 28))
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; background = bg(WHITE, 28)
            setPadding(dp(24), dp(24), dp(24), dp(24)) }
        col.addView(tv("UPDATE AVAILABLE", 12f, true, GREENDARK))
        col.addView(tv("Arabic Path $tag", 22f, true), lp(6))
        col.addView(tv("You have v$appVersion. What's new:", 13f, false, MUTED), lp(6))
        val scroll = ScrollView(this); scroll.addView(tv(notes.ifBlank { "New version available." }, 14f))
        col.addView(scroll, LinearLayout.LayoutParams(-1, dp(220)).apply { topMargin = dp(12) })
        col.addView(btn("Download now", GREEN, WHITE, 56) { d.dismiss(); downloadUpdate(apkUrl) }, lp(16))
        val r = row()
        r.addView(btn("Download later", WHITE, INK, 52) { d.dismiss() },
            LinearLayout.LayoutParams(0, dp(46), 1f).apply { rightMargin = dp(8) })
        r.addView(btn("Skip this version", BORDER, INK, 52) {
            store.put("skipVersion", tag); save(); d.dismiss() }, LinearLayout.LayoutParams(0, dp(46), 1f))
        col.addView(r, lp(10)); d.setContentView(col)
        d.window?.setLayout((resources.displayMetrics.widthPixels * 0.92).toInt(), ViewGroup.LayoutParams.WRAP_CONTENT)
        d.show()
    }
    fun downloadUpdate(apkUrl: String) {
        val d = Dialog(this); d.setCancelable(false); d.window?.setBackgroundDrawable(bg(WHITE, 28))
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; background = bg(WHITE, 28)
            setPadding(dp(24), dp(24), dp(24), dp(24)) }
        col.addView(tv("Downloading update…", 18f, true))
        val bar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply { max = 100 }
        col.addView(bar, lp(16)); val pct = tv("0%", 13f, true, MUTED); col.addView(pct, lp(8))
        d.setContentView(col)
        d.window?.setLayout((resources.displayMetrics.widthPixels * 0.92).toInt(), ViewGroup.LayoutParams.WRAP_CONTENT)
        d.show()
        Thread {
            try {
                val conn = URL(apkUrl).openConnection() as HttpURLConnection
                conn.setRequestProperty("User-Agent", "ArabicPath"); conn.instanceFollowRedirects = true
                val total = conn.contentLengthLong
                val dir = File(cacheDir, "shared"); dir.mkdirs()
                val out = File(dir, "ArabicPath-update.apk")
                conn.inputStream.use { input -> FileOutputStream(out).use { output ->
                    val buf = ByteArray(16384); var doneBytes = 0L; var n = input.read(buf)
                    while (n > 0) { output.write(buf, 0, n); doneBytes += n
                        if (total > 0) { val p = (doneBytes * 100 / total).toInt()
                            runOnUiThread { bar.progress = p; pct.text = "$p%" } }
                        n = input.read(buf) } } }
                runOnUiThread { d.dismiss(); installUpdate(out) }
            } catch (e: Exception) { runOnUiThread { d.dismiss(); toast("Download failed: ${e.message}") } }
        }.start()
    }
    fun installUpdate(apk: File) {
        try {
            val uri = Uri.parse("content://com.bishalaryal.arabicpath.share/${apk.name}")
            val i = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK) }
            startActivity(i)
        } catch (e: Exception) { toast("Install failed: ${e.message}. Allow install from Arabic Path in Settings.") }
    }
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 400) {
            val results = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            if (resultCode == RESULT_OK && !results.isNullOrEmpty()) {
                val p = LESSONS[lessonIdx].items[itemIdx]
                speakScore = results.maxOf { scoreSpeech(it, p.ar) }
                if (speakScore >= 80) { store.put("xp", store.optInt("xp") + 10); save() }
                toast("Heard: ${results[0]}")
            } else toast("Could not hear Arabic. Try again, or use Record & compare.")
            show("speak")
        }
    }
}
