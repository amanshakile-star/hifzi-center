package com.example.myapplication

import com.example.myapplication.data.model.*
import com.example.myapplication.data.repository.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class CoreDataAndRepositoryTest {

    private lateinit var userRepository: UserRepository
    private lateinit var quranRepository: QuranRepository
    private lateinit var hifzRepository: HifzRepository

    @Before
    fun setUp() {
        userRepository = LocalUserRepository()
        quranRepository = LocalQuranRepository()
        hifzRepository = LocalHifzRepository()
    }

    @Test
    fun testUserRolesAndRepository() = runTest {
        val allUsers = userRepository.getUsers().first()
        assertTrue("Users list should not be empty", allUsers.isNotEmpty())

        val students = userRepository.getUsersByRole(UserRole.STUDENT).first()
        assertTrue("Students list should contain at least 4 students", students.size >= 4)

        val teachers = userRepository.getUsersByRole(UserRole.TEACHER).first()
        assertTrue("Teachers list should contain teachers", teachers.isNotEmpty())

        val manager = allUsers.find { it.role == UserRole.TEACHER_MANAGER }
        assertNotNull("Teacher Manager should exist", manager)
        assertTrue("Manager check should return true", manager!!.isTeacherManager)

        val student = students.first()
        assertTrue("Student check should return true", student.isStudent)
        assertNotNull("Student profile should be defined", student.studentProfile)
    }

    @Test
    fun testQuranDataAndRepository() = runTest {
        val surahs = quranRepository.getSurahs().first()
        assertTrue("Surahs list should contain sample surahs", surahs.isNotEmpty())

        val fatihah = quranRepository.getSurahByNumber(1)
        assertNotNull("Al-Fatihah should exist", fatihah)
        assertEquals("Al-Fatihah", fatihah!!.nameEnglish)
        assertEquals(7, fatihah.totalAyahs)

        val fatihahAyahs = quranRepository.getAyahsForSurah(1).first()
        assertEquals(7, fatihahAyahs.size)

        val searchResults = quranRepository.searchQuran("Merciful").first()
        assertTrue("Search should return matching ayahs for 'Merciful'", searchResults.isNotEmpty())
    }

    @Test
    fun testHifzLogsAndMistakesRepository() = runTest {
        val allLogs = hifzRepository.getAllLogs().first()
        assertTrue("Hifz logs should contain initial sample data", allLogs.isNotEmpty())

        val student1Logs = hifzRepository.getLogsForStudent("user_student_1").first()
        assertTrue("Student 1 should have logs", student1Logs.isNotEmpty())

        val newLog = HifzLog(
            id = "test_log_001",
            studentId = "user_student_1",
            studentName = "Zayd Ibn Thabit",
            teacherId = "user_teacher_1",
            logType = LogType.SABAQ,
            surahNumber = 2,
            surahName = "Al-Baqarah",
            startAyah = 6,
            endAyah = 10,
            juzNumber = 1,
            mistakes = listOf(
                MistakeRecord(
                    category = MistakeCategory.OMISSION,
                    surahNumber = 2,
                    ayahNumber = 7,
                    severity = MistakeSeverity.MAJOR,
                    note = "Test omission mistake"
                ),
                MistakeRecord(
                    category = MistakeCategory.TAJWEED,
                    surahNumber = 2,
                    ayahNumber = 8,
                    severity = MistakeSeverity.MINOR,
                    note = "Test tajweed mistake"
                )
            )
        )

        hifzRepository.addLog(newLog)
        val updatedStudentLogs = hifzRepository.getLogsForStudent("user_student_1").first()
        assertNotNull("Added log should be in student logs", updatedStudentLogs.find { it.id == "test_log_001" })

        val mistakeStats = hifzRepository.getMistakeStatsForStudent("user_student_1")
        assertTrue("Omission mistakes should be tracked", (mistakeStats[MistakeCategory.OMISSION] ?: 0) > 0)
        assertTrue("Tajweed mistakes should be tracked", (mistakeStats[MistakeCategory.TAJWEED] ?: 0) > 0)
    }

    @Test
    fun testTeacherReviewAndSchedule() = runTest {
        val review = TeacherReview(
            id = "test_rev_001",
            logId = "log_201",
            teacherId = "user_teacher_1",
            teacherName = "Sheikh Muhammad Ali",
            rating = 5,
            feedback = "Excellent recitation after corrections."
        )

        val success = hifzRepository.addTeacherReview("log_201", review)
        assertTrue("Teacher review addition should succeed", success)

        val reviewedLog = hifzRepository.getLogById("log_201")
        assertNotNull("Log 201 should exist", reviewedLog)
        assertEquals(LogStatus.PASSED, reviewedLog!!.status)
        assertNotNull("Teacher review should be attached to log", reviewedLog.teacherReview)

        val schedule = hifzRepository.getRevisionSchedule("user_student_1").first()
        assertNotNull("Student 1 revision schedule should exist", schedule)
    }
}
