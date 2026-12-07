package com.example.myapplication.ui.student

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LockPerson
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.myapplication.data.model.PrivateGoalType
import com.example.myapplication.data.model.PrivateStudentTask
import com.example.myapplication.data.model.Surah
import com.example.myapplication.data.source.QuranCanonicalData
import com.example.myapplication.data.source.QuranRangeValidator
import com.example.myapplication.ui.components.AyahRangeInput
import com.example.myapplication.ui.components.HifziEmptyStateCard
import com.example.myapplication.ui.components.HifziSectionHeroBanner
import com.example.myapplication.ui.theme.GoldAccent
import com.example.myapplication.ui.theme.SabaqColor
import com.example.myapplication.ui.theme.SabqiColor
import com.example.myapplication.ui.theme.TextSecondaryLight
import kotlinx.coroutines.launch

/**
 * Independent Private Student Goals & Self-Study Workspace.
 * Stored strictly under /student_private_tasks/{studentId}/tasks and completely
 * isolated from teachers, managers, official assignments, and verified progress.
 */
@Composable
fun PrivateTasksScreen(
    viewModel: StudentViewModel,
    onReadSurah: (surahNumber: Int, startAyah: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val tasks by viewModel.privateTasks.collectAsState()
    var filterMode by remember { mutableStateOf("ACTIVE") }
    var showCreateDialog by remember { mutableStateOf(false) }

    val filteredTasks = remember(tasks, filterMode) {
        when (filterMode) {
            "ACTIVE" -> tasks.filter { !it.isCompleted }
            "COMPLETED" -> tasks.filter { it.isCompleted }
            else -> tasks
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0.dp),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Private Goal")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                HifziSectionHeroBanner(
                    title = "My Private Goals",
                    arabicSubtitle = "أهدافي الخاصة والورد الشخصي",
                    description = "Organize your own extra memorization, self-review, or daily Tilawah privately.",
                    icon = Icons.Default.SelfImprovement
                )
            }

            // Explicit Student-Only Privacy Notice
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.07f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LockPerson,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = "Strictly Private to Your Account",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Not visible to Teachers or Managers, and separate from official Hifz assignments and verified progress.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondaryLight
                            )
                        }
                    }
                }
            }

            // Filter Chips
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = filterMode == "ACTIVE",
                        onClick = { filterMode = "ACTIVE" },
                        label = { Text("Active (${tasks.count { !it.isCompleted }})") }
                    )
                    FilterChip(
                        selected = filterMode == "COMPLETED",
                        onClick = { filterMode = "COMPLETED" },
                        label = { Text("Done (${tasks.count { it.isCompleted }})") }
                    )
                    FilterChip(
                        selected = filterMode == "ALL",
                        onClick = { filterMode = "ALL" },
                        label = { Text("All (${tasks.size})") }
                    )
                }
            }

            if (filteredTasks.isEmpty()) {
                item {
                    HifziEmptyStateCard(
                        icon = Icons.Default.SelfImprovement,
                        title = "No Private Goals Here",
                        arabicTitle = "لا توجد أهداف شخصية حالياً",
                        message = "Create a private memorization or reading goal to track your extra sessions independently.",
                        actionButton = {
                            Button(
                                onClick = { showCreateDialog = true },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Create Private Goal")
                            }
                        }
                    )
                }
            } else {
                items(filteredTasks, key = { it.id }) { task ->
                    PrivateTaskCard(
                        task = task,
                        onIncrementSession = { viewModel.incrementPrivateTaskSession(task) },
                        onToggleCompleted = { viewModel.togglePrivateTaskCompleted(task) },
                        onDelete = { viewModel.deletePrivateTask(task.id) },
                        onRead = { onReadSurah(task.surahNumber, task.startAyah) }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }

    if (showCreateDialog) {
        CreatePrivateTaskDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { title, goalType, surah, start, end, sessions, notes ->
                viewModel.createPrivateTask(
                    title = title,
                    goalType = goalType,
                    surah = surah,
                    startAyah = start,
                    endAyah = end,
                    targetSessions = sessions,
                    personalNotes = notes
                )
            }
        )
    }
}

@Composable
private fun PrivateTaskCard(
    task: PrivateStudentTask,
    onIncrementSession: () -> Unit,
    onToggleCompleted: () -> Unit,
    onDelete: () -> Unit,
    onRead: () -> Unit
) {
    val progress = (task.completedSessions.toFloat() / task.targetSessions.coerceAtLeast(1).toFloat())
        .coerceIn(0f, 1f)

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.dp,
            if (task.isCompleted) SabqiColor.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(onClick = onToggleCompleted) {
                        Icon(
                            imageVector = if (task.isCompleted) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                            contentDescription = "Toggle Completed",
                            tint = if (task.isCompleted) SabqiColor else TextSecondaryLight
                        )
                    }
                    Column {
                        Text(
                            text = task.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                        )
                        Text(
                            text = "${task.goalType.displayName} • ${task.surahName} (${task.startAyah}–${task.endAyah})",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondaryLight
                        )
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Delete Goal",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            if (task.personalNotes.isNotBlank()) {
                Text(
                    text = task.personalNotes,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondaryLight
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Practice Progress",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondaryLight
                    )
                    Text(
                        text = "${task.completedSessions} / ${task.targetSessions} sessions",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = if (task.isCompleted) SabqiColor else SabaqColor
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onRead,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Open Quran")
                }
                Button(
                    onClick = onIncrementSession,
                    enabled = !task.isCompleted,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1.2f)
                ) {
                    Text("+1 Practice Session")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreatePrivateTaskDialog(
    onDismiss: () -> Unit,
    onCreate: suspend (
        title: String,
        goalType: PrivateGoalType,
        surah: Surah,
        start: Int,
        end: Int,
        sessions: Int,
        notes: String
    ) -> Result<PrivateStudentTask>
) {
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf("") }
    var goalType by remember { mutableStateOf(PrivateGoalType.MEMORIZATION) }
    var selectedSurah by remember { mutableStateOf(QuranCanonicalData.allSurahs.first { it.number == 67 }) }
    var startAyah by remember { mutableIntStateOf(1) }
    var endAyah by remember { mutableIntStateOf(10) }
    var isRangeValid by remember { mutableStateOf(true) }
    var rangeError by remember { mutableStateOf<String?>(null) }
    var targetSessionsText by remember { mutableStateOf("5") }
    var notes by remember { mutableStateOf("") }
    var surahDropdownExpanded by remember { mutableStateOf(false) }
    var submitError by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("New Private Goal", fontWeight = FontWeight.Bold)
                Text(
                    "هدف شخصي خاص",
                    style = MaterialTheme.typography.labelSmall,
                    color = GoldAccent
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Goal Title") },
                    placeholder = { Text("e.g. Review Surah Al-Mulk before sleep") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PrivateGoalType.entries.forEach { type ->
                        FilterChip(
                            selected = goalType == type,
                            onClick = { goalType = type },
                            label = { Text(type.arabicLabel) }
                        )
                    }
                }

                ExposedDropdownMenuBox(
                    expanded = surahDropdownExpanded,
                    onExpandedChange = { surahDropdownExpanded = !surahDropdownExpanded }
                ) {
                    OutlinedTextField(
                        value = "${selectedSurah.number}. ${selectedSurah.nameEnglish} (${selectedSurah.totalAyahs} Ayahs)",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Surah") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = surahDropdownExpanded)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = surahDropdownExpanded,
                        onDismissRequest = { surahDropdownExpanded = false }
                    ) {
                        QuranCanonicalData.allSurahs.forEach { surah ->
                            DropdownMenuItem(
                                text = { Text("${surah.number}. ${surah.nameEnglish} (${surah.nameArabic})") },
                                onClick = {
                                    selectedSurah = surah
                                    val (s, e) = QuranRangeValidator.revalidateForNewSurah(
                                        surah, startAyah.toString(), endAyah.toString()
                                    )
                                    startAyah = s
                                    endAyah = e
                                    surahDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                AyahRangeInput(
                    surah = selectedSurah,
                    startAyah = startAyah,
                    endAyah = endAyah,
                    accentColor = SabaqColor,
                    onValidRangeChanged = { s, e ->
                        startAyah = s
                        endAyah = e
                    },
                    onValidationChanged = { valid, err ->
                        isRangeValid = valid
                        rangeError = err
                    }
                )

                OutlinedTextField(
                    value = targetSessionsText,
                    onValueChange = { raw ->
                        if (raw.all { it.isDigit() } && raw.length <= 3) {
                            targetSessionsText = raw
                        }
                    },
                    label = { Text("Target Practice Sessions") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Personal Reminder (Optional)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                if (!submitError.isNullOrBlank()) {
                    Text(
                        text = submitError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSaving,
                onClick = {
                    val sessions = targetSessionsText.toIntOrNull()
                    if (title.isBlank()) {
                        submitError = "Please enter a goal title."
                        return@Button
                    }
                    if (!isRangeValid) {
                        submitError = rangeError ?: "Please enter a valid Ayah range."
                        return@Button
                    }
                    if (sessions == null || sessions < 1) {
                        submitError = "Target sessions must be at least 1."
                        return@Button
                    }
                    isSaving = true
                    submitError = null
                    scope.launch {
                        val res = onCreate(title, goalType, selectedSurah, startAyah, endAyah, sessions, notes)
                        isSaving = false
                        if (res.isSuccess) {
                            onDismiss()
                        } else {
                            submitError = res.exceptionOrNull()?.message ?: "Could not save goal."
                        }
                    }
                }
            ) {
                Text(if (isSaving) "Saving..." else "Save Private Goal")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

