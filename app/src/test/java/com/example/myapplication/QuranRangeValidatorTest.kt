package com.example.myapplication

import com.example.myapplication.data.source.QuranCanonicalData
import com.example.myapplication.data.source.QuranRangeValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuranRangeValidatorTest {

    private val alFatihah = QuranCanonicalData.allSurahs.first { it.number == 1 } // 7 ayahs
    private val alBaqarah = QuranCanonicalData.allSurahs.first { it.number == 2 } // 286 ayahs

    @Test
    fun `empty start or end ayah input yields clear validation error instead of blocking backspace`() {
        val emptyStart = QuranRangeValidator.validateAyahRange(alBaqarah, "", "10")
        assertFalse(emptyStart.isValid)
        assertNotNull(emptyStart.startError)
        assertNull(emptyStart.endError)

        val emptyEnd = QuranRangeValidator.validateAyahRange(alBaqarah, "1", "")
        assertFalse(emptyEnd.isValid)
        assertNull(emptyEnd.startError)
        assertNotNull(emptyEnd.endError)
    }

    @Test
    fun `multi-digit valid range within surah succeeds`() {
        val res = QuranRangeValidator.validateAyahRange(alBaqarah, "142", "255")
        assertTrue(res.isValid)
        assertEquals(142, res.startAyah)
        assertEquals(255, res.endAyah)
        assertNull(res.summaryError)
    }

    @Test
    fun `end ayah exceeding surah max is rejected with exact totalAyahs hint`() {
        val res = QuranRangeValidator.validateAyahRange(alFatihah, "1", "10")
        assertFalse(res.isValid)
        assertNotNull(res.endError)
        assertTrue(res.endError!!.contains("7"))
    }

    @Test
    fun `end ayah smaller than start ayah is rejected`() {
        val res = QuranRangeValidator.validateAyahRange(alBaqarah, "25", "10")
        assertFalse(res.isValid)
        assertNotNull(res.endError)
    }

    @Test
    fun `switching from long surah to short surah clamps bounds cleanly`() {
        val (safeStart, safeEnd) = QuranRangeValidator.revalidateForNewSurah(
            newSurah = alFatihah,
            currentStartText = "120",
            currentEndText = "200"
        )
        assertEquals(7, safeStart)
        assertEquals(7, safeEnd)
    }
}

