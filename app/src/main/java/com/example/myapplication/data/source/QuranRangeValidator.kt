package com.example.myapplication.data.source

import com.example.myapplication.data.model.Surah

data class AyahRangeValidationResult(
    val isValid: Boolean,
    val startAyah: Int?,
    val endAyah: Int?,
    val startError: String? = null,
    val endError: String? = null
) {
    val summaryError: String? get() = startError ?: endError
}

/**
 * Pure validator for Quran Surah & Ayah range inputs using canonical Surah Ayah counts.
 */
object QuranRangeValidator {

    fun validateAyahRange(
        surah: Surah,
        startInput: String,
        endInput: String
    ): AyahRangeValidationResult {
        val maxAyah = surah.totalAyahs.coerceAtLeast(1)
        val trimmedStart = startInput.trim()
        val trimmedEnd = endInput.trim()

        val parsedStart = trimmedStart.toIntOrNull()
        val parsedEnd = trimmedEnd.toIntOrNull()

        var startError: String? = null
        var endError: String? = null

        if (trimmedStart.isEmpty()) {
            startError = "Enter a starting Ayah"
        } else if (parsedStart == null) {
            startError = "Start Ayah must be a number"
        } else if (parsedStart < 1) {
            startError = "Start Ayah must be at least 1"
        } else if (parsedStart > maxAyah) {
            startError = "${surah.nameEnglish} has only $maxAyah Ayahs"
        }

        if (trimmedEnd.isEmpty()) {
            endError = "Enter an ending Ayah"
        } else if (parsedEnd == null) {
            endError = "End Ayah must be a number"
        } else if (parsedEnd < 1) {
            endError = "End Ayah must be at least 1"
        } else if (parsedEnd > maxAyah) {
            endError = "${surah.nameEnglish} has only $maxAyah Ayahs"
        } else if (parsedStart != null && parsedStart in 1..maxAyah && parsedEnd < parsedStart) {
            endError = "End Ayah ($parsedEnd) must be ≥ Start Ayah ($parsedStart)"
        }

        val valid = startError == null && endError == null &&
            parsedStart != null && parsedEnd != null &&
            parsedStart in 1..maxAyah && parsedEnd in parsedStart..maxAyah

        return AyahRangeValidationResult(
            isValid = valid,
            startAyah = parsedStart,
            endAyah = parsedEnd,
            startError = startError,
            endError = endError
        )
    }

    /**
     * Revalidates current Ayah inputs when the user selects a different Surah.
     * Clamps out-of-range values to the new Surah's valid bounds cleanly.
     */
    fun revalidateForNewSurah(
        newSurah: Surah,
        currentStartText: String,
        currentEndText: String
    ): Pair<Int, Int> {
        val maxAyah = newSurah.totalAyahs.coerceAtLeast(1)
        val safeStart = (currentStartText.trim().toIntOrNull() ?: 1).coerceIn(1, maxAyah)
        val rawEnd = (currentEndText.trim().toIntOrNull() ?: maxAyah.coerceAtMost(5)).coerceIn(1, maxAyah)
        val safeEnd = rawEnd.coerceAtLeast(safeStart).coerceAtMost(maxAyah)
        return safeStart to safeEnd
    }
}

