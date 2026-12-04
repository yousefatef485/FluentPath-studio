package com.example.data.room

import android.content.Context
import android.util.Log
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.audio.AudioSpeechManager
import com.example.data.AppSettings
import com.example.translation.TranslationEngineManager
import com.example.translation.TranslationEngineType
import com.example.translation.TranslationLang
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

private const val SHADOW_TAG = "ShadowingDatabase"

@Entity(tableName = "shadowing_tracks")
data class ShadowingTrackEntity(
    @PrimaryKey val id: String,
    val title: String,
    val category: String, // Mystery, Daily, Geology, Academic
    val level: String,    // A2, B1, B2, C1, C2
    val englishText: String,
    val arabicTranslation: String,
    val pronunciationTip: String,
    val masteryScore: Int = 0, // 0..100
    val createdAt: Long = System.currentTimeMillis()
)

@Dao
interface ShadowingDao {
    @Query("SELECT * FROM shadowing_tracks ORDER BY createdAt DESC, id ASC")
    fun observeAll(): Flow<List<ShadowingTrackEntity>>

    @Query("SELECT * FROM shadowing_tracks WHERE category = :category ORDER BY createdAt DESC, id ASC")
    fun observeByCategory(category: String): Flow<List<ShadowingTrackEntity>>

    @Query("SELECT * FROM shadowing_tracks ORDER BY createdAt DESC, id ASC")
    suspend fun getAllOnce(): List<ShadowingTrackEntity>

    @Query("SELECT COUNT(*) FROM shadowing_tracks")
    suspend fun getCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<ShadowingTrackEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: ShadowingTrackEntity)

    @Query("UPDATE shadowing_tracks SET masteryScore = :score WHERE id = :id")
    suspend fun updateMastery(id: String, score: Int)
}

@Database(
    entities = [ShadowingTrackEntity::class],
    version = 1,
    exportSchema = false
)
abstract class ShadowingDatabase : RoomDatabase() {
    abstract fun shadowingDao(): ShadowingDao

    companion object {
        const val DB_NAME = "fluentpath_shadowing_room.db"

        @Volatile
        private var INSTANCE: ShadowingDatabase? = null

        fun getInstance(context: Context): ShadowingDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ShadowingDatabase::class.java,
                    DB_NAME
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

/**
 * Seeds 60 rich Arabic-translated shadowing tracks on first launch,
 * evenly distributed across Mystery (20), Daily (20), and Geology (20).
 */
object ShadowingSeedProvider {

    fun buildSeedTracks(): List<ShadowingTrackEntity> {
        val baseTime = 1_730_000_000_000L
        val raw = mysteryTracks() + dailyTracks() + geologyTracks()
        return raw.mapIndexed { idx, item ->
            item.copy(createdAt = baseTime + idx * 1000L)
        }
    }

    private fun mysteryTracks(): List<ShadowingTrackEntity> = listOf(
        ShadowingTrackEntity(
            id = "sh_mys_01",
            title = "The Midnight Footprint",
            category = "Mystery",
            level = "A2",
            englishText = "The detective noticed a muddy footprint beside the locked window.",
            arabicTranslation = "لاحظ المحقق أثر قدم موحل بجانب النافذة المغلقة.",
            pronunciationTip = "اربط بين muddy و footprint بنبرة هادئة، وانطق t في locked كصوت /t/ واضح."
        ),
        ShadowingTrackEntity(
            id = "sh_mys_02",
            title = "A Missing Brass Key",
            category = "Mystery",
            level = "A2",
            englishText = "Someone took the brass key from the desk before midnight.",
            arabicTranslation = "أخذ شخص ما المفتاح النحاسي من المكتب قبل منتصف الليل.",
            pronunciationTip = "انتبه لنطق brass بمدّ قصير /bræs/ وربط from the بسرعة خفيفة."
        ),
        ShadowingTrackEntity(
            id = "sh_mys_03",
            title = "Whisper in the Hallway",
            category = "Mystery",
            level = "A2",
            englishText = "She heard a soft whisper coming from the dark hallway upstairs.",
            arabicTranslation = "سمعت همساً خافتاً قادماً من الممر المظلم في الطابق العلوي.",
            pronunciationTip = "حرف h في whisper صامت؛ انطقها /ˈwɪspər/ واربط coming from بسلاسة."
        ),
        ShadowingTrackEntity(
            id = "sh_mys_04",
            title = "The Stopped Pocket Watch",
            category = "Mystery",
            level = "B1",
            englishText = "The silver pocket watch had stopped at exactly quarter past eleven.",
            arabicTranslation = "توقفت ساعة الجيب الفضية عند الساعة الحادية عشرة والربع تماماً.",
            pronunciationTip = "اربط stopped at كأنها stop-tat، وخفّف نطق حرف t في exactly."
        ),
        ShadowingTrackEntity(
            id = "sh_mys_05",
            title = "Hidden Behind the Portrait",
            category = "Mystery",
            level = "B1",
            englishText = "Behind the dusty portrait, the inspector discovered a narrow secret safe.",
            arabicTranslation = "خلف اللوحة المغبرة، اكتشف المفتش خزنة سرية ضيقة.",
            pronunciationTip = "شَدِّد على المقطع الأول في POR-trait وعلى الثاني في in-SPEC-tor."
        ),
        ShadowingTrackEntity(
            id = "sh_mys_06",
            title = "Fog Over the Harbor",
            category = "Mystery",
            level = "B1",
            englishText = "Thick fog rolled across the harbor just as the last ferry departed.",
            arabicTranslation = "زحف ضباب كثيف عبر الميناء تماماً حين أبحرت العبارة الأخيرة.",
            pronunciationTip = "انطق th في Thick بإخراج طرف اللسان، واربط rolled across كصوت واحد."
        ),
        ShadowingTrackEntity(
            id = "sh_mys_07",
            title = "A Torn Cipher Note",
            category = "Mystery",
            level = "B1",
            englishText = "Only half of the coded message survived inside the leather envelope.",
            arabicTranslation = "نجا نصف الرسالة المشفّرة فقط داخل المظروف الجلدي.",
            pronunciationTip = "حرف l في half صامت /hæf/، واربط half of كأنها ha-vof."
        ),
        ShadowingTrackEntity(
            id = "sh_mys_08",
            title = "Two Contradictory Alibis",
            category = "Mystery",
            level = "B2",
            englishText = "Both witnesses gave convincing stories, yet their timelines failed to match.",
            arabicTranslation = "قدّم كلا الشاهدين روايتين مقنعتين، لكن التسلسل الزمني لكل منهما لم يتطابق.",
            pronunciationTip = "انتبه للتوقف البسيط بعد stories قبل yet لإبراز التناقض في النبرة."
        ),
        ShadowingTrackEntity(
            id = "sh_mys_09",
            title = "The Library Candle",
            category = "Mystery",
            level = "B2",
            englishText = "Although the mansion looked abandoned, a warm candle still flickered inside.",
            arabicTranslation = "رغم أن القصر بدا مهجوراً، كانت شمعة دافئة لا تزال تومض بالداخل.",
            pronunciationTip = "انطق Although بصوت ذ /ɔːlˈðoʊ/، وتدرّب على flickered بنهاية /d/ خفيفة."
        ),
        ShadowingTrackEntity(
            id = "sh_mys_10",
            title = "Traces of Red Clay",
            category = "Mystery",
            level = "B2",
            englishText = "The investigator recognized rare red clay clinging to the suspect's boots.",
            arabicTranslation = "تعرّف المحقق على طين أحمر نادر عالق بحذاء المشتبه به.",
            pronunciationTip = "تدرّب على نطق consonant cluster في boots وربط clinging to بسرعة."
        ),
        ShadowingTrackEntity(
            id = "sh_mys_11",
            title = "An Unsigned Telegram",
            category = "Mystery",
            level = "B2",
            englishText = "An unsigned telegram arrived at dawn warning them not to trust the curator.",
            arabicTranslation = "وصلت برقية غير موقّعة عند الفجر تحذرهم من الوثوق بأمين المتحف.",
            pronunciationTip = "حرف g في unsigned صامت، وانطق arrived at بربط مباشر /əˈraɪvdæt/."
        ),
        ShadowingTrackEntity(
            id = "sh_mys_12",
            title = "The Secret Ledger",
            category = "Mystery",
            level = "B2",
            englishText = "Every missing emerald had been quietly recorded in a hidden ledger.",
            arabicTranslation = "كانت كل زمردة مفقودة قد سُجّلت بهدوء في دفتر حسابات مخفي.",
            pronunciationTip = "اربط had been بسلاسة /hæd bɪn/ وانطق ledger بصوت /dʒ/ واضح."
        ),
        ShadowingTrackEntity(
            id = "sh_mys_13",
            title = "Shadows on the Staircase",
            category = "Mystery",
            level = "B2",
            englishText = "Before anyone could call out, a tall silhouette vanished down the staircase.",
            arabicTranslation = "قبل أن يتمكن أحد من المناداة، اختفى ظل طويل أسفل الدرج.",
            pronunciationTip = "انطق silhouette بـ /ˌsɪluˈɛt/ مع نبر واضح على المقطع الأخير."
        ),
        ShadowingTrackEntity(
            id = "sh_mys_14",
            title = "The Unexplained Echo",
            category = "Mystery",
            level = "C1",
            englishText = "When she tapped the stone wall, a hollow echo revealed a concealed chamber.",
            arabicTranslation = "عندما طرقت الجدار الحجري، كشف صدى أجوف عن غرفة مخفية.",
            pronunciationTip = "تدرّب على ch في echo كصوت /k/ مقابل ch في chamber كصوت /tʃ/."
        ),
        ShadowingTrackEntity(
            id = "sh_mys_15",
            title = "Forensic Ink Analysis",
            category = "Mystery",
            level = "C1",
            englishText = "Microscopic ink analysis proved the forged signature was added decades later.",
            arabicTranslation = "أثبت التحليل المجهري للحبر أن التوقيع المزوّر أُضيف بعد عقود.",
            pronunciationTip = "نبر كلمة a-NAL-y-sis على المقطع الثاني، وربط forged signature بدقة."
        ),
        ShadowingTrackEntity(
            id = "sh_mys_16",
            title = "The Disappearing Train Passenger",
            category = "Mystery",
            level = "C1",
            englishText = "No passenger recalled seeing the stranger board, yet his luggage remained untouched.",
            arabicTranslation = "لم يتذكر أي راكب رؤية الغريب يصعد القطار، ومع ذلك بقيت أمتعته دون مساس.",
            pronunciationTip = "حرف d في untouched ينطق /t/؛ اقرأ الجملة بإيقاع درامي هادئ."
        ),
        ShadowingTrackEntity(
            id = "sh_mys_17",
            title = "A Deliberate Distraction",
            category = "Mystery",
            level = "C1",
            englishText = "The sudden power outage was clearly orchestrated to divert the guards' attention.",
            arabicTranslation = "كان انقطاع الكهرباء المفاجئ مدبّراً بوضوح لصرف انتباه الحراس.",
            pronunciationTip = "انطق orchestrated بـ /ˈɔːrkɪstreɪtɪd/ مع نبر قوي على المقطع الأول."
        ),
        ShadowingTrackEntity(
            id = "sh_mys_18",
            title = "Unraveling the Conspiracy",
            category = "Mystery",
            level = "C1",
            englishText = "Piece by piece, the journalist assembled the overlooked clues into an undeniable case.",
            arabicTranslation = "قطعة تلو الأخرى، جمع الصحفي الأدلة المغفَلة في قضية لا يمكن إنكارها.",
            pronunciationTip = "اربط Piece by piece بإيقاع متزن، وانطق into an كصوت متصل."
        ),
        ShadowingTrackEntity(
            id = "sh_mys_19",
            title = "The Labyrinthine Archive",
            category = "Mystery",
            level = "C2",
            englishText = "Buried deep within the labyrinthine archive lay the sole document exonerating the accused.",
            arabicTranslation = "في أعماق الأرشيف المتشابك كالمتاهة كانت تقبع الوثيقة الوحيدة التي تبرّئ المتهم.",
            pronunciationTip = "انطق archive بـ /ˈɑːrkaɪv/ و exonerating بـ /ɪɡˈzɒnəreɪtɪŋ/ بوضوح."
        ),
        ShadowingTrackEntity(
            id = "sh_mys_20",
            title = "The Final Deduction",
            category = "Mystery",
            level = "C2",
            englishText = "Once every improbable coincidence was eliminated, the startling truth stood in plain sight.",
            arabicTranslation = "بمجرد استبعاد كل مصادفة غير محتملة، بدت الحقيقة المذهلة واضحة للعيان.",
            pronunciationTip = "اربط stood in plain sight بنبرة حاسمة هابطة في النهاية."
        )
    )

    private fun dailyTracks(): List<ShadowingTrackEntity> = listOf(
        ShadowingTrackEntity(
            id = "sh_day_01",
            title = "Ordering Morning Coffee",
            category = "Daily",
            level = "A2",
            englishText = "Could I get a medium iced latte with oat milk, please?",
            arabicTranslation = "هل يمكنني الحصول على لاتيه مثلج متوسط بحليب الشوفان من فضلك؟",
            pronunciationTip = "اربط Could I لتصبح /kʊdaɪ/ وارفع نبرة الصوت قليلاً عند please."
        ),
        ShadowingTrackEntity(
            id = "sh_day_02",
            title = "Asking for Directions",
            category = "Daily",
            level = "A2",
            englishText = "Excuse me, could you tell me how to reach the central station?",
            arabicTranslation = "عفواً، هل يمكنك إخباري بكيفية الوصول إلى المحطة المركزية؟",
            pronunciationTip = "اربط could you بنطق طبيعي قريب من /kʊdʒuː/ لإيقاع أصيل."
        ),
        ShadowingTrackEntity(
            id = "sh_day_03",
            title = "Checking the Weather",
            category = "Daily",
            level = "A2",
            englishText = "It looks like it might rain later, so bring an umbrella with you.",
            arabicTranslation = "يبدو أنها قد تمطر لاحقاً، لذا أحضر مظلة معك.",
            pronunciationTip = "اربط looks like it و bring an umbrella دون توقف مصطنع."
        ),
        ShadowingTrackEntity(
            id = "sh_day_04",
            title = "Grocery Store Checkout",
            category = "Daily",
            level = "A2",
            englishText = "Do you need a paper bag, or did you bring your own reusable tote?",
            arabicTranslation = "هل تحتاج كيساً ورقياً، أم أحضرت حقيبتك القابلة لإعادة الاستخدام؟",
            pronunciationTip = "اربط did you كـ /dɪdʒuː/ مع تخفيف حرف r في your own."
        ),
        ShadowingTrackEntity(
            id = "sh_day_05",
            title = "Rescheduling an Appointment",
            category = "Daily",
            level = "B1",
            englishText = "I was wondering if we could move Thursday's appointment to Friday morning.",
            arabicTranslation = "كنت أتساءل إن كان بإمكاننا نقل موعد الخميس إلى صباح الجمعة.",
            pronunciationTip = "تدرّب على نبرة التأدّب اللطيفة في I was wondering if we could."
        ),
        ShadowingTrackEntity(
            id = "sh_day_06",
            title = "Catching Up with a Friend",
            category = "Daily",
            level = "B1",
            englishText = "It has been ages since we last caught up over dinner.",
            arabicTranslation = "مرّ وقت طويل جداً منذ آخر مرة التقينا فيها على العشاء.",
            pronunciationTip = "يمكن نطق It has بسلاسة، وربط caught up كأنها caw-tup."
        ),
        ShadowingTrackEntity(
            id = "sh_day_07",
            title = "Airport Boarding Gate",
            category = "Daily",
            level = "B1",
            englishText = "Please keep your boarding pass handy while waiting in the priority lane.",
            arabicTranslation = "يرجى إبقاء بطاقة الصعود في متناول يدك أثناء الانتظار في مسار الأولوية.",
            pronunciationTip = "نَبِّر على المقطع الثاني في pri-OR-i-ty واربط waiting in بسلاسة."
        ),
        ShadowingTrackEntity(
            id = "sh_day_08",
            title = "Doctor's Advice",
            category = "Daily",
            level = "B1",
            englishText = "Make sure you stay hydrated and get plenty of rest over the weekend.",
            arabicTranslation = "تأكد من شرب كمية كافية من الماء والحصول على قسط وافر من الراحة في عطلة نهاية الأسبوع.",
            pronunciationTip = "اربط Make sure you و plenty of بمرونة /ˈplɛnti əv/."
        ),
        ShadowingTrackEntity(
            id = "sh_day_09",
            title = "Hotel Front Desk",
            category = "Daily",
            level = "B1",
            englishText = "Would it be possible to request a quiet room away from the elevator?",
            arabicTranslation = "هل من الممكن طلب غرفة هادئة بعيداً عن المصعد؟",
            pronunciationTip = "اربط Would it لتصبح /wʊdɪt/ وانطق quiet بمقطعين /ˈkwaɪ.ət/."
        ),
        ShadowingTrackEntity(
            id = "sh_day_10",
            title = "Team Standup Update",
            category = "Daily",
            level = "B2",
            englishText = "I finished testing the login flow yesterday and will wrap up the dashboard today.",
            arabicTranslation = "أنهيت اختبار مسار تسجيل الدخول أمس وسأنتهي من لوحة التحكم اليوم.",
            pronunciationTip = "اربط wrap up ككلمة واحدة /ræpʌp/ وانطق finished بنهاية /t/."
        ),
        ShadowingTrackEntity(
            id = "sh_day_11",
            title = "Polite Disagreement",
            category = "Daily",
            level = "B2",
            englishText = "I see where you're coming from, though I think we should consider an alternative approach.",
            arabicTranslation = "أفهم وجهة نظرك، لكنني أعتقد أن علينا دراسة نهج بديل.",
            pronunciationTip = "اربط where you're coming from كوحدة إيقاعية واحدة مريحة."
        ),
        ShadowingTrackEntity(
            id = "sh_day_12",
            title = "Splitting the Restaurant Bill",
            category = "Daily",
            level = "B2",
            englishText = "Let's split the bill evenly and leave a generous tip for the great service.",
            arabicTranslation = "دعنا نقسم الفاتورة بالتساوي ونترك إكرامية سخية مقابل الخدمة الرائعة.",
            pronunciationTip = "انتبه لنطق split the دون إدخال حركة زائدة قبل s."
        ),
        ShadowingTrackEntity(
            id = "sh_day_13",
            title = "Fixing a Wi-Fi Issue",
            category = "Daily",
            level = "B2",
            englishText = "Have you tried restarting the router and reconnecting to the five-gigahertz network?",
            arabicTranslation = "هل جرّبت إعادة تشغيل جهاز التوجيه وإعادة الاتصال بشبكة 5 جيجاهرتز؟",
            pronunciationTip = "اربط Have you كـ /hævjuː/ وانطق router بـ /ˈraʊtər/ أو /ˈruːtər/."
        ),
        ShadowingTrackEntity(
            id = "sh_day_14",
            title = "Job Interview Motivation",
            category = "Daily",
            level = "B2",
            englishText = "What excites me most about this role is the chance to solve real-world problems.",
            arabicTranslation = "أكثر ما يحمّسني في هذه الوظيفة هو فرصة حل مشكلات واقعية.",
            pronunciationTip = "شَدِّد على excites و real-world لإبراز الحماس والثقة في النبرة."
        ),
        ShadowingTrackEntity(
            id = "sh_day_15",
            title = "Weekend Hiking Plans",
            category = "Daily",
            level = "B2",
            englishText = "If the weather clears up by Saturday, we're planning to hike along the coastal trail.",
            arabicTranslation = "إذا تحسّن الطقس بحلول السبت، نخطط للمشي الجبلي على طول المسار الساحلي.",
            pronunciationTip = "اربط clears up كـ /klɪərzʌp/ وخفّف نطق to في planning to."
        ),
        ShadowingTrackEntity(
            id = "sh_day_16",
            title = "Negotiating a Deadline",
            category = "Daily",
            level = "C1",
            englishText = "Given the expanded scope, extending the deadline by two days will ensure higher quality.",
            arabicTranslation = "نظراً لاتساع نطاق العمل، فإن تمديد الموعد النهائي يومين سيضمن جودة أعلى.",
            pronunciationTip = "توقف وقفة قصيرة بعد scope لتوضيح السبب والنتيجة بإيقاع مهني."
        ),
        ShadowingTrackEntity(
            id = "sh_day_17",
            title = "Reflecting on Daily Habits",
            category = "Daily",
            level = "C1",
            englishText = "Consistency matters far more than perfection when you are building a lasting habit.",
            arabicTranslation = "الاستمرارية أهم بكثير من الكمال عندما تبني عادة طويلة الأمد.",
            pronunciationTip = "أبرز كلمتي Consistency و perfection مع نغمة متزنة وواضحة."
        ),
        ShadowingTrackEntity(
            id = "sh_day_18",
            title = "Giving Constructive Feedback",
            category = "Daily",
            level = "C1",
            englishText = "Your presentation was remarkably engaging, and tightening the opening slide would make it stronger.",
            arabicTranslation = "كان عرضك التقديمي جذاباً للغاية، وتكثيف الشريحة الافتتاحية سيجعله أقوى.",
            pronunciationTip = "انطق remarkably بـ /rɪˈmɑːrkəbli/ واربط make it كصوت واحد."
        ),
        ShadowingTrackEntity(
            id = "sh_day_19",
            title = "Balancing Work and Rest",
            category = "Daily",
            level = "C2",
            englishText = "Setting deliberate boundaries after work hours prevents burnout and sharpens creative focus.",
            arabicTranslation = "وضع حدود مقصودة بعد ساعات العمل يمنع الإرهاق ويشحذ التركيز الإبداعي.",
            pronunciationTip = "انتبه للنطق الصحيح لـ deliberate كصفة /dɪˈlɪbərət/ وليس كفعل."
        ),
        ShadowingTrackEntity(
            id = "sh_day_20",
            title = "Navigating Cultural Nuances",
            category = "Daily",
            level = "C2",
            englishText = "Listening attentively to unspoken cues often bridges misunderstandings faster than lengthy explanations.",
            arabicTranslation = "الإنصات بانتباه للإشارات غير المنطوقة يزيل سوء الفهم أسرع من الشروحات الطويلة.",
            pronunciationTip = "تدرّب على نطق attentively و lengthy بإخراج اللسان في th."
        )
    )

    private fun geologyTracks(): List<ShadowingTrackEntity> = listOf(
        ShadowingTrackEntity(
            id = "sh_geo_01",
            title = "Quartz Hardness on Mohs Scale",
            category = "Geology",
            level = "A2",
            englishText = "Quartz is a common mineral that rates seven on the Mohs hardness scale.",
            arabicTranslation = "الكوارتز معدن شائع يحصل على درجة سبعة على مقياس موهس للصلادة.",
            pronunciationTip = "انطق Quartz بـ /kwɔːrts/ ومقياس Mohs بـ /moʊz/."
        ),
        ShadowingTrackEntity(
            id = "sh_geo_02",
            title = "Three Main Rock Types",
            category = "Geology",
            level = "A2",
            englishText = "Geologists group rocks into igneous, sedimentary, and metamorphic families.",
            arabicTranslation = "يصنّف الجيولوجيون الصخور إلى ثلاث عائلات: نارية، ورسوبية، ومتحولة.",
            pronunciationTip = "تدرّب على نطق IG-ne-ous و sed-i-MEN-ta-ry و met-a-MOR-phic."
        ),
        ShadowingTrackEntity(
            id = "sh_geo_03",
            title = "Volcanic Basalt Columns",
            category = "Geology",
            level = "A2",
            englishText = "Basalt forms when dark lava cools rapidly on the Earth's surface.",
            arabicTranslation = "يتكوّن البازلت عندما تبرد الحمم البركانية الداكنة بسرعة على سطح الأرض.",
            pronunciationTip = "انطق Basalt بـ /bəˈsɔːlt/ و Earth's surface بعناية لصوت th."
        ),
        ShadowingTrackEntity(
            id = "sh_geo_04",
            title = "Testing Mineral Streak",
            category = "Geology",
            level = "B1",
            englishText = "Rubbing hematite across a porcelain plate leaves a distinct reddish-brown streak.",
            arabicTranslation = "حكّ معدن الهيماتيت على لوح خزفي يترك مخدشاً بنياً محمرّاً مميزاً.",
            pronunciationTip = "انطق hematite بـ /ˈhiːmətaɪt/ و porcelain بـ /ˈpɔːrsəlɪn/."
        ),
        ShadowingTrackEntity(
            id = "sh_geo_05",
            title = "Sedimentary Sandstone Layers",
            category = "Geology",
            level = "B1",
            englishText = "Cross-bedded sandstone preserves the ancient direction of desert winds and rivers.",
            arabicTranslation = "يحفظ الحجر الرملي ذو التطبق المتقاطع الاتجاه القديم لرياح الصحراء والأنهار.",
            pronunciationTip = "حرف d في sandstone غالباً يُخفف في النطق السريع /ˈsænstəʊn/."
        ),
        ShadowingTrackEntity(
            id = "sh_geo_06",
            title = "Calcite Acid Reaction",
            category = "Geology",
            level = "B1",
            englishText = "A single drop of dilute hydrochloric acid makes calcite fizz immediately.",
            arabicTranslation = "قطرة واحدة من حمض الهيدروكلوريك المخفف تجعل الكالسيت يفور فوراً.",
            pronunciationTip = "انطق calcite بـ /ˈkælsaɪt/ و dilute بـ /daɪˈluːt/."
        ),
        ShadowingTrackEntity(
            id = "sh_geo_07",
            title = "Fossils Inside Limestone",
            category = "Geology",
            level = "B1",
            englishText = "Marine fossils embedded in limestone reveal where shallow tropical seas once existed.",
            arabicTranslation = "تكشف الأحافير البحرية المطمورة في الحجر الجيري عن أماكن البحار الاستوائية الضحلة قديماً.",
            pronunciationTip = "اربط embedded in بسلاسة ونَبِّر على المقطع الثاني في em-BED-ded."
        ),
        ShadowingTrackEntity(
            id = "sh_geo_08",
            title = "Plate Tectonics & Subduction",
            category = "Geology",
            level = "B2",
            englishText = "At convergent boundaries, dense oceanic crust slides beneath lighter continental plates.",
            arabicTranslation = "عند الحدود المتقاربة، تنزلق القشرة المحيطية الكثيفة أسفل الصفائح القارية الأخف وزناً.",
            pronunciationTip = "انطق o-ce-AN-ic بـ /ˌoʊʃiˈænɪk/ و beneath بصوت th واضح."
        ),
        ShadowingTrackEntity(
            id = "sh_geo_09",
            title = "Granite Slow Cooling",
            category = "Geology",
            level = "B2",
            englishText = "Because magma cools slowly underground, granite develops large interlocking crystals.",
            arabicTranslation = "لأن الصهارة تبرد ببطء تحت الأرض، تتكون في الجرانيت بلورات كبيرة متشابكة.",
            pronunciationTip = "تدرّب على نطق interlocking crystals بوضوح صوتي وإيقاع مستقر."
        ),
        ShadowingTrackEntity(
            id = "sh_geo_10",
            title = "Field Compass & Strike-Dip",
            category = "Geology",
            level = "B2",
            englishText = "Field geologists use a Brunton compass to measure the strike and dip of rock beds.",
            arabicTranslation = "يستخدم جيولوجيو الحقل بوصلة برانتون لقياس مضرب وميل الطبقات الصخرية.",
            pronunciationTip = "اربط strike and dip كوحدة اصطلاحية سريعة /straɪk ən dɪp/."
        ),
        ShadowingTrackEntity(
            id = "sh_geo_11",
            title = "Pyrite Metallic Luster",
            category = "Geology",
            level = "B2",
            englishText = "Although pyrite shines like gold, its brassy cubes are much harder and more brittle.",
            arabicTranslation = "رغم أن البيريت يلمع كالذهب، فإن مكعباته النحاسية أصلب بكثير وأكثر هشاشة.",
            pronunciationTip = "انطق pyrite بـ /ˈpaɪraɪt/ وانتبه لنطق brittle بدون تشديد حرف t."
        ),
        ShadowingTrackEntity(
            id = "sh_geo_12",
            title = "Metamorphic Foliation in Schist",
            category = "Geology",
            level = "B2",
            englishText = "Intense heat and directed pressure align mica flakes into shimmering foliation planes.",
            arabicTranslation = "تُرتِّب الحرارة الشديدة والضغط الموجّه رقائق الميكا في مستويات تورّق لامعة.",
            pronunciationTip = "انطق mica بـ /ˈmaɪkə/ و fo-li-A-tion بـ /ˌfoʊliˈeɪʃən/."
        ),
        ShadowingTrackEntity(
            id = "sh_geo_13",
            title = "Hydrothermal Mineral Veins",
            category = "Geology",
            level = "B2",
            englishText = "Superheated fluids circulating through fractures precipitate rich veins of quartz and copper.",
            arabicTranslation = "تُرسب السوائل فائقة السخونة المتدفقة عبر الشقوق عروقاً غنية بالكوارتز والنحاس.",
            pronunciationTip = "نَبِّر المقطع الثاني في pre-CIP-i-tate كفعل /prɪˈsɪpɪteɪt/."
        ),
        ShadowingTrackEntity(
            id = "sh_geo_14",
            title = "Stratigraphic Unconformity",
            category = "Geology",
            level = "C1",
            englishText = "An angular unconformity represents millions of years of erosion missing from the rock record.",
            arabicTranslation = "يمثّل عدم التوافق الزاوي ملايين السنين من التعرية المفقودة من السجل الصخري.",
            pronunciationTip = "قسّم un-con-FOR-mi-ty لمقاطع متوازنة وانطق erosion بـ /ɪˈroʊʒən/."
        ),
        ShadowingTrackEntity(
            id = "sh_geo_15",
            title = "Porphyritic Volcanic Texture",
            category = "Geology",
            level = "C1",
            englishText = "A porphyritic texture indicates two distinct stages of cooling during magma ascent.",
            arabicTranslation = "يشير النسيج البورفيري إلى مرحلتين متميزتين من التبريد أثناء صعود الصهارة.",
            pronunciationTip = "انطق por-phy-RIT-ic بـ /ˌpɔːrfəˈrɪtɪk/ و ascent بـ /əˈsɛnt/."
        ),
        ShadowingTrackEntity(
            id = "sh_geo_16",
            title = "Seismic P-Waves and S-Waves",
            category = "Geology",
            level = "C1",
            englishText = "Because shear waves cannot travel through liquid, seismologists proved the outer core is molten.",
            arabicTranslation = "لأن الموجات القصّية لا تنتقل عبر السوائل، أثبت علماء الزلازل أن اللب الخارجي منصهر.",
            pronunciationTip = "انطق seis-MOL-o-gists بـ /saɪzˈmɒlədʒɪsts/ ببطء ثم سرعة طبيعية."
        ),
        ShadowingTrackEntity(
            id = "sh_geo_17",
            title = "Ophiolite Crustal Sequence",
            category = "Geology",
            level = "C1",
            englishText = "Ophiolite complexes preserve complete slices of ancient oceanic lithosphere thrust onto land.",
            arabicTranslation = "تحفظ معقدات الأوفيوليت شرائح كاملة من الغلاف الصخري المحيطي القديم المدفوع فوق اليابسة.",
            pronunciationTip = "انطق ophiolite بـ /ˈɒfiəlaɪt/ و lithosphere بـ /ˈlɪθəsfɪər/."
        ),
        ShadowingTrackEntity(
            id = "sh_geo_18",
            title = "Radiometric Zircon Dating",
            category = "Geology",
            level = "C1",
            englishText = "Uranium-lead ratios trapped inside microscopic zircon crystals date Earth's oldest continental crust.",
            arabicTranslation = "تُؤرِّخ نسب اليورانيوم والرصاص المحبوسة داخل بلورات الزركون المجهرية أقدم قشرة قارية للأرض.",
            pronunciationTip = "انطق lead هنا بمعنى الرصاص /lɛd/ وليس الفعل /liːd/!"
        ),
        ShadowingTrackEntity(
            id = "sh_geo_19",
            title = "Karst Cave Dissolution",
            category = "Geology",
            level = "C2",
            englishText = "Slightly acidic groundwater gradually dissolves fractured carbonate bedrock to sculpt vast karst caverns.",
            arabicTranslation = "تُذيب المياه الجوفية الحمضية قليلاً صخور الكربونات المتشققة تدريجياً لتنحت كهوفاً كارستية شاسعة.",
            pronunciationTip = "انطق dissolves بـ /dɪˈzɒlvz/ واربط vast karst caverns بوضوح."
        ),
        ShadowingTrackEntity(
            id = "sh_geo_20",
            title = "Petrographic Thin Section",
            category = "Geology",
            level = "C2",
            englishText = "Under cross-polarized light, a thirty-micron thin section reveals diagnostic birefringence in olivine grains.",
            arabicTranslation = "تحت الضوء المستقطب المتقاطع، تكشف شريحة صخرية بسمك 30 ميكرون عن الانكسار المزدوج المميز لحبيبات الأوليفين.",
            pronunciationTip = "انطق bi-re-FRIN-gence بـ /ˌbaɪrɪˈfrɪndʒəns/ و olivine بـ /ˈɒlɪviːn/."
        )
    )
}

/**
 * Repository wrapping ShadowingDatabase (Room) with Vault JSON serialization & online expansion.
 */
class ShadowingRepository(context: Context) {
    private val db = ShadowingDatabase.getInstance(context.applicationContext)
    private val dao = db.shadowingDao()

    fun observeAll(): Flow<List<ShadowingTrackEntity>> = dao.observeAll()

    fun observeByCategory(category: String): Flow<List<ShadowingTrackEntity>> =
        dao.observeByCategory(category)

    suspend fun getAllOnce(): List<ShadowingTrackEntity> = withContext(Dispatchers.IO) {
        dao.getAllOnce()
    }

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        if (dao.getCount() < 60) {
            val existingIds = dao.getAllOnce().map { it.id }.toSet()
            val missing = ShadowingSeedProvider.buildSeedTracks().filter { it.id !in existingIds }
            if (missing.isNotEmpty()) {
                dao.upsertAll(missing)
            }
        }
    }

    suspend fun upsertAll(items: List<ShadowingTrackEntity>) = withContext(Dispatchers.IO) {
        if (items.isNotEmpty()) dao.upsertAll(items)
    }

    suspend fun updateMastery(id: String, newScore: Int) = withContext(Dispatchers.IO) {
        val current = dao.getAllOnce().firstOrNull { it.id == id }
        val best = maxOf(current?.masteryScore ?: 0, newScore.coerceIn(0, 100))
        dao.updateMastery(id, best)
    }

    suspend fun exportToVaultJson(): JSONArray = withContext(Dispatchers.IO) {
        val arr = JSONArray()
        dao.getAllOnce().forEach { t ->
            arr.put(
                JSONObject().apply {
                    put("id", t.id)
                    put("title", t.title)
                    put("category", t.category)
                    put("level", t.level)
                    put("englishText", t.englishText)
                    put("arabicTranslation", t.arabicTranslation)
                    put("pronunciationTip", t.pronunciationTip)
                    put("masteryScore", t.masteryScore)
                    put("createdAt", t.createdAt)
                }
            )
        }
        arr
    }

    suspend fun restoreFromVaultJson(arr: JSONArray): Int = withContext(Dispatchers.IO) {
        val restored = mutableListOf<ShadowingTrackEntity>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id = o.optString("id")
            val english = o.optString("englishText")
            if (id.isNotBlank() && english.isNotBlank()) {
                restored.add(
                    ShadowingTrackEntity(
                        id = id,
                        title = o.optString("title", "Shadowing Track"),
                        category = o.optString("category", "Daily"),
                        level = o.optString("level", "B1"),
                        englishText = english,
                        arabicTranslation = o.optString("arabicTranslation", ""),
                        pronunciationTip = o.optString("pronunciationTip", ""),
                        masteryScore = o.optInt("masteryScore", 0),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
        }
        if (restored.isNotEmpty()) {
            dao.upsertAll(restored)
        }
        restored.size
    }
}

data class ShadowingExpansionResult(
    val addedCount: Int,
    val message: String
)

/**
 * Expands the Shadowing Room database on demand when online by fetching real excerpts from:
 * 1) Wikipedia REST Summary API (Geology & Academic topics)
 * 2) Gutendex Public Domain API (Mystery & Classic stories)
 * Splits them into crisp shadowing sentences, translates them into Arabic via TranslationEngineManager,
 * saves them into Room, and returns them so the caller immediately syncs to Documents/FluentPath_Vault/.
 */
object ShadowingDatabaseExpander {

    private val wikipediaCatalog: List<Triple<String, String, String>> = listOf(
        Triple("Malachite", "Geology", "B2"),
        Triple("Obsidian", "Geology", "B1"),
        Triple("Amethyst", "Geology", "B1"),
        Triple("Plate_tectonics", "Geology", "B2"),
        Triple("Hydrothermal_vent", "Geology", "C1"),
        Triple("Rift_valley", "Geology", "B2"),
        Triple("Forensic_science", "Mystery", "B2"),
        Triple("Cryptography", "Academic", "C1"),
        Triple("Cognitive_science", "Academic", "C1"),
        Triple("Paleontology", "Geology", "B2"),
        Triple("Geothermal_energy", "Academic", "B2"),
        Triple("Tectonic_uplift", "Geology", "C1"),
        Triple("Archaeology", "Academic", "B2"),
        Triple("Astrophysics", "Academic", "C1")
    )

    suspend fun expandOnline(
        shadowingRepo: ShadowingRepository,
        translationManager: TranslationEngineManager,
        settings: AppSettings,
        maxNewTracks: Int = 6
    ): ShadowingExpansionResult = withContext(Dispatchers.IO) {
        val existingIds = shadowingRepo.getAllOnce().map { it.id }.toSet()
        val added = mutableListOf<ShadowingTrackEntity>()

        // 1. Fetch Wikipedia Geology / Academic / Mystery articles
        for ((topic, category, level) in wikipediaCatalog) {
            if (added.size >= maxNewTracks) break
            val trackId = "sh_wiki_${topic.lowercase(Locale.US)}"
            if (trackId in existingIds) continue

            val extract = fetchWikipediaSummary(topic) ?: continue
            val candidateSentence = AudioSpeechManager.splitIntoSentences(extract)
                .firstOrNull { s -> s.length in 55..175 && !s.contains("may refer to", true) }
                ?: continue

            val arabic = translateToArabicBestEffort(
                sentence = candidateSentence,
                translationManager = translationManager,
                settings = settings,
                fallbackTopic = topic.replace('_', ' ')
            )
            val displayTitle = topic.replace('_', ' ')
            added.add(
                ShadowingTrackEntity(
                    id = trackId,
                    title = "$displayTitle (Wikipedia)",
                    category = category,
                    level = level,
                    englishText = candidateSentence,
                    arabicTranslation = arabic,
                    pronunciationTip = buildPronunciationTip(candidateSentence, category),
                    masteryScore = 0,
                    createdAt = System.currentTimeMillis()
                )
            )
        }

        // 2. Fetch Mystery/Classic story lines from Gutendex API if room left
        if (added.size < maxNewTracks) {
            val gutenTracks = fetchGutendexShadowingTracks(
                existingIds = existingIds + added.map { it.id },
                remaining = maxNewTracks - added.size,
                translationManager = translationManager,
                settings = settings
            )
            added.addAll(gutenTracks)
        }

        if (added.isNotEmpty()) {
            shadowingRepo.upsertAll(added)
            ShadowingExpansionResult(
                addedCount = added.size,
                message = "✅ تمت إضافة ${added.size} مقطع Shadowing جديد من Wikipedia و Gutendex وحفظها في خزينة الهاتف الدائمة!"
            )
        } else {
            ShadowingExpansionResult(
                addedCount = 0,
                message = "تعذّر جلب مقاطع جديدة حالياً — تحقق من اتصال الإنترنت أو أن جميع المقاطع المتاحة مضافة بالفعل."
            )
        }
    }

    private suspend fun translateToArabicBestEffort(
        sentence: String,
        translationManager: TranslationEngineManager,
        settings: AppSettings,
        fallbackTopic: String
    ): String {
        val preferred = TranslationEngineType.fromId(settings.translationEngine)
        val firstTry = runCatching {
            translationManager.translate(
                text = sentence,
                sourceLang = TranslationLang.ENGLISH,
                targetLang = TranslationLang.ARABIC,
                engineType = preferred,
                settings = settings
            )
        }.getOrNull()?.getOrNull()

        if (!firstTry.isNullOrBlank() && firstTry != sentence) {
            return firstTry.trim()
        }

        val geminiFallback = runCatching {
            translationManager.translate(
                text = sentence,
                sourceLang = TranslationLang.ENGLISH,
                targetLang = TranslationLang.ARABIC,
                engineType = TranslationEngineType.GEMINI,
                settings = settings
            )
        }.getOrNull()?.getOrNull()

        if (!geminiFallback.isNullOrBlank() && geminiFallback != sentence) {
            return geminiFallback.trim()
        }

        return "مقطع تدريبي أصلي حول «$fallbackTopic» — اضغط على أي كلمة بالأعلى لمعرفة معناها الفوري ونطقها."
    }

    private fun buildPronunciationTip(sentence: String, category: String): String {
        val longWords = sentence.split(Regex("\\s+"))
            .map { it.replace(Regex("[^A-Za-z-]"), "") }
            .filter { it.length >= 8 }
            .distinct()
            .take(2)
        return if (longWords.isNotEmpty()) {
            "ركّز على النبر الصوتي الواضح في: ${longWords.joinToString(" و ")}، ثم اربط الكلمات القصيرة بإيقاع طبيعي ($category)."
        } else {
            "استمع أولاً بسرعة 0.75x ثم قلد النغمة والإيقاع المتصل للجملة كاملة ($category)."
        }
    }

    private fun fetchWikipediaSummary(topic: String): String? {
        return try {
            val encoded = URLEncoder.encode(topic, "UTF-8")
            val url = URL("https://en.wikipedia.org/api/rest_v1/page/summary/$encoded")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 9_000
                readTimeout = 9_000
                setRequestProperty("User-Agent", "FluentPathAndroid/1.0")
            }
            if (conn.responseCode !in 200..299) {
                conn.disconnect()
                return null
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            JSONObject(body).optString("extract").takeIf { it.isNotBlank() }
        } catch (e: Exception) {
            Log.w(SHADOW_TAG, "Wikipedia fetch failed for $topic: ${e.message}")
            null
        }
    }

    private suspend fun fetchGutendexShadowingTracks(
        existingIds: Set<String>,
        remaining: Int,
        translationManager: TranslationEngineManager,
        settings: AppSettings
    ): List<ShadowingTrackEntity> {
        val results = mutableListOf<ShadowingTrackEntity>()
        try {
            val url = URL("https://gutendex.com/books/?topic=detective&languages=en")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("User-Agent", "FluentPathAndroid/1.0")
            }
            if (conn.responseCode !in 200..299) {
                conn.disconnect()
                return emptyList()
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            val arr = JSONObject(body).optJSONArray("results") ?: return emptyList()

            for (i in 0 until arr.length()) {
                if (results.size >= remaining) break
                val book = arr.optJSONObject(i) ?: continue
                val bookId = book.optInt("id", i)
                val trackId = "sh_guten_$bookId"
                if (trackId in existingIds) continue

                val title = book.optString("title").take(46).ifBlank { "Classic Mystery" }
                val summaries = book.optJSONArray("summaries")
                val rawSummary = summaries?.optString(0).orEmpty()
                val sentence = AudioSpeechManager.splitIntoSentences(rawSummary)
                    .firstOrNull { s -> s.length in 55..175 }
                    ?: continue

                val arabic = translateToArabicBestEffort(
                    sentence = sentence,
                    translationManager = translationManager,
                    settings = settings,
                    fallbackTopic = title
                )
                results.add(
                    ShadowingTrackEntity(
                        id = trackId,
                        title = "$title (Gutendex)",
                        category = "Mystery",
                        level = "B2",
                        englishText = sentence,
                        arabicTranslation = arabic,
                        pronunciationTip = buildPronunciationTip(sentence, "Mystery"),
                        masteryScore = 0,
                        createdAt = System.currentTimeMillis()
                    )
                )
            }
        } catch (e: Exception) {
            Log.w(SHADOW_TAG, "Gutendex shadowing fetch failed: ${e.message}")
        }
        return results
    }
}
