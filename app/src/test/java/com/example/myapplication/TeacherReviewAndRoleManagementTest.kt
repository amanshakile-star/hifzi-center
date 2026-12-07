package com.example.myapplication

import com.example.myapplication.data.model.HifzGrade
import com.example.myapplication.data.model.LogStatus
import com.example.myapplication.data.model.MistakeCategory
import com.example.myapplication.data.model.MistakeRecord
import com.example.myapplication.data.model.MistakeSeverity
import com.example.myapplication.data.model.Portion
import com.example.myapplication.data.model.RevisionSchedule
import com.example.myapplication.data.model.TeacherReview
import com.example.myapplication.data.model.UserRole
import com.example.myapplication.data.repository.HifzRepository
import com.example.myapplication.data.repository.LocalHifzRepository
import com.example.myapplication.data.repository.LocalUserRepository
import com.example.myapplication.data.repository.UserRepository
import com.example.myapplication.data.source.MockData
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class TeacherReviewAndRoleManagementTest {

    private lateinit var userRepository: UserRepository
    private lateinit var hifzRepository: HifzRepository

    @Before
    fun setUp() {
        userRepository = LocalUserRepository()
        hifzRepository = LocalHifzRepository()
    }

    @Test
    fun testTeacherReviewAndMistakeTagging() = runTest {
        val targetLogId = "log_201"
        val initialLog = hifzRepository.getLogById(targetLogId)
        assertNotNull("Target log 201 should exist", initialLog)
        assertEquals(LogStatus.PENDING_REVIEW, initialLog!!.status)

        // Tag mistakes
        val mistake1 = MistakeRecord(
            id = "test_tag_1",
            category = MistakeCategory.OMISSION,
            surahNumber = initialLog.surahNumber,
            ayahNumber = 2,
            severity = MistakeSeverity.MAJOR,
            note = "Omitted word in Ayah 2"
        )
        val mistake2 = MistakeRecord(
            id = "test_tag_2",
            category = MistakeCategory.TAJWEED,
            surahNumber = initialLog.surahNumber,
            ayahNumber = 4,
            severity = MistakeSeverity.MINOR,
            note = "Incorrect Ghunna timing"
        )

        val mistakesList = listOf(mistake1, mistake2)

        val review = TeacherReview(
            id = "test_rev_201",
            logId = targetLogId,
            teacherId = MockData.teacher1.id,
            teacherName = MockData.teacher1.name,
            rating = 4,
            feedback = "Good recitation overall, pay attention to Ayah 2 omission."
        )

        val updated = hifzRepository.updateLogWithReview(
            logId = targetLogId,
            status = LogStatus.PASSED,
            grade = HifzGrade.GOOD,
            mistakes = mistakesList,
            review = review
        )

        assertTrue("Update log with review should succeed", updated)

        val reviewedLog = hifzRepository.getLogById(targetLogId)
        assertNotNull("Reviewed log should be fetched", reviewedLog)
        assertEquals(LogStatus.PASSED, reviewedLog!!.status)
        assertEquals(HifzGrade.GOOD, reviewedLog.grade)
        assertEquals(2, reviewedLog.mistakes.size)
        assertNotNull("Teacher review should be attached", reviewedLog.teacherReview)
        assertEquals("test_rev_201", reviewedLog.teacherReview!!.id)
    }

    @Test
    fun testRevisionSchedulingAndStudentProfileSync() = runTest {
        val studentId = MockData.student1.id
        val student = userRepository.getUserById(studentId)
        assertNotNull("Student 1 should exist", student)

        val sabaqPortion = Portion(2, "Al-Baqarah", 10, 20, 1)
        val sabqiPortion = Portion(2, "Al-Baqarah", 1, 9, 1)
        val manzilPortion = Portion(112, "Al-Ikhlas", 1, 4, 30)

        val schedule = RevisionSchedule(
            id = "test_sched_001",
            studentId = studentId,
            studentName = student!!.name,
            scheduleDate = System.currentTimeMillis(),
            sabaqTarget = sabaqPortion,
            sabqiTarget = sabqiPortion,
            manzilTarget = manzilPortion,
            notes = "Test schedule notes"
        )

        val scheduleSaved = hifzRepository.updateRevisionSchedule(schedule)
        assertTrue("Revision schedule save should succeed", scheduleSaved)

        val fetchedSchedule = hifzRepository.getRevisionSchedule(studentId).first()
        assertNotNull("Fetched schedule should not be null", fetchedSchedule)
        assertEquals("Al-Baqarah", fetchedSchedule!!.sabaqTarget.surahName)

        // Update student profile targets
        val updatedProfile = student.studentProfile!!.copy(
            dailySabaqTarget = "${sabaqPortion.surahName} (${sabaqPortion.startAyah}-${sabaqPortion.endAyah})",
            dailySabqiTarget = "${sabqiPortion.surahName} (${sabqiPortion.startAyah}-${sabqiPortion.endAyah})",
            dailyManzilTarget = "${manzilPortion.surahName} (${manzilPortion.startAyah}-${manzilPortion.endAyah})"
        )
        val profileUpdated = userRepository.updateUser(student.copy(studentProfile = updatedProfile))
        assertTrue("Updating student profile targets should succeed", profileUpdated)

        val updatedStudent = userRepository.getUserById(studentId)
        assertEquals("Al-Baqarah (10-20)", updatedStudent!!.studentProfile!!.dailySabaqTarget)
    }

    @Test
    fun testTeacherStudentAssignmentAndLoginHistory() = runTest {
        val studentId = MockData.student1.id
        val newTeacherId = MockData.teacher2.id

        val assignSuccess = userRepository.assignStudentToTeacher(studentId, newTeacherId)
        assertTrue("Reassigning student should succeed", assignSuccess)

        val reassignedStudent = userRepository.getUserById(studentId)
        assertNotNull("Reassigned student should exist", reassignedStudent)
        assertEquals(newTeacherId, reassignedStudent!!.assignedTeacherId)

        // Test login history tracking
        val initialHistoryCount = userRepository.getLoginHistory().first().size
        val loggedInUser = userRepository.login("muhammad.ali@hifztracker.com")
        assertNotNull("Login should return valid user", loggedInUser)

        val newHistory = userRepository.getLoginHistory().first()
        assertEquals(initialHistoryCount + 1, newHistory.size)
        assertEquals("Sheikh Muhammad Ali", newHistory.first().userName)
    }

    @Test
    fun testMultiRolePropertiesAndHierarchy() {
        val manager = MockData.teacherManager
        val teacher = MockData.teacher1
        val student = MockData.student1

        assertTrue(manager.isAdmin)
        assertTrue(manager.isTeacherManager)
        assertTrue(manager.canReview)
        assertFalse(manager.isTeacher)
        assertFalse(manager.isStudent)

        assertTrue(teacher.isTeacher)
        assertFalse(teacher.isAdmin)
        assertFalse(teacher.isTeacherManager)

        assertTrue(student.isStudent)
        assertFalse(student.isTeacher)
    }
}
