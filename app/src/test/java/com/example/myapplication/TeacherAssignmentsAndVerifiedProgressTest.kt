package com.example.myapplication

import com.example.myapplication.data.model.AssignmentStatus
import com.example.myapplication.data.model.LogType
import com.example.myapplication.data.model.MistakeCategory
import com.example.myapplication.data.model.MistakeRecord
import com.example.myapplication.data.model.MistakeSeverity
import com.example.myapplication.data.repository.HifzRepository
import com.example.myapplication.data.repository.LocalHifzRepository
import com.example.myapplication.data.repository.LocalQuranRepository
import com.example.myapplication.data.repository.LocalUserRepository
import com.example.myapplication.data.repository.QuranRepository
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

class TeacherAssignmentsAndVerifiedProgressTest {

    private lateinit var userRepository: UserRepository
    private lateinit var hifzRepository: HifzRepository
    private lateinit var quranRepository: QuranRepository

    @Before
    fun setUp() {
        userRepository = LocalUserRepository()
        hifzRepository = LocalHifzRepository(userRepository = userRepository)
        quranRepository = LocalQuranRepository()
    }

    // SCENARIO 1: Opening/selecting an Ayah does NOT alter memorization status.
    @Test
    fun testOpeningSelectingAyahDoesNotAlterMemorizationStatus() = runTest {
        val studentId = MockData.student1.id
        val initialVerifiedCount = hifzRepository.getVerifiedMemorizationAyahsCount(studentId)

        // Read/view/select Ayah from QuranRepository
        val surah2Ayahs = quranRepository.getAyahsForSurah(2).first()
        val selectedAyah = surah2Ayahs.find { it.numberInSurah == 3 }
        assertNotNull("Ayah 3 of Surah 2 should exist", selectedAyah)

        val verifiedCountAfterReading = hifzRepository.getVerifiedMemorizationAyahsCount(studentId)
        assertEquals("Viewing or selecting an Ayah must NEVER alter memorization status or count", initialVerifiedCount, verifiedCountAfterReading)
    }

    // SCENARIO 2: Student can submit only their assigned portion.
    @Test
    fun testStudentCanSubmitOnlyTheirAssignedPortion() = runTest {
        val student1 = MockData.student1
        val student2 = MockData.student2

        val student1Assignments = hifzRepository.getAssignmentsForStudent(student1.id).first()
        val student2Assignments = hifzRepository.getAssignmentsForStudent(student2.id).first()

        val student2Assignment = student2Assignments.first { it.status == AssignmentStatus.ASSIGNED || it.status == AssignmentStatus.IN_PROGRESS || it.status == AssignmentStatus.APPROVED }

        // Student 1 attempts to submit Student 2's assignment
        var securityExceptionThrown = false
        try {
            hifzRepository.submitAssignment(
                assignmentId = student2Assignment.id,
                studentId = student2.id,
                audioRecordingPath = "/tmp/fake.m4a",
                notes = "Unauthorized attempt",
                performingUser = student1
            )
        } catch (_: SecurityException) {
            securityExceptionThrown = true
        }

        assertTrue("Student 1 submitting Student 2's assignment must throw SecurityException", securityExceptionThrown)

        // Student 1 submits their own assigned portion
        val student1AssignedPortion = student1Assignments.first { it.status == AssignmentStatus.ASSIGNED }
        val submitSuccess = hifzRepository.submitAssignment(
            assignmentId = student1AssignedPortion.id,
            studentId = student1.id,
            audioRecordingPath = "/tmp/student1_sabaq.m4a",
            notes = "Submitted my assigned portion",
            performingUser = student1
        )

        assertTrue("Student 1 submitting their own assigned portion must succeed", submitSuccess)

        val updatedAssignment = hifzRepository.getAssignmentById(student1AssignedPortion.id)
        assertNotNull("Updated assignment should exist", updatedAssignment)
        assertEquals(AssignmentStatus.SUBMITTED, updatedAssignment!!.status)
    }

    // SCENARIO 3: One teacher manages multiple students without data mixing.
    @Test
    fun testOneTeacherManagesMultipleStudentsWithoutDataMixing() = runTest {
        val teacher1 = MockData.teacher1
        val student1 = MockData.student1
        val student3 = MockData.student3

        // Teacher 1 manages both Student 1 and Student 3
        val teacher1Students = userRepository.getStudentsByTeacher(teacher1.id).first()
        assertTrue("Teacher 1 should manage multiple students", teacher1Students.size >= 2)

        // Create assignment for Student 1
        val assignStudent1 = hifzRepository.createAssignments(
            teacherId = teacher1.id,
            studentIds = listOf(student1.id),
            surahNumber = 36,
            surahName = "Yaseen",
            startAyah = 1,
            endAyah = 10,
            logType = LogType.SABAQ,
            performingUser = teacher1
        ).first()

        // Create assignment for Student 3
        val assignStudent3 = hifzRepository.createAssignments(
            teacherId = teacher1.id,
            studentIds = listOf(student3.id),
            surahNumber = 36,
            surahName = "Yaseen",
            startAyah = 1,
            endAyah = 10,
            logType = LogType.SABAQ,
            performingUser = teacher1
        ).first()

        // Student 1 submits their assignment
        hifzRepository.submitAssignment(
            assignmentId = assignStudent1.id,
            studentId = student1.id,
            audioRecordingPath = "/tmp/student1_yaseen.m4a",
            notes = "Student 1 recitation",
            performingUser = student1
        )

        val fetchedStudent1Assign = hifzRepository.getAssignmentById(assignStudent1.id)
        val fetchedStudent3Assign = hifzRepository.getAssignmentById(assignStudent3.id)

        assertEquals(AssignmentStatus.SUBMITTED, fetchedStudent1Assign!!.status)
        assertEquals("Student 3 assignment status must remain ASSIGNED without data mixing", AssignmentStatus.ASSIGNED, fetchedStudent3Assign!!.status)
    }

    // SCENARIO 4: Two students receiving the same assignment have independent statuses.
    @Test
    fun testTwoStudentsReceivingSameAssignmentHaveIndependentStatuses() = runTest {
        val teacher1 = MockData.teacher1
        val student1 = MockData.student1
        val student3 = MockData.student3

        // Assign the exact same portion to group of 2 students
        val groupAssignments = hifzRepository.createAssignments(
            teacherId = teacher1.id,
            studentIds = listOf(student1.id, student3.id),
            surahNumber = 55,
            surahName = "Ar-Rahman",
            startAyah = 1,
            endAyah = 15,
            logType = LogType.SABAQ,
            performingUser = teacher1
        )

        assertEquals("Should create 2 separate independent assignment records", 2, groupAssignments.size)

        val assignS1 = groupAssignments.find { it.studentId == student1.id }!!
        val assignS3 = groupAssignments.find { it.studentId == student3.id }!!

        // Student 1 submits & teacher approves
        hifzRepository.submitAssignment(assignS1.id, student1.id, "/tmp/s1.m4a", "Done", student1)
        hifzRepository.evaluateSubmission(assignS1.id, teacher1.id, isApproved = true, performingUser = teacher1)

        val updatedS1 = hifzRepository.getAssignmentById(assignS1.id)
        val updatedS3 = hifzRepository.getAssignmentById(assignS3.id)

        assertEquals(AssignmentStatus.APPROVED, updatedS1!!.status)
        assertEquals("Student 3 status must remain independent (ASSIGNED)", AssignmentStatus.ASSIGNED, updatedS3!!.status)
    }

    // SCENARIO 5: Submission does NOT count as verified memorization.
    @Test
    fun testSubmissionDoesNotCountAsVerifiedMemorization() = runTest {
        val student1 = MockData.student1
        val verifiedCountBefore = hifzRepository.getVerifiedMemorizationAyahsCount(student1.id)
        val reportedCountBefore = hifzRepository.getReportedCompletionAyahsCount(student1.id)

        // Submit an assignment
        val newAssignment = hifzRepository.createAssignments(
            teacherId = MockData.teacher1.id,
            studentIds = listOf(student1.id),
            surahNumber = 113,
            surahName = "Al-Falaq",
            startAyah = 1,
            endAyah = 5,
            performingUser = MockData.teacher1
        ).first()

        hifzRepository.submitAssignment(newAssignment.id, student1.id, "/tmp/falaq.m4a", "Ready", student1)

        val verifiedCountAfter = hifzRepository.getVerifiedMemorizationAyahsCount(student1.id)
        val reportedCountAfter = hifzRepository.getReportedCompletionAyahsCount(student1.id)

        assertEquals("Submission alone MUST NOT count as verified memorization", verifiedCountBefore, verifiedCountAfter)
        assertTrue("Reported completion count should increase after submission", reportedCountAfter > reportedCountBefore)
    }

    // SCENARIO 6: Only authorized teacher can approve a submission.
    @Test
    fun testOnlyAuthorizedTeacherCanApproveSubmission() = runTest {
        val student1 = MockData.student1 // Assigned to Teacher 1
        val teacher1 = MockData.teacher1
        val teacher2 = MockData.teacher2 // Unauthorized teacher for Student 1

        val assignment = hifzRepository.createAssignments(
            teacherId = teacher1.id,
            studentIds = listOf(student1.id),
            surahNumber = 114,
            surahName = "An-Nas",
            startAyah = 1,
            endAyah = 6,
            performingUser = teacher1
        ).first()

        hifzRepository.submitAssignment(assignment.id, student1.id, "/tmp/nas.m4a", "Notes", student1)

        // Unauthorized Teacher 2 attempts approval
        var securityExceptionThrown = false
        try {
            hifzRepository.evaluateSubmission(
                assignmentId = assignment.id,
                teacherId = teacher2.id,
                isApproved = true,
                performingUser = teacher2
            )
        } catch (_: SecurityException) {
            securityExceptionThrown = true
        }

        assertTrue("Unauthorized Teacher 2 attempting approval must throw SecurityException", securityExceptionThrown)

        // Authorized Teacher 1 evaluates & approves
        val approveSuccess = hifzRepository.evaluateSubmission(
            assignmentId = assignment.id,
            teacherId = teacher1.id,
            isApproved = true,
            performingUser = teacher1
        )

        assertTrue("Authorized Teacher 1 evaluation must succeed", approveSuccess)
        val approvedAssignment = hifzRepository.getAssignmentById(assignment.id)
        assertEquals(AssignmentStatus.APPROVED, approvedAssignment!!.status)
    }

    // SCENARIO 7: Approval marks correct Ayah range as verified.
    @Test
    fun testApprovalMarksCorrectAyahRangeAsVerified() = runTest {
        val student1 = MockData.student1
        val teacher1 = MockData.teacher1

        val initialVerifiedCount = hifzRepository.getVerifiedMemorizationAyahsCount(student1.id)

        val assignment = hifzRepository.createAssignments(
            teacherId = teacher1.id,
            studentIds = listOf(student1.id),
            surahNumber = 67,
            surahName = "Al-Mulk",
            startAyah = 1,
            endAyah = 10, // 10 ayahs
            performingUser = teacher1
        ).first()

        hifzRepository.submitAssignment(assignment.id, student1.id, "/tmp/mulk.m4a", "Done", student1)
        hifzRepository.evaluateSubmission(assignment.id, teacher1.id, isApproved = true, performingUser = teacher1)

        val finalVerifiedCount = hifzRepository.getVerifiedMemorizationAyahsCount(student1.id)
        assertEquals("Approval must mark exact Ayah range (10 ayahs) as verified", initialVerifiedCount + 10, finalVerifiedCount)
    }

    // SCENARIO 8: Requesting revision does NOT mark range as verified.
    @Test
    fun testRequestingRevisionDoesNotMarkRangeAsVerified() = runTest {
        val student4 = MockData.student4
        val teacher2 = MockData.teacher2

        val initialVerifiedCount = hifzRepository.getVerifiedMemorizationAyahsCount(student4.id)

        val assignment = hifzRepository.createAssignments(
            teacherId = teacher2.id,
            studentIds = listOf(student4.id),
            surahNumber = 112,
            surahName = "Al-Ikhlas",
            startAyah = 1,
            endAyah = 4,
            performingUser = teacher2
        ).first()

        hifzRepository.submitAssignment(assignment.id, student4.id, "/tmp/ikhlas.m4a", "Submitted", student4)

        // Teacher requests revision with feedback
        val mistake = MistakeRecord(
            category = MistakeCategory.TAJWEED,
            surahNumber = 112,
            ayahNumber = 4,
            severity = MistakeSeverity.MINOR,
            note = "Check Ghunna timing"
        )

        val result = hifzRepository.evaluateSubmission(
            assignmentId = assignment.id,
            teacherId = teacher2.id,
            isApproved = false,
            mistakes = listOf(mistake),
            feedback = "Please practice Ayah 4 Tajweed Ghunna rule.",
            performingUser = teacher2
        )

        assertTrue("Evaluating submission with revision request should succeed", result)

        val revisedAssignment = hifzRepository.getAssignmentById(assignment.id)
        assertEquals(AssignmentStatus.REVISION_REQUESTED, revisedAssignment!!.status)

        val finalVerifiedCount = hifzRepository.getVerifiedMemorizationAyahsCount(student4.id)
        assertEquals("Requesting revision must NOT mark range as verified", initialVerifiedCount, finalVerifiedCount)
    }

    // SCENARIO 9: Resubmission preserves previous review history.
    @Test
    fun testResubmissionPreservesPreviousReviewHistory() = runTest {
        val student1 = MockData.student1
        val teacher1 = MockData.teacher1

        val assignment = hifzRepository.createAssignments(
            teacherId = teacher1.id,
            studentIds = listOf(student1.id),
            surahNumber = 78,
            surahName = "An-Naba'",
            startAyah = 1,
            endAyah = 5,
            performingUser = teacher1
        ).first()

        // 1st Attempt: Submit & Request Revision
        hifzRepository.submitAssignment(assignment.id, student1.id, "/tmp/attempt1.m4a", "1st attempt notes", student1)
        hifzRepository.evaluateSubmission(assignment.id, teacher1.id, isApproved = false, feedback = "1st review: Fix Ayah 2 Tark", performingUser = teacher1)

        val assignmentAfter1stRev = hifzRepository.getAssignmentById(assignment.id)!!
        assertEquals(AssignmentStatus.REVISION_REQUESTED, assignmentAfter1stRev.status)

        // 2nd Attempt: Resubmit
        val resubmitSuccess = hifzRepository.submitAssignment(
            assignmentId = assignment.id,
            studentId = student1.id,
            audioRecordingPath = "/tmp/attempt2.m4a",
            notes = "2nd attempt notes with corrections",
            performingUser = student1
        )

        assertTrue("Resubmission must succeed", resubmitSuccess)

        val resubmittedAssignment = hifzRepository.getAssignmentById(assignment.id)!!
        assertEquals(AssignmentStatus.SUBMITTED, resubmittedAssignment.status)
        assertEquals(1, resubmittedAssignment.attemptsHistory.size)

        val previousAttempt = resubmittedAssignment.attemptsHistory.first()
        assertEquals("/tmp/attempt1.m4a", previousAttempt.audioRecordingPath)
        assertEquals("1st review: Fix Ayah 2 Tark", previousAttempt.feedback)
        assertEquals("1st attempt notes", previousAttempt.studentNotes)
    }

    // SCENARIO 10: Existing functionality and app features remain fully operational.
    @Test
    fun testExistingFunctionalityAndAppFeaturesRemainFullyOperational() = runTest {
        // Users & Roles
        val users = userRepository.getUsers().first()
        assertTrue("Users list should exist", users.isNotEmpty())

        val admin = MockData.teacherManager
        val teacher = MockData.teacher1
        val student = MockData.student1

        assertTrue(admin.isAdmin)
        assertTrue(teacher.isTeacher)
        assertTrue(student.isStudent)

        // Quran repository lookup
        val fatihah = quranRepository.getSurahByNumber(1)
        assertNotNull("Al-Fatihah should exist", fatihah)
        assertEquals(7, fatihah!!.totalAyahs)

        // Revision schedules
        val schedule = hifzRepository.getRevisionSchedule(student.id).first()
        assertNotNull("Student 1 revision schedule should exist", schedule)

        // User login
        val loggedInUser = userRepository.login("zayd@hifztracker.com")
        assertNotNull("User login should succeed", loggedInUser)
        assertEquals("Zayd Ibn Thabit", loggedInUser!!.name)
    }
}
