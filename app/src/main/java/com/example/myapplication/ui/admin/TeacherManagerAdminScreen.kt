package com.example.myapplication.ui.admin

import android.widget.Toast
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AssignmentInd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SupervisorAccount
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.data.model.LoginHistoryRecord
import com.example.myapplication.data.model.MistakeCategory
import com.example.myapplication.data.model.User
import com.example.myapplication.data.model.UserRole
import com.example.myapplication.ui.theme.EmeraldPrimary
import com.example.myapplication.ui.theme.GoldAccent
import com.example.myapplication.ui.theme.GoldLight
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeacherManagerAdminScreen(
    viewModel: AdminViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var showAddStudentDialog by remember { mutableStateOf(false) }

    val allUsers by viewModel.allUsers.collectAsState()
    val activeTeachers by viewModel.activeTeachers.collectAsState()
    val teachers by viewModel.teachers.collectAsState()
    val students by viewModel.students.collectAsState()
    val pendingStudents by viewModel.pendingStudents.collectAsState()
    val activeStudents by viewModel.activeStudents.collectAsState()
    val unassignedStudents by viewModel.unassignedStudents.collectAsState()
    val loginHistory by viewModel.loginHistory.collectAsState()
    val activitySummary by viewModel.activitySummary.collectAsState()
    val teacherSummaries by viewModel.teacherSummaries.collectAsState()

    // Trigger fresh load on entry
    LaunchedEffect(Unit) {
        viewModel.refresh()
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0.dp)
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .imePadding()
                .background(MaterialTheme.colorScheme.background)
        ) {
            // BANNER HEADER (Modern Islamic Minimalist)
            Surface(
                tonalElevation = 2.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Teacher Manager & Admin",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "بوابة الإدارة والإشراف الأكاديمي",
                                style = MaterialTheme.typography.labelMedium,
                                color = GoldAccent,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Approvals, student admissions, halaqah assignments & teachers",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Quick Add Student Action Button
                            Button(
                                onClick = { showAddStudentDialog = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EmeraldPrimary,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PersonAdd,
                                    contentDescription = "Add Student",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add Student", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // 5 CLEAN TABS: (1) Overview, (2) Approvals, (3) Students, (4) Teachers, (5) Assignments
                    ScrollableTabRow(
                        selectedTabIndex = selectedTabIndex,
                        containerColor = Color.Transparent,
                        contentColor = MaterialTheme.colorScheme.primary,
                        edgePadding = 0.dp,
                        divider = {}
                    ) {
                        // TAB 0: OVERVIEW
                        Tab(
                            selected = selectedTabIndex == 0,
                            onClick = { selectedTabIndex = 0 },
                            text = {
                                Text(
                                    "Overview",
                                    fontSize = 12.sp,
                                    fontWeight = if (selectedTabIndex == 0) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            icon = { Icon(Icons.Default.Analytics, contentDescription = null, modifier = Modifier.size(18.dp)) }
                        )

                        // TAB 1: APPROVALS
                        Tab(
                            selected = selectedTabIndex == 1,
                            onClick = { selectedTabIndex = 1 },
                            text = {
                                if (pendingStudents.isNotEmpty()) {
                                    BadgedBox(
                                        badge = {
                                            Badge(
                                                containerColor = GoldAccent,
                                                contentColor = Color.White
                                            ) {
                                                Text("${pendingStudents.size}")
                                            }
                                        }
                                    ) {
                                        Text(
                                            "Approvals",
                                            fontSize = 12.sp,
                                            fontWeight = if (selectedTabIndex == 1) FontWeight.Bold else FontWeight.Medium
                                        )
                                    }
                                } else {
                                    Text(
                                        "Approvals",
                                        fontSize = 12.sp,
                                        fontWeight = if (selectedTabIndex == 1) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            },
                            icon = { Icon(Icons.Default.HourglassTop, contentDescription = null, modifier = Modifier.size(18.dp)) }
                        )

                        // TAB 2: STUDENTS
                        Tab(
                            selected = selectedTabIndex == 2,
                            onClick = { selectedTabIndex = 2 },
                            text = {
                                Text(
                                    "Students (${students.size})",
                                    fontSize = 12.sp,
                                    fontWeight = if (selectedTabIndex == 2) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            icon = { Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(18.dp)) }
                        )

                        // TAB 3: TEACHERS
                        Tab(
                            selected = selectedTabIndex == 3,
                            onClick = { selectedTabIndex = 3 },
                            text = {
                                Text(
                                    "Teachers (${activeTeachers.size})",
                                    fontSize = 12.sp,
                                    fontWeight = if (selectedTabIndex == 3) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            icon = { Icon(Icons.Default.School, contentDescription = null, modifier = Modifier.size(18.dp)) }
                        )

                        // TAB 4: ASSIGNMENTS
                        Tab(
                            selected = selectedTabIndex == 4,
                            onClick = { selectedTabIndex = 4 },
                            text = {
                                if (unassignedStudents.isNotEmpty()) {
                                    BadgedBox(
                                        badge = {
                                            Badge(
                                                containerColor = MaterialTheme.colorScheme.error,
                                                contentColor = Color.White
                                            ) {
                                                Text("${unassignedStudents.size}")
                                            }
                                        }
                                    ) {
                                        Text(
                                            "Assignments",
                                            fontSize = 12.sp,
                                            fontWeight = if (selectedTabIndex == 4) FontWeight.Bold else FontWeight.Medium
                                        )
                                    }
                                } else {
                                    Text(
                                        "Assignments",
                                        fontSize = 12.sp,
                                        fontWeight = if (selectedTabIndex == 4) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            },
                            icon = { Icon(Icons.Default.AssignmentInd, contentDescription = null, modifier = Modifier.size(18.dp)) }
                        )
                    }
                }
            }

            // TAB CONTENTS
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                when (selectedTabIndex) {
                    0 -> ManagerOverviewSection(
                        viewModel = viewModel,
                        students = students,
                        pendingStudents = pendingStudents,
                        activeTeachers = activeTeachers,
                        unassignedStudents = unassignedStudents,
                        activitySummary = activitySummary,
                        loginHistory = loginHistory,
                        onNavigateToApprovals = { selectedTabIndex = 1 },
                        onNavigateToStudents = { selectedTabIndex = 2 },
                        onNavigateToTeachers = { selectedTabIndex = 3 },
                        onNavigateToAssignments = { selectedTabIndex = 4 },
                        onOpenAddStudent = { showAddStudentDialog = true }
                    )
                    1 -> ManagerApprovalsSection(
                        viewModel = viewModel,
                        pendingStudents = pendingStudents,
                        activeTeachers = activeTeachers
                    )
                    2 -> ManagerStudentsSection(
                        viewModel = viewModel,
                        students = students,
                        activeTeachers = activeTeachers,
                        onOpenAddStudent = { showAddStudentDialog = true }
                    )
                    3 -> ManagerTeachersSection(
                        viewModel = viewModel,
                        allUsers = allUsers,
                        activeTeachers = activeTeachers,
                        students = students,
                        teacherSummaries = teacherSummaries
                    )
                    4 -> ManagerAssignmentsSection(
                        viewModel = viewModel,
                        activeTeachers = activeTeachers,
                        students = students,
                        unassignedStudents = unassignedStudents
                    )
                }
            }
        }
    }

    // MODAL DIALOG: ADD STUDENT (Direct Manager Registration)
    if (showAddStudentDialog) {
        AddStudentDialog(
            activeTeachers = activeTeachers,
            onDismiss = { showAddStudentDialog = false },
            onConfirm = { name, email, password, phone, juz, sabaq, sabqi, manzil, group, teacherId ->
                viewModel.registerStudent(
                    name = name,
                    email = email,
                    password = password,
                    phoneNumber = phone,
                    currentJuz = juz,
                    targetSabaq = sabaq,
                    targetSabqi = sabqi,
                    targetManzil = manzil,
                    assignedGroup = group,
                    teacherId = teacherId
                ) { result ->
                    if (result.isSuccess) {
                        Toast.makeText(context, "Student ${name} successfully registered & activated!", Toast.LENGTH_LONG).show()
                        showAddStudentDialog = false
                    } else {
                        Toast.makeText(
                            context,
                            "Error: ${result.exceptionOrNull()?.message ?: "Failed to add student"}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        )
    }
}

// =============================================================================
// SECTION 1: OVERVIEW
// =============================================================================

@Composable
fun ManagerOverviewSection(
    viewModel: AdminViewModel,
    students: List<User>,
    pendingStudents: List<User>,
    activeTeachers: List<User>,
    unassignedStudents: List<User>,
    activitySummary: ActivitySummaryStats,
    loginHistory: List<LoginHistoryRecord>,
    onNavigateToApprovals: () -> Unit,
    onNavigateToStudents: () -> Unit,
    onNavigateToTeachers: () -> Unit,
    onNavigateToAssignments: () -> Unit,
    onOpenAddStudent: () -> Unit
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // High-level KPI Metric Cards Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricCard(
                        title = "Total Students",
                        value = "${students.size}",
                        color = EmeraldPrimary,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onNavigateToStudents() }
                    )
                    MetricCard(
                        title = "Pending Approvals",
                        value = "${pendingStudents.size}",
                        color = if (pendingStudents.isNotEmpty()) GoldAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onNavigateToApprovals() }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricCard(
                        title = "Active Teachers",
                        value = "${activeTeachers.size}",
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onNavigateToTeachers() }
                    )
                    MetricCard(
                        title = "Unassigned",
                        value = "${unassignedStudents.size}",
                        color = if (unassignedStudents.isNotEmpty()) MaterialTheme.colorScheme.error else EmeraldPrimary,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onNavigateToAssignments() }
                    )
                }
            }
        }

        // Quick Action Bar
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.35f)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Quick Management Actions",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "إجراءات سريعة لإدارة المركز",
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldAccent
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            Button(
                                onClick = onOpenAddStudent,
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add Student", fontSize = 12.sp)
                            }
                        }
                        if (pendingStudents.isNotEmpty()) {
                            item {
                                Button(
                                    onClick = onNavigateToApprovals,
                                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Default.HourglassTop, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Review Approvals (${pendingStudents.size})", fontSize = 12.sp)
                                }
                            }
                        }
                        if (unassignedStudents.isNotEmpty()) {
                            item {
                                Button(
                                    onClick = onNavigateToAssignments,
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Default.AssignmentInd, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Assign Halaqah (${unassignedStudents.size})", fontSize = 12.sp)
                                }
                            }
                        }
                        item {
                            OutlinedButton(
                                onClick = onNavigateToTeachers,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.School, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Teacher Directory", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        // Learning Activity Stats
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Curriculum & Recitation Performance",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Total Reviews", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${activitySummary.totalReviewsCount}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Column {
                            Text("Passed", style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary)
                            Text("${activitySummary.passedCount}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = EmeraldPrimary)
                        }
                        Column {
                            Text("Revision Needed", style = MaterialTheme.typography.labelSmall, color = GoldAccent)
                            Text("${activitySummary.needsRevisionCount}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = GoldAccent)
                        }
                        Column {
                            Text("Pass Rate", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Text("${activitySummary.passRatePercent}%", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }

        // Recent Audit Activity Feed
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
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
                            text = "Recent System Audit Log",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Icon(Icons.Default.History, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(18.dp))
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (loginHistory.isEmpty()) {
                        Text(
                            text = "No recent audit activity logged.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        loginHistory.take(5).forEach { record ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = record.userName.ifBlank { "User ${record.userId}" },
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = record.role.name,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = GoldAccent
                                        )
                                    }
                                    Text(
                                        text = SimpleDateFormat("HH:mm - dd MMM", Locale.getDefault()).format(Date(record.loginTimestamp)),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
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

// =============================================================================
// SECTION 2: APPROVALS
// =============================================================================

@Composable
fun ManagerApprovalsSection(
    viewModel: AdminViewModel,
    pendingStudents: List<User>,
    activeTeachers: List<User>
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }

    val filteredList = pendingStudents.filter {
        searchQuery.isBlank() ||
                it.name.contains(searchQuery, ignoreCase = true) ||
                it.email.contains(searchQuery, ignoreCase = true)
    }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Header Card
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.35f)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Student Registration Approvals",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "اعتماد تسجيل الطلاب الجدد",
                            style = MaterialTheme.typography.labelMedium,
                            color = GoldAccent,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Review incoming student accounts, confirm halaqah assignment, and approve or reject registration.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = GoldAccent.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, GoldAccent)
                    ) {
                        Text(
                            text = "${pendingStudents.size} Pending",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = GoldAccent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Search Field
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Filter pending students by name or email") },
                shape = RoundedCornerShape(12.dp),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Empty state
        if (filteredList.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = EmeraldPrimary.copy(alpha = 0.12f),
                            border = BorderStroke(1.5.dp, EmeraldPrimary),
                            modifier = Modifier.size(56.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = if (searchQuery.isBlank()) "All Registrations Reviewed" else "No matching pending students",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (searchQuery.isBlank())
                                "There are currently no students awaiting approval. All accounts are processed."
                            else "No pending student matches '$searchQuery'",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // Pending Student Cards
        items(filteredList, key = { it.id }) { student ->
            var teacherDropdownExpanded by remember { mutableStateOf(false) }
            val assignedTeacher = activeTeachers.find { it.id == student.assignedTeacherId }

            Card(
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.5f)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    // Header row: avatar, name, email, pending badge
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = GoldAccent.copy(alpha = 0.15f),
                                border = BorderStroke(1.dp, GoldAccent),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = null,
                                        tint = GoldAccent,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = student.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = student.email,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                                )
                                if (student.phoneNumber.isNotBlank()) {
                                    Text(
                                        text = student.phoneNumber,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = GoldAccent.copy(alpha = 0.15f),
                            border = BorderStroke(1.dp, GoldAccent)
                        ) {
                            Text(
                                text = "PENDING",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = GoldAccent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Student Target Details
                    student.studentProfile?.let { prof ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("Starting Juz", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("Juz ${prof.currentJuz}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                }
                                Column {
                                    Text("Sabaq Target", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(prof.dailySabaqTarget, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                }
                                Column {
                                    Text("Sabqi Target", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(prof.dailySabqiTarget, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                }
                                Column {
                                    Text("Group", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(prof.assignedGroup, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Assigned Teacher with Dropdown Changer
                    Text(
                        text = "Assigned Halaqah Teacher:",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Box {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { teacherDropdownExpanded = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.School,
                                        contentDescription = null,
                                        tint = EmeraldPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = assignedTeacher?.name ?: "Unassigned (Auto-Assign Available)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                        }

                        DropdownMenu(
                            expanded = teacherDropdownExpanded,
                            onDismissRequest = { teacherDropdownExpanded = false }
                        ) {
                            activeTeachers.forEach { teacher ->
                                DropdownMenuItem(
                                    text = { Text("${teacher.name} (${teacher.email})") },
                                    onClick = {
                                        teacherDropdownExpanded = false
                                        val res = viewModel.assignStudentToTeacher(student.id, teacher.id)
                                        if (res.isSuccess) {
                                            Toast.makeText(context, "Assigned to ${teacher.name}", Toast.LENGTH_SHORT).show()
                                        } else {
                                            val err = res.exceptionOrNull()?.localizedMessage ?: "Assignment failed"
                                            Toast.makeText(context, "Assignment error: $err", Toast.LENGTH_LONG).show()
                                        }
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Action Buttons: Approve & Reject
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                val result = viewModel.approveStudent(student.id)
                                if (result.isSuccess) {
                                    Toast.makeText(context, "${student.name} approved successfully!", Toast.LENGTH_SHORT).show()
                                } else {
                                    val err = result.exceptionOrNull()?.localizedMessage ?: "Approval failed"
                                    Toast.makeText(context, "Approval error: $err", Toast.LENGTH_LONG).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldPrimary,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Approve Student", fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = {
                                val result = viewModel.rejectStudent(student.id)
                                if (result.isSuccess) {
                                    Toast.makeText(context, "${student.name} registration rejected.", Toast.LENGTH_SHORT).show()
                                } else {
                                    val err = result.exceptionOrNull()?.localizedMessage ?: "Operation failed"
                                    Toast.makeText(context, "Rejection error: $err", Toast.LENGTH_LONG).show()
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.weight(0.7f)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Reject")
                        }
                    }
                }
            }
        }
    }
}

// =============================================================================
// SECTION 3: STUDENTS DIRECTORY & ADD STUDENT
// =============================================================================

@Composable
fun ManagerStudentsSection(
    viewModel: AdminViewModel,
    students: List<User>,
    activeTeachers: List<User>,
    onOpenAddStudent: () -> Unit
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("ALL") }

    val filteredStudents = students.filter { student ->
        val matchesSearch = searchQuery.isBlank() ||
                student.name.contains(searchQuery, ignoreCase = true) ||
                student.email.contains(searchQuery, ignoreCase = true)

        val matchesFilter = when (selectedFilter) {
            "ACTIVE" -> student.status.equals("ACTIVE", ignoreCase = true)
            "PENDING" -> student.status.equals("PENDING", ignoreCase = true)
            "REJECTED" -> student.status.equals("REJECTED", ignoreCase = true)
            "UNASSIGNED" -> student.assignedTeacherId.isNullOrBlank()
            else -> true
        }

        matchesSearch && matchesFilter
    }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Top Action Card
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.35f)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Students Directory & Enrollment",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "سجل الطلاب المقيدين والإلحاق المباشر",
                            style = MaterialTheme.typography.labelMedium,
                            color = GoldAccent
                        )
                    }

                    Button(
                        onClick = onOpenAddStudent,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Student", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Search Field
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search by name or email") },
                shape = RoundedCornerShape(12.dp),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Filter Chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("ALL" to "All (${students.size})",
                    "ACTIVE" to "Active (${students.count { it.status.equals("ACTIVE", ignoreCase = true) }})",
                    "PENDING" to "Pending (${students.count { it.status.equals("PENDING", ignoreCase = true) }})",
                    "REJECTED" to "Rejected (${students.count { it.status.equals("REJECTED", ignoreCase = true) }})",
                    "UNASSIGNED" to "Unassigned (${students.count { it.assignedTeacherId.isNullOrBlank() }})"
                ).forEach { (key, label) ->
                    item {
                        FilterChip(
                            selected = selectedFilter == key,
                            onClick = { selectedFilter = key },
                            label = { Text(label, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldPrimary.copy(alpha = 0.15f),
                                selectedLabelColor = EmeraldPrimary
                            )
                        )
                    }
                }
            }
        }

        // Student List
        if (filteredStudents.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp)
                ) {
                    Text(
                        text = "No students match the selected filter.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        }

        items(filteredStudents, key = { it.id }) { student ->
            val assignedTeacher = activeTeachers.find { it.id == student.assignedTeacherId }
            var teacherDropdownExpanded by remember { mutableStateOf(false) }

            Card(
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = student.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = student.email,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (student.phoneNumber.isNotBlank()) {
                                Text(
                                    text = student.phoneNumber,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                )
                            }
                        }

                        // Status Tag
                        val statusColor = when (student.status.uppercase()) {
                            "ACTIVE" -> EmeraldPrimary
                            "PENDING" -> GoldAccent
                            else -> MaterialTheme.colorScheme.error
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = statusColor.copy(alpha = 0.15f),
                            border = BorderStroke(1.dp, statusColor)
                        ) {
                            Text(
                                text = student.status.uppercase(),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = statusColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Curriculum targets snapshot
                    student.studentProfile?.let { prof ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Current Juz: ${prof.currentJuz}", style = MaterialTheme.typography.labelSmall)
                            Text("Target: ${prof.dailySabaqTarget}", style = MaterialTheme.typography.labelSmall)
                            Text("Group: ${prof.assignedGroup}", style = MaterialTheme.typography.labelSmall)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    // Assigned Teacher with quick reassign dropdown
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.School, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (assignedTeacher != null) "Teacher: ${assignedTeacher.name}" else "Teacher: Unassigned",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = if (assignedTeacher != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error
                            )
                        }

                        Box {
                            TextButton(
                                onClick = { teacherDropdownExpanded = true }
                            ) {
                                Text("Reassign", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = GoldAccent)
                            }

                            DropdownMenu(
                                expanded = teacherDropdownExpanded,
                                onDismissRequest = { teacherDropdownExpanded = false }
                            ) {
                                activeTeachers.forEach { teacher ->
                                    DropdownMenuItem(
                                        text = { Text("${teacher.name} (${teacher.email})") },
                                        onClick = {
                                            teacherDropdownExpanded = false
                                            val res = viewModel.assignStudentToTeacher(student.id, teacher.id)
                                            if (res.isSuccess) {
                                                Toast.makeText(context, "Assigned to ${teacher.name}", Toast.LENGTH_SHORT).show()
                                            } else {
                                                val err = res.exceptionOrNull()?.localizedMessage ?: "Assignment failed"
                                                Toast.makeText(context, "Assignment error: $err", Toast.LENGTH_LONG).show()
                                            }
                                        }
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

// =============================================================================
// SECTION 4: TEACHERS DIRECTORY & PROMOTION
// =============================================================================

@Composable
fun ManagerTeachersSection(
    viewModel: AdminViewModel,
    allUsers: List<User>,
    activeTeachers: List<User>,
    students: List<User>,
    teacherSummaries: List<TeacherActivityRecord>
) {
    val context = LocalContext.current
    var showPromotionDialog by remember { mutableStateOf(false) }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Top Action Card
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Teachers Directory & Promotion",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "هيئة التدريس وتأهيل الكوادر التعليمية",
                            style = MaterialTheme.typography.labelMedium,
                            color = GoldAccent
                        )
                        Text(
                            text = "Monitor teacher halaqah workloads, review activity, and promote users to teachers.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                    }

                    Button(
                        onClick = { showPromotionDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = GoldAccent),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.School, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Promote User", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (activeTeachers.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.School,
                            contentDescription = null,
                            tint = GoldAccent,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No Active Teachers Registered",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "There are currently no active teachers in the system. Use the 'Promote User' button above to promote an eligible user to Teacher.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // Active Teachers Workload List
        items(activeTeachers, key = { it.id }) { teacher ->
            val assignedList = students.filter { it.assignedTeacherId == teacher.id }
            val activity = teacherSummaries.find { it.teacherId == teacher.id }
            var isExpanded by remember { mutableStateOf(false) }

            Card(
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = EmeraldPrimary.copy(alpha = 0.15f),
                                border = BorderStroke(1.dp, EmeraldPrimary),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.School,
                                        contentDescription = null,
                                        tint = EmeraldPrimary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = teacher.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = teacher.email,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = EmeraldPrimary.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, EmeraldPrimary)
                        ) {
                            Text(
                                text = "${assignedList.size} Students",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Performance Stats Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Reviews Done: ${activity?.reviewsDoneCount ?: 0}",
                            style = MaterialTheme.typography.labelSmall
                        )
                        Text(
                            text = "Pass Rate: ${activity?.passRatePercent ?: 0}%",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldPrimary
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Expandable Assigned Students
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { isExpanded = !isExpanded },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isExpanded) "Hide Assigned Students" else "Show Assigned Students (${assignedList.size})",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = GoldAccent
                        )
                        Icon(
                            imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = null,
                            tint = GoldAccent,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    AnimatedVisibility(visible = isExpanded) {
                        Column(modifier = Modifier.padding(top = 8.dp)) {
                            if (assignedList.isEmpty()) {
                                Text(
                                    text = "No students currently assigned to this teacher.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                assignedList.forEach { st ->
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 2.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(st.name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                            Text(st.email, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // PROMOTION DIALOG
    if (showPromotionDialog) {
        val nonTeachers = allUsers.filter { it.role != UserRole.TEACHER && it.role != UserRole.TEACHER_MANAGER }
        var selectedUserToPromote by remember { mutableStateOf<User?>(nonTeachers.firstOrNull()) }

        AlertDialog(
            onDismissRequest = { showPromotionDialog = false },
            title = {
                Text(
                    text = "Promote User to Teacher",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Select a user to promote to an active TEACHER role. The promoted user will gain access to student review workspaces and can be assigned halaqahs.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (nonTeachers.isEmpty()) {
                        Text(
                            text = "No eligible users found to promote.",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                    } else {
                        var dropdownExpanded by remember { mutableStateOf(false) }

                        Box {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { dropdownExpanded = true }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = selectedUserToPromote?.let { "${it.name} (${it.email})" } ?: "Select User",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = null)
                                }
                            }

                            DropdownMenu(
                                expanded = dropdownExpanded,
                                onDismissRequest = { dropdownExpanded = false }
                            ) {
                                nonTeachers.forEach { user ->
                                    DropdownMenuItem(
                                        text = { Text("${user.name} (${user.email})") },
                                        onClick = {
                                            selectedUserToPromote = user
                                            dropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val target = selectedUserToPromote
                        if (target != null) {
                            val result = viewModel.promoteToTeacher(target.id)
                            if (result.isSuccess) {
                                Toast.makeText(context, "${target.name} successfully promoted to Teacher!", Toast.LENGTH_SHORT).show()
                                showPromotionDialog = false
                            } else {
                                val err = result.exceptionOrNull()?.localizedMessage ?: "Promotion failed"
                                Toast.makeText(context, "Promotion error: $err", Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    enabled = selectedUserToPromote != null
                ) {
                    Text("Promote to Teacher")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPromotionDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

// =============================================================================
// SECTION 5: ASSIGNMENTS & REASSIGNMENT
// =============================================================================

@Composable
fun ManagerAssignmentsSection(
    viewModel: AdminViewModel,
    activeTeachers: List<User>,
    students: List<User>,
    unassignedStudents: List<User>
) {
    val context = LocalContext.current
    var selectedStudentToAssign by remember { mutableStateOf<User?>(null) }
    var selectedTeacherTarget by remember { mutableStateOf<User?>(null) }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // UNASSIGNED STUDENTS ALERT BANNER
        if (unassignedStudents.isNotEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.15f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.15f),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${unassignedStudents.size} Students Unassigned",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = "These students do not currently have an assigned teacher halaqah.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // HALAQAH REASSIGNMENT WORKSPACE CARD
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.35f)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Halaqah Reassignment Workspace",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "نقل وتوزيع الطلاب بين الحلقات التعليمية",
                        style = MaterialTheme.typography.labelMedium,
                        color = GoldAccent
                    )
                    Text(
                        text = "Transfer a student to a different active teacher halaqah. Historical review logs and progress are safely preserved.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Step 1: Select Student
                    Text(
                        text = "1. Select Student:",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    var studentDropdownExpanded by remember { mutableStateOf(false) }

                    Box {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { studentDropdownExpanded = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = selectedStudentToAssign?.let { "${it.name} (${it.email})" } ?: "Choose student...",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Icon(Icons.Default.KeyboardArrowDown, contentDescription = null)
                            }
                        }

                        DropdownMenu(
                            expanded = studentDropdownExpanded,
                            onDismissRequest = { studentDropdownExpanded = false }
                        ) {
                            students.forEach { st ->
                                DropdownMenuItem(
                                    text = { Text("${st.name} (${st.email})") },
                                    onClick = {
                                        selectedStudentToAssign = st
                                        studentDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Step 2: Current Teacher Display
                    selectedStudentToAssign?.let { st ->
                        val currentTeacher = activeTeachers.find { it.id == st.assignedTeacherId }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Current Teacher: ",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = currentTeacher?.name ?: "None (Unassigned)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (currentTeacher != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    // Step 3: Select Target Teacher
                    Text(
                        text = "2. Select New Active Teacher:",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    var teacherDropdownExpanded by remember { mutableStateOf(false) }

                    Box {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { teacherDropdownExpanded = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = selectedTeacherTarget?.let {
                                        val count = students.count { st -> st.assignedTeacherId == it.id }
                                        "${it.name} ($count students currently)"
                                    } ?: "Choose active teacher...",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Icon(Icons.Default.KeyboardArrowDown, contentDescription = null)
                            }
                        }

                        DropdownMenu(
                            expanded = teacherDropdownExpanded,
                            onDismissRequest = { teacherDropdownExpanded = false }
                        ) {
                            activeTeachers.forEach { tc ->
                                val count = students.count { st -> st.assignedTeacherId == tc.id }
                                DropdownMenuItem(
                                    text = { Text("${tc.name} ($count students)") },
                                    onClick = {
                                        selectedTeacherTarget = tc
                                        teacherDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Step 4: Confirm Action
                    Button(
                        onClick = {
                            val st = selectedStudentToAssign
                            val tc = selectedTeacherTarget
                            if (st != null && tc != null) {
                                val result = viewModel.assignStudentToTeacher(st.id, tc.id)
                                if (result.isSuccess) {
                                    Toast.makeText(context, "${st.name} successfully reassigned to ${tc.name}!", Toast.LENGTH_SHORT).show()
                                    selectedStudentToAssign = null
                                    selectedTeacherTarget = null
                                } else {
                                    val err = result.exceptionOrNull()?.localizedMessage ?: "Reassignment failed"
                                    Toast.makeText(context, "Reassignment error: $err", Toast.LENGTH_LONG).show()
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                        enabled = selectedStudentToAssign != null && selectedTeacherTarget != null
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Confirm Halaqah Reassignment", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// =============================================================================
// MODAL DIALOG: ADD STUDENT (DIRECT REGISTRATION & ACTIVATION)
// =============================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddStudentDialog(
    activeTeachers: List<User>,
    onDismiss: () -> Unit,
    onConfirm: (
        name: String,
        email: String,
        password: String,
        phone: String,
        currentJuz: Int,
        sabaq: String,
        sabqi: String,
        manzil: String,
        group: String,
        teacherId: String?
    ) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var currentJuz by remember { mutableIntStateOf(1) }
    var sabaqTarget by remember { mutableStateOf("1 Page") }
    var sabqiTarget by remember { mutableStateOf("0.5 Juz") }
    var manzilTarget by remember { mutableStateOf("1 Juz") }
    var assignedGroup by remember { mutableStateOf("Group A") }
    var selectedTeacherId by remember { mutableStateOf<String?>(null) } // null = Auto-Assign
    var isSubmitting by remember { mutableStateOf(false) }

    var teacherDropdownExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = {
            Column {
                Text(
                    text = "Add Student Directly",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "تسجيل وتفعيل طالب جديد مباشرة",
                    style = MaterialTheme.typography.labelMedium,
                    color = GoldAccent
                )
            }
        },
        text = {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    Text(
                        text = "The manager creates and authorizes this account. The student will be set to ACTIVE immediately upon creation.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                item {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Full Name *") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email Address *") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Initial Password * (min 6 chars)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Phone Number") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = "$currentJuz",
                            onValueChange = {
                                val v = it.toIntOrNull()
                                if (v != null && v in 1..30) currentJuz = v
                            },
                            label = { Text("Starting Juz (1-30)") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        )

                        OutlinedTextField(
                            value = assignedGroup,
                            onValueChange = { assignedGroup = it },
                            label = { Text("Group") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = sabaqTarget,
                            onValueChange = { sabaqTarget = it },
                            label = { Text("Sabaq") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        )

                        OutlinedTextField(
                            value = sabqiTarget,
                            onValueChange = { sabqiTarget = it },
                            label = { Text("Sabqi") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        )

                        OutlinedTextField(
                            value = manzilTarget,
                            onValueChange = { manzilTarget = it },
                            label = { Text("Manzil") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Teacher Assignment Selection
                item {
                    Text(
                        text = "Teacher Assignment:",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))

                    val selectedTeacher = activeTeachers.find { it.id == selectedTeacherId }

                    Box {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { teacherDropdownExpanded = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (selectedTeacherId == null)
                                        "Automatic Load-Balancing (Fewest Students)"
                                    else "${selectedTeacher?.name} (${selectedTeacher?.email})",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Icon(Icons.Default.KeyboardArrowDown, contentDescription = null)
                            }
                        }

                        DropdownMenu(
                            expanded = teacherDropdownExpanded,
                            onDismissRequest = { teacherDropdownExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Automatic Load-Balancing (Fewest Students)", fontWeight = FontWeight.Bold, color = EmeraldPrimary) },
                                onClick = {
                                    selectedTeacherId = null
                                    teacherDropdownExpanded = false
                                }
                            )

                            activeTeachers.forEach { teacher ->
                                DropdownMenuItem(
                                    text = { Text("${teacher.name} (${teacher.email})") },
                                    onClick = {
                                        selectedTeacherId = teacher.id
                                        teacherDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank() && email.isNotBlank() && password.length >= 6) {
                        isSubmitting = true
                        onConfirm(
                            name, email, password, phone, currentJuz,
                            sabaqTarget, sabqiTarget, manzilTarget, assignedGroup,
                            selectedTeacherId
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                enabled = !isSubmitting && name.isNotBlank() && email.isNotBlank() && password.length >= 6
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Creating...")
                } else {
                    Text("Create & Activate Student", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSubmitting
            ) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun MetricCard(
    title: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = color
            )
        }
    }
}
