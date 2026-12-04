package com.example.data

data class GeoTrackLesson(
    val id: String,
    val titleEn: String,
    val titleAr: String,
    val explanationEn: String,
    val explanationAr: String,
    val keyTerms: List<Pair<String, String>>, // EN -> AR
    val quizQuestion: String,
    val quizOptions: List<String>,
    val answerIndex: Int,
    val quizTipAr: String
)

data class GeoCurriculumTrack(
    val id: String,
    val titleEn: String,
    val titleAr: String,
    val badge: String,
    val lessons: List<GeoTrackLesson>
)

data class GeoSoftwareGuide(
    val id: String,
    val name: String,
    val categoryEn: String,
    val categoryAr: String,
    val overviewEn: String,
    val overviewAr: String,
    val workflowSteps: List<Pair<String, String>>, // EN -> AR
    val menuTerminology: List<Pair<String, String>>, // Tool/Command -> AR meaning
    val scenarioQuestion: String,
    val scenarioOptions: List<String>,
    val answerIndex: Int,
    val scenarioTipAr: String
)

object GeoCurriculumData {

    val geoVoiceRoleplayScenarios = listOf(
        "Geophysics Technical Job Interview (Oil & Gas / Mining)",
        "Presenting a Seismic / Well-Log Interpretation Briefing",
        "Field Exploration & HSE Safety Briefing",
        "Core Logging & Mineral Identification Discussion"
    )

    val tracks: List<GeoCurriculumTrack> = listOf(
        GeoCurriculumTrack(
            id = "petroleum_seismic",
            titleEn = "Petroleum & Seismic Exploration",
            titleAr = "استكشاف البترول والمسح السيزمي",
            badge = "Oil & Gas",
            lessons = listOf(
                GeoTrackLesson(
                    id = "geo_pet_1",
                    titleEn = "3D Seismic Acquisition to Migration",
                    titleAr = "من المسح السيزمي ثلاثي الأبعاد حتى الهجرة",
                    explanationEn = "Explain seismic processing clearly in English: field crews acquire shot gathers, sort traces into CMP gathers, apply NMO velocity correction, stack to boost SNR, and run Pre-Stack Depth Migration (PSDM) to position dipping reflectors accurately.",
                    explanationAr = "عند وصف معالجة البيانات السيزمية بالإنجليزية في المقابلات، اتبع التسلسل المهني: تجميع اللقطات (Shot Gathers) ← فرز CMP ← تصحيح الإزاحة NMO ← التجميع (Stacking) ← الهجرة السيزمية بالعمق PSDM.",
                    keyTerms = listOf(
                        "Shot Gather" to "تجميعة اللقطة السيزمية",
                        "CMP Stack" to "التجميع في نقطة المنتصف المشتركة",
                        "Acoustic Impedance (Z = ρ·Vp)" to "المعاوقة الصوتية",
                        "Pre-Stack Depth Migration" to "الهجرة بالعمق قبل التجميع"
                    ),
                    quizQuestion = "Which processing step moves dipping seismic reflectors to their true subsurface location?",
                    quizOptions = listOf("Deconvolution", "Seismic Migration", "Mute"),
                    answerIndex = 1,
                    quizTipAr = "الهجرة السيزمية (Seismic Migration) تعيد العواكس المائلة إلى موقعها الحقيقي تحت السطح وتزيل تشتت الفوالق."
                ),
                GeoTrackLesson(
                    id = "geo_pet_2",
                    titleEn = "Well-Log Quick-Look Interpretation",
                    titleAr = "التفسير السريع لتسجيلات الآبار (Quick-Look)",
                    explanationEn = "In reservoir briefings, combine Track 1 (Gamma Ray + Caliper), Track 2 (Deep/Shallow Resistivity), and Track 3 (Neutron-Density). Low GR + High Deep Resistivity + Neutron-Density Crossover is the textbook signature of a gas-bearing sandstone.",
                    explanationAr = "في تقييم المكامن: انخفاض أشعة جاما (رمل نظيف) + ارتفاع المقاومة العميقة (هيدروكربون) + تقاطع النيوترون والكثافة = البصمة الكلاسيكية لمكمن غازي.",
                    keyTerms = listOf(
                        "Clean Sandstone" to "حجر رملي نظيف (قليل الطين)",
                        "Neutron-Density Crossover" to "تقاطع النيوترون والكثافة (مؤشر غاز)",
                        "Net Pay" to "السُمك الصافي المنتج",
                        "Archie's Equation" to "معادلة آرشي للتشبع المائي"
                    ),
                    quizQuestion = "What does a classic balloon-shaped Neutron-Density crossover in a clean sandstone typically indicate?",
                    quizOptions = listOf("High-salinity brine", "Gas accumulation", "Thick shale seal"),
                    answerIndex = 1,
                    quizTipAr = "تقاطع منحنى النيوترون مع الكثافة (Gas Effect) يشير بقوة إلى وجود الغاز الطبيعي."
                )
            )
        ),
        GeoCurriculumTrack(
            id = "mining_ores",
            titleEn = "Mining, Ore Deposits & Mineral Exploration",
            titleAr = "التعدين والخامات المعدنية والاستكشاف",
            badge = "Mining",
            lessons = listOf(
                GeoTrackLesson(
                    id = "geo_mine_1",
                    titleEn = "Porphyry, VMS & Orogenic Gold Systems",
                    titleAr = "أنظمة النحاس البورفيري والكبريتيدات والذهب الأوروجيني",
                    explanationEn = "Mining geologists describe targets using host lithology, structural controls (shear zones, stockwork veins), hydrothermal alteration halos (potassic, phyllic, propylitic), and geophysical signatures (IP chargeability for disseminated sulfides, EM for massive VMS).",
                    explanationAr = "يصف جيولوجي التعدين الهدف عبر الصخر المضيف، والتحكم التركيبي (نطاقات القص)، وهالات التغير الحرمائي، والبصمة الجيوفيزيائية (الاستقطاب المستحث IP للكبريتيدات المنتشرة).",
                    keyTerms = listOf(
                        "Hydrothermal Alteration" to "التغير الحرمائي",
                        "IP Chargeability" to "الشحنية في الاستقطاب المستحث",
                        "Gossan Cap" to "قبة الجوسان الحديدية المؤكسدة",
                        "Cut-off Grade" to "حد القطع الاقتصادي للخام"
                    ),
                    quizQuestion = "Which geophysical method is most effective at detecting disseminated copper-gold sulfide minerals in a porphyry deposit?",
                    quizOptions = listOf("Induced Polarization (IP)", "Ground Penetrating Radar", "Refraction Seismics"),
                    answerIndex = 0,
                    quizTipAr = "الاستقطاب المستحث (IP) هو الأنسب عالمياً لكشف خامات الكبريتيدات المنتشرة مثل النحاس البورفيري."
                ),
                GeoTrackLesson(
                    id = "geo_mine_2",
                    titleEn = "Core Logging & QA/QC Reporting",
                    titleAr = "وصف العينات اللبية وضبط الجودة QA/QC",
                    explanationEn = "During diamond drilling, geologists log core recovery, RQD (pieces > 10 cm), lithology contacts, veining percentages, and insert blanks, duplicates, and certified reference standards (CRM) to ensure JORC / NI 43-101 compliant assay data.",
                    explanationAr = "أثناء الحفر الماسي يسجل الجيولوجي نسبة الاسترداد ومؤشر RQD والليثولوجيا والعروق، ويضيف عينات قياسية ومكررة لضمان جودة التحاليل وفق معايير JORC.",
                    keyTerms = listOf(
                        "Core Recovery" to "نسبة استرداد العينة اللبية",
                        "RQD (>10 cm intact)" to "مؤشر جودة الصخر الهندسي",
                        "Assay Results (g/t)" to "نتائج التحليل الكيميائي للخام",
                        "Stockwork Veining" to "شبكة عروق متقاطعة"
                    ),
                    quizQuestion = "What does RQD measure when logging diamond drill core?",
                    quizOptions = listOf("Percentage of intact core pieces longer than 10 cm", "Gold concentration in grams per ton", "Magnetic susceptibility"),
                    answerIndex = 0,
                    quizTipAr = "مؤشر RQD يقيس النسبة المئوية لقطع العينة الصخرية السليمة الأطول من 10 سم لتقييم درجة التشقق."
                )
            )
        ),
        GeoCurriculumTrack(
            id = "engineering_hydro",
            titleEn = "Engineering, Environmental & Hydrogeophysics",
            titleAr = "الجيوفيزياء الهندسية والبيئية والمياه الجوفية",
            badge = "Near-Surface",
            lessons = listOf(
                GeoTrackLesson(
                    id = "geo_eng_1",
                    titleEn = "Groundwater & Karst Investigation with ERT & GPR",
                    titleAr = "استكشاف المياه الجوفية والكهوف بـ ERT و GPR",
                    explanationEn = "Near-surface geophysicists combine Electrical Resistivity Tomography (ERT) to distinguish fresh aquifers (moderate resistivity) from saline plumes or clay (< 10 Ohm·m) and air-filled karst voids (> 1000 Ohm·m), alongside GPR for high-resolution shallow utilities.",
                    explanationAr = "يدمج الجيوفيزيائي الهندسي التصوير الكهربائي ERT لتمييز المياه العذبة عن المياه المالحة والطين (مقاومة منخفضة) والفراغات الكارستية (مقاومة مرتفعة جداً)، مع رادار GPR للأعماق الضحلة.",
                    keyTerms = listOf(
                        "Apparent Resistivity" to "المقاومة الكهربائية الظاهرية",
                        "Karst Sinkhole" to "بالوعة أو كهف جيري (كارست)",
                        "Seawater Intrusion" to "تداخل مياه البحر المالحة",
                        "MASW (Vs30)" to "سرعة الموجة القصية لأول 30 متر"
                    ),
                    quizQuestion = "An air-filled limestone cavity in an ERT profile typically appears as:",
                    quizOptions = listOf("A very high-resistivity anomaly", "A near-zero resistivity zone", "A strong magnetic high"),
                    answerIndex = 0,
                    quizTipAr = "الهواء عازل كهربائي تام، لذا تظهر الكهوف المملوءة بالهواء كشذوذ مقاومة كهربائية مرتفع جداً."
                )
            )
        ),
        GeoCurriculumTrack(
            id = "rs_gis_field",
            titleEn = "Remote Sensing, GIS & Field Reporting",
            titleAr = "الاستشعار عن بُعد ونظم المعلومات الجغرافية والتقارير",
            badge = "GIS & RS",
            lessons = listOf(
                GeoTrackLesson(
                    id = "geo_rs_1",
                    titleEn = "Satellite Spectral Mapping & Professional Field Logs",
                    titleAr = "رسم الخرائط الطيفية الفضائية وكتابة التقارير الميدانية",
                    explanationEn = "Remote sensing specialists process Landsat 8/9, Sentinel-2, and ASTER bands using Band Ratios and PCA to map iron oxides and hydrothermal clays before field verification. Always report map projection (e.g., WGS84 / UTM Zone 36N) and strike/dip measurements unambiguously.",
                    explanationAr = "يستخدم متخصص الاستشعار مرئيات ASTER و Sentinel-2 مع النسب الطيفية (Band Ratios) لرسم أكاسيد الحديد ومعادن الطين قبل التحقق الميداني، مع توثيق نظام الإحداثيات UTM وقياسات المضرب والميل بدقة.",
                    keyTerms = listOf(
                        "SWIR Spectral Signature" to "البصمة الطيفية للأشعة تحت الحمراء القصيرة",
                        "Band Ratio" to "النسبة الطيفية للنطاقات",
                        "WGS84 / UTM Zone" to "نظام الإحداثيات المتري العالمي",
                        "Ground Truthing" to "التحقق الميداني على أرض الواقع"
                    ),
                    quizQuestion = "Which spectral region of ASTER imagery is most diagnostic for clay and carbonate hydrothermal alteration minerals?",
                    quizOptions = listOf("Short-Wave Infrared (SWIR)", "Ultraviolet (UV)", "Audio frequency"),
                    answerIndex = 0,
                    quizTipAr = "نطاق الأشعة تحت الحمراء القصيرة (SWIR) يُظهر قمم امتصاص دقيقة لمعادن الطين والكربونات مثل الكاولينيت والكالسيت."
                )
            )
        )
    )

    // Complete Geo-Software Mastery Academy (All 5 Categories, 14 Industry Tools)
    val softwareGuides: List<GeoSoftwareGuide> = listOf(
        // 1. Seismic & 3D Reservoir Modeling
        GeoSoftwareGuide(
            id = "petrel",
            name = "Schlumberger Petrel",
            categoryEn = "Seismic & 3D Reservoir Modeling",
            categoryAr = "السيزميك والنمذجة ثلاثية الأبعاد للمكامن",
            overviewEn = "Industry-leading integrated platform from 3D seismic interpretation and fault modeling to cellular static reservoir grids and volumetrics.",
            overviewAr = "المنصة القياسية العالمية المتكاملة من تفسير السيزميك ثلاثي الأبعاد ونمذجة الفوالق حتى بناء الشبكة ثلاثية الأبعاد وحساب الاحتياطيات.",
            workflowSteps = listOf(
                "1. Define Project CRS & Import 3D SEG-Y + Well Heads/Deviations/Logs" to "تحديد نظام الإحداثيات واستيراد ملفات السيزميك SEG-Y والآبار والتسجيلات.",
                "2. Generate Synthetic Seismogram & Execute Seismic-to-Well Tie" to "إنشاء المخطط السيزمي الاصطناعي وربط الآبار بالمقطع السيزمي.",
                "3. Interpret Fault Sticks & Auto-Track Key Seismic Horizons" to "رسم الفوالق (Fault Sticks) وتتبع الآفاق السيزمية (Horizons).",
                "4. Build Velocity Model → Convert Time Surfaces to Depth" to "بناء نموذج السرعات وتحويل الخرائط من الزمن إلى العمق.",
                "5. Pillar Gridding → Make Horizons → Petrophysical Property Modeling → Volume Calculation" to "بناء الشبكة ثلاثية الأبعاد وتوزيع المسامية والتشبع وحساب الاحتياطي OOIP."
            ),
            menuTerminology = listOf(
                "Seismic Interpretation → 3D Autotracking" to "التتبع التلقائي للأفق السيزمي في المكعب",
                "Fault Modeling → Pillar Gridding" to "بناء أعمدة الشبكة حول أسطح الفوالق",
                "Structural Framework → Make Zones" to "تقسيم المكمن إلى نطاقات طبقية",
                "Property Modeling → Sequential Gaussian Simulation (SGS)" to "توزيع المسامية والنفاذية جيوإحصائياً",
                "Volume Calculation → STOIIP / GIIP" to "حساب حجم النفط والغاز الأصلي بالمكمن"
            ),
            scenarioQuestion = "In Petrel, after picking time horizons and building a velocity model, what is the next critical step before computing volumetric reserves?",
            scenarioOptions = listOf("Domain Conversion (Time to Depth)", "Deleting well tops", "Turning off CRS"),
            answerIndex = 0,
            scenarioTipAr = "لا يمكن حساب الحجوم بالمتر المكعب من خرائط الزمن (ms)؛ يجب أولاً إجراء Domain Conversion من الزمن إلى العمق."
        ),
        GeoSoftwareGuide(
            id = "kingdom",
            name = "IHS Kingdom (S&P Global)",
            categoryEn = "Seismic & 3D Reservoir Modeling",
            categoryAr = "السيزميك والنمذجة ثلاثية الأبعاد للمكامن",
            overviewEn = "Fast, widely deployed Windows workstation for 2D/3D seismic interpretation, synthetics, AVO attributes, and geological cross-sections.",
            overviewAr = "برنامج سريع ومنتشر جداً لتفسير مقاطع السيزميك ثنائية وثلاثية الأبعاد والخصائص السيزمية والربط البئري.",
            workflowSteps = listOf(
                "1. Create Project Author & Import 2D/3D SEG-Y Volumes" to "إنشاء المشروع واستيراد خطوط ومكعبات السيزميك SEG-Y.",
                "2. Load Boreholes, Formation Tops & Checkshots in Well Explorer" to "إدخال بيانات الآبار وقمم الطبقات ومسوحات الشيك شوت.",
                "3. Launch SynPAK for Synthetic Seismograms & Wavelet Extraction" to "تشغيل وحدة SynPAK لبناء السيزموجرام الاصطناعي واستخراج الموجة.",
                "4. Pick Horizons & Faults → Generate Contour Grids (Flex Gridding)" to "تتبع الآفاق والفوالق وإنشاء الخرائط الكنتورية عبر Flex Gridding."
            ),
            menuTerminology = listOf(
                "SynPAK" to "وحدة بناء السيزموجرام الاصطناعي وربط الآبار",
                "VuPAK" to "عارض ثلاثي الأبعاد للمكعبات والآبار والأسطح",
                "2d/3dPAK → Horizon Picking" to "تفسير وتتبع الآفاق والفوالق",
                "Grids → Flex Gridding" to "إنشاء خرائط كنتورية للتركيب والسُمك"
            ),
            scenarioQuestion = "Which IHS Kingdom module is used to build synthetic seismograms and tie wells to seismic?",
            scenarioOptions = listOf("SynPAK", "MapPrint", "LASZip"),
            answerIndex = 0,
            scenarioTipAr = "وحدة SynPAK هي المسؤولة في برنامج Kingdom عن بناء المخطط السيزمي الاصطناعي وربط البئر."
        ),
        GeoSoftwareGuide(
            id = "opendtect",
            name = "OpendTect",
            categoryEn = "Seismic & 3D Reservoir Modeling",
            categoryAr = "السيزميك والنمذجة ثلاثية الأبعاد للمكامن",
            overviewEn = "Open-source seismic interpretation powerhouse famed for multi-attribute seismic geomorphology, HorizonCube, and Machine Learning fault detection.",
            overviewAr = "برنامج مفتوح المصدر قوي جداً في تفسير السيزميك والخصائص الطيفية واكتشاف الفوالق بالذكاء الاصطناعي.",
            workflowSteps = listOf(
                "1. Setup Survey Geometry (Inlines, Crosslines, Z-range)" to "ضبط هندسة المسح السيزمي (Inlines و Crosslines).",
                "2. Compute Dip-Steering Cube for Structural-Oriented Filtering" to "حساب مكعب توجيه الميل لتقليل الضوضاء والحفاظ على الفوالق.",
                "3. Extract Attributes (Similarity/Coherence, Spectral Decomposition RGB)" to "استخراج خصائص التماسك والتحليل الطيفي لإبراز القنوات والفوالق.",
                "4. Visualize Stratigraphic Channels on Stratal Slices" to "استعراض القنوات النهرية القديمة على الشرائح الطبقية."
            ),
            menuTerminology = listOf(
                "Attribute Engine (3D)" to "محرك حساب الخصائص السيزمية المخصصة",
                "Similarity / Coherence" to "خاصية إبراز الانقطاعات والفوالق",
                "RGB Blending (Spectral Decomp)" to "دمج ثلاثة ترددات بالألوان لكشف القنوات والسمك",
                "Dip-Steered Median Filter" to "فلتر تنقية الضوضاء بمحاذاة ميل الطبقات"
            ),
            scenarioQuestion = "Which OpendTect workflow is best for revealing buried meandering river channels across a 3D horizon?",
            scenarioOptions = listOf("Spectral Decomposition with RGB Blending", "Deleting Crosslines", "Gravity Drift Correction"),
            answerIndex = 0,
            scenarioTipAr = "التحليل الطيفي مع الدمج اللوني (RGB Blending) يبرز القنوات النهرية وتغيرات السُمك بدقة مذهلة."
        ),

        // 2. Petrophysics & Well Logging
        GeoSoftwareGuide(
            id = "techlog",
            name = "Schlumberger Techlog",
            categoryEn = "Petrophysics & Well Logging",
            categoryAr = "البتروفيزياء وتسجيلات الآبار",
            overviewEn = "Premier wellbore-centric platform integrating wireline logs, core data, FMI borehole images, geomechanics, and deterministic/probabilistic petrophysics.",
            overviewAr = "المنصة الأشهر لتحليل تسجيلات الآبار ومعايرتها بالعينات اللبية وتحليل الصور البئرية وحساب المسامية والتشبع المائي.",
            workflowSteps = listOf(
                "1. Import .LAS / .DLIS Logs → Perform Depth Matching & Environmental Corrections" to "استيراد ملفات LAS/DLIS وضبط تطابق الأعماق والتصحيحات البيئية.",
                "2. Build Multi-Track LogView Layout (GR/Cal | Resistivity | NPHI/RHOB)" to "بناء عرض المسارات القياسي (جاما | المقاومة | النيوترون والكثافة).",
                "3. Compute Vshale, Total & Effective Porosity (Quanti / Quanti.Elan)" to "حساب نسبة الطفل والمسامية الكلية والفعالة.",
                "4. Determine Rw via Pickett Plot → Compute Sw (Archie / Simandoux) → Net Pay Summary" to "تحديد Rw عبر مخطط بيكيت وحساب التشبع المائي وتقرير السُمك الصافي."
            ),
            menuTerminology = listOf(
                "LogView Layout" to "واجهة عرض منحنيات البئر متعددة المسارات",
                "Pre-computation → Bad Hole Flag" to "تحديد نطاقات انهيار جدار البئر لتجنب القراءات الخاطئة",
                "Quanti → Water Saturation (Archie)" to "وحدة حساب التشبع المائي الحتمي",
                "Summary / Cutoffs Table" to "تقرير تجميع السُمك الصافي المنتج Net Pay"
            ),
            scenarioQuestion = "In Techlog, before calculating porosity from RHOB, why do petrophysicists create a 'Bad Hole Flag' using the Caliper log?",
            scenarioOptions = listOf("To identify borehole washouts that corrupt density readings", "To increase drilling speed", "To change GPS projection"),
            answerIndex = 0,
            scenarioTipAr = "انهيار جدار البئر (Washout) يجعل مجس الكثافة يقرأ طفلة الحفر بدلاً من الصخر، لذا نحدد Bad Hole Flag أولاً."
        ),
        GeoSoftwareGuide(
            id = "ip_petrophysics",
            name = "Interactive Petrophysics (IP)",
            categoryEn = "Petrophysics & Well Logging",
            categoryAr = "البتروفيزياء وتسجيلات الآبار",
            overviewEn = "Highly intuitive, fast interactive log analysis toolkit beloved for instant live-slider clay volume, porosity, and Pickett plot tuning.",
            overviewAr = "برنامج بتروفيزيائي تفاعلي وسريع يتيح تعديل خطوط الأساس ومخطط بيكيت وحدود القطع بشكل مباشر وفوري.",
            workflowSteps = listOf(
                "1. Load LAS Curves → QC Null Values (-999.25) & Splice Runs" to "تحميل ملفات LAS وفحص القيم الفارغة ودمج التسجيلات.",
                "2. Run Clay Volume Module (GR, Neutron-Density, SP)" to "تشغيل وحدة حساب حجم الطفل من عدة منحنيات.",
                "3. Run Porosity & Water Saturation Module with Live Interactive Cutoffs" to "حساب المسامية والتشبع المائي مع ضبط تفاعلي لحدود القطع.",
                "4. Generate Reservoir Cutoff & Pay Summation Report" to "توليد التقرير النهائي لمتوسطات المكمن والسُمك الصافي."
            ),
            menuTerminology = listOf(
                "Curve Splice & Depth Shift" to "دمج تسجيلات الأعماق المختلفة وضبط الإزاحة",
                "Clay Volume (Vcl) Interactive Lines" to "الخطوط التفاعلية لحد الرمل النظيف والطفل",
                "Pickett Plot Interactive Sw Lines" to "خطوط التشبع التفاعلية على مخطط بيكيت",
                "Cutoff and Summation" to "تطبيق حدود القطع وحساب إجمالي Net Pay"
            ),
            scenarioQuestion = "In standard .LAS files imported into IP, what value traditionally represents a missing (null) log measurement?",
            scenarioOptions = listOf("-999.25", "100.00", "2.65"),
            answerIndex = 0,
            scenarioTipAr = "القيمة القياسية للبيانات المفقودة (Null Value) في ملفات تسجيلات الآبار LAS هي -999.25."
        ),

        // 3. Gravity, Magnetics & Mining
        GeoSoftwareGuide(
            id = "oasis_montaj",
            name = "Geosoft Oasis montaj (Seequent)",
            categoryEn = "Gravity, Magnetics & Mining",
            categoryAr = "الجاذبية والمغناطيسية واستكشاف التعدين",
            overviewEn = "The global benchmark for processing airborne/ground gravity, magnetics, radiometrics, geochemistry, and 2D FFT potential-field filtering.",
            overviewAr = "البرنامج القياسي العالمي لمعالجة بيانات الجاذبية والمغناطيسية والإشعاع الجوي والأرضي وتطبيق فلاتر فورييه 2D FFT.",
            workflowSteps = listOf(
                "1. Import Survey XYZ Database (.gdb) & Run Drift / Diurnal / IGRF Corrections" to "استيراد قاعدة البيانات وتطبيق تصحيحات الانجراف والتغير اليومي و IGRF.",
                "2. Grid Data via Minimum Curvature or Bi-Directional Gridding" to "تحويل النقاط إلى شبكة خرائطية (Gridding).",
                "3. Apply MAGMAP 2D-FFT Filters: RTP, Analytic Signal, Tilt Derivative, Upward Continuation" to "تطبيق فلاتر MAGMAP مثل الإرجاع للقطب RTP والإشارة التحليلية والمشتقة الرأسية.",
                "4. Run Euler Deconvolution / GM-SYS 2D Modeling to Estimate Basement Depth" to "تقدير عمق صخور القاعدة والأجسام الخام عبر تفكيك أويلر والنمذجة ثنائية الأبعاد."
            ),
            menuTerminology = listOf(
                "Database (.gdb) Channels" to "أعمدة البيانات الرقمية للمسح الحقلي",
                "MAGMAP → Reduction to Pole (RTP)" to "إزالة ميل المجال المغناطيسي وتمركز الشذوذ فوق الجسم",
                "Tilt Derivative (TDR)" to "إبراز الحواف التركيبية والفوالق العميقة والضحلة معاً",
                "Euler 3D Deconvolution" to "تقدير أوتوماتيكي لموقع وعمق المصادر المغناطيسية والجاذبية"
            ),
            scenarioQuestion = "In Oasis montaj MAGMAP, which filter centers asymmetric magnetic anomalies directly over vertical causative bodies?",
            scenarioOptions = listOf("Reduction to the Pole (RTP)", "High-Pass Noise Amplifier", "NMO Stretch"),
            answerIndex = 0,
            scenarioTipAr = "فلتر الإرجاع إلى القطب (RTP) يزيل تشوه زاوية ميل المجال المغناطيسي الأرضي ويضع القمة مباشرة فوق الجسم."
        ),
        GeoSoftwareGuide(
            id = "leapfrog",
            name = "Seequent Leapfrog Geo",
            categoryEn = "Gravity, Magnetics & Mining",
            categoryAr = "الجاذبية والمغناطيسية واستكشاف التعدين",
            overviewEn = "Revolutionary 3D implicit geological modeling software that dynamically updates orebody wireframes, faults, and grade shells as new drillholes arrive.",
            overviewAr = "برنامج رائد للنمذجة الجيولوجية الضمنية ثلاثية الأبعاد، يحدّث نماذج الخام والفوالق تلقائياً فور إضافة آبار حفر جديدة.",
            workflowSteps = listOf(
                "1. Import Drillhole Tables (Collar, Survey, Lithology, Assay)" to "استيراد جداول الآبار (الإحداثيات، الميل، الصخور، التحاليل).",
                "2. Define Topography Surface & Fault System Chronology" to "إدخال السطح الطبوغرافي وترتيب أعمار الفوالق.",
                "3. Build Implicit Geological Model (Deposits, Intrusions, Veins)" to "بناء النموذج الجيولوجي ثلاثي الأبعاد تلقائياً للعروق والمتداخلات.",
                "4. Create Grade Shells & Export 3D Block Model for Resource Estimation" to "بناء أغلفة تركيز الخام وتصدير نموذج الكتل لتقدير الاحتياطيات."
            ),
            menuTerminology = listOf(
                "Collar & Survey Tables" to "جدول مواقع فوهات الآبار ومسار انحرافها",
                "Implicit Surface Modeling" to "توليد الأسطح الجيولوجية رياضياً وتلقائياً من نقاط الآبار",
                "Vein & Intrusion Contacts" to "نمذجة عروق الكوارتز والمتداخلات النارية",
                "Numeric Interpolant (Grade Shell)" to "نطاق ثلاثي الأبعاد لتركيزات الذهب أو النحاس"
            ),
            scenarioQuestion = "What are the three mandatory drillhole CSV tables required to display 3D lithology intervals in Leapfrog Geo?",
            scenarioOptions = listOf("Collar, Survey, and Interval (Lithology/Assay)", "SEG-Y, MP3, and PDF", "Only Elevation"),
            answerIndex = 0,
            scenarioTipAr = "يتطلب أي نموذج حفر ثلاثي الأبعاد جداول Collar (الموقع) و Survey (الاتجاه والميل) و Interval (الأعماق والصخور/التحاليل)."
        ),
        GeoSoftwareGuide(
            id = "surfer",
            name = "Golden Software Surfer",
            categoryEn = "Gravity, Magnetics & Mining",
            categoryAr = "الجاذبية والمغناطيسية واستكشاف التعدين",
            overviewEn = "Fast, publication-ready 2D/3D gridding, contouring, Kriging, variography, and surface volume calculation tool used across geology and hydrogeology.",
            overviewAr = "برنامج سريع ومثالي لرسم الخرائط الكنتورية والمجسمات ثلاثية الأبعاد والكريجينج وحساب حجوم الحفر والخزانات.",
            workflowSteps = listOf(
                "1. Prepare XYZ Data Table (Easting, Northing, Value)" to "تجهيز جدول الإحداثيات والقيم المقاسة XYZ.",
                "2. Grid Data → Select Kriging or Minimum Curvature + Inspect Variogram" to "توليد الشبكة باستخدام Kriging ومراجعة الفاريوجرام.",
                "3. Create Contour Map + 3D Surface + Post Layer (Well Locations)" to "إنشاء خريطة كنتورية ومجسم ثلاثي الأبعاد وإسقاط مواقع الآبار.",
                "4. Calculate Grid Volume or Cross-Section Profile" to "حساب الحجوم واستخراج المقاطع العرضية للطبوغرافيا أو منسوب المياه."
            ),
            menuTerminology = listOf(
                "Grid Data (Kriging)" to "تحويل النقاط المتفرقة إلى شبكة جيوإحصائية",
                "Contour Layer & Color Scale" to "طبقة خطوط الكنتور ومفتاح الألوان",
                "Grid Math (Residual = Total - Regional)" to "طرح الخلفية الإقليمية لاستخراج الشذوذ المحلي",
                "Grid Volume (Cut & Fill)" to "حساب حجوم الردم والحفر أو حجم المكمن"
            ),
            scenarioQuestion = "Which Surfer tool lets you subtract a regional gravity trend grid from a Bouguer grid to isolate local orebody anomalies?",
            scenarioOptions = listOf("Grid Math", "Spell Checker", "Audio Trim"),
            answerIndex = 0,
            scenarioTipAr = "أداة Grid Math تتيح طرح الشبكة الإقليمية من الكلية (Residual = Total - Regional) لعزل الشذوذ المحلي."
        ),

        // 4. Near-Surface & Electrical Geophysics
        GeoSoftwareGuide(
            id = "res2dinv",
            name = "RES2DINV / RES3DINV (ERT)",
            categoryEn = "Near-Surface & Electrical Geophysics",
            categoryAr = "الجيوفيزياء الضحلة والكهربائية",
            overviewEn = "The worldwide standard inversion suite for 2D/3D Electrical Resistivity Tomography (ERT) and Induced Polarization (IP) surveys.",
            overviewAr = "البرنامج القياسي العالمي لعكس بيانات التصوير المقطعي للمقاومة الكهربائية ERT والاستقطاب المستحث IP.",
            workflowSteps = listOf(
                "1. Load Field .DAT File (Wenner, Schlumberger, or Dipole-Dipole)" to "فتح ملف البيانات الحقلية بصيغة .DAT وتحديد نوع التشكيل.",
                "2. Exterminate Bad Datum Points (Despiking Noisy Electrodes)" to "حذف القراءات الشاذة والضوضاء الناتجة عن ضعف تلامس الأقطاب.",
                "3. Incorporate Topography Elevation & Choose L1 (Robust) vs L2 (Smooth) Inversion" to "إدخال الطبوغرافيا واختيار نوع العكس (Robust للحواف الحادة مثل الكهوف والفوالق).",
                "4. Run Least-Squares Inversion until RMS Error Stabilizes (< 5%)" to "تشغيل العكس التكراري حتى ينخفض خطأ RMS إلى قيمة مقبولة (< 5%)."
            ),
            menuTerminology = listOf(
                "Exterminate Bad Datum Points" to "تنظيف القراءات الخاطئة قبل عملية العكس",
                "Robust Model Constraint (L1 Norm)" to "خيار مفضل لإبراز الحدود الحادة كالكهوف والفوالق",
                "RMS Error (%)" to "مؤشر نسبة الخطأ بين البيانات المقاسة والمحسوبة",
                "Model Sensitivity / Depth of Investigation" to "تقييم العمق الموثوق للنموذج الكهربائي"
            ),
            scenarioQuestion = "When imaging sharp geological boundaries like a vertical fault or karst cavity in RES2DINV, which inversion constraint is preferred?",
            scenarioOptions = listOf("Robust (L1 norm) constraint", "Deleting topography", "Zero iterations"),
            answerIndex = 0,
            scenarioTipAr = "معيار L1 (Robust Inversion) يحافظ على الحواف الحادة للكهوف والفوالق بدلاً من تنعيمها."
        ),
        GeoSoftwareGuide(
            id = "reflexw",
            name = "ReflexW (GPR & Refraction)",
            categoryEn = "Near-Surface & Electrical Geophysics",
            categoryAr = "الجيوفيزياء الضحلة والكهربائية",
            overviewEn = "Specialized processing suite for Ground Penetrating Radar (GPR) radargrams and near-surface seismic refraction tomography.",
            overviewAr = "برنامج متخصص لمعالجة مقاطع الرادار المخترق للأرض GPR وتصوير الانكسار السيزمي الضحل.",
            workflowSteps = listOf(
                "1. Import Raw GPR Radargram & Apply Move Starttime (Time-Zero Correction)" to "استيراد المقطع الراداري وتصحيح زمن البداية Time-Zero.",
                "2. Apply Dewow Filter to Remove Low-Frequency Inductive Saturation" to "تطبيق فلتر Dewow لإزالة الانجراف منخفض التردد.",
                "3. Apply Background Removal & Energy Decay / AGC Gain" to "إزالة الخلفية الأفقية وتضخيم الإشارات العميقة عبر Gain.",
                "4. Fit Diffraction Hyperbolas to Estimate Velocity → Convert Time to Depth" to "مطابقة القطع الزائد لتقدير سرعة الموجة وتحويل المقطع إلى عمق حقيقي."
            ),
            menuTerminology = listOf(
                "Move Starttime (Time-Zero)" to "محاذاة السطح الأرضي عند الزمن صفر بدقة",
                "Subtract-Mean (Dewow)" to "إزالة التشوه المنخفض التردد قرب الهوائي",
                "Background Removal" to "إزالة الخطوط الأفقية المستمرة لإبراز الأنابيب والكهوف",
                "Hyperbola Velocity Adaptation" to "حساب سرعة الموجة من شكل القطع الزائد لتحويل العمق"
            ),
            scenarioQuestion = "In ReflexW GPR processing, how do geophysicists typically estimate subsurface electromagnetic velocity directly from buried pipe reflections?",
            scenarioOptions = listOf("Fitting a diffraction hyperbola to the pipe anomaly", "Measuring Gamma Ray counts", "Running Archie's equation"),
            answerIndex = 0,
            scenarioTipAr = "تظهر الأجسام الأسطوانية كالأنابيب على هيئة قطع زائد (Hyperbola) في مقاطع GPR، ومن انحنائه تُحسب السرعة والعمق."
        ),

        // 5. GIS, Remote Sensing & Geo-Python
        GeoSoftwareGuide(
            id = "arcgis_qgis",
            name = "ArcGIS Pro & QGIS",
            categoryEn = "GIS, Remote Sensing & Geo-Python",
            categoryAr = "نظم المعلومات والاستشعار وبرمجة بايثون",
            overviewEn = "Essential spatial intelligence platforms (commercial ArcGIS Pro & open-source QGIS) for geological mapping, DEM terrain analysis, and field data integration.",
            overviewAr = "أهم منصات نظم المعلومات الجغرافية لرسم الخرائط الجيولوجية وتحليل نماذج الارتفاع الرقمية DEM ودمج البيانات الحقلية.",
            workflowSteps = listOf(
                "1. Configure Project CRS (e.g., WGS 84 / UTM Zone 36N)" to "ضبط نظام الإحداثيات المرجعي للمشروع قبل إضافة الطبقات.",
                "2. Digitize Geological Formations & Faults into GeoPackage / Geodatabase" to "رقمنة الطبقات الصخرية والفوالق داخل قاعدة بيانات مكانية.",
                "3. Derive Hillshade, Slope & Drainage Networks from DEM Raster" to "استخراج التظليل والميول وشبكات التصريف من نموذج الارتفاع الرقمي.",
                "4. Design Print Layout with Scale Bar, North Arrow, Legend & Coordinate Grid" to "إخراج الخريطة الجيولوجية النهائية بمقياس رسم ومفتاح وإحداثيات."
            ),
            menuTerminology = listOf(
                "Project / Warp (Reproject CRS)" to "إعادة إسقاط الطبقات لتوحيد نظام الإحداثيات",
                "Raster Calculator (Band Ratios)" to "حاسبة الراستر لحساب النسب الطيفية للمعادن",
                "Attribute Table & Spatial Join" to "جدول البيانات الوصفية والربط المكاني بين الطبقات",
                "Hillshade & Lineament Mapping" to "إبراز الصدوع والخطوط التركيبية من DEM"
            ),
            scenarioQuestion = "In QGIS or ArcGIS Pro, what must you verify if your imported drillhole points appear shifted hundreds of meters away from your satellite image?",
            scenarioOptions = listOf("Coordinate Reference System (CRS) & Datum mismatch", "Screen brightness", "Font size"),
            answerIndex = 0,
            scenarioTipAr = "الإزاحة المكانية بين الطبقات تحدث دائماً بسبب اختلاف نظام الإحداثيات أو المرجع الجيوديسي (CRS/Datum)."
        ),
        GeoSoftwareGuide(
            id = "envi",
            name = "ENVI (Remote Sensing)",
            categoryEn = "GIS, Remote Sensing & Geo-Python",
            categoryAr = "نظم المعلومات والاستشعار وبرمجة بايثون",
            overviewEn = "Advanced spectral image processing suite used worldwide in mineral exploration for atmospheric correction, SAM classification, and alteration mapping.",
            overviewAr = "البرنامج المتخصص الأول في معالجة المرئيات الفضائية متعددة وفائقة الطيف ورسم خرائط التغيرات الحرمائية والمعادن.",
            workflowSteps = listOf(
                "1. Apply Radiometric Calibration & Atmospheric Correction (FLAASH / QUAC)" to "المعايرة الإشعاعية والتصحيح الجوي لإزالة تأثير الغلاف الجوي.",
                "2. Run MNF (Minimum Noise Fraction) & Crosta PCA for Alteration Enhancement" to "تقليل الضوضاء وتحليل المكونات الأساسية لإبراز أكاسيد الحديد والطين.",
                "3. Match Pixels Against USGS Spectral Library via Spectral Angle Mapper (SAM)" to "مقارنة الأطياف مع مكتبة USGS لتحديد معادن الكاولينيت والألونيت والكالسيت.",
                "4. Export Classified Mineral Maps as GeoTIFF into GIS" to "تصدير خرائط المعادن المرجعة جغرافياً إلى QGIS أو ArcGIS."
            ),
            menuTerminology = listOf(
                "FLAASH Atmospheric Correction" to "تحويل الإشعاع إلى انعكاس سطحي حقيقي",
                "USGS Spectral Library" to "مكتبة البصمات الطيفية المرجعية للمعادن",
                "Spectral Angle Mapper (SAM)" to "خوارزمية تصنيف المعادن بناءً على تشابه المنحنى الطيفي",
                "Band Math" to "تطبيق معادلات النسب الطيفية المخصصة"
            ),
            scenarioQuestion = "Why do exploration geologists run atmospheric correction (like FLAASH) in ENVI before matching pixels to the USGS Spectral Library?",
            scenarioOptions = listOf("To convert raw radiance into true surface reflectance", "To compress audio files", "To compute Bouguer gravity"),
            answerIndex = 0,
            scenarioTipAr = "مكتبة USGS مخزنة كقيم انعكاس سطحي (Reflectance)، لذا يجب إزالة أثر الغلاف الجوي أولاً للمقارنة الصحيحة."
        ),
        GeoSoftwareGuide(
            id = "geopython",
            name = "Python for Geophysics (ObsPy, Segyio, Lasio, PyGIMLi)",
            categoryEn = "GIS, Remote Sensing & Geo-Python",
            categoryAr = "نظم المعلومات والاستشعار وبرمجة بايثون",
            overviewEn = "Modern open-source Python ecosystem automating seismic reading (segyio), earthquake waveforms (ObsPy), well-log LAS parsing (lasio), and ERT/refraction inversion (PyGIMLi).",
            overviewAr = "منظومة بايثون العلمية الحديثة لأتمتة قراءة ملفات السيزميك وتسجيلات الآبار والزلازل والعكس الجيوفيزيائي.",
            workflowSteps = listOf(
                "1. lasio: las = lasio.read('well_A1.las'); df = las.df() → Pandas petrophysics" to "مكتبة Lasio لقراءة ملفات تسجيلات الآبار LAS وتحليلها في Pandas.",
                "2. segyio: with segyio.open('cube.sgy') as f: inline = f.iline[120]" to "مكتبة Segyio لقراءة مقاطع ومكعبات السيزميك SEG-Y بسرعة فائقة.",
                "3. ObsPy: st = obspy.read(); st.filter('bandpass', freqmin=1, freqmax=10)" to "مكتبة ObsPy لتحليل الموجات الزلزالية وتطبيق الفلاتر الترددية.",
                "4. PyGIMLi: ert.ERTManager('survey.dat').invert() → 2D/3D open-source inversion" to "مكتبة PyGIMLi لإجراء العكس الجيوفيزيائي لبيانات ERT والانكسار."
            ),
            menuTerminology = listOf(
                "lasio.read('well.las')" to "قراءة ملفات تسجيلات الآبار القياسية LAS",
                "segyio.open('3d.sgy')" to "قراءة وكتابة ملفات البيانات السيزمية SEG-Y",
                "obspy.Stream.filter('bandpass')" to "تصفية الترددات في التسجيلات الزلزالية",
                "pygimli.physics.ert" to "وحدة العكس والنمذجة للمسوح الكهربائية"
            ),
            scenarioQuestion = "Which Python library is specifically designed to read and convert well-log .LAS files directly into a Pandas DataFrame?",
            scenarioOptions = listOf("lasio", "pygame", "flask"),
            answerIndex = 0,
            scenarioTipAr = "مكتبة lasio هي المعيار الأشهر في بايثون لقراءة ملفات تسجيلات الآبار .LAS وتحويلها إلى Pandas DataFrame."
        )
    )
}
