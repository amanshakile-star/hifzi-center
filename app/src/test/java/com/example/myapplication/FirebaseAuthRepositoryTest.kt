package com.example.myapplication

import com.example.myapplication.data.database.HafziDatabase
import com.example.myapplication.data.database.entity.SyncQueueEntity
import com.example.myapplication.data.model.User
import com.example.myapplication.data.model.UserRole
import com.example.myapplication.data.repository.AuthSessionState
import com.example.myapplication.data.repository.FirebaseAuthRepository
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.UUID

class FirebaseAuthRepositoryTest {

    private lateinit var database: HafziDatabase
    private lateinit var firebaseAuthRepo: FirebaseAuthRepository

    @Before
    fun setUp() {
        database = TestInMemoryDatabase()
        firebaseAuthRepo = FirebaseAuthRepository(database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun testInitialStateIsUnauthenticated() = runTest {
        val freshRepo = FirebaseAuthRepository(database)
        assertNull("Initial authenticated user should be null", freshRepo.getCurrentUser())
        assertTrue("Initial session state should be Unauthenticated", freshRepo.sessionState.value is AuthSessionState.Unauthenticated)
    }

    @Test
    fun testPublicRegistrationBlocksNonStudentRoles() = runTest {
        val teacherUser = User(
            name = "Teacher Test",
            email = "teacher.test@hifztracker.com",
            role = UserRole.TEACHER
        )

        val teacherResult = firebaseAuthRepo.registerUser(teacherUser, "ValidPass@123")
        assertTrue("Public registration of TEACHER role MUST fail", teacherResult.isFailure)
        assertTrue(
            "Failure exception must be SecurityException",
            teacherResult.exceptionOrNull() is SecurityException
        )

        val managerUser = User(
            name = "Manager Test",
            email = "manager.test@hifztracker.com",
            role = UserRole.TEACHER_MANAGER
        )
        val managerResult = firebaseAuthRepo.registerUser(managerUser, "ValidPass@123")
        assertTrue("Public registration of TEACHER_MANAGER role MUST fail", managerResult.isFailure)
        assertTrue(
            "Failure exception must be SecurityException",
            managerResult.exceptionOrNull() is SecurityException
        )
    }

    @Test
    fun testLoginValidationRejectsEmptyCredentials() = runTest {
        val emptyEmail = firebaseAuthRepo.login("", "Password123")
        assertTrue("Login with blank email must fail", emptyEmail.isFailure)

        val emptyPass = firebaseAuthRepo.login("user@test.com", "")
        assertTrue("Login with blank password must fail", emptyPass.isFailure)
    }

    @Test
    fun testLogoutClearsSession() = runTest {
        firebaseAuthRepo.logout()
        assertNull(firebaseAuthRepo.getCurrentUser())
        assertTrue("Session state should be Unauthenticated after logout", firebaseAuthRepo.sessionState.value is AuthSessionState.Unauthenticated)
    }

    @Test
    fun testRejectCloudOperationWhenUnauthenticated() = runTest {
        val freshRepo = FirebaseAuthRepository(database)
        assertNull("getFirebaseIdToken should return null when unauthenticated", freshRepo.getFirebaseIdToken())
    }

    @Test
    fun testSyncQueueDaoOperations() = runTest {
        val syncQueueDao = database.syncQueueDao()

        val item1 = SyncQueueEntity(
            id = UUID.randomUUID().toString(),
            entityType = "ASSIGNMENT",
            entityId = "assign_001",
            operation = "INSERT",
            payloadJson = "{\"surahNumber\":36,\"status\":\"PENDING\"}",
            timestamp = System.currentTimeMillis(),
            retryCount = 0,
            status = "PENDING"
        )

        val item2 = SyncQueueEntity(
            id = UUID.randomUUID().toString(),
            entityType = "SUBMISSION",
            entityId = "sub_001",
            operation = "UPDATE",
            payloadJson = "{\"status\":\"SUBMITTED\"}",
            timestamp = System.currentTimeMillis() + 1000,
            retryCount = 0,
            status = "PENDING"
        )

        syncQueueDao.insertSyncItem(item1)
        syncQueueDao.insertSyncItem(item2)

        assertEquals(2, syncQueueDao.getSyncItemCount())

        val pending = syncQueueDao.getPendingSyncItems()
        assertEquals(2, pending.size)

        syncQueueDao.updateSyncItemStatus(item1.id, "SYNCED", 1)

        val pendingAfterUpdate = syncQueueDao.getPendingSyncItems()
        assertEquals(1, pendingAfterUpdate.size)
        assertEquals(item2.id, pendingAfterUpdate.first().id)

        syncQueueDao.deleteSyncItem(item2.id)
        assertEquals(1, syncQueueDao.getSyncItemCount())
    }
}
