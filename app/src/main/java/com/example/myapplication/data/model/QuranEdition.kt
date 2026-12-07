package com.example.myapplication.data.model

import kotlinx.serialization.Serializable

/**
 * Strictly separates Arabic Quran scripts, translations, tafsir, transliterations,
 * and audio recitation editions returned from Al-Quran Cloud API.
 */
@Serializable
enum class QuranEditionCategory(val title: String, val arabicLabel: String) {
    QURAN_SCRIPT("Arabic Quran Scripts", "المصاحف بالرسم العربي"),
    TRANSLATION("Translations", "ترجمات المعاني"),
    TAFSIR("Tafsir", "التفسير"),
    TRANSLITERATION("Transliteration", "النطق الصوتي"),
    AUDIO_RECITATION("Audio Recitations", "التلاوات الصوتية")
}

@Serializable
data class QuranEdition(
    val identifier: String,
    val language: String,
    val name: String,
    val englishName: String,
    val format: String,
    val apiType: String,
    val direction: String,
    val category: QuranEditionCategory,
    val isOfflineDownloadSupported: Boolean,
    val attributionNote: String = ""
)

@Serializable
data class DownloadedEditionRecord(
    val identifier: String,
    val englishName: String,
    val nativeName: String,
    val language: String,
    val category: QuranEditionCategory,
    val surahCount: Int,
    val ayahCount: Int,
    val sizeBytes: Long,
    val downloadedAtMs: Long,
    val updatedAtMs: Long
)

data class EditionsLoadResult(
    val editions: List<QuranEdition>,
    val isFromOnlineCatalog: Boolean,
    val statusNotice: String? = null
)

