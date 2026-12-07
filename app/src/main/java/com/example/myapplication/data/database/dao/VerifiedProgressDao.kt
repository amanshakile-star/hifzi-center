package com.example.myapplication.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.myapplication.data.database.entity.VerifiedProgressEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface VerifiedProgressDao {
    @Query("SELECT * FROM verified_progress WHERE studentId = :studentId")
    fun getVerifiedProgressForStudent(studentId: String): Flow<List<VerifiedProgressEntity>>

    @Query("SELECT * FROM verified_progress WHERE studentId = :studentId")
    suspend fun getVerifiedProgressListForStudent(studentId: String): List<VerifiedProgressEntity>

    @Query("SELECT * FROM verified_progress WHERE studentId = :studentId AND surahNumber = :surahNumber AND startAyah <= :startAyah AND endAyah >= :endAyah LIMIT 1")
    suspend fun getVerifiedPortion(studentId: String, surahNumber: Int, startAyah: Int, endAyah: Int): VerifiedProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVerifiedProgress(progress: VerifiedProgressEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVerifiedProgressList(progressList: List<VerifiedProgressEntity>)
}
