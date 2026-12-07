package com.example.myapplication.ui.teacher

import android.widget.Toast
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PeopleOutline
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.data.model.Portion
import com.example.myapplication.data.model.Surah
import com.example.myapplication.data.model.User
import com.example.myapplication.ui.components.AyahRangeInput
import com.example.myapplication.ui.components.HifziEmptyStateCard
import com.example.myapplication.ui.theme.EmeraldPrimary
import com.example.myapplication.ui.theme.GoldAccent
import com.example.myapplication.ui.theme.ManzilColor
import com.example.myapplication.ui.theme.SabaqColor
import com.example.myapplication.ui.theme.SabqiColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RevisionSchedulingScreen(
    viewModel: TeacherViewModel
) {
    val context = LocalContext.current

    val assignedStudents by viewModel.assignedStudents.collectAsState()
    val selectedStudent by viewModel.selectedStudent.collectAsState()
    val currentSchedule by viewModel.currentSchedule.collectAsState()

    val surahs by viewModel.surahs.collectAsState()

    val sabaqSurah by viewModel.sabaqSurah.collectAsState()
    val sabaqStart by viewModel.sabaqStart.collectAsState()
    val sabaqEnd by viewModel.sabaqEnd.collectAsState()

    val sabqiSurah by viewModel.sabqiSurah.collectAsState()
    val sabqiStart by viewModel.sabqiStart.collectAsState()
    val sabqiEnd by viewModel.sabqiEnd.collectAsState()

    val manzilSurah by viewModel.manzilSurah.collectAsState()
    val manzilStart by viewModel.manzilStart.collectAsState()
    val manzilEnd by viewModel.manzilEnd.collectAsState()

    val scheduleNotes by viewModel.scheduleNotes.collectAsState()

    var isSabaqValid by remember { mutableStateOf(true) }
    var isSabqiValid by remember { mutableStateOf(true) }
    var isManzilValid by remember { mutableStateOf(true) }
    var alsoCreateSabaqAssignment by remember { mutableStateOf(true) }
    var saveFeedback by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    Scaffold(
        contentWindowInsets = WindowInsets(0.dp)
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(paddingValues)
                .imePadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // HEADER BANNER (Modern Islamic Minimalist)
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            border = BorderStroke(1.5.dp, GoldAccent),
                            modifier = Modifier.size(46.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.EventNote,
                                    contentDescription = null,
                                    tint = GoldAccent,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = "Revision & Hifz Schedule",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "جدولة الحفظ والمراجعة (السبق، السبقي، والمنزل)",
                                style = MaterialTheme.typography.bodySmall,
                                color = GoldAccent,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Assign tailored daily recitation targets for each student",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                            )
                        }
                    }
                }
            }

            // STEP 1: SELECT STUDENT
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
                                text = "1. Select Student",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "اختيار الطالب",
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldAccent
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        var studentDropdownExpanded by remember { mutableStateOf(false) }

                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { studentDropdownExpanded = true },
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
                                                Icon(
                                                    imageVector = Icons.Default.Person,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = selectedStudent?.name ?: "Select Student...",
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
                                expanded = studentDropdownExpanded,
                                onDismissRequest = { studentDropdownExpanded = false },
                                modifier = Modifier.heightIn(max = 260.dp)
                            ) {
                                assignedStudents.forEach { student ->
                                    DropdownMenuItem(
                                        text = { Text("${student.name} (${student.studentProfile?.assignedGroup ?: "Halaqah"})", fontWeight = FontWeight.Medium) },
                                        onClick = {
                                            viewModel.selectStudentForSchedule(student)
                                            studentDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        // Display Current Student Profile Target Snapshot
                        val currentStudentForTarget = selectedStudent
                        val prof = currentStudentForTarget?.studentProfile
                        if (prof != null) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.25f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "Current Student Profile Targets:",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "• Sabaq: ${prof.dailySabaqTarget}   |   Sabqi: ${prof.dailySabqiTarget}   |   Manzil: ${prof.dailyManzilTarget}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (assignedStudents.isEmpty()) {
                item {
                    HifziEmptyStateCard(
                        icon = Icons.Default.PeopleOutline,
                        title = "No Assigned Students Yet",
                        arabicTitle = "لا يوجد طلاب معينون لك حالياً",
                        message = "Once the Teacher Manager assigns students to you, select a student here to configure their daily Sabaq, Sabqi, and Manzil limits."
                    )
                }
            } else {
            // STEP 2: SABAQ TARGET (NEW LESSON)
            item {
                PortionTargetCard(
                    title = "2. Sabaq Target (New Lesson)",
                    subtitleAr = "سَبَق - الحفظ الجديد",
                    badgeColor = SabaqColor,
                    surahs = surahs,
                    selectedSurah = sabaqSurah,
                    startAyah = sabaqStart,
                    endAyah = sabaqEnd,
                    onTargetChanged = { surah, start, end ->
                        viewModel.setSabaqTarget(surah, start, end)
                    },
                    onValidationChanged = { valid -> isSabaqValid = valid }
                )
            }

            // STEP 3: SABQI TARGET (RECENT REVISION)
            item {
                PortionTargetCard(
                    title = "3. Sabqi Target (Recent Revision)",
                    subtitleAr = "سَبْقِي - المراجعة القريبة",
                    badgeColor = SabqiColor,
                    surahs = surahs,
                    selectedSurah = sabqiSurah,
                    startAyah = sabqiStart,
                    endAyah = sabqiEnd,
                    onTargetChanged = { surah, start, end ->
                        viewModel.setSabqiTarget(surah, start, end)
                    },
                    onValidationChanged = { valid -> isSabqiValid = valid }
                )
            }

            // STEP 4: MANZIL TARGET (OLD REVISION)
            item {
                PortionTargetCard(
                    title = "4. Manzil Target (Old Revision)",
                    subtitleAr = "مَنْزِل - المراجعة البعيدة",
                    badgeColor = ManzilColor,
                    surahs = surahs,
                    selectedSurah = manzilSurah,
                    startAyah = manzilStart,
                    endAyah = manzilEnd,
                    onTargetChanged = { surah, start, end ->
                        viewModel.setManzilTarget(surah, start, end)
                    },
                    onValidationChanged = { valid -> isManzilValid = valid }
                )
            }

            // STEP 5: NOTES & SAVE SCHEDULE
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
                                text = "5. Schedule Instructions & Notes",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "توجيهات المعلم",
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldAccent
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = scheduleNotes,
                            onValueChange = { viewModel.setScheduleNotes(it) },
                            placeholder = { Text("Instructions for student (e.g., Focus on fluency, Makharij, and Madd)...") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = GoldAccent,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                            )
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Checkbox(
                                checked = alsoCreateSabaqAssignment,
                                onCheckedChange = { alsoCreateSabaqAssignment = it }
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Also push a Sabaq Homework Card & notify student immediately",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        saveFeedback?.let { (isOk, msg) ->
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isOk) SabqiColor.copy(alpha = 0.12f)
                                else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isOk) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                                        contentDescription = null,
                                        tint = if (isOk) SabqiColor else MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = msg,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isOk) SabqiColor else MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            enabled = selectedStudent != null && isSabaqValid && isSabqiValid && isManzilValid,
                            onClick = {
                                val res = viewModel.saveRevisionScheduleResult(
                                    alsoCreateSabaqAssignment = alsoCreateSabaqAssignment
                                )
                                res.fold(
                                    onSuccess = {
                                        val msg = "Lesson limits assigned to ${selectedStudent?.name}!"
                                        saveFeedback = true to msg
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    },
                                    onFailure = { err ->
                                        val msg = err.message ?: "Failed to save lesson limits."
                                        saveFeedback = false to msg
                                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                    }
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Assign & Save Revision Schedule", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White)
                        }
                    }
                }
            }
            }
        }
    }
}

@Composable
fun PortionTargetCard(
    title: String,
    subtitleAr: String,
    badgeColor: Color,
    surahs: List<Surah>,
    selectedSurah: Surah,
    startAyah: Int,
    endAyah: Int,
    onTargetChanged: (Surah, Int, Int) -> Unit,
    onValidationChanged: (Boolean) -> Unit = {}
) {
    var surahDropdownExpanded by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.35f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = subtitleAr,
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeColor,
                        fontWeight = FontWeight.Bold
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = badgeColor.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = selectedSurah.nameEnglish,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Surah Dropdown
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
                        Text(
                            text = "${selectedSurah.number}. ${selectedSurah.nameEnglish} (${selectedSurah.nameArabic})",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Select", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                DropdownMenu(
                    expanded = surahDropdownExpanded,
                    onDismissRequest = { surahDropdownExpanded = false },
                    modifier = Modifier.heightIn(max = 260.dp)
                ) {
                    surahs.forEach { s ->
                        DropdownMenuItem(
                            text = {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${s.number}. ${s.nameEnglish}", fontWeight = FontWeight.Medium)
                                    Text(s.nameArabic, fontWeight = FontWeight.Bold, color = GoldAccent)
                                }
                            },
                            onClick = {
                                onTargetChanged(s, 1, s.totalAyahs.coerceAtMost(10))
                                surahDropdownExpanded = false
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            AyahRangeInput(
                surah = selectedSurah,
                startAyah = startAyah,
                endAyah = endAyah,
                accentColor = badgeColor,
                onValidRangeChanged = { s, e ->
                    onTargetChanged(selectedSurah, s, e)
                },
                onValidationChanged = { valid, _ ->
                    onValidationChanged(valid)
                }
            )

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = badgeColor.copy(alpha = 0.08f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "۝", fontSize = 14.sp, color = badgeColor)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${endAyah - startAyah + 1} Ayahs assigned (${selectedSurah.nameEnglish} $startAyah - $endAyah)",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = badgeColor
                    )
                }
            }
        }
    }
}
