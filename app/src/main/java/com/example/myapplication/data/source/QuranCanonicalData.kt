package com.example.myapplication.data.source

import com.example.myapplication.data.model.Ayah
import com.example.myapplication.data.model.QuranJuz
import com.example.myapplication.data.model.RevelationType
import com.example.myapplication.data.model.Surah

object QuranCanonicalData {

    val allSurahs: List<Surah> = listOf(
        Surah(1, "الفاتحة", "Al-Fatihah", "The Opening", RevelationType.MECCAN, 7, 1, 1),
        Surah(2, "البقرة", "Al-Baqarah", "The Cow", RevelationType.MEDINAN, 286, 1, 3),
        Surah(3, "آل عمران", "Ali 'Imran", "Family of Imran", RevelationType.MEDINAN, 200, 3, 4),
        Surah(4, "النساء", "An-Nisa'", "The Women", RevelationType.MEDINAN, 176, 4, 6),
        Surah(5, "المائدة", "Al-Ma'idah", "The Table Spread", RevelationType.MEDINAN, 120, 6, 7),
        Surah(6, "الأنعام", "Al-An'am", "The Cattle", RevelationType.MECCAN, 165, 7, 8),
        Surah(7, "الأعراف", "Al-A'raf", "The Heights", RevelationType.MECCAN, 206, 8, 9),
        Surah(8, "الأنفال", "Al-Anfal", "The Spoils of War", RevelationType.MEDINAN, 75, 9, 10),
        Surah(9, "التوبة", "At-Tawbah", "The Repentance", RevelationType.MEDINAN, 129, 10, 11),
        Surah(10, "يونس", "Yunus", "Jonah", RevelationType.MECCAN, 109, 11, 11),
        Surah(11, "هود", "Hud", "Hud", RevelationType.MECCAN, 123, 11, 12),
        Surah(12, "يوسف", "Yusuf", "Joseph", RevelationType.MECCAN, 111, 12, 13),
        Surah(13, "الرعد", "Ar-Ra'd", "The Thunder", RevelationType.MEDINAN, 43, 13, 13),
        Surah(14, "إبراهيم", "Ibrahim", "Abraham", RevelationType.MECCAN, 52, 13, 13),
        Surah(15, "الحجر", "Al-Hijr", "The Rocky Tract", RevelationType.MECCAN, 99, 14, 14),
        Surah(16, "النحل", "An-Nahl", "The Bee", RevelationType.MECCAN, 128, 14, 14),
        Surah(17, "الإسراء", "Al-Isra'", "The Night Journey", RevelationType.MECCAN, 111, 15, 15),
        Surah(18, "الكهف", "Al-Kahf", "The Cave", RevelationType.MECCAN, 110, 15, 16),
        Surah(19, "مريم", "Maryam", "Mary", RevelationType.MECCAN, 98, 16, 16),
        Surah(20, "طه", "Ta-Ha", "Ta-Ha", RevelationType.MECCAN, 135, 16, 16),
        Surah(21, "الأنبياء", "Al-Anbiya'", "The Prophets", RevelationType.MECCAN, 112, 17, 17),
        Surah(22, "الحج", "Al-Hajj", "The Pilgrimage", RevelationType.MEDINAN, 78, 17, 17),
        Surah(23, "المؤمنون", "Al-Mu'minun", "The Believers", RevelationType.MECCAN, 118, 18, 18),
        Surah(24, "النور", "An-Nur", "The Light", RevelationType.MEDINAN, 64, 18, 18),
        Surah(25, "الفرقان", "Al-Furqan", "The Criterion", RevelationType.MECCAN, 77, 18, 19),
        Surah(26, "الشعراء", "Ash-Shu'ara'", "The Poets", RevelationType.MECCAN, 227, 19, 19),
        Surah(27, "النمل", "An-Naml", "The Ant", RevelationType.MECCAN, 93, 19, 20),
        Surah(28, "القصص", "Al-Qasas", "The Stories", RevelationType.MECCAN, 88, 20, 20),
        Surah(29, "العنكبوت", "Al-'Ankabut", "The Spider", RevelationType.MECCAN, 69, 20, 21),
        Surah(30, "الروم", "Ar-Rum", "The Romans", RevelationType.MECCAN, 60, 21, 21),
        Surah(31, "لقمان", "Luqman", "Luqman", RevelationType.MECCAN, 34, 21, 21),
        Surah(32, "السجدة", "As-Sajdah", "The Prostration", RevelationType.MECCAN, 30, 21, 21),
        Surah(33, "الأحزاب", "Al-Ahzab", "The Combined Forces", RevelationType.MEDINAN, 73, 21, 22),
        Surah(34, "سبأ", "Saba'", "Sheba", RevelationType.MECCAN, 54, 22, 22),
        Surah(35, "فاطر", "Fatir", "Originator", RevelationType.MECCAN, 45, 22, 22),
        Surah(36, "يس", "Ya-Sin", "Ya-Sin", RevelationType.MECCAN, 83, 22, 23),
        Surah(37, "الصافات", "As-Saffat", "Those who set the Ranks", RevelationType.MECCAN, 182, 23, 23),
        Surah(38, "ص", "Sad", "The Letter Sad", RevelationType.MECCAN, 88, 23, 23),
        Surah(39, "الزمر", "Az-Zumar", "The Troops", RevelationType.MECCAN, 75, 23, 24),
        Surah(40, "غافر", "Ghafir", "The Forgiver", RevelationType.MECCAN, 85, 24, 24),
        Surah(41, "فصلت", "Fussilat", "Explained in Detail", RevelationType.MECCAN, 54, 24, 25),
        Surah(42, "الشورى", "Ash-Shura", "The Consultation", RevelationType.MECCAN, 53, 25, 25),
        Surah(43, "الزخرف", "Az-Zukhruf", "The Ornaments of Gold", RevelationType.MECCAN, 89, 25, 25),
        Surah(44, "الدخان", "Ad-Dukhan", "The Smoke", RevelationType.MECCAN, 59, 25, 25),
        Surah(45, "الجاثية", "Al-Jathiyah", "The Crouching", RevelationType.MECCAN, 37, 25, 26),
        Surah(46, "الأحقاف", "Al-Ahqaf", "The Wind-Curved Sandhills", RevelationType.MECCAN, 35, 26, 26),
        Surah(47, "محمد", "Muhammad", "Muhammad", RevelationType.MEDINAN, 38, 26, 26),
        Surah(48, "الفتح", "Al-Fath", "The Victory", RevelationType.MEDINAN, 29, 26, 26),
        Surah(49, "الحجرات", "Al-Hujurat", "The Rooms", RevelationType.MEDINAN, 18, 26, 26),
        Surah(50, "ق", "Qaf", "The Letter Qaf", RevelationType.MECCAN, 45, 26, 26),
        Surah(51, "الذاريات", "Adh-Dhariyat", "The Winnowing Winds", RevelationType.MECCAN, 60, 26, 27),
        Surah(52, "الطور", "At-Tur", "The Mount", RevelationType.MECCAN, 49, 27, 27),
        Surah(53, "النجم", "An-Najm", "The Star", RevelationType.MECCAN, 62, 27, 27),
        Surah(54, "القمر", "Al-Qamar", "The Moon", RevelationType.MECCAN, 55, 27, 27),
        Surah(55, "الرحمن", "Ar-Rahman", "The Beneficent", RevelationType.MEDINAN, 78, 27, 27),
        Surah(56, "الواقعة", "Al-Waqi'ah", "The Inevitable", RevelationType.MECCAN, 96, 27, 27),
        Surah(57, "الحديد", "Al-Hadid", "The Iron", RevelationType.MEDINAN, 29, 27, 28),
        Surah(58, "المجادلة", "Al-Mujadila", "The Pleading Woman", RevelationType.MEDINAN, 22, 28, 28),
        Surah(59, "الحشر", "Al-Hashr", "The Exile", RevelationType.MEDINAN, 24, 28, 28),
        Surah(60, "الممتحنة", "Al-Mumtahanah", "She That Is to Be Examined", RevelationType.MEDINAN, 13, 28, 28),
        Surah(61, "الصف", "As-Saff", "The Ranks", RevelationType.MEDINAN, 14, 28, 28),
        Surah(62, "الجمعة", "Al-Jumu'ah", "The Congregation, Friday", RevelationType.MEDINAN, 11, 28, 28),
        Surah(63, "المنافقون", "Al-Munafiqun", "The Hypocrites", RevelationType.MEDINAN, 11, 28, 28),
        Surah(64, "التغابن", "At-Taghabun", "The Mutual Disillusion", RevelationType.MEDINAN, 18, 28, 28),
        Surah(65, "الطلاق", "At-Talaq", "The Divorce", RevelationType.MEDINAN, 12, 28, 28),
        Surah(66, "التحريم", "At-Tahrim", "The Prohibition", RevelationType.MEDINAN, 12, 28, 28),
        Surah(67, "الملك", "Al-Mulk", "The Sovereignty", RevelationType.MECCAN, 30, 29, 29),
        Surah(68, "القلم", "Al-Qalam", "The Pen", RevelationType.MECCAN, 52, 29, 29),
        Surah(69, "الحاقة", "Al-Haqqah", "The Reality", RevelationType.MECCAN, 52, 29, 29),
        Surah(70, "المعارج", "Al-Ma'arij", "The Ascending Stairways", RevelationType.MECCAN, 44, 29, 29),
        Surah(71, "نوح", "Nuh", "Noah", RevelationType.MECCAN, 28, 29, 29),
        Surah(72, "الجن", "Al-Jinn", "The Jinn", RevelationType.MECCAN, 28, 29, 29),
        Surah(73, "المزمل", "Al-Muzzammil", "The Enshrouded One", RevelationType.MECCAN, 20, 29, 29),
        Surah(74, "المدثر", "Al-Muddaththir", "The Cloaked One", RevelationType.MECCAN, 56, 29, 29),
        Surah(75, "القيامة", "Al-Qiyamah", "The Resurrection", RevelationType.MECCAN, 40, 29, 29),
        Surah(76, "الإنسان", "Al-Insan", "The Human", RevelationType.MEDINAN, 31, 29, 29),
        Surah(77, "المرسلات", "Al-Mursalat", "The Emissaries", RevelationType.MECCAN, 50, 29, 29),
        Surah(78, "النبأ", "An-Naba'", "The Tidings", RevelationType.MECCAN, 40, 30, 30),
        Surah(79, "النازعات", "An-Nazi'at", "Those Who Drag Forth", RevelationType.MECCAN, 46, 30, 30),
        Surah(80, "عبس", "'Abasa", "He Frowned", RevelationType.MECCAN, 42, 30, 30),
        Surah(81, "التكوير", "At-Takwir", "The Overthrowing", RevelationType.MECCAN, 29, 30, 30),
        Surah(82, "الانفطار", "Al-Infitar", "The Cleaving", RevelationType.MECCAN, 19, 30, 30),
        Surah(83, "المطففين", "Al-Mutaffifin", "The Defrauding", RevelationType.MECCAN, 36, 30, 30),
        Surah(84, "الانشقاق", "Al-Inshiqaq", "The Splitting Open", RevelationType.MECCAN, 25, 30, 30),
        Surah(85, "البروج", "Al-Buruj", "The Constellations", RevelationType.MECCAN, 22, 30, 30),
        Surah(86, "الطارق", "At-Tariq", "The Nightcomer", RevelationType.MECCAN, 17, 30, 30),
        Surah(87, "الأعلى", "Al-A'la", "The Most High", RevelationType.MECCAN, 19, 30, 30),
        Surah(88, "الغاشية", "Al-Ghashiyah", "The Overwhelming", RevelationType.MECCAN, 26, 30, 30),
        Surah(89, "الفجر", "Al-Fajr", "The Dawn", RevelationType.MECCAN, 30, 30, 30),
        Surah(90, "البلد", "Al-Balad", "The City", RevelationType.MECCAN, 20, 30, 30),
        Surah(91, "الشمس", "Ash-Shams", "The Sun", RevelationType.MECCAN, 15, 30, 30),
        Surah(92, "الليل", "Al-Layl", "The Night", RevelationType.MECCAN, 21, 30, 30),
        Surah(93, "الضحى", "Ad-Duha", "The Morning Hours", RevelationType.MECCAN, 11, 30, 30),
        Surah(94, "الشرح", "Ash-Sharh", "The Relief", RevelationType.MECCAN, 8, 30, 30),
        Surah(95, "التين", "At-Tin", "The Fig", RevelationType.MECCAN, 8, 30, 30),
        Surah(96, "العلق", "Al-'Alaq", "The Clot", RevelationType.MECCAN, 19, 30, 30),
        Surah(97, "القدر", "Al-Qadr", "The Power", RevelationType.MECCAN, 5, 30, 30),
        Surah(98, "البينة", "Al-Bayyinah", "The Clear Proof", RevelationType.MEDINAN, 8, 30, 30),
        Surah(99, "الزلزلة", "Az-Zalzalah", "The Earthquake", RevelationType.MEDINAN, 8, 30, 30),
        Surah(100, "العاديات", "Al-'Adiyat", "The Courser", RevelationType.MECCAN, 11, 30, 30),
        Surah(101, "القارعة", "Al-Qari'ah", "The Calamity", RevelationType.MECCAN, 11, 30, 30),
        Surah(102, "التكاثر", "At-Takathur", "The Rivalry in World Increase", RevelationType.MECCAN, 8, 30, 30),
        Surah(103, "العصر", "Al-'Asr", "The Declining Day", RevelationType.MECCAN, 3, 30, 30),
        Surah(104, "الهمزة", "Al-Humazah", "The Traducer", RevelationType.MECCAN, 9, 30, 30),
        Surah(105, "الفيل", "Al-Fil", "The Elephant", RevelationType.MECCAN, 5, 30, 30),
        Surah(106, "قريش", "Quraysh", "Quraysh", RevelationType.MECCAN, 4, 30, 30),
        Surah(107, "الماعون", "Al-Ma'un", "The Small Kindnesses", RevelationType.MECCAN, 7, 30, 30),
        Surah(108, "الكوثر", "Al-Kawthar", "The Abundance", RevelationType.MECCAN, 3, 30, 30),
        Surah(109, "الكافرون", "Al-Kafirun", "The Disbelievers", RevelationType.MECCAN, 6, 30, 30),
        Surah(110, "النصر", "An-Nasr", "The Divine Support", RevelationType.MEDINAN, 3, 30, 30),
        Surah(111, "المسد", "Al-Masad", "The Palm Fiber", RevelationType.MECCAN, 5, 30, 30),
        Surah(112, "الإخلاص", "Al-Ikhlas", "The Sincerity", RevelationType.MECCAN, 4, 30, 30),
        Surah(113, "الفلق", "Al-Falaq", "The Daybreak", RevelationType.MECCAN, 5, 30, 30),
        Surah(114, "الناس", "An-Nas", "Mankind", RevelationType.MECCAN, 6, 30, 30)
    )

    val allJuz: List<QuranJuz> = (1..30).map { juzNum ->
        val startSurah = when (juzNum) {
            1 -> 1; 2 -> 2; 3 -> 2; 4 -> 3; 5 -> 4; 6 -> 4; 7 -> 5; 8 -> 6; 9 -> 7; 10 -> 8
            11 -> 9; 12 -> 11; 13 -> 12; 14 -> 15; 15 -> 17; 16 -> 18; 17 -> 21; 18 -> 23; 19 -> 25; 20 -> 27
            21 -> 29; 22 -> 33; 23 -> 36; 24 -> 39; 25 -> 41; 26 -> 46; 27 -> 51; 28 -> 58; 29 -> 67; 30 -> 78
            else -> 1
        }
        val startAyah = when (juzNum) {
            1 -> 1; 2 -> 142; 3 -> 253; 4 -> 93; 5 -> 24; 6 -> 148; 7 -> 82; 8 -> 111; 9 -> 88; 10 -> 41
            11 -> 93; 12 -> 6; 13 -> 53; 14 -> 1; 15 -> 1; 16 -> 75; 17 -> 1; 18 -> 1; 19 -> 21; 20 -> 56
            21 -> 46; 22 -> 31; 23 -> 28; 24 -> 32; 25 -> 47; 26 -> 1; 27 -> 31; 28 -> 1; 29 -> 1; 30 -> 1
            else -> 1
        }
        val endSurah = when (juzNum) {
            1 -> 2; 2 -> 2; 3 -> 3; 4 -> 4; 5 -> 4; 6 -> 5; 7 -> 6; 8 -> 7; 9 -> 8; 10 -> 9
            11 -> 11; 12 -> 12; 13 -> 14; 14 -> 16; 15 -> 18; 16 -> 20; 17 -> 22; 18 -> 25; 19 -> 27; 20 -> 29
            21 -> 33; 22 -> 36; 23 -> 39; 24 -> 41; 25 -> 45; 26 -> 51; 27 -> 57; 28 -> 66; 29 -> 77; 30 -> 114
            else -> 114
        }
        val endAyah = when (juzNum) {
            1 -> 141; 2 -> 252; 3 -> 92; 4 -> 23; 5 -> 147; 6 -> 81; 7 -> 110; 8 -> 87; 9 -> 40; 10 -> 92
            11 -> 5; 12 -> 52; 13 -> 52; 14 -> 128; 15 -> 74; 16 -> 135; 17 -> 78; 18 -> 20; 19 -> 55; 20 -> 45
            21 -> 30; 22 -> 27; 23 -> 31; 24 -> 46; 25 -> 37; 26 -> 30; 27 -> 29; 28 -> 12; 29 -> 50; 30 -> 6
            else -> 6
        }
        QuranJuz(juzNum, startSurah, startAyah, endSurah, endAyah)
    }

    val authenticAyahsMap: Map<Int, List<Ayah>> = mapOf(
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
            Ayah(5, 2, 12, 1, 2, "أُولَٰئِكَ عَلَىٰ هُدًى مِّن رَّبِّهِمْ ۖ وَأُولَٰئِكَ هُمُ الْمُفْلِحُونَ", "Those are upon [right] guidance from their Lord, and it is those who are the successful.", "Ulaaa'ika 'alaa hudam mir rabbihim wa ulaaa'ika humul muflihoon"),
            Ayah(6, 2, 13, 1, 3, "إِنَّ الَّذِينَ كَفَرُوا سَوَاءٌ عَلَيْهِمْ أَأَنذَرْتَهُمْ أَمْ لَمْ تُنذِرْهُمْ لَا يُؤْمِنُونَ", "Indeed, those who disbelieve - it is all the same for them whether you warn them or do not warn them - they will not believe.", "Innal lazeena kafaroo sawaaa'un 'alaihim 'a-anzartahum 'am lam tunzirhum laa yu'minoon"),
            Ayah(7, 2, 14, 1, 3, "خَتَمَ اللَّهُ عَلَىٰ قُلُوبِهِمْ وَعَلَىٰ سَمْعِهِمْ ۖ وَعَلَىٰ أَبْصَارِهِمْ غِشَاوَةٌ ۖ وَلَهُمْ عَذَابٌ عَظِيمٌ", "Allah has set a seal upon their hearts and upon their hearing, and over their vision is a veil. And for them is a great punishment.", "Khatamal laahu 'alaa quloobihim wa 'alaa sam'ihim wa 'alaaa absaarihim ghishaawatunw wa lahum 'azaabun 'azeem"),
            Ayah(255, 2, 262, 3, 42, "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ ۚ لَّهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ ۗ مَن ذَا الَّذِي يَشْفَعُ عِندَهُ إِلَّا بِإِذْنِهِ ۚ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ ۖ وَلَا يُحِيطُونَ بِشَيْءٍ مِّنْ عِلْمِهِ إِلَّا بِمَا شَاءَ ۚ وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالْأَرْضَ ۖ وَلَا يَئُودُهُ حِفْظُهُمَا ۚ وَهُوَ الْعَلِيُّ الْعَظِيمُ", "Allah - there is no deity except Him, the Ever-Living, the Sustainer of all existence. Neither drowsiness overtakes Him nor sleep.", "Allaahu laaa ilaaha illaa Huwal Haiyul Qaiyoom; laa taakhuzuhoo sinatunw wa laa nawm; lahoo maa fis samaawaati wa maa fil ard")
        ),
        18 to listOf(
            Ayah(1, 18, 2141, 15, 293, "الْحَمْدُ لِلَّهِ الَّذِي أَنزَلَ عَلَىٰ عَبْدِهِ الْكِتَابَ وَلَمْ يَجْعَل لَّهُ عِوَجًا", "[All] praise is [due] to Allah, who has sent down upon His Servant the Book and has not made therein any deviance.", "Alhamdu lillaahil lazeee anzala 'alaa 'abdihil Kitaaba wa lam yaj'al lahoo 'iwajaa"),
            Ayah(2, 18, 2142, 15, 293, "قَيِّمًا لِّيُنذِرَ بَأْسًا شَدِيدًا مِّن لَّدُنْهُ وَيُبَشِّرَ الْمُؤْمِنِينَ الَّذِينَ يَعْمَلُونَ الصَّالِحَاتِ أَنَّ لَهُمْ أَجْرًا حَسَنًا", "[He has made it] straight, to warn of severe punishment from Him and to give good tidings to the believers who do righteous deeds that they will have a good reward", "Qaiyimal liyunzira ba'san shadeedam mil ladunhu wa yubashshiral mu'mineenal lazeena ya'maloonas saalihaati anna lahum ajran hasanaa"),
            Ayah(3, 18, 2143, 15, 293, "مَّاكِثِينَ فِيهِ أَبَدًا", "In which they will remain forever", "Maakiseena feehi abadaa"),
            Ayah(4, 18, 2144, 15, 293, "وَيُنذِرَ الَّذِينَ قَالُوا اتَّخَذَ اللَّهُ وَلَدًا", "And to warn those who say, \"Allah has taken a son.\"", "Wa yunziral lazeena qaalut takhazal laahu waladaa"),
            Ayah(5, 18, 2145, 15, 293, "مَّا لَهُم بِهِ مِنْ عِلْمٍ وَلَا لِآبَائِهِمْ ۚ كَبُرَتْ كَلِمَةً تَخْرُجُ مِنْ أَفْوَاهِهِمْ ۚ إِن يَقُولُونَ إِلَّا كَذِبًا", "They have no knowledge of it, nor had their fathers. Grave is the word that comes out of their mouths; they speak not except a lie.", "Maa lahum bihee min 'ilminw wa laa li aabaaa'ihim; kaburat kalimatan takhruju min afwaahihim; iny yaqooloona illaa kazibaa")
        ),
        36 to listOf(
            Ayah(1, 36, 3706, 22, 440, "يس", "Ya, Seen.", "Yaa-Seeen"),
            Ayah(2, 36, 3707, 22, 440, "وَالْقُرْآنِ الْحَكِيمِ", "By the wise Qur'an.", "Wal-Qur-aanil-Hakeem"),
            Ayah(3, 36, 3708, 22, 440, "إِنَّكَ لَمِنَ الْمُرْسَلِينَ", "Indeed you, [O Muhammad], are from among the messengers,", "Innaka laminal mursaleen"),
            Ayah(4, 36, 3709, 22, 440, "عَلَىٰ صِرَاطٍ مُّسْتَقِيمٍ", "On a straight path.", "'Alaa Siraatim Mustaqeem"),
            Ayah(5, 36, 3710, 22, 440, "تَنزِيلَ الْعَزِيزِ الرَّحِيمِ", "[This is] a revelation of the Exalted in Might, the Merciful,", "Tanzeelal 'Azeezir Raheem")
        ),
        67 to (1..10).map { ayahNum ->
            when (ayahNum) {
                1 -> Ayah(1, 67, 5242, 29, 562, "تَبَارَكَ الَّذِي بِيَدِهِ الْمُلْكُ وَهُوَ عَلَىٰ كُلِّ شَيْءٍ قَدِيرٌ", "Blessed is He in whose hand is dominion, and He is over all things competent -", "Tabaarakal lazee biyadihil mulku wa Huwa 'alaa kulli shai'in Qadeer")
                2 -> Ayah(2, 67, 5243, 29, 562, "الَّذِي خَلَقَ الْمَوْتَ وَالْحَيَاةَ لِيَبْلُوَكُمْ أَيُّكُمْ أَحْسَنُ عَمَلًا ۚ وَهُوَ الْعَزِيزُ الْغَفُورُ", "[He] who created death and life to test you [as to] which of you is best in deed - and He is the Exalted in Might, the Forgiving -", "Allazee khalaqal mawta walhayaata liyabluwakum ayyukum ahsanu 'amalaa; wa Huwal 'Azeezul Ghafoor")
                3 -> Ayah(3, 67, 5244, 29, 562, "الَّذِي خَلَقَ سَبْعَ سَمَاوَاتٍ طِبَاقًا ۖ مَّا تَرَىٰ فِي خَلْقِ الرَّحْمَٰنِ مِن تَفَاوُتٍ ۖ فَارْجِعِ الْبَصَرَ هَلْ تَرَىٰ مِن فُطُورٍ", "[And] who created seven heavens in layers. You do not see in the creation of the Most Merciful any inconsistency. So return your vision [to the sky]; do you see any breaks?", "Allazee khalaqa sab'a samaawaatin tibaaqam maa taraa fee khalqir Rahmaani min tafaawut farji'il basara hal taraa min futoor")
                4 -> Ayah(4, 67, 5245, 29, 562, "ثُمَّ ارْجِعِ الْبَصَرَ كَرَّتَيْنِ يَنقَلِبْ إِلَيْكَ الْبَصَرُ خَاسِئًا وَهُوَ حَسِيرٌ", "Then return [your] vision twice again. [Your] vision will return to you humbled while it is fatigued.", "Summar ji'il basara karrataini yanqalib ilaikal basaru khaasi'anw wa huwa haseer")
                5 -> Ayah(5, 67, 5246, 29, 562, "وَلَقَدْ زَيَّنَّا السَّمَاءَ الدُّنْيَا بِمَصَابِيحَ وَجَعَلْنَاهَا رُجُومًا لِّلشَّيَاطِينِ ۖ وَأَعْتَدْنَا لَهُمْ عَذَابَ السَّعِيرِ", "And We have certainly beautified the nearest heaven with stars and have made [from] them what is thrown at the devils and have prepared for them the punishment of the Blaze.", "Wa laqad zaiyannas samaaa'ad dunyaa bimasaabeeha wa ja'alnaahaa rujoomal lish shayaateeni wa a'tadnaa lahum 'azaabas sa'eer")
                6 -> Ayah(6, 67, 5247, 29, 562, "وَلِلَّذِينَ كَفَرُوا بِرَبِّهِمْ عَذَابُ جَهَنَّمَ ۖ وَبِئْسَ الْمَصِيرُ", "And for those who disbelieved in their Lord is the punishment of Hell, and wretched is the destination.", "Wa lillazeena kafaroo bi Rabbihim 'azaabu Jahannama wa bi'sal maseer")
                7 -> Ayah(7, 67, 5248, 29, 562, "إِذَا أُلْقُوا فِيهَا سَمِعُوا لَهَا شَهِيقًا وَهِيَ تَفُورُ", "When they are thrown into it, they hear from it a [dreadful] inhaling while it boils up.", "Izaaa ulqoo feehaa sami'oo lahaa shaheeqanw wa hiya tafoor")
                8 -> Ayah(8, 67, 5249, 29, 563, "تَكَادُ تَمَيَّزُ مِنَ الْغَيْظِ ۖ كُلَّمَا أُلْقِيَ فِيهَا فَوْجٌ سَأَلَهُمْ خَزَنَتُهَا أَلَمْ يَأْتِكُمْ نَذِيرٌ", "It almost bursts with rage. Every time a company is thrown into it, its keepers ask them, \"Did there not come to you a warner?\"", "Takaadu tamayyazu minal ghaizi kullamaaa ulqiya feehaa fawjun sa alahum khazanatuhaaa alam yaatikum nazeer")
                9 -> Ayah(9, 67, 5250, 29, 563, "قَالُوا بَلَىٰ قَدْ جَاءَنَا نَذِيرٌ فَكَذَّبْنَا وَقُلْنَا مَا نَزَّلَ اللَّهُ مِن شَيْءٍ إِنْ أَنتُمْ إِلَّا فِي ضَلَالٍ كَبِيرٍ", "They will say,\" Yes, a warner had come to us, but we denied and said, 'Allah has not sent down anything. You are not except in great error.'\"", "Qaaloo balaa qad jaaa'anaa nazeerun fakazzabnaa wa qulnaa maa nazzalal laahu min shai in in antum illaa fee dalaalin kabeer")
                else -> Ayah(10, 67, 5251, 29, 563, "وَقَالُوا لَوْ كُنَّا نَسْمَعُ أَوْ نَعْقِلُ مَا كُنَّا فِي أَصْحَابِ السَّعِيرِ", "And they will say, \"If only we had been listening or reasoning, we would not be among the companions of the Blaze.\"", "Wa qaaloo law kunnaa nasma'u aw na'qilu maa kunnaa feee as haabis sa'eer")
            }
        },
        78 to (1..10).map { ayahNum ->
            when (ayahNum) {
                1 -> Ayah(1, 78, 5672, 30, 582, "عَمَّ يَتَسَاءَلُونَ", "About what are they asking one another?", "'Amma yatasaaa'aloon")
                2 -> Ayah(2, 78, 5673, 30, 582, "عَنِ النَّبَإِ الْعَظِيمِ", "About the great news -", "'Anin naba-il 'azeem")
                3 -> Ayah(3, 78, 5674, 30, 582, "الَّذِي هُمْ فِيهِ مُخْتَلِفُونَ", "That over which they are in disagreement.", "Allazee hum feehi mukhtalifoon")
                4 -> Ayah(4, 78, 5675, 30, 582, "كَلَّا سَيَعْلَمُونَ", "No! They are going to know.", "Kallaa saya'lamoon")
                5 -> Ayah(5, 78, 5676, 30, 582, "ثُمَّ كَلَّا سَيَعْلَمُونَ", "Then, no! They are going to know.", "Thumma kallaa saya'lamoon")
                6 -> Ayah(6, 78, 5677, 30, 582, "أَلَمْ نَجْعَلِ الْأَرْضَ مِهَادًا", "Have We not made the earth a resting place?", "Alam naj'alil arda mihaadaa")
                7 -> Ayah(7, 78, 5678, 30, 582, "وَالْجِبَالَ أَوْتَادًا", "And the mountains as stakes?", "Wal jibaala awtaadaa")
                8 -> Ayah(8, 78, 5679, 30, 582, "وَخَلَقْنَاكُمْ أَزْوَاجًا", "And We created you in pairs", "Wa khalaqnaakum azwaajaa")
                9 -> Ayah(9, 78, 5680, 30, 582, "وَجَعَلْنَا نَوْمَكُمْ سُبَاتًا", "And made your sleep [a means for] rest", "Wa ja'alnaa nawmakum subaataa")
                else -> Ayah(10, 78, 5681, 30, 582, "وَجَعَلْنَا اللَّيْلَ لِبَاسًا", "And made the night as clothing", "Wa ja'alnal laila libaasaa")
            }
        },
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

    fun getAyahsForSurah(surahNumber: Int): List<Ayah> {
        val authenticList = authenticAyahsMap[surahNumber]
        if (!authenticList.isNullOrEmpty()) {
            return authenticList
        }
        val surah = allSurahs.find { it.number == surahNumber } ?: return emptyList()
        // For surahs whose full text is streamed/synchronized, provide genuine structure
        // with Bismillah and verified verses where available without fabricating pseudo text
        val bismillahAyah = if (surahNumber != 9) {
            listOf(
                Ayah(
                    numberInSurah = 0,
                    surahNumber = surahNumber,
                    numberInQuran = 0,
                    juz = surah.juzStartNumber,
                    page = 0,
                    textArabic = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                    textEnglish = "In the name of Allah, the Entirely Merciful, the Especially Merciful.",
                    transliteration = "Bismillaahir Rahmaanir Raheem"
                )
            )
        } else emptyList()

        return bismillahAyah
    }
}

