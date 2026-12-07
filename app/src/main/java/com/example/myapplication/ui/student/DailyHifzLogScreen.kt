package com.example.myapplication.ui.student

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.myapplication.audio.PlaybackState
import com.example.myapplication.audio.RecordingState
import com.example.myapplication.data.model.AssignmentStatus
import com.example.myapplication.data.model.HifzLog
import com.example.myapplication.data.model.LogStatus
import com.example.myapplication.data.model.LogType
import com.example.myapplication.data.model.TeacherAssignment
import com.example.myapplication.ui.components.AyahRangeInput
import com.example.myapplication.ui.theme.EmeraldPrimary
import com.example.myapplication.ui.theme.GoldAccent
import com.example.myapplication.ui.theme.GoldLight
import com.example.myapplication.ui.theme.ManzilColor
import com.example.myapplication.ui.theme.SabaqColor
import com.example.myapplication.ui.theme.SabqiColor
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyHifzLogScreen(
    viewModel: StudentViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedTabIndex by remember { mutableIntStateOf(0) }

    // Student & Target Info
    val student by viewModel.student.collectAsState()
    val profile = student.studentProfile
    val studentAssignments by viewModel.studentAssignments.collectAsState()

    // Log Form State
    val surahs by viewModel.surahs.collectAsState()
    val logType by viewModel.logType.collectAsState()
    val logSurah by viewModel.logSurah.collectAsState()
    val logStartAyah by viewModel.logStartAyah.collectAsState()
    val logEndAyah by viewModel.logEndAyah.collectAsState()
    val logJuz by viewModel.logJuz.collectAsState()
    val logNotes by viewModel.logNotes.collectAsState()
    val recordedAudioPath by viewModel.recordedAudioPath.collectAsState()

    // Recorder state
    val recordingState by viewModel.recordingState.collectAsState()
    val recordingDurationMs by viewModel.recordingDurationMs.collectAsState()
    val playbackState by viewModel.playbackState.collectAsState()
    val playbackPositionMs by viewModel.playbackPositionMs.collectAsState()
    val playbackDurationMs by viewModel.playbackDurationMs.collectAsState()
    val currentPlayingUri by viewModel.currentPlayingUri.collectAsState()

    // History state
    val studentLogs by viewModel.studentLogs.collectAsState()
    val selectedFilter by viewModel.selectedHistoryFilter.collectAsState()

    var selectedAssignmentToSubmit by remember { mutableStateOf<TeacherAssignment?>(null) }
    var isAyahRangeValid by remember { mutableStateOf(true) }
    var ayahRangeError by remember { mutableStateOf<String?>(null) }
    var juzText by remember(logJuz) { mutableStateOf(logJuz.toString()) }
    var juzError by remember { mutableStateOf<String?>(null) }

    // Audio Permission Launcher
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.startRecording()
        } else {
            Toast.makeText(context, "Microphone permission is required for recitation recording.", Toast.LENGTH_SHORT).show()
        }
    }

    fun requestRecordPermissionAndStart() {
        val permissionCheck = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO)
        if (permissionCheck == PackageManager.PERMISSION_GRANTED) {
            viewModel.startRecording()
        } else {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0.dp),
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .background(MaterialTheme.colorScheme.background)
        ) {
            // --- HEADER & DAILY TARGETS BANNER (Modern Islamic Minimalist) ---
            Surface(
                tonalElevation = 2.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Daily Hifz & Recitation",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "تسجيل التسميع اليومي والمتابعة",
                                style = MaterialTheme.typography.labelMedium,
                                color = GoldAccent,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.4f)),
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.GraphicEq,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Daily Target Badges Row
                    if (profile != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TargetChip(
                                title = "Sabaq",
                                subtitleAr = "السبق",
                                target = profile.dailySabaqTarget,
                                badgeColor = SabaqColor,
                                modifier = Modifier.weight(1f)
                            )
                            TargetChip(
                                title = "Sabqi",
                                subtitleAr = "السبقي",
                                target = profile.dailySabqiTarget,
                                badgeColor = SabqiColor,
                                modifier = Modifier.weight(1f)
                            )
                            TargetChip(
                                title = "Manzil",
                                subtitleAr = "المنزل",
                                target = profile.dailyManzilTarget,
                                badgeColor = ManzilColor,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Primary Tab Row
                    PrimaryTabRow(
                        selectedTabIndex = selectedTabIndex,
                        containerColor = Color.Transparent,
                        contentColor = MaterialTheme.colorScheme.primary,
                        divider = {}
                    ) {
                        Tab(
                            selected = selectedTabIndex == 0,
                            onClick = { selectedTabIndex = 0 },
                            text = {
                                Text(
                                    text = "New Recitation",
                                    fontWeight = if (selectedTabIndex == 0) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 13.sp
                                )
                            },
                            icon = { Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp)) }
                        )
                        Tab(
                            selected = selectedTabIndex == 1,
                            onClick = { selectedTabIndex = 1 },
                            text = {
                                Text(
                                    text = "Submissions (${studentLogs.size + studentAssignments.count { it.status != AssignmentStatus.ASSIGNED }})",
                                    fontWeight = if (selectedTabIndex == 1) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 13.sp
                                )
                            },
                            icon = { Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(18.dp)) }
                        )
                    }
                }
            }

            // --- TAB CONTENTS ---
            if (selectedTabIndex == 0) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // SECTION 0: TEACHER ASSIGNED PORTIONS
                    if (studentAssignments.isNotEmpty()) {
                        item {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.4f)),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f))
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Default.Assignment,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                text = "Teacher Assigned Portions",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "واجبات المعلم المحددة للمراجعة",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = GoldAccent
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(14.dp))

                                    studentAssignments.forEach { assignment ->
                                        AssignmentCardItem(
                                            assignment = assignment,
                                            isSelected = selectedAssignmentToSubmit?.id == assignment.id,
                                            onSubmitForReview = {
                                                selectedAssignmentToSubmit = assignment
                                                surahs.find { it.number == assignment.surahNumber }?.let { s ->
                                                    viewModel.setLogSurah(s)
                                                    viewModel.setLogStartAyah(assignment.startAyah)
                                                    viewModel.setLogEndAyah(assignment.endAyah)
                                                    viewModel.setLogType(assignment.logType)
                                                }
                                            },
                                            onDirectSubmit = {
                                                val success = viewModel.submitAssignment(
                                                    assignmentId = assignment.id,
                                                    audioRecordingPath = recordedAudioPath,
                                                    notes = logNotes
                                                )
                                                if (success) {
                                                    scope.launch {
                                                        snackbarHostState.showSnackbar("Submitted '${assignment.surahName}' for teacher review!")
                                                    }
                                                } else {
                                                    Toast.makeText(context, "Cannot submit: Portion is already under review or approved.", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                    }
                                }
                            }
                        }
                    }

                    // SECTION 1: HIFZ LOGGING HEADER & TYPE SELECTOR CHIPS
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "1. Select Portion Type",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "نوع المحفوظ",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GoldAccent,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Spacer(modifier = Modifier.height(12.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    LogType.entries.forEach { type ->
                                        val isSelected = logType == type
                                        val chipColor = when (type) {
                                            LogType.SABAQ -> SabaqColor
                                            LogType.SABQI -> SabqiColor
                                            LogType.MANZIL -> ManzilColor
                                        }

                                        Surface(
                                            onClick = { viewModel.setLogType(type) },
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (isSelected) chipColor else chipColor.copy(alpha = 0.08f),
                                            border = BorderStroke(
                                                width = if (isSelected) 2.dp else 1.dp,
                                                color = if (isSelected) chipColor else chipColor.copy(alpha = 0.35f)
                                            ),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text(
                                                    text = when (type) {
                                                        LogType.SABAQ -> "سَبَق"
                                                        LogType.SABQI -> "سَبْقِي"
                                                        LogType.MANZIL -> "مَنْزِل"
                                                    },
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 15.sp,
                                                    color = if (isSelected) Color.White else chipColor
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = type.displayName.split(" ").first(),
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 12.sp,
                                                    color = if (isSelected) Color.White else chipColor
                                                )
                                                Text(
                                                    text = when (type) {
                                                        LogType.SABAQ -> "New Lesson"
                                                        LogType.SABQI -> "Recent Rev."
                                                        LogType.MANZIL -> "Old Revision"
                                                    },
                                                    fontSize = 10.sp,
                                                    color = if (isSelected) Color.White.copy(alpha = 0.85f) else chipColor.copy(alpha = 0.75f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // SECTION 2: SURAH & AYAH RANGE SELECTION
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "2. Surah & Ayah Selection",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "تحديد الآيات والسورة",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GoldAccent
                                    )
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                var surahDropdownExpanded by remember { mutableStateOf(false) }

                                Box(modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = { surahDropdownExpanded = true },
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 4.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                                    modifier = Modifier.size(30.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Text(
                                                            text = "${logSurah.number}",
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.primary
                                                        )
                                                    }
                                                }
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Text(
                                                    text = "${logSurah.nameEnglish} • ${logSurah.nameArabic}",
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    fontSize = 14.sp
                                                )
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = "Change",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Icon(
                                                    imageVector = Icons.Default.KeyboardArrowDown,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }

                                    DropdownMenu(
                                        expanded = surahDropdownExpanded,
                                        onDismissRequest = { surahDropdownExpanded = false },
                                        modifier = Modifier.heightIn(max = 260.dp)
                                    ) {
                                        surahs.forEach { surahItem ->
                                            DropdownMenuItem(
                                                text = {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = "${surahItem.number}. ${surahItem.nameEnglish}",
                                                            fontWeight = FontWeight.Medium
                                                        )
                                                        Text(
                                                            text = surahItem.nameArabic,
                                                            fontWeight = FontWeight.Bold,
                                                            color = GoldAccent
                                                        )
                                                    }
                                                },
                                                onClick = {
                                                    viewModel.setLogSurah(surahItem)
                                                    surahDropdownExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                // Quick Range Preset Chips
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(
                                        "+5 Ayahs" to 5,
                                        "+10 Ayahs" to 10,
                                        "+1 Page (15)" to 15,
                                        "Entire Surah" to logSurah.totalAyahs
                                    ).forEach { (label, count) ->
                                        Surface(
                                            onClick = {
                                                if (label == "Entire Surah") {
                                                    viewModel.setLogStartAyah(1)
                                                    viewModel.setLogEndAyah(logSurah.totalAyahs)
                                                } else {
                                                    viewModel.setLogEndAyah((logStartAyah + count - 1).coerceAtMost(logSurah.totalAyahs))
                                                }
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.35f))
                                        ) {
                                            Text(
                                                text = label,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                AyahRangeInput(
                                    surah = logSurah,
                                    startAyah = logStartAyah,
                                    endAyah = logEndAyah,
                                    accentColor = GoldAccent,
                                    onValidRangeChanged = { s, e ->
                                        viewModel.setLogRange(s, e)
                                    },
                                    onValidationChanged = { valid, err ->
                                        isAyahRangeValid = valid
                                        ayahRangeError = err
                                    }
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                // Juz Field (1-30, allows clearing while typing)
                                OutlinedTextField(
                                    value = juzText,
                                    onValueChange = { raw ->
                                        if (raw.all { it.isDigit() } && raw.length <= 2) {
                                            juzText = raw
                                            val parsed = raw.toIntOrNull()
                                            when {
                                                parsed == null -> juzError = "Enter Juz 1–30"
                                                parsed !in 1..30 -> juzError = "Juz must be between 1 and 30"
                                                else -> {
                                                    juzError = null
                                                    viewModel.setLogJuz(parsed)
                                                }
                                            }
                                        }
                                    },
                                    label = { Text("Juz Number (1–30)") },
                                    isError = juzError != null,
                                    supportingText = juzError?.let { msg -> { Text(msg) } },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    shape = RoundedCornerShape(12.dp),
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = GoldAccent,
                                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.25f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "۝",
                                            fontSize = 16.sp,
                                            color = GoldAccent
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "${logEndAyah - logStartAyah + 1} Ayahs selected from Surah ${logSurah.nameEnglish} (Max: ${logSurah.totalAyahs})",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // SECTION 3: AUDIO RECITATION RECORDING WIDGET (Emerald & Gold)
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "3. Voice Recitation Recording",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "تسجيل التلاوة صوتياً للمراجعة",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = GoldAccent
                                        )
                                    }

                                    if (recordedAudioPath != null) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.CheckCircle,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = "Attached",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(20.dp))

                                val infiniteTransition = rememberInfiniteTransition(label = "pulse")
                                val pulseScale by infiniteTransition.animateFloat(
                                    initialValue = 1.0f,
                                    targetValue = if (recordingState == RecordingState.RECORDING) 1.22f else 1.0f,
                                    animationSpec = infiniteRepeatable(
                                        animation = tween(750),
                                        repeatMode = RepeatMode.Reverse
                                    ),
                                    label = "pulseScale"
                                )

                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.size(110.dp)
                                ) {
                                    if (recordingState == RecordingState.RECORDING) {
                                        Box(
                                            modifier = Modifier
                                                .size(96.dp)
                                                .scale(pulseScale)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.error.copy(alpha = 0.2f))
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(86.dp)
                                                .clip(CircleShape)
                                                .background(GoldAccent.copy(alpha = 0.15f))
                                        )
                                    }

                                    Surface(
                                        onClick = {
                                            when (recordingState) {
                                                RecordingState.RECORDING -> viewModel.pauseRecording()
                                                RecordingState.PAUSED -> viewModel.resumeRecording()
                                                else -> requestRecordPermissionAndStart()
                                            }
                                        },
                                        shape = CircleShape,
                                        color = when (recordingState) {
                                            RecordingState.RECORDING -> MaterialTheme.colorScheme.error
                                            RecordingState.PAUSED -> GoldAccent
                                            else -> MaterialTheme.colorScheme.primary
                                        },
                                        shadowElevation = 4.dp,
                                        modifier = Modifier.size(76.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = when (recordingState) {
                                                    RecordingState.RECORDING -> Icons.Default.Pause
                                                    RecordingState.PAUSED -> Icons.Default.PlayArrow
                                                    else -> Icons.Default.Mic
                                                },
                                                contentDescription = "Record",
                                                tint = Color.White,
                                                modifier = Modifier.size(36.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                when (recordingState) {
                                    RecordingState.RECORDING, RecordingState.PAUSED -> {
                                        val seconds = (recordingDurationMs / 1000) % 60
                                        val minutes = (recordingDurationMs / 1000) / 60
                                        Text(
                                            text = String.format(Locale.US, "%02d:%02d", minutes, seconds),
                                            style = MaterialTheme.typography.headlineMedium,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace,
                                            color = if (recordingState == RecordingState.RECORDING) MaterialTheme.colorScheme.error else GoldAccent
                                        )

                                        // Animated Live Waveform Bars
                                        if (recordingState == RecordingState.RECORDING) {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.height(28.dp)
                                            ) {
                                                val heights = listOf(10f, 18f, 24f, 14f, 22f, 28f, 16f, 26f, 12f, 20f, 16f, 22f)
                                                heights.forEachIndexed { idx, targetH ->
                                                    val animatedH by infiniteTransition.animateFloat(
                                                        initialValue = 6f,
                                                        targetValue = targetH,
                                                        animationSpec = infiniteRepeatable(
                                                            animation = tween(280 + (idx * 30)),
                                                            repeatMode = RepeatMode.Reverse
                                                        ),
                                                        label = "wave_$idx"
                                                    )
                                                    Box(
                                                        modifier = Modifier
                                                            .width(4.dp)
                                                            .height(animatedH.dp)
                                                            .clip(RoundedCornerShape(2.dp))
                                                            .background(if (idx % 2 == 0) MaterialTheme.colorScheme.error else GoldAccent)
                                                    )
                                                }
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(10.dp))

                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            OutlinedButton(
                                                onClick = { viewModel.cancelRecording() },
                                                shape = RoundedCornerShape(12.dp)
                                            ) {
                                                Text("Cancel")
                                            }
                                            Button(
                                                onClick = { viewModel.stopRecording() },
                                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                                shape = RoundedCornerShape(12.dp)
                                            ) {
                                                Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Finish Recording")
                                            }
                                        }
                                    }
                                    else -> {
                                        Text(
                                            text = if (recordedAudioPath == null) "Tap microphone to record recitation audio" else "Recitation Recorded Successfully",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                                        )
                                    }
                                }

                                if (recordedAudioPath != null && recordingState != RecordingState.RECORDING && recordingState != RecordingState.PAUSED) {
                                    Spacer(modifier = Modifier.height(16.dp))

                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.3f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "Recitation Preview",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Text(
                                                    text = "استمع لتسجيلك",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = GoldAccent
                                                )
                                            }

                                            Spacer(modifier = Modifier.height(10.dp))

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                val isPlayingThis = currentPlayingUri == recordedAudioPath && playbackState == PlaybackState.PLAYING

                                                IconButton(
                                                    onClick = {
                                                        if (isPlayingThis) viewModel.pausePlayback()
                                                        else recordedAudioPath?.let { audioPath -> viewModel.playAudio(audioPath) }
                                                    },
                                                    modifier = Modifier
                                                        .size(42.dp)
                                                        .clip(CircleShape)
                                                        .background(MaterialTheme.colorScheme.primary)
                                                ) {
                                                    Icon(
                                                        imageVector = if (isPlayingThis) Icons.Default.Pause else Icons.Default.PlayArrow,
                                                        contentDescription = "Play Preview",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(22.dp)
                                                    )
                                                }

                                                Spacer(modifier = Modifier.width(12.dp))

                                                Column(modifier = Modifier.weight(1f)) {
                                                    val positionSec = playbackPositionMs / 1000
                                                    val durationSec = (playbackDurationMs / 1000).coerceAtLeast(1)

                                                    LinearProgressIndicator(
                                                        progress = { (positionSec.toFloat() / durationSec.toFloat()).coerceIn(0f, 1f) },
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(6.dp)
                                                            .clip(RoundedCornerShape(3.dp)),
                                                        color = GoldAccent,
                                                        trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                                    )

                                                    Spacer(modifier = Modifier.height(4.dp))

                                                    Text(
                                                        text = String.format(Locale.US, "%02d:%02d / %02d:%02d", positionSec / 60, positionSec % 60, durationSec / 60, durationSec % 60),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }

                                                Spacer(modifier = Modifier.width(8.dp))

                                                IconButton(
                                                    onClick = { viewModel.setRecordedAudioPath(null) },
                                                    modifier = Modifier.size(36.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Delete,
                                                        contentDescription = "Discard Recording",
                                                        tint = MaterialTheme.colorScheme.error,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // SECTION 4: NOTES & SUBMIT BUTTON (Modern Islamic Minimalist)
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "4. Additional Notes for Ustadh",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(8.dp))

                                OutlinedTextField(
                                    value = logNotes,
                                    onValueChange = { viewModel.setLogNotes(it) },
                                    placeholder = { Text("Add any notes, questions, or comments for Ustadh...") },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(96.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = GoldAccent,
                                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                                    )
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                // Quick Note Suggestion Chips
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(
                                        "تم الحفظ متقناً بحمد الله ✨",
                                        "مراجعة التجويد 🌿",
                                        "كررت 3 مرات 🔁"
                                    ).forEach { template ->
                                        Surface(
                                            onClick = {
                                                val current = logNotes.trim()
                                                viewModel.setLogNotes(if (current.isBlank()) template else "$current • $template")
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.25f))
                                        ) {
                                            Text(
                                                text = template,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(18.dp))

                                val targetAssignment = selectedAssignmentToSubmit
                                Button(
                                    onClick = {
                                        if (!isAyahRangeValid || juzError != null) {
                                            scope.launch {
                                                snackbarHostState.showSnackbar(
                                                    ayahRangeError ?: juzError ?: "Please enter a valid Ayah range."
                                                )
                                            }
                                            return@Button
                                        }
                                        val success = if (targetAssignment != null) {
                                            viewModel.submitAssignment(targetAssignment.id)
                                        } else {
                                            viewModel.submitHifzLog()
                                        }
                                        if (success) {
                                            scope.launch {
                                                snackbarHostState.showSnackbar("I have memorized this portion — Submitted for review!")
                                            }
                                            selectedAssignmentToSubmit = null
                                            selectedTabIndex = 1
                                        } else {
                                            scope.launch {
                                                snackbarHostState.showSnackbar("Submission could not be completed. Please check your account status or connection.")
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Send,
                                        contentDescription = null,
                                        tint = GoldAccent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "I have memorized this portion — Submit for review",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // SECTION 5: LOG HISTORY TAB / LIST CARD DISPLAY
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(bottom = 12.dp)
                    ) {
                        listOf("ALL", "SABAQ", "SABQI", "MANZIL").forEach { filter ->
                            FilterChip(
                                selected = selectedFilter == filter,
                                onClick = { viewModel.setHistoryFilter(filter) },
                                label = { Text(filter, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                                shape = RoundedCornerShape(10.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    if (studentLogs.isEmpty() && studentAssignments.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No submission records found for selected filter.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        }
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(studentAssignments, key = { "assign_${it.id}" }) { assignment ->
                                AssignmentStatusCard(
                                    assignment = assignment,
                                    onResubmit = {
                                        viewModel.submitAssignment(assignment.id)
                                    }
                                )
                            }

                            items(studentLogs, key = { "log_${it.id}" }) { log ->
                                LogHistoryCard(
                                    log = log,
                                    viewModel = viewModel
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AssignmentCardItem(
    assignment: TeacherAssignment,
    isSelected: Boolean,
    onSubmitForReview: () -> Unit,
    onDirectSubmit: () -> Unit
) {
    val canSubmit = assignment.status == AssignmentStatus.ASSIGNED || assignment.status == AssignmentStatus.IN_PROGRESS || assignment.status == AssignmentStatus.REVISION_REQUESTED

    val badgeColor = when (assignment.status) {
        AssignmentStatus.ASSIGNED, AssignmentStatus.PRACTICE_IN_PROGRESS -> Color(0xFF1976D2)
        AssignmentStatus.IN_PROGRESS -> GoldAccent
        AssignmentStatus.SUBMITTED, AssignmentStatus.UNDER_REVIEW -> Color(0xFFE65100)
        AssignmentStatus.APPROVED, AssignmentStatus.TEACHER_VERIFIED -> EmeraldPrimary
        AssignmentStatus.REVISION_REQUESTED -> Color(0xFFD32F2F)
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, if (isSelected) GoldAccent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = badgeColor.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = assignment.status.displayName,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                Text(
                    text = "Surah ${assignment.surahName} (${assignment.surahNumber}:${assignment.startAyah}-${assignment.endAyah})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (assignment.notes.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Ustadh Notes: ${assignment.notes}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
            }

            if (assignment.status == AssignmentStatus.REVISION_REQUESTED && assignment.teacherReviewNotes.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Revision Feedback: \"${assignment.teacherReviewNotes}\"",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (canSubmit) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = onDirectSubmit,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Default.Send, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("I have memorized this portion — Submit for review", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                Text(
                    text = if (assignment.status == AssignmentStatus.APPROVED) "Verified Memorization ✓" else "Submitted & Awaiting Teacher Review",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (assignment.status == AssignmentStatus.APPROVED) EmeraldPrimary else MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun AssignmentStatusCard(
    assignment: TeacherAssignment,
    onResubmit: () -> Unit
) {
    val badgeColor = when (assignment.status) {
        AssignmentStatus.ASSIGNED, AssignmentStatus.PRACTICE_IN_PROGRESS -> Color(0xFF1976D2)
        AssignmentStatus.IN_PROGRESS -> GoldAccent
        AssignmentStatus.SUBMITTED, AssignmentStatus.UNDER_REVIEW -> Color(0xFFE65100)
        AssignmentStatus.APPROVED, AssignmentStatus.TEACHER_VERIFIED -> EmeraldPrimary
        AssignmentStatus.REVISION_REQUESTED -> Color(0xFFD32F2F)
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.35f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = badgeColor.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, badgeColor)
                ) {
                    Text(
                        text = assignment.status.displayName,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Text(
                    text = "Surah ${assignment.surahName} (${assignment.surahNumber}:${assignment.startAyah}-${assignment.endAyah})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Log Type: ${assignment.logType.displayName} • ${assignment.totalAyahsCount} Ayahs",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
            )

            if (assignment.status == AssignmentStatus.REVISION_REQUESTED) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Teacher Feedback: \"${assignment.teacherReviewNotes.ifBlank { "Please revise and resubmit." }}\"",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                if (assignment.attemptsHistory.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Previous Attempts History Preserved (${assignment.attemptsHistory.size} previous attempts)",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = onResubmit,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Resubmit Portion for Review", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun TargetChip(
    title: String,
    subtitleAr: String,
    target: String,
    badgeColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = badgeColor.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = badgeColor
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = subtitleAr,
                    fontSize = 10.sp,
                    color = badgeColor.copy(alpha = 0.8f),
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = target.ifBlank { "Not Set" },
                style = MaterialTheme.typography.bodySmall,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
            )
        }
    }
}

@Composable
fun LogHistoryCard(
    log: HifzLog,
    viewModel: StudentViewModel
) {
    val currentPlayingUri by viewModel.currentPlayingUri.collectAsState()
    val playbackState by viewModel.playbackState.collectAsState()

    val logBadgeColor = when (log.logType) {
        LogType.SABAQ -> SabaqColor
        LogType.SABQI -> SabqiColor
        LogType.MANZIL -> ManzilColor
    }

    val statusColor = when (log.status) {
        LogStatus.PASSED -> EmeraldPrimary
        LogStatus.PENDING_REVIEW -> GoldAccent
        else -> MaterialTheme.colorScheme.error
    }

    val dateFormat = remember { SimpleDateFormat("MMM dd, yyyy • hh:mm a", Locale.US) }

    Card(
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = logBadgeColor.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, logBadgeColor.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = log.logType.displayName,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = logBadgeColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = statusColor.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = when (log.status) {
                            LogStatus.PASSED -> "Approved ✓"
                            LogStatus.PENDING_REVIEW -> "Pending"
                            else -> "Needs Revision"
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Surah ${log.surahName} (${log.surahNumber}:${log.startAyah}-${log.endAyah}) • Juz ${log.juzNumber}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = dateFormat.format(Date(log.date)),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )

            if (log.notes.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Note: ${log.notes}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                )
            }

            if (!log.audioRecordingPath.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                val isPlayingThis = currentPlayingUri == log.audioRecordingPath && playbackState == PlaybackState.PLAYING

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                if (isPlayingThis) viewModel.pausePlayback()
                                else viewModel.playAudio(log.audioRecordingPath)
                            },
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(logBadgeColor)
                        ) {
                            Icon(
                                imageVector = if (isPlayingThis) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = "Play Recording",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Text(
                            text = if (isPlayingThis) "Playing Recitation..." else "Play Recorded Recitation",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            log.teacherReview?.let { review ->
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Teacher Review • ${review.teacherName}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )

                            Row {
                                repeat(review.rating) {
                                    Icon(
                                        imageVector = Icons.Default.Star,
                                        contentDescription = null,
                                        tint = GoldAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "\"${review.feedback}\"",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }
    }
}
