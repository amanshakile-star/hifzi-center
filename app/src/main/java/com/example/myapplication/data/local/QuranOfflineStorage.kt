package com.example.myapplication.data.local

import android.content.Context
import com.example.myapplication.data.model.DownloadedEditionRecord
import com.example.myapplication.data.model.QuranEdition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
data class StoredAyahLine(
    val numberInSurah: Int,
    val numberInQuran: Int = 0,
    val juz: Int = 1,
    val page: Int = 1,
    val text: String
)

@Serializable
data class StoredCompleteEdition(
    val identifier: String,
    val surahs: Map<Int, List<StoredAyahLine>>,
    val savedAtMs: Long = System.currentTimeMillis()
)

@Serializable
data class QuranReaderPrefs(
    val selectedScriptId: String = "quran-uthmani",
    val selectedTranslationId: String = "en.sahih",
    val selectedTafsirId: String = "ar.muyassar",
    val downloadedRecords: Map<String, DownloadedEditionRecord> = emptyMap()
)

/**
 * Local file storage (inside app-private `filesDir/quran_offline`) for downloaded Quran
 * text editions, edition catalog cache, and user-selected edition preferences.
 * Keeps Quran text completely out of Cloud Firestore and works 100% offline once downloaded.
 */
class QuranOfflineStorage(context: Context) {

    private val baseDir = File(context.applicationContext.filesDir, "quran_offline").apply { mkdirs() }
    private val editionsDir = File(baseDir, "editions").apply { mkdirs() }
    private val catalogFile = File(baseDir, "editions_catalog.json")
    private val prefsFile = File(baseDir, "reader_prefs.json")

    private val mutex = Mutex()
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private fun safeFileName(editionId: String): String =
        editionId.replace(Regex("[^a-zA-Z0-9._-]"), "_") + ".json"

    suspend fun loadPrefs(): QuranReaderPrefs = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (!prefsFile.exists()) return@withLock QuranReaderPrefs()
            runCatching {
                json.decodeFromString<QuranReaderPrefs>(prefsFile.readText())
            }.getOrDefault(QuranReaderPrefs())
        }
    }

    private suspend fun updatePrefs(transform: (QuranReaderPrefs) -> QuranReaderPrefs): QuranReaderPrefs =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val current = if (prefsFile.exists()) {
                    runCatching { json.decodeFromString<QuranReaderPrefs>(prefsFile.readText()) }
                        .getOrDefault(QuranReaderPrefs())
                } else QuranReaderPrefs()
                val updated = transform(current)
                prefsFile.writeText(json.encodeToString(QuranReaderPrefs.serializer(), updated))
                updated
            }
        }

    suspend fun setSelectedScriptEdition(identifier: String): QuranReaderPrefs =
        updatePrefs { it.copy(selectedScriptId = identifier) }

    suspend fun setSelectedTranslationEdition(identifier: String): QuranReaderPrefs =
        updatePrefs { it.copy(selectedTranslationId = identifier) }

    suspend fun setSelectedTafsirEdition(identifier: String): QuranReaderPrefs =
        updatePrefs { it.copy(selectedTafsirId = identifier) }

    suspend fun saveCatalogCache(editions: List<QuranEdition>) = withContext(Dispatchers.IO) {
        mutex.withLock {
            runCatching {
                catalogFile.writeText(
                    json.encodeToString(kotlinx.serialization.builtins.ListSerializer(QuranEdition.serializer()), editions)
                )
            }
        }
    }

    suspend fun loadCatalogCache(): List<QuranEdition> = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (!catalogFile.exists()) return@withLock emptyList()
            runCatching {
                json.decodeFromString(
                    kotlinx.serialization.builtins.ListSerializer(QuranEdition.serializer()),
                    catalogFile.readText()
                )
            }.getOrDefault(emptyList())
        }
    }

    suspend fun saveCompleteEdition(
        edition: QuranEdition,
        surahs: Map<Int, List<StoredAyahLine>>
    ): DownloadedEditionRecord = withContext(Dispatchers.IO) {
        val payload = StoredCompleteEdition(
            identifier = edition.identifier,
            surahs = surahs,
            savedAtMs = System.currentTimeMillis()
        )
        val encoded = json.encodeToString(StoredCompleteEdition.serializer(), payload)
        val targetFile = File(editionsDir, safeFileName(edition.identifier))
        mutex.withLock {
            targetFile.writeText(encoded)
        }
        val existingRecord = loadPrefs().downloadedRecords[edition.identifier]
        val now = System.currentTimeMillis()
        val totalAyahs = surahs.values.sumOf { list -> list.count { it.numberInSurah > 0 } }
        val record = DownloadedEditionRecord(
            identifier = edition.identifier,
            englishName = edition.englishName,
            nativeName = edition.name,
            language = edition.language,
            category = edition.category,
            surahCount = surahs.size,
            ayahCount = totalAyahs,
            sizeBytes = targetFile.length(),
            downloadedAtMs = existingRecord?.downloadedAtMs ?: now,
            updatedAtMs = now
        )
        updatePrefs { prefs ->
            prefs.copy(downloadedRecords = prefs.downloadedRecords + (edition.identifier to record))
        }
        record
    }

    suspend fun loadCompleteEdition(editionId: String): StoredCompleteEdition? = withContext(Dispatchers.IO) {
        val targetFile = File(editionsDir, safeFileName(editionId))
        if (!targetFile.exists()) return@withContext null
        runCatching {
            json.decodeFromString(StoredCompleteEdition.serializer(), targetFile.readText())
        }.getOrNull()
    }

    suspend fun deleteDownloadedEdition(editionId: String): QuranReaderPrefs {
        withContext(Dispatchers.IO) {
            val targetFile = File(editionsDir, safeFileName(editionId))
            if (targetFile.exists()) targetFile.delete()
        }
        return updatePrefs { prefs ->
            prefs.copy(downloadedRecords = prefs.downloadedRecords - editionId)
        }
    }
}

