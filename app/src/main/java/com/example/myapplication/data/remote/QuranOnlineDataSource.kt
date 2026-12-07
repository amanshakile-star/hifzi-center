package com.example.myapplication.data.remote

import android.content.Context
import com.example.myapplication.data.local.QuranOfflineStorage
import com.example.myapplication.data.local.StoredAyahLine
import com.example.myapplication.data.local.StoredCompleteEdition
import com.example.myapplication.data.model.Ayah
import com.example.myapplication.data.model.DownloadedEditionRecord
import com.example.myapplication.data.model.EditionsLoadResult
import com.example.myapplication.data.model.QuranEdition
import com.example.myapplication.data.model.QuranEditionCategory
import com.example.myapplication.data.model.SurahContentResult
import com.example.myapplication.data.model.TafsirEntry
import com.example.myapplication.data.source.QuranCanonicalData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayOutputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Multi-edition Al-Quran Cloud API client + persistent offline edition store.
 * Strictly separates Arabic Quran scripts, translations, tafsir, transliterations,
 * and audio recitations; attributes source publishers accurately; never fabricates verses.
 */
object QuranOnlineDataSource {

    private const val API_BASE = "https://api.alquran.cloud/v1"
    const val SOURCE_ATTRIBUTION = "Source: Al-Quran Cloud API (api.alquran.cloud) • Text, Translation, Tafsir & Audio rights belong to their respective authors and publishers (including King Fahad Quran Complex)."

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()

    private val json = Json { ignoreUnknownKeys = true }

    private val surahEditionCache = ConcurrentHashMap<String, List<StoredAyahLine>>()
    private val downloadedEditionMemoryCache = ConcurrentHashMap<String, StoredCompleteEdition>()
    private val tafsirCache = ConcurrentHashMap<String, TafsirEntry>()

    // Script IDs that contain bracketed encoding tags / word-by-word markup rather than clean reading script
    private val NON_PLAIN_SCRIPT_IDS = setOf(
        "quran-tajweed",
        "quran-corpus-qd",
        "quran-wordbyword",
        "quran-wordbyword-2",
        "quran-kids"
    )

    /**
     * Curated fallback edition list in case the user is offline on first launch
     * and the /v1/edition catalog has not yet been fetched and cached locally.
     */
    val builtInDefaultEditions: List<QuranEdition> = listOf(
        QuranEdition(
            identifier = "quran-uthmani",
            language = "ar",
            name = "القرآن الكريم برسم العثماني (uthmani)",
            englishName = "Al-Qur'an Uthmani Script",
            format = "text",
            apiType = "quran",
            direction = "rtl",
            category = QuranEditionCategory.QURAN_SCRIPT,
            isOfflineDownloadSupported = true,
            attributionNote = "King Fahad Glorious Quran Printing Complex via Al-Quran Cloud"
        ),
        QuranEdition(
            identifier = "quran-uthmani-min",
            language = "ar",
            name = "القرآن الكريم برسم العثماني - تشكيل بسيط",
            englishName = "Al-Qur'an Uthmani (Minimal Diacritics)",
            format = "text",
            apiType = "quran",
            direction = "rtl",
            category = QuranEditionCategory.QURAN_SCRIPT,
            isOfflineDownloadSupported = true,
            attributionNote = "Al-Quran Cloud"
        ),
        QuranEdition(
            identifier = "quran-simple",
            language = "ar",
            name = "القرآن الكريم المبسط (simple)",
            englishName = "Al-Qur'an Simple Script",
            format = "text",
            apiType = "quran",
            direction = "rtl",
            category = QuranEditionCategory.QURAN_SCRIPT,
            isOfflineDownloadSupported = true,
            attributionNote = "Al-Quran Cloud"
        ),
        QuranEdition(
            identifier = "quran-simple-clean",
            language = "ar",
            name = "القرآن الكريم المبسط بدون تشكيل",
            englishName = "Al-Qur'an Simple Clean (No Tashkeel)",
            format = "text",
            apiType = "quran",
            direction = "rtl",
            category = QuranEditionCategory.QURAN_SCRIPT,
            isOfflineDownloadSupported = true,
            attributionNote = "Al-Quran Cloud"
        ),
        QuranEdition(
            identifier = "en.sahih",
            language = "en",
            name = "Saheeh International",
            englishName = "Saheeh International (English Translation)",
            format = "text",
            apiType = "translation",
            direction = "ltr",
            category = QuranEditionCategory.TRANSLATION,
            isOfflineDownloadSupported = true,
            attributionNote = "Saheeh International — Separate translation rights apply"
        ),
        QuranEdition(
            identifier = "ar.muyassar",
            language = "ar",
            name = "تفسير الميسر",
            englishName = "Tafsir Al-Muyassar (King Fahad Complex)",
            format = "text",
            apiType = "tafsir",
            direction = "rtl",
            category = QuranEditionCategory.TAFSIR,
            isOfflineDownloadSupported = true,
            attributionNote = "King Fahad Glorious Quran Printing Complex"
        )
    )

    /**
     * Categorizes raw Al-Quran Cloud `/v1/edition` fields accurately, ensuring translations
     * (including non-Arabic editions labeled `type=quran` in the upstream API) are never labeled
     * as Arabic Quran scripts.
     */
    fun categorizeEdition(
        identifier: String,
        language: String,
        name: String,
        englishName: String,
        format: String,
        apiType: String,
        direction: String
    ): QuranEdition? {
        val cleanId = identifier.trim()
        if (cleanId.isBlank()) return null

        val category = when {
            format.equals("audio", ignoreCase = true) -> QuranEditionCategory.AUDIO_RECITATION
            apiType.equals("tafsir", ignoreCase = true) -> QuranEditionCategory.TAFSIR
            apiType.equals("transliteration", ignoreCase = true) -> QuranEditionCategory.TRANSLITERATION
            apiType.equals("translation", ignoreCase = true) -> QuranEditionCategory.TRANSLATION
            apiType.equals("quran", ignoreCase = true) && format.equals("text", ignoreCase = true) -> {
                if (!language.equals("ar", ignoreCase = true)) {
                    // Upstream API marks e.g. kk.khalifahaltai as type=quran even though it is a Kazakh translation
                    QuranEditionCategory.TRANSLATION
                } else if (cleanId in NON_PLAIN_SCRIPT_IDS) {
                    return null
                } else {
                    QuranEditionCategory.QURAN_SCRIPT
                }
            }
            else -> return null
        }

        val offlineSupported = format.equals("text", ignoreCase = true)
        val rightsNote = when (category) {
            QuranEditionCategory.QURAN_SCRIPT -> "Authentic Arabic Quran Script • Al-Quran Cloud ($cleanId)"
            QuranEditionCategory.TRANSLATION -> "Translation rights belong to publisher ($englishName)"
            QuranEditionCategory.TAFSIR -> "Tafsir commentary rights belong to publisher ($englishName)"
            QuranEditionCategory.TRANSLITERATION -> "Transliteration aid ($englishName)"
            QuranEditionCategory.AUDIO_RECITATION -> "Audio recitation catalog ($englishName) • Requires streaming permission & publisher attribution"
        }

        return QuranEdition(
            identifier = cleanId,
            language = language,
            name = name,
            englishName = englishName,
            format = format,
            apiType = apiType,
            direction = direction.ifBlank { if (language == "ar" || language == "ur" || language == "fa") "rtl" else "ltr" },
            category = category,
            isOfflineDownloadSupported = offlineSupported,
            attributionNote = rightsNote
        )
    }

    suspend fun getAvailableEditions(context: Context? = null): EditionsLoadResult = withContext(Dispatchers.IO) {
        val storage = context?.let { QuranOfflineStorage(it) }
        try {
            val req = Request.Builder().url("$API_BASE/edition").get().build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val body = resp.body.string()
                    val root = json.parseToJsonElement(body).jsonObject
                    val dataArr = root["data"]?.jsonArray
                    if (dataArr != null) {
                        val parsed = dataArr.mapNotNull { elem ->
                            val obj = elem.jsonObject
                            categorizeEdition(
                                identifier = obj["identifier"]?.jsonPrimitive?.content ?: "",
                                language = obj["language"]?.jsonPrimitive?.content ?: "",
                                name = obj["name"]?.jsonPrimitive?.content ?: "",
                                englishName = obj["englishName"]?.jsonPrimitive?.content ?: "",
                                format = obj["format"]?.jsonPrimitive?.content ?: "text",
                                apiType = obj["type"]?.jsonPrimitive?.content ?: "",
                                direction = obj["direction"]?.jsonPrimitive?.content ?: ""
                            )
                        }
                        if (parsed.isNotEmpty()) {
                            storage?.saveCatalogCache(parsed)
                            return@withContext EditionsLoadResult(
                                editions = parsed,
                                isFromOnlineCatalog = true,
                                statusNotice = null
                            )
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // Fall through cleanly to cached catalog / built-in defaults
        }

        val cached = storage?.loadCatalogCache().orEmpty()
        if (cached.isNotEmpty()) {
            return@withContext EditionsLoadResult(
                editions = cached,
                isFromOnlineCatalog = false,
                statusNotice = "Offline mode: Showing previously fetched edition catalog."
            )
        }

        EditionsLoadResult(
            editions = builtInDefaultEditions,
            isFromOnlineCatalog = false,
            statusNotice = "Offline mode: Connect to the internet to browse the full catalog of Al-Quran Cloud scripts, translations, and Tafsir editions."
        )
    }

    suspend fun downloadCompleteEdition(
        context: Context,
        edition: QuranEdition,
        onProgress: (Float) -> Unit = {}
    ): Result<DownloadedEditionRecord> = withContext(Dispatchers.IO) {
        if (!edition.isOfflineDownloadSupported) {
            return@withContext Result.failure(
                IllegalArgumentException("${edition.englishName} is an audio edition; offline text download supports text scripts, translations, and Tafsir.")
            )
        }

        try {
            onProgress(0.05f)
            val url = "$API_BASE/quran/${edition.identifier}"
            val req = Request.Builder().url(url).get().build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("Download failed with HTTP ${resp.code} for ${edition.identifier}.")
                    )
                }

                val body = resp.body
                val totalLength = body.contentLength()
                val out = ByteArrayOutputStream()
                val buf = ByteArray(16 * 1024)
                var downloaded = 0L
                body.byteStream().use { input ->
                    while (true) {
                        val read = input.read(buf)
                        if (read == -1) break
                        out.write(buf, 0, read)
                        downloaded += read
                        if (totalLength > 0L) {
                            val pct = 0.05f + (downloaded.toFloat() / totalLength.toFloat()).coerceIn(0f, 1f) * 0.75f
                            onProgress(pct)
                        } else {
                            // Uncompressed fallback estimate (~1.5 MB typical Quran text JSON)
                            val estPct = 0.05f + (downloaded.toFloat() / 1_600_000f).coerceIn(0f, 0.95f) * 0.72f
                            onProgress(estPct)
                        }
                    }
                }

                onProgress(0.84f)
                val rawJson = out.toString(Charsets.UTF_8.name())
                val root = json.parseToJsonElement(rawJson).jsonObject
                val surahsArr = root["data"]?.jsonObject?.get("surahs")?.jsonArray
                    ?: return@withContext Result.failure(
                        IllegalStateException("Unexpected API response while parsing ${edition.identifier}.")
                    )

                val surahMap = mutableMapOf<Int, List<StoredAyahLine>>()
                surahsArr.forEach { surahElem ->
                    val sObj = surahElem.jsonObject
                    val sNum = sObj["number"]?.jsonPrimitive?.intOrNull ?: 0
                    val ayahsArr = sObj["ayahs"]?.jsonArray
                    if (sNum in 1..114 && ayahsArr != null) {
                        val lines = ayahsArr.mapIndexed { idx, ayahElem ->
                            val aObj = ayahElem.jsonObject
                            val numInSurah = aObj["numberInSurah"]?.jsonPrimitive?.intOrNull ?: (idx + 1)
                            val numInQuran = aObj["number"]?.jsonPrimitive?.intOrNull ?: 0
                            val juz = aObj["juz"]?.jsonPrimitive?.intOrNull ?: 1
                            val page = aObj["page"]?.jsonPrimitive?.intOrNull ?: 1
                            val rawText = aObj["text"]?.jsonPrimitive?.content?.trimStart('\uFEFF') ?: ""
                            StoredAyahLine(
                                numberInSurah = numInSurah,
                                numberInQuran = numInQuran,
                                juz = juz,
                                page = page,
                                text = rawText
                            )
                        }
                        surahMap[sNum] = lines
                        surahEditionCache["${edition.identifier}#$sNum"] = lines
                    }
                }

                if (surahMap.isEmpty()) {
                    return@withContext Result.failure(
                        IllegalStateException("No Surah content found in downloaded payload for ${edition.identifier}.")
                    )
                }

                onProgress(0.95f)
                val storage = QuranOfflineStorage(context)
                val record = storage.saveCompleteEdition(edition, surahMap)
                downloadedEditionMemoryCache[edition.identifier] = StoredCompleteEdition(
                    identifier = edition.identifier,
                    surahs = surahMap,
                    savedAtMs = record.updatedAtMs
                )
                onProgress(1.0f)
                Result.success(record)
            }
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    private suspend fun getSingleEditionSurahLines(
        context: Context?,
        editionId: String,
        surahNumber: Int
    ): Pair<List<StoredAyahLine>?, Boolean> { // lines to isFromOfflineDownload
        val cacheKey = "$editionId#$surahNumber"

        // 1. Check downloaded complete offline edition first so offline reading is instantaneous
        if (context != null) {
            val memComplete = downloadedEditionMemoryCache[editionId]
                ?: QuranOfflineStorage(context).loadCompleteEdition(editionId)?.also {
                    downloadedEditionMemoryCache[editionId] = it
                }
            val offlineLines = memComplete?.surahs?.get(surahNumber)
            if (!offlineLines.isNullOrEmpty()) {
                return offlineLines to true
            }
        }

        // 2. Check session memory cache
        surahEditionCache[cacheKey]?.let { return it to false }

        // 3. Fetch live from Al-Quran Cloud
        try {
            val req = Request.Builder().url("$API_BASE/surah/$surahNumber/$editionId").get().build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val body = resp.body.string()
                    val root = json.parseToJsonElement(body).jsonObject
                    val ayahsArr = root["data"]?.jsonObject?.get("ayahs")?.jsonArray
                    if (ayahsArr != null) {
                        val lines = ayahsArr.mapIndexed { idx, elem ->
                            val obj = elem.jsonObject
                            StoredAyahLine(
                                numberInSurah = obj["numberInSurah"]?.jsonPrimitive?.intOrNull ?: (idx + 1),
                                numberInQuran = obj["number"]?.jsonPrimitive?.intOrNull ?: 0,
                                juz = obj["juz"]?.jsonPrimitive?.intOrNull ?: 1,
                                page = obj["page"]?.jsonPrimitive?.intOrNull ?: 1,
                                text = obj["text"]?.jsonPrimitive?.content?.trimStart('\uFEFF') ?: ""
                            )
                        }
                        if (lines.isNotEmpty()) {
                            surahEditionCache[cacheKey] = lines
                            return lines to false
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // Fall through to bundled / honest status
        }

        return null to false
    }

    suspend fun getSurahForEditions(
        context: Context? = null,
        surahNumber: Int,
        scriptEditionId: String = "quran-uthmani",
        translationEditionId: String = "en.sahih",
        loadTranslation: Boolean = true,
        scriptLabel: String = scriptEditionId,
        translationLabel: String = translationEditionId
    ): SurahContentResult = withContext(Dispatchers.IO) {
        val bundled = QuranCanonicalData.getAyahsForSurah(surahNumber)
        val surahMeta = QuranCanonicalData.allSurahs.find { it.number == surahNumber }
        val bundledByNum = bundled.associateBy { it.numberInSurah }

        val (scriptLines, scriptDownloaded) = getSingleEditionSurahLines(context, scriptEditionId, surahNumber)
        val (translationLines, translationDownloaded) = if (loadTranslation && translationEditionId.isNotBlank()) {
            getSingleEditionSurahLines(context, translationEditionId, surahNumber)
        } else {
            null to false
        }

        if (scriptLines != null) {
            val transByNum = translationLines?.associateBy { it.numberInSurah } ?: emptyMap()
            val merged = scriptLines.map { line ->
                val englishOrTrans = when {
                    !loadTranslation -> ""
                    transByNum.containsKey(line.numberInSurah) -> transByNum[line.numberInSurah]?.text ?: ""
                    translationEditionId == "en.sahih" -> bundledByNum[line.numberInSurah]?.textEnglish ?: ""
                    else -> ""
                }
                Ayah(
                    numberInSurah = line.numberInSurah,
                    surahNumber = surahNumber,
                    numberInQuran = line.numberInQuran,
                    juz = line.juz.takeIf { it > 0 } ?: (surahMeta?.juzStartNumber ?: 1),
                    page = line.page.takeIf { it > 0 } ?: 1,
                    textArabic = line.text,
                    textEnglish = englishOrTrans,
                    transliteration = bundledByNum[line.numberInSurah]?.transliteration ?: ""
                )
            }

            val transMissingNotice = if (loadTranslation && translationLines == null &&
                !(translationEditionId == "en.sahih" && merged.all { it.textEnglish.isNotBlank() })
            ) {
                "Translation '$translationLabel' is not downloaded for offline use and could not be loaded online."
            } else null

            return@withContext SurahContentResult(
                ayahs = merged,
                isFromOnlineSource = !scriptDownloaded,
                isFromOfflineDownload = scriptDownloaded,
                statusNotice = transMissingNotice,
                scriptEditionId = scriptEditionId,
                scriptLabel = scriptLabel,
                translationEditionId = translationEditionId,
                translationLabel = translationLabel
            )
        }

        // Fallback to bundled offline canonical Quran verses ONLY when offline & edition wasn't downloaded
        val expectedCount = surahMeta?.totalAyahs ?: bundled.size
        val bundledRealCount = bundled.count { it.numberInSurah > 0 }
        val notice = buildString {
            if (scriptEditionId != "quran-uthmani") {
                append("Edition '$scriptLabel' is not downloaded locally and requires internet. ")
            }
            if (bundledRealCount == 0) {
                append("No offline verses are stored for ${surahMeta?.nameEnglish ?: "this Surah"}. Download an Arabic Quran Script in Editions to read all 114 Surahs offline.")
            } else if (bundledRealCount < expectedCount) {
                append("Offline fallback: Showing $bundledRealCount of $expectedCount built-in sample verses. Download a Quran Script edition in Editions for full offline access.")
            } else {
                append("Offline fallback: Showing built-in sample text for ${surahMeta?.nameEnglish ?: "this Surah"}.")
            }
        }

        SurahContentResult(
            ayahs = bundled,
            isFromOnlineSource = false,
            isFromOfflineDownload = false,
            statusNotice = notice,
            scriptEditionId = "quran-uthmani",
            scriptLabel = "Built-in Sample",
            translationEditionId = translationEditionId,
            translationLabel = translationLabel
        )
    }

    /** Backwards-compatible wrapper used by existing callers. */
    suspend fun getSurahWithFallback(surahNumber: Int): SurahContentResult =
        getSurahForEditions(context = null, surahNumber = surahNumber)

    suspend fun getTafsirForAyah(
        ayah: Ayah,
        context: Context? = null,
        tafsirEditionId: String = "ar.muyassar",
        tafsirEditionLabel: String = "تفسير الميسر • King Fahad Quran Complex"
    ): TafsirEntry = withContext(Dispatchers.IO) {
        val key = "${ayah.surahNumber}:${ayah.numberInSurah}:$tafsirEditionId"
        tafsirCache[key]?.let { return@withContext it }

        if (ayah.numberInSurah <= 0) {
            return@withContext TafsirEntry(
                surahNumber = ayah.surahNumber,
                ayahNumber = ayah.numberInSurah,
                arabicAyahText = ayah.textArabic,
                englishTranslation = ayah.textEnglish,
                tafsirArabic = null,
                isAvailable = false,
                unavailableReason = "Tafsir is shown for numbered Quran verses (Ayahs 1 and above)."
            )
        }

        // Check if Tafsir edition is downloaded locally on the device
        if (context != null) {
            val memComplete = downloadedEditionMemoryCache[tafsirEditionId]
                ?: QuranOfflineStorage(context).loadCompleteEdition(tafsirEditionId)?.also {
                    downloadedEditionMemoryCache[tafsirEditionId] = it
                }
            val offlineLine = memComplete?.surahs?.get(ayah.surahNumber)
                ?.firstOrNull { it.numberInSurah == ayah.numberInSurah }
            if (offlineLine != null && offlineLine.text.isNotBlank()) {
                val entry = TafsirEntry(
                    surahNumber = ayah.surahNumber,
                    ayahNumber = ayah.numberInSurah,
                    arabicAyahText = ayah.textArabic,
                    englishTranslation = ayah.textEnglish,
                    tafsirArabic = offlineLine.text,
                    tafsirSource = "$tafsirEditionLabel (Downloaded Offline)",
                    isAvailable = true
                )
                tafsirCache[key] = entry
                return@withContext entry
            }
        }

        try {
            val url = "$API_BASE/ayah/${ayah.surahNumber}:${ayah.numberInSurah}/$tafsirEditionId"
            val req = Request.Builder().url(url).get().build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val body = resp.body.string()
                    val root = json.parseToJsonElement(body).jsonObject
                    val dataObj = root["data"]?.jsonObject
                    val tafsirText = dataObj?.get("text")?.jsonPrimitive?.content?.trimStart('\uFEFF')

                    if (!tafsirText.isNullOrBlank()) {
                        val entry = TafsirEntry(
                            surahNumber = ayah.surahNumber,
                            ayahNumber = ayah.numberInSurah,
                            arabicAyahText = ayah.textArabic,
                            englishTranslation = ayah.textEnglish,
                            tafsirArabic = tafsirText,
                            tafsirSource = tafsirEditionLabel,
                            isAvailable = true
                        )
                        tafsirCache[key] = entry
                        return@withContext entry
                    }
                }
            }
        } catch (_: Exception) {
            // Honest offline fallback below
        }

        TafsirEntry(
            surahNumber = ayah.surahNumber,
            ayahNumber = ayah.numberInSurah,
            arabicAyahText = ayah.textArabic,
            englishTranslation = ayah.textEnglish,
            tafsirArabic = null,
            tafsirSource = tafsirEditionLabel,
            isAvailable = false,
            unavailableReason = "'$tafsirEditionLabel' is not downloaded locally for offline reading. Download this Tafsir edition in 'Editions & Offline' or connect to the internet."
        )
    }
}
