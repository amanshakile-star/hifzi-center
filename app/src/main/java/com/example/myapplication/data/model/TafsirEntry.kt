package com.example.myapplication.data.model

data class TafsirEntry(
    val surahNumber: Int,
    val ayahNumber: Int,
    val arabicAyahText: String,
    val englishTranslation: String,
    val tafsirArabic: String?,
    val tafsirSource: String = "Tafsir Al-Muyassar (King Fahad Quran Complex)",
    val isAvailable: Boolean = true,
    val unavailableReason: String? = null
)

data class SurahContentResult(
    val ayahs: List<Ayah>,
    val isFromOnlineSource: Boolean,
    val statusNotice: String? = null,
    val isFromOfflineDownload: Boolean = false,
    val scriptEditionId: String = "quran-uthmani",
    val scriptLabel: String = "Al-Qur'an Uthmani",
    val translationEditionId: String = "en.sahih",
    val translationLabel: String = "Saheeh International"
)

