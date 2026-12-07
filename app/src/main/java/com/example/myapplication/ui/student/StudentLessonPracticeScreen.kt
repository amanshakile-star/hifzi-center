package com.example.myapplication.ui.student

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.data.local.QuranOfflineStorage
import com.example.myapplication.data.model.Ayah
import com.example.myapplication.data.remote.QuranOnlineDataSource
import com.example.myapplication.data.source.QuranCanonicalData
import com.example.myapplication.ui.components.HifziEmptyStateCard
import com.example.myapplication.ui.theme.GoldAccent
import com.example.myapplication.ui.theme.ManzilColor
import com.example.myapplication.ui.theme.QuranArabicTextStyle
import com.example.myapplication.ui.theme.QuranPaperWarm
import com.example.myapplication.ui.theme.SabqiColor
import com.example.myapplication.ui.theme.TextSecondaryLight
import kotlinx.coroutines.launch

/**
 * Restored Ayah Hide-and-Reveal Self-Practice experience tied strictly to a student's
 * assigned Surah & Ayah range.
 * All Ayahs begin hidden; students recite from memory, reveal one Ayah at a time to check
 * accuracy, optionally re-hide to drill again, and step cleanly to the next Ayah.
 * Never marks or claims official teacher verification.
 */
@Composable
fun StudentLessonPracticeScreen(
    surahNumber: Int,
    startAyah: Int,
    endAyah: Int,
    lessonTitle: String,
    onBack: () -> Unit,
    onSubmitForTeacherReview: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val surah = remember(surahNumber) {
        QuranCanonicalData.allSurahs.find { it.number == surahNumber }
    }
    val safeStart = startAyah.coerceIn(1, surah?.totalAyahs ?: startAyah.coerceAtLeast(1))
    val safeEnd = endAyah.coerceIn(safeStart, surah?.totalAyahs ?: safeStart)

    var assignedAyahs by remember { mutableStateOf<List<Ayah>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var notice by remember { mutableStateOf<String?>(null) }

    // Memorization Practice state: starts with ALL Ayahs hidden
    var revealedAyahNumbers by remember(surahNumber, safeStart, safeEnd) { mutableStateOf<Set<Int>>(emptySet()) }
    var selfCheckResults by remember(surahNumber, safeStart, safeEnd) { mutableStateOf<Map<Int, Boolean>>(emptyMap()) }
    var currentIndex by remember(surahNumber, safeStart, safeEnd) { mutableIntStateOf(0) }
    var showFirstWordHint by remember { mutableStateOf(false) }
    var showTranslationOnReveal by remember { mutableStateOf(true) }

    val listState = rememberLazyListState()

    LaunchedEffect(surahNumber, safeStart, safeEnd) {
        isLoading = true
        val prefs = QuranOfflineStorage(context).loadPrefs()
        val result = QuranOnlineDataSource.getSurahForEditions(
            context = context,
            surahNumber = surahNumber,
            scriptEditionId = prefs.selectedScriptId,
            translationEditionId = prefs.selectedTranslationId,
            loadTranslation = true
        )
        assignedAyahs = result.ayahs.filter { it.numberInSurah in safeStart..safeEnd }
        notice = if (assignedAyahs.size < (safeEnd - safeStart + 1)) {
            result.statusNotice ?: "Some Ayahs in this assigned range ($safeStart–$safeEnd) are not available offline. Connect to the internet or download your Quran script in Editions."
        } else null
        isLoading = false
    }

    val checkedCount = selfCheckResults.size
    val correctCount = selfCheckResults.values.count { it }
    val totalCount = assignedAyahs.size.coerceAtLeast(1)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Focused Lesson Practice Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Lessons")
                        }
                        Column {
                            Text(
                                text = "$lessonTitle • Hide & Reveal",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${surah?.nameEnglish ?: "Surah $surahNumber"} • Ayahs $safeStart–$safeEnd (${surah?.nameArabic ?: ""})",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondaryLight
                            )
                        }
                    }

                    TextButton(
                        onClick = {
                            revealedAyahNumbers = emptySet()
                            selfCheckResults = emptyMap()
                            currentIndex = 0
                            scope.launch { listState.animateScrollToItem(0) }
                        }
                    ) {
                        Icon(Icons.Default.Refresh, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reset All")
                    }
                }

                // Practice Progress Indicator
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Practice Progress: $checkedCount / ${assignedAyahs.size} Ayahs checked ($correctCount smooth)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { (checkedCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = SabqiColor
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = showFirstWordHint,
                        onClick = { showFirstWordHint = !showFirstWordHint },
                        label = { Text("First-Word Hint") }
                    )
                    FilterChip(
                        selected = showTranslationOnReveal,
                        onClick = { showTranslationOnReveal = !showTranslationOnReveal },
                        label = { Text("Translation When Revealed") }
                    )
                }
            }
        }

        if (isLoading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = GoldAccent)
        }

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Honest Non-Verification Disclaimer Banner
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = GoldAccent.copy(alpha = 0.09f),
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.Info, null, tint = GoldAccent, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Self-Practice Mode: Ayahs start hidden. Recite from memory, reveal one Ayah at a time to check yourself, and re-hide whenever needed. This does not verify official memorization — submit your recitation for teacher evaluation when ready.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (!notice.isNullOrBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = notice!!,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            if (assignedAyahs.isEmpty() && !isLoading) {
                item {
                    HifziEmptyStateCard(
                        icon = Icons.Default.CloudOff,
                        title = "Assigned Ayahs Unavailable Offline",
                        arabicTitle = "الآيات غير متاحة بدون إنترنت",
                        message = "Connect to the internet or download your Quran Script edition in the Quran Reader to practice Surah ${surah?.nameEnglish ?: surahNumber} ($safeStart–$safeEnd) offline."
                    )
                }
            } else {
                itemsIndexed(
                    items = assignedAyahs,
                    key = { _, ayah -> "${ayah.surahNumber}_${ayah.numberInSurah}" }
                ) { index, ayah ->
                    val isCurrent = index == currentIndex
                    val isRevealed = revealedAyahNumbers.contains(ayah.numberInSurah)
                    val selfCheck = selfCheckResults[ayah.numberInSurah]
                    val hasNext = index < assignedAyahs.lastIndex

                    PracticeAyahCard(
                        ayah = ayah,
                        isCurrentStep = isCurrent,
                        isRevealed = isRevealed,
                        selfCheckPassed = selfCheck,
                        showFirstWordHint = showFirstWordHint,
                        showTranslationOnReveal = showTranslationOnReveal,
                        hasNextAyah = hasNext,
                        nextAyahNumber = if (hasNext) assignedAyahs[index + 1].numberInSurah else null,
                        onFocusAyah = { currentIndex = index },
                        onReveal = {
                            revealedAyahNumbers = revealedAyahNumbers + ayah.numberInSurah
                            currentIndex = index
                        },
                        onHide = {
                            revealedAyahNumbers = revealedAyahNumbers - ayah.numberInSurah
                        },
                        onMarkSelfCheck = { passed ->
                            selfCheckResults = selfCheckResults + (ayah.numberInSurah to passed)
                        },
                        onContinueNext = {
                            if (hasNext) {
                                currentIndex = index + 1
                                scope.launch {
                                    listState.animateScrollToItem(index + 2)
                                }
                            }
                        }
                    )
                }

                // Bottom Completion & Submit Action Card
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Finished Practicing Ayahs $safeStart–$safeEnd?",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "You checked $checkedCount of ${assignedAyahs.size} Ayahs ($correctCount recited smoothly). You can hide all Ayahs for another round or submit your recitation to your teacher.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondaryLight
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        revealedAyahNumbers = emptySet()
                                        selfCheckResults = emptyMap()
                                        currentIndex = 0
                                        scope.launch { listState.animateScrollToItem(0) }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Replay, null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Practice Again")
                                }
                                Button(
                                    onClick = onSubmitForTeacherReview,
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                    modifier = Modifier.weight(1.25f)
                                ) {
                                    Icon(Icons.Default.Mic, null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Submit for Review")
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
private fun PracticeAyahCard(
    ayah: Ayah,
    isCurrentStep: Boolean,
    isRevealed: Boolean,
    selfCheckPassed: Boolean?,
    showFirstWordHint: Boolean,
    showTranslationOnReveal: Boolean,
    hasNextAyah: Boolean,
    nextAyahNumber: Int?,
    onFocusAyah: () -> Unit,
    onReveal: () -> Unit,
    onHide: () -> Unit,
    onMarkSelfCheck: (Boolean) -> Unit,
    onContinueNext: () -> Unit
) {
    val borderColor = when {
        isCurrentStep -> GoldAccent
        selfCheckPassed == true -> SabqiColor.copy(alpha = 0.45f)
        selfCheckPassed == false -> ManzilColor.copy(alpha = 0.45f)
        else -> MaterialTheme.colorScheme.outlineVariant
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isRevealed) MaterialTheme.colorScheme.surface else QuranPaperWarm
        ),
        border = BorderStroke(if (isCurrentStep) 2.dp else 1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onFocusAyah() }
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(
                                if (isCurrentStep) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${ayah.numberInSurah}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isCurrentStep) Color.White else MaterialTheme.colorScheme.primary
                        )
                    }
                    Column {
                        Text(
                            text = if (isCurrentStep) "Current Ayah (${ayah.surahNumber}:${ayah.numberInSurah})" else "Ayah ${ayah.numberInSurah}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (selfCheckPassed != null) {
                            Text(
                                text = if (selfCheckPassed) "Self-check: Recited smoothly" else "Self-check: Needs more practice",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selfCheckPassed) SabqiColor else ManzilColor,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                if (isRevealed) {
                    OutlinedButton(
                        onClick = onHide,
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Default.VisibilityOff, null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Hide Again", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            if (!isRevealed) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.06f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.VisibilityOff,
                            contentDescription = "Hidden for memorization",
                            tint = GoldAccent,
                            modifier = Modifier.size(26.dp)
                        )
                        if (showFirstWordHint && ayah.textArabic.isNotBlank()) {
                            val hintWords = ayah.textArabic.trim().split(Regex("\\s+")).take(2).joinToString(" ")
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Text(
                                    text = "$hintWords ...",
                                    style = QuranArabicTextStyle.copy(fontSize = 20.sp),
                                    color = MaterialTheme.colorScheme.primary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                        Text(
                            text = "Recite Ayah ${ayah.numberInSurah} from memory, then tap to verify",
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                            color = TextSecondaryLight
                        )
                        Button(
                            onClick = onReveal,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.Visibility, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Reveal Ayah ${ayah.numberInSurah}")
                        }
                    }
                }
            } else {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = "${ayah.textArabic}  ﴿${ayah.numberInSurah}﴾",
                        style = QuranArabicTextStyle.copy(fontSize = 24.sp, lineHeight = 40.sp),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Right,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (showTranslationOnReveal && ayah.textEnglish.isNotBlank()) {
                    Text(
                        text = ayah.textEnglish,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondaryLight
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Text(
                    text = "How did your recitation go?",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onMarkSelfCheck(false)
                            onHide()
                        },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            1.dp,
                            if (selfCheckPassed == false) ManzilColor else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Replay, null, tint = ManzilColor, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Retry Hidden", color = ManzilColor, maxLines = 1)
                    }

                    Button(
                        onClick = { onMarkSelfCheck(true) },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selfCheckPassed == true) SabqiColor else MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.weight(1.15f)
                    ) {
                        Icon(Icons.Default.CheckCircle, null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Recited Correctly", maxLines = 1)
                    }
                }

                if (hasNextAyah && nextAyahNumber != null) {
                    OutlinedButton(
                        onClick = onContinueNext,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Continue to Ayah $nextAyahNumber", fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, null, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

