package com.example.myapplication

import com.example.myapplication.data.model.AppNotification
import com.example.myapplication.data.model.NotificationType
import com.example.myapplication.data.model.PrivateGoalType
import com.example.myapplication.data.model.PrivateStudentTask
import com.example.myapplication.data.repository.LocalNotificationRepository
import com.example.myapplication.data.repository.LocalPrivateTaskRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NotificationAndPrivateTaskTest {

    @Test
    fun `notification repository delivers recipient-scoped alerts and marks read`() = runTest {
        val repo = LocalNotificationRepository()

        repo.sendNotification(
            AppNotification(
                id = "n1",
                recipientId = "student_1",
                senderId = "teacher_1",
                senderName = "Ustadh Ahmad",
                type = NotificationType.LESSON_UPDATED,
                title = "Lesson Limits Updated",
                message = "New Sabaq: Al-Baqarah 1-10"
            )
        )
        repo.sendNotification(
            AppNotification(
                id = "n2",
                recipientId = "student_2",
                senderId = "teacher_1",
                senderName = "Ustadh Ahmad",
                type = NotificationType.ASSIGNMENT_CREATED,
                title = "New Assignment",
                message = "Al-Mulk 1-5"
            )
        )

        val student1Notifs = repo.observeNotifications("student_1").first()
        assertEquals(1, student1Notifs.size)
        assertFalse(student1Notifs.first().isRead)

        repo.markAsRead("n1")
        val afterRead = repo.observeNotifications("student_1").first()
        assertTrue(afterRead.first().isRead)

        // Student 2 remained untouched
        val student2Notifs = repo.observeNotifications("student_2").first()
        assertFalse(student2Notifs.first().isRead)
    }

    @Test
    fun `private student tasks isolate per student and auto-complete on reaching target sessions`() = runTest {
        val repo = LocalPrivateTaskRepository()

        val task1 = PrivateStudentTask(
            id = "pt_1",
            studentId = "student_1",
            title = "Nightly Al-Mulk Reading",
            goalType = PrivateGoalType.READING,
            surahNumber = 67,
            surahName = "Al-Mulk",
            startAyah = 1,
            endAyah = 30,
            targetSessions = 2,
            completedSessions = 0
        )
        val task2 = PrivateStudentTask(
            id = "pt_2",
            studentId = "student_2",
            title = "Other Student Task",
            goalType = PrivateGoalType.MEMORIZATION,
            surahNumber = 78,
            surahName = "An-Naba",
            startAyah = 1,
            endAyah = 10,
            targetSessions = 3
        )

        assertTrue(repo.createTask(task1).isSuccess)
        assertTrue(repo.createTask(task2).isSuccess)

        val s1Initial = repo.observeTasks("student_1").first()
        assertEquals(1, s1Initial.size)
        assertEquals("pt_1", s1Initial.first().id)

        repo.incrementSession("student_1", s1Initial.first())
        val s1AfterOne = repo.observeTasks("student_1").first().first()
        assertEquals(1, s1AfterOne.completedSessions)
        assertFalse(s1AfterOne.isCompleted)

        repo.incrementSession("student_1", s1AfterOne)
        val s1AfterTwo = repo.observeTasks("student_1").first().first()
        assertEquals(2, s1AfterTwo.completedSessions)
        assertTrue(s1AfterTwo.isCompleted)

        repo.deleteTask("student_1", "pt_1")
        assertTrue(repo.observeTasks("student_1").first().isEmpty())
        assertEquals(1, repo.observeTasks("student_2").first().size)
    }
}

