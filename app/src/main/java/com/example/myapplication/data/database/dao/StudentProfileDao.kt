package com.example.myapplication.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.myapplication.data.database.entity.StudentProfileEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface StudentProfileDao {
    @Query("SELECT * FROM student_profiles WHERE userId = :userId LIMIT 1")
    suspend fun getProfileByUserId(userId: String): StudentProfileEntity?

    @Query("SELECT * FROM student_profiles WHERE userId = :userId LIMIT 1")
    fun getProfileFlowByUserId(userId: String): Flow<StudentProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfile(profile: StudentProfileEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfiles(profiles: List<StudentProfileEntity>)

    @Update
    suspend fun updateProfile(profile: StudentProfileEntity)
}
