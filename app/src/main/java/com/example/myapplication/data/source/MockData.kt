package com.example.myapplication.data.source

import com.example.myapplication.data.model.*

object MockData {

    // --- USERS ---

    val teacherManager = User(
        id = "user_mgr_1",
        name = "Ustadh Bilal Hussein",
        email = "manager@hifztracker.com",
        role = UserRole.TEACHER_MANAGER,
        phoneNumber = "+1234567891",
        avatarUrl = "https://i.pravatar.cc/150?img=12"
    )

    val teacher1 = User(
        id = "user_teacher_1",
        name = "Sheikh Muhammad Ali",
        email = "muhammad.ali@hifztracker.com",
        role = UserRole.TEACHER,
        phoneNumber = "+1234567892",
        avatarUrl = "https://i.pravatar.cc/150?img=13",
        studentIds = listOf("user_student_1", "user_student_3")
    )

    val teacher2 = User(
        id = "user_teacher_2",
        name = "Ustadha Fatima Al-Zahra",
        email = "fatima.zahra@hifztracker.com",
        role = UserRole.TEACHER,
        phoneNumber = "+1234567893",
        avatarUrl = "https://i.pravatar.cc/150?img=5",
        studentIds = listOf("user_student_2", "user_student_4")
    )

    val student1 = User(
        id = "user_student_1",
        name = "Zayd Ibn Thabit",
        email = "zayd@hifztracker.com",
        role = UserRole.STUDENT,
        phoneNumber = "+1234567894",
        avatarUrl = "https://i.pravatar.cc/150?img=33",
        assignedTeacherId = teacher1.id,
        studentProfile = StudentProfile(
            currentJuz = 1,
            currentSurahNumber = 2,
            currentAyahNumber = 45,
            assignedGroup = "Halaqah Al-Nur",
            dailySabaqTarget = "1 Page (Page 6)",
            dailySabqiTarget = "Pages 1 - 5",
            dailyManzilTarget = "Juz 30",
            totalAyahsMemorized = 52,
            totalSurahsCompleted = 4
        )
    )

    val student2 = User(
        id = "user_student_2",
        name = "Aisha Al-Siddiqah",
        email = "aisha@hifztracker.com",
        role = UserRole.STUDENT,
        phoneNumber = "+1234567895",
        avatarUrl = "https://i.pravatar.cc/150?img=47",
        assignedTeacherId = teacher2.id,
        studentProfile = StudentProfile(
            currentJuz = 15,
            currentSurahNumber = 18,
            currentAyahNumber = 1,
            assignedGroup = "Halaqah Al-Firdaws",
            dailySabaqTarget = "2 Pages",
            dailySabqiTarget = "0.5 Juz (Juz 14)",
            dailyManzilTarget = "1 Juz (Juz 5)",
            totalAyahsMemorized = 2850,
            totalSurahsCompleted = 24
        )
    )

    val student3 = User(
        id = "user_student_3",
        name = "Umar Farooq",
        email = "umar@hifztracker.com",
        role = UserRole.STUDENT,
        phoneNumber = "+1234567896",
        avatarUrl = "https://i.pravatar.cc/150?img=60",
        assignedTeacherId = teacher1.id,
        studentProfile = StudentProfile(
            currentJuz = 30,
            currentSurahNumber = 78,
            currentAyahNumber = 1,
            assignedGroup = "Halaqah Al-Nur",
            dailySabaqTarget = "1 Surah",
            dailySabqiTarget = "5 Surahs",
            dailyManzilTarget = "Half Juz",
            totalAyahsMemorized = 560,
            totalSurahsCompleted = 32
        )
    )

    val student4 = User(
        id = "user_student_4",
        name = "Yusuf Mansoor",
        email = "yusuf@hifztracker.com",
        role = UserRole.STUDENT,
        phoneNumber = "+1234567897",
        avatarUrl = "https://i.pravatar.cc/150?img=68",
        assignedTeacherId = teacher2.id,
        studentProfile = StudentProfile(
            currentJuz = 29,
            currentSurahNumber = 67,
            currentAyahNumber = 1,
            assignedGroup = "Halaqah Al-Firdaws",
            dailySabaqTarget = "1 Page",
            dailySabqiTarget = "5 Pages",
            dailyManzilTarget = "1 Juz",
            totalAyahsMemorized = 950,
            totalSurahsCompleted = 12
        )
    )

    val usersList = listOf(teacherManager, teacher1, teacher2, student1, student2, student3, student4)

    private val currentTime = System.currentTimeMillis()
    private val hourInMs = 3600000L

    val loginHistoryList = listOf(
        LoginHistoryRecord(
            id = "log_hist_1",
            userId = teacher1.id,
            userName = teacher1.name,
            role = UserRole.TEACHER,
            loginTimestamp = currentTime - hourInMs * 1,
            ipAddress = "192.168.1.101",
            deviceName = "Android Tablet (Halaqah Room A)",
            status = "SUCCESS"
        ),
        LoginHistoryRecord(
            id = "log_hist_2",
            userId = teacher2.id,
            userName = teacher2.name,
            role = UserRole.TEACHER,
            loginTimestamp = currentTime - hourInMs * 3,
            ipAddress = "192.168.1.105",
            deviceName = "Tablet / Chrome Web",
            status = "SUCCESS"
        ),
        LoginHistoryRecord(
            id = "log_hist_3",
            userId = teacherManager.id,
            userName = teacherManager.name,
            role = UserRole.TEACHER_MANAGER,
            loginTimestamp = currentTime - hourInMs * 5,
            ipAddress = "192.168.1.50",
            deviceName = "Workstation Desktop",
            status = "SUCCESS"
        ),
        LoginHistoryRecord(
            id = "log_hist_5",
            userId = teacher1.id,
            userName = teacher1.name,
            role = UserRole.TEACHER,
            loginTimestamp = currentTime - hourInMs * 24,
            ipAddress = "192.168.1.101",
            deviceName = "Android Tablet (Halaqah Room A)",
            status = "SUCCESS"
        )
    )

    // --- QURAN SURAHS ---

    val surahsList = listOf(
        Surah(1, "الفاتحة", "Al-Fatihah", "The Opening", RevelationType.MECCAN, 7, 1, 1),
        Surah(2, "البقرة", "Al-Baqarah", "The Cow", RevelationType.MEDINAN, 286, 1, 3),
        Surah(3, "آل عمران", "Ali 'Imran", "Family of Imran", RevelationType.MEDINAN, 200, 3, 4),
        Surah(18, "الكهف", "Al-Kahf", "The Cave", RevelationType.MECCAN, 110, 15, 16),
        Surah(36, "يس", "Yaseen", "Ya Sin", RevelationType.MECCAN, 83, 22, 23),
        Surah(55, "الرحمن", "Ar-Rahman", "The Beneficent", RevelationType.MEDINAN, 78, 27, 27),
        Surah(56, "الواقعة", "Al-Waqi'ah", "The Inevitable", RevelationType.MECCAN, 96, 27, 27),
        Surah(67, "الملك", "Al-Mulk", "The Sovereignty", RevelationType.MECCAN, 30, 29, 29),
        Surah(78, "النبأ", "An-Naba'", "The Tidings", RevelationType.MECCAN, 40, 30, 30),
        Surah(112, "الإخلاص", "Al-Ikhlas", "Sincerity", RevelationType.MECCAN, 4, 30, 30),
        Surah(113, "الفلق", "Al-Falaq", "The Daybreak", RevelationType.MECCAN, 5, 30, 30),
        Surah(114, "الناس", "An-Nas", "Mankind", RevelationType.MECCAN, 6, 30, 30)
    )

    // --- AYAHS ---

    val ayahsMap = mapOf(
        1 to listOf(
            Ayah(1, 1, 1, 1, 1, "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ", "In the name of Allah, the Entirely Merciful, the Especially Merciful.", "Bismillaahir Rahmaanir Raheem"),
            Ayah(2, 1, 2, 1, 1, "الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ", "[All] praise is [due] to Allah, Lord of the worlds -", "Alhamdu lillaahi Rabbil 'aalameen"),
            Ayah(3, 1, 3, 1, 1, "الرَّحْمَٰنِ الرَّحِيمِ", "The Entirely Merciful, the Especially Merciful,", "Ar-Rahmaanir-Raheem"),
            Ayah(4, 1, 4, 1, 1, "مَالِكِ يَوْمِ الدِّينِ", "Sovereign of the Day of Recompense.", "Maaliki Yawmid-Deen"),
            Ayah(5, 1, 5, 1, 1, "إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ", "It is You we worship and You we ask for help.", "Iyyaaka na'budu wa iyyaaka nasta'een"),
            Ayah(6, 1, 6, 1, 1, "اهْدِنَا الصِّرَاطَ الْمُسْتَقِيمَ", "Guide us to the straight path -", "Ihdinas-Siraatal-Mustaqeem"),
            Ayah(7, 1, 7, 1, 1, "صِرَاطَ الَّذِينَ أَنْعَمْتَ عَلَيْهِمْ غَيْرِ الْمَغْضُوبِ عَلَيْهِمْ وَلَا الضَّالِّينَ", "The path of those upon whom You have bestowed favor, not of those who have evoked [Your] anger or of those who are astray.", "Siraatal-lazeena an'amta 'alaihim ghayril-maghdoobi 'alaihim wa lad-daalleen")
        ),
        2 to listOf(
            Ayah(1, 2, 8, 1, 2, "الم", "Alif, Lam, Meem.", "Alif-Laam-Meem"),
            Ayah(2, 2, 9, 1, 2, "ذَٰلِكَ الْكِتَابُ لَا رَيْبَ ۛ فِيهِ ۛ هُدًى لِّلْمُتَّقِينَ", "This is the Book about which there is no doubt, a guidance for those conscious of Allah -", "Zaalikal Kitaabu laa raiba feeh; hudal lilmuttaqeen"),
            Ayah(3, 2, 10, 1, 2, "الَّذِينَ يُؤْمِنُونَ بِالْغَيْبِ وَيُقِيمُونَ الصَّلَاةَ وَمِمَّا رَزَقْنَاهُمْ يُنفِقُونَ", "Who believe in the unseen, establish prayer, and spend out of what We have provided for them,", "Allazeena yu'minoona bilghaibi wa yuqeemoonas-salaata wa mimmaa razaqnaahum yunfiqoon"),
            Ayah(4, 2, 11, 1, 2, "وَالَّذِينَ يُؤْمِنُونَ بِمَا أُنزِلَ إِلَيْكَ وَمَا أُنزِلَ مِن قَبْلِكَ وَبِالْآخِرَةِ هُمْ يُوقِنُونَ", "And who believe in what has been revealed to you, [O Muhammad], and what was revealed before you, and of the Hereafter they are certain [in faith].", "Wallazeena yu'minoona bimaaa unzila ilaika wa maaa unzila min qablika wa bil Aakhirati hum yooqinoon"),
            Ayah(5, 2, 12, 1, 2, "أُولَٰئِكَ عَلَىٰ هُدًى مِّن رَّبِّهِمْ ۖ وَأُولَٰئِكَ هُمُ الْمُفْلِحُونَ", "Those are upon [right] guidance from their Lord, and it is those who are the successful.", "Ulaaa'ika 'alaa hudam mir rabbihim wa ulaaa'ika humul muflihoon")
        ),
        67 to listOf(
            Ayah(1, 67, 5242, 29, 562, "تَبَارَكَ الَّذِي بِيَدِهِ الْمُلْكُ وَهُوَ عَلَىٰ كُلِّ شَيْءٍ قَدِيرٌ", "Blessed is He in whose hand is dominion, and He is over all things competent -", "Tabaarakal lazee biyadihil mulku wa Huwa 'alaa kulli shai'in Qadeer"),
            Ayah(2, 67, 5243, 29, 562, "الَّذِي خَلَقَ الْمَوْتَ وَالْحَيَاةَ لِيَبْلُوَكُمْ أَيُّكُمْ أَحْسَنُ عَمَلًا ۚ وَهُوَ الْعَزِيزُ الْغَفُورُ", "[He] who created death and life to test you [as to] which of you is best in deed - and He is the Exalted in Might, the Forgiving -", "Allazee khalaqal mawta walhayaata liyabluwakum ayyukum ahsanu 'amalaa; wa Huwal 'Azeezul Ghafoor"),
            Ayah(3, 67, 5244, 29, 562, "الَّذِي خَلَقَ سَبْعَ سَمَاوَاتٍ طِبَاقًا ۖ مَّا تَرَىٰ فِي خَلْقِ الرَّحْمَٰنِ مِن تَفَاوُتٍ", "[And] who created seven heavens in layers. You do not see in the creation of the Most Merciful any inconsistency.", "Allazee khalaqa sab'a samaawaatin tibaaqam maa taraa fee khalqir Rahmaani min tafaawut")
        ),
        78 to listOf(
            Ayah(1, 78, 5672, 30, 582, "عَمَّ يَتَسَاءَلُونَ", "About what are they asking one another?", "'Amma yatasaaa'aloon"),
            Ayah(2, 78, 5673, 30, 582, "عَنِ النَّبَإِ الْعَظِيمِ", "About the great news -", "'Anin-naba'il-'Azeem"),
            Ayah(3, 78, 5674, 30, 582, "الَّذِي هُمْ فِيهِ مُخْتَلِفُونَ", "That over which they are in disagreement.", "Allazee hum feehi mukhtalifoon"),
            Ayah(4, 78, 5675, 30, 582, "كَلَّا سَيَعْلَمُونَ", "No! They are going to know.", "Kallaa saya'lamoon"),
            Ayah(5, 78, 5676, 30, 582, "ثُمَّ كَلَّا سَيَعْلَمُونَ", "Then, no! They are going to know.", "Thumma kallaa saya'lamoon")
        ),
        112 to listOf(
            Ayah(1, 112, 6222, 30, 604, "قُلْ هُوَ اللَّهُ أَحَدٌ", "Say, \"He is Allah, [who is] One,", "Qul huwal laahu ahad"),
            Ayah(2, 112, 6223, 30, 604, "اللَّهُ الصَّمَدُ", "Allah, the Eternal Refuge.", "Allah hus-samad"),
            Ayah(3, 112, 6224, 30, 604, "لَمْ يَلِدْ وَلَمْ يُولَدْ", "He neither begets nor is born,", "Lam yalid wa lam yoolad"),
            Ayah(4, 112, 6225, 30, 604, "وَلَمْ يَكُن لَّهُ كُفُوًا أَحَدٌ", "Nor is there to Him any equivalent.\"", "Wa lam yakul-lahoo kufuwan ahad")
        ),
        113 to listOf(
            Ayah(1, 113, 6226, 30, 604, "قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ", "Say, \"I seek refuge in the Lord of daybreak", "Qul a'oozu birabbil-falaq"),
            Ayah(2, 113, 6227, 30, 604, "مِن شَرِّ مَا خَلَقَ", "From the evil of that which He created", "Min sharri ma khalaq"),
            Ayah(3, 113, 6228, 30, 604, "وَمِن شَرِّ غَاسِقٍ إِذَا وَقَبَ", "And from the evil of darkness when it settles", "Wa min sharri ghasiqin iza waqab"),
            Ayah(4, 113, 6229, 30, 604, "وَمِن شَرِّ النَّفَّاثَاتِ فِي الْعُقَدِ", "And from the evil of the blowers in knots", "Wa min sharrin-naffasaati fil 'uqad"),
            Ayah(5, 113, 6230, 30, 604, "وَمِن شَرِّ حَاسِدٍ إِذَا حَسَدَ", "And from the evil of an envier when he envies.\"", "Wa min sharri haasidin iza hasad")
        ),
        114 to listOf(
            Ayah(1, 114, 6231, 30, 604, "قُلْ أَعُوذُ بِرَبِّ النَّاسِ", "Say, \"I seek refuge in the Lord of mankind,", "Qul a'oozu birabbin naas"),
            Ayah(2, 114, 6232, 30, 604, "مَلِكِ النَّاسِ", "The Sovereign of mankind.", "Malikin naas"),
            Ayah(3, 114, 6233, 30, 604, "إِلَٰهِ النَّاسِ", "The God of mankind,", "Ilaahin naas"),
            Ayah(4, 114, 6234, 30, 604, "مِن شَرِّ الْوَسْوَاسِ الْخَنَّاسِ", "From the evil of the retreating whisperer -", "Min sharril waswaasil khannaas"),
            Ayah(5, 114, 6235, 30, 604, "الَّذِي يُوَسْوِسُ فِي صُدُورِ النَّاسِ", "Who whispers into the breasts of mankind -", "Allazee yuwaswisu fee sudoorin naas"),
            Ayah(6, 114, 6236, 30, 604, "مِنَ الْجِنَّةِ وَالنَّاسِ", "From among the jinn and mankind.\"", "Minal jinnati wan naas")
        )
    )

    // --- MISTAKE RECORDS ---

    val sampleMistakes1 = listOf(
        MistakeRecord(
            id = "mstk_101",
            category = MistakeCategory.OMISSION,
            surahNumber = 2,
            ayahNumber = 3,
            lineIndex = 2,
            audioTimestampMs = 12500L,
            severity = MistakeSeverity.MAJOR,
            note = "Omitted word 'وَأَقَامُوا الصَّلَاةَ' during recitation"
        ),
        MistakeRecord(
            id = "mstk_102",
            category = MistakeCategory.TAJWEED,
            surahNumber = 2,
            ayahNumber = 4,
            lineIndex = 3,
            audioTimestampMs = 24100L,
            severity = MistakeSeverity.MINOR,
            note = "Ikhfa timing was too brief on 'مِن قَبْلِكَ'"
        )
    )

    val sampleMistakes2 = listOf(
        MistakeRecord(
            id = "mstk_201",
            category = MistakeCategory.SUBSTITUTION,
            surahNumber = 78,
            ayahNumber = 2,
            lineIndex = 1,
            audioTimestampMs = 8200L,
            severity = MistakeSeverity.MINOR,
            note = "Substituted Fatha for Kasra on 'الْعَظِيمِ'"
        ),
        MistakeRecord(
            id = "mstk_202",
            category = MistakeCategory.REPETITION,
            surahNumber = 78,
            ayahNumber = 4,
            lineIndex = 2,
            audioTimestampMs = 15300L,
            severity = MistakeSeverity.MINOR,
            note = "Hesitated and repeated 'كَلَّا سَيَعْلَمُونَ' twice"
        )
    )

    val sampleMistakes3 = listOf(
        MistakeRecord(
            id = "mstk_301",
            category = MistakeCategory.TAJWEED,
            surahNumber = 112,
            ayahNumber = 4,
            lineIndex = 1,
            audioTimestampMs = 11000L,
            severity = MistakeSeverity.MINOR,
            note = "Did not apply Idgham without Ghunna on 'كُفُوًا أَحَدٌ'"
        )
    )

    // --- HIFZ LOGS ---

    val now = System.currentTimeMillis()
    val dayInMs = 86400000L

    val hifzLogsList = mutableListOf(
        HifzLog(
            id = "log_101",
            studentId = student1.id,
            studentName = student1.name,
            teacherId = teacher1.id,
            date = now - dayInMs * 1,
            logType = LogType.SABAQ,
            surahNumber = 2,
            surahName = "Al-Baqarah",
            startAyah = 1,
            endAyah = 5,
            juzNumber = 1,
            pageNumber = 2,
            status = LogStatus.PASSED,
            grade = HifzGrade.GOOD,
            mistakes = sampleMistakes1,
            teacherReview = TeacherReview(
                id = "rev_101",
                logId = "log_101",
                teacherId = teacher1.id,
                teacherName = teacher1.name,
                rating = 4,
                feedback = "Good effort, Zayd! Pay closer attention to line 2 omission and practice Mad lengthenings.",
                reviewedAt = now - dayInMs * 1 + 3600000L
            ),
            notes = "Student recorded in Halqa B room."
        ),
        HifzLog(
            id = "log_102",
            studentId = student1.id,
            studentName = student1.name,
            teacherId = teacher1.id,
            date = now - dayInMs * 1,
            logType = LogType.SABQI,
            surahNumber = 1,
            surahName = "Al-Fatihah",
            startAyah = 1,
            endAyah = 7,
            juzNumber = 1,
            pageNumber = 1,
            status = LogStatus.PASSED,
            grade = HifzGrade.EXCELLENT,
            mistakes = emptyList(),
            teacherReview = TeacherReview(
                id = "rev_102",
                logId = "log_102",
                teacherId = teacher1.id,
                teacherName = teacher1.name,
                rating = 5,
                feedback = "Flawless recitation of Sabqi. Excellent makharij!",
                reviewedAt = now - dayInMs * 1 + 3800000L
            )
        ),
        HifzLog(
            id = "log_103",
            studentId = student1.id,
            studentName = student1.name,
            teacherId = teacher1.id,
            date = now - dayInMs * 2,
            logType = LogType.MANZIL,
            surahNumber = 112,
            surahName = "Al-Ikhlas",
            startAyah = 1,
            endAyah = 4,
            juzNumber = 30,
            pageNumber = 604,
            status = LogStatus.PASSED,
            grade = HifzGrade.GOOD,
            mistakes = sampleMistakes3,
            teacherReview = TeacherReview(
                id = "rev_103",
                logId = "log_103",
                teacherId = teacher1.id,
                teacherName = teacher1.name,
                rating = 4,
                feedback = "Solid revision. Just practice Tanween rules.",
                reviewedAt = now - dayInMs * 2 + 5000000L
            )
        ),
        HifzLog(
            id = "log_201",
            studentId = student3.id,
            studentName = student3.name,
            teacherId = teacher1.id,
            date = now,
            logType = LogType.SABAQ,
            surahNumber = 78,
            surahName = "An-Naba'",
            startAyah = 1,
            endAyah = 10,
            juzNumber = 30,
            pageNumber = 582,
            status = LogStatus.PENDING_REVIEW,
            grade = HifzGrade.AVERAGE,
            mistakes = sampleMistakes2,
            notes = "Submitted audio recitation for review."
        ),
        HifzLog(
            id = "log_301",
            studentId = student2.id,
            studentName = student2.name,
            teacherId = teacher2.id,
            date = now - dayInMs * 1,
            logType = LogType.SABAQ,
            surahNumber = 67,
            surahName = "Al-Mulk",
            startAyah = 1,
            endAyah = 10,
            juzNumber = 29,
            pageNumber = 562,
            status = LogStatus.PASSED,
            grade = HifzGrade.EXCELLENT,
            mistakes = emptyList(),
            teacherReview = TeacherReview(
                id = "rev_301",
                logId = "log_301",
                teacherId = teacher2.id,
                teacherName = teacher2.name,
                rating = 5,
                feedback = "MashaAllah Aisha! Perfect recitation and stunning Tajweed.",
                reviewedAt = now - dayInMs * 1 + 2000000L
            )
        )
    )

    // --- REVISION SCHEDULES ---

    val revisionSchedulesList = listOf(
        RevisionSchedule(
            id = "sched_101",
            studentId = student1.id,
            studentName = student1.name,
            scheduleDate = now,
            sabaqTarget = Portion(2, "Al-Baqarah", 6, 12, 1, 2, 3),
            sabqiTarget = Portion(2, "Al-Baqarah", 1, 5, 1, 2, 2),
            manzilTarget = Portion(112, "Al-Ikhlas", 1, 4, 30, 604, 604),
            isCompleted = false,
            notes = "Focus on fluency for Al-Baqarah Ayahs 6-12"
        ),
        RevisionSchedule(
            id = "sched_201",
            studentId = student2.id,
            studentName = student2.name,
            scheduleDate = now,
            sabaqTarget = Portion(18, "Al-Kahf", 1, 10, 15, 293, 294),
            sabqiTarget = Portion(67, "Al-Mulk", 1, 30, 29, 562, 564),
            manzilTarget = Portion(36, "Yaseen", 1, 83, 22, 440, 445),
            isCompleted = true,
            notes = "Completed morning halaqah schedule"
        ),
        RevisionSchedule(
            id = "sched_301",
            studentId = student3.id,
            studentName = student3.name,
            scheduleDate = now,
            sabaqTarget = Portion(78, "An-Naba'", 1, 15, 30, 582, 582),
            sabqiTarget = Portion(113, "Al-Falaq", 1, 5, 30, 604, 604),
            manzilTarget = Portion(114, "An-Nas", 1, 6, 30, 604, 604),
            isCompleted = false,
            notes = "Revise An-Naba' after Asr prayer"
        )
    )

    // --- TEACHER ASSIGNMENTS ---

    val teacherAssignmentsList = listOf(
        TeacherAssignment(
            id = "assign_101",
            studentId = student1.id,
            teacherId = teacher1.id,
            surahNumber = 2,
            surahName = "Al-Baqarah",
            startAyah = 1,
            endAyah = 5,
            logType = LogType.SABAQ,
            createdTimestamp = now - dayInMs * 3,
            dueDateTimestamp = now + dayInMs * 2,
            status = AssignmentStatus.APPROVED,
            notes = "Memorize Al-Baqarah 1-5 with correct Tajweed",
            submissionTimestamp = now - dayInMs * 2,
            reviewedTimestamp = now - dayInMs * 1,
            studentNotes = "Recited carefully",
            audioRecordingPath = "/tmp/zayd_baqarah_1_5.m4a"
        ),
        TeacherAssignment(
            id = "assign_102",
            studentId = student1.id,
            teacherId = teacher1.id,
            surahNumber = 2,
            surahName = "Al-Baqarah",
            startAyah = 6,
            endAyah = 10,
            logType = LogType.SABAQ,
            createdTimestamp = now - dayInMs * 1,
            dueDateTimestamp = now + dayInMs * 1,
            status = AssignmentStatus.ASSIGNED,
            notes = "Next Sabaq portion: Al-Baqarah 6-10"
        ),
        TeacherAssignment(
            id = "assign_201",
            studentId = student3.id,
            teacherId = teacher1.id,
            surahNumber = 78,
            surahName = "An-Naba'",
            startAyah = 1,
            endAyah = 10,
            logType = LogType.SABAQ,
            createdTimestamp = now - dayInMs * 1,
            dueDateTimestamp = now + dayInMs * 1,
            status = AssignmentStatus.SUBMITTED,
            submissionTimestamp = now - 3600000L * 2,
            notes = "Memorize An-Naba' 1-10",
            studentNotes = "Recorded recitation attached for Ustadh Ali",
            audioRecordingPath = "/tmp/umar_naba_1_10.m4a"
        ),
        TeacherAssignment(
            id = "assign_301",
            studentId = student2.id,
            teacherId = teacher2.id,
            surahNumber = 67,
            surahName = "Al-Mulk",
            startAyah = 1,
            endAyah = 10,
            logType = LogType.SABAQ,
            createdTimestamp = now - dayInMs * 2,
            dueDateTimestamp = now + dayInMs * 3,
            status = AssignmentStatus.APPROVED,
            submissionTimestamp = now - dayInMs * 1,
            reviewedTimestamp = now - dayInMs * 1 + 3600000L,
            notes = "Al-Mulk Sabaq assignment"
        ),
        TeacherAssignment(
            id = "assign_401",
            studentId = student4.id,
            teacherId = teacher2.id,
            surahNumber = 112,
            surahName = "Al-Ikhlas",
            startAyah = 1,
            endAyah = 4,
            logType = LogType.MANZIL,
            createdTimestamp = now - dayInMs * 4,
            dueDateTimestamp = now - dayInMs * 1, // Overdue
            status = AssignmentStatus.REVISION_REQUESTED,
            notes = "Review Al-Ikhlas Manzil",
            teacherReviewNotes = "Please revise Ghunna rules and resubmit."
        )
    )
}
