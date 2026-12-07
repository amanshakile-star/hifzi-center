package com.example.myapplication.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.myapplication.data.database.dao.AssignmentDao
import com.example.myapplication.data.database.dao.AuditLogDao
import com.example.myapplication.data.database.dao.HifzLogDao
import com.example.myapplication.data.database.dao.MistakeRecordDao
import com.example.myapplication.data.database.dao.RevisionScheduleDao
import com.example.myapplication.data.database.dao.StudentProfileDao
import com.example.myapplication.data.database.dao.SubmissionDao
import com.example.myapplication.data.database.dao.SyncQueueDao
import com.example.myapplication.data.database.dao.TeacherReviewDao
import com.example.myapplication.data.database.dao.UserDao
import com.example.myapplication.data.database.dao.VerifiedProgressDao
import com.example.myapplication.data.database.entity.AssignmentEntity
import com.example.myapplication.data.database.entity.AuditLogEntity
import com.example.myapplication.data.database.entity.HifzLogEntity
import com.example.myapplication.data.database.entity.MistakeRecordEntity
import com.example.myapplication.data.database.entity.RevisionScheduleEntity
import com.example.myapplication.data.database.entity.StudentProfileEntity
import com.example.myapplication.data.database.entity.SubmissionEntity
import com.example.myapplication.data.database.entity.SyncQueueEntity
import com.example.myapplication.data.database.entity.TeacherReviewEntity
import com.example.myapplication.data.database.entity.UserEntity
import com.example.myapplication.data.database.entity.VerifiedProgressEntity

@Database(
    entities = [
        UserEntity::class,
        StudentProfileEntity::class,
        AssignmentEntity::class,
        SubmissionEntity::class,
        TeacherReviewEntity::class,
        MistakeRecordEntity::class,
        VerifiedProgressEntity::class,
        AuditLogEntity::class,
        HifzLogEntity::class,
        RevisionScheduleEntity::class,
        SyncQueueEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class HafziDatabase : RoomDatabase() {

    abstract fun userDao(): UserDao
    abstract fun studentProfileDao(): StudentProfileDao
    abstract fun assignmentDao(): AssignmentDao
    abstract fun submissionDao(): SubmissionDao
    abstract fun teacherReviewDao(): TeacherReviewDao
    abstract fun mistakeRecordDao(): MistakeRecordDao
    abstract fun verifiedProgressDao(): VerifiedProgressDao
    abstract fun auditLogDao(): AuditLogDao
    abstract fun hifzLogDao(): HifzLogDao
    abstract fun revisionScheduleDao(): RevisionScheduleDao
    abstract fun syncQueueDao(): SyncQueueDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `sync_queue` (
                        `id` TEXT NOT NULL,
                        `entityType` TEXT NOT NULL,
                        `entityId` TEXT NOT NULL,
                        `operation` TEXT NOT NULL,
                        `payloadJson` TEXT NOT NULL,
                        `timestamp` INTEGER NOT NULL,
                        `retryCount` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        @Volatile
        private var INSTANCE: HafziDatabase? = null

        fun getInstance(context: Context): HafziDatabase {
            return INSTANCE ?: synchronized(this) {
                val appContext = context.applicationContext ?: context
                val instance = Room.databaseBuilder(
                    appContext,
                    HafziDatabase::class.java,
                    "hafzi_center_database.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }

        fun getInMemoryDatabase(context: Context): HafziDatabase {
            val appContext = context.applicationContext ?: context
            return Room.inMemoryDatabaseBuilder(
                appContext,
                HafziDatabase::class.java
            )
                .allowMainThreadQueries()
                .build()
        }
    }
}
