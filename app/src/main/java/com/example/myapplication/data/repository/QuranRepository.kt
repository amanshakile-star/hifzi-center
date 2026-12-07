package com.example.myapplication.data.repository

import com.example.myapplication.data.model.Ayah
import com.example.myapplication.data.model.QuranJuz
import com.example.myapplication.data.model.Surah
import com.example.myapplication.data.source.QuranCanonicalData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

interface QuranRepository {
    val surahs: StateFlow<List<Surah>>
    fun getSurahs(): Flow<List<Surah>>
    fun getSurahByNumber(number: Int): Surah?
    fun getAyahsForSurah(surahNumber: Int): Flow<List<Ayah>>
    fun getAyah(surahNumber: Int, ayahNumber: Int): Ayah?
    fun getAyahsForJuz(juzNumber: Int): Flow<List<Ayah>>
    fun searchQuran(query: String): Flow<List<Ayah>>
    fun getAllJuz(): List<QuranJuz> = QuranCanonicalData.allJuz
}

class LocalQuranRepository : QuranRepository {

    private val _surahs = MutableStateFlow<List<Surah>>(QuranCanonicalData.allSurahs)
    override val surahs: StateFlow<List<Surah>> = _surahs.asStateFlow()

    override fun getSurahs(): Flow<List<Surah>> = _surahs

    override fun getSurahByNumber(number: Int): Surah? {
        return _surahs.value.find { it.number == number }
    }

    override fun getAyahsForSurah(surahNumber: Int): Flow<List<Ayah>> {
        val list = QuranCanonicalData.getAyahsForSurah(surahNumber)
        return MutableStateFlow(list)
    }

    override fun getAyah(surahNumber: Int, ayahNumber: Int): Ayah? {
        val list = QuranCanonicalData.getAyahsForSurah(surahNumber)
        return list.find { it.numberInSurah == ayahNumber }
    }

    override fun getAyahsForJuz(juzNumber: Int): Flow<List<Ayah>> {
        val allAyahs = QuranCanonicalData.authenticAyahsMap.values.flatten()
        val filtered = allAyahs.filter { it.juz == juzNumber }
        return MutableStateFlow(filtered)
    }

    override fun searchQuran(query: String): Flow<List<Ayah>> {
        if (query.isBlank()) return MutableStateFlow(emptyList())
        val allAyahs = QuranCanonicalData.authenticAyahsMap.values.flatten()
        val result = allAyahs.filter {
            it.textArabic.contains(query, ignoreCase = true) ||
                    it.textEnglish.contains(query, ignoreCase = true) ||
                    it.transliteration.contains(query, ignoreCase = true)
        }
        return MutableStateFlow(result)
    }
}
