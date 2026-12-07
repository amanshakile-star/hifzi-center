package com.example.myapplication

import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.myapplication.data.database.HafziDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.lang.reflect.InvocationHandler
import java.lang.reflect.Proxy
import java.sql.Connection
import java.sql.DriverManager

class RoomDatabaseMigration1To2Test {

    @Test
    fun testMigration1To2PreservesPreExistingRecords() {
        val tempFile = File.createTempFile("hafzi_migration_test_", ".db")
        tempFile.deleteOnExit()

        // 1. Create Version 1 SQLite database & insert sample records
        DriverManager.getConnection("jdbc:sqlite:${tempFile.absolutePath}").use { conn ->
            val stmt = conn.createStatement()

            // DDL for Version 1 tables
            stmt.execute("""
                CREATE TABLE IF NOT EXISTS `users` (
                    `id` TEXT NOT NULL,
                    `email` TEXT NOT NULL,
                    `passwordHash` TEXT NOT NULL,
                    `salt` TEXT NOT NULL,
                    `name` TEXT NOT NULL,
                    `role` TEXT NOT NULL,
                    `teacherId` TEXT,
                    `status` TEXT NOT NULL,
                    `phoneNumber` TEXT NOT NULL,
                    `avatarUrl` TEXT NOT NULL,
                    `studentIdsJson` TEXT NOT NULL,
                    `requiresPasswordChange` INTEGER NOT NULL,
                    PRIMARY KEY(`id`)
                )
            """.trimIndent())

            stmt.execute("""
                CREATE TABLE IF NOT EXISTS `student_profiles` (
                    `userId` TEXT NOT NULL,
                    `assignedTeacherId` TEXT,
                    `targetSabaq` INTEGER NOT NULL,
                    `targetSabqi` INTEGER NOT NULL,
                    `targetManzil` INTEGER NOT NULL,
                    `currentJuz` INTEGER NOT NULL,
                    `currentSurahNumber` INTEGER NOT NULL,
                    `currentAyahNumber` INTEGER NOT NULL,
                    `assignedGroup` TEXT NOT NULL,
                    `totalAyahsMemorized` INTEGER NOT NULL,
                    `totalSurahsCompleted` INTEGER NOT NULL,
                    `hifzStartDate` TEXT,
                    `targetCompletionDate` TEXT,
                    PRIMARY KEY(`userId`)
                )
            """.trimIndent())

            stmt.execute("""
                CREATE TABLE IF NOT EXISTS `assignments` (
                    `id` TEXT NOT NULL,
                    `studentId` TEXT NOT NULL,
                    `teacherId` TEXT NOT NULL,
                    `surahNumber` INTEGER NOT NULL,
                    `surahName` TEXT NOT NULL,
                    `startAyah` INTEGER NOT NULL,
                    `endAyah` INTEGER NOT NULL,
                    `logType` TEXT NOT NULL,
                    `createdTimestamp` INTEGER NOT NULL,
                    `dueDateTimestamp` INTEGER,
                    `status` TEXT NOT NULL,
                    `notes` TEXT NOT NULL,
                    `submissionTimestamp` INTEGER,
                    `audioRecordingPath` TEXT,
                    `studentNotes` TEXT NOT NULL,
                    `reviewedTimestamp` INTEGER,
                    `teacherReviewNotes` TEXT NOT NULL,
                    PRIMARY KEY(`id`)
                )
            """.trimIndent())

            // Set DB version to 1
            stmt.execute("PRAGMA user_version = 1;")

            // Insert sample version 1 user record
            stmt.execute("""
                INSERT INTO `users` (`id`, `email`, `passwordHash`, `salt`, `name`, `role`, `teacherId`, `status`, `phoneNumber`, `avatarUrl`, `studentIdsJson`, `requiresPasswordChange`)
                VALUES ('usr_v1_001', 'student_v1@hifz.com', 'hash_v1', 'salt_v1', 'Version1 Student', 'STUDENT', 'teacher_001', 'ACTIVE', '+1234567890', '', '[]', 0);
            """.trimIndent())

            // Insert sample version 1 student profile
            stmt.execute("""
                INSERT INTO `student_profiles` (`userId`, `assignedTeacherId`, `targetSabaq`, `targetSabqi`, `targetManzil`, `currentJuz`, `currentSurahNumber`, `currentAyahNumber`, `assignedGroup`, `totalAyahsMemorized`, `totalSurahsCompleted`, `hifzStartDate`, `targetCompletionDate`)
                VALUES ('usr_v1_001', 'teacher_001', 1, 5, 20, 3, 36, 1, 'Group A', 150, 2, '2025-01-01', '2026-01-01');
            """.trimIndent())

            // Insert sample version 1 assignment
            stmt.execute("""
                INSERT INTO `assignments` (`id`, `studentId`, `teacherId`, `surahNumber`, `surahName`, `startAyah`, `endAyah`, `logType`, `createdTimestamp`, `dueDateTimestamp`, `status`, `notes`, `submissionTimestamp`, `audioRecordingPath`, `studentNotes`, `reviewedTimestamp`, `teacherReviewNotes`)
                VALUES ('assign_v1_001', 'usr_v1_001', 'teacher_001', 36, 'Yaseen', 1, 10, 'SABAQ', 1700000000000, 1700086400000, 'SUBMITTED', 'Initial assignment', NULL, NULL, '', NULL, '');
            """.trimIndent())
        }

        // 2. Run MIGRATION_1_2 on the database
        DriverManager.getConnection("jdbc:sqlite:${tempFile.absolutePath}").use { conn ->
            val mockDb = createSupportSQLiteDatabaseProxy(conn)
            HafziDatabase.MIGRATION_1_2.migrate(mockDb)

            // Update user_version to 2
            conn.createStatement().execute("PRAGMA user_version = 2;")
        }

        // 3. Read back version 2 database and assert pre-existing records survive intact
        DriverManager.getConnection("jdbc:sqlite:${tempFile.absolutePath}").use { conn ->
            val stmt = conn.createStatement()

            // Verify user_version is 2
            val rsVersion = stmt.executeQuery("PRAGMA user_version;")
            assertTrue(rsVersion.next())
            assertEquals(2, rsVersion.getInt(1))

            // Verify sync_queue table was created by migration
            val rsSyncTable = stmt.executeQuery("SELECT name FROM sqlite_master WHERE type='table' AND name='sync_queue';")
            assertTrue("sync_queue table must exist after migration", rsSyncTable.next())

            // Assert user record survived migration intact
            val rsUser = stmt.executeQuery("SELECT * FROM users WHERE id = 'usr_v1_001';")
            assertTrue("User record must survive migration", rsUser.next())
            assertEquals("student_v1@hifz.com", rsUser.getString("email"))
            assertEquals("Version1 Student", rsUser.getString("name"))
            assertEquals("STUDENT", rsUser.getString("role"))

            // Assert student_profile survived migration intact
            val rsProfile = stmt.executeQuery("SELECT * FROM student_profiles WHERE userId = 'usr_v1_001';")
            assertTrue("Student profile must survive migration", rsProfile.next())
            assertEquals(36, rsProfile.getInt("currentSurahNumber"))
            assertEquals(150, rsProfile.getInt("totalAyahsMemorized"))

            // Assert assignment survived migration intact
            val rsAssign = stmt.executeQuery("SELECT * FROM assignments WHERE id = 'assign_v1_001';")
            assertTrue("Assignment must survive migration", rsAssign.next())
            assertEquals("Yaseen", rsAssign.getString("surahName"))
            assertEquals(36, rsAssign.getInt("surahNumber"))
            assertEquals(10, rsAssign.getInt("endAyah"))
            assertEquals("SUBMITTED", rsAssign.getString("status"))
        }

        tempFile.delete()
    }

    private fun createSupportSQLiteDatabaseProxy(conn: Connection): SupportSQLiteDatabase {
        val handler = InvocationHandler { _, method, args ->
            when (method.name) {
                "execSQL" -> {
                    val sql = args[0] as String
                    if (args.size > 1 && args[1] != null) {
                        val bindArgs = args[1] as Array<*>
                        conn.prepareStatement(sql).use { pstmt ->
                            bindArgs.forEachIndexed { index, arg ->
                                pstmt.setObject(index + 1, arg)
                            }
                            pstmt.execute()
                        }
                    } else {
                        conn.createStatement().use { stmt ->
                            stmt.execute(sql)
                        }
                    }
                    null
                }
                "isOpen" -> !conn.isClosed
                "isReadOnly" -> false
                "getVersion" -> 1
                else -> null
            }
        }
        return Proxy.newProxyInstance(
            SupportSQLiteDatabase::class.java.classLoader,
            arrayOf(SupportSQLiteDatabase::class.java),
            handler
        ) as SupportSQLiteDatabase
    }
}
