package com.example.myapplication.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.myapplication.data.database.entity.AssignmentEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AssignmentDao {
    @Query("SELECT * FROM assignments ORDER BY createdTimestamp DESC")
    fun getAllAssignments(): Flow<List<AssignmentEntity>>

    @Query("SELECT * FROM assignments ORDER BY createdTimestamp DESC")
    suspend fun getAllAssignmentsList(): List<AssignmentEntity>

    @Query("SELECT * FROM assignments WHERE id = :id LIMIT 1")
    suspend fun getAssignmentById(id: String): AssignmentEntity?

    @Query("SELECT * FROM assignments WHERE studentId = :studentId ORDER BY createdTimestamp DESC")
    fun getAssignmentsForStudent(studentId: String): Flow<List<AssignmentEntity>>

    @Query("SELECT * FROM assignments WHERE studentId = :studentId ORDER BY createdTimestamp DESC")
    suspend fun getAssignmentsListForStudent(studentId: String): List<AssignmentEntity>

    @Query("SELECT * FROM assignments WHERE teacherId = :teacherId ORDER BY createdTimestamp DESC")
    fun getAssignmentsForTeacher(teacherId: String): Flow<List<AssignmentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAssignment(assignment: AssignmentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAssignments(assignments: List<AssignmentEntity>)

    @Update
    suspend fun updateAssignment(assignment: AssignmentEntity)

    @Query("DELETE FROM assignments WHERE id = :id")
    suspend fun deleteAssignment(id: String)
}
