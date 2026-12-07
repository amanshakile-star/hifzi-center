package com.example.myapplication.ui

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.EventNote
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AssignmentInd
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.example.myapplication.auth.PasswordPolicy
import com.example.myapplication.auth.PasswordStrengthSection
import com.example.myapplication.auth.SessionManager
import com.example.myapplication.data.model.NotificationType
import com.example.myapplication.data.model.User
import com.example.myapplication.data.repository.AuthSessionState
import com.example.myapplication.data.repository.FirebaseAuthRepository
import com.example.myapplication.data.repository.FirestoreHifziRepository
import com.example.myapplication.data.repository.FirestoreNotificationRepository
import com.example.myapplication.data.repository.FirestorePrivateTaskRepository
import com.example.myapplication.data.repository.FirestoreUserRepository
import com.example.myapplication.data.repository.LocalQuranRepository
import com.example.myapplication.navigation.ScreenRoute
import com.example.myapplication.ui.admin.AdminViewModel
import com.example.myapplication.ui.admin.TeacherManagerAdminScreen
import com.example.myapplication.ui.auth.LoginScreen
import com.example.myapplication.ui.auth.PendingApprovalScreen
import com.example.myapplication.ui.auth.RejectedRegistrationScreen
import com.example.myapplication.ui.auth.StudentRegistrationScreen
import com.example.myapplication.ui.components.HifziTopBar
import com.example.myapplication.ui.notifications.NotificationCenterScreen
import com.example.myapplication.ui.notifications.NotificationViewModel
import com.example.myapplication.ui.profile.UserProfileScreen
import com.example.myapplication.ui.quran.QuranReaderViewModel
import com.example.myapplication.ui.quran.StandaloneQuranReaderScreen
import com.example.myapplication.ui.student.AnalyticsViewModel
import com.example.myapplication.ui.student.DailyHifzLogScreen
import com.example.myapplication.ui.student.PrivateTasksScreen
import com.example.myapplication.ui.student.StudentAnalyticsDashboardScreen
import com.example.myapplication.ui.student.StudentAssignedLessonsScreen
import com.example.myapplication.ui.student.StudentLessonPracticeScreen
import com.example.myapplication.ui.student.StudentViewModel
import com.example.myapplication.ui.teacher.RevisionSchedulingScreen
import com.example.myapplication.ui.teacher.TeacherReviewWorkspaceScreen
import com.example.myapplication.ui.teacher.TeacherViewModel
import kotlinx.coroutines.launch

data class NavItemSpec(
    val route: ScreenRoute,
    val title: String,
    val icon: ImageVector
)

@Composable
fun MainAppShell() {
    val context = LocalContext.current
    val application = context.applicationContext as Application
    val scope = rememberCoroutineScope()

    // Single shared repository graph for all ViewModels & screens
    val sessionManager = remember(application) { SessionManager(application) }
    val authRepository = remember(sessionManager) { FirebaseAuthRepository(sessionManager = sessionManager) }
    val userRepository = remember(authRepository) { FirestoreUserRepository(authRepository = authRepository) }
    val hifzRepository = remember(userRepository, authRepository) {
        FirestoreHifziRepository(userRepository = userRepository, authRepository = authRepository)
    }
    val notificationRepository = remember { FirestoreNotificationRepository() }
    val privateTaskRepository = remember { FirestorePrivateTaskRepository() }
    val quranRepository = remember { LocalQuranRepository() }

    val vmFactory = remember(
        application,
        authRepository,
        userRepository,
        hifzRepository,
        notificationRepository,
        privateTaskRepository,
        quranRepository
    ) {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = when {
                modelClass.isAssignableFrom(StudentViewModel::class.java) -> StudentViewModel(
                    application = application,
                    authRepository = authRepository,
                    quranRepository = quranRepository,
                    userRepository = userRepository,
                    hifzRepository = hifzRepository,
                    notificationRepository = notificationRepository,
                    privateTaskRepository = privateTaskRepository
                ) as T
                modelClass.isAssignableFrom(TeacherViewModel::class.java) -> TeacherViewModel(
                    application = application,
                    authRepository = authRepository,
                    userRepository = userRepository,
                    hifzRepository = hifzRepository,
                    quranRepository = quranRepository,
                    notificationRepository = notificationRepository
                ) as T
                modelClass.isAssignableFrom(AdminViewModel::class.java) -> AdminViewModel(
                    application = application,
                    authRepository = authRepository,
                    userRepository = userRepository,
                    hifzRepository = hifzRepository,
                    notificationRepository = notificationRepository
                ) as T
                modelClass.isAssignableFrom(AnalyticsViewModel::class.java) -> AnalyticsViewModel(
                    application = application,
                    authRepository = authRepository,
                    userRepository = userRepository,
                    hifzRepository = hifzRepository,
                    quranRepository = quranRepository
                ) as T
                modelClass.isAssignableFrom(QuranReaderViewModel::class.java) -> QuranReaderViewModel(
                    application = application,
                    quranRepository = quranRepository
                ) as T
                modelClass.isAssignableFrom(NotificationViewModel::class.java) -> NotificationViewModel(
                    application = application,
                    notificationRepository = notificationRepository
                ) as T
                else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }

    val studentViewModel: StudentViewModel = viewModel(factory = vmFactory)
    val teacherViewModel: TeacherViewModel = viewModel(factory = vmFactory)
    val adminViewModel: AdminViewModel = viewModel(factory = vmFactory)
    val analyticsViewModel: AnalyticsViewModel = viewModel(factory = vmFactory)
    val quranReaderViewModel: QuranReaderViewModel = viewModel(factory = vmFactory)
    val notificationViewModel: NotificationViewModel = viewModel(factory = vmFactory)

    val allUsers by userRepository.users.collectAsState()
    val authenticatedUser by authRepository.currentAuthenticatedUser.collectAsState()
    val sessionState by authRepository.sessionState.collectAsState()
    val unreadNotificationsCount by notificationViewModel.unreadCount.collectAsState()

    var currentUser by remember(authenticatedUser) {
        mutableStateOf<User?>(authenticatedUser)
    }

    val backStack = rememberNavBackStack(ScreenRoute.Login)

    LaunchedEffect(Unit) {
        authRepository.restoreSession()
    }

    fun defaultHomeRouteFor(user: User): ScreenRoute = when {
        user.isTeacherManager -> ScreenRoute.AdminDashboard
        user.isTeacher -> ScreenRoute.TeacherReviewWorkspace
        user.isStudent && user.isPending -> ScreenRoute.PendingApproval
        user.isStudent && user.isRejected -> ScreenRoute.RejectedRegistration
        else -> ScreenRoute.StudentAssignedLessons
    }

    fun navigateSingleTop(route: ScreenRoute) {
        val last = backStack.lastOrNull()
        if (last != route) {
            backStack.add(route)
        }
    }

    // Session Guard & Reactive Auth Navigation
    LaunchedEffect(authenticatedUser, sessionState) {
        val user = authenticatedUser
        currentUser = user

        if (user == null || sessionState is AuthSessionState.Unauthenticated) {
            val current = backStack.lastOrNull()
            val allowedUnauthenticated = current is ScreenRoute.Login ||
                current is ScreenRoute.StudentRegistration ||
                current is ScreenRoute.GuestQuranReader
            if (!allowedUnauthenticated) {
                backStack.clear()
                backStack.add(ScreenRoute.Login)
            }
        } else {
            val current = backStack.lastOrNull()
            if (current is ScreenRoute.Login || current is ScreenRoute.StudentRegistration) {
                backStack.clear()
                backStack.add(defaultHomeRouteFor(user))
            } else if (user.isStudent && user.isPending &&
                current !is ScreenRoute.PendingApproval && current !is ScreenRoute.GuestQuranReader
            ) {
                backStack.clear()
                backStack.add(ScreenRoute.PendingApproval)
            } else if (user.isStudent && user.isRejected &&
                current !is ScreenRoute.RejectedRegistration && current !is ScreenRoute.GuestQuranReader
            ) {
                backStack.clear()
                backStack.add(ScreenRoute.RejectedRegistration)
            } else if (user.isStudent && user.isActive &&
                (current is ScreenRoute.PendingApproval || current is ScreenRoute.RejectedRegistration)
            ) {
                backStack.clear()
                backStack.add(ScreenRoute.StudentAssignedLessons)
            }
        }
    }

    // Synchronize ViewModels whenever active user changes
    LaunchedEffect(currentUser) {
        val user = currentUser
        notificationViewModel.setCurrentUser(user)
        if (user != null) {
            userRepository.refreshUsers()
            if (user.isTeacher || user.isTeacherManager) {
                teacherViewModel.setTeacherUser(user)
            }
            if (user.isTeacherManager) {
                adminViewModel.setManagerUser(user)
                adminViewModel.refresh()
            }
            if (user.isStudent && user.isActive) {
                studentViewModel.setStudent(user)
                analyticsViewModel.setStudent(user)
            }
        }
    }

    val activeRoute = backStack.lastOrNull() as? ScreenRoute
    val isPublicOrBlockedRoute = activeRoute is ScreenRoute.Login ||
        activeRoute is ScreenRoute.StudentRegistration ||
        activeRoute is ScreenRoute.GuestQuranReader ||
        activeRoute is ScreenRoute.PendingApproval ||
        activeRoute is ScreenRoute.RejectedRegistration

    // Mandatory first-login password change dialog (e.g., manager-provisioned accounts)
    val activeUser = currentUser
    if (activeUser != null && activeUser.requiresPasswordChange && !isPublicOrBlockedRoute) {
        var newPassword by remember { mutableStateOf("") }
        var confirmPassword by remember { mutableStateOf("") }
        var errorMessage by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { /* Mandatory before accessing app */ },
            title = { Text("Change Temporary Password", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text(
                        text = "Assalamu Alaikum ${activeUser.name}. For your security, please set a personal password before continuing.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = newPassword,
                        onValueChange = { newPassword = it },
                        label = { Text("New Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                    )
                    PasswordStrengthSection(
                        password = newPassword,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it },
                        label = { Text("Confirm Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    )
                    if (!errorMessage.isNullOrBlank()) {
                        Text(
                            text = errorMessage!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    shape = RoundedCornerShape(12.dp),
                    onClick = {
                        val validation = PasswordPolicy.validate(newPassword)
                        if (!validation.isAccepted) {
                            errorMessage = validation.failureSummary
                        } else if (newPassword != confirmPassword) {
                            errorMessage = "Passwords do not match"
                        } else {
                            scope.launch {
                                val res = authRepository.changePassword(activeUser.id, newPassword)
                                if (res.isSuccess) {
                                    currentUser = activeUser.copy(requiresPasswordChange = false)
                                    errorMessage = null
                                } else {
                                    errorMessage = res.exceptionOrNull()?.message ?: "Failed to update password"
                                }
                            }
                        }
                    }
                ) {
                    Text("Update Password", fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // Role-tailored bottom / rail navigation destinations
    val navItems = remember(currentUser) {
        val user = currentUser
        val items = mutableListOf<NavItemSpec>()
        if (user != null) {
            when {
                user.isTeacherManager -> {
                    items.add(NavItemSpec(ScreenRoute.AdminDashboard, "Portal", Icons.Default.AssignmentInd))
                    items.add(NavItemSpec(ScreenRoute.TeacherReviewWorkspace, "Reviews", Icons.Default.RateReview))
                    items.add(NavItemSpec(ScreenRoute.RevisionScheduling, "Limits", Icons.AutoMirrored.Filled.EventNote))
                    items.add(NavItemSpec(ScreenRoute.StandaloneQuranReader(), "Quran", Icons.AutoMirrored.Filled.MenuBook))
                }
                user.isTeacher -> {
                    items.add(NavItemSpec(ScreenRoute.TeacherReviewWorkspace, "Reviews", Icons.Default.RateReview))
                    items.add(NavItemSpec(ScreenRoute.RevisionScheduling, "Limits", Icons.AutoMirrored.Filled.EventNote))
                    items.add(NavItemSpec(ScreenRoute.StandaloneQuranReader(), "Quran", Icons.AutoMirrored.Filled.MenuBook))
                }
                user.isStudent && user.isActive -> {
                    items.add(NavItemSpec(ScreenRoute.StudentAssignedLessons, "Lessons", Icons.AutoMirrored.Filled.Assignment))
                    items.add(NavItemSpec(ScreenRoute.StudentDailyHifzLog, "Submit", Icons.Default.Mic))
                    items.add(NavItemSpec(ScreenRoute.StudentPrivateTasks, "Private", Icons.Default.SelfImprovement))
                    items.add(NavItemSpec(ScreenRoute.StudentAnalyticsDashboard, "Progress", Icons.Default.Analytics))
                    items.add(NavItemSpec(ScreenRoute.StandaloneQuranReader(), "Quran", Icons.AutoMirrored.Filled.MenuBook))
                }
            }
        }
        items
    }

    fun isItemSelected(itemRoute: ScreenRoute, currentRoute: ScreenRoute?): Boolean {
        if (currentRoute == null) return false
        return when {
            itemRoute is ScreenRoute.StandaloneQuranReader &&
                (currentRoute is ScreenRoute.StandaloneQuranReader || currentRoute is ScreenRoute.StudentQuranReader) -> true
            itemRoute is ScreenRoute.StudentAssignedLessons &&
                (currentRoute is ScreenRoute.StudentAssignedLessons || currentRoute is ScreenRoute.StudentLessonPractice) -> true
            itemRoute == currentRoute -> true
            else -> false
        }
    }

    fun sectionHeaderFor(route: ScreenRoute?): Pair<String, String> = when (route) {
        is ScreenRoute.AdminDashboard -> "Institution Portal" to "بوابة الإدارة والإشراف"
        is ScreenRoute.TeacherReviewWorkspace -> "Recitation Reviews" to "تقييم تلاوة الطلاب"
        is ScreenRoute.RevisionScheduling -> "Lesson Limits" to "تحديد خطة الحفظ"
        is ScreenRoute.StudentAssignedLessons -> "Assigned Lessons" to "دروسي المقررة"
        is ScreenRoute.StudentLessonPractice -> "Memory Practice" to "مراجعة الحفظ والتسميع الذاتي"
        is ScreenRoute.StudentDailyHifzLog -> "Submit Recitation" to "تسجيل التسميع اليومي"
        is ScreenRoute.StudentPrivateTasks -> "Private Goals" to "أهدافي الخاصة"
        is ScreenRoute.StudentAnalyticsDashboard -> "My Progress" to "إحصائيات التقدم"
        is ScreenRoute.StandaloneQuranReader, is ScreenRoute.StudentQuranReader ->
            "Al-Qur'an & Tafsir" to "القرآن الكريم والتفسير"
        is ScreenRoute.UserProfile, is ScreenRoute.StudentProfile ->
            "Account & Profile" to "الحساب والملف الشخصي"
        is ScreenRoute.Notifications -> "Notifications" to "الإشعارات المباشرة"
        else -> "Hifzi Center" to "مركز حفظ القرآن"
    }

    val isFullScreenOverlay = activeRoute is ScreenRoute.UserProfile ||
        activeRoute is ScreenRoute.StudentProfile ||
        activeRoute is ScreenRoute.Notifications

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isTabletOrFoldable = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.systemBars,
            topBar = {
                if (!isPublicOrBlockedRoute && !isFullScreenOverlay && currentUser != null) {
                    val (title, subtitleAr) = sectionHeaderFor(activeRoute)
                    HifziTopBar(
                        currentUser = currentUser!!,
                        sectionTitle = title,
                        sectionSubtitleAr = subtitleAr,
                        unreadNotificationsCount = unreadNotificationsCount,
                        onOpenNotifications = { navigateSingleTop(ScreenRoute.Notifications) },
                        onOpenProfile = { navigateSingleTop(ScreenRoute.UserProfile) }
                    )
                }
            },
            bottomBar = {
                if (!isTabletOrFoldable && !isPublicOrBlockedRoute && !isFullScreenOverlay &&
                    currentUser != null && navItems.isNotEmpty()
                ) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp
                    ) {
                        navItems.forEach { navItem ->
                            val selected = isItemSelected(navItem.route, activeRoute)
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    if (!selected) navigateSingleTop(navItem.route)
                                },
                                icon = { Icon(navItem.icon, contentDescription = navItem.title) },
                                label = {
                                    Text(
                                        text = navItem.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                                )
                            )
                        }
                    }
                }
            }
        ) { paddingValues ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                if (isTabletOrFoldable && !isPublicOrBlockedRoute && !isFullScreenOverlay &&
                    currentUser != null && navItems.isNotEmpty()
                ) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        navItems.forEach { navItem ->
                            val selected = isItemSelected(navItem.route, activeRoute)
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    if (!selected) navigateSingleTop(navItem.route)
                                },
                                icon = { Icon(navItem.icon, contentDescription = navItem.title) },
                                label = {
                                    Text(
                                        text = navItem.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                                )
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                ) {
                    NavDisplay(
                        backStack = backStack,
                        modifier = Modifier.fillMaxSize(),
                        entryProvider = { key ->
                            val route = key as? ScreenRoute ?: return@NavDisplay NavEntry(key = key) {}
                            NavEntry(key = route) { currentRoute ->
                                when (currentRoute) {
                                    is ScreenRoute.Login -> {
                                        LoginScreen(
                                            onLogin = { email, password ->
                                                val loginRes = authRepository.login(email, password)
                                                if (loginRes.isSuccess) Result.success(Unit)
                                                else Result.failure(loginRes.exceptionOrNull() ?: Exception("Login failed"))
                                            },
                                            onNavigateToRegister = {
                                                backStack.add(ScreenRoute.StudentRegistration)
                                            },
                                            onForgotPassword = { email ->
                                                val resetRes = authRepository.sendPasswordResetEmail(email)
                                                if (resetRes.isSuccess) Result.success(Unit)
                                                else Result.failure(resetRes.exceptionOrNull() ?: Exception("Failed to send reset email"))
                                            },
                                            onGoogleSignIn = { idToken ->
                                                val googleRes = authRepository.signInWithGoogleIdToken(idToken)
                                                if (googleRes.isSuccess) Result.success(Unit)
                                                else Result.failure(googleRes.exceptionOrNull() ?: Exception("Google sign-in failed"))
                                            },
                                            onBrowseAsGuest = {
                                                backStack.add(ScreenRoute.GuestQuranReader(surahNumber = 1))
                                            }
                                        )
                                    }

                                    is ScreenRoute.StudentRegistration -> {
                                        StudentRegistrationScreen(
                                            onRegisterStudent = { user, password ->
                                                authRepository.registerUser(user, password)
                                            },
                                            onNavigateToLogin = {
                                                backStack.clear()
                                                backStack.add(ScreenRoute.Login)
                                            }
                                        )
                                    }

                                    is ScreenRoute.GuestQuranReader -> {
                                        StandaloneQuranReaderScreen(
                                            viewModel = quranReaderViewModel,
                                            initialSurahNumber = currentRoute.surahNumber,
                                            isGuest = true,
                                            onExitGuest = {
                                                if (backStack.size > 1) {
                                                    backStack.removeAt(backStack.lastIndex)
                                                } else {
                                                    backStack.clear()
                                                    backStack.add(ScreenRoute.Login)
                                                }
                                            }
                                        )
                                    }

                                    is ScreenRoute.StandaloneQuranReader -> {
                                        StandaloneQuranReaderScreen(
                                            viewModel = quranReaderViewModel,
                                            initialSurahNumber = currentRoute.surahNumber,
                                            initialStartAyah = currentRoute.startAyah,
                                            isGuest = false
                                        )
                                    }

                                    is ScreenRoute.StudentQuranReader -> {
                                        StandaloneQuranReaderScreen(
                                            viewModel = quranReaderViewModel,
                                            initialSurahNumber = currentRoute.surahNumber,
                                            initialStartAyah = currentRoute.startAyah,
                                            isGuest = false
                                        )
                                    }

                                    is ScreenRoute.AdminDashboard -> {
                                        LaunchedEffect(currentUser) {
                                            if (currentUser != null) {
                                                adminViewModel.setManagerUser(currentUser)
                                                adminViewModel.refresh()
                                            }
                                        }
                                        TeacherManagerAdminScreen(viewModel = adminViewModel)
                                    }

                                    is ScreenRoute.TeacherReviewWorkspace -> {
                                        TeacherReviewWorkspaceScreen(viewModel = teacherViewModel)
                                    }

                                    is ScreenRoute.RevisionScheduling -> {
                                        RevisionSchedulingScreen(viewModel = teacherViewModel)
                                    }

                                    is ScreenRoute.StudentAssignedLessons -> {
                                        StudentAssignedLessonsScreen(
                                            viewModel = studentViewModel,
                                            onPracticePortion = { surahNum, startAyah, endAyah, logType ->
                                                studentViewModel.prepareSubmissionForTarget(
                                                    surahNumber = surahNum,
                                                    startAyah = startAyah,
                                                    endAyah = endAyah,
                                                    type = logType
                                                )
                                                navigateSingleTop(ScreenRoute.StudentDailyHifzLog)
                                            },
                                            onMemorizeHideReveal = { surahNum, startAyah, endAyah, lessonTitle ->
                                                navigateSingleTop(
                                                    ScreenRoute.StudentLessonPractice(
                                                        surahNumber = surahNum,
                                                        startAyah = startAyah,
                                                        endAyah = endAyah,
                                                        lessonTitle = lessonTitle
                                                    )
                                                )
                                            },
                                            onReadSurah = { surahNum, startAyah ->
                                                navigateSingleTop(
                                                    ScreenRoute.StandaloneQuranReader(
                                                        surahNumber = surahNum,
                                                        startAyah = startAyah
                                                    )
                                                )
                                            }
                                        )
                                    }

                                    is ScreenRoute.StudentLessonPractice -> {
                                        StudentLessonPracticeScreen(
                                            surahNumber = currentRoute.surahNumber,
                                            startAyah = currentRoute.startAyah,
                                            endAyah = currentRoute.endAyah,
                                            lessonTitle = currentRoute.lessonTitle,
                                            onBack = {
                                                if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
                                                else navigateSingleTop(ScreenRoute.StudentAssignedLessons)
                                            },
                                            onSubmitForTeacherReview = {
                                                studentViewModel.prepareSubmissionForTarget(
                                                    surahNumber = currentRoute.surahNumber,
                                                    startAyah = currentRoute.startAyah,
                                                    endAyah = currentRoute.endAyah,
                                                    type = com.example.myapplication.data.model.LogType.SABAQ
                                                )
                                                if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
                                                navigateSingleTop(ScreenRoute.StudentDailyHifzLog)
                                            }
                                        )
                                    }

                                    is ScreenRoute.StudentDailyHifzLog -> {
                                        DailyHifzLogScreen(viewModel = studentViewModel)
                                    }

                                    is ScreenRoute.StudentPrivateTasks -> {
                                        PrivateTasksScreen(
                                            viewModel = studentViewModel,
                                            onReadSurah = { surahNum, startAyah ->
                                                navigateSingleTop(
                                                    ScreenRoute.StandaloneQuranReader(
                                                        surahNumber = surahNum,
                                                        startAyah = startAyah
                                                    )
                                                )
                                            }
                                        )
                                    }

                                    is ScreenRoute.StudentAnalyticsDashboard -> {
                                        currentUser?.let { u ->
                                            LaunchedEffect(u) { analyticsViewModel.setStudent(u) }
                                        }
                                        StudentAnalyticsDashboardScreen(
                                            viewModel = analyticsViewModel,
                                            onPracticeInQuranReader = { surahNum, startAyah ->
                                                navigateSingleTop(
                                                    ScreenRoute.StandaloneQuranReader(
                                                        surahNumber = surahNum,
                                                        startAyah = startAyah
                                                    )
                                                )
                                            }
                                        )
                                    }

                                    is ScreenRoute.UserProfile, is ScreenRoute.StudentProfile -> {
                                        val profileUser = currentUser
                                        if (profileUser != null) {
                                            val teacherForStudent = allUsers.find { it.id == profileUser.assignedTeacherId }
                                            UserProfileScreen(
                                                currentUser = profileUser,
                                                assignedTeacher = teacherForStudent,
                                                authRepository = authRepository,
                                                onUserUpdated = { updated ->
                                                    currentUser = updated
                                                },
                                                onSignOut = {
                                                    scope.launch {
                                                        authRepository.logout()
                                                        backStack.clear()
                                                        backStack.add(ScreenRoute.Login)
                                                    }
                                                },
                                                onBack = {
                                                    if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
                                                    else backStack.add(defaultHomeRouteFor(profileUser))
                                                }
                                            )
                                        }
                                    }

                                    is ScreenRoute.Notifications -> {
                                        NotificationCenterScreen(
                                            viewModel = notificationViewModel,
                                            onNotificationClick = { notification ->
                                                val target = when {
                                                    notification.type == NotificationType.LESSON_UPDATED ||
                                                        notification.type == NotificationType.ASSIGNMENT_CREATED ->
                                                        ScreenRoute.StudentAssignedLessons
                                                    notification.type == NotificationType.SUBMISSION_REVIEWED ->
                                                        ScreenRoute.StudentDailyHifzLog
                                                    notification.type == NotificationType.SUBMISSION_RECEIVED ->
                                                        ScreenRoute.TeacherReviewWorkspace
                                                    notification.targetRoute == "admin_portal" ->
                                                        ScreenRoute.AdminDashboard
                                                    else -> currentUser?.let { defaultHomeRouteFor(it) } ?: ScreenRoute.Login
                                                }
                                                if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
                                                navigateSingleTop(target)
                                            },
                                            onBack = {
                                                if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
                                                else currentUser?.let { backStack.add(defaultHomeRouteFor(it)) }
                                            }
                                        )
                                    }

                                    is ScreenRoute.PendingApproval -> {
                                        activeUser?.let { u ->
                                            val teacherName = allUsers.find { it.id == u.assignedTeacherId }?.name
                                            PendingApprovalScreen(
                                                user = u,
                                                assignedTeacherName = teacherName,
                                                onRefreshStatus = {
                                                    scope.launch {
                                                        val refreshed = userRepository.getUserById(u.id)
                                                        if (refreshed != null) {
                                                            currentUser = refreshed
                                                            if (refreshed.isActive) {
                                                                backStack.clear()
                                                                backStack.add(ScreenRoute.StudentAssignedLessons)
                                                            }
                                                        }
                                                    }
                                                },
                                                onSignOut = {
                                                    scope.launch {
                                                        authRepository.logout()
                                                        backStack.clear()
                                                        backStack.add(ScreenRoute.Login)
                                                    }
                                                },
                                                onOpenQuranReader = {
                                                    backStack.add(ScreenRoute.GuestQuranReader(surahNumber = 1))
                                                }
                                            )
                                        }
                                    }

                                    is ScreenRoute.RejectedRegistration -> {
                                        activeUser?.let { u ->
                                            RejectedRegistrationScreen(
                                                user = u,
                                                onSignOut = {
                                                    scope.launch {
                                                        authRepository.logout()
                                                        backStack.clear()
                                                        backStack.add(ScreenRoute.Login)
                                                    }
                                                },
                                                onOpenQuranReader = {
                                                    backStack.add(ScreenRoute.GuestQuranReader(surahNumber = 1))
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}
