package com.example.data

object CurriculumData {

    val lessons: List<LessonItem> = listOf(
        LessonItem(
            id = "a1-1",
            level = CefrLevel.A1,
            title = "Verb To Be & Pronouns",
            arabicTitle = "فعل الكينونة والضمائر",
            arabicExplanation = "نستخدم (am, is, are) للتعريف بالنفس والوصف. مع I نستخدم am، ومع He/She/It نستخدم is، ومع You/We/They نستخدم are.",
            examples = listOf(
                BilingualExample("I am a software engineer.", "أنا مهندس برمجيات."),
                BilingualExample("She is from Cairo.", "هي من القاهرة.")
            ),
            quiz = listOf(
                QuizQuestion(
                    question = "She ___ a talented designer.",
                    options = listOf("am", "is", "are"),
                    answerIndex = 1,
                    arabicExplanation = "نستخدم is مع المفرد الغائب She."
                ),
                QuizQuestion(
                    question = "We ___ ready to learn.",
                    options = listOf("is", "am", "are"),
                    answerIndex = 2,
                    arabicExplanation = "نستخدم are مع الجمع We."
                )
            )
        ),
        LessonItem(
            id = "a1-2",
            level = CefrLevel.A1,
            title = "Present Simple & Routines",
            arabicTitle = "المضارع البسيط والعادات اليومية",
            arabicExplanation = "يُستخدم المضارع البسيط للحقائق والعادات المتكررة. نضيف (s/es) للفعل مع He/She/It، ونستخدم (don't/doesn't) للنفي.",
            examples = listOf(
                BilingualExample("I wake up at 7:00 AM every day.", "أستيقظ الساعة السابعة صباحاً كل يوم."),
                BilingualExample("He works in a modern hospital.", "هو يعمل في مستشفى حديث.")
            ),
            quiz = listOf(
                QuizQuestion(
                    question = "He ___ to the gym every morning.",
                    options = listOf("go", "goes", "going"),
                    answerIndex = 1,
                    arabicExplanation = "مع He نضيف es للفعل go ليصبح goes."
                )
            )
        ),
        LessonItem(
            id = "a2-1",
            level = CefrLevel.A2,
            title = "Past Simple Tense",
            arabicTitle = "الماضي البسيط",
            arabicExplanation = "نستخدم الماضي البسيط لأحداث انتهت في وقت محدد في الماضي. نضيف -ed للأفعال المنتظمة، أما الشاذة فتُحفظ (مثل go -> went).",
            examples = listOf(
                BilingualExample("We visited the museum last Friday.", "زرنا المتحف الجمعة الماضية."),
                BilingualExample("She bought a new laptop yesterday.", "اشترت لابتوب جديد أمس.")
            ),
            quiz = listOf(
                QuizQuestion(
                    question = "They ___ to Alexandria two days ago.",
                    options = listOf("go", "went", "gone"),
                    answerIndex = 1,
                    arabicExplanation = "went هو التصريف الثاني للفعل go."
                )
            )
        ),
        LessonItem(
            id = "a2-2",
            level = CefrLevel.A2,
            title = "Comparatives & Superlatives",
            arabicTitle = "صيغ المقارنة والتفضيل",
            arabicExplanation = "للمقارنة بين اثنين نضيف -er للصفة القصيرة + than، أو more + الصفة الطويلة. للتفضيل نستخدم the + الصفة + -est أو the most.",
            examples = listOf(
                BilingualExample("Python is easier to read than C++.", "لغة بايثون أسهل في القراءة من سي بلس بلس."),
                BilingualExample("This is the most useful course I have taken.", "هذه الدورة هي الأكثر فائدة التي درستها.")
            ),
            quiz = listOf(
                QuizQuestion(
                    question = "This laptop is ___ than my old one.",
                    options = listOf("fast", "faster", "fastest"),
                    answerIndex = 1,
                    arabicExplanation = "وجود than يشير للمقارنة بين شيئين فنستخدم faster."
                )
            )
        ),
        LessonItem(
            id = "b1-1",
            level = CefrLevel.B1,
            title = "Present Perfect vs Past Simple",
            arabicTitle = "المضارع التام والماضي البسيط",
            arabicExplanation = "نستخدم المضارع التام (have/has + P.P) للتجارب دون تحديد وقت، أو لحدث بدأ في الماضي وما زال مستمراً مع (for/since).",
            examples = listOf(
                BilingualExample("I have lived here for five years.", "أعيش هنا منذ خمس سنوات."),
                BilingualExample("Have you ever traveled abroad?", "هل سبق لك السفر للخارج؟")
            ),
            quiz = listOf(
                QuizQuestion(
                    question = "I ___ this movie three times already.",
                    options = listOf("saw", "have seen", "see"),
                    answerIndex = 1,
                    arabicExplanation = "تكرار التجربة بدون وقت محدد يتطلب المضارع التام have seen."
                )
            )
        ),
        LessonItem(
            id = "b1-2",
            level = CefrLevel.B1,
            title = "First & Second Conditionals",
            arabicTitle = "الحالة الشرطية الأولى والثانية",
            arabicExplanation = "الحالة الأولى (If + Present, will + inf) للمواقف المحتملة. الحالة الثانية (If + Past, would + inf) للمواقف التخيّلية في الحاضر.",
            examples = listOf(
                BilingualExample("If you practice daily, your fluency will improve.", "إذا تدربت يومياً، ستتحسن طلاقتك."),
                BilingualExample("If I had more time, I would learn Japanese.", "لو كان لدي وقت أكثر، لتعلمت اليابانية.")
            ),
            quiz = listOf(
                QuizQuestion(
                    question = "If I ___ fluent, I would apply for that global job.",
                    options = listOf("am", "were", "will be"),
                    answerIndex = 1,
                    arabicExplanation = "في الحالة الشرطية الثانية التخيّلية نستخدم were."
                )
            )
        ),
        LessonItem(
            id = "b2-1",
            level = CefrLevel.B2,
            title = "Third Conditional & Passive Voice",
            arabicTitle = "الحالة الشرطية الثالثة والمبني للمجهول",
            arabicExplanation = "الحالة الثالثة (If + had + P.P, would have + P.P) لتخيل عكس الماضي. المبني للمجهول يتكون من (verb to be + P.P).",
            examples = listOf(
                BilingualExample("If we had tested earlier, the build wouldn't have failed.", "لو كنا اختبرنا مبكراً، لما فشل البناء."),
                BilingualExample("The new release was deployed this morning.", "تم نشر الإصدار الجديد هذا الصباح.")
            ),
            quiz = listOf(
                QuizQuestion(
                    question = "If she had studied harder, she ___ the exam.",
                    options = listOf("would pass", "would have passed", "passed"),
                    answerIndex = 1,
                    arabicExplanation = "تخيل نتيجة مختلفة في الماضي يتطلب would have + P.P."
                )
            )
        ),
        LessonItem(
            id = "c1-1",
            level = CefrLevel.C1,
            title = "Negative Inversion for Emphasis",
            arabicTitle = "القلب النحوي للتأكيد البلاغي",
            arabicExplanation = "عند بدء الجملة بظرف نفي مثل (Never, Rarely, Not only) في الأسلوب الرسمي، نقدم الفعل المساعد قبل الفاعل.",
            examples = listOf(
                BilingualExample("Not only did he finish early, but he also helped the team.", "لم ينتهِ مبكراً فحسب، بل ساعد الفريق أيضاً."),
                BilingualExample("Seldom have we seen such remarkable progress.", "نادراً ما رأينا مثل هذا التقدم الملحوظ.")
            ),
            quiz = listOf(
                QuizQuestion(
                    question = "Rarely ___ such dedication in a young engineer.",
                    options = listOf("I have seen", "have I seen", "I saw"),
                    answerIndex = 1,
                    arabicExplanation = "بعد Rarely في بداية الجملة نقدم الفعل المساعد have على الفاعل I."
                )
            )
        ),
        LessonItem(
            id = "c2-1",
            level = CefrLevel.C2,
            title = "Mandative Subjunctive & Clefts",
            arabicTitle = "التراكيب البلاغية المتقدمة",
            arabicExplanation = "بعد أفعال وصفات الضرورة (insist, imperative, vital) متبوعة بـ that، يُستخدم الفعل في المصدر المجرد دون تصريف.",
            examples = listOf(
                BilingualExample("It is imperative that every candidate be evaluated fairly.", "من الضروري أن يُقيَّم كل مرشح بعدالة."),
                BilingualExample("It was consistent curiosity that sparked the breakthrough.", "كان الفضول المستمر هو الذي أشعل شرارة الإنجاز.")
            ),
            quiz = listOf(
                QuizQuestion(
                    question = "The board insisted that the report ___ submitted today.",
                    options = listOf("is", "be", "was"),
                    answerIndex = 1,
                    arabicExplanation = "صيغة Subjunctive بعد insisted that تتطلب المصدر المجرد be."
                )
            )
        )
    )

    val vocabDecks: List<VocabDeck> = listOf(
        VocabDeck(
            id = "deck_a1_a2",
            category = "A1–A2: Everyday Essentials",
            levelRange = "A1–A2",
            words = listOf(
                VocabWord("w1", "Accomplish", "/əˈkɑːm.plɪʃ/", "يُنجز / يُحقق", "You can accomplish anything with consistency.", "A1–A2: Everyday Essentials"),
                VocabWord("w2", "Hesitate", "/ˈhez.ə.teɪt/", "يتردد", "Do not hesitate to ask questions.", "A1–A2: Everyday Essentials"),
                VocabWord("w3", "Reliable", "/rɪˈlaɪ.ə.bəl/", "موثوق / يُعتمد عليه", "She is a reliable teammate.", "A1–A2: Everyday Essentials"),
                VocabWord("w4", "Convenient", "/kənˈviː.ni.ənt/", "مناسب / مريح", "Mobile apps make learning convenient anywhere.", "A1–A2: Everyday Essentials")
            )
        ),
        VocabDeck(
            id = "deck_b1_b2",
            category = "B1–B2: Business & Tech",
            levelRange = "B1–B2",
            words = listOf(
                VocabWord("w5", "Scalable", "/ˈskeɪ.lə.bəl/", "قابل للتوسع", "We built a scalable cloud architecture.", "B1–B2: Business & Tech"),
                VocabWord("w6", "Implement", "/ˈɪm.plə.ment/", "يُنفّذ / يُطبّق", "We will implement the new feature tomorrow.", "B1–B2: Business & Tech"),
                VocabWord("w7", "Negotiate", "/nəˈɡoʊ.ʃi.eɪt/", "يتفاوض", "He knows how to negotiate win-win deals.", "B1–B2: Business & Tech"),
                VocabWord("w8", "Streamline", "/ˈstriːm.laɪn/", "يُبسّط / يُحسّن الكفاءة", "Automation helped streamline our workflow.", "B1–B2: Business & Tech")
            )
        ),
        VocabDeck(
            id = "deck_c1_c2",
            category = "C1–C2: Academic & Rhetoric",
            levelRange = "C1–C2",
            words = listOf(
                VocabWord("w9", "Ubiquitous", "/juːˈbɪk.wə.təs/", "واسع الانتشار", "Smartphones have become ubiquitous in modern life.", "C1–C2: Academic & Rhetoric"),
                VocabWord("w10", "Pragmatic", "/præɡˈmæt.ɪk/", "عملي / واقعي", "We need a pragmatic approach to solve this.", "C1–C2: Academic & Rhetoric"),
                VocabWord("w11", "Meticulous", "/məˈtɪk.jə.ləs/", "شديد الدقة", "Meticulous testing prevented critical bugs.", "C1–C2: Academic & Rhetoric"),
                VocabWord("w12", "Catalyst", "/ˈkæt.əl.ɪst/", "محفّز / عامل مُسرّع", "Curiosity is the greatest catalyst for learning.", "C1–C2: Academic & Rhetoric")
            )
        )
    )

    val allVocabWords: List<VocabWord> = vocabDecks.flatMap { it.words }

    val readingListeningItems: List<ReadingListeningItem> = listOf(
        ReadingListeningItem(
            id = "rl-0",
            level = CefrLevel.A2,
            title = "Morning Routines Around the World",
            text = "Starting the morning with a calm routine makes every workday more convenient and productive. Many learners spend ten minutes listening to English audio while drinking coffee before they commute.",
            question = "How do many learners practice English in the morning?",
            options = listOf(
                "By listening to English audio for ten minutes",
                "By memorizing entire dictionaries",
                "By skipping breakfast"
            ),
            answerIndex = 0
        ),
        ReadingListeningItem(
            id = "rl-1",
            level = CefrLevel.B1,
            title = "The Power of Micro-Habits",
            text = "Success rarely comes from one massive breakthrough. Instead, it is the result of small, consistent actions repeated every single day. Studying for just fifteen minutes daily builds tremendous vocabulary and resilience over a year.",
            question = "According to the passage, what leads to real success?",
            options = listOf(
                "One sudden lucky event",
                "Small daily consistent actions",
                "Studying 10 hours once a month"
            ),
            answerIndex = 1
        ),
        ReadingListeningItem(
            id = "rl-2",
            level = CefrLevel.C1,
            title = "Artificial Intelligence in Education",
            text = "Artificial intelligence is rapidly transforming how humans acquire new languages. Personalized feedback loops allow learners to practice speaking without fear of judgment while accelerating fluency.",
            question = "How does AI help language learners according to the text?",
            options = listOf(
                "By replacing human communication",
                "By offering personalized, judgment-free practice",
                "By eliminating vocabulary"
            ),
            answerIndex = 1
        )
    )

    val speakingPrompts: List<SpeakingPrompt> = listOf(
        SpeakingPrompt(
            id = "sp-1",
            level = CefrLevel.A2,
            text = "I practice English every morning to improve my pronunciation.",
            arabicHint = "أتدرب على الإنجليزية كل صباح لتحسين نطقي."
        ),
        SpeakingPrompt(
            id = "sp-2",
            level = CefrLevel.B2,
            text = "Consistency is far more effective than occasional bursts of intense study.",
            arabicHint = "الاستمرارية أكثر فاعلية بكثير من فترات الدراسة المكثفة المتقطعة."
        ),
        SpeakingPrompt(
            id = "sp-3",
            level = CefrLevel.C1,
            text = "Technological innovation continues to reshape global communication.",
            arabicHint = "يستمر الابتكار التكنولوجي في إعادة تشكيل التواصل العالمي."
        )
    )

    val roleplayScenarios: List<String> = listOf(
        "Daily Casual Conversation",
        "Job Interview (Software & Tech)",
        "Ordering Coffee & Food",
        "Airport & Hotel Check-in",
        "Business Negotiation"
    )

    private val extraDictionaryMap: Map<String, Pair<String, String>> = mapOf(
        "consistency" to ("/kənˈsɪs.tən.si/" to "الاستمرارية / المواظبة"),
        "consistent" to ("/kənˈsɪs.tənt/" to "ثابت / مستمر"),
        "resilience" to ("/rɪˈzɪl.jəns/" to "المرونة النفسية"),
        "breakthrough" to ("/ˈbreɪk.θruː/" to "إنجاز علمي أو تقني كبير"),
        "artificial" to ("/ˌɑːr.təˈfɪʃ.əl/" to "اصطناعي"),
        "intelligence" to ("/ɪnˈtel.ə.dʒəns/" to "ذكاء"),
        "rapidly" to ("/ˈræp.ɪd.li/" to "بسرعة كبيرة"),
        "transform" to ("/trænsˈfɔːrm/" to "يُحوّل / يُغيّر"),
        "transforming" to ("/trænsˈfɔːr.mɪŋ/" to "يُحوّل / يُعيد تشكيل"),
        "acquire" to ("/əˈkwaɪər/" to "يكتسب"),
        "acquisition" to ("/ˌæk.wəˈzɪʃ.ən/" to "اكتساب"),
        "fluency" to ("/ˈfluː.ən.si/" to "الطلاقة اللغوية"),
        "innovation" to ("/ˌɪn.əˈveɪ.ʃən/" to "الابتكار"),
        "tremendous" to ("/trəˈmen.dəs/" to "هائل / ضخم"),
        "personalized" to ("/ˈpɜːr.sən.ə.laɪzd/" to "مُخصّص"),
        "judgment" to ("/ˈdʒʌdʒ.mənt/" to "حُكم / تقييم"),
        "accelerating" to ("/əkˈsel.ə.reɪ.tɪŋ/" to "يُسرّع"),
        "productive" to ("/prəˈdʌk.tɪv/" to "مُنتج / مثمر"),
        "commute" to ("/kəˈmjuːt/" to "التنقل اليومي للعمل")
    )

    val miniDictionary: Map<String, DictionaryEntry> by lazy {
        val map = linkedMapOf<String, DictionaryEntry>()
        allVocabWords.forEach { vocab ->
            map[vocab.word.lowercase()] = DictionaryEntry(
                word = vocab.word,
                phonetic = vocab.phonetic,
                arabicMeaning = vocab.arabicMeaning,
                example = vocab.example,
                category = vocab.category
            )
        }
        extraDictionaryMap.forEach { (word, pair) ->
            val key = word.lowercase()
            if (!map.containsKey(key)) {
                map[key] = DictionaryEntry(
                    word = word.replaceFirstChar { it.uppercase() },
                    phonetic = pair.first,
                    arabicMeaning = pair.second,
                    example = "",
                    category = "Mini Dictionary"
                )
            }
        }
        map
    }

    val readingItems: List<ReadingListeningItem>
        get() = readingListeningItems

    fun lessonsFor(level: CefrLevel): List<LessonItem> =
        lessons.filter { it.level == level }.ifEmpty { lessons }

    fun lookupWord(rawToken: String): DictionaryEntry? {
        val cleaned = rawToken.trim().lowercase().replace(Regex("[^a-z]"), "")
        if (cleaned.isEmpty()) return null
        return miniDictionary[cleaned]
    }
}
