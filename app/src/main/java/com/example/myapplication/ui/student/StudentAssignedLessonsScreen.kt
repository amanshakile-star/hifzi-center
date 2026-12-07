package com.example.myapplication.ui.student

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.myapplication.data.model.LogType
import com.example.myapplication.data.model.Portion
import com.example.myapplication.data.model.TeacherAssignment
import com.example.myapplication.data.source.QuranCanonicalData
import com.example.myapplication.ui.components.HifziAvatar
import com.example.myapplication.ui.components.HifziEmptyStateCard
import com.example.myapplication.ui.components.HifziSectionHeroBanner
import com.example.myapplication.ui.theme.GoldAccent
import com.example.myapplication.ui.theme.ManzilColor
import com.example.myapplication.ui.theme.SabaqColor
import com.example.myapplication.ui.theme.SabqiColor
import com.example.myapplication.ui.theme.TextSecondaryLight
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Dedicated READ-ONLY screen displaying teacher-controlled Sabaq, Sabqi, Manzil limits
 * and formal Teacher Assignments synced live from Firestore.
 */
@Composable
fun StudentAssignedLessonsScreen(
    viewModel: StudentViewModel,
    onPracticePortion: (surahNumber: Int, startAyah: Int, endAyah: Int, logType: LogType) -> Unit,
    onMemorizeHideReveal: (surahNumber: Int, startAyah: Int, endAyah: Int, lessonTitle: String) -> Unit = { _, _, _, _ -> },
    onReadSurah: (surahNumber: Int, startAyah: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val student by viewModel.student.collectAsState()
    val assignedTeacher by viewModel.assignedTeacher.collectAsState()
    val revisionSchedule by viewModel.studentRevisionSchedule.collectAsState()
    val assignments by viewModel.studentAssignments.collectAsState()

    val dateFormatter = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            HifziSectionHeroBanner(
                title = "My Assigned Lessons",
                arabicSubtitle = "دروسي المقررة من المعلم",
                description = "Your daily Sabaq, Sabqi, and Manzil limits are managed live by your assigned teacher.",
                icon = Icons.AutoMirrored.Filled.Assignment
            )
        }

        // Strict Read-Only Notice + Assigned Teacher Card
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            if (assignedTeacher != null) {
                                HifziAvatar(user = assignedTeacher!!, size = 44.dp)
                                Column {
                                    Text(
                                        text = assignedTeacher!!.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Assigned Quran Teacher • ${student.studentProfile?.assignedGroup ?: "Halaqah"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondaryLight
                                    )
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(GoldAccent.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.School, null, tint = GoldAccent)
                                }
                                Column {
                                    Text(
                                        text = "Teacher Assignment Pending",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "An active teacher will be assigned by your manager.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondaryLight
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.09f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Read-Only",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Text(
                        text = "Official lesson targets can only be modified by your Teacher or Teacher Manager. Use 'My Private Goals' if you want personal practice goals.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondaryLight
                    )
                }
            }
        }

        // Daily Teacher Lesson Limits (Live RevisionSchedule or fallback StudentProfile text)
        item {
            Text(
                text = "Daily Lesson Targets • خطة الحفظ والمراجعة",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        val schedule = revisionSchedule
        if (schedule != null) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Updated ${dateFormatter.format(Date(schedule.scheduleDate))}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondaryLight
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.Verified, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(13.dp))
                                Text(
                                    text = schedule.assignmentStatus,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    AssignedPortionCard(
                        title = "Sabaq (New Memorization)",
                        arabicTitle = "السبق • الحفظ الجديد",
                        portion = schedule.sabaqTarget,
                        accentColor = SabaqColor,
                        onPracticeMemory = {
                            onMemorizeHideReveal(
                                schedule.sabaqTarget.surahNumber,
                                schedule.sabaqTarget.startAyah,
                                schedule.sabaqTarget.endAyah,
                                "Sabaq Practice"
                            )
                        },
                        onPractice = {
                            onPracticePortion(
                                schedule.sabaqTarget.surahNumber,
                                schedule.sabaqTarget.startAyah,
                                schedule.sabaqTarget.endAyah,
                                LogType.SABAQ
                            )
                        },
                        onRead = {
                            onReadSurah(schedule.sabaqTarget.surahNumber, schedule.sabaqTarget.startAyah)
                        }
                    )

                    AssignedPortionCard(
                        title = "Sabqi (Recent Revision)",
                        arabicTitle = "السبقي • المراجعة القريبة",
                        portion = schedule.sabqiTarget,
                        accentColor = SabqiColor,
                        onPracticeMemory = {
                            onMemorizeHideReveal(
                                schedule.sabqiTarget.surahNumber,
                                schedule.sabqiTarget.startAyah,
                                schedule.sabqiTarget.endAyah,
                                "Sabqi Practice"
                            )
                        },
                        onPractice = {
                            onPracticePortion(
                                schedule.sabqiTarget.surahNumber,
                                schedule.sabqiTarget.startAyah,
                                schedule.sabqiTarget.endAyah,
                                LogType.SABQI
                            )
                        },
                        onRead = {
                            onReadSurah(schedule.sabqiTarget.surahNumber, schedule.sabqiTarget.startAyah)
                        }
                    )

                    AssignedPortionCard(
                        title = "Manzil (Old Revision)",
                        arabicTitle = "المنزل • المراجعة الكبرى",
                        portion = schedule.manzilTarget,
                        accentColor = ManzilColor,
                        onPracticeMemory = {
                            onMemorizeHideReveal(
                                schedule.manzilTarget.surahNumber,
                                schedule.manzilTarget.startAyah,
                                schedule.manzilTarget.endAyah,
                                "Manzil Practice"
                            )
                        },
                        onPractice = {
                            onPracticePortion(
                                schedule.manzilTarget.surahNumber,
                                schedule.manzilTarget.startAyah,
                                schedule.manzilTarget.endAyah,
                                LogType.MANZIL
                            )
                        },
                        onRead = {
                            onReadSurah(schedule.manzilTarget.surahNumber, schedule.manzilTarget.startAyah)
                        }
                    )

                    if (schedule.notes.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = GoldAccent.copy(alpha = 0.09f),
                            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "Teacher Instructions • توجيهات المعلم",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = schedule.notes,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
            }
        } else {
            val sp = student.studentProfile
            val hasTextTargets = sp != null && (sp.dailySabaqTarget.isNotBlank() || sp.dailySabqiTarget.isNotBlank() || sp.dailyManzilTarget.isNotBlank())
            item {
                if (hasTextTargets && sp != null) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Current Profile Targets", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            if (sp.dailySabaqTarget.isNotBlank()) Text("Sabaq: ${sp.dailySabaqTarget}", style = MaterialTheme.typography.bodyMedium)
                            if (sp.dailySabqiTarget.isNotBlank()) Text("Sabqi: ${sp.dailySabqiTarget}", style = MaterialTheme.typography.bodyMedium)
                            if (sp.dailyManzilTarget.isNotBlank()) Text("Manzil: ${sp.dailyManzilTarget}", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                } else {
                    HifziEmptyStateCard(
                        icon = Icons.AutoMirrored.Filled.Assignment,
                        title = "No Lesson Limits Assigned Yet",
                        arabicTitle = "لم يتم تحديد خطة حفظ بعد",
                        message = "Once your teacher assigns your Sabaq, Sabqi, and Manzil limits, they will appear here live."
                    )
                }
            }
        }

        // Formal Teacher Assignments
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Formal Assignments (${assignments.size}) • الواجبات",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        if (assignments.isEmpty()) {
            item {
                HifziEmptyStateCard(
                    icon = Icons.Default.School,
                    title = "No Extra Teacher Assignments",
                    arabicTitle = "لا توجد واجبات إضافية",
                    message = "Your teacher has not created separate homework cards beyond your daily lesson plan."
                )
            }
        } else {
            items(assignments, key = { it.id }) { assignment ->
                FormalAssignmentCard(
                    assignment = assignment,
                    dateFormatter = dateFormatter,
                    onPracticeMemory = {
                        onMemorizeHideReveal(
                            assignment.surahNumber,
                            assignment.startAyah,
                            assignment.endAyah,
                            "${assignment.logType.displayName} Practice"
                        )
                    },
                    onPractice = {
                        onPracticePortion(
                            assignment.surahNumber,
                            assignment.startAyah,
                            assignment.endAyah,
                            assignment.logType
                        )
                    },
                    onRead = {
                        onReadSurah(assignment.surahNumber, assignment.startAyah)
                    }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

@Composable
private fun AssignedPortionCard(
    title: String,
    arabicTitle: String,
    portion: Portion,
    accentColor: Color,
    onPracticeMemory: () -> Unit,
    onPractice: () -> Unit,
    onRead: () -> Unit
) {
    val surah = remember(portion.surahNumber) {
        QuranCanonicalData.allSurahs.find { it.number == portion.surahNumber }
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = accentColor
                    )
                    Text(
                        text = arabicTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondaryLight
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = accentColor.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = "Juz ${portion.juzNumber}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "${portion.surahNumber}. ${portion.surahName}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Ayah ${portion.startAyah} to Ayah ${portion.endAyah}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondaryLight
                    )
                }
                if (surah != null) {
                    Text(
                        text = surah.nameArabic,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = accentColor
                    )
                }
            }

            OutlinedButton(
                onClick = onPracticeMemory,
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.65f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Psychology, null, tint = accentColor, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Practice From Memory (Hide & Reveal)", color = accentColor, fontWeight = FontWeight.Bold)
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
                    Icon(Icons.AutoMirrored.Filled.MenuBook, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Read Surah")
                }
                Button(
                    onClick = onPractice,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                    modifier = Modifier.weight(1.25f)
                ) {
                    Icon(Icons.Default.Mic, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Submit Recitation")
                }
            }
        }
    }
}

@Composable
private fun FormalAssignmentCard(
    assignment: TeacherAssignment,
    dateFormatter: SimpleDateFormat,
    onPracticeMemory: () -> Unit,
    onPractice: () -> Unit,
    onRead: () -> Unit
) {
    val accent = when (assignment.logType) {
        LogType.SABAQ -> SabaqColor
        LogType.SABQI -> SabqiColor
        LogType.MANZIL -> ManzilColor
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = accent.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = assignment.logType.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = dateFormatter.format(Date(assignment.createdTimestamp)),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondaryLight
                )
            }

            Text(
                text = "${assignment.surahName} • Ayahs ${assignment.startAyah}–${assignment.endAyah}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            if (assignment.notes.isNotBlank()) {
                Text(
                    text = assignment.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondaryLight
                )
            }

            OutlinedButton(
                onClick = onPracticeMemory,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Psychology, null, tint = accent, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Practice From Memory (Hide & Reveal)", color = accent, fontWeight = FontWeight.Bold)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onRead,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Read")
                }
                Button(
                    onClick = onPractice,
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1.2f)
                ) {
                    Text("Recite & Submit")
                }
            }
        }
    }
}

