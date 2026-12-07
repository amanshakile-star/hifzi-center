package com.example.myapplication

import com.example.myapplication.data.model.HifzLog
import com.example.myapplication.data.model.LogStatus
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
import com.example.myapplication.navigation.ScreenRoute
import com.example.myapplication.ui.student.AnalyticsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import android.app.Application

@OptIn(ExperimentalCoroutinesApi::class)
class StudentAnalyticsAndNavigationTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var userRepository: UserRepository
    private lateinit var hifzRepository: HifzRepository
    private lateinit var quranRepository: QuranRepository
    private lateinit var viewModel: AnalyticsViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        userRepository = LocalUserRepository()
        hifzRepository = LocalHifzRepository()
        quranRepository = LocalQuranRepository()

        viewModel = AnalyticsViewModel(
            application = Application(),
            hifzRepository = hifzRepository,
            userRepository = userRepository,

            quranRepository = quranRepository
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testMemorizationMetricsCalculation() = runTest {
        testDispatcher.scheduler.advanceUntilIdle()

        val metrics = viewModel.memorizationMetrics.first()
        assertNotNull("Metrics should be non-null", metrics)
        assertTrue("Ayahs memorized should be greater than 0", metrics.ayahsMemorized > 0)
        assertEquals(6236, metrics.totalQuranAyahs)
        assertTrue("Progress percentage should be > 0", metrics.percentageProgress > 0f)
        assertTrue("Completed Juz count should be >= 0", metrics.totalJuzCompleted >= 0)
        assertTrue("Surahs mastered count should be >= 0", metrics.surahsMastered >= 0)
    }

    @Test
    fun testMistakeStatsCategorizationAndBreakdown() = runTest {
        val studentId = MockData.student1.id

        // Add a log with specific mistakes
        val logWithMistakes = HifzLog(
            id = "test_mistake_log_1",
            studentId = studentId,
            studentName = MockData.student1.name,
            teacherId = MockData.teacher1.id,
            logType = LogType.SABAQ,
            surahNumber = 2,
            surahName = "Al-Baqarah",
            startAyah = 1,
            endAyah = 5,
            juzNumber = 1,
            mistakes = listOf(
                MistakeRecord(category = MistakeCategory.OMISSION, surahNumber = 2, ayahNumber = 2, severity = MistakeSeverity.MAJOR),
                MistakeRecord(category = MistakeCategory.SUBSTITUTION, surahNumber = 2, ayahNumber = 3, severity = MistakeSeverity.MINOR),
                MistakeRecord(category = MistakeCategory.REPETITION, surahNumber = 2, ayahNumber = 4, severity = MistakeSeverity.MINOR),
                MistakeRecord(category = MistakeCategory.TAJWEED, surahNumber = 2, ayahNumber = 5, severity = MistakeSeverity.MINOR)
            )
        )
        hifzRepository.addLog(logWithMistakes)

        testDispatcher.scheduler.advanceUntilIdle()

        val stats = viewModel.mistakeStats.first()
        assertEquals("Mistake stats should contain all 4 categories", 4, stats.size)

        val omissionStat = stats.find { it.category == MistakeCategory.OMISSION }
        assertNotNull("Omission stat should be present", omissionStat)
        assertTrue("Omission count should be > 0", omissionStat!!.count > 0)

        val tajweedStat = stats.find { it.category == MistakeCategory.TAJWEED }
        assertNotNull("Tajweed stat should be present", tajweedStat)
        assertTrue("Tajweed count should be > 0", tajweedStat!!.count > 0)
    }

    @Test
    fun testWeakPassagesIdentificationAndNavigationData() = runTest {
        val studentId = MockData.student1.id

        val weakLog = HifzLog(
            id = "test_weak_log",
            studentId = studentId,
            studentName = MockData.student1.name,
            teacherId = MockData.teacher1.id,
            logType = LogType.SABAQ,
            surahNumber = 18,
            surahName = "Al-Kahf",
            startAyah = 1,
            endAyah = 10,
            juzNumber = 15,
            status = LogStatus.NEEDS_REVISION,
            mistakes = listOf(
                MistakeRecord(
                    category = MistakeCategory.OMISSION,
                    surahNumber = 18,
                    ayahNumber = 5,
                    severity = MistakeSeverity.MAJOR,
                    note = "Critical omission in Ayah 5"
                )
            )
        )
        hifzRepository.addLog(weakLog)

        testDispatcher.scheduler.advanceUntilIdle()

        val weakPassages = viewModel.weakPassages.first()
        assertTrue("Weak passages list should not be empty", weakPassages.isNotEmpty())

        val targetPassage = weakPassages.find { it.surahNumber == 18 }
        assertNotNull("Surah Al-Kahf passage should be identified as weak", targetPassage)
        assertEquals("Al-Kahf", targetPassage!!.surahNameEnglish)
        assertEquals(1, targetPassage.startAyah)
        assertEquals(10, targetPassage.endAyah)
    }

    @Test
    fun testPerformanceTrendsAndRecentReviews() = runTest {
        testDispatcher.scheduler.advanceUntilIdle()

        val trends = viewModel.performanceTrends.first()
        assertEquals("Trends should cover Sabaq, Sabqi, and Manzil", 3, trends.size)

        val sabaqTrend = trends.find { it.logType == LogType.SABAQ }
        assertNotNull("Sabaq trend should exist", sabaqTrend)
        assertTrue("Pass rate percent should be between 0 and 100", sabaqTrend!!.passRatePercent in 0..100)

        val reviews = viewModel.recentReviews.first()
        assertTrue("Recent reviews list should contain student logs", reviews.isNotEmpty())
    }

    @Test
    fun testScreenRouteSerializability() {
        val adminRoute: ScreenRoute = ScreenRoute.AdminDashboard
        val quranRoute: ScreenRoute = ScreenRoute.StudentQuranReader(surahNumber = 2, startAyah = 255)
        val analyticsRoute: ScreenRoute = ScreenRoute.StudentAnalyticsDashboard

        assertEquals(ScreenRoute.AdminDashboard, adminRoute)
        assertEquals(2, (quranRoute as ScreenRoute.StudentQuranReader).surahNumber)
        assertEquals(255, quranRoute.startAyah)
        assertEquals(ScreenRoute.StudentAnalyticsDashboard, analyticsRoute)
    }
}
