package com.example.myapplication

import com.example.myapplication.data.model.QuranEditionCategory
import com.example.myapplication.data.remote.QuranOnlineDataSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuranEditionCatalogTest {

    @Test
    fun `distinguishes Arabic Quran scripts translations tafsir and audio accurately`() {
        val uthmani = QuranOnlineDataSource.categorizeEdition(
            identifier = "quran-uthmani",
            language = "ar",
            name = "Uthmani",
            englishName = "Uthmani",
            format = "text",
            apiType = "quran",
            direction = "rtl"
        )
        assertNotNull(uthmani)
        assertEquals(QuranEditionCategory.QURAN_SCRIPT, uthmani!!.category)
        assertTrue(uthmani.isOfflineDownloadSupported)

        // Upstream API labels kk.khalifahaltai as type=quran, must NEVER be labeled Arabic script
        val kazakh = QuranOnlineDataSource.categorizeEdition(
            identifier = "kk.khalifahaltai",
            language = "kk",
            name = "Kazakh",
            englishName = "Kazakh Translation by Khalifah Altai",
            format = "text",
            apiType = "quran",
            direction = "ltr"
        )
        assertNotNull(kazakh)
        assertEquals(QuranEditionCategory.TRANSLATION, kazakh!!.category)
        assertTrue(kazakh.isOfflineDownloadSupported)

        val tafsir = QuranOnlineDataSource.categorizeEdition(
            identifier = "ar.muyassar",
            language = "ar",
            name = "تفسير الميسر",
            englishName = "King Fahad Quran Complex",
            format = "text",
            apiType = "tafsir",
            direction = "rtl"
        )
        assertNotNull(tafsir)
        assertEquals(QuranEditionCategory.TAFSIR, tafsir!!.category)
        assertTrue(tafsir.isOfflineDownloadSupported)

        val audio = QuranOnlineDataSource.categorizeEdition(
            identifier = "ar.alafasy",
            language = "ar",
            name = "العفاسي",
            englishName = "Mishary Rashid Alafasy",
            format = "audio",
            apiType = "versebyverse",
            direction = "rtl"
        )
        assertNotNull(audio)
        assertEquals(QuranEditionCategory.AUDIO_RECITATION, audio!!.category)
        assertFalse(audio.isOfflineDownloadSupported)

        // Encoded markup script excluded from plain reading scripts
        val tajweedMarkup = QuranOnlineDataSource.categorizeEdition(
            identifier = "quran-tajweed",
            language = "ar",
            name = "Tajweed",
            englishName = "Tajweed",
            format = "text",
            apiType = "quran",
            direction = "rtl"
        )
        assertNull(tajweedMarkup)
    }
}

