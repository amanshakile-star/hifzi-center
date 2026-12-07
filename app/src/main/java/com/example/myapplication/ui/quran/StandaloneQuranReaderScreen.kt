package com.example.myapplication.ui.quran

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.data.model.Ayah
import com.example.myapplication.data.model.DownloadedEditionRecord
import com.example.myapplication.data.model.QuranEdition
import com.example.myapplication.data.model.QuranEditionCategory
import com.example.myapplication.data.model.Surah
import com.example.myapplication.data.model.TafsirEntry
import com.example.myapplication.data.remote.QuranOnlineDataSource
import com.example.myapplication.ui.components.HifziEmptyStateCard
import com.example.myapplication.ui.components.IslamicGeometricWatermark
import com.example.myapplication.ui.theme.GoldAccent
import com.example.myapplication.ui.theme.GoldLight
import com.example.myapplication.ui.theme.QuranArabicTextStyle
import com.example.myapplication.ui.theme.QuranPaperWarm
import com.example.myapplication.ui.theme.SabqiColor
import com.example.myapplication.ui.theme.TextSecondaryLight
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Pure, distraction-free Quran & Tafsir Reading experience shared across Guest, Student,
 * Teacher, and Teacher Manager roles.
 * Intentionally excludes all Hifz submission, voice recording, memorization hide/reveal,
 * or teacher/admin actions.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StandaloneQuranReaderScreen(
    viewModel: QuranReaderViewModel,
    initialSurahNumber: Int = 1,
    initialStartAyah: Int = 1,
    isGuest: Boolean = false,
    onExitGuest: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val surahs by viewModel.surahs.collectAsState()
    val selectedSurah by viewModel.selectedSurah.collectAsState()
    val selectedJuz by viewModel.selectedJuz.collectAsState()
    val currentAyahs by viewModel.currentAyahs.collectAsState()
    val isLoadingSurah by viewModel.isLoadingSurah.collectAsState()
    val surahNotice by viewModel.surahNotice.collectAsState()
    val isOnlineSource by viewModel.isOnlineSource.collectAsState()
    val isOfflineDownloaded by viewModel.isOfflineDownloaded.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val searchSurahMatches by viewModel.searchSurahMatches.collectAsState()
    val searchAyahMatches by viewModel.searchAyahMatches.collectAsState()
    val fontScale by viewModel.fontScale.collectAsState()
    val showTranslation by viewModel.showTranslation.collectAsState()
    val warmPaperMode by viewModel.warmPaperMode.collectAsState()
    val activeTafsirEntry by viewModel.activeTafsirEntry.collectAsState()
    val isLoadingTafsir by viewModel.isLoadingTafsir.collectAsState()

    // Editions & Offline Download States
    val scriptEditions by viewModel.scriptEditions.collectAsState()
    val translationEditions by viewModel.translationEditions.collectAsState()
    val tafsirEditions by viewModel.tafsirEditions.collectAsState()
    val audioEditions by viewModel.audioEditions.collectAsState()
    val selectedScriptId by viewModel.selectedScriptId.collectAsState()
    val selectedTranslationId by viewModel.selectedTranslationId.collectAsState()
    val selectedTafsirId by viewModel.selectedTafsirId.collectAsState()
    val downloadedRecords by viewModel.downloadedRecords.collectAsState()
    val downloadProgress by viewModel.downloadProgress.collectAsState()
    val isLoadingEditions by viewModel.isLoadingEditions.collectAsState()
    val editionsNotice by viewModel.editionsNotice.collectAsState()
    val editionActionMessage by viewModel.editionActionMessage.collectAsState()

    var showSurahPicker by remember { mutableStateOf(false) }
    var showEditionsSheet by remember { mutableStateOf(false) }
    var showSearchBar by remember { mutableStateOf(false) }
    var showDisplayControls by remember { mutableStateOf(false) }
    var showJuzBar by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()

    LaunchedEffect(initialSurahNumber) {
        if (initialSurahNumber in 1..114 && initialSurahNumber != selectedSurah.number) {
            viewModel.selectSurah(initialSurahNumber)
        }
    }

    LaunchedEffect(currentAyahs, initialStartAyah, selectedSurah.number) {
        if (initialSurahNumber == selectedSurah.number && initialStartAyah > 1 && currentAyahs.isNotEmpty()) {
            val targetIdx = currentAyahs.indexOfFirst { it.numberInSurah >= initialStartAyah }
            if (targetIdx >= 0) {
                listState.animateScrollToItem(targetIdx + 1)
            }
        }
    }

    val pageBackground = if (warmPaperMode) QuranPaperWarm else MaterialTheme.colorScheme.background
    val activeScript = scriptEditions.find { it.identifier == selectedScriptId }
    val activeTranslation = translationEditions.find { it.identifier == selectedTranslationId }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(pageBackground)
    ) {
        // Optional Guest Header Bar (MainAppShell Scaffold already handles system bar padding)
        if (isGuest) {
            Surface(
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(onClick = onExitGuest) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to Sign In",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                        Column {
                            Text(
                                text = "Al-Qur'an & Tafsir Reader",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Guest Reading Mode • القرآن الكريم والتفسير",
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldLight,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    OutlinedButton(
                        onClick = onExitGuest,
                        border = BorderStroke(1.dp, GoldLight.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Sign In",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Reader Navigation & Typography Controls Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Surah Picker Trigger
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showSurahPicker = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (selectedJuz != null) {
                                        "Juz $selectedJuz • ${selectedSurah.nameEnglish}"
                                    } else {
                                        "${selectedSurah.number}. ${selectedSurah.nameEnglish}"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${selectedSurah.nameArabic} • ${selectedSurah.totalAyahs} Ayahs • ${activeScript?.identifier ?: selectedScriptId}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondaryLight,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = "Choose Surah",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    IconButton(onClick = { showEditionsSheet = true }) {
                        Icon(
                            imageVector = Icons.Default.LibraryBooks,
                            contentDescription = "Quran Editions & Offline Downloads",
                            tint = if (downloadedRecords.isNotEmpty()) SabqiColor else MaterialTheme.colorScheme.primary
                        )
                    }

                    IconButton(onClick = { showJuzBar = !showJuzBar }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = "Browse by Juz",
                            tint = if (showJuzBar || selectedJuz != null) GoldAccent else TextSecondaryLight
                        )
                    }

                    IconButton(onClick = { showSearchBar = !showSearchBar }) {
                        Icon(
                            imageVector = if (showSearchBar) Icons.Default.Close else Icons.Default.Search,
                            contentDescription = "Search Quran",
                            tint = if (showSearchBar) MaterialTheme.colorScheme.primary else TextSecondaryLight
                        )
                    }

                    IconButton(onClick = { showDisplayControls = !showDisplayControls }) {
                        Icon(
                            imageVector = Icons.Default.FormatSize,
                            contentDescription = "Reading Settings",
                            tint = if (showDisplayControls) MaterialTheme.colorScheme.primary else TextSecondaryLight
                        )
                    }
                }

                // Juz Quick Selector
                AnimatedVisibility(visible = showJuzBar) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(viewModel.allJuz, key = { it.juzNumber }) { juz ->
                            val selected = selectedJuz == juz.juzNumber
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    viewModel.selectJuz(juz.juzNumber)
                                    showJuzBar = false
                                },
                                label = { Text("Juz ${juz.juzNumber}") }
                            )
                        }
                    }
                }

                // Typography & Paper Settings
                AnimatedVisibility(visible = showDisplayControls) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Arabic Font Size (${(fontScale * 100).toInt()}%)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Slider(
                                value = fontScale,
                                onValueChange = { viewModel.setFontScale(it) },
                                valueRange = 0.85f..1.65f,
                                modifier = Modifier.width(170.dp)
                            )
                        }
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item {
                                FilterChip(
                                    selected = showTranslation,
                                    onClick = { viewModel.toggleTranslation() },
                                    label = { Text("Translation (${activeTranslation?.language?.uppercase() ?: "ON"})") },
                                    leadingIcon = {
                                        Icon(Icons.Default.Translate, null, modifier = Modifier.size(16.dp))
                                    }
                                )
                            }
                            item {
                                FilterChip(
                                    selected = warmPaperMode,
                                    onClick = { viewModel.toggleWarmPaperMode() },
                                    label = { Text("Cream Paper") },
                                    leadingIcon = {
                                        Icon(Icons.Default.WbSunny, null, modifier = Modifier.size(16.dp))
                                    }
                                )
                            }
                            item {
                                FilterChip(
                                    selected = false,
                                    onClick = { showEditionsSheet = true },
                                    label = { Text("Editions (${downloadedRecords.size} Offline)") },
                                    leadingIcon = {
                                        Icon(Icons.Default.CloudDownload, null, modifier = Modifier.size(16.dp))
                                    }
                                )
                            }
                        }
                    }
                }

                // Search Panel
                AnimatedVisibility(visible = showSearchBar) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { viewModel.setSearchQuery(it) },
                            placeholder = { Text("Search Surah name, number (e.g. 67), or Ayah text") },
                            leadingIcon = { Icon(Icons.Default.Search, null) },
                            trailingIcon = {
                                if (searchQuery.isNotBlank()) {
                                    IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                        Icon(Icons.Default.Close, "Clear search")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (searchQuery.isNotBlank()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(170.dp)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                searchSurahMatches.take(8).forEach { s ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.06f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                viewModel.selectSurah(s.number)
                                                viewModel.setSearchQuery("")
                                                showSearchBar = false
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "${s.number}. ${s.nameEnglish} (${s.translatedName})",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = s.nameArabic,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                                searchAyahMatches.take(10).forEach { ayah ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                viewModel.selectSurah(ayah.surahNumber)
                                                viewModel.setSearchQuery("")
                                                showSearchBar = false
                                            }
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Text(
                                                text = "Surah ${ayah.surahNumber} : Ayah ${ayah.numberInSurah}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = ayah.textEnglish.ifBlank { ayah.textArabic },
                                                style = MaterialTheme.typography.bodySmall,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (isLoadingSurah) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                color = GoldAccent
            )
        }

        // Main Quran Verse Stream
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Ornamental Surah Banner + Edition Credit
            item {
                SurahCalligraphicHeader(
                    surah = selectedSurah,
                    selectedJuz = selectedJuz,
                    isOnlineSource = isOnlineSource,
                    isOfflineDownloaded = isOfflineDownloaded,
                    scriptLabel = activeScript?.englishName ?: selectedScriptId,
                    translationLabel = if (showTranslation) (activeTranslation?.englishName ?: selectedTranslationId) else null,
                    surahNotice = surahNotice,
                    onOpenEditions = { showEditionsSheet = true }
                )
            }

            if (currentAyahs.isEmpty() && !isLoadingSurah) {
                item {
                    HifziEmptyStateCard(
                        icon = Icons.Default.CloudOff,
                        title = "Edition Not Available Offline",
                        arabicTitle = "النص الكامل غير محمل للقراءة دون إنترنت",
                        message = surahNotice ?: "Download an Arabic Quran Script in 'Editions & Offline' to read all 114 Surahs offline anytime.",
                        actionButton = {
                            Button(
                                onClick = { showEditionsSheet = true },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.CloudDownload, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Open Editions & Offline")
                            }
                        }
                    )
                }
            } else {
                items(currentAyahs, key = { "${it.surahNumber}_${it.numberInSurah}" }) { ayah ->
                    AyahReadingCard(
                        ayah = ayah,
                        fontScale = fontScale,
                        showTranslation = showTranslation,
                        translationLabel = activeTranslation?.name ?: selectedTranslationId,
                        translationDirection = activeTranslation?.direction ?: "ltr",
                        onOpenTafsir = { viewModel.openTafsirForAyah(ayah) }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = QuranOnlineDataSource.SOURCE_ATTRIBUTION,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondaryLight,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp)
                )
            }
        }
    }

    // Surah Selector Bottom Sheet (All 114 Surahs)
    if (showSurahPicker) {
        ModalBottomSheet(
            onDismissRequest = { showSurahPicker = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            var sheetFilter by remember { mutableStateOf("") }
            val filtered = remember(surahs, sheetFilter) {
                if (sheetFilter.isBlank()) surahs
                else surahs.filter {
                    it.nameEnglish.contains(sheetFilter, ignoreCase = true) ||
                        it.nameArabic.contains(sheetFilter, ignoreCase = true) ||
                        it.number.toString() == sheetFilter.trim()
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp)
            ) {
                Text(
                    text = "Select Surah • اختر السورة",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = sheetFilter,
                    onValueChange = { sheetFilter = it },
                    placeholder = { Text("Filter 114 Surahs by name or number") },
                    leadingIcon = { Icon(Icons.Default.Search, null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyColumn(
                    modifier = Modifier.height(400.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filtered, key = { it.number }) { surah ->
                        val isSelected = surah.number == selectedSurah.number && selectedJuz == null
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                            else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.selectSurah(surah.number)
                                    showSurahPicker = false
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${surah.number}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = surah.nameEnglish,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${surah.translatedName} • ${surah.totalAyahs} Ayahs",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondaryLight
                                        )
                                    }
                                }
                                Text(
                                    text = surah.nameArabic,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // Editions & Offline Download Bottom Sheet
    if (showEditionsSheet) {
        EditionsAndOfflineSheet(
            scriptEditions = scriptEditions,
            translationEditions = translationEditions,
            tafsirEditions = tafsirEditions,
            audioEditions = audioEditions,
            selectedScriptId = selectedScriptId,
            selectedTranslationId = selectedTranslationId,
            selectedTafsirId = selectedTafsirId,
            downloadedRecords = downloadedRecords,
            downloadProgress = downloadProgress,
            isLoadingCatalog = isLoadingEditions,
            catalogNotice = editionsNotice,
            actionMessage = editionActionMessage,
            onRefreshCatalog = { viewModel.loadEditionsCatalog() },
            onSelectScript = { viewModel.selectScriptEdition(it) },
            onSelectTranslation = { viewModel.selectTranslationEdition(it) },
            onSelectTafsir = { viewModel.selectTafsirEdition(it) },
            onDownloadOrUpdate = { viewModel.downloadOrUpdateEdition(it) },
            onDeleteOffline = { viewModel.deleteDownloadedEdition(it) },
            onDismiss = {
                viewModel.clearEditionActionMessage()
                showEditionsSheet = false
            }
        )
    }

    // Tafsir Bottom Sheet
    activeTafsirEntry?.let { entry ->
        TafsirBottomSheet(
            entry = entry,
            isLoading = isLoadingTafsir,
            onOpenEditions = {
                viewModel.closeTafsir()
                showEditionsSheet = true
            },
            onDismiss = { viewModel.closeTafsir() }
        )
    }
}

@Composable
private fun SurahCalligraphicHeader(
    surah: Surah,
    selectedJuz: Int?,
    isOnlineSource: Boolean,
    isOfflineDownloaded: Boolean,
    scriptLabel: String,
    translationLabel: String?,
    surahNotice: String?,
    onOpenEditions: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            IslamicGeometricWatermark(
                color = GoldLight.copy(alpha = 0.15f),
                modifier = Modifier.matchParentSize()
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = Color.White.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = if (selectedJuz != null) "Juz $selectedJuz" else "Surah ${surah.number}",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldLight,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        color = Color.White.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { onOpenEditions() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = when {
                                    isOfflineDownloaded -> Icons.Default.DownloadDone
                                    isOnlineSource -> Icons.Default.CloudDone
                                    else -> Icons.Default.CloudOff
                                },
                                contentDescription = null,
                                tint = GoldLight,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = when {
                                    isOfflineDownloaded -> "Downloaded Offline"
                                    isOnlineSource -> "Al-Quran Cloud Live"
                                    else -> "Built-in Sample"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                }

                Text(
                    text = surah.nameArabic,
                    style = QuranArabicTextStyle.copy(fontSize = 30.sp, lineHeight = 42.sp),
                    fontWeight = FontWeight.Bold,
                    color = GoldLight,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "${surah.nameEnglish} — ${surah.translatedName}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "${surah.revelationType} • ${surah.totalAyahs} Ayahs • Script: $scriptLabel" +
                        if (translationLabel != null) " • Translation: $translationLabel" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.88f),
                    textAlign = TextAlign.Center
                )

                if (surah.number != 1 && surah.number != 9 && selectedJuz == null) {
                    HorizontalDivider(
                        color = GoldLight.copy(alpha = 0.25f),
                        modifier = Modifier.padding(vertical = 6.dp)
                    )
                    Text(
                        text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                        style = QuranArabicTextStyle.copy(fontSize = 22.sp),
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                }

                if (!surahNotice.isNullOrBlank()) {
                    Surface(
                        color = GoldLight.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                    ) {
                        Text(
                            text = surahNotice,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AyahReadingCard(
    ayah: Ayah,
    fontScale: Float,
    showTranslation: Boolean,
    translationLabel: String,
    translationDirection: String,
    onOpenTafsir: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                ) {
                    Text(
                        text = "${ayah.surahNumber}:${ayah.numberInSurah}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                OutlinedButton(
                    onClick = onOpenTafsir,
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.65f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.primary
                    ),
                    shape = RoundedCornerShape(999.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = null,
                        tint = GoldAccent,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Tafsir • التفسير",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Explicit RTL Arabic script rendering preserving diacritics verbatim
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = "${ayah.textArabic}  ﴿${ayah.numberInSurah}﴾",
                    style = QuranArabicTextStyle.copy(
                        fontSize = (24f * fontScale).sp,
                        lineHeight = (40f * fontScale).sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Right,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (showTranslation && ayah.textEnglish.isNotBlank()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                val transLayoutDir = if (translationDirection.equals("rtl", ignoreCase = true)) {
                    LayoutDirection.Rtl
                } else {
                    LayoutDirection.Ltr
                }
                Text(
                    text = translationLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.SemiBold
                )
                CompositionLocalProvider(LocalLayoutDirection provides transLayoutDir) {
                    Text(
                        text = ayah.textEnglish,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = (14.5f * fontScale.coerceAtMost(1.25f)).sp,
                            lineHeight = (21f * fontScale.coerceAtMost(1.25f)).sp
                        ),
                        color = TextSecondaryLight,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditionsAndOfflineSheet(
    scriptEditions: List<QuranEdition>,
    translationEditions: List<QuranEdition>,
    tafsirEditions: List<QuranEdition>,
    audioEditions: List<QuranEdition>,
    selectedScriptId: String,
    selectedTranslationId: String,
    selectedTafsirId: String,
    downloadedRecords: Map<String, DownloadedEditionRecord>,
    downloadProgress: Map<String, Float>,
    isLoadingCatalog: Boolean,
    catalogNotice: String?,
    actionMessage: String?,
    onRefreshCatalog: () -> Unit,
    onSelectScript: (String) -> Unit,
    onSelectTranslation: (String) -> Unit,
    onSelectTafsir: (String) -> Unit,
    onDownloadOrUpdate: (QuranEdition) -> Unit,
    onDeleteOffline: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedCategoryTab by remember { mutableIntStateOf(0) }
    var filterQuery by remember { mutableStateOf("") }
    val dateFormatter = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

    val displayedEditions = remember(
        selectedCategoryTab,
        filterQuery,
        scriptEditions,
        translationEditions,
        tafsirEditions,
        audioEditions
    ) {
        val base = when (selectedCategoryTab) {
            0 -> scriptEditions
            1 -> translationEditions
            2 -> tafsirEditions
            else -> audioEditions
        }
        if (filterQuery.isBlank()) base
        else base.filter {
            it.englishName.contains(filterQuery, ignoreCase = true) ||
                it.name.contains(filterQuery, ignoreCase = true) ||
                it.language.contains(filterQuery, ignoreCase = true) ||
                it.identifier.contains(filterQuery, ignoreCase = true)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Quran Editions & Offline Storage",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "الإصدارات والتحميل للقراءة بدون إنترنت",
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldAccent
                    )
                }
                IconButton(onClick = onRefreshCatalog) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh Editions Catalog")
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close Editions")
                }
            }

            if (isLoadingCatalog) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.06f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = QuranOnlineDataSource.SOURCE_ATTRIBUTION,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondaryLight,
                    modifier = Modifier.padding(10.dp)
                )
            }

            if (!catalogNotice.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = GoldAccent.copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = catalogNotice,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (!actionMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SabqiColor.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = actionMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = SabqiColor,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            ScrollableTabRow(
                selectedTabIndex = selectedCategoryTab,
                containerColor = Color.Transparent,
                edgePadding = 0.dp
            ) {
                Tab(
                    selected = selectedCategoryTab == 0,
                    onClick = { selectedCategoryTab = 0 },
                    text = { Text("Arabic Scripts (${scriptEditions.size})") }
                )
                Tab(
                    selected = selectedCategoryTab == 1,
                    onClick = { selectedCategoryTab = 1 },
                    text = { Text("Translations (${translationEditions.size})") }
                )
                Tab(
                    selected = selectedCategoryTab == 2,
                    onClick = { selectedCategoryTab = 2 },
                    text = { Text("Tafsir (${tafsirEditions.size})") }
                )
                Tab(
                    selected = selectedCategoryTab == 3,
                    onClick = { selectedCategoryTab = 3 },
                    text = { Text("Audio (${audioEditions.size})") }
                )
            }

            OutlinedTextField(
                value = filterQuery,
                onValueChange = { filterQuery = it },
                placeholder = { Text("Filter by name, language (en/ar/ur), or identifier") },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(displayedEditions, key = { "${it.category}_${it.identifier}" }) { edition ->
                    val isSelected = when (edition.category) {
                        QuranEditionCategory.QURAN_SCRIPT -> edition.identifier == selectedScriptId
                        QuranEditionCategory.TRANSLATION,
                        QuranEditionCategory.TRANSLITERATION -> edition.identifier == selectedTranslationId
                        QuranEditionCategory.TAFSIR -> edition.identifier == selectedTafsirId
                        QuranEditionCategory.AUDIO_RECITATION -> false
                    }
                    val offlineRecord = downloadedRecords[edition.identifier]
                    val activePct = downloadProgress[edition.identifier]

                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                            else MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = edition.englishName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${edition.name} • [${edition.language.uppercase()}] • ${edition.category.title}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondaryLight
                                    )
                                    Text(
                                        text = "ID: ${edition.identifier} • ${edition.attributionNote}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondaryLight
                                    )
                                }
                                if (isSelected) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.primary
                                    ) {
                                        Text(
                                            text = "Active",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }

                            if (activePct != null) {
                                LinearProgressIndicator(
                                    progress = { activePct.coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text(
                                    text = "Downloading full edition (${(activePct * 100).toInt()}%)...",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            if (offlineRecord != null) {
                                val sizeMb = String.format(Locale.US, "%.2f MB", offlineRecord.sizeBytes / (1024f * 1024f))
                                Text(
                                    text = "Downloaded locally (${offlineRecord.surahCount} Surahs, $sizeMb) • Updated ${dateFormatter.format(Date(offlineRecord.updatedAtMs))}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SabqiColor,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (edition.category != QuranEditionCategory.AUDIO_RECITATION) {
                                    OutlinedButton(
                                        onClick = {
                                            when (edition.category) {
                                                QuranEditionCategory.QURAN_SCRIPT -> onSelectScript(edition.identifier)
                                                QuranEditionCategory.TRANSLATION,
                                                QuranEditionCategory.TRANSLITERATION -> onSelectTranslation(edition.identifier)
                                                QuranEditionCategory.TAFSIR -> onSelectTafsir(edition.identifier)
                                                QuranEditionCategory.AUDIO_RECITATION -> Unit
                                            }
                                        },
                                        enabled = !isSelected,
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        if (isSelected) {
                                            Icon(Icons.Default.CheckCircle, null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Selected")
                                        } else {
                                            Text("Use Edition")
                                        }
                                    }
                                } else {
                                    Text(
                                        text = "Audio Recitation Edition (catalog only — separate publisher rights)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondaryLight
                                    )
                                }

                                if (edition.isOfflineDownloadSupported && activePct == null) {
                                    Button(
                                        onClick = { onDownloadOrUpdate(edition) },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (offlineRecord != null) Icons.Default.Refresh else Icons.Default.CloudDownload,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(if (offlineRecord != null) "Update Offline" else "Download Offline")
                                    }

                                    if (offlineRecord != null) {
                                        IconButton(onClick = { onDeleteOffline(edition.identifier) }) {
                                            Icon(
                                                imageVector = Icons.Default.DeleteOutline,
                                                contentDescription = "Delete offline edition",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TafsirBottomSheet(
    entry: TafsirEntry,
    isLoading: Boolean,
    onOpenEditions: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 10.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Tafsir • التفسير",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Surah ${entry.surahNumber} • Ayah ${entry.ayahNumber}",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondaryLight
                    )
                }
                TextButton(onClick = onOpenEditions) {
                    Text("Change Edition")
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close Tafsir")
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = QuranPaperWarm,
                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = entry.arabicAyahText,
                        style = QuranArabicTextStyle.copy(fontSize = 21.sp, lineHeight = 36.sp),
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            if (isLoading) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(vertical = 12.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Text(
                        text = "Loading Tafsir...",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else if (entry.isAvailable && !entry.tafsirArabic.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.05f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = entry.tafsirSource,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Text(
                                text = entry.tafsirArabic,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = 18.sp,
                                    lineHeight = 30.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = entry.unavailableReason ?: "This Tafsir edition is not downloaded locally and requires connectivity.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        OutlinedButton(onClick = onOpenEditions, shape = RoundedCornerShape(10.dp)) {
                            Icon(Icons.Default.CloudDownload, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Download Tafsir Offline")
                        }
                    }
                }
            }

            if (entry.englishTranslation.isNotBlank()) {
                Text(
                    text = "Translation",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextSecondaryLight
                )
                Text(
                    text = entry.englishTranslation,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Close Tafsir")
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
