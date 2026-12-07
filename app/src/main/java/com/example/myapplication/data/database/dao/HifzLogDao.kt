package com.example.myapplication.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.myapplication.data.database.entity.HifzLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface HifzLogDao {
    @Query("SELECT * FROM hifz_logs ORDER BY date DESC")
    fun getAllLogs(): Flow<List<HifzLogEntity>>

    @Query("SELECT * FROM hifz_logs ORDER BY date DESC")
    suspend fun getAllLogsList(): List<HifzLogEntity>

    @Query("SELECT * FROM hifz_logs WHERE id = :id LIMIT 1")
    suspend fun getLogById(id: String): HifzLogEntity?

    @Query("SELECT * FROM hifz_logs WHERE studentId = :studentId ORDER BY date DESC")
    fun getLogsForStudent(studentId: String): Flow<List<HifzLogEntity>>

    @Query("SELECT * FROM hifz_logs WHERE studentId = :studentId ORDER BY date DESC")
    suspend fun getLogsListForStudent(studentId: String): List<HifzLogEntity>

    @Query("SELECT * FROM hifz_logs WHERE teacherId = :teacherId ORDER BY date DESC")
    fun getLogsForTeacher(teacherId: String): Flow<List<HifzLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: HifzLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLogs(logs: List<HifzLogEntity>)

    @Update
    suspend fun updateLog(log: HifzLogEntity)

    @Query("DELETE FROM hifz_logs WHERE id = :id")
    suspend fun deleteLog(id: String)
}
