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
import android.view.Choreographer
import android.view.Gravity
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.HapticFeedbackConstants
import android.animation.ValueAnimator
import android.animation.Keyframe
import android.animation.PropertyValuesHolder
import android.view.animation.PathInterpolator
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

// Option B (Bishal approved 1 Jan 2027): full Apple system palette, semantic
// tokens, light + dark following system night mode. Names kept from the
// prototype era so call sites stay readable: PAPER=systemGroupedBackground,
// SURFACE=secondarySystemGroupedBackground, GREEN=systemBlue (primary fill),
// INK=label, MUTED=secondaryLabel (solid), BORDER=separator,
// SAND=systemOrange fill, CLAY=accessible red text, LINK=blue text variant.
// Accent fills are never small text: LINK/SANDINK/CLAY are the AA text forms.
var PAPER = 0; var SURFACE = 0; var GREEN = 0; var GREENDARK = 0
var GREENSOFT = 0; var INK = 0; var MUTED = 0; var BORDER = 0
var SAND = 0; var SANDSOFT = 0; var CLAY = 0; var TEAL = 0
var SANDINK = 0; var LINK = 0; var REDSOFT = 0; val WHITE = Color.WHITE
var darkMode = false
fun applyPalette(dark: Boolean) {
    darkMode = dark
    fun c(h: String) = Color.parseColor(h)
    if (!dark) { // Apple light
        PAPER = c("#F2F2F7"); SURFACE = c("#FFFFFF"); GREEN = c("#007AFF")
        GREENDARK = c("#0055B8"); GREENSOFT = c("#E3F0FF"); INK = c("#000000")
        MUTED = c("#6E6E73"); BORDER = c("#C6C6C8"); SAND = c("#FF9500")
        SANDSOFT = c("#FFF2E0"); CLAY = c("#D70015"); SANDINK = c("#A85600")
        LINK = c("#0066D6"); REDSOFT = c("#FFE9E8")
    } else { // Apple dark
        PAPER = c("#000000"); SURFACE = c("#1C1C1E"); GREEN = c("#0A84FF")
        GREENDARK = c("#0066D6"); GREENSOFT = c("#0A2A4A"); INK = c("#FFFFFF")
        MUTED = c("#98989F"); BORDER = c("#38383A"); SAND = c("#FF9F0A")
        SANDSOFT = c("#3A2A10"); CLAY = c("#FF6961"); SANDINK = c("#FFB340")
        LINK = c("#409CFF"); REDSOFT = c("#3A1512")
    }
    TEAL = GREEN
}

// Motion tokens (Emil design-eng): strong ease-out for entrances/press/pop,
// ease-in-out only for on-screen morphs/pulse. UI durations stay under 300ms.
object Motion {
    val EASE_OUT = PathInterpolator(0.23f, 1f, 0.32f, 1f)
    val EASE_IN_OUT = PathInterpolator(0.77f, 0f, 0.175f, 1f)
    val IOS = PathInterpolator(0.32f, 0.72f, 0f, 1f) // sheet curve
    const val SCREEN = 280L
    const val PRESS = 120L; const val POP = 200L; const val SHAKE = 180L
    const val DIALOG_IN = 200L; const val DIALOG_OUT = 160L; const val SLIDE = 200L
}

data class Phrase(val ar: String, val roman: String, val ne: String, val tip: String = "", val neSpeak: String = "")
data class AudioStep(val text: String, val lang: String, val pitch: Float, val gapAfter: Long, val itemIdx: Int, val status: String, val enText: String = "", val rateMul: Float = 1f)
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
        Phrase("أنا تعبان", "Ana ta'ban", "म थाकेको छु", "'Ta'ban' = tired."))),
    Lesson("At the Clinic", "Level 2 · A2", listOf(
        Phrase("عندي موعد اليوم", "Indi maw'id al-yawm", "मेरो आज अपोइन्टमेन्ट छ", "'Maw'id' = appointment."),
        Phrase("رأسي يؤلمني", "Ra'si yu'limuni", "मेरो टाउको दुख्छ", "'Ra's' = head."),
        Phrase("عندي حمى", "Indi humma", "मलाई ज्वरो आएको छ", "'Humma' = fever."),
        Phrase("أحتاج دواء", "Ahtaju dawaa'", "मलाई औषधि चाहियो", "'Dawaa' = medicine."),
        Phrase("متى آخذ الدواء؟", "Mata aakhudh ad-dawaa'?", "औषधि कहिले खाने?", "'Mata' = when."),
        Phrase("شكرا يا دكتور", "Shukran ya duktoor", "धन्यवाद डाक्टर", "Polite closing."))),
    Lesson("Boss & Overtime", "Level 2 · A2", listOf(
        Phrase("هل يوجد عمل إضافي؟", "Hal yujad amal idafi?", "ओभरटाइम काम छ?", "'Idafi' = extra."),
        Phrase("سأكمل العمل اليوم", "Sa-ukmil al-amal al-yawm", "म आज काम सकाउँछु", "'Ukmil' = I finish."),
        Phrase("أحتاج يوم راحة", "Ahtaju yawm raha", "मलाई एक दिन बिदा चाहियो", "'Raha' = rest."),
        Phrase("الراتب متأخر", "Ar-ratib muta'akhkhir", "तलब ढिला भयो", "'Ratib' = salary."),
        Phrase("متى ينزل الراتب؟", "Mata yanzil ar-ratib?", "तलब कहिले आउँछ?", "'Yanzil' = comes down / is paid."),
        Phrase("أنا أعمل بجد", "Ana a'malu bi-jidd", "म मेहनत गरेर काम गर्छु", "'Bi-jidd' = seriously."))),
    Lesson("Shop & Bargaining", "Level 2 · A2", listOf(
        Phrase("هذا غالي، خفض السعر", "Hadha ghali, khaffid as-si'r", "यो महँगो छ, मूल्य घटाउनुहोस्", "'Khaffid' = reduce."),
        Phrase("هل يوجد خصم؟", "Hal yujad khasm?", "छुट छ?", "'Khasm' = discount."),
        Phrase("أريد مقاسا أكبر", "Uridu maqasan akbar", "मलाई ठूलो साइज चाहियो", "'Akbar' = bigger."),
        Phrase("هل يمكنني الدفع بالبطاقة؟", "Hal yumkinuni ad-daf' bil-bitaqa?", "कार्डले तिर्न मिल्छ?", "'Bitaqa' = card."),
        Phrase("أعطني كيسا من فضلك", "A'tini keesan min fadlak", "झोला दिनुहोस् कृपया", "'Kees' = bag."),
        Phrase("سأعود غدا", "Sa-a'udu ghadan", "म भोलि फर्कन्छु", "'A'ud' = I return."))),
    Lesson("Bank & Salary", "Level 2 · A2", listOf(
        Phrase("أريد إرسال مال إلى نيبال", "Uridu irsal mal ila Nibal", "म नेपाल पैसा पठाउन चाहन्छु", "'Irsal' = sending."),
        Phrase("كم الرسوم؟", "Kam ar-rusoom?", "शुल्क कति?", "'Rusoom' = fees."),
        Phrase("ما سعر الصرف اليوم؟", "Ma si'r as-sarf al-yawm?", "आज विनिमय दर कति?", "'Sarf' = exchange."),
        Phrase("هذا جواز سفري", "Hadha jawaz safari", "यो मेरो राहदानी हो", "'Jawaz safar' = passport."),
        Phrase("متى يصل المال؟", "Mata yasil al-mal?", "पैसा कहिले पुग्छ?", "'Yasil' = arrives."),
        Phrase("أحتاج إيصالا", "Ahtaju eesalan", "मलाई रसिद चाहियो", "'Eesal' = receipt."))),
    Lesson("Room & Rent", "Level 2 · A2", listOf(
        Phrase("كم الإيجار شهريا؟", "Kam al-eejar shahriyyan?", "महिनाको भाडा कति?", "'Eejar' = rent."),
        Phrase("الماء لا يعمل", "Al-maa' la ya'mal", "पानी आएको छैन", "'La ya'mal' = not working."),
        Phrase("المكيف معطل", "Al-mukayyif mu'attal", "एसी बिग्रेको छ", "'Mukayyif' = AC."),
        Phrase("أحتاج إصلاحا", "Ahtaju islaahan", "मर्मत चाहियो", "'Islaah' = repair."),
        Phrase("الغرفة نظيفة", "Al-ghurfa nazeefa", "कोठा सफा छ", "'Nazeefa' = clean."),
        Phrase("متى أدفع الإيجار؟", "Mata adfa' al-eejar?", "भाडा कहिले तिर्ने?", "'Adfa' = I pay."))),
    Lesson("Metro & Travel", "Level 2 · A2", listOf(
        Phrase("أين محطة المترو؟", "Ayna mahattat al-metro?", "मेट्रो स्टेसन कहाँ छ?", "'Mahatta' = station."),
        Phrase("تذكرة واحدة من فضلك", "Tadhkira wahida min fadlak", "एउटा टिकट दिनुहोस्", "'Tadhkira' = ticket."),
        Phrase("هل هذا القطار صحيح؟", "Hal hadha al-qitar saheeh?", "यो रेल सही हो?", "'Qitar' = train."),
        Phrase("أنزل في المحطة القادمة", "Anzil fi al-mahatta al-qadima", "म अर्को स्टेसनमा ओर्लन्छु", "'Qadima' = next."),
        Phrase("كم يستغرق الطريق؟", "Kam yastaghriq at-tareeq?", "बाटो कति समय लाग्छ?", "'Tareeq' = road/way."),
        Phrase("أنا ضائع", "Ana daa'i'", "म हराएँ", "Ask for help after this."))),
    Lesson("Emergency & Help", "Level 2 · A2", listOf(
        Phrase("اتصل بالإسعاف", "Ittasil bil-is'aaf", "एम्बुलेन्स बोलाउनुहोस्", "'Is'aaf' = ambulance."),
        Phrase("حدث حادث", "Hadatha haadith", "दुर्घटना भयो", "'Haadith' = accident."),
        Phrase("أحتاج الشرطة", "Ahtaju ash-shurta", "मलाई प्रहरी चाहियो", "'Shurta' = police."),
        Phrase("فقدت هاتفي", "Faqadtu haatifi", "मेरो फोन हरायो", "'Faqadt' = I lost."),
        Phrase("أنا بخير، لا تقلق", "Ana bi-khayr, la taqlaq", "म ठीक छु, चिन्ता नगर्नुहोस्", "'La taqlaq' = don't worry."),
        Phrase("ساعدني بسرعة", "Saa'idni bi-sur'a", "छिटो मद्दत गर्नुहोस्", "'Bi-sur'a' = quickly."))),
    Lesson("Friends & Invitation", "Level 2 · A2", listOf(
        Phrase("تفضل معنا", "Tafaddal ma'ana", "हामीसँग आउनुहोस्", "Warm invitation."),
        Phrase("نشرب الشاي معا", "Nashrab ash-shay ma'an", "हामी सँगै चिया पिउँछौं", "'Ma'an' = together."),
        Phrase("متى إجازتك؟", "Mata ijazatak?", "तपाईंको बिदा कहिले?", "Friendly question."),
        Phrase("أزور عائلتي قريبا", "Azooru a'ilati qareeban", "म छिट्टै परिवार भेट्न जान्छु", "'Qareeban' = soon."),
        Phrase("أنت صديق طيب", "Anta sadeeq tayyib", "तपाईं राम्रो साथी हुनुहुन्छ", "'Sadeeq' = friend."),
        Phrase("نلتقي يوم الجمعة", "Naltaqi yawm al-jumu'a", "शुक्रबार भेटौं", "'Jumu'a' = Friday.")))

)



data class Letter(val glyph: String, val name: String, val sound: String, val ne: String, val example: String, val joins: Boolean = true)
val LETTERS = listOf(
    Letter("ا","Alif","aa","आ","जस्तै: आमा",false), Letter("ب","Baa","b","ब","जस्तै: बाबु"),
    Letter("ت","Taa","t","त","जस्तै: तिमी"), Letter("ث","Thaa","th","थ","जिब्रो दाँतमा: थ"),
    Letter("ج","Jeem","j","ज","जस्तै: जाम"), Letter("ح","Haa","h","ह","घाँटीबाट: ह"),
    Letter("خ","Khaa","kh","ख","जस्तै: खाना, अलि कडा"), Letter("د","Daal","d","द","जस्तै: दाइ",false),
    Letter("ذ","Dhaal","dh","ध","जिब्रो दाँतमा: ध",false), Letter("ر","Raa","r","र","जस्तै: राम",false),
    Letter("ز","Zay","z","ज","जस्तै: जेब्रा",false), Letter("س","Seen","s","स","जस्तै: साथी"),
    Letter("ش","Sheen","sh","श","जस्तै: शान्ति"), Letter("ص","Saad","s","स","भारी स"),
    Letter("ض","Daad","d","ड","भारी ड"), Letter("ط","Taa (heavy)","t","ट","भारी ट"),
    Letter("ظ","Zaa","z","ज","भारी ज"), Letter("ع","Ayn","'","अ","घाँटीबाट अ"),
    Letter("غ","Ghayn","gh","ग","घाँटीबाट ग"), Letter("ف","Faa","f","फ","जस्तै: फोन"),
    Letter("ق","Qaaf","q","क","गहिरो क"), Letter("ك","Kaaf","k","क","जस्तै: कलम"),
    Letter("ل","Laam","l","ल","जस्तै: लामो"), Letter("م","Meem","m","म","जस्तै: माया"),
    Letter("ن","Noon","n","न","जस्तै: नाम"), Letter("ه","Haa","h","ह","जस्तै: हो"),
    Letter("و","Waaw","w / oo","व / ऊ","जस्तै: वास्ता",false), Letter("ي","Yaa","y / ee","य / ई","जस्तै: यता"))
data class JoinWord(val ar: String, val tiles: List<Pair<String,String>>, val roman: String, val ne: String)
val JOIN_WORDS = listOf(
    JoinWord("قلم", listOf("قَ" to "qa · क","لَ" to "la · ल","م" to "m · म्"), "qalam", "कलम (pen)"),
    JoinWord("كتاب", listOf("كِ" to "ki · कि","تَا" to "taa · ता","ب" to "b · ब्"), "kitaab", "किताब (book)"),
    JoinWord("باب", listOf("بَا" to "baa · बा","ب" to "b · ब्"), "baab", "ढोका (door)"),
    JoinWord("ماء", listOf("مَا" to "maa · मा","ء" to "' · अ"), "maa'", "पानी (water)"),
    JoinWord("بيت", listOf("بَيْ" to "bay · बै","ت" to "t · त्"), "bayt", "घर (house)"),
    JoinWord("نور", listOf("نُو" to "noo · नू","ر" to "r · र्"), "noor", "उज्यालो (light)"),
    JoinWord("سلام", listOf("سَ" to "sa · स","لَا" to "laa · ला","م" to "m · म्"), "salaam", "शान्ति (peace)"),
    JoinWord("شمس", listOf("شَمْ" to "sham · शम्","س" to "s · स्"), "shams", "घाम (sun)"))

class WaveView(ctx: android.content.Context) : View(ctx) {
    var active = false; var phase = 0f; var barColor = GREEN; var progress = 0f; var playedColor = SAND
    private val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = android.graphics.Paint.Cap.ROUND }
    override fun onDraw(c: android.graphics.Canvas) {
        super.onDraw(c)
        paint.strokeWidth = 4f * resources.displayMetrics.density
        val n = 28; val gap = width.toFloat() / n
        for (i in 0 until n) {
            paint.color = if (progress > 0f && i < progress * n) playedColor
                else if (progress > 0f) Color.argb(90, Color.red(barColor), Color.green(barColor), Color.blue(barColor))
                else barColor
            val base = 0.25f + 0.65f * kotlin.math.abs(kotlin.math.sin(i * 1.7f))
            val amp = if (active) base * (0.55f + 0.45f * kotlin.math.sin(phase + i * 0.9f)) else base * 0.5f
            val hh = height * amp.coerceIn(0.08f, 0.95f)
            c.drawLine(gap * i + gap / 2, (height - hh) / 2, gap * i + gap / 2, (height + hh) / 2, paint)
        }
    }
}

class WhiteboardView(ctx: android.content.Context) : View(ctx) {
    var guide = "ب"
    val strokes = mutableListOf<Pair<android.graphics.Path, Float>>()
    private var current: android.graphics.Path? = null
    private var lastX = 0f; private var lastY = 0f; private var midX = 0f; private var midY = 0f
    private var lastTime = 0L; var demoProgress = 1f
    private val guidePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(46, Color.red(GREEN), Color.green(GREEN), Color.blue(GREEN)); textAlign = android.graphics.Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD }
    private val strokePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = GREEN; style = android.graphics.Paint.Style.STROKE
        strokeCap = android.graphics.Paint.Cap.ROUND; strokeJoin = android.graphics.Paint.Join.ROUND }
    private val dotPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = SAND }
    private val bgPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = SURFACE }
    private var activePointerId = MotionEvent.INVALID_POINTER_ID
    override fun onDraw(c: android.graphics.Canvas) {
        super.onDraw(c)
        c.drawRoundRect(android.graphics.RectF(0f, 0f, width.toFloat(), height.toFloat()),
            24f * resources.displayMetrics.density, 24f * resources.displayMetrics.density, bgPaint)
        guidePaint.textSize = minOf(width, height) * if (guide.length > 2) 0.42f else 0.62f
        val fm = guidePaint.fontMetrics
        val cy = height / 2f - (fm.ascent + fm.descent) / 2f
        if (demoProgress < 1f) {
            c.save()
            // Animated instruction: letter reveals right-to-left (Arabic writing direction)
            c.clipRect(width * (1f - demoProgress), 0f, width.toFloat(), height.toFloat())
            guidePaint.color = Color.argb(120, Color.red(GREEN), Color.green(GREEN), Color.blue(GREEN))
            c.drawText(guide, width / 2f, cy, guidePaint)
            c.restore()
            guidePaint.color = Color.argb(46, Color.red(GREEN), Color.green(GREEN), Color.blue(GREEN))
            val dotX = width * (1f - demoProgress)
            c.drawCircle(dotX, height * 0.32f, 10f * resources.displayMetrics.density, dotPaint)
        }
        c.drawText(guide, width / 2f, cy, guidePaint)
        // Start hint: gold dot top-right (start here, right to left)
        c.drawCircle(width * 0.82f, height * 0.16f, 7f * resources.displayMetrics.density, dotPaint)
        for ((path, w) in strokes) { strokePaint.strokeWidth = w; c.drawPath(path, strokePaint) }
        current?.let { strokePaint.strokeWidth = currentWidth; c.drawPath(it, strokePaint) }
    }
    private var currentWidth = 14f
    override fun onTouchEvent(e: MotionEvent): Boolean {
        parent?.requestDisallowInterceptTouchEvent(true)
        val density = resources.displayMetrics.density
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                if (activePointerId != MotionEvent.INVALID_POINTER_ID) return true
                activePointerId = e.getPointerId(0)
                current = android.graphics.Path().apply { moveTo(e.x, e.y) }
                lastX = e.x; lastY = e.y; midX = e.x; midY = e.y; lastTime = e.eventTime
                currentWidth = 13f * density; invalidate() }
            MotionEvent.ACTION_POINTER_DOWN -> { /* second finger ignored: one pencil only */ }
            MotionEvent.ACTION_MOVE -> {
                val path = current ?: return true
                val idx = e.findPointerIndex(activePointerId); if (idx < 0) return true
                val ex = e.getX(idx); val ey = e.getY(idx)
                // Historical points + quadratic-bezier midpoint smoothing: pencil feel, no jagged segments
                for (h in 0 until e.historySize) {
                    val hx = e.getHistoricalX(idx, h); val hy = e.getHistoricalY(idx, h)
                    val nmx = (lastX + hx) / 2f; val nmy = (lastY + hy) / 2f
                    path.quadTo(lastX, lastY, nmx, nmy); lastX = hx; lastY = hy; midX = nmx; midY = nmy
                }
                val dt = maxOf(1L, e.eventTime - lastTime).toFloat()
                val dist = kotlin.math.hypot(ex - lastX, ey - lastY)
                val speed = dist / dt
                currentWidth = (15f - minOf(6f, speed * 2.2f)) * density
                val nmx = (lastX + ex) / 2f; val nmy = (lastY + ey) / 2f
                path.quadTo(lastX, lastY, nmx, nmy)
                lastX = ex; lastY = ey; lastTime = e.eventTime; invalidate() }
            MotionEvent.ACTION_UP -> {
                if (e.getPointerId(e.actionIndex) == activePointerId) {
                    current?.let { it.lineTo(e.getX(e.actionIndex), e.getY(e.actionIndex)); strokes.add(it to currentWidth) }
                    current = null; activePointerId = MotionEvent.INVALID_POINTER_ID; invalidate() } }
            MotionEvent.ACTION_POINTER_UP -> {
                if (e.getPointerId(e.actionIndex) == activePointerId) {
                    // Pencil lifted while another finger rests: commit, ignore the rest.
                    current?.let { strokes.add(it to currentWidth) }
                    current = null; activePointerId = MotionEvent.INVALID_POINTER_ID; invalidate() } }
            MotionEvent.ACTION_CANCEL -> {
                // Interrupted stroke is discarded, never committed half-drawn.
                current = null; activePointerId = MotionEvent.INVALID_POINTER_ID; invalidate() }
        }
        return true
    }
    fun clearAll() { strokes.clear(); current = null; invalidate() }
    fun undo() { if (strokes.isNotEmpty()) strokes.removeAt(strokes.size - 1); invalidate() }
    fun scorePercent(): Int {
        if (strokes.isEmpty() || width == 0 || height == 0) return 0
        val size = 220
        val guideBmp = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
        val gc = android.graphics.Canvas(guideBmp)
        val gp = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK; textAlign = android.graphics.Paint.Align.CENTER; typeface = Typeface.DEFAULT_BOLD
            textSize = size * if (guide.length > 2) 0.42f else 0.62f }
        val fm = gp.fontMetrics
        gc.drawText(guide, size / 2f, size / 2f - (fm.ascent + fm.descent) / 2f, gp)
        val userBmp = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
        val uc = android.graphics.Canvas(userBmp)
        val sx = size.toFloat() / width; val sy = size.toFloat() / height
        uc.scale(sx, sy)
        val up = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK; style = android.graphics.Paint.Style.STROKE
            strokeCap = android.graphics.Paint.Cap.ROUND; strokeJoin = android.graphics.Paint.Join.ROUND }
        for ((path, w) in strokes) { up.strokeWidth = w * 1.6f; uc.drawPath(path, up) }
        var guidePx = 0; var covered = 0; var outside = 0; var userPx = 0
        for (y in 0 until size) for (x in 0 until size) {
            val g = android.graphics.Color.alpha(guideBmp.getPixel(x, y)) > 40
            val u = android.graphics.Color.alpha(userBmp.getPixel(x, y)) > 40
            if (g) guidePx++
            if (u) userPx++
            if (g && u) covered++
            if (u && !g) outside++
        }
        if (guidePx == 0 || userPx == 0) return 0
        val coverage = covered.toFloat() / guidePx
        val outsideRatio = outside.toFloat() / userPx
        return (coverage * 115f - outsideRatio * 35f).toInt().coerceIn(0, 100)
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
    // Read the real installed version from the package, never a hardcoded
    // string: v0.5.4 shipped with appVersion="0.5.3", so the updater thought
    // 0.5.4 was always newer and re-prompted on every open (updater loop).
    val appVersion: String by lazy {
        try { packageManager.getPackageInfo(packageName, 0).versionName ?: "0.7.0" }
        catch (e: Exception) { "0.7.0" } }
    var updateCardShowing = false
    var recorder: MediaRecorder? = null; var recordFile: File? = null; var recording = false
    var letterIdx = 1; var joinWordIdx = 0; var joinPicked = mutableListOf<Int>(); var joinDone = false
    var quizType = "listening"; var quizIdx = 0; var quizAnswered = false; var quizSelected = -1
    var reviewSpeakKey = ""; var reviewSpeakScore = -1
    var matchLeft = -1; var matchDone = mutableSetOf<Int>(); var buildPicked = mutableListOf<Int>()
    var chunkIdx = 0; var audioSpeed = 1.0f; var convMode = "bilingual"; var shadowGap = false; var convCat = "Office (Boss / Supervisor)"
    var meaningVoiceNote = ""; val audioRowViews = mutableMapOf<Int, LinearLayout>()
    var upNextHolder: LinearLayout? = null
    var waveView: WaveView? = null; var waveHandlerOn = false
    val playIconViews = mutableMapOf<String, ImageView>()
    val playTextBtns = mutableMapOf<String, Pair<Button, String>>()
    var headerIconWrap: FrameLayout? = null
    var bottomNavView: LinearLayout? = null; var imeBottom = 0
    var stepStartMs = 0L; var recPlayer: MediaPlayer? = null; var recPlaying = false; var recPaused = false
    var buildingScreen = false; var pendingShow: String? = null
    var audioStepToken = 0; var nextScheduledToken = -1
    var cachedScenes: List<JSONObject>? = null; var cachedNumbers: List<JSONObject>? = null
    var cachedVocab: List<JSONObject>? = null
    var vocabLimit = 30; var talkScrollBottom = false
    var obStep = 0; var obScript = ""; var obGoal = ""; var obMinutes = 10
    var planDraftMin = -1; var planDraftHour = -1; var planDraftMinute = -1
    var sheetOverlay: FrameLayout? = null; var sheetPanel: LinearLayout? = null
    var sheetScrim: View? = null; var sheetDismissing = false
    var largeTitleTv: TextView? = null; var largeSubTv: TextView? = null; var largeHairline: View? = null
    val wbCoinAwarded = mutableSetOf<String>()
    fun fmt(n: Int): String = java.text.NumberFormat.getIntegerInstance(Locale.US).format(n)
    fun plural(n: Int, one: String, many: String) = "$n " + if (n == 1) one else many
    fun TextView.tabular(): TextView { fontFeatureSettings = "tnum"; return this }

    fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    fun lp(top: Int = 0, bottom: Int = 0) = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(top); bottomMargin = dp(bottom) }
    fun bg(color: Int, radius: Int, edge: Int = 0): GradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE; setColor(color); cornerRadius = dp(radius).toFloat()
        if (color == WHITE || color == SURFACE) setStroke(dp(1), BORDER)
        if (edge != 0) setStroke(dp(2), edge)
    }
    fun tv(text: String, size: Float = 15f, bold: Boolean = false, color: Int = INK): TextView = TextView(this).apply {
        // Caption floor 12sp: smaller text clips first at large font scale.
        this.text = text; textSize = maxOf(12f, size); setTextColor(color)
        // Pure-Arabic text reads RTL even inside LTR rows; mixed lines keep bidi.
        if (text.any { it in '\u0600'..'\u06FF' } && text.none { it in 'A'..'Z' || it in 'a'..'z' })
            textDirection = View.TEXT_DIRECTION_RTL
        typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        // Tracking: titles tighter, captions airier — Latin/Nepali only.
        // Any Arabic in the string means NO letterSpacing: it breaks joining.
        val hasArabic = text.any { it in '\u0600'..'\u06FF' }
        val hasDevanagari = text.any { it in '\u0900'..'\u097F' }
        // Apple tracking: tighten large, airy captions. Never Arabic (joining),
        // never negative on Devanagari.
        if (!hasArabic) letterSpacing = when {
            hasDevanagari -> if (size <= 12.5f) 0.01f else 0f
            size >= 28f -> -0.02f; size >= 20f -> -0.015f
            size <= 12.5f -> 0.02f; else -> 0f }
        // Apple leading, script-aware: Arabic >=1.3 (diacritics),
        // Devanagari 1.4 body, Latin titles tight / body loose.
        setLineSpacing(0f, when {
            hasArabic -> 1.3f
            hasDevanagari -> if (size >= 20f) 1.3f else 1.4f
            size >= 28f -> 1.15f; size >= 18f -> 1.2f; else -> 1.3f })
        includeFontPadding = true; pressable(this)
    }
    fun materialIcon(name: String, tint: Int, sizeDp: Int = 20): android.graphics.drawable.Drawable? {
        val id = resources.getIdentifier(name, "drawable", packageName)
        if (id == 0) return null
        val d = getDrawable(id)?.mutate() ?: return null
        d.setTint(tint); d.setBounds(0, 0, dp(sizeDp), dp(sizeDp)); return d
    }
    fun btn(rawText: String, fill: Int = GREEN, fg: Int = WHITE, h: Int = 48, enabled: Boolean = true, click: () -> Unit): Button = Button(this).apply {
        val text = rawText.replace(Regex("^[\\u2190-\\u2BFF\\uD83C-\\uDBFF\\uDC00-\\uDFFF\\uFE0F\\u25B6\\u23F8\\u2699\\u2764\\u2665\\u2661\\s]+"), "").trim().ifEmpty { rawText.trim() }
        this.text = text; textSize = 14f; setTextColor(if (enabled) fg else MUTED); isAllCaps = false
        typeface = Typeface.DEFAULT_BOLD; background = bg(if (enabled) fill else GREENSOFT, 999)
        isEnabled = enabled; alpha = if (enabled) 1f else 0.75f
        stateListAnimator = null; minHeight = dp(h); contentDescription = text
        setSingleLine(false); maxLines = 2; ellipsize = android.text.TextUtils.TruncateAt.END
        setPadding(dp(12), dp(6), dp(12), dp(6))
        if (enabled) { pressable(this); setOnClickListener { click() } }
        val lower = text.lowercase()
        val iconName = when { lower == "play" || lower == "resume" -> "ic_m_play"; lower == "pause" -> "ic_m_pause"; else -> null }
        if (iconName != null) { compoundDrawablePadding = dp(6); setCompoundDrawables(materialIcon(iconName, fg, 18), null, null, null) }
    }
    fun card(fill: Int = SURFACE, radius: Int = 22, pad: Int = 16): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; background = bg(fill, radius)
        setPadding(dp(pad), dp(pad), dp(pad), dp(pad)); elevation = dp(2).toFloat(); pressable(this)
    }
    fun row(): LinearLayout = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL; pressable(this) }
    fun add(parent: LinearLayout, v: View, top: Int = 0) { parent.addView(v, lp(top)) }
    fun toast(msg: String) { Toast.makeText(this, msg, Toast.LENGTH_SHORT).show() }
    fun reducedMotion(): Boolean = try {
        android.provider.Settings.Global.getFloat(contentResolver,
            android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f } catch (e: Exception) { false }
    // Haptics: same-frame with the visual they confirm. Respects the
    // system haptic setting and the Settings toggle; API28 fallback
    // constants where CONFIRM/REJECT (API30) do not exist yet.
    fun haptic(v: View?, kind: String) {
        if (!store.optBoolean("haptics", true)) return
        val sysOn = try { android.provider.Settings.System.getInt(contentResolver,
            android.provider.Settings.System.HAPTIC_FEEDBACK_ENABLED, 1) != 0 }
            catch (e: Exception) { true }
        if (!sysOn) return
        val modern = android.os.Build.VERSION.SDK_INT >= 30
        val c = when (kind) {
            "reject" -> if (modern) HapticFeedbackConstants.REJECT else HapticFeedbackConstants.LONG_PRESS
            "confirm" -> if (modern) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.VIRTUAL_KEY
            else -> HapticFeedbackConstants.CLOCK_TICK }
        (v ?: window.decorView).performHapticFeedback(c) }
    val feedbackAnims = java.util.WeakHashMap<View, ValueAnimator>()
    val pressAlpha = java.util.WeakHashMap<View, Float>()
    // Press feedback lands on ACTION_DOWN (scale 0.97, 120ms strong ease-out),
    // not on release: a click-time bounce is cancelled by the screen swap it
    // triggers and never renders. Returns false so click/scroll still work;
    // only clickable views animate, so cards/rows can carry it safely.
    fun pressable(v: View): View {
        v.setOnTouchListener { view, e ->
            // Logic locks (gameBusy/gameAnswered) live in click handlers,
            // never here: press feedback renders even while input is locked.
            if (view.isClickable && view.isEnabled) when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> if (reducedMotion()) {
                    // Reduced motion: opacity feedback, not none.
                    if (!pressAlpha.containsKey(view)) pressAlpha[view] = view.alpha
                    view.animate().alpha((pressAlpha[view] ?: 1f) * 0.78f)
                        .setDuration(Motion.PRESS).setInterpolator(Motion.EASE_OUT).start() }
                    else view.animate().scaleX(0.97f).scaleY(0.97f)
                        .setDuration(Motion.PRESS).setInterpolator(Motion.EASE_OUT).start()
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                    if (reducedMotion()) view.animate().alpha(pressAlpha.remove(view) ?: 1f)
                        .setDuration(Motion.PRESS).setInterpolator(Motion.EASE_OUT).start()
                    else view.animate().scaleX(1f).scaleY(1f)
                        .setDuration(Motion.PRESS).setInterpolator(Motion.EASE_OUT).start()
            }
            false }
        return v }
    // Gentle repeating pulse while a state is active (recording/listening);
    // stops itself when the state ends or the view leaves the window.
    fun pulseWhile(v: View, active: () -> Boolean) {
        if (reducedMotion() || !active() || !v.isAttachedToWindow) return
        v.animate().scaleX(1.06f).scaleY(1.06f).setDuration(450).setInterpolator(Motion.EASE_IN_OUT)
            .withEndAction {
                if (active() && v.isAttachedToWindow)
                    v.animate().scaleX(1f).scaleY(1f).setDuration(450).setInterpolator(Motion.EASE_IN_OUT)
                        .withEndAction { pulseWhile(v, active) }.start()
                else v.animate().scaleX(1f).scaleY(1f).setDuration(Motion.PRESS)
                    .setInterpolator(Motion.EASE_OUT).start()
            }.start() }
    // Dialog enter/exit: scale 0.96 + fade in 200ms, out 160ms (modal, centre pivot).
    fun dialogEnter(d: Dialog, col: View) {
        d.show()
        if (reducedMotion()) return
        col.alpha = 0f; col.scaleX = 0.96f; col.scaleY = 0.96f
        col.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(Motion.DIALOG_IN)
            .setInterpolator(Motion.EASE_OUT).start() }
    fun dialogExit(d: Dialog, col: View, after: () -> Unit = {}) {
        if (reducedMotion() || !col.isAttachedToWindow) { d.dismiss(); after(); return }
        col.animate().alpha(0f).scaleX(0.96f).scaleY(0.96f).setDuration(Motion.DIALOG_OUT)
            .setInterpolator(Motion.EASE_OUT)
            .withEndAction { d.dismiss(); after() }.start() }
    fun icon3(name: String, sizeDp: Int, desc: String = ""): ImageView = ImageView(this).apply {
        val id = resources.getIdentifier("ic3_" + name, "drawable", packageName)
        if (id != 0) setImageResource(id)
        else background = bg(SANDSOFT, 999, SAND) // visible fallback: a typo'd icon name must not ship invisible
        scaleType = ImageView.ScaleType.FIT_CENTER; contentDescription = desc
        val pad = dp(maxOf(2, sizeDp / 12)); setPadding(pad, pad, pad, pad)
        layoutParams = LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp)); pressable(this) }
    fun chip(text: String, sel: Boolean, click: () -> Unit): Button =
        btn(text, if (sel) GREEN else SURFACE, if (sel) WHITE else INK, 48, click = click).apply {
            textSize = 13f; if (!sel) background = bg(SURFACE, 999, BORDER) }
    fun thinProgress(done: Int, total: Int, tint: Int = GREEN, track: Int = BORDER): ProgressBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
        max = maxOf(1, total); progress = done.coerceIn(0, maxOf(1, total))
        progressTintList = android.content.res.ColorStateList.valueOf(tint)
        progressBackgroundTintList = android.content.res.ColorStateList.valueOf(track)
        layoutParams = LinearLayout.LayoutParams(-1, dp(8)) }
    fun screenHeader(title: String, sub: String, icon: String? = null, back: Boolean = false,
                     iconClick: (() -> Unit)? = null, large: Boolean = false) {
        val r = row()
        if (back) r.addView(tv("‹", 30f, true, LINK).apply { gravity = Gravity.CENTER
            contentDescription = "Back"; setOnClickListener { goBack() } },
            LinearLayout.LayoutParams(dp(48), dp(48)))
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val titleTv = tv(title, if (large) 34f else 24f, true)
        val subTv = tv(sub, 13f, false, MUTED)
        if (large) { largeTitleTv = titleTv; largeSubTv = subTv
            titleTv.pivotX = 0f; titleTv.pivotY = 0f }
        col.addView(titleTv); col.addView(subTv, lp(2))
        r.addView(col, LinearLayout.LayoutParams(0, -2, 1f))
        if (icon != null) {
            val wrap = FrameLayout(this).apply { background = bg(GREENSOFT, 999)
                if (iconClick != null) { pressable(this); setOnClickListener { iconClick() } } }
            if (iconClick != null) headerIconWrap = wrap
            wrap.addView(icon3(icon, 44, ""), FrameLayout.LayoutParams(dp(44), dp(44), Gravity.CENTER))
            r.addView(wrap, LinearLayout.LayoutParams(dp(52), dp(52)))
        }
        add(content, r)
        if (large) { val hair = View(this).apply { setBackgroundColor(BORDER); alpha = 0f }
            largeHairline = hair
            content.addView(hair, LinearLayout.LayoutParams(-1, dp(1)).apply { topMargin = dp(8) }) }
    }
    fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    fun epochDay(): Long = System.currentTimeMillis() / 86400000L
    fun lettersLearned(): MutableSet<Int> { val st = mutableSetOf<Int>()
        val a = store.optJSONArray("letters") ?: JSONArray()
        for (i in 0 until a.length()) st.add(a.optInt(i)); return st }
    fun markLetter(i: Int) { val st = lettersLearned(); if (st.add(i)) {
        store.put("letters", JSONArray(st.toList())); addGoal(1); save() } }
    fun goalMap(): JSONObject = store.optJSONObject("goalDays") ?: JSONObject().also { store.put("goalDays", it) }
    fun goalToday(): Int = goalMap().optInt(todayKey(), 0)
    fun addGoal(min: Int) { val g = goalMap(); g.put(todayKey(), minOf(30, g.optInt(todayKey(), 0) + min)); touchActivity(); save() }
    fun weekKey(): String { val c = Calendar.getInstance(); c.firstDayOfWeek = Calendar.MONDAY
        return "${c.get(Calendar.YEAR)}-W${c.get(Calendar.WEEK_OF_YEAR)}" }
    fun freezeLeft(): Int { if (store.optString("freezeWeek") != weekKey()) {
            store.put("freezeWeek", weekKey()); store.put("freezeLeft", 2); save() }
        return store.optInt("freezeLeft", 2) }
    // Any real activity counts: lesson, review, game, audio (via addGoal /
    // addCoins / startSteps). Missed days auto-use up to 2 free freezes/week.
    fun touchActivity() {
        val today = epochDay(); val last = store.optLong("lastActiveDay", -1L)
        if (last == today) return
        if (last < 0L) { store.put("lastActiveDay", today)
            if (store.optInt("streak") < 1) store.put("streak", 1); return }
        val gap = today - last
        if (gap <= 1L) store.put("streak", store.optInt("streak") + 1)
        else { val missed = (gap - 1).toInt(); val use = minOf(missed, freezeLeft())
            if (use > 0) { store.put("freezeLeft", freezeLeft() - use)
                toast("Streak freeze used ($use) — streak safe. ${freezeLeft()} left this week.") }
            store.put("streak", if (use >= missed) store.optInt("streak") + 1 else 1) }
        store.put("lastActiveDay", today); store.put("lastDay", todayKey()); save() }
    fun reviewObj(): JSONObject = store.optJSONObject("review") ?: JSONObject().also { store.put("review", it) }
    // Ladder 1/3/7/14/30/60 days. Existing entries keep their due date and
    // stage (0-2 from the old ladder map onto the same first intervals);
    // correct answers now keep climbing instead of graduating at 7 days.
    val reviewLadder = listOf(1L, 3L, 7L, 14L, 30L, 60L)
    fun scheduleReview(key: String, correct: Boolean) {
        val r = reviewObj(); val cur = r.optJSONObject(key)
        if (!correct) { r.put(key, JSONObject().put("due", epochDay() + 1).put("stage", 0).put("wrong", (cur?.optInt("wrong") ?: 0) + 1)) }
        else if (cur != null) { val stage = cur.optInt("stage") + 1
            if (stage >= reviewLadder.size) r.remove(key)
            else r.put(key, JSONObject().put("due", epochDay() + reviewLadder[stage]).put("stage", stage).put("wrong", cur.optInt("wrong"))) }
        save()
    }
    fun reviewStage(key: String): Int = reviewObj().optJSONObject(key)?.optInt("stage") ?: 0
    fun nextReviewLabel(key: String): String? {
        val o = reviewObj().optJSONObject(key) ?: return null
        val d = o.optLong("due") - epochDay()
        return when { d <= 0L -> "Review due today"; d == 1L -> "Next review tomorrow"
            else -> "Next review in $d days" } }
    fun reviewDueByArabic(): Map<String, String> { val out = mutableMapOf<String, String>()
        val r = reviewObj(); val it = r.keys()
        while (it.hasNext()) { val k = it.next(); val ph = phraseForKey(k)
            val label = nextReviewLabel(k)
            if (ph != null && label != null) out[ph.ar] = label }
        return out }
    fun dueReviewKeys(): List<String> { val r = reviewObj(); val out = mutableListOf<String>()
        val it = r.keys(); while (it.hasNext()) { val k = it.next()
            if ((r.optJSONObject(k)?.optLong("due") ?: Long.MAX_VALUE) <= epochDay()) out.add(k) }
        return out }
    fun phraseForKey(key: String): Phrase? { val p = key.split(":")
        if (p.size == 2) { val li = p[0].toIntOrNull(); val ii = p[1].toIntOrNull()
            if (li != null && ii != null && li in LESSONS.indices && ii in LESSONS[li].items.indices)
                return LESSONS[li].items[ii] }
        if (key.startsWith("talk:")) { val ar = key.removePrefix("talk:")
            val arr = store.optJSONArray("talkWords") ?: JSONArray()
            for (i in 0 until arr.length()) { val o = arr.optJSONObject(i)
                if (o?.optString("ar") == ar) return Phrase(ar, o.optString("roman"), o.optString("ne")) }
            return Phrase(ar, "", "Talk new word") }
        return null }
    fun weakWrongCount(): Int { val r = reviewObj(); var wrong = 0
        val it = r.keys(); while (it.hasNext()) wrong += r.optJSONObject(it.next())?.optInt("wrong") ?: 0
        return wrong }
    fun weakLetterGlyphs(): String { val wrong = weakWrongCount()
        return if (wrong == 0) "none yet" else "ع · خ · غ ($wrong mistakes)" }

    // ---- Phase 5: study plan, onboarding, letter order ----
    fun planMinutes(): Int = store.optInt("planMinutes", 5).let { if (it in listOf(5,10,20)) it else 5 }
    fun planHour(): Int = store.optInt("planHour", 19).coerceIn(0, 23)
    fun planMinute(): Int = store.optInt("planMinute", 0).coerceIn(0, 59)
    fun planTimeLabel(h: Int = planHour(), m: Int = planMinute()): String = "%02d:%02d".format(h, m)
    // Honest estimate, shown as such: Level 1 ≈ 600 study minutes
    // (12 lessons × 30 + 28 letters × 5 + Basics sections ≈ 100).
    // Done minutes come from real progress only: finished Level 1
    // lessons and learned letters. Missed days push the date out.
    fun level1DoneMinutes(): Int =
        doneSet().count { it < 12 } * 30 + lettersLearned().size * 5
    fun level1RemainingMinutes(): Int = maxOf(0, 600 - level1DoneMinutes())
    fun finishDateLabel(minutesPerDay: Int): String {
        val left = level1RemainingMinutes()
        if (left <= 0) return "Level 1 study target reached — keep reviewing"
        val days = (left + minutesPerDay - 1) / minutesPerDay
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, days) }
        val date = SimpleDateFormat("d MMM yyyy", Locale.US).format(cal.time)
        return "Finish Level 1 by ~$date · $days days at $minutesPerDay min/day ($left of ~600 min left)"
    }
    fun hasProgress(): Boolean = doneSet().isNotEmpty() || lettersLearned().isNotEmpty() ||
        store.optInt("xp") > 0 || store.optInt("streak") > 0 ||
        (store.optJSONObject("goalDays")?.length() ?: 0) > 0
    val freqGlyphs = listOf("ا","ل","م","ن","ه","ي","ر","ب","ت","و")
    fun letterOrderFreq(): Boolean = store.optString("letterOrder", "freq") != "alpha"
    fun letterOrderIndices(): List<Int> {
        if (!letterOrderFreq()) return (0 until 28).toList()
        val first = freqGlyphs.mapNotNull { g -> LETTERS.indexOfFirst { it.glyph == g }.takeIf { it >= 0 } }
        return first + (0 until 28).filter { it !in first }
    }
    fun letterOrderToggle() {
        val r = row()
        r.addView(chip("Most used first", letterOrderFreq()) {
            store.put("letterOrder", "freq"); save(); show(screen) },
            LinearLayout.LayoutParams(0, dp(48), 1f).apply { rightMargin = dp(8) })
        r.addView(chip("ا ب ت order", !letterOrderFreq()) {
            store.put("letterOrder", "alpha"); save(); show(screen) },
            LinearLayout.LayoutParams(0, dp(48), 1f))
        add(content, r, 12)
        add(content, tv(if (letterOrderFreq())
            "First letters already read: من · ما · لا · هل · هي · لم"
            else "ا ب ت order unlocks fewer real words early: باب · تاب · حج",
            12f, false, MUTED), 8)
    }
    fun studyPlanCard() {
        if (planDraftMin < 0) { planDraftMin = planMinutes(); planDraftHour = planHour(); planDraftMinute = planMinute() }
        val c = card(SURFACE, 22, 16)
        c.addView(tv("Study plan", 15f, true))
        c.addView(tv("Minutes a day + reminder time. Finish date recalculates from your real progress — miss a day, it moves.", 12f, false, MUTED), lp(4))
        val chips = row()
        for (m in listOf(5, 10, 20)) chips.addView(chip("$m min", planDraftMin == m) {
            planDraftMin = m; show("learn") },
            LinearLayout.LayoutParams(0, dp(48), 1f).apply { rightMargin = dp(8) })
        c.addView(chips, lp(10))
        val tr = row()
        tr.addView(tv("Reminder ${planTimeLabel(planDraftHour, planDraftMinute)} daily", 13f, true, LINK),
            LinearLayout.LayoutParams(0, -2, 1f))
        tr.addView(btn("Change time", SURFACE, GREEN, 48) {
            android.app.TimePickerDialog(this, { _, h, min ->
                planDraftHour = h; planDraftMinute = min; show("learn") },
                planDraftHour, planDraftMinute, true).show() },
            LinearLayout.LayoutParams(dp(130), dp(48)))
        c.addView(tr, lp(10))
        val fin = card(SANDSOFT, 16, 12)
        fin.addView(tv(finishDateLabel(planDraftMin), 13f, true, LINK).apply { gravity = Gravity.CENTER })
        c.addView(fin, lp(10))
        c.addView(btn("Save plan", GREEN, WHITE, 50) {
            store.put("planMinutes", planDraftMin); store.put("planHour", planDraftHour)
            store.put("planMinute", planDraftMinute); save()
            if (store.optBoolean("reminder", false)) scheduleReminder()
            toast("Plan saved: $planDraftMin min/day, reminder ${planTimeLabel(planDraftHour, planDraftMinute)}")
            show("learn") }, lp(10))
        add(content, c, 14)
    }
    fun onboardingScreen() {
        screenHeader("Arabic Path · अरबी बाटो", "3 questions · तपाईंको plan बनाऔं", "book")
        add(content, thinProgress(obStep + 1, 3), 16)
        fun option(label: String, sub: String, sel: Boolean, click: () -> Unit) {
            val c = card(if (sel) GREENSOFT else SURFACE, 20, 16)
            c.addView(tv(label, 16f, true, if (sel) GREEN else INK))
            c.addView(tv(sub, 12f, false, MUTED), lp(2))
            c.setOnClickListener { click() }
            add(content, c, 10)
        }
        when (obStep) {
            0 -> { add(content, tv("Arabic script चिन्नुहुन्छ?", 20f, true), 18)
                option("No, not yet", "Start from Letter 1 in Basics — reading first", obScript == "no") {
                    obScript = "no"; obStep = 1; show("onboarding") }
                option("A little", "Quick joining check, then words", obScript == "little") {
                    obScript = "little"; obStep = 1; show("onboarding") }
                option("I can read", "Straight to Lesson 1 words", obScript == "read") {
                    obScript = "read"; obStep = 1; show("onboarding") } }
            1 -> { add(content, tv("Main goal के हो?", 20f, true), 18)
                option("Work in the Gulf", "Boss, salary, safety phrases first", obGoal == "work") {
                    obGoal = "work"; obStep = 2; show("onboarding") }
                option("Daily life", "Shop, food, room phrases first", obGoal == "daily") {
                    obGoal = "daily"; obStep = 2; show("onboarding") }
                option("Travel", "Taxi, street, directions first", obGoal == "travel") {
                    obGoal = "travel"; obStep = 2; show("onboarding") } }
            2 -> { add(content, tv("Day मा कति minutes?", 20f, true), 18)
                for (m in listOf(5, 10, 20)) option("$m min/day",
                    if (m == 5) "Small and daily beats long and rare" else "Faster finish, same plan card on Today",
                    obMinutes == m) { obMinutes = m; obStep = 3; show("onboarding") } }
            else -> { add(content, tv("Your plan is ready", 20f, true), 18)
                val firstLesson = when (obScript) {
                    "little" -> "Joining letters check in Basics"
                    "read" -> "Lesson 1 · ${LESSONS[0].title}"
                    else -> "Basics Letter 1 · ${LETTERS[letterOrderIndices()[0]].glyph} ${LETTERS[letterOrderIndices()[0]].name}" }
                val pack = when (obGoal) {
                    "daily" -> "Shop phrases (Conversation Audio + Talk: At the shop)"
                    "travel" -> "Taxi / street phrases (Conversation Audio + Talk: Taxi)"
                    else -> "Boss & salary phrases (Conversation Audio + Talk: Boss at work)" }
                val c = card(SANDSOFT, 20, 16)
                c.addView(tv("First step: $firstLesson", 14f, true))
                c.addView(tv("First phrase pack: $pack", 13f, false, MUTED), lp(6))
                c.addView(tv(finishDateLabel(obMinutes), 13f, true, LINK), lp(6))
                add(content, c, 12)
                add(content, btn("Start learning ›", GREEN, WHITE, 54) {
                    store.put("onboarded", true); store.put("obScript", obScript)
                    store.put("obGoal", obGoal); store.put("planMinutes", obMinutes); save()
                    planDraftMin = -1
                    convCat = when (obGoal) { "daily" -> "Shop — Shopkeeper & Customer"
                        "travel" -> "Outside / Street People" else -> "Office (Boss / Supervisor)" }
                    talkScenarioIdx = when (obGoal) { "daily" -> 2; "travel" -> 4; else -> 0 }
                    history.clear()
                    when (obScript) {
                        "little" -> show("joining")
                        "read" -> { lessonIdx = 0; itemIdx = 0; selected = -1; answered = false; show("lesson") }
                        else -> { letterIdx = letterOrderIndices()[0]; show("letter") } }
                }, 14)
                add(content, btn("Change answers", SURFACE, GREEN, 48) { obStep = 0; show("onboarding") }, 10) }
        }
        if (obStep in 1..2) add(content, btn("‹ Back", SURFACE, GREEN, 48) {
            obStep--; show("onboarding") }, 14)
    }
    fun scheduleReminder() {
        if (!store.optBoolean("reminder", false)) return
        try { val intent = Intent(this, ReminderReceiver::class.java)
            val pi = android.app.PendingIntent.getBroadcast(this, 77, intent,
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE)
            val cal = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, planHour()); set(Calendar.MINUTE, planMinute())
                set(Calendar.SECOND, 0); if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1) }
            val am = getSystemService(ALARM_SERVICE) as android.app.AlarmManager
            am.setAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
        } catch (e: Exception) {} }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b); applyPalette(isNight()); applyBars(); load(); repeatCount = store.optInt("repeatCount", 2).coerceIn(1, 3); audioSpeed = store.optDouble("audioSpeed", 1.0).toFloat(); convMode = store.optString("convMode", "bilingual"); shadowGap = store.optBoolean("shadowGap", false)
        root = FrameLayout(this); root.setBackgroundColor(PAPER); setContentView(root)
        root.setOnApplyWindowInsetsListener { v, insets ->
            // adjustResize already shrinks the window for the keyboard, so pad
            // only system bars here (IME padding on top would double-pad).
            // Track IME height just to hide the bottom nav while typing.
            imeBottom = if (android.os.Build.VERSION.SDK_INT >= 30)
                insets.getInsets(android.view.WindowInsets.Type.ime()).bottom else 0
            val typing = imeBottom > dp(80)
            bottomNavView?.let { nav ->
                if (typing && nav.visibility == View.VISIBLE) {
                    if (reducedMotion()) nav.visibility = View.GONE
                    else nav.animate().alpha(0f).setDuration(Motion.PRESS)
                        .setInterpolator(Motion.EASE_OUT)
                        .withEndAction { if (imeBottom > dp(80)) nav.visibility = View.GONE }.start()
                } else if (!typing && nav.visibility != View.VISIBLE) {
                    nav.visibility = View.VISIBLE
                    if (reducedMotion()) nav.alpha = 1f
                    else { nav.alpha = 0f; nav.animate().alpha(1f).setDuration(Motion.PRESS)
                        .setInterpolator(Motion.EASE_OUT).start() }
                } }
            if (::content.isInitialized) content.setPadding(dp(20), dp(10), dp(20),
                if (typing) dp(24) else dp(108))
            v.setPadding(0, insets.systemWindowInsetTop, 0, insets.systemWindowInsetBottom); insets }
        root.requestApplyInsets()
        tts = TextToSpeech(this, this)
        scheduleReminder(); if (store.optBoolean("autoUpdate", true)) checkForUpdate(false)
        var startScreen = "learn"
        // Onboarding only for a truly new user. Existing progress is
        // never forced through it (Settings can redo it any time).
        if (!store.optBoolean("onboarded", false)) {
            if (hasProgress()) { store.put("onboarded", true); save() }
            else if (b == null) startScreen = "onboarding"
        }
        if (b != null) {
            startScreen = b.getString("screen", "learn") ?: "learn"
            lessonIdx = b.getInt("lessonIdx", 0).coerceIn(0, LESSONS.size - 1)
            itemIdx = b.getInt("itemIdx", 0).coerceIn(0, LESSONS[lessonIdx].items.size - 1)
            letterIdx = b.getInt("letterIdx", 1); quizIdx = b.getInt("quizIdx", 0)
            audioLesson = b.getInt("audioLesson", 0); audioItem = b.getInt("audioItem", 0)
            chunkIdx = b.getInt("chunkIdx", 0); numberCat = b.getInt("numberCat", 0)
            wbLevel = b.getInt("wbLevel", 0); wbIdx = b.getInt("wbIdx", 0)
            gameId = b.getString("gameId", "") ?: ""; gameScore = b.getInt("gameScore", 0)
            gameRound = b.getInt("gameRound", 0); talkScenarioIdx = b.getInt("talkScenarioIdx", -1)
            vocabCat = b.getString("vocabCat", "All") ?: "All"
            vocabQuery = b.getString("vocabQuery", "") ?: ""
            history.clear(); b.getStringArrayList("history")?.let { history.addAll(it) }
            b.getStringArrayList("wbCoins")?.let { wbCoinAwarded.addAll(it) }
        }
        show(startScreen)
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
            tts?.setSpeechRate(1.0f)
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) {}
                override fun onError(id: String?) { if (id == currentTtsId) scheduleNextStep(audioGen, 300) }
                override fun onDone(id: String?) { if (id == currentTtsId) scheduleNextStep(audioGen, audioSteps.getOrNull(audioStepIdx)?.gapAfter ?: 600) }
            })
        }
    }
    override fun onDestroy() { stopAudio(); tts?.shutdown(); handler.removeCallbacksAndMessages(null); super.onDestroy() }
    override fun onSaveInstanceState(out: Bundle) {
        super.onSaveInstanceState(out)
        out.putString("screen", screen); out.putInt("lessonIdx", lessonIdx)
        out.putInt("itemIdx", itemIdx); out.putInt("letterIdx", letterIdx)
        out.putInt("quizIdx", quizIdx); out.putInt("audioLesson", audioLesson)
        out.putInt("audioItem", audioItem); out.putInt("chunkIdx", chunkIdx)
        out.putInt("numberCat", numberCat); out.putInt("wbLevel", wbLevel)
        out.putInt("wbIdx", wbIdx); out.putString("gameId", gameId)
        out.putInt("gameScore", gameScore); out.putInt("gameRound", gameRound)
        out.putInt("talkScenarioIdx", talkScenarioIdx)
        out.putString("vocabCat", vocabCat); out.putString("vocabQuery", vocabQuery)
        out.putStringArrayList("history", ArrayList(history))
        out.putStringArrayList("wbCoins", ArrayList(wbCoinAwarded))
    }
    fun isNight(): Boolean =
        (resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES
    fun applyBars() {
        window.statusBarColor = PAPER; window.navigationBarColor = PAPER
        var flags = window.decorView.systemUiVisibility
        val light = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        flags = if (darkMode) flags and light.inv() else flags or light
        window.decorView.systemUiVisibility = flags
    }
    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        // Rotation / font-scale / night mode: re-apply palette, rebuild
        // same screen in place, scroll preserved by show().
        applyPalette(isNight()); applyBars()
        if (::root.isInitialized) { root.setBackgroundColor(PAPER); show(screen) }
    }

    fun load() {
        val f = File(filesDir, "store.json")
        store = if (f.exists()) try { JSONObject(f.readText()) } catch (e: Exception) { JSONObject() } else JSONObject()
        if (!store.has("xp")) { store.put("xp", 0); store.put("hearts", 5); store.put("done", JSONArray())
            store.put("favs", JSONArray()); store.put("streak", 0); store.put("lastDay", "") }
        // Streak now counts real activity, not app opens. Migration: old
        // lastDay counted as active, so existing streaks carry over intact.
        if (!store.has("lastActiveDay")) {
            store.put("lastActiveDay", if (store.optInt("streak") > 0) epochDay() else -1L); save() }
        freezeLeft() // refill 2 free freezes when a new week starts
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
        startSteps(listOf(AudioStep(text, "ar", 1.0f, 0, -1, "Playing Arabic")), "single:" + md5Hex(text))
    }
    fun toggleSingle(text: String, key: String, rateMul: Float = 1f) {
        if (audioPlaying && activeAudioKey == key) { if (audioPaused) resumeAudio() else pauseAudio() }
        else startSteps(listOf(AudioStep(text, "ar", 1.0f, 0, -1, "Playing Arabic", "", rateMul)), key)
    }
    fun playIcon(key: String, sizeDp: Int, desc: String, click: () -> Unit): ImageView {
        val iv = icon3("play", sizeDp, desc)
        iv.tag = sizeDp
        iv.setOnClickListener { click() }
        playIconViews[key] = iv
        refreshPlayControls()
        return iv
    }
    fun playTextBtn(key: String, label: String, fill: Int, fg: Int, h: Int, click: () -> Unit): Button {
        val b = btn(label, fill, fg, h, click = click)
        playTextBtns[key] = b to label
        refreshPlayControls()
        return b
    }
    fun refreshPlayControls() {
        for ((key, iv) in playIconViews) {
            val size = (iv.tag as? Int) ?: 64
            val playing = if (key == "recording") recPlaying && !recPaused
                else audioPlaying && activeAudioKey == key && !audioPaused
            val paused = if (key == "recording") recPlaying && recPaused
                else audioPlaying && activeAudioKey == key && audioPaused
            when {
                playing -> { iv.setImageDrawable(materialIcon("ic_m_pause", SAND, (size * 0.55f).toInt()))
                    iv.background = bg(GREENDARK, 999); iv.alpha = 1f; iv.contentDescription = "Pause" }
                paused -> { val id = resources.getIdentifier("ic3_play", "drawable", packageName)
                    if (id != 0) iv.setImageResource(id)
                    iv.background = null; iv.alpha = 0.7f; iv.contentDescription = "Resume" }
                else -> { val id = resources.getIdentifier("ic3_play", "drawable", packageName)
                    if (id != 0) iv.setImageResource(id)
                    iv.background = null; iv.alpha = 1f; iv.contentDescription = "Play" }
            }
        }
        for ((key, pair) in playTextBtns) {
            val (b, orig) = pair
            val playing = audioPlaying && activeAudioKey == key && !audioPaused
            val paused = audioPlaying && activeAudioKey == key && audioPaused
            b.text = when { playing -> "Pause"; paused -> "Resume"; else -> orig }
            b.setCompoundDrawables(materialIcon(if (playing) "ic_m_pause" else "ic_m_play",
                if (orig == "Slow" || orig == "Listen") GREEN else WHITE), null, null, null)
            b.compoundDrawablePadding = dp(6)
        }
        headerIconWrap?.alpha = if (audioPlaying && !audioPaused) 1f else 0.65f
    }
    fun nepaliText(p: Phrase): String =
        (if (p.neSpeak.isNotEmpty()) p.neSpeak else p.ne).substringBefore(" /").trim()
    fun englishOf(p: Phrase): String {
        val latin = p.ne.split("·", "/").map { it.trim() }.firstOrNull { t -> t.any { it in 'a'..'z' || it in 'A'..'Z' } }
        return latin ?: p.roman }
    fun itemSteps(p: Phrase, idx: Int, pitch: Float = 1.0f, withTranslation: Boolean = true): List<AudioStep> {
        val steps = mutableListOf<AudioStep>()
        for (r in 1..repeatCount)
            steps.add(AudioStep(p.ar, "ar", pitch, 450, idx, "Listening: Arabic (repeat $r of $repeatCount)"))
        if (withTranslation) {
            steps.add(AudioStep(nepaliText(p), "ne", 1.0f, 450, idx, "Nepali meaning", englishOf(p)))
            steps.add(AudioStep(p.ar, "ar", pitch, if (handsFree) 600 else 400, idx, "Arabic again"))
        }
        return steps
    }
    fun selectionKey() = "sel:$audioLesson:$numberCat"
    fun chunkSize() = 18
    fun chunkCount(): Int { val n = audioItems().size; return maxOf(1, (n + chunkSize() - 1) / chunkSize()) }
    fun chunkItems(): List<Phrase> { val items = audioItems()
        val from = (chunkIdx.coerceIn(0, chunkCount() - 1)) * chunkSize()
        return items.subList(from, minOf(items.size, from + chunkSize())) }
    fun fullSteps(fromItem: Int): List<AudioStep> {
        val items = audioItems(); if (items.isEmpty()) return emptyList()
        val start = fromItem.coerceIn(0, items.size - 1)
        if (audioLesson <= -2) {
            val steps = mutableListOf<AudioStep>()
            fun pitchOf(p: Phrase) = if (p.tip == "You") 1.12f else 0.88f
            when (convMode) {
                "arabic" -> for ((i, p) in items.withIndex())
                    steps.add(AudioStep(p.ar, "ar", pitchOf(p), if (shadowGap) 2500 else 600, i,
                        "Conversation Audio · Arabic only · ${p.tip}"))
                "whole" -> { for (r in 1..repeatCount) for ((i, p) in items.withIndex())
                        steps.add(AudioStep(p.ar, "ar", pitchOf(p), 500, i, "Conversation Arabic $r of $repeatCount · ${p.tip}"))
                    for ((i, p) in items.withIndex())
                        steps.add(AudioStep(nepaliText(p), "ne", 1.0f, 500, i, "Nepali translation · ${p.tip}", englishOf(p))) }
                else -> for ((i, p) in items.withIndex()) {
                    steps.add(AudioStep(p.ar, "ar", pitchOf(p), if (shadowGap) 2500 else 450, i,
                        "Conversation Audio · ${p.tip} · Arabic"))
                    steps.add(AudioStep(nepaliText(p), "ne", 1.0f, 500, i,
                        "Conversation Audio · ${p.tip} · Nepali meaning", englishOf(p))) }
            }
            return steps
        }
        if (!handsFree) return itemSteps(items[start], start)
        val chunk = chunkItems(); val base = chunkIdx.coerceIn(0, chunkCount() - 1) * chunkSize()
        val from = maxOf(start, base)
        return (from until minOf(items.size, base + chunkSize())).flatMap { itemSteps(items[it], it) }
    }
    fun startSteps(steps: List<AudioStep>, key: String) {
        touchActivity()
        if (steps.isEmpty()) return
        audioGen++; try { bundledPlayer?.release() } catch (e: Exception) {}; bundledPlayer = null
        try { tts?.stop() } catch (e: Exception) {}
        audioSteps = steps; audioStepIdx = 0; activeAudioKey = key
        audioPlaying = true; audioPaused = false; pausedBundled = false
        updateAudioUi()
        playStep()
    }
    fun playStep() {
        waitingGap = false; audioStepToken++
        if (audioStepIdx >= audioSteps.size) { finishAudio(); return }
        val step = audioSteps[audioStepIdx]; val gen = audioGen; stepStartMs = System.currentTimeMillis()
        if (step.itemIdx >= 0) audioItem = step.itemIdx
        updateAudioUi(step.status)
        if (step.lang == "ar") {
            try {
                val afd = assets.openFd("audio/" + md5Hex(step.text) + ".mp3")
                try { bundledPlayer?.release() } catch (e: Exception) {}; bundledPlayer = null
                val mp = MediaPlayer(); bundledPlayer = mp; pausedBundled = false
                mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length); afd.close()
                try { mp.playbackParams = mp.playbackParams.setSpeed(audioSpeed * step.rateMul).setPitch(step.pitch) } catch (e: Exception) {}
                mp.setOnCompletionListener {
                    try { it.release() } catch (e: Exception) {}
                    if (bundledPlayer === it) bundledPlayer = null
                    scheduleNextStep(gen, step.gapAfter)
                }
                mp.setOnErrorListener { _, _, _ -> if (bundledPlayer === mp) scheduleNextStep(gen, 300); true }
                mp.setOnPreparedListener {
                    if (bundledPlayer !== mp || gen != audioGen) { try { mp.release() } catch (e: Exception) {} }
                    else if (audioPlaying && !audioPaused) { try { mp.start() } catch (e: Exception) { scheduleNextStep(gen, 300) } }
                }
                mp.prepareAsync(); return
            } catch (e: Exception) { /* no bundled file: phone Arabic voice below, labelled in UI */ }
        }
        // Meaning is ALWAYS heard: Nepali voice -> Hindi voice reading Devanagari -> English.
        var speakText = step.text; var rate = audioSpeed
        if (step.lang == "ne") {
            rate = audioSpeed * 0.98f
            var r = tts?.setLanguage(Locale("ne", "NP")) ?: TextToSpeech.ERROR
            if (!ttsReady || r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
                r = tts?.setLanguage(Locale("hi", "IN")) ?: TextToSpeech.ERROR
                if (ttsReady && r != TextToSpeech.LANG_MISSING_DATA && r != TextToSpeech.LANG_NOT_SUPPORTED) {
                    meaningVoiceNote = "Meaning voice: Hindi voice reading Nepali text (no Nepali voice on this phone)"
                    updateAudioUi(step.status + " · Hindi voice")
                } else {
                    r = tts?.setLanguage(Locale.US) ?: TextToSpeech.ERROR
                    speakText = step.enText.ifEmpty { step.text }
                    meaningVoiceNote = "Meaning voice: English (no Nepali/Hindi voice on this phone)"
                    updateAudioUi(step.status + " · English voice")
                }
            } else meaningVoiceNote = "Meaning voice: Nepali"
            if (!ttsReady || r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
                toast("No voice on this phone can read the meaning. Meaning text is on screen.")
                scheduleNextStep(gen, 600); return }
        } else {
            val r = tts?.setLanguage(Locale("ar", "AE")) ?: TextToSpeech.ERROR
            if (!ttsReady || r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
                toast("Arabic voice not ready on this phone for this item.")
                scheduleNextStep(gen, 400); return }
        }
        tts?.setPitch(step.pitch); tts?.setSpeechRate(rate * step.rateMul)
        currentTtsId = "step-$gen-$audioStepIdx"
        tts?.speak(speakText, TextToSpeech.QUEUE_FLUSH, null, currentTtsId)
    }
    fun scheduleNextStep(gen: Int, gap: Long) {
        if (gen != audioGen) return
        val token = audioStepToken
        if (nextScheduledToken == token) return
        nextScheduledToken = token; waitingGap = true
        handler.postDelayed({
            if (gen == audioGen && token == audioStepToken && audioPlaying && !audioPaused) { audioStepIdx++; playStep() }
        }, gap)
    }
    fun finishAudio() {
        val wasSelection = activeAudioKey.startsWith("sel:")
        audioPlaying = false; audioPaused = false; activeAudioKey = ""; pausedBundled = false
        updateAudioUi("Finished")
        if (wasSelection && handsFree && chunkIdx < chunkCount() - 1) {
            chunkIdx++; audioItem = chunkIdx * chunkSize(); addGoal(2)
            if (screen == "audio") show("audio")
            toast("Class chunk done. Next chunk ${chunkIdx + 1} of ${chunkCount()}")
            startSteps(fullSteps(audioItem), selectionKey())
        } else if (wasSelection && handsFree && audioLesson >= 0 && audioLesson < LESSONS.size - 1) {
            audioLesson++; audioItem = 0; chunkIdx = 0; addGoal(2)
            if (screen == "audio") show("audio")
            startSteps(fullSteps(0), selectionKey())
        } else if (wasSelection) { addGoal(2); toast("Audio class finished. Great work!") }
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
            waveView?.let { wv -> wv.active = audioPlaying && !audioPaused
                if (!audioPlaying) wv.progress = 0f
                wv.invalidate() }
            if (audioPlaying && !audioPaused) startWaveLoop()
            refreshPlayControls()
            for ((key, b) in rowPlayBtns) {
                val label = playPauseLabel(key); b.text = label
                b.setCompoundDrawables(materialIcon(if (label == "Pause") "ic_m_pause" else "ic_m_play", WHITE), null, null, null)
            }
            if (screen == "audio") {
                val items = audioItems(); val p = items.getOrNull(audioItem.coerceIn(0, maxOf(0, items.size - 1)))
                if (p != null) {
                    arTv?.text = p.ar
                    subTv?.text = (if (p.tip.isNotEmpty()) p.tip + " · " else "") + "${p.roman} · ${p.ne}"
                    val base = chunkIdx.coerceIn(0, chunkCount() - 1) * chunkSize()
                    countTv?.text = "Phrase ${audioItem - base + 1} of ${chunkItems().size} in this chunk · chunk ${chunkIdx + 1} of ${chunkCount()}"
                    upNextHolder?.let { buildUpNext(it) }
                    progBar?.max = chunkItems().size; progBar?.progress = audioItem - base + 1
                    for ((idx, v) in audioRowViews) v.background = bg(if (idx == audioItem) GREENSOFT else SURFACE, 16)
                }
            }
        }
    }

    fun startWaveLoop() {
        if (waveHandlerOn) return
        if (reducedMotion()) { // static bars, progress colour still updates on refresh
            waveView?.let { it.active = false; it.invalidate() }; return }
        waveHandlerOn = true
        var lastFrame = 0L
        val choreographer = Choreographer.getInstance()
        lateinit var frame: Choreographer.FrameCallback
        frame = Choreographer.FrameCallback { frameTimeNanos ->
            val wv = waveView
            if (wv == null || !audioPlaying || audioPaused || !wv.isAttachedToWindow || reducedMotion()) {
                waveHandlerOn = false
                wv?.let { it.active = false; if (!audioPlaying) it.progress = 0f; it.invalidate() }
            } else {
                val dtMs = if (lastFrame == 0L) 16f else (frameTimeNanos - lastFrame) / 1_000_000f
                lastFrame = frameTimeNanos
                wv.phase += dtMs * 0.0061f
                val step = audioSteps.getOrNull(audioStepIdx)
                if (step != null && audioSteps.isNotEmpty()) {
                    val estMs = maxOf(1100f, step.text.length * 115f / maxOf(0.3f, audioSpeed * step.rateMul))
                    val frac = ((System.currentTimeMillis() - stepStartMs) / estMs).coerceIn(0f, 1f)
                    wv.progress = ((audioStepIdx + frac) / audioSteps.size).coerceIn(0f, 1f)
                }
                wv.invalidate()
                choreographer.postFrameCallback(frame)
            }
        }
        choreographer.postFrameCallback(frame)
    }
    fun cancelAnims(v: View) {
        try { v.animate().cancel() } catch (e: Exception) {}
        if (v is android.view.ViewGroup) for (i in 0 until v.childCount) cancelAnims(v.getChildAt(i))
    }
    fun show(s: String) {
        if (buildingScreen) { pendingShow = s; return }
        val prev = screen
        if (s != prev && audioPlaying) stopAudio()
        if (s != prev) { try { recPlayer?.release() } catch (e: Exception) {}; recPlayer = null; recPlaying = false; recPaused = false }
        rowPlayBtns.clear(); playIconViews.clear(); playTextBtns.clear(); headerIconWrap = null
        largeTitleTv = null; largeSubTv = null; largeHairline = null
        sheetOverlay = null; sheetPanel = null; sheetScrim = null; sheetDismissing = false
        audioRowViews.clear(); waveView = null; upNextHolder = null; gameGen++
        statusTv = null; arTv = null; subTv = null; countTv = null; progBar = null; mainPlayBtn = null
        scrollView?.let { scrollPos[screen] = it.scrollY }
        if (!navigatingBack && s != screen && history.lastOrNull() != screen) history.add(screen)
        val wasBack = navigatingBack; navigatingBack = false; screen = s
        // Build the new screen detached first, then swap in one step:
        // the old screen is never drawn half-replaced (no overlap/ghost).
        val scroll = ScrollView(this); scroll.setBackgroundColor(PAPER)
        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(10), dp(20), if (imeBottom > dp(80)) dp(24) else dp(108)) }
        scroll.addView(content)
        buildingScreen = true
        try {
            when (s) {
                "learn" -> learnScreen(); "lesson" -> lessonScreen(); "lessons" -> lessonsScreen(); "speak" -> speakScreen()
                "audio" -> audioScreen(); "saved" -> savedScreen(); "more" -> moreScreen()
                "vocab" -> vocabScreen(); "ai" -> aiChatScreen(); "aisettings" -> aiSettingsScreen()
                "basics" -> basicsScreen(); "letters" -> lettersScreen(); "letter" -> letterScreen()
                "vowels" -> vowelsScreen(); "joining" -> joiningScreen(); "grammar" -> grammarScreen()
                "reading" -> readingScreen(); "quiz" -> quizScreen(); "review" -> reviewScreen()
                "onboarding" -> onboardingScreen()
                "games" -> gamesScreen(); "game" -> gameScreen(); "whiteboard" -> whiteboardScreen()
                else -> learnScreen()
            }
        } finally { buildingScreen = false }
        // Spatial direction (Phase 4A): drill-in slides from the right with
        // the old screen parallaxing left; Back reverses it. Tab-to-tab and
        // same-screen rebuilds stay instant (frequency gate). The new screen
        // is still built detached and swapped in one step — the old layer is
        // only kept underneath for the slide, then removed (no ghosting).
        val tabs = setOf("learn", "basics", "vocab", "audio", "games", "ai")
        val spatial = s != prev && !(s in tabs && prev in tabs)
        val oldScroll = scrollView
        cancelAnims(root)
        root.removeAllViews()
        scrollView = scroll
        if (spatial && oldScroll != null && oldScroll !== scroll) {
            oldScroll.tag = "oldLayer"; root.addView(oldScroll)
        }
        root.addView(scroll)
        scroll.post {
            if (s == "ai" && talkScrollBottom) { talkScrollBottom = false
                scroll.fullScroll(View.FOCUS_DOWN) }
            else scroll.scrollTo(0, if (wasBack || s == prev) scrollPos[s] ?: 0 else 0) }
        // Large-title collapse (Phase 4D): scroll-linked shrink + hairline.
        if (largeTitleTv != null) {
            val title = largeTitleTv!!; val sub = largeSubTv; val hair = largeHairline
            scroll.viewTreeObserver.addOnScrollChangedListener {
                val f = (scroll.scrollY.toFloat() / dp(80)).coerceIn(0f, 1f)
                val scale = 1f - 0.32f * f
                title.scaleX = scale; title.scaleY = scale
                sub?.alpha = 1f - f; hair?.alpha = f
            }
        }
        val nav = bottomNav(); bottomNavView = nav
        nav.visibility = if (imeBottom > dp(80) || s == "onboarding") View.GONE else View.VISIBLE
        root.addView(nav, FrameLayout.LayoutParams(-1, -2).apply { gravity = Gravity.BOTTOM })
        if (spatial && oldScroll != null && oldScroll !== scroll) {
            val w = resources.displayMetrics.widthPixels.toFloat()
            if (reducedMotion()) {
                scroll.alpha = 0f
                scroll.animate().alpha(1f).setDuration(150).setInterpolator(Motion.EASE_OUT)
                    .withEndAction { root.removeView(oldScroll) }.start()
            } else {
                val dir = if (wasBack) -1f else 1f
                scroll.translationX = w * dir
                scroll.animate().translationX(0f).setDuration(Motion.SCREEN)
                    .setInterpolator(Motion.EASE_OUT)
                    .withEndAction { root.removeView(oldScroll); oldScroll.translationX = 0f }.start()
                oldScroll.animate().translationX(-w * 0.18f * dir).setDuration(Motion.SCREEN)
                    .setInterpolator(Motion.EASE_OUT).start()
            }
        }
        pendingShow?.let { p -> pendingShow = null; if (p != s) handler.post { show(p) } }
    }
    fun goBack() {
        if (screen == "onboarding" && obStep > 0) { obStep--; show("onboarding"); return }
        if (sheetOverlay != null) { dismissSheet(); return } // Back closes sheet = one step
        if (history.isEmpty()) { if (screen != "learn") { navigatingBack = true; show("learn") } else finish(); return }
        navigatingBack = true; show(history.removeAt(history.size - 1))
    }
    override fun onBackPressed() { goBack() }
    fun bottomNav(): LinearLayout {
        val nav = row().apply {
            background = GradientDrawable().apply { shape = GradientDrawable.RECTANGLE
                setColor(if (reducedMotion()) SURFACE else Color.argb(216, Color.red(SURFACE), Color.green(SURFACE), Color.blue(SURFACE)))
                setStroke(dp(1), Color.argb(160, 255, 255, 255)) }
            setPadding(dp(8), dp(6), dp(8), dp(6))
            minimumHeight = dp(68); elevation = dp(6).toFloat() }
        val items = listOf(Triple("learn", "Today", "calendar"), Triple("basics", "Basics", "book"),
            Triple("vocab", "Words", "chat"), Triple("audio", "Audio", "headphones"),
            Triple("games", "Games", "games"), Triple("ai", "Talk", "mic"))
        val basicsScreens = listOf("basics", "letters", "letter", "vowels", "joining", "grammar", "reading")
        for ((key, label, icon) in items) {
            val sel = screen == key || (key == "learn" && screen in listOf("lesson", "lessons", "speak", "quiz", "review", "more")) ||
                (key == "basics" && screen in basicsScreens) || (key == "vocab" && screen == "saved") ||
                (key == "ai" && screen == "aisettings") || (key == "games" && screen == "game")
            val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                contentDescription = label
                pressable(this); setOnClickListener { if (screen != key) show(key) } }
            val pill = FrameLayout(this).apply { if (sel) background = bg(GREENSOFT, 999) }
            pill.addView(icon3(icon, 27, ""), FrameLayout.LayoutParams(dp(27), dp(27), Gravity.CENTER))
            col.addView(pill, LinearLayout.LayoutParams(dp(46), dp(34)))
            col.addView(tv(label, 11f, sel, if (sel) GREEN else MUTED).apply {
                gravity = Gravity.CENTER; maxLines = 2 })
            col.minimumHeight = dp(56)
            nav.addView(col, LinearLayout.LayoutParams(0, -2, 1f))
        }
        return nav
    }
    fun infoBubble(text: String): LinearLayout {
        val c = card(GREENSOFT, 20, 14); c.addView(tv(text, 14f)); return c
    }
    fun emptyState(icon: String, title: String, msg: String,
                   actionLabel: String? = null, action: (() -> Unit)? = null): LinearLayout {
        val c = card(SURFACE, 22, 18); c.gravity = Gravity.CENTER_HORIZONTAL
        c.addView(icon3(icon, 56, ""))
        c.addView(tv(title, 16f, true).apply { gravity = Gravity.CENTER }, lp(8))
        c.addView(tv(msg, 13f, false, MUTED).apply { gravity = Gravity.CENTER }, lp(4))
        if (actionLabel != null && action != null)
            c.addView(btn(actionLabel, GREEN, WHITE, 48) { action() }, lp(12))
        return c
    }
    // Keyboard: bring the focused field into view above the IME (adjustResize
    // shrinks the window; this scrolls the field clear of the keyboard).
    fun focusScroll(v: EditText) {
        v.setOnFocusChangeListener { _, has ->
            if (has) v.postDelayed({
                v.requestRectangleOnScreen(android.graphics.Rect(0, 0, v.width, v.height + dp(96)), true)
            }, 280)
        }
    }
    fun learnScreen() {
        val done = doneSet()
        val current = (0 until LESSONS.size).firstOrNull { !done.contains(it) } ?: LESSONS.size - 1
        val dayName = SimpleDateFormat("EEEE d MMM", Locale.US).format(Date())
        val head = row()
        val hcol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val titleTv = tv("Namaste, Bishal", 32f, true).apply { pivotX = 0f; pivotY = 0f }
        val subTv = tv("$dayName · Dubai", 13f, false, MUTED)
        largeTitleTv = titleTv; largeSubTv = subTv
        hcol.addView(titleTv); hcol.addView(subTv, lp(2))
        head.addView(hcol, LinearLayout.LayoutParams(0, -2, 1f))
        val gearWrap = FrameLayout(this).apply { background = bg(GREENSOFT, 999)
            pressable(this); setOnClickListener { show("more") } }
        gearWrap.addView(icon3("gear", 36, "Settings"), FrameLayout.LayoutParams(dp(36), dp(36), Gravity.CENTER))
        head.addView(gearWrap, LinearLayout.LayoutParams(dp(48), dp(48)))
        add(content, head)
        val hair = View(this).apply { setBackgroundColor(BORDER); alpha = 0f }
        largeHairline = hair
        content.addView(hair, LinearLayout.LayoutParams(-1, dp(1)).apply { topMargin = dp(8) })
        // Today's word hero
        val hero = card(GREEN, 24, 18)
        val hr = row()
        val hleft = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        hleft.addView(tv("TODAY'S WORD", 11f, true, WHITE))
        hleft.addView(tv("Sabah", 22f, true, WHITE), lp(6))
        hleft.addView(tv("बिहान · morning", 13f, false, WHITE), lp(2))
        val listenBtn = playTextBtn("single:" + md5Hex("صَبَاح"), "Listen", SURFACE, GREEN, 46) { toggleSingle("صَبَاح", "single:" + md5Hex("صَبَاح")) }
        hleft.addView(listenBtn, LinearLayout.LayoutParams(dp(150), dp(46)).apply { topMargin = dp(10) })
        hr.addView(hleft, LinearLayout.LayoutParams(0, -2, 1f))
        val glyph = tv("صَبَاح", 54f, true, WHITE)
        hr.addView(glyph); hero.addView(hr); add(content, hero, 16)
        // Daily goal + streak + 7-day graph
        val goal = card(SURFACE, 22, 16)
        val gr = row()
        gr.addView(tv("Daily goal · ${planMinutes()} min", 15f, true), LinearLayout.LayoutParams(0, -2, 1f))
        gr.addView(tv("${minOf(goalToday(), planMinutes())} / ${planMinutes()} min", 13f, true, LINK))
        goal.addView(gr); goal.addView(thinProgress(goalToday(), planMinutes()), lp(10))
        val sr = row()
        sr.addView(icon3("flame", 22, ""))
        sr.addView(tv("${store.optInt("streak")}-day streak · ${freezeLeft()} freeze left this week", 12f, false, MUTED)
            .apply { setPadding(dp(6), 0, 0, 0) })
        goal.addView(sr, lp(8))
        val bars = row().apply { gravity = Gravity.BOTTOM }
        val monday = Calendar.getInstance().apply {
            val dow = get(Calendar.DAY_OF_WEEK)
            add(Calendar.DAY_OF_YEAR, -((dow + 5) % 7)) }
        for (d in 0..6) {
            val c2 = monday.clone() as Calendar; c2.add(Calendar.DAY_OF_YEAR, d)
            val key = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(c2.time)
            val mins = goalMap().optInt(key, 0)
            val isToday = key == todayKey(); val isFuture = key > todayKey()
            val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL }
            col.addView(tv(if (isFuture) "" else "$mins", 10f, isToday, if (isToday) GREEN else MUTED))
            col.addView(View(this).apply { background = bg(when {
                isFuture -> BORDER; mins >= planMinutes() -> GREEN; mins > 0 -> SAND; else -> BORDER }, 6) },
                LinearLayout.LayoutParams(dp(18), dp(8 + minOf(mins, planMinutes()) * 35 / planMinutes())))
            col.addView(tv(SimpleDateFormat("EEE", Locale.US).format(c2.time).take(2), 10f, isToday,
                if (isToday) GREEN else MUTED), lp(4))
            bars.addView(col, LinearLayout.LayoutParams(0, -2, 1f))
        }
        goal.addView(bars, lp(12)); add(content, goal, 14)
        studyPlanCard()
        // Continue lesson
        val cont = card(SURFACE, 22, 16)
        val badge = tv(if (current >= 12) "LEVEL 2 · A2" else LESSONS[current].unit.uppercase(), 11f, true, INK)
            .apply { background = bg(SANDSOFT, 999); setPadding(dp(10), dp(4), dp(10), dp(4)) }
        cont.addView(badge)
        val cr = row()
        val ccol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        ccol.addView(tv("Lesson ${current + 1} · ${LESSONS[current].title}", 17f, true), lp(8))
        ccol.addView(tv("${LESSONS[current].items.size} phrases · listening + speaking", 12f, false, MUTED), lp(2))
        cr.addView(ccol, LinearLayout.LayoutParams(0, -2, 1f))
        cr.addView(icon3("play", 52, "Start lesson").apply { setOnClickListener {
            lessonIdx = current; itemIdx = 0; selected = -1; answered = false; show("lesson") } })
        cont.addView(cr)
        cont.setOnClickListener { lessonIdx = current; itemIdx = 0; selected = -1; answered = false; show("lesson") }
        add(content, cont, 14)
        add(content, btn("All lessons ›", SURFACE, GREEN, 46) { show("lessons") }, 10)
        // Reading progress
        val learned = lettersLearned(); val nextLetter = letterOrderIndices().firstOrNull { !learned.contains(it) } ?: 27
        val read = card(SURFACE, 22, 16)
        val rd = row()
        rd.addView(tv("Reading · Basics", 15f, true), LinearLayout.LayoutParams(0, -2, 1f))
        rd.addView(tv("Letters ${learned.size} / 28", 13f, true, LINK))
        read.addView(rd); read.addView(thinProgress(learned.size, 28), lp(10))
        val nr = row(); nr.setOnClickListener { letterIdx = nextLetter; show("letter") }
        nr.addView(tv("Next letter:", 13f, false, MUTED))
        nr.addView(tv(" ${LETTERS[nextLetter].glyph} ", 24f, true, LINK))
        nr.addView(tv("${LETTERS[nextLetter].name} · ${LETTERS[nextLetter].ne} ›", 13f, true))
        read.addView(nr, lp(8)); add(content, read, 14)
        // Smart review
        val due = dueReviewKeys()
        val rev = card(SANDSOFT, 22, 16)
        val rr = row()
        rr.addView(tv("Smart review due", 15f, true), LinearLayout.LayoutParams(0, -2, 1f))
        rr.addView(tv("${due.size} words", 13f, true, SANDINK))
        rev.addView(rr)
        rev.addView(tv(if (due.isEmpty()) "No words due today. Wrong answers return tomorrow, then 3, 7, 14, 30, 60 days."
            else "1/3/7/14/30/60-day repeat · weak sounds: ${weakLetterGlyphs()}", 12.5f, false, MUTED), lp(6))
        val weakRow = row()
        for (g in if (weakWrongCount() > 0) listOf("ع", "خ", "غ") else emptyList()) {
            val t = tv(g, 22f, true, CLAY).apply { gravity = Gravity.CENTER; background = bg(SURFACE, 14)
                setOnClickListener { val li = LETTERS.indexOfFirst { it.glyph == g }
                    if (li >= 0) { letterIdx = li; show("letter") } } }
            weakRow.addView(t, LinearLayout.LayoutParams(dp(48), dp(48)).apply { rightMargin = dp(8) })
        }
        weakRow.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
        weakRow.addView(btn("Review now", GREEN, WHITE, 48, enabled = due.isNotEmpty()) {
            quizIdx = 0; quizAnswered = false; quizSelected = -1; show("review") },
            LinearLayout.LayoutParams(dp(130), dp(48)))
        rev.addView(weakRow, lp(10)); add(content, rev, 14)
        // Quiz variety entry
        add(content, tv("Practice quizzes", 15f, true), 18)
        var qrow = row(); var qcount = 0
        for ((type, label) in listOf("listening" to "Listening", "matching" to "Matching",
                "building" to "Build sentence", "letters" to "Letters")) {
            if (qcount == 2) { add(content, qrow, 10); qrow = row(); qcount = 0 }
            qrow.addView(chip(label, false) { quizType = type; quizIdx = 0; quizAnswered = false
                quizSelected = -1; matchLeft = -1; matchDone = mutableSetOf(); buildPicked = mutableListOf(); show("quiz") },
                LinearLayout.LayoutParams(0, dp(48), 1f).apply { rightMargin = dp(8) }); qcount++
        }
        add(content, qrow, 10)
    }

    fun lessonsScreen() {
        screenHeader("All lessons", "Level 1 (1–12) · Level 2 (13–20) · tap to open", "book", back = true)
        val done = doneSet()
        for ((i, l) in LESSONS.withIndex()) {
            val c = card(SURFACE, 18, 14); val r = row()
            val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            col.addView(tv("Lesson ${i + 1} · ${l.title}", 15f, true))
            col.addView(tv("${l.unit} · ${l.items.size} phrases", 12f, false, MUTED), lp(2))
            r.addView(col, LinearLayout.LayoutParams(0, -2, 1f))
            r.addView(tv(if (done.contains(i)) "✓ Done" else "Start ›", 12f, true,
                if (done.contains(i)) GREEN else SAND).apply { background = bg(
                if (done.contains(i)) GREENSOFT else SANDSOFT, 999); setPadding(dp(10), dp(4), dp(10), dp(4)) })
            c.addView(r)
            c.setOnClickListener { lessonIdx = i; itemIdx = 0; selected = -1; answered = false; show("lesson") }
            add(content, c, 10)
        }
    }
    fun basicsSectionRow(num: Int, title: String, sub: String, badge: String, screenName: String) {
        val c = card(SURFACE, 20, 14); val r = row()
        r.addView(tv("$num", 15f, true, WHITE).apply { gravity = Gravity.CENTER
            background = bg(GREEN, 999) }, LinearLayout.LayoutParams(dp(40), dp(40)).apply { rightMargin = dp(12) })
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(tv(title, 16f, true)); col.addView(tv(sub, 13f, false, MUTED), lp(2))
        r.addView(col, LinearLayout.LayoutParams(0, -2, 1f))
        r.addView(tv(badge, 11f, true, LINK).apply { background = bg(GREENSOFT, 999)
            setPadding(dp(10), dp(4), dp(10), dp(4)) })
        r.addView(tv("›", 22f, true, MUTED).apply { setPadding(dp(8), 0, 0, 0) })
        c.addView(r); c.setOnClickListener { show(screenName) }
        add(content, c, 10)
    }
    fun basicsScreen() {
        screenHeader("Basics", "आधारभूत · learn to read, step by step", "book")
        val learned = lettersLearned()
        letterOrderToggle()
        val strip = card(GREEN, 22, 16)
        val sr = row()
        sr.addView(tv("YOUR LETTERS", 11f, true, WHITE), LinearLayout.LayoutParams(0, -2, 1f))
        sr.addView(tv("${learned.size} / 28 learned", 12f, true, WHITE))
        strip.addView(sr)
        var lrow = row().apply { layoutDirection = View.LAYOUT_DIRECTION_RTL }
        for ((pos, i) in letterOrderIndices().withIndex()) { val l = LETTERS[i]
            if (pos > 0 && pos % 10 == 0) { strip.addView(lrow, lp(8))
                lrow = row().apply { layoutDirection = View.LAYOUT_DIRECTION_RTL } }
            val isLearned = learned.contains(i)
            val t = tv(if (isLearned) "${l.glyph} ✓" else l.glyph, 17f, true,
                if (isLearned) WHITE else INK).apply {
                gravity = Gravity.CENTER; background = bg(if (isLearned) SAND else SURFACE, 12)
                setOnClickListener { letterIdx = i; show("letter") } }
            lrow.addView(t, LinearLayout.LayoutParams(0, dp(42), 1f).apply { rightMargin = dp(5) })
        }
        repeat(10 - (LETTERS.size % 10)) {
            lrow.addView(View(this), LinearLayout.LayoutParams(0, dp(42), 1f).apply { rightMargin = dp(5) }) }
        strip.addView(lrow, lp(8))
        strip.addView(thinProgress(learned.size, 28, SAND, GREENDARK), lp(12))
        add(content, strip, 16)
        basicsSectionRow(1, "Letters · अक्षरहरू", "२८ अक्षर · नेपाली आवाज · ४ आकार", "${learned.size}/28 ›", "letters")
        basicsSectionRow(2, "Vowel sounds · स्वर", "ब ba · बि bi · बु bu · बा baa — छोटो र लामो स्वर", "Start ›", "vowels")
        basicsSectionRow(3, "Joining letters · जोड्ने", "दायाँबाट बायाँ · नजोडिने ६ अक्षर · शब्द तोड्ने", "Start ›", "joining")
        basicsSectionRow(4, "Grammar basics · व्याकरण", "म / तिमी / ऊ · al- भनेको 'त्यो' · प्रश्न शब्द", "Start ›", "grammar")
        basicsSectionRow(5, "Reading practice · पढाइ", "टाइल जोड, शब्द बनाऊ, ठूलो स्वरमा पढ", "Start ›", "reading")
        basicsSectionRow(6, "Whiteboard · लेख्ने अभ्यास", "औंलाले अक्षर लेख, कति % मिल्यो हेर", "Start ›", "whiteboard")
    }
    fun lettersScreen() {
        screenHeader("Letters · अक्षरहरू", "28 letters · tap a letter to learn it", "book", back = true)
        val learned = lettersLearned()
        letterOrderToggle()
        add(content, tv("Similar shapes together: ب ت ث · ج ح خ · د ذ · ر ز · س ش · ص ض · ط ظ · ع غ · ف ق", 12f, false, MUTED), 12)
        var r = row().apply { layoutDirection = View.LAYOUT_DIRECTION_RTL }; var count = 0
        for ((pos, i) in letterOrderIndices().withIndex()) { val l = LETTERS[i]
            if (count == 4) { add(content, r, 10)
                r = row().apply { layoutDirection = View.LAYOUT_DIRECTION_RTL }; count = 0 }
            val isLearned = learned.contains(i)
            val c = card(if (isLearned) GREENSOFT else SURFACE, 18, 10)
            c.addView(tv(l.glyph, 34f, true, LINK).apply { gravity = Gravity.CENTER })
            c.addView(tv("${pos + 1}. ${l.name} · ${l.ne}${if (isLearned) " ✓" else ""}", 11f, true,
                if (isLearned) GREEN else INK).apply { gravity = Gravity.CENTER }, lp(4))
            c.setOnClickListener { letterIdx = i; show("letter") }
            r.addView(c, LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = dp(8) }); count++
        }
        while (count in 1..3) { r.addView(View(this),
            LinearLayout.LayoutParams(0, 1, 1f).apply { rightMargin = dp(8) }); count++ }
        add(content, r, 10)
    }
    fun joinExercise(word: JoinWord, onDone: () -> Unit) {
        val c = card(SANDSOFT, 20, 14)
        c.addView(tv("Join the letters › read the word", 14f, true))
        val tiles = row().apply { layoutDirection = View.LAYOUT_DIRECTION_RTL }
        for ((tile, sound) in word.tiles) {
            val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                background = bg(SURFACE, 16, SAND); setPadding(dp(8), dp(8), dp(8), dp(8)) }
            col.addView(tv(tile, 30f, true, LINK).apply { gravity = Gravity.CENTER })
            col.addView(tv(sound, 11f, false, MUTED).apply { gravity = Gravity.CENTER })
            tiles.addView(col, LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(6); rightMargin = dp(6) })
            if (tile != word.tiles.last().first) tiles.addView(tv("+", 18f, true, SANDINK))
        }
        c.addView(tiles, lp(10))
        val result = tv(if (joinDone) "${word.ar}   ${word.tiles.joinToString(" + ") { it.second.substringBefore(" ·") }} = ${word.roman} · ${word.ne}"
            else "${word.tiles.joinToString(" + ") { it.second.substringBefore(" ·") }} = ?", 15f, true)
            .apply { gravity = Gravity.CENTER }
        c.addView(result, lp(12))
        if (!joinDone) c.addView(btn("Join them", GREEN, WHITE, 46) {
            joinDone = true; haptic(tiles, "confirm"); if (!reducedMotion()) tiles.animate().scaleX(0.97f).setDuration(100)
                .setInterpolator(Motion.EASE_OUT)
                .withEndAction { tiles.animate().scaleX(1f).setDuration(100)
                    .setInterpolator(Motion.EASE_OUT).start() }.start()
            speakArabic(word.ar); handler.postDelayed({ onDone() }, 650) }, lp(10))
        else {
            val br = row()
            br.addView(playTextBtn("single:" + md5Hex(word.ar), "Listen", GREEN, WHITE, 46) { toggleSingle(word.ar, "single:" + md5Hex(word.ar)) },
                LinearLayout.LayoutParams(0, dp(46), 1f).apply { rightMargin = dp(8) })
            br.addView(btn("Read aloud", SURFACE, GREEN, 46) {
                lessonIdx = 0; itemIdx = 0; speakScore = -1; show("speak") },
                LinearLayout.LayoutParams(0, dp(46), 1f))
            c.addView(br, lp(10))
        }
        add(content, c, 14)
    }
    fun letterScreen() {
        val l = LETTERS[letterIdx.coerceIn(0, 27)]
        val head = row()
        head.addView(tv("‹", 30f, true, LINK).apply { gravity = Gravity.CENTER
            setOnClickListener { goBack() } }, LinearLayout.LayoutParams(dp(48), dp(48)))
        head.addView(tv("Letter ${letterOrderIndices().indexOf(letterIdx) + 1} of 28", 20f, true), LinearLayout.LayoutParams(0, -2, 1f))
        head.addView(tv(LETTERS.filter { it.glyph in listOf("ب", "ت", "ث") }.joinToString(" ") { it.glyph }, 16f, false, MUTED))
        add(content, head)
        val hero = card(SURFACE, 24, 18); val hr = row()
        val glyph = tv(l.glyph, 84f, true, LINK).apply { gravity = Gravity.CENTER }
        hr.addView(glyph, LinearLayout.LayoutParams(0, -2, 1f))
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(tv(l.name, 24f, true))
        col.addView(tv("${l.ne} · sound “${l.sound}”", 14f, true), lp(4))
        col.addView(tv(l.example, 12f, false, MUTED), lp(2))
        val lr = row()
        lr.addView(playIcon("single:" + md5Hex(l.glyph), 40, "Listen") {
            toggleSingle(l.glyph, "single:" + md5Hex(l.glyph)); markLetter(letterIdx) })
        lr.addView(tv("Listen", 14f, true, LINK).apply { setPadding(dp(8), 0, 0, 0) })
        col.addView(lr, lp(10))
        hr.addView(col, LinearLayout.LayoutParams(0, -2, 1f)); hero.addView(hr)
        add(content, hero, 14)
        val fr = row()
        fr.addView(tv("Four shapes of ${l.glyph}", 15f, true), LinearLayout.LayoutParams(0, -2, 1f))
        fr.addView(tv("read right → left", 11f, false, MUTED))
        add(content, fr, 18)
        val forms = listOf("ـ${l.glyph}" to "final · अन्तमा", "ـ${l.glyph}ـ" to "middle · बीचमा",
            "${l.glyph}ـ" to "start · सुरुमा", l.glyph to "alone · एक्लै")
        val frow = row()
        for ((form, label) in forms) {
            val c = card(SURFACE, 16, 10)
            c.addView(tv(form, 30f, true, LINK).apply { gravity = Gravity.CENTER })
            c.addView(tv(label, 10f, false, MUTED).apply { gravity = Gravity.CENTER }, lp(4))
            frow.addView(c, LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = dp(8) })
        }
        add(content, frow, 10)
        if (!l.joins) add(content, tv("This letter does not join to the next letter — the word breaks after it.", 12f, false, CLAY), 8)
        add(content, tv("With vowel sounds", 15f, true), 18)
        val vrow = row()
        val base = l.glyph
        for ((form, label) in listOf("$baseَ" to "${l.sound}a · ${l.ne}", "$baseِ" to "${l.sound}i",
                "$baseُ" to "${l.sound}u", "$baseْ" to l.sound)) {
            val c = card(GREENSOFT, 16, 10)
            c.addView(tv(form, 28f, true, LINK).apply { gravity = Gravity.CENTER })
            c.addView(tv(label, 11f, false, MUTED).apply { gravity = Gravity.CENTER }, lp(4))
            c.setOnClickListener { speakArabic(form) }
            vrow.addView(c, LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = dp(8) })
        }
        add(content, vrow, 10)
        joinExercise(JOIN_WORDS[joinWordIdx % JOIN_WORDS.size]) { show("letter") }
        val br = row()
        br.addView(btn("Letter quiz", SURFACE, GREEN, 50) { quizType = "letters"; quizIdx = 0
            quizAnswered = false; quizSelected = -1; show("quiz") },
            LinearLayout.LayoutParams(0, dp(50), 1f).apply { rightMargin = dp(8) })
        val order = letterOrderIndices()
        val nextIdx = order[(order.indexOf(letterIdx) + 1).mod(28)]
        val next = LETTERS[nextIdx]
        br.addView(btn("Next letter ${next.glyph} ›", GREEN, WHITE, 50) {
            markLetter(letterIdx); letterIdx = nextIdx; joinDone = false
            joinWordIdx++; show("letter") }, LinearLayout.LayoutParams(0, dp(50), 1f))
        add(content, br, 14)
        add(content, btn("Whiteboard — write this letter", SURFACE, GREEN, 50) {
            wbLevel = 0; wbIdx = letterIdx; wbScore = -1; show("whiteboard") }, 10)
    }
    fun basicsCard(title: String, body: String, arabic: String = "", listen: String = "") {
        val c = card(SURFACE, 20, 16)
        val r = row()
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(tv(title, 16f, true)); col.addView(tv(body, 13f, false, MUTED), lp(4))
        r.addView(col, LinearLayout.LayoutParams(0, -2, 1f))
        if (arabic.isNotEmpty()) r.addView(tv(arabic, 34f, true, LINK))
        c.addView(r)
        if (listen.isNotEmpty()) c.addView(playTextBtn("single:" + md5Hex(listen), "Listen", GREEN, WHITE, 44) { toggleSingle(listen, "single:" + md5Hex(listen)) }, lp(10))
        add(content, c, 10)
    }
    fun vowelsScreen() {
        screenHeader("Vowel sounds · स्वर", "Nepali अ आ इ उ जस्तै Arabic आवाज", "book", back = true)
        basicsCard("Fatha َ — छोटो अ", "बَ ba · कَ ka. Letter माथि छोटो धर्का = 'a' आवाज।", "بَ", "بَ")
        basicsCard("Kasra ِ — छोटो इ", "بِ bi · कِ ki. Letter मुनि धर्का = 'i' आवाज।", "بِ", "بِ")
        basicsCard("Damma ُ — छोटो उ", "بُ bu · كُ ku. Letter माथि सानो व = 'u' आवाज।", "بُ", "بُ")
        basicsCard("Sukun ْ — आवाज रोकिन्छ", "بْ b् · مْ m्. Nepali हलन्त जस्तै, स्वर छैन।", "بْ", "بْ")
        basicsCard("Shadda ّ — दोहोरो आवाज", "مُحَمَّد Muhammad. Letter दुईचोटि बोलिन्छ।", "بَّ", "بَّ")
        basicsCard("Tanwin ً ٍ ٌ — अन्तमा न आवाज", "-an, -in, -un. किताबन् kitaban जस्तै अन्तमा 'n'।", "كتابًا", "كتابا")
        basicsCard("Long vowels — लामो स्वर", "ا = aa (आ), ي = ee (ई), و = oo (ऊ). باب baab, في fee, نور noor.", "باب", "باب")
        add(content, btn("Practice reading", GREEN, WHITE, 50) { show("reading") }, 16)
    }
    fun joiningScreen() {
        screenHeader("Joining letters · जोड्ने", "Right बाट left पढ्ने नियम", "book", back = true)
        basicsCard("Direction — दायाँबाट बायाँ", "Arabic word दायाँबाट सुरु हुन्छ। قلم मा पहिलो letter ق दायाँपट्टि छ।", "قلم", "قلم")
        basicsCard("6 letters जोडिँदैनन् अगाडि", "ا د ذ ر ز و — यी पछि word टुट्छ। باب = बा + ब, बीचमा जोडिँदैन।", "باب", "باب")
        basicsCard("Shape बदलिन्छ", "ب एक्लै, सुरुमा بـ, बीचमा ـبـ, अन्तमा ـب. थोप्ला हेरेर चिन्ने।", "ب", "ب")
        basicsCard("Word तोडेर पढ्ने", "كتاب = كِ + تَا + ب = ki + taa + b = kitaab किताब। पहिला तोड, अनि जोड।", "كتاب", "كتاب")
        joinDone = false
        joinExercise(JOIN_WORDS[joinWordIdx % JOIN_WORDS.size]) { show("joining") }
        add(content, btn("Next word", SURFACE, GREEN, 48) { joinWordIdx++; joinDone = false; show("joining") }, 12)
    }
    fun grammarScreen() {
        screenHeader("Grammar basics · व्याकरण", "Simple Nepali मा, example सहित", "book", back = true)
        basicsCard("Pronouns — म / तिमी / ऊ", "ana = म, anta = तिमी (केटा), anti = तिमी (केटी), huwa = ऊ (केटा), hiya = ऊ (केटी)", "أنا", "أنا")
        basicsCard("al- = 'the'", "kitab = किताब, al-kitab = त्यो किताब। Sun letters अघि l सुनिँदैन: ash-shams = घाम।", "الكتاب", "الكتاب")
        basicsCard("Masculine / Feminine", "केटाको: anta, huwa. केटीको: anti, hiya. धेरै word अन्तमा ة भए feminine।", "هو هي", "هو")
        basicsCard("Question words — प्रश्न", "ma = के, ayna = कहाँ, mata = कहिले, kam = कति, kayfa = कसरी/कस्तो", "أين؟", "أين")
        basicsCard("Simple sentence", "Ana jahiz = म तयार छु। Ana + adjective. Uridu ma' = मलाई पानी चाहियो।", "أنا جاهز", "أنا جاهز")
        basicsCard("Verb — काम", "a'malu = म काम गर्छु, ta'malu = तिमी काम गर्छौ, ya'malu = ऊ काम गर्छ।", "أعمل", "أعمل")
        add(content, btn("Conversation Audio practice", GREEN, WHITE, 50) { show("audio") }, 16)
    }
    fun readingScreen() {
        screenHeader("Reading practice · पढाइ", "Tiles जोड, word बनाऊ, ठूलो स्वरमा पढ", "book", back = true)
        val word = JOIN_WORDS[joinWordIdx % JOIN_WORDS.size]
        add(content, tv("Drag each tile to its slot, or tap in reading order (right to left first).", 13f, false, MUTED), 12)
        // Slots in reading order, right-to-left (Phase 4C drag-to-slot).
        val slotRow = row().apply { layoutDirection = View.LAYOUT_DIRECTION_RTL }
        val slotViews = mutableListOf<LinearLayout>()
        for (i in word.tiles.indices) {
            val filled = i < joinPicked.size
            val slot = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER; minimumHeight = dp(76)
                background = bg(if (filled) GREENSOFT else SANDSOFT, 16,
                    if (filled) GREEN else SAND)
                setPadding(dp(8), dp(10), dp(8), dp(10)) }
            slot.addView(tv(if (filled) word.tiles[i].first else "·", 32f, true,
                if (filled) GREEN else SANDINK).apply { gravity = Gravity.CENTER })
            slot.addView(tv(if (filled) word.tiles[i].second else "slot ${i + 1}", 11f, false, MUTED)
                .apply { gravity = Gravity.CENTER })
            slotViews.add(slot)
            slotRow.addView(slot, LinearLayout.LayoutParams(0, -2, 1f)
                .apply { leftMargin = dp(4); rightMargin = dp(4) })
        }
        add(content, slotRow, 14)
        fun commitTile(ti: Int, from: View) {
            if (gameBusy || joinPicked.contains(ti)) return
            if (ti == joinPicked.size) { joinPicked.add(ti); pop(from); haptic(from, "tick")
                speakArabic(word.tiles[ti].first)
                if (joinPicked.size == word.tiles.size) { joinDone = true; addGoal(1) }
                gameBusy = true
                handler.postDelayed({ gameBusy = false
                    if (screen == "reading") show("reading") }, Motion.POP) }
            else { shake(from)
                toast("That tile comes later. Start from the right, first sound: ${word.tiles[joinPicked.size].second}") }
        }
        val shuffled = word.tiles.indices.shuffled(Random((joinWordIdx * 31 + 7).toLong()))
        val trow = row()
        for (ti in shuffled) {
            val picked = joinPicked.contains(ti)
            val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                background = bg(if (picked) GREENSOFT else SURFACE, 16, if (picked) GREEN else SAND)
                setPadding(dp(8), dp(10), dp(8), dp(10)); alpha = if (picked) 0.45f else 1f }
            col.addView(tv(word.tiles[ti].first, 32f, true, LINK).apply { gravity = Gravity.CENTER })
            col.addView(tv(word.tiles[ti].second, 11f, false, MUTED).apply { gravity = Gravity.CENTER })
            if (!picked) {
                // 1:1 drag with scroll disambiguation; a small movement is a
                // tap (fallback), a real drag must land near the next slot.
                var downX = 0f; var downY = 0f; var dragging = false
                col.setOnTouchListener { v, e ->
                    when (e.actionMasked) {
                        MotionEvent.ACTION_DOWN -> { downX = e.rawX; downY = e.rawY
                            dragging = false; v.elevation = dp(8).toFloat(); true }
                        MotionEvent.ACTION_MOVE -> {
                            val dx = e.rawX - downX; val dy = e.rawY - downY
                            if (!dragging && kotlin.math.hypot(dx, dy) > dp(10)) {
                                dragging = true
                                v.parent?.requestDisallowInterceptTouchEvent(true) }
                            if (dragging) { v.translationX = dx; v.translationY = dy
                                val next = slotViews.getOrNull(joinPicked.size)
                                if (next != null) {
                                    val loc = IntArray(2); v.getLocationOnScreen(loc)
                                    val sloc = IntArray(2); next.getLocationOnScreen(sloc)
                                    val near = kotlin.math.hypot(
                                        (loc[0] + v.width / 2 - sloc[0] - next.width / 2).toFloat(),
                                        (loc[1] + v.height / 2 - sloc[1] - next.height / 2).toFloat()) < dp(80)
                                    next.background = bg(if (near) GREENSOFT else SANDSOFT, 16,
                                        if (near) GREEN else SAND) } }
                            true }
                        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                            v.parent?.requestDisallowInterceptTouchEvent(false)
                            v.elevation = 0f
                            if (!dragging) { commitTile(ti, v) } // tap fallback
                            else {
                                val next = slotViews.getOrNull(joinPicked.size)
                                val loc = IntArray(2); v.getLocationOnScreen(loc)
                                val sloc = IntArray(2); next?.getLocationOnScreen(sloc)
                                val near = next != null && ti == joinPicked.size &&
                                    kotlin.math.hypot(
                                        (loc[0] + v.width / 2 - sloc[0] - next.width / 2).toFloat(),
                                        (loc[1] + v.height / 2 - sloc[1] - next.height / 2).toFloat()) < dp(80)
                                if (near && next != null) {
                                    // Snap onto the slot, then commit (rebuild
                                    // shows it filled). Haptic tick in commit.
                                    val dx = (sloc[0] + next.width / 2 - loc[0] - v.width / 2).toFloat()
                                    val dy = (sloc[1] + next.height / 2 - loc[1] - v.height / 2).toFloat()
                                    v.animate().translationX(v.translationX + dx)
                                        .translationY(v.translationY + dy)
                                        .setDuration(160).setInterpolator(Motion.EASE_OUT)
                                        .withEndAction { commitTile(ti, v) }.start()
                                } else {
                                    if (ti != joinPicked.size && next != null &&
                                        kotlin.math.hypot(
                                            (loc[0] + v.width / 2 - sloc[0] - next.width / 2).toFloat(),
                                            (loc[1] + v.height / 2 - sloc[1] - next.height / 2).toFloat()) < dp(80))
                                        commitTile(ti, v) // wrong tile on slot: shake + hint
                                    v.animate().translationX(0f).translationY(0f)
                                        .setDuration(200).setInterpolator(Motion.EASE_OUT).start()
                                } }
                            true }
                        else -> false } }
            }
            trow.addView(col, LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = dp(8) })
        }
        add(content, trow, 14)
        if (joinDone) {
            val c = card(GREENSOFT, 20, 16)
            c.addView(tv(word.ar, 44f, true, LINK).apply { gravity = Gravity.CENTER })
            c.addView(tv("${word.roman} · ${word.ne}", 15f, true).apply { gravity = Gravity.CENTER }, lp(4))
            c.addView(playTextBtn("single:" + md5Hex(word.ar), "Listen", GREEN, WHITE, 46) { toggleSingle(word.ar, "single:" + md5Hex(word.ar)) }, lp(10))
            add(content, c, 14)
        }
        add(content, btn("Next word", GREEN, WHITE, 50) {
            joinWordIdx++; joinPicked = mutableListOf(); joinDone = false; show("reading") }, 16)
    }
    fun progressHeader() {
        val r = row()
        r.addView(tv("‹", 30f, true, LINK).apply { gravity = Gravity.CENTER
            contentDescription = "Back"; setOnClickListener { goBack() } },
            LinearLayout.LayoutParams(dp(48), dp(48)))
        val bar = thinProgress(itemIdx, LESSONS[lessonIdx].items.size)
        r.addView(bar, LinearLayout.LayoutParams(0, dp(8), 1f).apply { rightMargin = dp(12) })
        r.addView(icon3("flame", 22, ""))
        r.addView(tv("${store.optInt("streak")}", 13f, true, SANDINK))
        add(content, r)
    }
    fun favHeart(key: String): ImageView {
        val fav = favSet().contains(key)
        return icon3("heart", 40, if (fav) "Saved. Tap to remove" else "Save to favourites").apply {
            alpha = if (fav) 1f else 0.8f
            background = bg(if (fav) SANDSOFT else SURFACE, 999, if (fav) SAND else BORDER)
            setOnClickListener { toggleFav(key); show(screen) } }
    }
    fun speakSlow(text: String, key: String = "slow:" + md5Hex(text)) = toggleSingle(text, key, 0.75f)
    fun lessonScreen() {
        val lesson = LESSONS[lessonIdx]; val p = lesson.items[itemIdx]
        val head = row()
        head.addView(tv("‹", 30f, true, LINK).apply { gravity = Gravity.CENTER
            setOnClickListener { goBack() } }, LinearLayout.LayoutParams(dp(48), dp(48)))
        head.addView(tv("Lesson ${lessonIdx + 1}", 20f, true), LinearLayout.LayoutParams(0, -2, 1f))
        head.addView(tv(if (favSet().contains("$lessonIdx:$itemIdx")) "Saved" else "Save", 12f, true, SANDINK))
        head.addView(favHeart("$lessonIdx:$itemIdx"))
        add(content, head)
        add(content, tv("${lesson.title} · question ${itemIdx + 1} of ${lesson.items.size}", 12f, false, MUTED), 2)
        add(content, thinProgress(itemIdx, lesson.items.size), 10)
        add(content, tv("Listen. What does it mean?", 20f, true), 18)
        add(content, tv("सुन र सही अर्थ छान", 13f, false, MUTED), 4)
        val player = card(GREEN, 24, 18)
        val pr = row()
        pr.addView(playTextBtn("lesson-slow:$lessonIdx:$itemIdx", "0.75× slow", GREENDARK, WHITE, 38) {
            speakSlow(p.ar, "lesson-slow:$lessonIdx:$itemIdx") })
        pr.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
        pr.addView(btn("Replay", GREENDARK, WHITE, 38) {
            startSteps(itemSteps(p, -1, 1.0f, false), "lesson:$lessonIdx:$itemIdx") })
        player.addView(pr)
        val playRow = row().apply { gravity = Gravity.CENTER }
        playRow.addView(playIcon("lesson:$lessonIdx:$itemIdx", 76, "Play Arabic") {
            togglePhraseRow(p, "lesson:$lessonIdx:$itemIdx", withTranslation = false) })
        player.addView(playRow, lp(8))
        waveView = WaveView(this).apply { barColor = WHITE; active = audioPlaying && !audioPaused }
        if (audioPlaying && !audioPaused) startWaveLoop()
        player.addView(waveView!!, LinearLayout.LayoutParams(-1, dp(44)).apply { topMargin = dp(8) })
        add(content, player, 16)
        val options = mutableListOf(p.ne)
        var j = 1
        while (options.size < 4) { val other = LESSONS[(lessonIdx + j) % LESSONS.size].items[(itemIdx + j) % LESSONS[(lessonIdx + j) % LESSONS.size].items.size].ne
            if (!options.contains(other)) options.add(other); j++ }
        val shuffled = options.shuffled(Random((lessonIdx * 100 + itemIdx).toLong()))
        for ((oi, opt) in shuffled.withIndex()) {
            val isSel = selected == oi
            val fill = if (answered && opt == p.ne) GREENSOFT else if (isSel) GREENSOFT else SURFACE
            val edge = if (isSel || (answered && opt == p.ne)) GREEN else 0
            val b = btn(opt + if (answered && opt == p.ne) "  ✓" else "", fill, INK, 58) {
                if (!answered) { selected = oi; show("lesson") } }
            b.background = bg(fill, 18, edge); b.gravity = Gravity.CENTER_VERTICAL or Gravity.START
            b.setPadding(dp(18), 0, dp(18), 0)
            add(content, b, 10)
        }
        if (answered) {
            val correct = selected >= 0 && shuffled[selected] == p.ne
            val fb = card(if (correct) SANDSOFT else REDSOFT, 20, 16)
            fb.addView(tv(if (correct) "Correct!" else "Not quite — correct meaning below", 16f, true,
                if (correct) GREEN else CLAY))
            val fr = row()
            fr.addView(tv(p.ar, 30f, true, LINK))
            fr.addView(tv("  ${p.roman} · ${p.ne}", 13f, true), LinearLayout.LayoutParams(0, -2, 1f))
            fb.addView(fr, lp(6))
            fb.addView(tv("Break it into letters ›", 13f, true, LINK).apply {
                setOnClickListener { show("joining") } }, lp(6))
            if (p.tip.isNotEmpty()) fb.addView(tv("Tip: ${p.tip}", 12f, false, MUTED), lp(6))
            add(content, fb, 16)
            add(content, btn(if (itemIdx < lesson.items.size - 1) "Continue" else "Finish lesson", GREEN, WHITE, 54) {
                if (itemIdx < lesson.items.size - 1) { itemIdx++; selected = -1; answered = false; show("lesson") }
                else { val d = doneSet(); d.add(lessonIdx); store.put("done", JSONArray(d.toList()))
                    store.put("xp", store.optInt("xp") + 20); save(); toast("Lesson done! +20 XP"); show("learn") }
            }, 14)
            add(content, btn("Say it out loud", SURFACE, GREEN, 50) { speakScore = -1; show("speak") }, 10)
        } else {
            add(content, btn("Check", if (selected >= 0) GREEN else BORDER, if (selected >= 0) WHITE else MUTED, 54) {
                if (selected < 0) { toast("Choose one answer first."); return@btn }
                answered = true; addGoal(1)
                if (shuffled[selected] == p.ne) { store.put("xp", store.optInt("xp") + 10)
                    scheduleReview("$lessonIdx:$itemIdx", true) }
                else scheduleReview("$lessonIdx:$itemIdx", false)
                save(); show("lesson")
            }, 18)
        }
    }
    fun speakScreen() {
        val p = LESSONS[lessonIdx].items[itemIdx]
        screenHeader("Speak", "Lesson ${lessonIdx + 1} · ${LESSONS[lessonIdx].title}", "mic", back = true)
        val hero = card(GREEN, 24, 18)
        val hr = row()
        hr.addView(tv("SAY THIS", 11f, true, WHITE).apply { background = bg(GREENDARK, 999)
            setPadding(dp(10), dp(4), dp(10), dp(4)) }, LinearLayout.LayoutParams(0, -2, 1f))
        hr.addView(icon3("heart", 36, "Save").apply {
            alpha = if (favSet().contains("$lessonIdx:$itemIdx")) 1f else 0.45f
            setOnClickListener { toggleFav("$lessonIdx:$itemIdx"); show("speak") } })
        hero.addView(hr)
        hero.addView(tv(p.ar, 44f, true, WHITE).apply { gravity = Gravity.CENTER }, lp(10))
        hero.addView(tv("${p.roman} · ${p.ne}", 14f, true, WHITE).apply { gravity = Gravity.CENTER }, lp(4))
        add(content, hero, 16)
        fun voiceRow(label: String, sand: Boolean, key: String, click: () -> Unit) {
            val c = card(SURFACE, 20, 14); val r = row()
            r.addView(playIcon(key, 44, label) { click() })
            val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            col.addView(tv(label, 14f, true))
            val wv = WaveView(this).apply { barColor = if (sand) SAND else GREEN }
            col.addView(wv, LinearLayout.LayoutParams(-1, dp(34)))
            r.addView(col, LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(10) })
            c.addView(r); add(content, c, 12)
        }
        voiceRow("Original voice", false, "single:" + md5Hex(p.ar)) { toggleSingle(p.ar, "single:" + md5Hex(p.ar)) }
        val slowRow = row()
        slowRow.addView(playTextBtn("speakslow:$lessonIdx:$itemIdx", "Slow 0.75×", SURFACE, GREEN, 42) {
            speakSlow(p.ar, "speakslow:$lessonIdx:$itemIdx") }, LinearLayout.LayoutParams(0, dp(42), 1f).apply { rightMargin = dp(8) })
        slowRow.addView(playTextBtn("speakfull:$lessonIdx:$itemIdx", "Arabic → meaning → Arabic", SURFACE, GREEN, 42) {
            togglePhraseRow(p, "speakfull:$lessonIdx:$itemIdx") }, LinearLayout.LayoutParams(0, dp(42), 2f))
        add(content, slowRow, 10)
        voiceRow("Your recording", true, "recording") {
            when {
                recPlaying && !recPaused -> { try { recPlayer?.pause() } catch (e: Exception) {}; recPaused = true; refreshPlayControls() }
                recPlaying && recPaused -> { try { recPlayer?.start() } catch (e: Exception) {}; recPaused = false; refreshPlayControls() }
                recordFile?.exists() == true && !recording -> {
                    stopAudio()
                    try { val mp = MediaPlayer(); recPlayer = mp
                        mp.setDataSource(recordFile!!.absolutePath)
                        mp.setOnCompletionListener { recPlaying = false; recPaused = false
                            try { it.release() } catch (e: Exception) {}; if (recPlayer === it) recPlayer = null
                            refreshPlayControls() }
                        mp.setOnErrorListener { _, _, _ -> recPlaying = false; recPaused = false; refreshPlayControls(); true }
                        mp.prepare(); mp.start(); recPlaying = true; recPaused = false; refreshPlayControls() }
                    catch (e: Exception) { recPlaying = false; toast("Could not play recording.") } }
                else -> toast("Record your voice first with the mic below.")
            } }
        if (speakScore >= 0) {
            val c = card(GREENSOFT, 20, 16)
            val r = row()
            r.addView(tv("Words matched", 14f, true), LinearLayout.LayoutParams(0, -2, 1f))
            r.addView(tv("$speakScore%", 24f, true, LINK))
            c.addView(r); c.addView(thinProgress(speakScore, 100), lp(8))
            val why = when { speakScore >= 80 -> "Great — sounds clear. Keep this speed."
                speakScore >= 50 -> "Close. Slow down and finish every sound: ${p.tip}"
                else -> "Hard to match. Listen slow, repeat word by word: ${p.tip}" }
            c.addView(tv("Tip: $why", 12f, false, MUTED), lp(8))
            add(content, c, 14)
        }
        val micWrap = row().apply { gravity = Gravity.CENTER }
        val mic = icon3("mic", 92, "Record your voice").apply {
            alpha = if (recording) 0.65f else 1f
            setOnClickListener { toggleRecord() } }
        micWrap.addView(mic); add(content, micWrap, 18)
        if (recording) mic.post { pulseWhile(mic) { recording } }
        add(content, tv(if (recording) "Recording… tap mic to stop" else "Tap mic to record, compare with original",
            12f, false, MUTED).apply { gravity = Gravity.CENTER }, 6)
        add(content, btn("Check my Arabic (score)", GREEN, WHITE, 52) { startSpeaking(p) }, 14)
        val links = row()
        links.addView(btn("Words\n500", SURFACE, INK, 54) { show("vocab") },
            LinearLayout.LayoutParams(0, dp(54), 1f).apply { rightMargin = dp(8) })
        links.addView(btn("Saved\n${favSet().size}", SURFACE, INK, 54) { show("saved") },
            LinearLayout.LayoutParams(0, dp(54), 1f).apply { rightMargin = dp(8) })
        links.addView(btn("Talk AI\nchat", SURFACE, INK, 54) { show("ai") },
            LinearLayout.LayoutParams(0, dp(54), 1f))
        add(content, links, 14)
    }
    fun quizPhrase(): Phrase { val all = LESSONS.flatMap { it.items }
        return all[(quizIdx * 7 + 3) % all.size] }
    fun quizScreen() {
        screenHeader("Practice quiz", when (quizType) { "listening" -> "Listening only — no Arabic text"
            "matching" -> "Match Arabic with Nepali meaning"; "building" -> "Build the sentence in order"
            else -> "Letter recognition" }, "book", back = true)
        val types = row()
        for ((type, label) in listOf("listening" to "Listening", "matching" to "Matching",
                "building" to "Build", "letters" to "Letters")) {
            types.addView(chip(label, quizType == type) { quizType = type; quizIdx = 0; quizAnswered = false
                quizSelected = -1; matchLeft = -1; matchDone = mutableSetOf(); buildPicked = mutableListOf(); show("quiz") },
                LinearLayout.LayoutParams(0, dp(48), 1f).apply { rightMargin = dp(6) })
        }
        add(content, types, 14)
        when (quizType) {
            "matching" -> {
                val pairs = (0 until 4).map { LESSONS[(quizIdx + it) % LESSONS.size].items[(quizIdx + it * 2) % 5] }
                add(content, tv("Tap an Arabic word, then its Nepali meaning.", 13f, false, MUTED), 14)
                val neOrder = pairs.indices.shuffled(Random((quizIdx * 13 + 5).toLong()))
                for (i in pairs.indices) {
                    val r = row()
                    r.addView(btn(pairs[i].ar, if (matchDone.contains(i)) GREENSOFT else if (matchLeft == i) SANDSOFT else SURFACE,
                        INK, 54) { if (!matchDone.contains(i)) { matchLeft = i; show("quiz") } },
                        LinearLayout.LayoutParams(0, dp(54), 1f).apply { rightMargin = dp(8) })
                    val ni = neOrder[i]
                    r.addView(btn(pairs[ni].ne, if (matchDone.contains(ni)) GREENSOFT else SURFACE, INK, 54) {
                        if (matchLeft < 0) toast("Tap an Arabic word first.")
                        else if (ni == matchLeft) { matchDone.add(ni); matchLeft = -1; addGoal(1)
                            if (matchDone.size == pairs.size) toast("All matched. Great reading!")
                            show("quiz") }
                        else toast("Not that one. Listen: ${pairs[matchLeft].roman}") },
                        LinearLayout.LayoutParams(0, dp(54), 1f))
                    add(content, r, 10)
                }
                if (matchDone.size == pairs.size) add(content, btn("Next matching set", GREEN, WHITE, 50) {
                    quizIdx++; matchDone = mutableSetOf(); matchLeft = -1; show("quiz") }, 16)
            }
            "building" -> {
                val p = LESSONS.flatMap { it.items }.first { it.ar.split(" ").size >= 3 }
                val target = LESSONS[(quizIdx + 4) % LESSONS.size].items.firstOrNull { it.ar.split(" ").size >= 2 } ?: p
                val words = target.ar.split(" ")
                add(content, tv("Meaning: ${target.ne} · ${target.roman}", 14f, true), 14)
                add(content, tv("Tap words in Arabic order (first word is rightmost in Arabic).", 12f, false, MUTED), 4)
                val order = words.indices.shuffled(Random((quizIdx * 17 + 2).toLong()))
                val trow = row()
                for (wi in order) {
                    val picked = buildPicked.contains(wi)
                    trow.addView(btn(words[wi], if (picked) GREENSOFT else SURFACE, INK, 54) {
                        if (wi == buildPicked.size) { buildPicked.add(wi); speakArabic(words[wi])
                            if (buildPicked.size == words.size) addGoal(1); show("quiz") }
                        else toast("That word comes later.") },
                        LinearLayout.LayoutParams(0, dp(54), 1f).apply { rightMargin = dp(8) })
                }
                add(content, trow, 14)
                if (buildPicked.size == words.size) {
                    add(content, tv("✓ ${target.ar} — ${target.roman}", 18f, true, LINK).apply { gravity = Gravity.CENTER }, 14)
                    add(content, playTextBtn("single:" + md5Hex(target.ar), "Listen full sentence", GREEN, WHITE, 50) { toggleSingle(target.ar, "single:" + md5Hex(target.ar)) }, 10)
                    add(content, btn("Next sentence", SURFACE, GREEN, 50) { quizIdx++; buildPicked = mutableListOf(); show("quiz") }, 10)
                }
            }
            "letters" -> {
                val li = (quizIdx * 5 + 1) % 28; val l = LETTERS[li]
                add(content, tv("Which letter makes the sound “${l.sound}” (${l.ne})?", 17f, true), 16)
                add(content, playTextBtn("single:" + md5Hex(l.glyph), "Listen to the letter", GREEN, WHITE, 50) { toggleSingle(l.glyph, "single:" + md5Hex(l.glyph)) }, 12)
                val opts = (listOf(li) + listOf((li + 1) % 28, (li + 5) % 28, (li + 11) % 28).distinct())
                    .shuffled(Random((quizIdx * 19 + 3).toLong()))
                val orow = row()
                for (oi in opts) {
                    val fill = if (quizAnswered && oi == li) GREENSOFT else if (quizSelected == oi) SANDSOFT else SURFACE
                    orow.addView(btn(LETTERS[oi].glyph, fill, GREEN, 72) {
                        if (!quizAnswered) { quizSelected = oi; quizAnswered = true; addGoal(1)
                            if (oi == li) markLetter(li); show("quiz") } },
                        LinearLayout.LayoutParams(0, dp(72), 1f).apply { rightMargin = dp(8) })
                }
                add(content, orow, 14)
                if (quizAnswered) {
                    add(content, tv(if (quizSelected == li) "✓ Correct — ${l.glyph} ${l.name}"
                        else "That was ${LETTERS[quizSelected].name}. Correct: ${l.glyph} ${l.name} · ${l.example}",
                        14f, true, if (quizSelected == li) GREEN else CLAY), 14)
                    add(content, btn("Next letter", GREEN, WHITE, 50) { quizIdx++; quizAnswered = false; quizSelected = -1; show("quiz") }, 12)
                }
            }
            else -> {
                val p = quizPhrase()
                val player = card(GREEN, 24, 18)
                val pr = row().apply { gravity = Gravity.CENTER }
                pr.addView(playIcon("single:" + md5Hex(p.ar), 72, "Listen") { toggleSingle(p.ar, "single:" + md5Hex(p.ar)) })
                player.addView(pr)
                player.addView(tv("Arabic only. Choose the Nepali meaning.", 12f, true, WHITE)
                    .apply { gravity = Gravity.CENTER }, lp(8))
                add(content, player, 16)
                val all = LESSONS.flatMap { it.items }
                val opts = (listOf(p.ne) + (1..3).map { all[(quizIdx * 7 + 3 + it * 11) % all.size].ne }.distinct())
                    .shuffled(Random((quizIdx * 23 + 4).toLong()))
                for ((oi, opt) in opts.withIndex()) {
                    val fill = if (quizAnswered && opt == p.ne) GREENSOFT else if (quizSelected == oi) SANDSOFT else SURFACE
                    val b = btn(opt, fill, INK, 56) { if (!quizAnswered) { quizSelected = oi; quizAnswered = true
                        addGoal(1); show("quiz") } }
                    b.gravity = Gravity.CENTER_VERTICAL or Gravity.START; b.setPadding(dp(18), 0, dp(18), 0)
                    add(content, b, 10)
                }
                if (quizAnswered) {
                    val ok = opts.getOrNull(quizSelected) == p.ne
                    add(content, tv(if (ok) "✓ Correct — ${p.ar} ${p.roman}" else "Correct: ${p.ar} ${p.roman} · ${p.ne}",
                        14f, true, if (ok) GREEN else CLAY), 14)
                    add(content, btn("Next listening question", GREEN, WHITE, 50) {
                        quizIdx++; quizAnswered = false; quizSelected = -1; show("quiz") }, 12)
                }
            }
        }
    }
    fun reviewScreen() {
        screenHeader("Smart review", "1 · 3 · 7 · 14 · 30 · 60-day ladder", "flame", back = true)
        val due = dueReviewKeys().mapNotNull { k -> phraseForKey(k)?.let { k to it } }
        if (due.isEmpty()) {
            add(content, emptyState("flame", "No words due today",
                "Wrong answers return tomorrow, then after 3, 7, 14, 30 and 60 days. Practice weak sounds غ خ ع in Basics meanwhile."), 16)
            add(content, btn("Letter quiz", GREEN, WHITE, 50) { quizType = "letters"; quizIdx = 0
                quizAnswered = false; quizSelected = -1; show("quiz") }, 14)
            return
        }
        val (key, p) = due[quizIdx % due.size]
        // Mode rotates by ladder stage: listen -> read -> speak -> listen...
        val mode = listOf("listen", "read", "speak")[reviewStage(key) % 3]
        add(content, tv("Due today: ${due.size} · card ${(quizIdx % due.size) + 1} · ${mode.replaceFirstChar { it.uppercase() }} mode", 13f, true, SANDINK), 14)
        nextReviewLabel(key)?.let { add(content, tv(it, 12f, false, MUTED), 4) }
        val player = card(GREEN, 24, 18)
        val pr = row().apply { gravity = Gravity.CENTER }
        when (mode) {
            "listen" -> { pr.addView(playIcon("single:" + md5Hex(p.ar), 72, "Listen") { toggleSingle(p.ar, "single:" + md5Hex(p.ar)) })
                player.addView(pr)
                player.addView(tv("Listen. Choose the Nepali meaning.", 12f, true, WHITE)
                    .apply { gravity = Gravity.CENTER }, lp(8)) }
            "read" -> { player.addView(tv(p.ar, 44f, true, WHITE).apply { gravity = Gravity.CENTER })
                player.addView(tv("Read it. Choose the Nepali meaning.", 12f, true, WHITE)
                    .apply { gravity = Gravity.CENTER }, lp(8)) }
            else -> { player.addView(tv(p.ne, 22f, true, WHITE).apply { gravity = Gravity.CENTER })
                player.addView(tv("Say this in Arabic out loud.", 12f, true, WHITE)
                    .apply { gravity = Gravity.CENTER }, lp(8)) }
        }
        add(content, player, 12)
        if (mode == "speak") {
            if (!quizAnswered) {
                add(content, btn("Say it — check my Arabic", GREEN, WHITE, 52) {
                    reviewSpeakKey = key; reviewSpeakScore = -1; startSpeaking(p) }, 12)
                add(content, btn("I cannot speak now — show answer", SURFACE, GREEN, 48) {
                    quizAnswered = true; reviewSpeakScore = 0; scheduleReview(key, false); addGoal(1); show("review") }, 10)
            } else {
                val ok = reviewSpeakScore >= 60
                add(content, tv("${if (ok) "✓" else "✗"} ${p.ar} · ${p.roman} · score $reviewSpeakScore%", 16f, true,
                    if (ok) GREEN else CLAY), 14)
                add(content, tv(if (ok) "Next review: ${nextReviewLabel(key) ?: "graduated — word learned"}"
                    else "This word returns tomorrow.", 13f, false, MUTED), 4)
                add(content, btn("Next review card", GREEN, WHITE, 50) {
                    quizIdx++; quizAnswered = false; quizSelected = -1; reviewSpeakScore = -1; show("review") }, 12)
            }
            return
        }
        val all = LESSONS.flatMap { it.items }
        val opts = (listOf(p.ne) + (1..3).map { all[(quizIdx * 9 + it * 13) % all.size].ne }.distinct())
            .shuffled(Random((quizIdx * 29 + 6).toLong()))
        for ((oi, opt) in opts.withIndex()) {
            val fill = if (quizAnswered && opt == p.ne) GREENSOFT else if (quizSelected == oi) SANDSOFT else SURFACE
            val b = btn(opt, fill, INK, 56) { if (!quizAnswered) { quizSelected = oi; quizAnswered = true
                scheduleReview(key, opt == p.ne); addGoal(1); show("review") } }
            b.gravity = Gravity.CENTER_VERTICAL or Gravity.START; b.setPadding(dp(18), 0, dp(18), 0)
            add(content, b, 10)
        }
        if (quizAnswered) {
            val ok = opts.getOrNull(quizSelected) == p.ne
            add(content, tv(if (ok) "✓ Correct — ${nextReviewLabel(key) ?: "graduated — word learned"}"
                else "Wrong — this word returns tomorrow", 14f, true, if (ok) GREEN else CLAY), 14)
            add(content, btn("Next review card", GREEN, WHITE, 50) {
                quizIdx++; quizAnswered = false; quizSelected = -1; show("review") }, 12)
        }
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

    var gameId = ""; var gameScore = 0; var gameRound = 0; var gameLives = 3
    var gameGen = 0; var gameAnswered = false; var gameStreak = 0; var gameBusy = false
    var gameTimeLeft = 30
    var memFlipped = mutableListOf<Int>(); var memMatched = mutableSetOf<Int>(); var memCards = listOf<Pair<Int, Boolean>>()
    fun gameBest(id: String): Int = store.optInt("best:$id", -1)
    fun gamePlays(id: String): Int = store.optInt("plays:$id", 0)
    fun gameUnlocked(id: String): Boolean {
        val learned = lettersLearned().size; val done = doneSet().size
        return when (id) { "builder" -> learned >= 3; "memory" -> done >= 1
            "conversation" -> done >= 2; else -> true } }
    fun dailyGameId(): String {
        val ids = listOf("catch", "builder", "listen", "memory", "conversation", "numbers")
        val picked = ids[(epochDay() % 6).toInt()]
        return if (gameUnlocked(picked)) picked else "catch" }
    fun coins(): Int = store.optInt("coins", 0)
    fun addCoins(n: Int) { store.put("coins", coins() + n); touchActivity(); save() }
    // Single retargeting animator from the current presentation value:
    // re-tapping mid-shake/pop redirects smoothly instead of jumping,
    // and the last keyframe is exactly rest (translation 0 / scale 1).
    fun shake(v: View) {
        haptic(v, "reject") // same frame as the shake it confirms
        if (reducedMotion()) return
        feedbackAnims.remove(v)?.cancel()
        val amp = dp(6).toFloat()
        val anim = ValueAnimator.ofPropertyValuesHolder(
            PropertyValuesHolder.ofKeyframe("x",
                Keyframe.ofFloat(0f, v.translationX), Keyframe.ofFloat(0.33f, amp),
                Keyframe.ofFloat(0.66f, -amp), Keyframe.ofFloat(1f, 0f)))
        anim.duration = Motion.SHAKE; anim.interpolator = Motion.EASE_OUT
        anim.addUpdateListener { v.translationX = it.getAnimatedValue("x") as Float }
        anim.addListener(object : android.animation.AnimatorListenerAdapter() {
            override fun onAnimationEnd(a: android.animation.Animator) { v.translationX = 0f } })
        feedbackAnims[v] = anim; anim.start() }
    // Frequent pop: dip to 0.92, back to 1.0, no overshoot. Overshoot is
    // delight budget, reserved for the rare game-over check.
    fun pop(v: View, celebrate: Boolean = false) {
        if (reducedMotion()) return
        feedbackAnims.remove(v)?.cancel()
        val from = v.scaleX
        val frames = if (celebrate) arrayOf(Keyframe.ofFloat(0f, from),
                Keyframe.ofFloat(0.55f, 1.12f), Keyframe.ofFloat(1f, 1f))
            else arrayOf(Keyframe.ofFloat(0f, from),
                Keyframe.ofFloat(0.4f, 0.92f), Keyframe.ofFloat(1f, 1f))
        val anim = ValueAnimator.ofPropertyValuesHolder(
            PropertyValuesHolder.ofKeyframe("s", *frames))
        anim.duration = if (celebrate) 280 else Motion.POP
        anim.interpolator = Motion.EASE_OUT
        anim.addUpdateListener { val sc = it.getAnimatedValue("s") as Float
            v.scaleX = sc; v.scaleY = sc }
        anim.addListener(object : android.animation.AnimatorListenerAdapter() {
            override fun onAnimationEnd(a: android.animation.Animator) { v.scaleX = 1f; v.scaleY = 1f } })
        feedbackAnims[v] = anim; anim.start() }
    // Game-over entrance stagger: check 0, title 60, score 110,
    // mistakes 150ms; buttons are never staggered (tappable at once).
    fun staggerIn(v: View, delayMs: Long) {
        if (delayMs == 0L) return
        v.alpha = 0f
        if (!reducedMotion()) v.translationY = dp(8).toFloat()
        v.animate().alpha(1f).translationY(0f).setStartDelay(delayMs)
            .setDuration(Motion.POP).setInterpolator(Motion.EASE_OUT).start() }
    // Let feedback render before the rebuild that would cancel it.
    fun showGameAfter(delayMs: Long) {
        gameBusy = true
        handler.postDelayed({ gameBusy = false; if (screen == "game") show("game") }, delayMs) }
    fun gameHud(title: String, totalRounds: Int) {
        screenHeader(title, "Round ${gameRound + 1} of $totalRounds · 2–3 minutes", "games", back = true)
        val hud = card(GREEN, 20, 12); val r = row()
        r.addView(tv("Score ${fmt(gameScore)}", 14f, true, WHITE).tabular(), LinearLayout.LayoutParams(0, -2, 1f))
        r.addView(icon3("flame", 22, ""))
        r.addView(tv("$gameStreak", 14f, true, WHITE))
        r.addView(icon3("heart", 22, "Lives").apply { setPadding(dp(6), dp(2), dp(2), dp(2)) })
        r.addView(tv("$gameLives", 14f, true, WHITE))
        r.addView(icon3("coin", 22, "Coins").apply { setPadding(dp(6), dp(2), dp(2), dp(2)) })
        r.addView(tv(fmt(coins()), 14f, true, WHITE).tabular())
        hud.addView(r); hud.addView(thinProgress(gameRound, totalRounds), lp(8))
        add(content, hud, 14)
    }
    fun gameOver(title: String, totalRounds: Int) {
        gameGen++
        if (gameScore > gameBest(gameId)) store.put("best:$gameId", gameScore)
        store.put("plays:$gameId", gamePlays(gameId) + 1); save()
        val daily = dailyGameId()
        var bonus = 0
        if (gameId == daily && store.optString("dailyGameDone") != todayKey()) {
            bonus = 20; addCoins(20); store.put("dailyGameDone", todayKey()); save() }
        addGoal(2)
        val c = card(GREENSOFT, 24, 20)
        val check = tv("✓", 54f, true, LINK).apply { gravity = Gravity.CENTER }
        c.addView(check); pop(check, celebrate = true); haptic(check, "confirm")
        val goTitle = tv("$title finished!", 20f, true).apply { gravity = Gravity.CENTER }
        c.addView(goTitle, lp(8)); staggerIn(goTitle, 60)
        val goScore = tv("Score ${fmt(gameScore)} · Best ${fmt(gameBest(gameId))} · Coins ${fmt(coins())}${if (bonus > 0) " · Daily challenge +20 coins" else ""}",
            14f, true, GREEN).apply { gravity = Gravity.CENTER }
        c.addView(goScore, lp(6)); staggerIn(goScore, 110)
        val goMistakes = tv("Mistakes return in Smart review: tomorrow, then 3, 7, 14, 30, 60 days.", 12f, false, MUTED)
            .apply { gravity = Gravity.CENTER }
        c.addView(goMistakes, lp(6)); staggerIn(goMistakes, 150)
        add(content, c, 18)
        add(content, btn("Play again", GREEN, WHITE, 52) { startGame(gameId) }, 14)
        add(content, btn("Games hub", SURFACE, GREEN, 50) { show("games") }, 10)
    }
    fun startGame(id: String) {
        gameId = id; gameScore = 0; gameRound = 0; gameLives = 3; gameStreak = 0
        gameAnswered = false; gameBusy = false; memFlipped = mutableListOf(); memMatched = mutableSetOf(); memCards = listOf(); gameTimeLeft = 30
        joinPicked = mutableListOf(); joinDone = false; show("game")
    }
    fun gamesScreen() {
        screenHeader("Games", "Learn by playing · offline · no ads", "games")
        val dailyNames = mapOf("catch" to "Letter Catch", "builder" to "Word Builder",
            "listen" to "Listen & Tap", "memory" to "Memory Match",
            "conversation" to "Conversation Choice", "numbers" to "Number Rush")
        val dailyId = dailyGameId()
        val daily = card(GREEN, 24, 18)
        val dr = row()
        val dcol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        dcol.addView(tv("DAILY CHALLENGE", 11f, true, WHITE))
        dcol.addView(tv(dailyNames[dailyId] ?: "Letter Catch", 20f, true, WHITE), lp(4))
        dcol.addView(tv(if (store.optString("dailyGameDone") == todayKey()) "Done today · +20 coins earned"
            else "Finish it today for +20 bonus coins", 12.5f, false, WHITE), lp(2))
        dr.addView(dcol, LinearLayout.LayoutParams(0, -2, 1f))
        dr.addView(icon3("coin", 60, "Bonus coins"))
        daily.addView(dr)
        daily.addView(btn("Play daily challenge", SAND, INK, 50) { startGame(dailyId) }
            .apply { textSize = 15f }, lp(12))
        add(content, daily, 16)
        val stats = row()
        stats.addView(icon3("coin", 28, ""))
        stats.addView(tv("Coins ${fmt(coins())}", 15f, true, SANDINK).tabular().apply { setPadding(dp(6), 0, 0, 0) },
            LinearLayout.LayoutParams(0, -2, 1f))
        stats.addView(icon3("flame", 26, ""))
        stats.addView(tv("${store.optInt("streak")}-day streak", 14f, true).apply { setPadding(dp(6), 0, 0, 0) })
        add(content, stats, 14)
        val games = listOf(
            Triple("catch", "Letter Catch", "Hear a letter, catch it falling"),
            Triple("builder", "Word Builder", "Join tiles, build the word"),
            Triple("listen", "Listen & Tap", "Hear Arabic, tap the meaning"),
            Triple("memory", "Memory Match", "Match Arabic with Nepali"),
            Triple("conversation", "Conversation Choice", "Boss asks, you answer right"),
            Triple("numbers", "Number Rush", "Hear the number, tap fast"),
            Triple("write", "Write It", "Whiteboard tracing, % matched"))
        val unlocks = mapOf("builder" to 3, "memory" to 1, "conversation" to 2)
        val icons = mapOf("catch" to "catch", "builder" to "builder", "listen" to "listen",
            "memory" to "memory", "conversation" to "conversation", "numbers" to "numbers",
            "write" to "write")
        var grow = row(); var count = 0
        for (g in games) {
            if (count == 2) { add(content, grow, 12); grow = row(); count = 0 }
            val need = unlocks[g.first] ?: 0
            val unlocked = gameUnlocked(g.first)
            val c = card(SURFACE, 22, 14); c.minimumHeight = dp(196)
            if (!unlocked) c.alpha = 0.62f
            c.addView(icon3(icons[g.first] ?: "games", 56, g.second))
            c.addView(tv(g.second, 15f, true), lp(8))
            c.addView(tv(g.third, 12f, false, MUTED).apply { minLines = 2 }, lp(2))
            val best = gameBest(g.first)
            c.addView(tv(if (best >= 0) "Best $best · played ${gamePlays(g.first)}×" else "Not played yet",
                11.5f, true, SANDINK), lp(4))
            if (unlocked) {
                c.addView(btn("Play", GREEN, WHITE, 42) {
                    if (g.first == "write") { wbLevel = 0; wbIdx = 0; wbScore = -1; show("whiteboard") }
                    else startGame(g.first) }, lp(8))
            } else {
                val lockRow = row()
                lockRow.addView(ImageView(this).apply {
                    materialIcon("ic_m_lock", SAND, 18)?.let { setImageDrawable(it) }
                    layoutParams = LinearLayout.LayoutParams(dp(20), dp(20)) })
                val needText = if (g.first == "builder") "Learn $need letters to unlock"
                    else "Finish $need ${if (need == 1) "lesson" else "lessons"} to unlock"
                lockRow.addView(tv(needText, 12f, true, SANDINK).apply { setPadding(dp(6), 0, 0, 0) })
                c.addView(lockRow, lp(10))
            }
            c.setOnClickListener {
                if (unlocked) { if (g.first == "write") { wbLevel = 0; wbIdx = 0; wbScore = -1; show("whiteboard") } else startGame(g.first) }
                else toast(if (g.first == "builder") "Learn $need letters in Basics first."
                    else "Finish $need ${if (need == 1) "lesson" else "lessons"} first.") }
            grow.addView(c, LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = dp(10) }); count++
        }
        if (count == 1) grow.addView(View(this),
            LinearLayout.LayoutParams(0, 1, 1f).apply { rightMargin = dp(10) })
        add(content, grow, 12)
    }
    fun gameScreen() {
        when (gameId) {
            "catch" -> letterCatchGame(); "builder" -> wordBuilderGame(); "listen" -> listenTapGame()
            "memory" -> memoryGame(); "conversation" -> conversationGame(); "numbers" -> numberRushGame()
            else -> gamesScreen()
        }
    }
    fun letterCatchGame() {
        val total = 8
        if (gameRound >= total || gameLives <= 0) { screenHeader("Letter Catch", "", "games", back = true)
            gameOver("Letter Catch", total); return }
        gameHud("Letter Catch", total)
        val target = (gameRound * 7 + 3) % 28; val l = LETTERS[target]
        add(content, tv("Catch the letter you hear: ${l.name} · ${l.ne}", 15f, true).apply { gravity = Gravity.CENTER }, 14)
        add(content, playTextBtn("single:" + md5Hex(l.glyph), "Listen again", SURFACE, GREEN, 44) { toggleSingle(l.glyph, "single:" + md5Hex(l.glyph)) }, 8)
        val arena = FrameLayout(this).apply { background = bg(GREENSOFT, 24) }
        add(content, arena, 12); arena.layoutParams = LinearLayout.LayoutParams(-1, dp(380))
        val opts = (listOf(target) + listOf((target + 1) % 28, (target + 6) % 28, (target + 13) % 28).distinct())
            .shuffled(Random((gameRound * 31 + 7).toLong()))
        val gen = ++gameGen; gameAnswered = false
        val widthPx = resources.displayMetrics.widthPixels - dp(40)
        speakArabic(l.glyph)
        for ((oi, li) in opts.withIndex()) {
            val tile = tv(LETTERS[li].glyph, 40f, true, LINK).apply {
                gravity = Gravity.CENTER; background = bg(SURFACE, 20, SAND); elevation = dp(4).toFloat() }
            // Wrapper falls (gravity); inner tile shakes/pops — separate
            // animators, so feedback never retimes or cancels the fall.
            val wrap = FrameLayout(this); wrap.addView(tile, FrameLayout.LayoutParams(-1, -1))
            arena.addView(wrap, FrameLayout.LayoutParams(dp(76), dp(76)).apply {
                leftMargin = (widthPx * oi / 4) + dp(6); topMargin = dp(8) })
            val duration = maxOf(2600L, 5200L - gameRound * 350L)
            wrap.animate().translationY(dp(290).toFloat()).setDuration(duration)
                .setInterpolator(android.view.animation.AccelerateInterpolator(1.2f))
                .withEndAction { if (gen == gameGen && !gameAnswered && li == target) {
                    gameAnswered = true; gameLives--; gameStreak = 0
                    toast("It landed! That was ${l.glyph} ${l.name}")
                    handler.postDelayed({ if (gen == gameGen) { gameRound++; show("game") } }, 700) } }.start()
            tile.setOnClickListener {
                if (gameAnswered) return@setOnClickListener
                if (li == target) { gameAnswered = true; gameScore += 10 + gameStreak * 2; gameStreak++
                    addCoins(2); markLetter(li); pop(tile); speakArabic(l.glyph)
                    handler.postDelayed({ if (gen == gameGen) { gameRound++; show("game") } }, 320) }
                else { shake(tile); gameStreak = 0; toast("That is ${LETTERS[li].name}. Listen again.")
                    speakArabic(l.glyph) } }
        }
    }
    fun wordBuilderGame() {
        val total = 6
        if (gameRound >= total) { screenHeader("Word Builder", "", "games", back = true)
            gameOver("Word Builder", total); return }
        gameHud("Word Builder", total)
        val word = JOIN_WORDS[(gameRound + joinWordIdx) % JOIN_WORDS.size]
        add(content, tv("Build: ${word.ne} · ${word.roman}", 16f, true).apply { gravity = Gravity.CENTER }, 14)
        add(content, tv("Tap tiles in reading order — first sound is rightmost in Arabic.", 12f, false, MUTED)
            .apply { gravity = Gravity.CENTER }, 4)
        val timer = thinProgress(gameTimeLeft, 30); add(content, timer, 12)
        val gen = ++gameGen
        var left = gameTimeLeft
        fun tick() { handler.postDelayed({ if (gen == gameGen && screen == "game" && !joinDone) {
            left--; gameTimeLeft = left; timer.progress = left
            if (left <= 0) { toast("Time! Word was ${word.ar} ${word.roman}")
                gameRound++; joinPicked = mutableListOf(); joinDone = false; show("game") }
            else tick() } }, 1000) }
        tick()
        val shuffled = word.tiles.indices.shuffled(Random((gameRound * 41 + 3).toLong()))
        val trow = row()
        for (ti in shuffled) {
            val picked = joinPicked.contains(ti)
            val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                background = bg(if (picked) GREENSOFT else SURFACE, 18, if (picked) GREEN else SAND)
                elevation = dp(3).toFloat(); setPadding(dp(8), dp(12), dp(8), dp(12)); pressable(this)
                setOnClickListener {
                    if (gameBusy) return@setOnClickListener
                    if (ti == joinPicked.size) { joinPicked.add(ti); pop(this); haptic(this, "tick"); speakArabic(word.tiles[ti].first)
                        if (joinPicked.size == word.tiles.size) { joinDone = true
                            gameScore += 10 + left / 3; gameStreak++; addCoins(3) }
                        showGameAfter(Motion.POP) }
                    else { shake(this); gameStreak = 0 } } }
            col.addView(tv(word.tiles[ti].first, 36f, true, LINK).apply { gravity = Gravity.CENTER })
            col.addView(tv(word.tiles[ti].second, 11f, false, MUTED).apply { gravity = Gravity.CENTER })
            trow.addView(col, LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = dp(8) })
        }
        add(content, trow, 16)
        if (joinDone) {
            val c = card(GREENSOFT, 20, 16)
            val big = tv(word.ar, 46f, true, LINK).apply { gravity = Gravity.CENTER }
            c.addView(big); pop(big)
            c.addView(tv("${word.roman} · ${word.ne} · +${10 + left / 3} points", 14f, true)
                .apply { gravity = Gravity.CENTER }, lp(4))
            add(content, c, 14)
            add(content, btn("Next word", GREEN, WHITE, 50) { gameRound++; gameTimeLeft = 30
                joinPicked = mutableListOf(); joinDone = false; show("game") }, 12)
        }
    }
    fun listenTapGame() {
        val total = 8
        if (gameRound >= total || gameLives <= 0) { screenHeader("Listen & Tap", "", "games", back = true)
            gameOver("Listen & Tap", total); return }
        gameHud("Listen & Tap", total)
        val all = LESSONS.flatMapIndexed { li, lesson -> lesson.items.mapIndexed { ii, p -> Triple(li, ii, p) } }
        val (li, ii, p) = all[(gameRound * 11 + 5) % all.size]
        val player = card(GREEN, 24, 18)
        val pr = row().apply { gravity = Gravity.CENTER }
        pr.addView(playIcon("single:" + md5Hex(p.ar), 76, "Listen") { toggleSingle(p.ar, "single:" + md5Hex(p.ar)) })
        player.addView(pr)
        player.addView(tv("Hear the Arabic. Tap its Nepali meaning.", 12f, true, WHITE)
            .apply { gravity = Gravity.CENTER }, lp(8))
        add(content, player, 16)
        speakArabic(p.ar)
        val opts = (listOf(p.ne) + (1..3).map { all[(gameRound * 11 + 5 + it * 17) % all.size].third.ne }.distinct())
            .shuffled(Random((gameRound * 43 + 9).toLong()))
        for ((oi, opt) in opts.withIndex()) {
            val fill = if (gameAnswered && opt == p.ne) GREENSOFT else SURFACE
            lateinit var b: Button; b = btn(opt, fill, INK, 58) {
                if (!gameAnswered && !gameBusy) { gameAnswered = true
                    if (opt == p.ne) { gameScore += 10 + gameStreak * 2; gameStreak++; addCoins(2)
                        scheduleReview("$li:$ii", true); show("game") }
                    else { gameLives--; gameStreak = 0; shake(b); scheduleReview("$li:$ii", false)
                        showGameAfter(Motion.SHAKE) } } }
            b.gravity = Gravity.CENTER_VERTICAL or Gravity.START; b.setPadding(dp(18), 0, dp(18), 0)
            add(content, b, 10)
        }
        if (gameAnswered) {
            add(content, tv("${p.ar} · ${p.roman} · ${p.ne}", 15f, true, LINK).apply { gravity = Gravity.CENTER }, 14)
            add(content, btn("Next", GREEN, WHITE, 50) { gameRound++; gameAnswered = false; show("game") }, 12)
        }
    }
    fun memoryGame() {
        val total = 6
        if (memCards.isEmpty()) {
            val pairs = (0 until total).map { LESSONS[it % LESSONS.size].items[it % 5] }
            memCards = (pairs.indices.map { it to true } + pairs.indices.map { it to false })
                .shuffled(Random((epochDay() % 1000).toLong()))
            memMatched = mutableSetOf(); memFlipped = mutableListOf()
        }
        val pairs = (0 until total).map { LESSONS[it % LESSONS.size].items[it % 5] }
        gameHud("Memory Match", total)
        add(content, tv("Flip two cards. Match Arabic with Nepali meaning. Matched ${memMatched.size} of $total",
            13f, false, MUTED).apply { gravity = Gravity.CENTER }, 12)
        var grow = row(); var count = 0
        for ((ci, cardPair) in memCards.withIndex()) {
            if (count == 3) { add(content, grow, 10); grow = row(); count = 0 }
            val (pairIdx, isArabic) = cardPair
            val faceUp = memFlipped.contains(ci) || memMatched.contains(pairIdx)
            val c = card(if (memMatched.contains(pairIdx)) GREENSOFT else if (faceUp) SURFACE else GREEN, 18, 10)
            c.minimumHeight = dp(96)
            if (faceUp) c.addView(tv(if (isArabic) pairs[pairIdx].ar else pairs[pairIdx].ne,
                if (isArabic) 26f else 13f, true, GREEN).apply { gravity = Gravity.CENTER })
            else c.addView(icon3("book", 48, "Memory card").apply {
                layoutParams = LinearLayout.LayoutParams(dp(48), dp(48)).apply { gravity = Gravity.CENTER } })
            c.setOnClickListener {
                if (faceUp || memFlipped.size >= 2 || gameBusy) return@setOnClickListener
                // Flip renders first (~300ms), then the rebuild reveals the face.
                if (!reducedMotion()) c.animate().rotationY(90f).setDuration(140)
                    .setInterpolator(Motion.EASE_IN_OUT)
                    .withEndAction { c.rotationY = -90f
                        c.animate().rotationY(0f).setDuration(140)
                            .setInterpolator(Motion.EASE_OUT).start() }.start()
                memFlipped.add(ci)
                if (memFlipped.size == 2) {
                    val a = memCards[memFlipped[0]]; val b2 = memCards[memFlipped[1]]
                    gameBusy = true
                    if (a.first == b2.first && a.second != b2.second) {
                        memMatched.add(a.first); gameScore += 15; gameStreak++; addCoins(3)
                        speakArabic(pairs[a.first].ar)
                        handler.postDelayed({ memFlipped = mutableListOf(); gameBusy = false
                            if (screen == "game") show("game") }, 450)
                    } else { gameStreak = 0
                        handler.postDelayed({ memFlipped = mutableListOf(); gameBusy = false
                            if (screen == "game") show("game") }, 750) }
                    handler.postDelayed({ if (screen == "game") show("game") }, 300)
                } else showGameAfter(300)
            }
            grow.addView(c, LinearLayout.LayoutParams(0, dp(104), 1f).apply { rightMargin = dp(10) }); count++
        }
        add(content, grow, 10)
        if (memMatched.size == total) { memCards = listOf(); gameRound = total; gameOver("Memory Match", total) }
    }
    fun conversationGame() {
        val total = 6
        if (gameRound >= total || gameLives <= 0) { screenHeader("Conversation Choice", "", "games", back = true)
            gameOver("Conversation Choice", total); return }
        gameHud("Conversation Choice", total)
        val scenes = roleplayScenes().filter { (it.optJSONArray("lines")?.length() ?: 0) >= 4 }
        val scene = scenes[(gameRound * 3 + 1) % scenes.size]
        val lines = scene.optJSONArray("lines")!!
        val askIdx = (gameRound % 3) * 2
        val ask = lines.getJSONObject(askIdx); val correct = lines.getJSONObject(askIdx + 1)
        add(content, tv("${scene.optString("category")} · ${scene.optString("title")}", 12f, true, SANDINK), 14)
        val askCard = card(SANDSOFT, 22, 16)
        askCard.addView(tv("${ask.optString("speaker")} says:", 12f, true, SANDINK))
        askCard.addView(tv(ask.optString("ar"), 32f, true).apply { gravity = Gravity.CENTER }, lp(8))
        askCard.addView(tv("${ask.optString("roman")} · ${ask.optString("ne")}", 13f, false, MUTED)
            .apply { gravity = Gravity.CENTER }, lp(4))
        askCard.addView(playTextBtn("single:" + md5Hex(ask.optString("ar")), "Listen", GREEN, WHITE, 46) { toggleSingle(ask.optString("ar"), "single:" + md5Hex(ask.optString("ar"))) }, lp(10))
        add(content, askCard, 10)
        speakArabic(ask.optString("ar"))
        add(content, tv("Choose the correct reply:", 15f, true), 16)
        val wrongs = listOf(lines.getJSONObject((askIdx + 3) % lines.length()),
            scenes[(gameRound + 2) % scenes.size].optJSONArray("lines")!!.getJSONObject(1))
        val opts = (listOf(correct) + wrongs).shuffled(Random((gameRound * 47 + 11).toLong()))
        for (opt in opts) {
            val isCorrect = opt.optString("ar") == correct.optString("ar")
            val fill = if (gameAnswered && isCorrect) GREENSOFT else SURFACE
            lateinit var b: Button; b = btn("${opt.optString("ar")}  ·  ${opt.optString("roman")}", fill, INK, 58) {
                if (!gameAnswered && !gameBusy) { gameAnswered = true
                    if (isCorrect) { gameScore += 15 + gameStreak * 2; gameStreak++; addCoins(3)
                        speakArabic(correct.optString("ar")); show("game") }
                    else { gameLives--; gameStreak = 0; shake(b); showGameAfter(Motion.SHAKE) } } }
            add(content, b, 10)
        }
        if (gameAnswered) {
            add(content, tv("Correct reply: ${correct.optString("ar")} · ${correct.optString("roman")} · ${correct.optString("ne")}",
                14f, true, GREEN), 14)
            add(content, btn("Next conversation", GREEN, WHITE, 50) {
                gameRound++; gameAnswered = false; show("game") }, 12)
        }
    }
    fun numberRushGame() {
        val total = 10
        if (gameRound >= total || gameLives <= 0) { screenHeader("Number Rush", "", "games", back = true)
            gameOver("Number Rush", total); return }
        gameHud("Number Rush", total)
        val numbers = try {
            val arr = JSONObject(assets.open("numbers.json").bufferedReader().readText())
                .optJSONArray("numbers") ?: JSONArray()
            (0 until arr.length()).map { arr.getJSONObject(it) }.filter { it.optInt("n") in 1..100 }
        } catch (e: Exception) { emptyList() }
        if (numbers.isEmpty()) { add(content, infoBubble("Numbers not available."), 16); return }
        val target = numbers[(gameRound * 37 + 13) % numbers.size]
        val player = card(GREEN, 24, 18)
        val pr = row().apply { gravity = Gravity.CENTER }
        pr.addView(playIcon("single:" + md5Hex(target.optString("ar")), 72, "Listen to number") {
            toggleSingle(target.optString("ar"), "single:" + md5Hex(target.optString("ar"))) })
        player.addView(pr)
        player.addView(tv("Hear the Arabic number. Tap the digits fast — prices at the shop!",
            12f, true, WHITE).apply { gravity = Gravity.CENTER }, lp(8))
        add(content, player, 16)
        speakArabic(target.optString("ar"))
        val n = target.optInt("n")
        val opts = (listOf(n, n + 1, maxOf(1, n - 2), n + 10).distinct())
            .shuffled(Random((gameRound * 53 + 17).toLong()))
        var orow = row(); var count = 0
        for (opt in opts) {
            if (count == 2) { add(content, orow, 10); orow = row(); count = 0 }
            val fill = if (gameAnswered && opt == n) GREENSOFT else SURFACE
            lateinit var b: Button; b = btn("$opt", fill, INK, 72) {
                if (!gameAnswered && !gameBusy) { gameAnswered = true
                    if (opt == n) { gameScore += 10 + gameStreak * 2; gameStreak++; addCoins(2); show("game") }
                    else { gameLives--; gameStreak = 0; shake(b); showGameAfter(Motion.SHAKE) } } }
            b.textSize = 24f
            orow.addView(b, LinearLayout.LayoutParams(0, dp(72), 1f).apply { rightMargin = dp(10) }); count++
        }
        add(content, orow, 10)
        if (gameAnswered) {
            add(content, tv("${target.optString("ar")} · ${target.optString("roman")} = $n · ${target.optString("ne")}",
                15f, true, GREEN).apply { gravity = Gravity.CENTER }, 14)
            add(content, btn("Next number", GREEN, WHITE, 50) {
                gameRound++; gameAnswered = false; show("game") }, 12)
        }
    }
    var wbLevel = 0; var wbIdx = 0; var wbScore = -1; var wbDemoGen = 0
    fun whiteboardScreen() {
        screenHeader("Whiteboard · Write It", "Watch how it is written, then trace with your finger", "book", back = true)
        val levels = listOf("Letters", "Joined letters", "Short words")
        val lrow = row()
        for ((i, label) in levels.withIndex()) lrow.addView(chip(label, wbLevel == i) {
            wbLevel = i; wbIdx = 0; wbScore = -1; show("whiteboard") },
            LinearLayout.LayoutParams(0, dp(48), 1f).apply { rightMargin = dp(6) })
        add(content, lrow, 14)
        val targets: List<Triple<String, String, String>> = when (wbLevel) {
            1 -> listOf(Triple("بـ", "Baa at start", "बा सुरुमा"), Triple("ـبـ", "Baa middle", "बा बीचमा"),
                Triple("ـب", "Baa final", "बा अन्तमा"), Triple("سلام", "salaam joined", "शान्ति"),
                Triple("كتاب", "kitaab joined", "किताब"))
            2 -> JOIN_WORDS.map { Triple(it.ar, it.roman, it.ne) }
            else -> LETTERS.map { Triple(it.glyph, "${it.name} · ${it.sound}", it.ne) }
        }
        val target = targets[wbIdx % targets.size]
        add(content, tv("${target.first}  ·  ${target.second} · ${target.third}", 17f, true, LINK)
            .apply { gravity = Gravity.CENTER }, 14)
        add(content, tv("Gold dot = start here. Arabic writes right to left.", 12f, false, MUTED)
            .apply { gravity = Gravity.CENTER }, 4)
        val board = WhiteboardView(this).apply { guide = target.first; elevation = dp(3).toFloat() }
        add(content, board, 12); board.layoutParams = LinearLayout.LayoutParams(-1, dp(380))
        fun playDemo() {
            if (reducedMotion()) { speakArabic(target.first); return }
            val gen = ++wbDemoGen // rapid "Show me" taps: only the latest loop runs
            board.demoProgress = 0f
            val start = System.currentTimeMillis()
            fun step() { if (gen != wbDemoGen || !board.isAttachedToWindow) return
                val p = (System.currentTimeMillis() - start) / 1400f
                board.demoProgress = p.coerceIn(0f, 1f); board.invalidate()
                if (p < 1f) handler.postDelayed({ step() }, 30) }
            step(); speakArabic(target.first)
        }
        board.post { playDemo() }
        val controls = row()
        controls.addView(chip("▶ Show me", false) { playDemo() },
            LinearLayout.LayoutParams(0, dp(44), 1f).apply { rightMargin = dp(6) })
        controls.addView(chip("Undo", false) { board.undo() },
            LinearLayout.LayoutParams(0, dp(44), 1f).apply { rightMargin = dp(6) })
        controls.addView(chip("Clear", false) { board.clearAll(); wbScore = -1 },
            LinearLayout.LayoutParams(0, dp(44), 1f))
        add(content, controls, 12)
        val resultHolder = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL
            minimumHeight = dp(118) }
        resultHolder.addView(tv("Your score will appear here.", 12f, false, MUTED)
            .apply { gravity = Gravity.CENTER; minHeight = dp(118) })
        add(content, resultHolder, 14)
        val actions = row()
        actions.addView(btn("Check my writing", GREEN, WHITE, 52) {
            wbScore = board.scorePercent()
            haptic(board, if (wbScore >= 60) "confirm" else "reject")
            val coinKey = "$wbLevel:$wbIdx:${target.first}"
            if (wbScore >= 60 && wbCoinAwarded.add(coinKey)) { addCoins(3); addGoal(1)
                if (wbLevel == 0) markLetter(wbIdx % 28) }
            speakArabic(target.first)
            resultHolder.removeAllViews()
            val c = card(if (wbScore >= 60) GREENSOFT else SANDSOFT, 20, 16)
            val scoreTv = tv("$wbScore% matched", 26f, true, LINK).apply { gravity = Gravity.CENTER }
            c.addView(scoreTv); pop(scoreTv)
            c.addView(tv(when { wbScore >= 85 -> "Beautiful writing! Next one."
                wbScore >= 60 -> "Good tracing. Cover the faint letter fully."
                wbScore >= 35 -> "Getting there. Follow the gold dot, slow and smooth."
                else -> "Try again slowly on top of the faint letter." }, 13f, false, MUTED)
                .apply { gravity = Gravity.CENTER }, lp(6))
            resultHolder.addView(c) },
            LinearLayout.LayoutParams(0, dp(52), 1f).apply { rightMargin = dp(8) })
        actions.addView(btn("Next ›", SURFACE, GREEN, 52) {
            wbIdx++; wbScore = -1; show("whiteboard") }, LinearLayout.LayoutParams(0, dp(52), 1f))
        add(content, actions, 14)
    }
    fun roleplayScenes(): List<JSONObject> {
        cachedScenes?.let { return it }
        val out = try {
            val arr = JSONObject(assets.open("roleplay.json").bufferedReader().readText()).optJSONArray("scenes") ?: JSONArray()
            (0 until arr.length()).map { arr.getJSONObject(it) }
        } catch (e: Exception) { emptyList() }
        cachedScenes = out; return out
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
            val all = cachedNumbers ?: run {
                val arr = JSONObject(assets.open("numbers.json").bufferedReader().readText()).optJSONArray("numbers") ?: JSONArray()
                (0 until arr.length()).map { arr.getJSONObject(it) }.also { cachedNumbers = it } }
            val cat = NUMBER_CATS[numberCat].second
            all.filter { it.optString("cat") == cat }
                .map { o -> Phrase(o.optString("ar"), o.optString("roman"),
                    "${o.optInt("n")} · ${o.optString("ne")} · ${o.optString("en")}", "", o.optString("ne")) }
        } catch (e: Exception) { emptyList() }
    }
    fun audioTitle(): String = when {
        audioLesson >= 0 -> "Lesson ${audioLesson + 1} · ${LESSONS[audioLesson].title}"
        audioLesson == -1 -> "Numbers ${NUMBER_CATS[numberCat].first}"
        else -> roleplayScenes().getOrNull(-audioLesson - 2)?.optString("title") ?: "Conversation Audio" }
    fun pickerRow(parent: LinearLayout, label: String, selected: Boolean, key: String,
                  select: () -> Unit, play: () -> Unit) {
        val r = row(); r.background = bg(if (selected) GREENSOFT else WHITE, 16)
        r.setPadding(dp(12), dp(6), dp(6), dp(6))
        val labelTv = tv(label, 14f, selected).apply { setOnClickListener { select() } }
        r.addView(labelTv, LinearLayout.LayoutParams(0, -2, 1f))
        val b = btn(playPauseLabel(key), GREEN, WHITE, 44) { play() }
        rowPlayBtns[key] = b
        r.addView(b, LinearLayout.LayoutParams(dp(104), dp(46)))
        parent.addView(r, lp(8))
    }
    fun buildUpNext(holder: LinearLayout) {
        holder.removeAllViews()
        val items = audioItems()
        val upNext = items.drop(audioItem + 1).take(3)
        if (upNext.isEmpty()) holder.addView(card(SURFACE, 16, 12).apply {
            minimumHeight = dp(188); addView(tv("End of this selection", 12f, false, MUTED)) }, lp(8))
        for (item in upNext) {
            val c = card(SURFACE, 16, 12); val r = row()
            r.addView(tv("${item.roman} · ${item.ne}", 13.5f, false, INK), LinearLayout.LayoutParams(0, -2, 1f))
            r.addView(tv(item.ar, 20f, true))
            c.addView(r); holder.addView(c, lp(8))
        }
    }
    fun audioScreen() {
        screenHeader("Audio class", "Hands-free · tap headphone to play/pause", "headphones",
            iconClick = { toggleSteps({ fullSteps(audioItem) }, selectionKey()); updateAudioUi() })
        val items = audioItems()
        if (items.isEmpty()) { add(content, infoBubble("No audio items in this selection."), 16); return }
        audioItem = audioItem.coerceIn(0, items.size - 1)
        chunkIdx = chunkIdx.coerceIn(0, chunkCount() - 1)
        val p = items[audioItem]
        // Now playing card (prototype)
        val now = card(SURFACE, 24, 18)
        val badgeText = when { audioLesson <= -2 -> "CONVERSATION AUDIO · ${audioTitle().uppercase()}"
            audioLesson == -1 -> "NUMBERS · ${NUMBER_CATS[numberCat].first}"
            else -> "LESSON ${audioLesson + 1} · ${LESSONS[audioLesson].title.uppercase()}" }
        now.addView(tv(badgeText, 11f, true, INK).apply { background = bg(SANDSOFT, 999)
            setPadding(dp(12), dp(5), dp(12), dp(5)); gravity = Gravity.CENTER })
        arTv = tv(p.ar, 40f, true).apply { gravity = Gravity.CENTER }
        now.addView(arTv!!, lp(14))
        subTv = tv("${p.roman} · ${p.ne}", 15.5f, true, INK).apply { gravity = Gravity.CENTER }
        now.addView(subTv!!, lp(4))
        statusTv = tv(when { audioPlaying && audioPaused -> "Paused"; audioPlaying -> "Playing"
            else -> "Arabic → Nepali meaning → Arabic" }, 13f, false, MUTED).apply { gravity = Gravity.CENTER }
        now.addView(statusTv!!, lp(8))
        now.addView(tv(meaningVoiceNote.ifEmpty { " " }, 11f, false, SANDINK)
            .apply { gravity = Gravity.CENTER; minHeight = dp(18) }, lp(4))
        waveView = WaveView(this).apply { barColor = GREEN; active = audioPlaying && !audioPaused }
        now.addView(waveView!!, LinearLayout.LayoutParams(-1, dp(40)).apply { topMargin = dp(8) })
        add(content, now, 16)
        // Controls
        val controls = row().apply { gravity = Gravity.CENTER }
        controls.addView(btn("‹ Prev", SURFACE, GREEN, 56) {
            val was = audioPlaying && !audioPaused; stopAudio()
            audioItem = maxOf(0, audioItem - 1); chunkIdx = audioItem / chunkSize(); show("audio")
            if (was) startSteps(fullSteps(audioItem), selectionKey()) },
            LinearLayout.LayoutParams(0, dp(56), 1f))
        mainPlayBtn = btn(playPauseLabel(selectionKey()), GREEN, WHITE, 64) {
            toggleSteps({ fullSteps(audioItem) }, selectionKey()); updateAudioUi() }
        mainPlayBtn!!.textSize = 17f
        controls.addView(mainPlayBtn!!, LinearLayout.LayoutParams(0, dp(64), 1.4f).apply {
            leftMargin = dp(10); rightMargin = dp(10) })
        controls.addView(btn("Next ›", SURFACE, GREEN, 56) {
            val was = audioPlaying && !audioPaused; stopAudio()
            audioItem = minOf(items.size - 1, audioItem + 1); chunkIdx = audioItem / chunkSize(); show("audio")
            if (was) startSteps(fullSteps(audioItem), selectionKey()) },
            LinearLayout.LayoutParams(0, dp(56), 1f))
        add(content, controls, 14)
        val base = chunkIdx * chunkSize()
        progBar = thinProgress(audioItem - base + 1, chunkItems().size)
        content.addView(progBar!!, LinearLayout.LayoutParams(-1, dp(8)).apply {
            topMargin = dp(12); leftMargin = dp(6); rightMargin = dp(6) })
        countTv = tv("Phrase ${audioItem - base + 1} of ${chunkItems().size} in this chunk · chunk ${chunkIdx + 1} of ${chunkCount()}",
            12.5f, false, MUTED).apply { gravity = Gravity.CENTER }
        add(content, countTv!!, 6)
        if (chunkCount() > 1) {
            val chunkRow = row()
            chunkRow.addView(chip("◀ Chunk", false) { if (chunkIdx > 0) { stopAudio(); chunkIdx--
                audioItem = chunkIdx * chunkSize(); show("audio") } },
                LinearLayout.LayoutParams(0, dp(42), 1f).apply { rightMargin = dp(8) })
            chunkRow.addView(chip("Next chunk ▶", false) { if (chunkIdx < chunkCount() - 1) { stopAudio(); chunkIdx++
                audioItem = chunkIdx * chunkSize(); show("audio") } },
                LinearLayout.LayoutParams(0, dp(42), 1f))
            add(content, chunkRow, 10)
        }
        // Repeat + speed + hands-free
        val repRow = row()
        repRow.addView(tv("Repeat", 14f, true), LinearLayout.LayoutParams(dp(56), -2))
        repRow.addView(tv("Arabic before meaning", 12f, false, MUTED), LinearLayout.LayoutParams(0, -2, 1f))
        for (n in listOf(1, 2, 3)) repRow.addView(chip("${n}×", repeatCount == n) {
            repeatCount = n; store.put("repeatCount", n); save(); show("audio") },
            LinearLayout.LayoutParams(dp(48), dp(42)).apply { leftMargin = dp(6) })
        add(content, repRow, 16)
        val spdRow = row()
        spdRow.addView(tv("Speed", 14f, true), LinearLayout.LayoutParams(dp(56), -2))
        for ((label, v) in listOf("0.75× slow" to 0.75f, "1.0× normal" to 1.0f, "1.15× fast" to 1.15f))
            spdRow.addView(chip(label, audioSpeed == v) { audioSpeed = v
                store.put("audioSpeed", v.toDouble()); save(); show("audio") },
                LinearLayout.LayoutParams(0, dp(44), 1f).apply { leftMargin = dp(8) })
        add(content, spdRow, 10)
        val hf = row()
        hf.addView(tv("Hands-free auto-next", 14f, true), LinearLayout.LayoutParams(0, -2, 1f))
        hf.setPadding(0, 0, dp(6), 0)
        hf.addView(Switch(this).apply { isChecked = handsFree; contentDescription = "Hands-free auto-next"
            minimumWidth = dp(56); setOnCheckedChangeListener { _, v -> handsFree = v } },
            LinearLayout.LayoutParams(dp(60), -2))
        add(content, hf, 12)
        // Conversation Audio modes
        if (audioLesson <= -2) {
            add(content, tv("Conversation Audio mode", 14f, true), 16)
            val modes = listOf("bilingual" to "Arabic → Nepali (line by line)",
                "arabic" to "Arabic only (test yourself)", "whole" to "Whole dialogue, then Nepali")
            add(content, spinner(modes.map { it.second }, modes.indexOfFirst { it.first == convMode }.coerceAtLeast(0), "Conversation Audio mode") { pos ->
                convMode = modes[pos].first; store.put("convMode", convMode); save() }, 8)
            val sh = row()
            val shCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            shCol.addView(tv("Shadow gap", 14f, true))
            shCol.addView(tv("Pause after Arabic line to repeat aloud", 12f, false, MUTED))
            sh.addView(shCol, LinearLayout.LayoutParams(0, -2, 1f))
            sh.setPadding(0, 0, dp(6), 0)
            sh.addView(Switch(this).apply { isChecked = shadowGap; contentDescription = "Shadow gap"
                minimumWidth = dp(56)
                setOnCheckedChangeListener { _, v -> shadowGap = v; store.put("shadowGap", v); save() } },
                LinearLayout.LayoutParams(dp(60), -2))
            add(content, sh, 12)
            add(content, btn("Repeat whole conversation", SURFACE, GREEN, 48) {
                audioItem = 0; startSteps(fullSteps(0), selectionKey()) }, 12)
        }
        // Up next (rebuilt as playback advances: never shows the current phrase)
        add(content, tv("Up next", 15f, true), 18)
        upNextHolder = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL
            minimumHeight = dp(196) }
        add(content, upNextHolder!!)
        buildUpNext(upNextHolder!!)
        // Source pickers (dropdowns)
        add(content, tv("Choose class", 15f, true), 20)
        add(content, tv("Conversation Audio — two people, Arabic then Nepali line by line", 12f, true, LINK), 8)
        val scenes = roleplayScenes()
        val cats = scenes.map { it.optString("category").ifEmpty { "Outside / Street People" } }.distinct()
        if (convCat !in cats) convCat = cats.firstOrNull() ?: ""
        val catScroll = HorizontalScrollView(this); val catRow = row()
        for (cat in cats) catRow.addView(chip(cat, convCat == cat) {
            convCat = cat; val first = scenes.indexOfFirst { it.optString("category") == cat }
            if (first >= 0) { stopAudio(); audioLesson = -first - 2; audioItem = 0; chunkIdx = 0 }
            show("audio") }, LinearLayout.LayoutParams(-2, dp(42)).apply { rightMargin = dp(8) })
        catScroll.addView(catRow); add(content, catScroll, 8)
        val catScenes = scenes.withIndex().filter { it.value.optString("category") == convCat }
        add(content, spinner(catScenes.map { it.value.optString("title") },
            catScenes.indexOfFirst { it.index == -audioLesson - 2 }.coerceAtLeast(0), "Choose conversation") { pos ->
            val sceneIdx = catScenes.getOrNull(pos)?.index ?: 0
            if (audioLesson != -sceneIdx - 2) { stopAudio(); audioLesson = -sceneIdx - 2; audioItem = 0; chunkIdx = 0; show("audio") } }, 8)
        add(content, btn("Play Conversation Audio", GREEN, WHITE, 50) {
            if (audioLesson > -2) { val first = roleplayScenes().indexOfFirst { it.optString("category") == convCat }; audioLesson = -(if (first >= 0) first else 0) - 2; audioItem = 0; chunkIdx = 0 }
            toggleSteps({ fullSteps(0) }, selectionKey()); show("audio") }, 8)
        add(content, tv("Numbers", 12f, true, LINK), 14)
        add(content, spinner(NUMBER_CATS.map { "Numbers ${it.first}" }, numberCat, "Numbers class") { pos ->
            if (!(audioLesson == -1 && numberCat == pos)) { stopAudio(); audioLesson = -1; numberCat = pos
                audioItem = 0; chunkIdx = 0; show("audio") } }, 6)
        add(content, btn("Play numbers class", SURFACE, GREEN, 48) {
            if (audioLesson != -1) { audioLesson = -1; audioItem = 0; chunkIdx = 0 }
            toggleSteps({ fullSteps(0) }, selectionKey()); show("audio") }, 8)
        add(content, tv("Lessons", 12f, true, LINK), 14)
        add(content, spinner(LESSONS.mapIndexed { i, l -> "Lesson ${i + 1} · ${l.title}" },
            if (audioLesson >= 0) audioLesson else 0, "Lesson class") { pos ->
            if (audioLesson != pos) { stopAudio(); audioLesson = pos; audioItem = 0; chunkIdx = 0; show("audio") } }, 6)
        add(content, btn("Play lesson class", SURFACE, GREEN, 48) {
            if (audioLesson < 0) { audioLesson = 0; audioItem = 0; chunkIdx = 0 }
            toggleSteps({ fullSteps(0) }, selectionKey()); show("audio") }, 8)
        // Rows for current chunk, current line highlighted
        add(content, tv("${audioTitle()} · lines", 15f, true), 20)
        add(content, tv("Play on a row: Arabic → Nepali meaning → Arabic. Pause on the same row.", 12f, false, MUTED), 4)
        for ((offset, item) in chunkItems().withIndex()) {
            val i = base + offset
            val key = "item:$audioLesson:$numberCat:$i"
            val r = row(); r.setPadding(dp(10), dp(8), dp(6), dp(8))
            r.background = bg(if (i == audioItem) GREENSOFT else SURFACE, 16)
            audioRowViews[i] = r
            val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            if (item.tip.isNotEmpty()) col.addView(tv(item.tip, 11f, true, LINK))
            col.addView(tv(item.ar, 22f, true))
            col.addView(tv("${item.roman} · ${item.ne}", 13f, false, INK))
            r.addView(col, LinearLayout.LayoutParams(0, -2, 1f))
            val pitch = if (audioLesson <= -2) (if (item.tip == "You") 1.12f else 0.88f) else 1.0f
            val b = btn(playPauseLabel(key), GREEN, WHITE, 44) {
                audioItem = i; toggleSteps({ itemSteps(item, i, pitch) }, key) }
            rowPlayBtns[key] = b
            r.addView(b, LinearLayout.LayoutParams(dp(104), dp(46)))
            add(content, r, 8)
        }
    }

    fun loadVocab(): List<JSONObject> {
        cachedVocab?.let { return it }
        val out = try {
            val text = assets.open("vocab.json").bufferedReader().readText()
            val arr = JSONObject(text).optJSONArray("words") ?: JSONArray()
            (0 until arr.length()).map { arr.getJSONObject(it) }
        } catch (e: Exception) { emptyList() }
        cachedVocab = out; return out
    }
    fun vocabScreen() {
        val words = loadVocab()
        screenHeader("Words", "${fmt(words.size)} words · Arabic + Roman + Nepali + English", "book", large = true)
        val search = EditText(this).apply {
            hint = "Type to search English, Nepali, Arabic or Roman…"; setText(vocabQuery)
            textSize = 14f; background = bg(SURFACE, 999, BORDER); setPadding(dp(18), dp(12), dp(18), dp(12))
            setSingleLine(true); imeOptions = android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH
            inputType = android.text.InputType.TYPE_CLASS_TEXT }
        focusScroll(search); add(content, search, 14)
        val savedRow = row(); savedRow.background = bg(SURFACE, 999, BORDER)
        savedRow.setPadding(dp(16), dp(6), dp(16), dp(6))
        savedRow.addView(icon3("heart", 30, "Saved words"))
        savedRow.addView(tv("Saved words · ${favSet().size}", 14f, true, LINK).apply {
            setPadding(dp(8), 0, 0, 0) }, LinearLayout.LayoutParams(0, -2, 1f))
        savedRow.addView(tv("›", 20f, true, MUTED))
        savedRow.setOnClickListener { show("saved") }
        add(content, savedRow, 10)
        val cats = listOf("All") + words.map { it.optString("category") }.distinct()
        add(content, tv("Category", 12f, true, MUTED), 14)
        add(content, spinner(cats, cats.indexOf(vocabCat).coerceAtLeast(0), "Category") { pos ->
            if (cats[pos] != vocabCat) { vocabCat = cats[pos]; vocabLimit = 30; show("vocab") } }, 6)
        val holder = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        add(content, holder)
        buildVocabResults(holder)
        // Live search: results update as you type, keyboard/focus stay put.
        var pending: Runnable? = null
        search.addTextChangedListener(object : android.text.TextWatcher {
            override fun afterTextChanged(t: android.text.Editable?) {
                pending?.let { handler.removeCallbacks(it) }
                val r = Runnable { vocabQuery = t?.toString()?.trim() ?: ""; vocabLimit = 30
                    if (screen == "vocab") buildVocabResults(holder) }
                pending = r; handler.postDelayed(r, 300)
            }
            override fun beforeTextChanged(t: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(t: CharSequence?, a: Int, b: Int, c: Int) {}
        })
        if (vocabQuery.isNotEmpty()) search.setSelection(search.text.length)
    }
    fun buildVocabResults(holder: LinearLayout) {
        // Build detached, swap in one step: no half-rendered list while typing.
        val built = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        buildVocabInto(built)
        holder.removeAllViews(); holder.addView(built)
    }
    fun buildVocabInto(holder: LinearLayout) {
        val words = loadVocab(); val q = vocabQuery.lowercase()
        var filtered = words.filter { w ->
            (vocabCat == "All" || w.optString("category") == vocabCat) &&
            (q.isEmpty() || listOf("en", "ne", "ar", "roman").any { w.optString(it).lowercase().contains(q) }) }
        if (vocabCat == "All" && q.isEmpty()) {
            // Mixed order: round-robin across categories, not Numbers first.
            val byCat = filtered.groupBy { it.optString("category") }.values.map { it.toMutableList() }
            val mixed = mutableListOf<JSONObject>(); var added = true
            while (added) { added = false
                for (g in byCat) if (g.isNotEmpty()) { mixed.add(g.removeAt(0)); added = true } }
            filtered = mixed
        }
        holder.addView(tv("${plural(filtered.size, "word", "words")} shown" +
            if (vocabCat == "All" && q.isEmpty()) " · mixed categories" else "",
            12.5f, true, GREEN), lp(14))
        if (filtered.isEmpty()) holder.addView(emptyState("book", "No word found",
            "Try another search, or clear it to see all words.", "Clear search") {
            vocabQuery = ""; vocabCat = "All"; show("vocab") }, lp(14))
        val reviewLabels = reviewDueByArabic()
        for (w in filtered.take(vocabLimit)) {
            val c = card(SURFACE, 18, 10); val r = row()
            r.addView(tv(w.optString("ar").take(1), 22f, true, LINK).apply {
                gravity = Gravity.CENTER; background = bg(SANDSOFT, 16) },
                LinearLayout.LayoutParams(dp(40), dp(40)).apply { rightMargin = dp(8) })
            val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_VERTICAL }
            col.addView(tv(w.optString("ar"), 22f, true).apply {
                maxLines = 2; ellipsize = android.text.TextUtils.TruncateAt.END })
            col.addView(tv("${w.optString("roman")} · ${w.optString("en")} · ${w.optString("ne")}", 13f, false, INK).apply {
                maxLines = 2; ellipsize = android.text.TextUtils.TruncateAt.END })
            if (vocabCat == "All") col.addView(tv(w.optString("category"), 11f, true, LINK))
            reviewLabels[w.optString("ar")]?.let { col.addView(tv(it, 11f, true, SANDINK)) }
            r.addView(col, LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = dp(8) })
            val vKey = "vocab:" + w.optString("ar")
            val vBtn = btn(playPauseLabel(vKey), GREEN, WHITE, 44) {
                togglePhraseRow(Phrase(w.optString("ar"), w.optString("roman"),
                    "${w.optString("ne")} · ${w.optString("en")}"), vKey) }
            rowPlayBtns[vKey] = vBtn
            r.addView(vBtn, LinearLayout.LayoutParams(dp(96), dp(44)).apply { rightMargin = dp(4) })
            r.addView(favHeart("vocab:" + w.optString("ar")), LinearLayout.LayoutParams(dp(38), dp(42)))
            c.addView(r); holder.addView(c, lp(8))
        }
        if (filtered.size > vocabLimit) {
            holder.addView(tv("Showing ${minOf(vocabLimit, filtered.size)} of ${fmt(filtered.size)}.", 12f, false, MUTED)
                .tabular(), lp(12))
            holder.addView(btn("Show more words", SURFACE, GREEN, 48) {
                vocabLimit += 30; buildVocabResults(holder.parent as LinearLayout) }, lp(8)) }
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
    fun isOnline(): Boolean = try {
        val cm = getSystemService(android.net.ConnectivityManager::class.java)
        val net = cm?.activeNetwork
        val caps = if (net == null) null else cm.getNetworkCapabilities(net)
        caps != null && caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
    } catch (e: Exception) { true }
    fun plainAiError(code: Int, body: String): String = when {
        code == 401 || code == 403 -> "Your API key was not accepted. Check the key in Conversation AI settings."
        code == 404 -> "That model was not found for your key. Load models and pick another."
        code == 429 -> "Too many requests right now. Wait a minute and try again."
        code in 500..599 -> "The AI company server has a problem. Try again in a few minutes."
        else -> "The AI company refused the request (code $code). Check key and model in settings." }
    fun aiComplete(userText: String, systemOverride: String? = null,
                   history: List<Pair<Boolean, String>>? = null,
                   onResult: (Boolean, String) -> Unit) {
        val provider = PROVIDERS[aiProviderIdx]; val key = aiKey()
        if (key.isEmpty()) { onResult(false, "No API key saved. Open Conversation AI settings and add your own key."); return }
        if (aiModel.isEmpty()) { onResult(false, "No model selected. Load models in settings."); return }
        if (!isOnline()) { onResult(false, "You are offline. Connect to internet, then try again."); return }
        Thread {
            try {
                val system = systemOverride ?: ("You are a kind Arabic teacher for a complete Nepali beginner living in the UAE. " +
                    "Conversation continues line by line: the user gives ONE line in Nepali or English (sometimes Roman Nepali or Arabic). " +
                    "Reply with the SAME meaning first, then continue the conversation naturally with one short next line or question, " +
                    "so the user can answer the next line. Use this exact format:\n" +
                    "Arabic: <user's line in simple Gulf-friendly Arabic>\nRoman: <pronunciation>\nNepali: <same meaning in Nepali Devanagari>\n" +
                    "Next Arabic: <one short next conversation line or question in Arabic>\nNext Roman: <pronunciation>\nNext Nepali: <Nepali meaning>\n" +
                    "Keep every line short and beginner-simple. Remember earlier lines in this conversation.")
                val (code, text) = if (provider.name == "Anthropic") {
                    val hist = JSONArray()
                    for ((mine, msg) in (history ?: aiChat).takeLast(12)) if (msg != "Thinking…")
                        hist.put(JSONObject().put("role", if (mine) "user" else "assistant").put("content", msg))
                    if (hist.length() == 0 || hist.optJSONObject(hist.length() - 1)?.optString("content") != userText)
                        hist.put(JSONObject().put("role", "user").put("content", userText))
                    val body = JSONObject().put("model", aiModel).put("max_tokens", 400).put("system", system)
                        .put("messages", hist).toString()
                    httpJson(provider.base + "/messages", "POST", body, aiHeaders(provider, key))
                } else {
                    val msgs = JSONArray().put(JSONObject().put("role", "system").put("content", system))
                    for ((mine, msg) in (history ?: aiChat).takeLast(12)) if (msg != "Thinking…")
                        msgs.put(JSONObject().put("role", if (mine) "user" else "assistant").put("content", msg))
                    if (msgs.optJSONObject(msgs.length() - 1)?.optString("content") != userText)
                        msgs.put(JSONObject().put("role", "user").put("content", userText))
                    val body = JSONObject().put("model", aiModel).put("messages", msgs).put("max_tokens", 400).toString()
                    httpJson(provider.base + "/chat/completions", "POST", body, aiHeaders(provider, key))
                }
                if (code !in 200..299) { runOnUiThread { onResult(false, plainAiError(code, text)) }; return@Thread }
                val reply = if (provider.name == "Anthropic") {
                    val arr = JSONObject(text).optJSONArray("content") ?: JSONArray()
                    (0 until arr.length()).joinToString("") { arr.getJSONObject(it).optString("text") }
                } else JSONObject(text).optJSONArray("choices")?.optJSONObject(0)
                    ?.optJSONObject("message")?.optString("content") ?: ""
                runOnUiThread { onResult(reply.isNotBlank(), if (reply.isBlank()) "Empty reply from model." else reply.trim()) }
            } catch (e: Exception) { runOnUiThread { onResult(false,
                if (e is java.net.UnknownHostException || e is java.net.ConnectException)
                    "No internet connection. Check Wi-Fi or mobile data, then try again."
                else if (e is java.net.SocketTimeoutException)
                    "The AI took too long to answer. Try again."
                else "Could not reach the AI company. Try again in a moment.") } }
        }.start()
    }
    // Bottom-sheet picker (Phase 4B) replacing every system Spinner.
    // Callback guard: onPick fires only for a real change, after the sheet
    // is dismissed — the old spinner initial-callback rebuild loop (v0.5.1
    // hang) cannot recur because opening/selecting never rebuilds by itself.
    fun spinner(items: List<String>, selected: Int, title: String = "Choose",
                onPick: (Int) -> Unit): View {
        val sel = selected.coerceIn(0, maxOf(0, items.size - 1))
        val field = row().apply { background = bg(SURFACE, 16, BORDER)
            setPadding(dp(16), dp(6), dp(16), dp(6)); minimumHeight = dp(54)
            contentDescription = "$title: ${items.getOrNull(sel) ?: ""}"
            pressable(this); setOnClickListener { openSheet(title, items, sel, onPick) } }
        field.addView(tv(items.getOrNull(sel) ?: "", 15f, true),
            LinearLayout.LayoutParams(0, -2, 1f))
        field.addView(tv("⌄", 20f, true, LINK))
        return field
    }
    fun openSheet(title: String, items: List<String>, selected: Int, onPick: (Int) -> Unit) {
        if (sheetOverlay != null || items.isEmpty()) return
        val overlay = FrameLayout(this)
        val scrim = View(this).apply { setBackgroundColor(Color.argb(115, 0, 0, 0)); alpha = 0f
            setOnClickListener { dismissSheet() } }
        overlay.addView(scrim, FrameLayout.LayoutParams(-1, -1))
        val panel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply { shape = GradientDrawable.RECTANGLE
                setColor(SURFACE); cornerRadii = floatArrayOf(dp(24).toFloat(), dp(24).toFloat(),
                    dp(24).toFloat(), dp(24).toFloat(), 0f, 0f, 0f, 0f) }
            setPadding(dp(20), dp(10), dp(20), dp(24)); elevation = dp(12).toFloat() }
        val handle = View(this).apply { background = bg(BORDER, 999) }
        panel.addView(handle, LinearLayout.LayoutParams(dp(44), dp(5)).apply {
            gravity = Gravity.CENTER_HORIZONTAL; bottomMargin = dp(12) })
        panel.addView(tv(title, 17f, true))
        val opts = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        for ((i, item) in items.withIndex()) {
            val r = row().apply { setPadding(dp(14), dp(12), dp(14), dp(12))
                minimumHeight = dp(52)
                if (i == selected) background = bg(GREENSOFT, 14)
                pressable(this)
                setOnClickListener {
                    val changed = i != selected
                    dismissSheet { if (changed) handler.post { onPick(i) } } } }
            r.addView(tv(item, 15f, i == selected, if (i == selected) GREEN else INK),
                LinearLayout.LayoutParams(0, -2, 1f))
            if (i == selected) r.addView(tv("✓", 16f, true, LINK))
            opts.addView(r, lp(4))
        }
        val optScroll = ScrollView(this).apply { addView(opts)
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) } }
        panel.addView(optScroll)
        overlay.addView(panel, FrameLayout.LayoutParams(-1, -2).apply {
            gravity = Gravity.BOTTOM; topMargin = dp(120) })
        sheetOverlay = overlay; sheetPanel = panel; sheetScrim = scrim; sheetDismissing = false
        root.addView(overlay, FrameLayout.LayoutParams(-1, -1))
        panel.post {
            val h = panel.height.toFloat()
            if (reducedMotion()) { scrim.alpha = 1f }
            else { panel.translationY = h
                panel.animate().translationY(0f).setDuration(420).setInterpolator(Motion.IOS).start()
                scrim.animate().alpha(1f).setDuration(300).setInterpolator(Motion.EASE_OUT).start() }
            // Cap options height so long lists scroll inside the sheet.
            val maxH = (resources.displayMetrics.heightPixels * 0.55f).toInt()
            if (optScroll.height > maxH) optScroll.layoutParams =
                LinearLayout.LayoutParams(-1, maxH).apply { topMargin = dp(10) }
        }
        // Drag-to-dismiss on handle/title zone: 1:1 tracking down,
        // rubber-band up, velocity-or-distance release decision.
        var downY = 0f; var tracker: VelocityTracker? = null; var dragging = false
        panel.setOnTouchListener { v, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    if (e.y > dp(72)) return@setOnTouchListener false
                    downY = e.rawY; dragging = true
                    tracker = VelocityTracker.obtain().also { it.addMovement(e) }; true }
                MotionEvent.ACTION_MOVE -> {
                    if (!dragging) return@setOnTouchListener false
                    tracker?.addMovement(e)
                    val dy = e.rawY - downY
                    v.translationY = if (dy >= 0) dy else dy * 0.25f // rubber-band top
                    val prog = (v.translationY / maxOf(1f, v.height.toFloat())).coerceIn(0f, 1f)
                    scrim.alpha = 1f - prog; true }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (!dragging) return@setOnTouchListener false
                    dragging = false
                    tracker?.computeCurrentVelocity(1000)
                    val vy = tracker?.yVelocity ?: 0f; tracker?.recycle(); tracker = null
                    if (v.translationY > dp(90) || vy > dp(800)) dismissSheet()
                    else { v.animate().translationY(0f).setDuration(320)
                            .setInterpolator(Motion.IOS).start()
                        scrim.animate().alpha(1f).setDuration(200)
                            .setInterpolator(Motion.EASE_OUT).start() }
                    true }
                else -> false } }
    }
    fun dismissSheet(after: () -> Unit = {}) {
        val overlay = sheetOverlay ?: run { after(); return }
        if (sheetDismissing) return; sheetDismissing = true
        val panel = sheetPanel; val scrim = sheetScrim
        fun finish() { root.removeView(overlay)
            if (sheetOverlay === overlay) { sheetOverlay = null; sheetPanel = null; sheetScrim = null }
            sheetDismissing = false; after() }
        if (reducedMotion() || panel == null) finish()
        else { panel.animate().translationY(panel.height.toFloat()).setDuration(300)
                .setInterpolator(Motion.IOS).withEndAction { finish() }.start()
            scrim?.animate()?.alpha(0f)?.setDuration(220)
                ?.setInterpolator(Motion.EASE_OUT)?.start() }
    }
    fun aiSettingsScreen() {
        aiLoadSaved()
        screenHeader("Conversation AI settings", "Your own API key, stored encrypted on this phone", "gear", back = true)
        add(content, tv("Your API key is stored encrypted on this phone only. It is never sent to us or GitHub, only to the company you choose.", 12f, false, MUTED), 6)
        val card = card(WHITE, 20, 16)
        card.addView(tv("AI company", 13f, true))
        card.addView(spinner(PROVIDERS.map { it.name }, aiProviderIdx, "AI company") { pos ->
            if (pos != aiProviderIdx) { aiProviderIdx = pos; aiModels = PROVIDERS[pos].curated
                aiModel = aiModels.firstOrNull() ?: ""
                aiPrefs().edit().putInt("provider", pos).putString("model", aiModel).apply() } }, lp(8))
        card.addView(tv("Your API key", 13f, true), lp(14))
        val keyInput = EditText(this).apply { hint = if (aiKey().isEmpty()) "Paste your API key" else "Key saved •••••••• (paste to replace)"
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
            textSize = 14f; background = bg(BORDER, 14); setPadding(dp(14), dp(12), dp(14), dp(12))
            setSingleLine(true)
            imeOptions = android.view.inputmethod.EditorInfo.IME_ACTION_DONE }
        focusScroll(keyInput); card.addView(keyInput, lp(8))
        card.addView(btn("Save key encrypted on device", GREEN, WHITE, 46) {
            val k = keyInput.text.toString().trim()
            if (k.isEmpty()) { toast("Paste a key first"); return@btn }
            aiPrefs().edit().putString("key_enc", encryptKey(k)).putInt("provider", aiProviderIdx).apply()
            aiStatus = "Key saved encrypted. Now load models."; show("aisettings") }, lp(10))
        card.addView(btn("Load top 10 models", TEAL, WHITE, 46) { loadModels() }, lp(8))
        card.addView(tv("Model", 13f, true), lp(14))
        card.addView(spinner(aiModels, aiModels.indexOf(aiModel).coerceAtLeast(0), "Model") { pos ->
            aiModel = aiModels.getOrNull(pos) ?: ""; aiPrefs().edit().putString("model", aiModel).apply() }, lp(8))
        card.addView(btn("Test model", INK, WHITE, 46) {
            aiStatus = "Testing $aiModel…"; show("aisettings")
            aiComplete("Say hello in Arabic for a Nepali beginner.") { ok, msg ->
                aiStatus = if (ok) "✅ Model works: ${msg.take(160)}" else "❌ $msg"; show("aisettings") } }, lp(10))
        if (aiStatus.isNotEmpty()) card.addView(tv(aiStatus, 13f, false, GREENDARK), lp(12))
        add(content, card, 14)
        add(content, btn("Open Conversation AI", GREEN, WHITE) { show("ai") }, 12)
    }
    // ---------- Talk: voice-first scenario roleplay ----------
    data class TalkScenario(val id: String, val title: String, val role: String, val icon: String,
        val goal: String, val tasks: List<String>,
        val openAr: String, val openRoman: String, val openNe: String,
        val chips: List<Triple<String, String, String>>)
    val TALK_SCENARIOS = listOf(
        TalkScenario("boss", "Boss at work", "AI is your boss (mudir)", "chat",
            "Greet, say you are ready, ask about overtime",
            listOf("Greet the boss", "Say you are ready / finished work", "Ask about overtime or leave"),
            "صباح الخير، هل أنت جاهز للعمل؟", "Sabah al-khayr, hal anta jahiz lil-amal?",
            "शुभ बिहान, कामका लागि तयार हुनुहुन्छ?",
            listOf(Triple("صباح الخير، أنا جاهز", "Sabah al-khayr, ana jahiz", "शुभ बिहान, म तयार छु"),
                Triple("انتهيت من العمل", "Intahaytu min al-amal", "मैले काम सकेँ"),
                Triple("هل يوجد عمل إضافي؟", "Hal yujad amal idafi?", "ओभरटाइम काम छ?"))),
        TalkScenario("salesman", "Salesman & customer", "You are the salesman, AI is customer", "coin",
            "Greet customer, tell price, offer discount",
            listOf("Greet the customer", "Tell the price", "Offer a discount / close the sale"),
            "مرحبا، كم سعر هذا؟", "Marhaba, kam si'r hadha?", "नमस्ते, यसको मूल्य कति हो?",
            listOf(Triple("أهلا وسهلا، تفضل", "Ahlan wa sahlan, tafaddal", "स्वागत छ, आउनुहोस्"),
                Triple("السعر خمسون درهما", "As-si'r khamsun dirhaman", "मूल्य पचास दिराम हो"),
                Triple("يوجد خصم اليوم", "Yujad khasm al-yawm", "आज छुट छ"))),
        TalkScenario("shop", "At the shop", "AI is the shopkeeper", "coin",
            "Ask price, say it is expensive, pay",
            listOf("Ask the price", "Say it is expensive / ask discount", "Pay and say thank you"),
            "أهلا بك، ماذا تريد؟", "Ahlan bik, madha turid?", "स्वागत छ, के चाहियो?",
            listOf(Triple("كم السعر؟", "Kam as-si'r?", "मूल्य कति हो?"),
                Triple("غالي جدا، هل يوجد خصم؟", "Ghali jiddan, hal yujad khasm?", "धेरै महँगो, छुट छ?"),
                Triple("شكرا، هذا كل شيء", "Shukran, hadha kullu shay'", "धन्यवाद, यति नै हो"))),
        TalkScenario("hospital", "Hospital / clinic", "AI is the doctor / reception", "heart",
            "Say you are sick, where it hurts, ask medicine",
            listOf("Say you are sick", "Say where it hurts", "Ask about medicine"),
            "مرحبا، ما المشكلة؟", "Marhaba, ma al-mushkila?", "नमस्ते, के समस्या छ?",
            listOf(Triple("أنا مريض", "Ana marid", "म बिरामी छु"),
                Triple("عندي ألم هنا", "Indi alam huna", "मलाई यहाँ दुख्छ"),
                Triple("متى آخذ الدواء؟", "Mata aakhudh ad-dawaa'?", "औषधि कहिले खाने?"))),
        TalkScenario("taxi", "Taxi / street", "AI is the taxi driver", "calendar",
            "Say where to go, ask fare, say stop here",
            listOf("Say where you want to go", "Ask the fare", "Say stop here"),
            "إلى أين تريد؟", "Ila ayn turid?", "कहाँ जान चाहनुहुन्छ?",
            listOf(Triple("إلى السوق من فضلك", "Ila as-suq min fadlak", "बजारतिर कृपया"),
                Triple("كم الأجرة؟", "Kam al-ujra?", "भाडा कति हो?"),
                Triple("قف هنا من فضلك", "Qif huna min fadlak", "यहाँ रोक्नुहोस् कृपया"))),
        TalkScenario("salary", "Salary / leave", "AI is your boss / HR", "chat",
            "Ask when salary comes, ask leave politely",
            listOf("Greet politely", "Ask when salary comes", "Ask for leave / a rest day"),
            "تفضل، كيف أقدر أساعدك؟", "Tafaddal, kayf aqdir asa'iduk?", "आउनुहोस्, कसरी मद्दत गरूँ?",
            listOf(Triple("متى ينزل الراتب؟", "Mata yanzil ar-ratib?", "तलब कहिले आउँछ?"),
                Triple("أحتاج إجازة", "Ahtaju ijaza", "मलाई बिदा चाहियो"),
                Triple("شكرا جزيلا", "Shukran jazeelan", "धेरै धन्यवाद"))))
    var talkScenarioIdx = -1; var talkState = "ready"
    var talkShowMeaning = true; var talkEnded = false
    val talkTurns = mutableListOf<Triple<Boolean, String, String>>() // mine, arabic, roman+ne
    val talkHistory = mutableListOf<Pair<Boolean, String>>()
    val talkTasksDone = mutableSetOf<Int>()
    val talkMistakes = mutableListOf<String>()
    val talkNewWords = mutableListOf<Triple<String, String, String>>()
    var talkHints = listOf<Triple<String, String, String>>()
    fun talkSystem(sc: TalkScenario): String =
        "You are roleplaying in a Gulf Arabic speaking practice for a complete Nepali beginner in the UAE. " +
        "Scenario: ${sc.title}. ${sc.role}. Goal: ${sc.goal}. Tasks: " +
        sc.tasks.mapIndexed { i, t -> "${i + 1}. $t" }.joinToString("; ") + ". " +
        "The user speaks Arabic (sometimes Nepali/English when stuck). Stay in character. Reply in simple Gulf-friendly Arabic, " +
        "one or two short lines, then ask one short question so the user speaks next. Correct gently inside your reply: " +
        "first repeat the user's line in correct Arabic if it had a mistake, kindly, then continue. " +
        "Use this exact format:\n" +
        "Correction: <user's line corrected in Arabic + Roman, or - if it was fine>\n" +
        "Arabic: <your reply in Arabic>\nRoman: <pronunciation>\nNepali: <Nepali meaning of your reply>\n" +
        "Task: <number of task the user just completed, or ->\n" +
        "New word: <one useful new Arabic word | roman | Nepali meaning, or ->"
    fun startTalk(idx: Int) {
        talkScenarioIdx = idx; talkEnded = false; talkState = "ready"; talkHints = emptyList()
        talkTurns.clear(); talkHistory.clear(); talkTasksDone.clear()
        talkMistakes.clear(); talkNewWords.clear()
        val sc = TALK_SCENARIOS[idx]
        talkTurns.add(Triple(false, sc.openAr, "${sc.openRoman} · ${sc.openNe}"))
        talkHistory.add(false to "Arabic: ${sc.openAr}\nRoman: ${sc.openRoman}\nNepali: ${sc.openNe}")
        show("ai"); speakArabic(sc.openAr)
    }
    fun sendTalkLine(text: String, displayAr: String = text, displaySub: String = "") {
        if (talkState == "thinking") return // duplicate-submit guard
        val sc = TALK_SCENARIOS.getOrNull(talkScenarioIdx) ?: return
        if (aiKey().isEmpty()) { toast("Add your own API key first (gear icon). No fake replies.")
            show("aisettings"); return }
        talkTurns.add(Triple(true, displayAr, displaySub))
        talkHistory.add(true to text); talkState = "thinking"; talkHints = emptyList()
        talkScrollBottom = true; show("ai")
        aiComplete(text, talkSystem(sc), talkHistory) { ok, msg ->
            talkState = "ready"
            if (!ok) { talkTurns.add(Triple(false, "…", msg)); talkScrollBottom = true; show("ai"); return@aiComplete }
            fun field(name: String): String = msg.lineSequence()
                .firstOrNull { it.startsWith("$name:") }?.removePrefix("$name:")?.trim() ?: ""
            val correction = field("Correction"); val ar = field("Arabic")
            val roman = field("Roman"); val ne = field("Nepali")
            val taskNum = field("Task").filter { it.isDigit() }.toIntOrNull()
            if (taskNum != null && taskNum in 1..sc.tasks.size) talkTasksDone.add(taskNum - 1)
            if (correction.isNotEmpty() && correction != "-") talkMistakes.add(correction)
            val nw = field("New word")
            if (nw.isNotEmpty() && nw != "-") {
                val parts = nw.split("|").map { it.trim() }
                if (parts.size >= 3 && talkNewWords.none { it.first == parts[0] })
                    talkNewWords.add(Triple(parts[0], parts[1], parts[2]))
            }
            talkHistory.add(false to msg)
            talkTurns.add(Triple(false, ar.ifEmpty { msg },
                listOf(roman, ne).filter { it.isNotEmpty() }.joinToString(" · ") +
                    if (correction.isNotEmpty() && correction != "-") "\nCorrection: $correction" else ""))
            talkState = "speaking"; talkScrollBottom = true; show("ai")
            if (ar.isNotEmpty()) speakArabic(ar)
            handler.postDelayed({ if (screen == "ai" && talkState == "speaking") {
                talkState = "ready"; show("ai") } }, 3500)
        }
    }
    fun endTalk() {
        val sc = TALK_SCENARIOS.getOrNull(talkScenarioIdx) ?: return
        talkEnded = true; talkState = "ready"; addGoal(2)
        // New words into smart review (due tomorrow, then 3/7/14/30/60 days)
        val arr = store.optJSONArray("talkWords") ?: JSONArray()
        for ((ar, roman, ne) in talkNewWords) {
            var exists = false
            for (i in 0 until arr.length()) if (arr.optJSONObject(i)?.optString("ar") == ar) exists = true
            if (!exists) arr.put(JSONObject().put("ar", ar).put("roman", roman).put("ne", ne))
            val r = reviewObj()
            if (!r.has("talk:$ar")) r.put("talk:$ar", JSONObject()
                .put("due", epochDay() + 1).put("stage", 0).put("wrong", 0))
        }
        store.put("talkWords", arr)
        val sessions = store.optJSONArray("talkSessions") ?: JSONArray()
        sessions.put(JSONObject().put("date", todayKey()).put("scenario", sc.title)
            .put("turns", talkTurns.count { it.first })
            .put("tasks", "${talkTasksDone.size}/${sc.tasks.size}"))
        while (sessions.length() > 10) sessions.remove(0)
        store.put("talkSessions", sessions); save(); show("ai")
    }
    fun aiChatScreen() {
        aiLoadSaved()
        val sc = TALK_SCENARIOS.getOrNull(talkScenarioIdx)
        screenHeader("Talk · Conversation AI", "Voice-first roleplay · Arabic speaking practice",
            "gear", iconClick = { show("aisettings") })
        if (sc == null) {
            if (aiKey().isEmpty()) {
                val c = card(SANDSOFT, 20, 16)
                c.addView(tv("Your own API key needed", 15f, true))
                c.addView(tv("Talk uses your own AI key (OpenAI, Gemini, Anthropic and more), stored encrypted on this phone. No key = no AI replies, we never fake them. Scenarios below show what you will practise.",
                    13f, false, MUTED), lp(6))
                c.addView(btn("Add API key", GREEN, WHITE, 48) { show("aisettings") }, lp(10))
                add(content, c, 16)
            } else {
                add(content, infoBubble("Pick a real-life scenario. The AI speaks Arabic first, you answer by voice. Hint gives you 3 reply choices when stuck."), 16)
            }
            add(content, tv("Scenarios", 16f, true), 18)
            var srow = row(); var scount = 0
            for ((i, s2) in TALK_SCENARIOS.withIndex()) {
                if (scount == 2) { add(content, srow, 12); srow = row(); scount = 0 }
                val c = card(SURFACE, 22, 14); c.minimumHeight = dp(168)
                c.addView(icon3(s2.icon, 52, s2.title))
                c.addView(tv(s2.title, 15f, true), lp(8))
                c.addView(tv(s2.role, 11.5f, false, MUTED), lp(2))
                c.addView(tv(s2.goal, 11.5f, false, INK), lp(4))
                c.addView(btn("Start talking", GREEN, WHITE, 42) { startTalk(i) }, lp(8))
                c.setOnClickListener { startTalk(i) }
                srow.addView(c, LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = dp(10) }); scount++
            }
            add(content, srow, 12)
            val sessions = store.optJSONArray("talkSessions") ?: JSONArray()
            if (sessions.length() > 0) {
                add(content, tv("Recent sessions", 16f, true), 20)
                for (i in sessions.length() - 1 downTo 0) {
                    val o = sessions.optJSONObject(i) ?: continue
                    val c = card(SURFACE, 16, 12); val r = row()
                    r.addView(tv(o.optString("scenario"), 14f, true), LinearLayout.LayoutParams(0, -2, 1f))
                    r.addView(tv("${o.optString("date")} · ${o.optInt("turns")} lines · tasks ${o.optString("tasks")}",
                        12f, false, MUTED))
                    c.addView(r); add(content, c, 8)
                }
            }
            return
        }
        // Active session
        val head = row()
        head.addView(tv(sc.title, 17f, true), LinearLayout.LayoutParams(0, -2, 1f))
        head.addView(chip(if (talkShowMeaning) "Meaning: on" else "Meaning: off", talkShowMeaning) {
            talkShowMeaning = !talkShowMeaning; show("ai") })
        add(content, head, 14)
        val goalCard = card(SANDSOFT, 18, 12)
        goalCard.addView(tv("Goal: ${sc.goal}", 13f, true))
        for ((i, t) in sc.tasks.withIndex())
            goalCard.addView(tv("${if (talkTasksDone.contains(i)) "✓" else "○"}  ${i + 1}. $t", 12.5f,
                talkTasksDone.contains(i), if (talkTasksDone.contains(i)) GREEN else INK), lp(4))
        add(content, goalCard, 10)
        for ((mine, ar, sub) in talkTurns) {
            val c = card(if (mine) GREENSOFT else SURFACE, 18, 12)
            c.addView(tv(if (mine) "You" else sc.role.substringBefore("(").trim(), 11f, true, GREENDARK))
            c.addView(tv(ar, 24f, true, if (mine) INK else GREEN).apply {
                maxLines = 6; ellipsize = android.text.TextUtils.TruncateAt.END
                contentDescription = "Message. Tap to expand or collapse."
                setOnClickListener { maxLines = if (maxLines == 6) Int.MAX_VALUE else 6 } }, lp(4))
            if (talkShowMeaning && sub.isNotEmpty()) c.addView(tv(sub, 13f, false, INK), lp(4))
            if (!mine) {
                val actions = row()
                actions.addView(playTextBtn("single:" + md5Hex(ar), "Repeat", GREEN, WHITE, 42) {
                    toggleSingle(ar, "single:" + md5Hex(ar)) },
                    LinearLayout.LayoutParams(0, dp(42), 1f).apply { rightMargin = dp(8) })
                actions.addView(playTextBtn("slow:" + md5Hex(ar), "Slow", SURFACE, GREEN, 42) { speakSlow(ar) },
                    LinearLayout.LayoutParams(0, dp(42), 1f).apply { rightMargin = dp(8) })
                actions.addView(favHeart("ai:" + ar), LinearLayout.LayoutParams(dp(46), dp(42)))
                c.addView(actions, lp(8))
            }
            add(content, c, 10)
        }
        if (talkEnded) {
            val c = card(GREENSOFT, 22, 16)
            c.addView(tv("Session report", 17f, true, LINK))
            c.addView(tv("Tasks done: ${talkTasksDone.size} of ${sc.tasks.size} · You spoke ${talkTurns.count { it.first }} lines",
                13.5f, true), lp(6))
            if (talkMistakes.isNotEmpty()) {
                c.addView(tv("Corrections to remember:", 13f, true), lp(10))
                for (m in talkMistakes.distinct().take(5)) c.addView(tv("• $m", 13f, false, INK), lp(4))
            }
            if (talkNewWords.isNotEmpty()) {
                c.addView(tv("New words added to Smart review:", 13f, true), lp(10))
                for ((ar, roman, ne) in talkNewWords)
                    c.addView(tv("• $ar · $roman · $ne", 13f, false, INK), lp(4))
            }
            add(content, c, 16)
            add(content, btn("Talk again", GREEN, WHITE, 52) { startTalk(talkScenarioIdx) }, 12)
            add(content, btn("All scenarios", SURFACE, GREEN, 50) {
                talkScenarioIdx = -1; talkEnded = false; show("ai") }, 10)
            return
        }
        // State + big mic
        val stateText = when (talkState) { "listening" -> "Listening… speak Arabic now"
            "thinking" -> "AI is thinking…"; "speaking" -> "AI is speaking… listen"
            else -> "Tap the mic and answer in Arabic" }
        add(content, tv(stateText, 13f, true, LINK).apply { gravity = Gravity.CENTER }, 16)
        val micWrap = row().apply { gravity = Gravity.CENTER }
        val mic = icon3("mic", 104, "Speak Arabic").apply {
            alpha = if (talkState == "thinking") 0.45f else 1f
            background = bg(if (talkState == "listening") SANDSOFT else GREENSOFT, 999)
            setOnClickListener { if (talkState != "thinking") startTalkVoice() } }
        micWrap.addView(mic); add(content, micWrap, 8)
        if (talkState == "listening") mic.post { pulseWhile(mic) { talkState == "listening" } }
        // Hint + suggested replies
        val hintRow = row()
        hintRow.addView(btn("Hint: 3 replies", SAND, INK, 48, enabled = talkState != "thinking") { requestTalkHint() },
            LinearLayout.LayoutParams(0, dp(48), 1f).apply { rightMargin = dp(8) })
        hintRow.addView(btn("End session", SURFACE, CLAY, 48) { endTalk() },
            LinearLayout.LayoutParams(0, dp(48), 1f))
        add(content, hintRow, 14)
        val choices = if (talkHints.isNotEmpty()) talkHints else sc.chips
        add(content, tv(if (talkHints.isNotEmpty()) "Hint replies — tap one to say it:"
            else "Suggested replies — tap one to say it:", 12.5f, true, MUTED), 14)
        for ((ar, roman, ne) in choices) {
            val b = btn("$ar · $roman", SURFACE, INK, 52, enabled = talkState != "thinking") {
                sendTalkLine(ar, ar, "$roman · $ne") }
            b.gravity = Gravity.CENTER_VERTICAL or Gravity.START; b.setPadding(dp(16), 0, dp(16), 0)
            add(content, b, 8)
        }
        // Type fallback
        val input = EditText(this).apply { hint = "Or type Arabic / Nepali / English…"; textSize = 14f
            background = bg(SURFACE, 18, BORDER); setPadding(dp(16), dp(12), dp(16), dp(12))
            setSingleLine(true)
            imeOptions = android.view.inputmethod.EditorInfo.IME_ACTION_SEND
            setOnEditorActionListener { _, actionId, _ ->
                if (actionId == android.view.inputmethod.EditorInfo.IME_ACTION_SEND) {
                    val text = this.text.toString().trim()
                    if (text.isNotEmpty() && talkState != "thinking") sendTalkLine(text)
                    true } else false } }
        focusScroll(input); add(content, input, 14)
        add(content, btn("Send typed line", GREEN, WHITE, 48, enabled = talkState != "thinking") {
            val text = input.text.toString().trim(); if (text.isNotEmpty()) sendTalkLine(text) }, 8)
    }
    fun requestTalkHint() {
        if (talkState == "thinking") return
        val sc = TALK_SCENARIOS.getOrNull(talkScenarioIdx) ?: return
        if (aiKey().isEmpty()) { toast("Hint needs your API key. Suggested replies below work as examples.")
            show("aisettings"); return }
        talkState = "thinking"; show("ai")
        aiComplete("Give me 3 short reply choices I can say next in this scenario. " +
            "Format each on its own line: Arabic | Roman | Nepali meaning. Nothing else.",
            talkSystem(sc), talkHistory) { ok, msg ->
            talkState = "ready"
            if (ok) {
                val parsed = msg.lineSequence().map { it.trim().trimStart('-', '•', ' ') }
                    .filter { it.contains("|") }.map { line ->
                        val parts = line.split("|").map { it.trim() }
                        Triple(parts.getOrElse(0) { "" }, parts.getOrElse(1) { "" }, parts.getOrElse(2) { "" }) }
                    .filter { it.first.isNotEmpty() }.take(3).toList()
                if (parsed.isNotEmpty()) talkHints = parsed
                else toast("Hint not clear. Use suggested replies below.")
            } else toast(msg)
            show("ai")
        }
    }
    fun startTalkVoice() {
        if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(android.Manifest.permission.RECORD_AUDIO), 7); return }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            toast("Speech recognition not available. Tap a suggested reply or type."); return }
        talkState = "listening"; show("ai")
        val rec = SpeechRecognizer.createSpeechRecognizer(this)
        rec.setRecognitionListener(object : RecognitionListener {
            override fun onResults(results: Bundle?) {
                val heard = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull() ?: ""
                rec.destroy()
                if (heard.isNotEmpty()) sendTalkLine(heard)
                else { talkState = "ready"; toast("Could not hear. Try again."); show("ai") } }
            override fun onError(error: Int) { rec.destroy(); talkState = "ready"
                toast("Voice error $error. Tap a suggested reply or type."); show("ai") }
            override fun onReadyForSpeech(p: Bundle?) {}; override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(v: Float) {}; override fun onBufferReceived(b: ByteArray?) {}
            override fun onEndOfSpeech() {}; override fun onPartialResults(p: Bundle?) {}
            override fun onEvent(t: Int, p: Bundle?) {}
        })
        rec.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-AE")
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true) })
    }
    fun savedScreen() {
        screenHeader("Saved", "Words you loved, ready to replay", "heart", back = true)
        val chips = row()
        for (f in listOf("All", "Words", "Sentences", "Roleplay")) {
            chips.addView(chip(f, favFilter == f) { favFilter = f; show("saved") },
                LinearLayout.LayoutParams(0, dp(48), 1f).apply { rightMargin = dp(6) })
        }
        add(content, chips, 16)
        val favs = favSet()
        val items = mutableListOf<Triple<String, String, Phrase>>()
        for (key in favs) {
            val p = phraseForKey(key)
            if (p != null) { items.add(Triple(key, key, p)); continue }
            if (key.startsWith("vocab:")) {
                val ar = key.removePrefix("vocab:")
                val w = loadVocab().firstOrNull { it.optString("ar") == ar }
                if (w != null) items.add(Triple(key, key, Phrase(ar, w.optString("roman"),
                    "${w.optString("ne")} · ${w.optString("en")}")))
            } else if (key.startsWith("ai:")) {
                items.add(Triple(key, key, Phrase(key.removePrefix("ai:"), "Conversation AI", "Saved line")))
            }
        }
        val filtered = items.filter { when (favFilter) {
            "Words" -> !it.third.ar.contains(" "); "Sentences" -> it.third.ar.contains(" ")
            "Roleplay" -> it.first.split(":").firstOrNull()?.toIntOrNull() in listOf(2, 4, 5); else -> true } }
        if (filtered.isEmpty()) {
            add(content, emptyState("heart", "Nothing saved yet",
                "Tap the heart on any word to save it here.", "Browse words") { show("vocab") }, 24)
        } else {
            for ((key, _, p) in filtered) {
                val c = card(SURFACE, 20, 14); val r = row()
                val fKey = "fav:$key"
                val fBtn = btn(playPauseLabel(fKey), GREEN, WHITE, 48) { togglePhraseRow(p, fKey) }
                rowPlayBtns[fKey] = fBtn
                r.addView(fBtn, LinearLayout.LayoutParams(dp(112), dp(48)).apply { rightMargin = dp(12) })
                val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
                col.addView(tv(p.ar, 24f, true))
                col.addView(tv("${p.roman} · ${p.ne}", 12f, false, MUTED))
                r.addView(col, LinearLayout.LayoutParams(0, -2, 1f))
                r.addView(favHeart(key), LinearLayout.LayoutParams(dp(44), dp(44)))
                c.addView(r); add(content, c, 10)
            }
            val allBtn = btn(playPauseLabel("favall"), GREEN, WHITE, 52) {
                toggleSteps({ filtered.flatMap { itemSteps(it.third, -1) } }, "favall") }
            rowPlayBtns["favall"] = allBtn
            add(content, allBtn, 18)
        }
    }
    fun settingRow(title: String, sub: String, control: View) {
        val r = row(); r.setPadding(0, dp(10), 0, dp(10))
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(tv(title, 14f, false)); col.addView(tv(sub, 11f, false, MUTED), lp(2))
        r.addView(col, LinearLayout.LayoutParams(0, -2, 1f)); r.addView(control)
        add(content, r)
        add(content, View(this).apply { setBackgroundColor(BORDER) }, 0)
            .also { (content.getChildAt(content.childCount - 1).layoutParams as LinearLayout.LayoutParams).height = dp(1) }
    }
    fun moreScreen() {
        screenHeader("Settings", "Arabic Path v$appVersion", "gear", back = true)
        add(content, tv("Progress: lessons ${doneSet().size}/${LESSONS.size} · letters ${lettersLearned().size}/28 · streak ${store.optInt("streak")} days · XP ${store.optInt("xp")}",
            12f, false, MUTED), 14)
        settingRow("Daily reminder", "${planTimeLabel()} · ${planMinutes()}-minute Arabic reminder (change on Today study plan)",
            Switch(this).apply { isChecked = store.optBoolean("reminder", false)
                contentDescription = "Daily reminder"
                setOnCheckedChangeListener { _, v ->
                    store.put("reminder", v); save()
                    if (v) { if (android.os.Build.VERSION.SDK_INT >= 33 &&
                            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) !=
                            android.content.pm.PackageManager.PERMISSION_GRANTED)
                            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 88)
                        scheduleReminder(); toast("Reminder on: daily ${planTimeLabel()}") }
                    else toast("Reminder off") } })
        settingRow("Check for updates on open", "Popup only if a new version exists",
            Switch(this).apply { isChecked = store.optBoolean("autoUpdate", true)
                contentDescription = "Check for updates on app open"
                setOnCheckedChangeListener { _, v -> store.put("autoUpdate", v); save() } })
        settingRow("Haptic feedback", "Small vibration on right and wrong answers",
            Switch(this).apply { isChecked = store.optBoolean("haptics", true)
                contentDescription = "Haptic feedback"
                setOnCheckedChangeListener { _, v -> store.put("haptics", v); save()
                    if (v) haptic(this, "tick") } })
        val spd = row()
        for ((label, v) in listOf("0.75" to 0.75f, "1.0" to 1.0f, "1.15" to 1.15f))
            spd.addView(chip(label, audioSpeed == v) { audioSpeed = v
                store.put("audioSpeed", v.toDouble()); save(); show("more") },
                LinearLayout.LayoutParams(dp(58), dp(48)).apply { leftMargin = dp(6) })
        settingRow("Audio speed", "Natural 1.0 is default", spd)
        val rep = row()
        for (n in listOf(1, 2, 3)) rep.addView(chip("${n}×", repeatCount == n) {
            repeatCount = n; store.put("repeatCount", n); save(); show("more") },
            LinearLayout.LayoutParams(dp(48), dp(40)).apply { leftMargin = dp(6) })
        settingRow("Repeat Arabic", "Before Nepali meaning", rep)
        add(content, btn("Redo setup questions", SURFACE, GREEN, 48) {
            obStep = 0; obScript = store.optString("obScript", ""); obGoal = store.optString("obGoal", "")
            obMinutes = planMinutes(); show("onboarding") }, 18)
        add(content, btn("Conversation AI settings", SURFACE, GREEN, 48) { show("aisettings") }, 10)
        add(content, btn("Check for updates now", GREEN, WHITE, 50) {
            toast("Checking GitHub…"); checkForUpdate(true) }, 10)
        add(content, tv("Updates come from GitHub (arybishal/ArabicPath). Internet is used only for update check/download, Conversation AI with your own key, and optional speech recognition. Lessons, progress and favourites stay on this device.",
            11f, false, MUTED), 16)
        add(content, tv("Arabic Path v$appVersion · Arabic for Nepali beginners in the Gulf. Offline lessons, Basics reading, speaking practice, Conversation Audio and hands-free classes. No account needed.",
            11f, false, MUTED), 8)
    }
    fun versionNewer(latest: String, current: String): Boolean {
        val a = latest.removePrefix("v").split(".").map { it.filter { c -> c.isDigit() }.toIntOrNull() ?: 0 }
        val b = current.removePrefix("v").split(".").map { it.filter { c -> c.isDigit() }.toIntOrNull() ?: 0 }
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
                    val cleanTag = tag.removePrefix("v")
                    val skipped = store.optString("skipVersion").removePrefix("v") == cleanTag
                    val snoozed = !manual && store.optString("updateLaterVersion").removePrefix("v") == cleanTag &&
                        System.currentTimeMillis() - store.optLong("updateLaterAt", 0L) < 24L * 60 * 60 * 1000
                    val alreadyDownloaded = !manual &&
                        store.optString("updateDownloadedVersion").removePrefix("v") == cleanTag
                    if (tag.isEmpty() || !versionNewer(tag, appVersion)) {
                        if (manual) toast("You are on the latest version ($appVersion).") }
                    else if (skipped) { if (manual) toast("Version $tag is skipped. A newer release will be shown.") }
                    else if (snoozed || alreadyDownloaded) { }
                    else if (apkUrl.isEmpty()) { if (manual) toast("Update $tag found, but no APK attached yet.") }
                    else if (!updateCardShowing) showUpdateCard(tag, notes, apkUrl)
                }
            } catch (e: Exception) { runOnUiThread { if (manual) toast("Update check failed: ${e.message}") } }
        }.start()
    }
    fun showUpdateCard(tag: String, notes: String, apkUrl: String) {
        if (updateCardShowing) return
        updateCardShowing = true
        val d = Dialog(this)
        var acted = false
        fun snooze() { store.put("updateLaterVersion", tag)
            store.put("updateLaterAt", System.currentTimeMillis()); save() }
        d.setOnDismissListener { updateCardShowing = false; if (!acted) snooze() }
        val glass = GradientDrawable().apply { shape = GradientDrawable.RECTANGLE
            setColor(Color.argb(242, Color.red(SURFACE), Color.green(SURFACE), Color.blue(SURFACE))); cornerRadius = dp(28).toFloat()
            setStroke(dp(1), BORDER) }
        d.window?.setBackgroundDrawable(glass)
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL
            background = glass; setPadding(dp(24), dp(24), dp(24), dp(24)) }
        col.addView(tv("UPDATE AVAILABLE", 11f, true, LINK))
        col.addView(tv("Arabic Path $tag", 22f, true), lp(6))
        col.addView(tv("You have v$appVersion. What's new — swipe:", 12f, false, MUTED), lp(4))
        val features = notes.lines().map { it.trim().trimStart('-', '*', '•', ' ') }
            .filter { it.isNotEmpty() && !it.startsWith("#") }.ifEmpty { listOf("New version available.") }
        var page = 0
        val featureTv = tv(features[0], 15f).apply {
            movementMethod = android.text.method.ScrollingMovementMethod() }
        val featureScroll = ScrollView(this).apply { isVerticalScrollBarEnabled = true
            addView(featureTv) }
        col.addView(featureScroll, LinearLayout.LayoutParams(-1, dp(132)).apply { topMargin = dp(14) })
        val dots = tv("", 12f, true, LINK).apply { gravity = Gravity.CENTER }
        fun renderPage() { featureTv.text = features[page]; featureScroll.scrollTo(0, 0)
            dots.text = features.indices.joinToString(" ") { if (it == page) "●" else "○" } }
        renderPage()
        // 1:1 finger tracking + velocity-aware page change, 200ms slide.
        fun goPage(dir: Int) {
            val next = page + dir
            // Snap duration scales with distance still to travel.
            val dist = kotlin.math.abs(featureTv.translationX)
            val snapMs = (90 + dist / resources.displayMetrics.density * 1.2f)
                .toLong().coerceIn(90, 240)
            if (next !in features.indices || reducedMotion()) {
                if (next in features.indices) { page = next; renderPage(); haptic(featureTv, "tick") }
                featureTv.animate().translationX(0f).alpha(1f).setDuration(snapMs)
                    .setInterpolator(Motion.EASE_OUT).start(); return }
            haptic(featureTv, "tick")
            featureTv.animate().translationX(-dir * dp(40).toFloat()).alpha(0.25f)
                .setDuration(snapMs / 2).setInterpolator(Motion.EASE_OUT)
                .withEndAction { page = next; renderPage()
                    featureTv.translationX = dir * dp(40).toFloat()
                    featureTv.animate().translationX(0f).alpha(1f).setDuration(snapMs / 2)
                        .setInterpolator(Motion.EASE_OUT).start() }.start() }
        var downX = 0f; var downY = 0f; var tracker: VelocityTracker? = null
        featureScroll.setOnTouchListener { _, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> { downX = e.x; downY = e.y
                    tracker?.recycle(); tracker = VelocityTracker.obtain()
                    tracker?.addMovement(e); featureTv.animate().cancel() }
                MotionEvent.ACTION_MOVE -> { tracker?.addMovement(e)
                    if (kotlin.math.abs(e.x - downX) > kotlin.math.abs(e.y - downY)) {
                        featureScroll.requestDisallowInterceptTouchEvent(true)
                        // 1:1 to 48dp, then rubber-band; stronger at the
                        // first/last page where there is nowhere to go.
                        val dx = e.x - downX; val lim = dp(48).toFloat()
                        val atEnd = (page == 0 && dx > 0) ||
                            (page == features.lastIndex && dx < 0)
                        val over = kotlin.math.abs(dx) - lim
                        featureTv.translationX = if (over <= 0) dx else
                            kotlin.math.sign(dx) * (lim + over * if (atEnd) 0.22f else 0.5f)
                                .coerceAtMost(dp(90).toFloat()) } }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    tracker?.addMovement(e); tracker?.computeCurrentVelocity(1000)
                    val vx = tracker?.xVelocity ?: 0f; tracker?.recycle(); tracker = null
                    val dx = e.x - downX
                    when {
                        e.actionMasked == MotionEvent.ACTION_CANCEL -> goPage(0)
                        dx < -dp(48) || vx < -dp(500) -> goPage(1)
                        dx > dp(48) || vx > dp(500) -> goPage(-1)
                        else -> goPage(0) } }
            }
            false }
        col.addView(dots, lp(8))
        val pager = row()
        pager.addView(btn("◀ Prev", SURFACE, GREEN, 42) { goPage(-1) },
            LinearLayout.LayoutParams(0, dp(42), 1f).apply { rightMargin = dp(8) })
        pager.addView(btn("Next ▶", SURFACE, GREEN, 42) { goPage(1) },
            LinearLayout.LayoutParams(0, dp(42), 1f))
        col.addView(pager, lp(8))
        col.addView(btn("Download & install", GREEN, WHITE, 54) { acted = true; store.put("updateDownloadedVersion", tag); save(); dialogExit(d, col) { downloadUpdate(apkUrl) } }, lp(14))
        val r = row()
        r.addView(btn("Later", SURFACE, INK, 46) { acted = true; snooze(); dialogExit(d, col) },
            LinearLayout.LayoutParams(0, dp(46), 1f).apply { rightMargin = dp(8) })
        r.addView(btn("Skip version", SURFACE, INK, 46) {
            acted = true; store.put("skipVersion", tag); save(); dialogExit(d, col) }, LinearLayout.LayoutParams(0, dp(46), 1f))
        col.addView(r, lp(10))
        val colScroll = ScrollView(this).apply { addView(col) }
        d.setContentView(colScroll)
        val dm = resources.displayMetrics
        val landscape = dm.widthPixels > dm.heightPixels
        d.window?.setLayout((dm.widthPixels * 0.92).toInt(),
            if (landscape) (dm.heightPixels * 0.92).toInt() else ViewGroup.LayoutParams.WRAP_CONTENT)
        d.setOnKeyListener { _, keyCode, event ->
            if (keyCode == android.view.KeyEvent.KEYCODE_BACK && event.action == android.view.KeyEvent.ACTION_UP) {
                dialogExit(d, col); true } else false }
        dialogEnter(d, col)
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
        dialogEnter(d, col)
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
                runOnUiThread { dialogExit(d, col) { installUpdate(out) } }
            } catch (e: Exception) { runOnUiThread { dialogExit(d, col); toast("Download failed: ${e.message}") } }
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
            if (screen == "review" && reviewSpeakKey.isNotEmpty()) {
                val ph = phraseForKey(reviewSpeakKey)
                if (resultCode == RESULT_OK && !results.isNullOrEmpty() && ph != null) {
                    reviewSpeakScore = results.maxOf { scoreSpeech(it, ph.ar) }
                    quizAnswered = true; scheduleReview(reviewSpeakKey, reviewSpeakScore >= 60); addGoal(1)
                    toast("Heard: ${results[0]}")
                } else toast("Could not hear Arabic. Try again.")
                show("review"); return
            }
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
