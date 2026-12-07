package com.example.myapplication.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.myapplication.data.database.entity.RevisionScheduleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RevisionScheduleDao {
    @Query("SELECT * FROM revision_schedules ORDER BY scheduleDate DESC")
    fun getAllSchedules(): Flow<List<RevisionScheduleEntity>>

    @Query("SELECT * FROM revision_schedules WHERE studentId = :studentId ORDER BY scheduleDate DESC LIMIT 1")
    fun getScheduleForStudent(studentId: String): Flow<RevisionScheduleEntity?>

    @Query("SELECT * FROM revision_schedules WHERE studentId = :studentId ORDER BY scheduleDate DESC LIMIT 1")
    suspend fun getScheduleForStudentOnce(studentId: String): RevisionScheduleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSchedule(schedule: RevisionScheduleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSchedules(schedules: List<RevisionScheduleEntity>)

    @Update
    suspend fun updateSchedule(schedule: RevisionScheduleEntity)
}
