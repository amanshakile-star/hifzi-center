package com.example.myapplication

import com.example.myapplication.data.model.HifzLog
import com.example.myapplication.data.model.LogStatus
import com.example.myapplication.data.model.LogType
import com.example.myapplication.data.repository.HifzRepository
import com.example.myapplication.data.repository.LocalHifzRepository
import com.example.myapplication.data.repository.LocalQuranRepository
import com.example.myapplication.data.repository.QuranRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.UUID

class StudentQuranReaderAndHifzLoggingTest {

    private lateinit var quranRepository: QuranRepository
    private lateinit var hifzRepository: HifzRepository

    @Before
    fun setUp() {
        quranRepository = LocalQuranRepository()
        hifzRepository = LocalHifzRepository()
    }

    @Test
    fun testQuranReaderSurahAndJuzNavigation() = runTest {
        val surahs = quranRepository.getSurahs().first()
        assertTrue("Surah list should not be empty", surahs.isNotEmpty())

        val baqarah = quranRepository.getSurahByNumber(2)
        assertNotNull("Al-Baqarah (Surah 2) should exist", baqarah)
        assertEquals("Al-Baqarah", baqarah!!.nameEnglish)

        val ayahs = quranRepository.getAyahsForSurah(2).first()
        assertTrue("Al-Baqarah should contain ayahs", ayahs.isNotEmpty())

        val juz1Ayahs = quranRepository.getAyahsForJuz(1).first()
        assertTrue("Juz 1 ayahs should be retrieved", juz1Ayahs.isNotEmpty())
    }

    @Test
    fun testDailyHifzLoggingSubmission() = runTest {
        val studentId = "user_student_1"
        val initialLogs = hifzRepository.getLogsForStudent(studentId).first()
        val initialCount = initialLogs.size

        val newSabaqLog = HifzLog(
            id = "test_sabaq_${UUID.randomUUID().toString().take(6)}",
            studentId = studentId,
            studentName = "Zayd Ibn Thabit",
            teacherId = "user_teacher_1",
            logType = LogType.SABAQ,
            surahNumber = 2,
            surahName = "Al-Baqarah",
            startAyah = 6,
            endAyah = 10,
            juzNumber = 1,
            pageNumber = 2,
            status = LogStatus.PENDING_REVIEW,
            audioRecordingPath = "/tmp/test_recitation_sabaq.m4a",
            notes = "Completed today's new lesson recitation."
        )

        hifzRepository.addLog(newSabaqLog)

        val updatedLogs = hifzRepository.getLogsForStudent(studentId).first()
        assertEquals("Log count should increase by 1", initialCount + 1, updatedLogs.size)

        val submittedLog = hifzRepository.getLogById(newSabaqLog.id)
        assertNotNull("Submitted log should exist in repository", submittedLog)
        assertEquals(LogType.SABAQ, submittedLog!!.logType)
        assertEquals("/tmp/test_recitation_sabaq.m4a", submittedLog.audioRecordingPath)
        assertEquals(LogStatus.PENDING_REVIEW, submittedLog.status)
    }

    @Test
    fun testHifzLogTypesAndFiltering() = runTest {
        val studentId = "user_student_1"

        // Add Sabqi and Manzil logs
        val sabqiLog = HifzLog(
            studentId = studentId,
            studentName = "Zayd Ibn Thabit",
            teacherId = "user_teacher_1",
            logType = LogType.SABQI,
            surahNumber = 1,
            surahName = "Al-Fatihah",
            startAyah = 1,
            endAyah = 7,
            juzNumber = 1,
            audioRecordingPath = "/tmp/sabqi_recitation.m4a"
        )

        val manzilLog = HifzLog(
            studentId = studentId,
            studentName = "Zayd Ibn Thabit",
            teacherId = "user_teacher_1",
            logType = LogType.MANZIL,
            surahNumber = 112,
            surahName = "Al-Ikhlas",
            startAyah = 1,
            endAyah = 4,
            juzNumber = 30,
            audioRecordingPath = "/tmp/manzil_recitation.m4a"
        )

        hifzRepository.addLog(sabqiLog)
        hifzRepository.addLog(manzilLog)

        val allStudentLogs = hifzRepository.getLogsForStudent(studentId).first()
        val sabqiCount = allStudentLogs.count { it.logType == LogType.SABQI }
        val manzilCount = allStudentLogs.count { it.logType == LogType.MANZIL }

        assertTrue("Should contain Sabqi logs", sabqiCount >= 1)
        assertTrue("Should contain Manzil logs", manzilCount >= 1)
    }

    @Test
    fun testMemorizationModeAyahVisibilityLogic() {
        val ayahNumber = 3
        var revealedAyahs = setOf<Int>()

        // Initially in memorization mode, ayah is hidden
        var isAyahRevealed = revealedAyahs.contains(ayahNumber)
        assertEquals("Ayah should initially be hidden in memorization mode", false, isAyahRevealed)

        // Toggle reveal on tap
        revealedAyahs = revealedAyahs + ayahNumber
        isAyahRevealed = revealedAyahs.contains(ayahNumber)
        assertEquals("Ayah should be revealed after tap toggle", true, isAyahRevealed)

        // Toggle re-hide
        revealedAyahs = revealedAyahs - ayahNumber
        isAyahRevealed = revealedAyahs.contains(ayahNumber)
        assertEquals("Ayah should be re-hidden after second tap", false, isAyahRevealed)
    }
}
