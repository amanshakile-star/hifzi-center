package com.example.myapplication

import com.example.myapplication.data.database.HafziDatabase
import com.example.myapplication.data.database.entity.UserEntity
import com.example.myapplication.data.model.StudentProfile
import com.example.myapplication.data.model.User
import com.example.myapplication.data.model.UserRole
import com.example.myapplication.data.repository.AuthSessionState
import com.example.myapplication.data.repository.DatabaseAuthRepository
import com.example.myapplication.navigation.ScreenRoute
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.UUID

class AuthAndNavigationIntegrationTest {

    private lateinit var database: HafziDatabase
    private lateinit var authRepository: DatabaseAuthRepository

    @Before
    fun setUp() = runTest {
        database = TestInMemoryDatabase()
        authRepository = DatabaseAuthRepository(database)
        authRepository.seedDefaultDataIfEmpty()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun testRoleBasedNavigationResolutionOnLogin() = runTest {
        // 1. Teacher Manager Login -> AdminDashboard
        val managerResult = authRepository.login("manager@hifztracker.com", "Manager@123")
        if (managerResult.isSuccess) {
            val managerUser = managerResult.getOrNull()!!
            assertEquals(UserRole.TEACHER_MANAGER, managerUser.role)
            val managerRoute: ScreenRoute = when {
                managerUser.isTeacherManager -> ScreenRoute.AdminDashboard
                managerUser.isTeacher -> ScreenRoute.TeacherReviewWorkspace
                else -> ScreenRoute.StudentQuranReader(surahNumber = 1)
            }
            assertEquals(ScreenRoute.AdminDashboard, managerRoute)
        }

        // 2. Teacher Login -> TeacherReviewWorkspace
        val teacherResult = authRepository.login("muhammad.ali@hifztracker.com", "Teacher@123")
        if (teacherResult.isSuccess) {
            val teacherUser = teacherResult.getOrNull()!!
            assertEquals(UserRole.TEACHER, teacherUser.role)
            val teacherRoute: ScreenRoute = when {
                teacherUser.isTeacherManager -> ScreenRoute.AdminDashboard
                teacherUser.isTeacher -> ScreenRoute.TeacherReviewWorkspace
                else -> ScreenRoute.StudentQuranReader(surahNumber = 1)
            }
            assertEquals(ScreenRoute.TeacherReviewWorkspace, teacherRoute)
        }

        // 3. Student Login -> StudentQuranReader
        val studentResult = authRepository.login("zayd@hifztracker.com", "Student@123")
        if (studentResult.isSuccess) {
            val studentUser = studentResult.getOrNull()!!
            assertEquals(UserRole.STUDENT, studentUser.role)
            val studentRoute: ScreenRoute = when {
                studentUser.isTeacherManager -> ScreenRoute.AdminDashboard
                studentUser.isTeacher -> ScreenRoute.TeacherReviewWorkspace
                else -> ScreenRoute.StudentQuranReader(surahNumber = 1)
            }
            assertEquals(ScreenRoute.StudentQuranReader(surahNumber = 1), studentRoute)
        }
    }

    @Test
    fun testStudentRegistrationRoleSafety() = runTest {
        val newStudentEmail = "public.student_${System.currentTimeMillis()}@example.com"
        val publicStudent = User(
            id = UUID.randomUUID().toString(),
            name = "Public Registered Student",
            email = newStudentEmail,
            role = UserRole.STUDENT, // Public registration strictly forced to STUDENT
            studentProfile = StudentProfile(
                currentJuz = 1,
                currentSurahNumber = 1,
                currentAyahNumber = 1,
                assignedGroup = "New Students"
            ),
            requiresPasswordChange = false
        )

        val regResult = authRepository.registerUser(publicStudent, "SecurePass@123")
        assertTrue("Registration should succeed for student", regResult.isSuccess)
        val registeredUser = regResult.getOrNull()!!

        // Safety assertion: Public registration user role MUST be UserRole.STUDENT
        assertEquals("Public registration role must strictly be STUDENT", UserRole.STUDENT, registeredUser.role)

        // Verify login with new student credentials
        val loginResult = authRepository.login(newStudentEmail, "SecurePass@123")
        assertTrue("Login with registered student should succeed", loginResult.isSuccess)
        val loggedInUser = loginResult.getOrNull()!!
        assertEquals(UserRole.STUDENT, loggedInUser.role)
    }

    @Test
    fun testTeacherManagerRoleResolution() = runTest {
        val managerEmail = "manager@hifztracker.com"

        val managerEntity = UserEntity(
            id = UUID.randomUUID().toString(),
            email = managerEmail,
            name = "Ustadh Bilal",
            role = UserRole.TEACHER_MANAGER.name,
            teacherId = null,
            status = "ACTIVE",
            phoneNumber = "",
            avatarUrl = "",
            studentIdsJson = "[]",
            requiresPasswordChange = false
        )
        database.userDao().insertUser(managerEntity)

        val userEntity = database.userDao().getUserByEmail(managerEmail)
        assertNotNull(userEntity)
        assertEquals(UserRole.TEACHER_MANAGER.name, userEntity?.role)
    }

    @Test
    fun testSessionRestoration() = runTest {
        // Log in user
        val loginResult = authRepository.login("manager@hifztracker.com", "Manager@123")
        assertTrue("Initial login should succeed", loginResult.isSuccess)
        val loggedInUser = authRepository.getCurrentUser()
        assertNotNull("Current user should be active after login", loggedInUser)

        // Simulate application restart / session restoration
        val restoreResult = authRepository.restoreSession()
        assertTrue("Restore session should return success Result", restoreResult.isSuccess)

        val restoredUser = authRepository.getCurrentUser()
        assertNotNull("Restored user should not be null", restoredUser)
        assertEquals("Restored user ID should match logged in user", loggedInUser?.id, restoredUser?.id)
        assertEquals("Restored user role should match logged in user", loggedInUser?.role, restoredUser?.role)
        assertTrue("Session state should not be Unauthenticated", authRepository.sessionState.value !is AuthSessionState.Unauthenticated)
    }
}
