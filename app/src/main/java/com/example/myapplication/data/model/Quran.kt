package com.example.myapplication.data.model

enum class RevelationType {
    MECCAN,
    MEDINAN
}

data class Surah(
    val number: Int,
    val nameArabic: String,
    val nameEnglish: String,
    val translatedName: String,
    val revelationType: RevelationType,
    val totalAyahs: Int,
    val juzStartNumber: Int,
    val juzEndNumber: Int
)

data class Ayah(
    val numberInSurah: Int,
    val surahNumber: Int,
    val numberInQuran: Int,
    val juz: Int,
    val page: Int,
    val textArabic: String,
    val textEnglish: String = "",
    val transliteration: String = "",
    val audioUrl: String = ""
)

data class QuranJuz(
    val juzNumber: Int,
    val startSurahNumber: Int,
    val startAyahNumber: Int,
    val endSurahNumber: Int,
    val endAyahNumber: Int,
    val nameArabic: String = "الجزء $juzNumber"
)
