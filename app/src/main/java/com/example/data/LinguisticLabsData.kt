package com.example.data

import java.util.Locale

data class IpaSoundItem(
    val symbol: String,
    val category: String, // Monophthongs, Diphthongs, Consonants
    val speakCue: String,
    val arabicGuide: String,
    val examples: List<String>
)

data class ConfusablePairItem(
    val id: String,
    val titleEn: String,
    val titleAr: String,
    val ruleEn: String,
    val ruleAr: String,
    val examples: List<Pair<String, String>>,
    val quizQuestion: String,
    val quizOptions: List<String>,
    val answerIndex: Int,
    val quizTipAr: String
)

data class DictationItem(
    val id: String,
    val level: CefrLevel,
    val sentence: String,
    val arabicHint: String
)

enum class WordDiffStatus { EXACT, TYPO, MISSING }

data class DictationWordDiff(
    val expected: String,
    val typed: String,
    val status: WordDiffStatus
)

enum class SyntaxRole(val labelEn: String, val labelAr: String) {
    SUBJECT("Subject", "الفاعل"),
    VERB("Verb", "الفعل"),
    OBJECT("Object", "المفعول به"),
    PREPOSITIONAL("Prepositional Phrase", "جار ومجرور"),
    CLAUSE("Clause / Connector", "جملة / رابط"),
    MODIFIER("Modifier / Adverb", "صفة / ظرف")
}

data class SyntaxSegment(
    val text: String,
    val role: SyntaxRole,
    val explanationArabic: String
)

object LinguisticLabsData {

    // Full 44-Sound IPA Phonetic Chart (12 Monophthongs + 8 Diphthongs + 24 Consonants)
    val ipaSounds44: List<IpaSoundItem> = listOf(
        // 12 Monophthongs (Vowels)
        IpaSoundItem("/iː/", "Monophthongs", "sheep", "كسرة طويلة مشدودة؛ ابتسم قليلاً وارفع مقدمة اللسان عالياً.", listOf("sheep", "see", "believe")),
        IpaSoundItem("/ɪ/", "Monophthongs", "ship", "كسرة قصيرة سريعة ومسترخية؛ أقصر وأخف من /iː/.", listOf("ship", "sit", "busy")),
        IpaSoundItem("/ʊ/", "Monophthongs", "good", "ضمة قصيرة خفيفة مع استدارة بسيطة للشفتين.", listOf("good", "book", "put")),
        IpaSoundItem("/uː/", "Monophthongs", "food", "ضمة طويلة واضحة مع استدارة قوية للشفتين للأمام.", listOf("food", "blue", "true")),
        IpaSoundItem("/e/", "Monophthongs", "bed", "صوت بين الفتحة والكسرة، قصير وواضح بفم مفتوح قليلاً.", listOf("bed", "head", "friend")),
        IpaSoundItem("/ə/", "Monophthongs", "about", "صوت الشوا (Schwa) الأكثر شيوعاً؛ صوت مسترخٍ جداً وسريع في المقاطع غير المشددة.", listOf("about", "teacher", "support")),
        IpaSoundItem("/ɜː/", "Monophthongs", "bird", "صوت متوسط طويل مع استرخاء الفم ورفع خفيف لوسط اللسان.", listOf("bird", "work", "learn")),
        IpaSoundItem("/ɔː/", "Monophthongs", "law", "صوت طويل بين الألف والواو مع استدارة الشفتين.", listOf("law", "more", "thought")),
        IpaSoundItem("/æ/", "Monophthongs", "cat", "فتحة عريضة مفتوحة؛ أنزل الفك السفلي وافتح الفم بوضوح.", listOf("cat", "map", "hand")),
        IpaSoundItem("/ʌ/", "Monophthongs", "cup", "فتحة قصيرة من وسط الفم تشبه الفتحة السريعة دون إمالة.", listOf("cup", "love", "study")),
        IpaSoundItem("/ɑː/", "Monophthongs", "car", "ألف مفخمة طويلة من مؤخرة الفم مع فتح الفك جيداً.", listOf("car", "father", "start")),
        IpaSoundItem("/ɒ/", "Monophthongs", "hot", "صوت قصير مفخم مع استدارة خفيفة للشفتين في النطق البريطاني.", listOf("hot", "stop", "rock")),

        // 8 Diphthongs
        IpaSoundItem("/ɪə/", "Diphthongs", "near", "انزلاق سلس من الكسرة القصيرة /ɪ/ إلى الشوا /ə/.", listOf("near", "clear", "here")),
        IpaSoundItem("/eɪ/", "Diphthongs", "day", "انزلاق من /e/ إلى /ɪ/ مثل كلمة say و make.", listOf("day", "make", "rain")),
        IpaSoundItem("/ʊə/", "Diphthongs", "tour", "انزلاق من الضمة القصيرة /ʊ/ إلى الشوا /ə/.", listOf("tour", "pure", "cure")),
        IpaSoundItem("/ɔɪ/", "Diphthongs", "boy", "انزلاق من /ɔ/ إلى /ɪ/ مثل صوت (أوي).", listOf("boy", "oil", "voice")),
        IpaSoundItem("/əʊ/", "Diphthongs", "go", "انزلاق من وسط الفم /ə/ إلى استدارة الشفتين /ʊ/.", listOf("go", "home", "stone")),
        IpaSoundItem("/eə/", "Diphthongs", "air", "انزلاق من /e/ إلى الشوا /ə/ مع فم مفتوح قليلاً.", listOf("air", "care", "where")),
        IpaSoundItem("/aɪ/", "Diphthongs", "time", "انزلاق من الفتحة /a/ إلى الكسرة /ɪ/ مثل (آي).", listOf("time", "light", "mine")),
        IpaSoundItem("/aʊ/", "Diphthongs", "now", "انزلاق من الفتحة /a/ إلى الضمة /ʊ/ مثل (آو).", listOf("now", "sound", "house")),

        // 24 Consonants
        IpaSoundItem("/p/", "Consonants", "pen", "مهموس انفجاري بدفعة هواء قوية من الشفتين — انتبه لتمييزه عن /b/!", listOf("pen", "paper", "map")),
        IpaSoundItem("/b/", "Consonants", "book", "مجهور (مع اهتزاز الأحبال الصوتية) من الشفتين مثل الباء العربية.", listOf("book", "big", "job")),
        IpaSoundItem("/t/", "Consonants", "time", "مهموس من طرف اللسان واللثة العليا مع دفعة هواء خفيفة.", listOf("time", "table", "water")),
        IpaSoundItem("/d/", "Consonants", "day", "مجهور من طرف اللسان واللثة العليا مثل الدال العربية.", listOf("day", "deep", "data")),
        IpaSoundItem("/tʃ/", "Consonants", "chair", "صوت مركب مهموس (تش) كما في chair و check.", listOf("chair", "check", "watch")),
        IpaSoundItem("/dʒ/", "Consonants", "job", "صوت مركب مجهور (دج / الجيم المعطشة) كما في geology.", listOf("job", "geology", "bridge")),
        IpaSoundItem("/k/", "Consonants", "key", "مهموس من مؤخرة اللسان والحنك الرخو مع نفس خفيف.", listOf("key", "core", "rock")),
        IpaSoundItem("/ɡ/", "Consonants", "go", "مجهور مثل الجيم القاهرية من مؤخرة اللسان.", listOf("go", "gas", "gold")),
        IpaSoundItem("/f/", "Consonants", "fast", "مهموس بملامسة الأسنان العليا للشفة السفلى مثل الفاء.", listOf("fast", "fault", "safe")),
        IpaSoundItem("/v/", "Consonants", "voice", "مجهور بنفس مخرج الفاء مع اهتزاز واضح للأحبال الصوتية — لا تنطقه /f/!", listOf("voice", "very", "wave")),
        IpaSoundItem("/θ/", "Consonants", "think", "مهموس بوضع طرف اللسان بين الأسنان مثل حرف الثاء العربية.", listOf("think", "depth", "earth")),
        IpaSoundItem("/ð/", "Consonants", "this", "مجهور بوضع طرف اللسان بين الأسنان مثل حرف الذال العربية.", listOf("this", "weather", "smooth")),
        IpaSoundItem("/s/", "Consonants", "sun", "مهموس صفيري مثل السين العربية.", listOf("sun", "seismic", "sand")),
        IpaSoundItem("/z/", "Consonants", "zero", "مجهور صفيري مثل الزاي العربية مع اهتزاز الحنجرة.", listOf("zero", "zone", "easy")),
        IpaSoundItem("/ʃ/", "Consonants", "she", "مهموس من وسط اللسان مع استدارة خفيفة للشفتين مثل الشين.", listOf("she", "shale", "ocean")),
        IpaSoundItem("/ʒ/", "Consonants", "vision", "مجهور ناعم من مخرج الشين مثل الجيم الشامية في measure.", listOf("vision", "measure", "usual")),
        IpaSoundItem("/m/", "Consonants", "map", "أنفي مجهور بإغلاق الشفتين مثل الميم العربية.", listOf("map", "mineral", "time")),
        IpaSoundItem("/n/", "Consonants", "name", "أنفي مجهور من طرف اللسان واللثة مثل النون العربية.", listOf("name", "normal", "basin")),
        IpaSoundItem("/ŋ/", "Consonants", "sing", "أنفي خلفي بدون نطق /ɡ/ صريحة في آخر -ing.", listOf("sing", "logging", "mining")),
        IpaSoundItem("/h/", "Consonants", "hat", "مهموس حنجري خفيف مثل الهاء العربية.", listOf("hat", "horizon", "heat")),
        IpaSoundItem("/l/", "Consonants", "light", "جانبي بطرف اللسان على اللثة (مرقق في البداية ومفخم قليلاً في النهاية).", listOf("light", "log", "oil")),
        IpaSoundItem("/r/", "Consonants", "red", "الراء الإنجليزية بلف طرف اللسان للخلف دون لمس سقف الحلق!", listOf("red", "rock", "river")),
        IpaSoundItem("/w/", "Consonants", "water", "بضم الشفتين كالدائرة ثم فتحهما بسرعة مثل الواو.", listOf("water", "well", "wave")),
        IpaSoundItem("/j/", "Consonants", "yes", "برفع وسط اللسان نحو الحنك الصلب مثل الياء العربية.", listOf("yes", "year", "yellow"))
    )

    val confusableWords: List<ConfusablePairItem> = listOf(
        ConfusablePairItem(
            id = "make_do",
            titleEn = "Make vs. Do",
            titleAr = "الفرق بين Make و Do",
            ruleEn = "Use MAKE for creating, producing, or decisions (make a plan, make a mistake). Use DO for tasks, jobs, and general activities (do homework, do research).",
            ruleAr = "نستخدم Make للإنشاء والصناعة والقرارات (make a decision / make a mistake)، بينما نستخدم Do للمهام والواجبات والأنشطة (do homework / do a survey).",
            examples = listOf(
                "We made a detailed seismic map." to "صنعنا/أعددنا خريطة سيزمية مفصلة.",
                "She did a thorough literature review." to "قامت بمراجعة علمية دقيقة."
            ),
            quizQuestion = "Before drilling, the team must ___ a final decision.",
            quizOptions = listOf("do", "make", "take"),
            answerIndex = 1,
            quizTipAr = "التعبير الصحيح هو make a decision (يتخذ قراراً)."
        ),
        ConfusablePairItem(
            id = "say_tell",
            titleEn = "Say vs. Tell",
            titleAr = "الفرق بين Say و Tell",
            ruleEn = "TELL requires a personal object directly after it (tell me, tell the team). SAY focuses on the words spoken (say that..., say to me).",
            ruleAr = "الفعل Tell يتبعه الشخص المخاطَب مباشرة بدون to (tell me / tell her)، أما Say فيركز على الكلام نفسه أو يتبعه to قبل الشخص.",
            examples = listOf(
                "He told the manager about the delay." to "أخبر المدير عن التأخير.",
                "She said that the meeting starts at nine." to "قالت إن الاجتماع يبدأ في التاسعة."
            ),
            quizQuestion = "Could you please ___ me how to calculate porosity?",
            quizOptions = listOf("say", "tell", "speak"),
            answerIndex = 1,
            quizTipAr = "لوجود الضمير me مباشرة بعد الفعل نستخدم tell me."
        ),
        ConfusablePairItem(
            id = "in_on_at",
            titleEn = "In vs. On vs. At",
            titleAr = "حروف الجر للزمان والمكان (In / On / At)",
            ruleEn = "AT = exact point/time (at 7 PM, at the station). ON = days/dates/surfaces (on Monday, on the table). IN = enclosed spaces/months/years (in 2026, in Cairo).",
            ruleAr = "At للساعة المحددة والنقطة الدقيقة، On للأيام والتواريخ والأسطح، In للشهور والسنوات والمدن والأماكن المغلقة.",
            examples = listOf(
                "The briefing is at 9:30 AM on Tuesday in Cairo." to "الإحاطة في التاسعة والنصف يوم الثلاثاء في القاهرة.",
                "The report is on your desk." to "التقرير على مكتبك."
            ),
            quizQuestion = "Our field trip begins ___ Monday morning ___ 6:00 AM.",
            quizOptions = listOf("in / on", "on / at", "at / in"),
            answerIndex = 1,
            quizTipAr = "نستخدم on قبل أيام الأسبوع (on Monday) و at قبل الساعة المحددة (at 6:00 AM)."
        ),
        ConfusablePairItem(
            id = "borrow_lend",
            titleEn = "Borrow vs. Lend",
            titleAr = "الفرق بين Borrow (يستعير) و Lend (يُقرض)",
            ruleEn = "BORROW = take temporarily FROM someone. LEND = give temporarily TO someone.",
            ruleAr = "Borrow تعني يأخذ/يستعير من شخص (borrow from)، أما Lend فتعني يُعير/يُقرض لشخص (lend to).",
            examples = listOf(
                "Can I borrow your Brunton compass?" to "هل يمكنني استعارة بوصلة برانتون الخاصة بك؟",
                "I can lend you my geology handbook." to "يمكنني إعارتك كتاب القواعد الجيولوجية الخاص بي."
            ),
            quizQuestion = "Would you ___ me your charger for an hour?",
            quizOptions = listOf("borrow", "lend", "rent"),
            answerIndex = 1,
            quizTipAr = "المتحدث يطلب من الشخص أن يُعيره الشاحن، لذا نستخدم lend me."
        ),
        ConfusablePairItem(
            id = "listen_hear",
            titleEn = "Listen vs. Hear",
            titleAr = "الفرق بين Listen (ينصت) و Hear (يسمع)",
            ruleEn = "HEAR is passive/unintentional perception of sound. LISTEN (to) is intentional, focused attention.",
            ruleAr = "Hear تعني السماع العفوي دون قصد، أما Listen to فتعني الإنصات والتركيز المتعمد.",
            examples = listOf(
                "Did you hear that thunder outside?" to "هل سمعت صوت الرعد بالخارج؟",
                "I listen to English podcasts every commute." to "أنصت لبودكاست إنجليزي في كل مشوار."
            ),
            quizQuestion = "Please ___ carefully to the pronunciation of each word.",
            quizOptions = listOf("hear", "listen", "sound"),
            answerIndex = 1,
            quizTipAr = "الإنصات المتعمد يأخذ listen to."
        ),
        ConfusablePairItem(
            id = "remember_remind",
            titleEn = "Remember vs. Remind",
            titleAr = "الفرق بين Remember (يتذكر) و Remind (يُذكّر)",
            ruleEn = "REMEMBER = recall something yourself. REMIND = cause someone else to remember.",
            ruleAr = "Remember أن تتذكر بنفسك، أما Remind فأن يُذكّرك شخص أو شيء بأمر ما.",
            examples = listOf(
                "I remember the formula for acoustic impedance." to "أتذكر معادلة المعاوقة الصوتية.",
                "Please remind me to export my progress tonight." to "من فضلك ذكّرني بتصدير تقدمي الليلة."
            ),
            quizQuestion = "That diagram ___ me of the salt dome we studied yesterday.",
            quizOptions = listOf("remembers", "reminds", "recalls"),
            answerIndex = 1,
            quizTipAr = "المخطط يُذكّرني بشيء، لذا نستخدم reminds me of."
        ),
        ConfusablePairItem(
            id = "affect_effect",
            titleEn = "Affect vs. Effect",
            titleAr = "الفرق بين Affect (يؤثر) و Effect (أثر/نتيجة)",
            ruleEn = "AFFECT is usually a verb meaning to influence. EFFECT is usually a noun meaning the result.",
            ruleAr = "Affect غالباً فعل بمعنى يؤثر على، أما Effect فغالباً اسم بمعنى التأثير أو النتيجة.",
            examples = listOf(
                "Clay minerals strongly affect resistivity logs." to "تؤثر معادن الطين بقوة على تسجيلات المقاومة.",
                "The gas effect causes a neutron-density crossover." to "يسبب تأثير الغاز تقاطع النيوترون والكثافة."
            ),
            quizQuestion = "High temperature can ___ the accuracy of field sensors.",
            quizOptions = listOf("effect", "affect", "effective"),
            answerIndex = 1,
            quizTipAr = "نحتاج فعلاً بعد can بمعنى يؤثر، لذا نختار affect."
        ),
        ConfusablePairItem(
            id = "win_beat",
            titleEn = "Win vs. Beat",
            titleAr = "الفرق بين Win (يفوز بـ) و Beat (يهزم)",
            ruleEn = "You WIN a prize, match, or competition. You BEAT a person, opponent, or record.",
            ruleAr = "نستخدم Win مع الجائزة أو المباراة، ونستخدم Beat مع المنافس أو الرقم القياسي.",
            examples = listOf(
                "She won first prize in the geoscience competition." to "فازت بالجائزة الأولى في مسابقة علوم الأرض.",
                "I beat my previous Word Blitz high score!" to "حطمت رقمي القياسي السابق في تحدي السرعة!"
            ),
            quizQuestion = "Try to ___ your previous pronunciation score!",
            quizOptions = listOf("win", "beat", "earn"),
            answerIndex = 1,
            quizTipAr = "للتفوق على نتيجة سابقة أو خصم نستخدم beat."
        )
    )

    val dictationSentences: List<DictationItem> = listOf(
        DictationItem("d1", CefrLevel.A1, "I study English every morning before work.", "أدرس الإنجليزية كل صباح قبل العمل."),
        DictationItem("d2", CefrLevel.A1, "Could you please repeat that sentence slowly?", "هل يمكنك تكرار تلك الجملة ببطء من فضلك؟"),
        DictationItem("d3", CefrLevel.A2, "She has lived in Cairo for five years.", "عاشت في القاهرة لمدة خمس سنوات."),
        DictationItem("d4", CefrLevel.A2, "We should check the weather before the field trip.", "يجب أن نتحقق من الطقس قبل الرحلة الميدانية."),
        DictationItem("d5", CefrLevel.B1, "Consistent daily habits build lasting confidence in speaking.", "العادات اليومية المستمرة تبني ثقة دائمة في التحدث."),
        DictationItem("d6", CefrLevel.B1, "If I had more time, I would read another chapter.", "لو كان لدي وقت أكثر، لقرأت فصلاً آخر."),
        DictationItem("d7", CefrLevel.B2, "Seismic reflection data helps geophysicists map deep subsurface structures.", "بيانات الانعكاس السيزمي تساعد الجيوفيزيائيين في رسم التراكيب العميقة."),
        DictationItem("d8", CefrLevel.B2, "Although the problem seemed difficult, the team solved it quickly.", "رغم أن المشكلة بدت صعبة، حلها الفريق بسرعة."),
        DictationItem("d9", CefrLevel.C1, "Not only did the reservoir show high porosity, but it also had excellent permeability.", "لم يُظهر المكمن مسامية عالية فحسب، بل تمتع أيضاً بنفاذية ممتازة."),
        DictationItem("d10", CefrLevel.C2, "Had we calibrated the velocity model earlier, the depth conversion would have been exact.", "لو كنا عايرنا نموذج السرعات مبكراً، لكان التحويل للعمق دقيقاً تماماً.")
    )

    fun evaluateDictation(expected: String, typed: String): Pair<Int, List<DictationWordDiff>> {
        val expTokens = expected.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        val typedTokens = typed.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (expTokens.isEmpty()) return Pair(0, emptyList())

        fun clean(w: String) = w.lowercase(Locale.US).replace(Regex("[^a-z0-9']"), "")

        val diffs = expTokens.mapIndexed { idx, expWord ->
            val typedWord = typedTokens.getOrNull(idx).orEmpty()
            val cExp = clean(expWord)
            val cTyp = clean(typedWord)
            val status = when {
                cTyp.isEmpty() -> WordDiffStatus.MISSING
                cExp == cTyp -> WordDiffStatus.EXACT
                else -> WordDiffStatus.TYPO
            }
            DictationWordDiff(expected = expWord, typed = typedWord, status = status)
        }
        val exactCount = diffs.count { it.status == WordDiffStatus.EXACT }
        val score = ((exactCount.toFloat() / expTokens.size.toFloat()) * 100f).toInt().coerceIn(0, 100)
        return Pair(score, diffs)
    }

    // Fast Offline Heuristic Sentence Structure Color-Coder (fallback when offline or instant preview)
    fun analyzeSentenceLocally(sentence: String): List<SyntaxSegment> {
        val cleaned = sentence.trim()
        if (cleaned.isBlank()) return emptyList()
        val prepositions = setOf("in", "on", "at", "to", "from", "with", "for", "by", "about", "under", "over", "into", "through", "during", "before", "after", "between", "beneath", "across")
        val connectors = setOf("and", "but", "because", "although", "if", "when", "while", "that", "which", "who", "where", "so", "however", "therefore")
        val auxiliaries = setOf("is", "are", "was", "were", "be", "been", "am", "have", "has", "had", "do", "does", "did", "will", "would", "can", "could", "should", "may", "might", "must")

        val words = cleaned.split(Regex("\\s+")).filter { it.isNotBlank() }
        val segments = mutableListOf<SyntaxSegment>()
        var i = 0
        var verbSeen = false
        while (i < words.size) {
            val wLower = words[i].lowercase(Locale.US).replace(Regex("[^a-z']"), "")
            when {
                wLower in connectors -> {
                    segments.add(SyntaxSegment(words[i], SyntaxRole.CLAUSE, "أداة ربط تربط بين جملتين أو عبارتين"))
                    verbSeen = false
                    i++
                }
                wLower in prepositions -> {
                    val phrase = mutableListOf(words[i])
                    var j = i + 1
                    while (j < words.size && phrase.size < 4) {
                        val nextLower = words[j].lowercase(Locale.US).replace(Regex("[^a-z']"), "")
                        if (nextLower in prepositions || nextLower in connectors || nextLower in auxiliaries) break
                        phrase.add(words[j])
                        j++
                    }
                    segments.add(SyntaxSegment(phrase.joinToString(" "), SyntaxRole.PREPOSITIONAL, "شبه جملة (جار ومجرور) تحدد المكان أو الزمان أو الطريقة"))
                    i = j
                }
                !verbSeen && (wLower in auxiliaries || wLower.endsWith("ed") || wLower.endsWith("ing") || (i >= 1 && (wLower.endsWith("s") || i == 1))) -> {
                    val verbPhrase = mutableListOf(words[i])
                    if (wLower in auxiliaries && i + 1 < words.size) {
                        verbPhrase.add(words[i + 1])
                        i += 2
                    } else {
                        i++
                    }
                    verbSeen = true
                    segments.add(SyntaxSegment(verbPhrase.joinToString(" "), SyntaxRole.VERB, "الفعل الرئيسي أو المساعد الذي يعبّر عن الحدث والزمن"))
                }
                !verbSeen -> {
                    val subj = mutableListOf(words[i])
                    var j = i + 1
                    while (j < words.size && subj.size < 3) {
                        val nextLower = words[j].lowercase(Locale.US).replace(Regex("[^a-z']"), "")
                        if (nextLower in auxiliaries || nextLower in prepositions || nextLower in connectors || j == 2) break
                        subj.add(words[j])
                        j++
                    }
                    segments.add(SyntaxSegment(subj.joinToString(" "), SyntaxRole.SUBJECT, "الفاعل — من يقوم بالفعل في الجملة"))
                    i = j
                }
                wLower.endsWith("ly") -> {
                    segments.add(SyntaxSegment(words[i], SyntaxRole.MODIFIER, "ظرف يصف كيفية حدوث الفعل"))
                    i++
                }
                else -> {
                    val obj = mutableListOf(words[i])
                    var j = i + 1
                    while (j < words.size && obj.size < 3) {
                        val nextLower = words[j].lowercase(Locale.US).replace(Regex("[^a-z']"), "")
                        if (nextLower in prepositions || nextLower in connectors || nextLower.endsWith("ly")) break
                        obj.add(words[j])
                        j++
                    }
                    segments.add(SyntaxSegment(obj.joinToString(" "), SyntaxRole.OBJECT, "المفعول به أو تكملة الجملة"))
                    i = j
                }
            }
        }
        return segments
    }
}
