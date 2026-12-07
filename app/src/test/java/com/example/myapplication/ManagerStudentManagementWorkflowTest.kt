package com.example.myapplication

import com.example.myapplication.data.model.StudentProfile
import com.example.myapplication.data.model.User
import com.example.myapplication.data.model.UserRole
import com.example.myapplication.data.repository.LocalUserRepository
import com.example.myapplication.data.repository.UserRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ManagerStudentManagementWorkflowTest {

    private lateinit var userRepository: UserRepository
    private val managerUser = User(
        id = "mgr_1",
        name = "Manager Ustadh",
        email = "manager@hifztracker.com",
        role = UserRole.TEACHER_MANAGER,
        status = "ACTIVE"
    )

    @Before
    fun setUp() {
        userRepository = LocalUserRepository()
    }

    @Test
    fun testPendingStudentApprovalFlow() = runTest {
        // Given a newly registered student with status PENDING
        val studentId = "student_pending_1"
        val pendingStudent = User(
            id = studentId,
            name = "Ahmad Student",
            email = "ahmad@student.com",
            role = UserRole.STUDENT,
            status = "PENDING"
        )
        userRepository.updateUser(pendingStudent, managerUser)

        val retrievedBefore = userRepository.getUserById(studentId)
        assertNotNull(retrievedBefore)
        assertEquals("PENDING", retrievedBefore!!.status)
        assertTrue(retrievedBefore.isPendingApproval)
        assertFalse(retrievedBefore.isActive)

        // Manager approves the student
        val approveSuccess = userRepository.updateStudentStatus(studentId, "ACTIVE", managerUser)
        assertTrue("Approval should succeed", approveSuccess)

        val retrievedAfterApproval = userRepository.getUserById(studentId)
        assertNotNull(retrievedAfterApproval)
        assertEquals("ACTIVE", retrievedAfterApproval!!.status)
        assertTrue(retrievedAfterApproval.isActive)
        assertFalse(retrievedAfterApproval.isPendingApproval)

        // Manager rejects student
        val rejectSuccess = userRepository.updateStudentStatus(studentId, "REJECTED", managerUser)
        assertTrue("Rejection should succeed", rejectSuccess)

        val retrievedAfterRejection = userRepository.getUserById(studentId)
        assertNotNull(retrievedAfterRejection)
        assertEquals("REJECTED", retrievedAfterRejection!!.status)
        assertTrue(retrievedAfterRejection.isRejected)
        assertFalse(retrievedAfterRejection.isActive)
    }

    @Test
    fun testManagerCanDirectlyRegisterAndActivateStudent() = runTest {
        val studentResult = userRepository.registerStudentByManager(
            name = "Bilal New Student",
            email = "bilal.new@test.com",
            password = "Password@123",
            phoneNumber = "+966500000000",
            currentJuz = 3,
            targetSabaq = "2 Pages",
            targetSabqi = "1 Juz",
            targetManzil = "2 Juz",
            assignedGroup = "Group B",
            teacherId = null,
            performingUser = managerUser
        )

        assertTrue("Student registration by manager should succeed", studentResult.isSuccess)
        val student = studentResult.getOrNull()
        assertNotNull(student)
        assertEquals("Bilal New Student", student!!.name)
        assertEquals("bilal.new@test.com", student.email)
        assertEquals(UserRole.STUDENT, student.role)
        assertEquals("ACTIVE", student.status)
        assertTrue(student.isActive)
        assertNotNull(student.studentProfile)
        assertEquals(3, student.studentProfile!!.currentJuz)
        assertEquals("2 Pages", student.studentProfile!!.dailySabaqTarget)

        // Duplicate registration should fail
        val duplicateResult = userRepository.registerStudentByManager(
            name = "Bilal Duplicate",
            email = "bilal.new@test.com",
            password = "Password@123",
            performingUser = managerUser
        )
        assertTrue("Duplicate email registration should fail", duplicateResult.isFailure)
    }

    @Test
    fun testAutomaticTeacherAssignmentLoadBalancing() = runTest {
        // Teacher A with 2 students, Teacher B with 0 students
        val teacherA = User(id = "teacher_a", name = "Teacher A", email = "ta@test.com", role = UserRole.TEACHER, status = "ACTIVE")
        val teacherB = User(id = "teacher_b", name = "Teacher B", email = "tb@test.com", role = UserRole.TEACHER, status = "ACTIVE")
        userRepository.updateUser(teacherA, managerUser)
        userRepository.updateUser(teacherB, managerUser)

        val s1 = User(id = "s1", name = "S1", email = "s1@test.com", role = UserRole.STUDENT, status = "ACTIVE", assignedTeacherId = "teacher_a")
        val s2 = User(id = "s2", name = "S2", email = "s2@test.com", role = UserRole.STUDENT, status = "ACTIVE", assignedTeacherId = "teacher_a")
        userRepository.updateUser(s1, managerUser)
        userRepository.updateUser(s2, managerUser)

        // When manager registers a student with teacherId = null, it auto assigns to teacher with fewest students (Teacher B)
        val result = userRepository.registerStudentByManager(
            name = "Auto Assigned Student",
            email = "auto@test.com",
            password = "Password@123",
            teacherId = null,
            performingUser = managerUser
        )

        assertTrue(result.isSuccess)
        val assignedStudent = result.getOrNull()
        assertNotNull(assignedStudent)
        assertEquals("teacher_b", assignedStudent!!.assignedTeacherId)
    }

    @Test
    fun testManualReassignmentUpdatesTeacherWorkload() = runTest {
        val teacher1 = User(id = "t_1", name = "Teacher One", email = "t1@test.com", role = UserRole.TEACHER, status = "ACTIVE")
        val teacher2 = User(id = "t_2", name = "Teacher Two", email = "t2@test.com", role = UserRole.TEACHER, status = "ACTIVE")
        userRepository.updateUser(teacher1, managerUser)
        userRepository.updateUser(teacher2, managerUser)

        val student = User(id = "st_1", name = "Student One", email = "st1@test.com", role = UserRole.STUDENT, status = "ACTIVE", assignedTeacherId = "t_1")
        userRepository.updateUser(student, managerUser)

        val reassignResult = userRepository.assignStudentToTeacher("st_1", "t_2", managerUser)
        assertTrue("Reassignment should succeed", reassignResult)

        val updatedStudent = userRepository.getUserById("st_1")
        assertNotNull(updatedStudent)
        assertEquals("t_2", updatedStudent!!.assignedTeacherId)
    }
}
