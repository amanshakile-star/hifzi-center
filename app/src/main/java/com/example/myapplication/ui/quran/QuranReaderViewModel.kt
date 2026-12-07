package com.example.myapplication.ui.quran

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.local.QuranOfflineStorage
import com.example.myapplication.data.model.Ayah
import com.example.myapplication.data.model.DownloadedEditionRecord
import com.example.myapplication.data.model.QuranEdition
import com.example.myapplication.data.model.QuranEditionCategory
import com.example.myapplication.data.model.QuranJuz
import com.example.myapplication.data.model.Surah
import com.example.myapplication.data.model.TafsirEntry
import com.example.myapplication.data.remote.QuranOnlineDataSource
import com.example.myapplication.data.repository.LocalQuranRepository
import com.example.myapplication.data.repository.QuranRepository
import com.example.myapplication.data.source.QuranCanonicalData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Dedicated ViewModel for the independent Quran & Tafsir Reading experience.
 * Intentionally decoupled from all Hifz memorization tracking, submissions, or grading logic.
 * Supports multi-edition selection (Scripts, Translations, Tafsir, Audio catalog) and complete
 * offline edition downloads saved locally on device.
 */
class QuranReaderViewModel @JvmOverloads constructor(
    application: Application,
    private val quranRepository: QuranRepository = LocalQuranRepository()
) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val offlineStorage = QuranOfflineStorage(appContext)

    val surahs: StateFlow<List<Surah>> = quranRepository.surahs
    val allJuz: List<QuranJuz> = QuranCanonicalData.allJuz

    private val _selectedSurah = MutableStateFlow(QuranCanonicalData.allSurahs.first())
    val selectedSurah: StateFlow<Surah> = _selectedSurah.asStateFlow()

    private val _selectedJuz = MutableStateFlow<Int?>(null)
    val selectedJuz: StateFlow<Int?> = _selectedJuz.asStateFlow()

    private val _currentAyahs = MutableStateFlow<List<Ayah>>(emptyList())
    val currentAyahs: StateFlow<List<Ayah>> = _currentAyahs.asStateFlow()

    private val _isLoadingSurah = MutableStateFlow(false)
    val isLoadingSurah: StateFlow<Boolean> = _isLoadingSurah.asStateFlow()

    private val _surahNotice = MutableStateFlow<String?>(null)
    val surahNotice: StateFlow<String?> = _surahNotice.asStateFlow()

    private val _isOnlineSource = MutableStateFlow(false)
    val isOnlineSource: StateFlow<Boolean> = _isOnlineSource.asStateFlow()

    private val _isOfflineDownloaded = MutableStateFlow(false)
    val isOfflineDownloaded: StateFlow<Boolean> = _isOfflineDownloaded.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchSurahMatches = MutableStateFlow<List<Surah>>(emptyList())
    val searchSurahMatches: StateFlow<List<Surah>> = _searchSurahMatches.asStateFlow()

    private val _searchAyahMatches = MutableStateFlow<List<Ayah>>(emptyList())
    val searchAyahMatches: StateFlow<List<Ayah>> = _searchAyahMatches.asStateFlow()

    private val _fontScale = MutableStateFlow(1.05f)
    val fontScale: StateFlow<Float> = _fontScale.asStateFlow()

    private val _showTranslation = MutableStateFlow(true)
    val showTranslation: StateFlow<Boolean> = _showTranslation.asStateFlow()

    private val _warmPaperMode = MutableStateFlow(true)
    val warmPaperMode: StateFlow<Boolean> = _warmPaperMode.asStateFlow()

    // Editions & Offline Download State
    private val _allEditions = MutableStateFlow<List<QuranEdition>>(QuranOnlineDataSource.builtInDefaultEditions)
    val allEditions: StateFlow<List<QuranEdition>> = _allEditions.asStateFlow()

    val scriptEditions: StateFlow<List<QuranEdition>> = _allEditions.map { list ->
        list.filter { it.category == QuranEditionCategory.QURAN_SCRIPT }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val translationEditions: StateFlow<List<QuranEdition>> = _allEditions.map { list ->
        list.filter {
            it.category == QuranEditionCategory.TRANSLATION || it.category == QuranEditionCategory.TRANSLITERATION
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val tafsirEditions: StateFlow<List<QuranEdition>> = _allEditions.map { list ->
        list.filter { it.category == QuranEditionCategory.TAFSIR }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val audioEditions: StateFlow<List<QuranEdition>> = _allEditions.map { list ->
        list.filter { it.category == QuranEditionCategory.AUDIO_RECITATION }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _selectedScriptId = MutableStateFlow("quran-uthmani")
    val selectedScriptId: StateFlow<String> = _selectedScriptId.asStateFlow()

    private val _selectedTranslationId = MutableStateFlow("en.sahih")
    val selectedTranslationId: StateFlow<String> = _selectedTranslationId.asStateFlow()

    private val _selectedTafsirId = MutableStateFlow("ar.muyassar")
    val selectedTafsirId: StateFlow<String> = _selectedTafsirId.asStateFlow()

    private val _downloadedRecords = MutableStateFlow<Map<String, DownloadedEditionRecord>>(emptyMap())
    val downloadedRecords: StateFlow<Map<String, DownloadedEditionRecord>> = _downloadedRecords.asStateFlow()

    private val _downloadProgress = MutableStateFlow<Map<String, Float>>(emptyMap())
    val downloadProgress: StateFlow<Map<String, Float>> = _downloadProgress.asStateFlow()

    private val _isLoadingEditions = MutableStateFlow(false)
    val isLoadingEditions: StateFlow<Boolean> = _isLoadingEditions.asStateFlow()

    private val _editionsNotice = MutableStateFlow<String?>(null)
    val editionsNotice: StateFlow<String?> = _editionsNotice.asStateFlow()

    private val _editionActionMessage = MutableStateFlow<String?>(null)
    val editionActionMessage: StateFlow<String?> = _editionActionMessage.asStateFlow()

    // Tafsir Bottom Sheet State
    private val _activeTafsirEntry = MutableStateFlow<TafsirEntry?>(null)
    val activeTafsirEntry: StateFlow<TafsirEntry?> = _activeTafsirEntry.asStateFlow()

    private val _isLoadingTafsir = MutableStateFlow(false)
    val isLoadingTafsir: StateFlow<Boolean> = _isLoadingTafsir.asStateFlow()

    init {
        viewModelScope.launch {
            val prefs = offlineStorage.loadPrefs()
            _selectedScriptId.value = prefs.selectedScriptId
            _selectedTranslationId.value = prefs.selectedTranslationId
            _selectedTafsirId.value = prefs.selectedTafsirId
            _downloadedRecords.value = prefs.downloadedRecords
            loadEditionsCatalog()
            selectSurah(1)
        }
    }

    fun loadEditionsCatalog() {
        viewModelScope.launch {
            _isLoadingEditions.value = true
            val res = QuranOnlineDataSource.getAvailableEditions(appContext)
            _allEditions.value = res.editions
            _editionsNotice.value = res.statusNotice
            _isLoadingEditions.value = false
        }
    }

    fun selectedScriptEdition(): QuranEdition? =
        _allEditions.value.find { it.identifier == _selectedScriptId.value }

    fun selectedTranslationEdition(): QuranEdition? =
        _allEditions.value.find { it.identifier == _selectedTranslationId.value }

    fun selectedTafsirEdition(): QuranEdition? =
        _allEditions.value.find { it.identifier == _selectedTafsirId.value }

    fun selectScriptEdition(identifier: String) {
        _selectedScriptId.value = identifier
        viewModelScope.launch {
            offlineStorage.setSelectedScriptEdition(identifier)
            reloadCurrentView()
        }
    }

    fun selectTranslationEdition(identifier: String) {
        _selectedTranslationId.value = identifier
        _showTranslation.value = true
        viewModelScope.launch {
            offlineStorage.setSelectedTranslationEdition(identifier)
            reloadCurrentView()
        }
    }

    fun selectTafsirEdition(identifier: String) {
        _selectedTafsirId.value = identifier
        viewModelScope.launch {
            offlineStorage.setSelectedTafsirEdition(identifier)
        }
    }

    fun downloadOrUpdateEdition(edition: QuranEdition) {
        if (_downloadProgress.value.containsKey(edition.identifier)) return
        viewModelScope.launch {
            _editionActionMessage.value = null
            _downloadProgress.value = _downloadProgress.value + (edition.identifier to 0.02f)

            val res = QuranOnlineDataSource.downloadCompleteEdition(
                context = appContext,
                edition = edition,
                onProgress = { pct ->
                    _downloadProgress.value = _downloadProgress.value + (edition.identifier to pct)
                }
            )

            _downloadProgress.value = _downloadProgress.value - edition.identifier
            res.fold(
                onSuccess = { record ->
                    val prefs = offlineStorage.loadPrefs()
                    _downloadedRecords.value = prefs.downloadedRecords
                    _editionActionMessage.value =
                        "Downloaded ${record.englishName} (${record.ayahCount} Ayahs across ${record.surahCount} Surahs) for offline use."
                    if (edition.identifier == _selectedScriptId.value ||
                        edition.identifier == _selectedTranslationId.value
                    ) {
                        reloadCurrentView()
                    }
                },
                onFailure = { err ->
                    _editionActionMessage.value = err.message
                        ?: "Could not download ${edition.englishName}. Check your internet connection."
                }
            )
        }
    }

    fun deleteDownloadedEdition(editionId: String) {
        viewModelScope.launch {
            val prefs = offlineStorage.deleteDownloadedEdition(editionId)
            _downloadedRecords.value = prefs.downloadedRecords
            _editionActionMessage.value = "Removed offline copy of $editionId."
            if (editionId == _selectedScriptId.value || editionId == _selectedTranslationId.value) {
                reloadCurrentView()
            }
        }
    }

    fun clearEditionActionMessage() {
        _editionActionMessage.value = null
    }

    private fun reloadCurrentView() {
        val juz = _selectedJuz.value
        if (juz != null) selectJuz(juz) else selectSurah(_selectedSurah.value.number)
    }

    fun selectSurah(surahNumber: Int) {
        val target = QuranCanonicalData.allSurahs.find { it.number == surahNumber } ?: return
        _selectedSurah.value = target
        _selectedJuz.value = null
        _currentAyahs.value = QuranCanonicalData.getAyahsForSurah(surahNumber)
        _isLoadingSurah.value = true
        _surahNotice.value = null

        val scriptId = _selectedScriptId.value
        val transId = _selectedTranslationId.value
        val scriptLabel = selectedScriptEdition()?.englishName ?: scriptId
        val transLabel = selectedTranslationEdition()?.englishName ?: transId

        viewModelScope.launch {
            val result = QuranOnlineDataSource.getSurahForEditions(
                context = appContext,
                surahNumber = surahNumber,
                scriptEditionId = scriptId,
                translationEditionId = transId,
                loadTranslation = _showTranslation.value,
                scriptLabel = scriptLabel,
                translationLabel = transLabel
            )
            if (_selectedSurah.value.number == surahNumber && _selectedJuz.value == null) {
                _currentAyahs.value = result.ayahs
                _isOnlineSource.value = result.isFromOnlineSource
                _isOfflineDownloaded.value = result.isFromOfflineDownload
                _surahNotice.value = result.statusNotice
            }
            _isLoadingSurah.value = false
        }
    }

    fun selectJuz(juzNumber: Int) {
        val juz = allJuz.find { it.juzNumber == juzNumber } ?: return
        _selectedJuz.value = juzNumber
        val startSurah = QuranCanonicalData.allSurahs.find { it.number == juz.startSurahNumber } ?: return
        _selectedSurah.value = startSurah
        _isLoadingSurah.value = true
        _surahNotice.value = null

        val scriptId = _selectedScriptId.value
        val transId = _selectedTranslationId.value
        val scriptLabel = selectedScriptEdition()?.englishName ?: scriptId
        val transLabel = selectedTranslationEdition()?.englishName ?: transId

        viewModelScope.launch {
            val loadedAyahs = mutableListOf<Ayah>()
            var anyOnline = false
            var allOfflineOrOnline = true
            var allDownloaded = true
            for (sNum in juz.startSurahNumber..juz.endSurahNumber) {
                val res = QuranOnlineDataSource.getSurahForEditions(
                    context = appContext,
                    surahNumber = sNum,
                    scriptEditionId = scriptId,
                    translationEditionId = transId,
                    loadTranslation = _showTranslation.value,
                    scriptLabel = scriptLabel,
                    translationLabel = transLabel
                )
                if (res.isFromOnlineSource) anyOnline = true
                if (!res.isFromOfflineDownload) allDownloaded = false
                if (!res.isFromOnlineSource && !res.isFromOfflineDownload) allOfflineOrOnline = false
                val filtered = res.ayahs.filter { ayah ->
                    when {
                        sNum == juz.startSurahNumber && sNum == juz.endSurahNumber ->
                            ayah.numberInSurah in juz.startAyahNumber..juz.endAyahNumber
                        sNum == juz.startSurahNumber ->
                            ayah.numberInSurah >= juz.startAyahNumber
                        sNum == juz.endSurahNumber ->
                            ayah.numberInSurah in 1..juz.endAyahNumber
                        else -> ayah.numberInSurah >= 1
                    }
                }
                loadedAyahs.addAll(filtered)
            }

            if (_selectedJuz.value == juzNumber) {
                _currentAyahs.value = loadedAyahs
                _isOnlineSource.value = anyOnline
                _isOfflineDownloaded.value = allDownloaded
                _surahNotice.value = if (!allOfflineOrOnline && loadedAyahs.isEmpty()) {
                    "Offline mode: Juz $juzNumber is not available offline. Download '$scriptLabel' in Editions or connect to the internet."
                } else if (!allOfflineOrOnline) {
                    "Offline mode: Showing available built-in verses for Juz $juzNumber. Download '$scriptLabel' in Editions for complete offline access."
                } else null
            }
            _isLoadingSurah.value = false
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
        if (query.isBlank()) {
            _searchSurahMatches.value = emptyList()
            _searchAyahMatches.value = emptyList()
            return
        }
        val q = query.trim()
        _searchSurahMatches.value = surahs.value.filter {
            it.nameEnglish.contains(q, ignoreCase = true) ||
                it.nameArabic.contains(q, ignoreCase = true) ||
                it.translatedName.contains(q, ignoreCase = true) ||
                it.number.toString() == q
        }
        viewModelScope.launch {
            quranRepository.searchQuran(q).collect { matches ->
                val currentMatches = _currentAyahs.value.filter {
                    it.textArabic.contains(q) || it.textEnglish.contains(q, ignoreCase = true)
                }
                _searchAyahMatches.value = (currentMatches + matches)
                    .distinctBy { "${it.surahNumber}:${it.numberInSurah}" }
            }
        }
    }

    fun setFontScale(scale: Float) {
        _fontScale.value = scale.coerceIn(0.8f, 1.8f)
    }

    fun toggleTranslation() {
        _showTranslation.value = !_showTranslation.value
        reloadCurrentView()
    }

    fun toggleWarmPaperMode() {
        _warmPaperMode.value = !_warmPaperMode.value
    }

    fun openTafsirForAyah(ayah: Ayah) {
        val tafsirId = _selectedTafsirId.value
        val tafsirEdition = selectedTafsirEdition()
        val tafsirLabel = tafsirEdition?.let { "${it.name} • ${it.englishName}" }
            ?: "تفسير الميسر • King Fahad Quran Complex"

        _isLoadingTafsir.value = true
        _activeTafsirEntry.value = TafsirEntry(
            surahNumber = ayah.surahNumber,
            ayahNumber = ayah.numberInSurah,
            arabicAyahText = ayah.textArabic,
            englishTranslation = ayah.textEnglish,
            tafsirArabic = null,
            tafsirSource = tafsirLabel,
            isAvailable = true
        )
        viewModelScope.launch {
            val entry = QuranOnlineDataSource.getTafsirForAyah(
                ayah = ayah,
                context = appContext,
                tafsirEditionId = tafsirId,
                tafsirEditionLabel = tafsirLabel
            )
            _activeTafsirEntry.value = entry
            _isLoadingTafsir.value = false
        }
    }

    fun closeTafsir() {
        _activeTafsirEntry.value = null
        _isLoadingTafsir.value = false
    }
}
