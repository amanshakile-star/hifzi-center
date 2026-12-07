package com.example.myapplication.data.repository

import com.example.myapplication.data.model.LoginHistoryRecord
import com.example.myapplication.data.model.StudentProfile
import com.example.myapplication.data.model.User
import com.example.myapplication.data.model.UserRole
import com.example.myapplication.data.source.MockData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map

interface UserRepository {
    val users: StateFlow<List<User>>
    fun getUsers(): Flow<List<User>>
    fun getUserById(id: String): User?
    fun getUsersByRole(role: UserRole): Flow<List<User>>
    fun getStudentsByTeacher(teacherId: String): Flow<List<User>>
    fun updateUser(user: User, performingUser: User? = null): Boolean
    fun assignStudentToTeacher(studentId: String, teacherId: String?, performingUser: User? = null): Boolean
    fun updateUserRole(userId: String, newRole: UserRole, performingUser: User? = null): Boolean
    fun updateStudentStatus(studentId: String, newStatus: String, performingUser: User? = null): Boolean
    fun updateStudentStatusResult(studentId: String, newStatus: String, performingUser: User? = null): Result<Unit> {
        val ok = updateStudentStatus(studentId, newStatus, performingUser)
        return if (ok) Result.success(Unit) else Result.failure(Exception("Failed to update student status to $newStatus"))
    }
    fun promoteToTeacher(userId: String, performingUser: User? = null): Boolean
    fun promoteToTeacherResult(userId: String, performingUser: User? = null): Result<Unit> {
        val ok = promoteToTeacher(userId, performingUser)
        return if (ok) Result.success(Unit) else Result.failure(Exception("Failed to promote user to Teacher"))
    }
    fun assignStudentToTeacherResult(studentId: String, teacherId: String?, performingUser: User? = null): Result<Unit> {
        val ok = assignStudentToTeacher(studentId, teacherId, performingUser)
        return if (ok) Result.success(Unit) else Result.failure(Exception("Failed to assign student to teacher"))
    }
    fun updateStudentTargets(
        studentId: String,
        targetSabaq: String,
        targetSabqi: String,
        targetManzil: String,
        performingUser: User? = null
    ): Result<Unit> {
        val targetUser = getUserById(studentId) ?: return Result.failure(IllegalArgumentException("Student not found"))
        val updatedProfile = (targetUser.studentProfile ?: StudentProfile()).copy(
            dailySabaqTarget = targetSabaq,
            dailySabqiTarget = targetSabqi,
            dailyManzilTarget = targetManzil
        )
        val ok = updateUser(targetUser.copy(studentProfile = updatedProfile), performingUser)
        return if (ok) Result.success(Unit) else Result.failure(Exception("Failed to update student targets"))
    }
    fun registerUserByAdmin(user: User, password: String, performingUser: User? = null): Result<User>
    suspend fun refreshUsers(): List<User> = emptyList()
    fun registerStudentByManager(
        name: String,
        email: String,
        password: String,
        phoneNumber: String = "",
        currentJuz: Int = 1,
        targetSabaq: String = "1 Page",
        targetSabqi: String = "0.5 Juz",
        targetManzil: String = "1 Juz",
        assignedGroup: String = "Group A",
        teacherId: String? = null,
        performingUser: User? = null
    ): Result<User>
    fun getLoginHistory(): Flow<List<LoginHistoryRecord>>
    fun addLoginHistory(record: LoginHistoryRecord)
    fun login(email: String): User?
}

class LocalUserRepository : UserRepository {

    private val _users = MutableStateFlow<List<User>>(MockData.usersList)
    override val users: StateFlow<List<User>> = _users.asStateFlow()

    private val _loginHistory = MutableStateFlow<List<LoginHistoryRecord>>(MockData.loginHistoryList)

    override fun getUsers(): Flow<List<User>> = _users

    override fun getUserById(id: String): User? {
        return _users.value.find { it.id == id }
    }

    override fun getUsersByRole(role: UserRole): Flow<List<User>> {
        return _users.map { list -> list.filter { it.role == role } }
    }

    override fun getStudentsByTeacher(teacherId: String): Flow<List<User>> {
        return _users.map { list ->
            list.filter { it.role == UserRole.STUDENT && it.assignedTeacherId == teacherId }
        }
    }

    override fun updateUser(user: User, performingUser: User?): Boolean {
        val currentList = _users.value.toMutableList()
        val index = currentList.indexOfFirst { it.id == user.id }
        if (index != -1) {
            currentList[index] = user
        } else {
            currentList.add(user)
        }
        _users.value = currentList
        return true
    }

    override fun assignStudentToTeacher(studentId: String, teacherId: String?, performingUser: User?): Boolean {
        val currentList = _users.value.toMutableList()
        val studentIndex = currentList.indexOfFirst { it.id == studentId && it.role == UserRole.STUDENT }
        if (studentIndex == -1) return false

        val oldTeacherId = currentList[studentIndex].assignedTeacherId
        val updatedStudent = currentList[studentIndex].copy(assignedTeacherId = teacherId)
        currentList[studentIndex] = updatedStudent

        if (oldTeacherId != null) {
            val oldTeacherIdx = currentList.indexOfFirst { it.id == oldTeacherId }
            if (oldTeacherIdx != -1) {
                val oldTeacher = currentList[oldTeacherIdx]
                val updatedIds = oldTeacher.studentIds.filter { it != studentId }
                currentList[oldTeacherIdx] = oldTeacher.copy(studentIds = updatedIds)
            }
        }

        if (teacherId != null) {
            val newTeacherIdx = currentList.indexOfFirst { it.id == teacherId }
            if (newTeacherIdx != -1) {
                val newTeacher = currentList[newTeacherIdx]
                if (!newTeacher.studentIds.contains(studentId)) {
                    val updatedIds = newTeacher.studentIds + studentId
                    currentList[newTeacherIdx] = newTeacher.copy(studentIds = updatedIds)
                }
            }
        }

        _users.value = currentList
        return true
    }

    override fun updateUserRole(userId: String, newRole: UserRole, performingUser: User?): Boolean {
        val currentList = _users.value.toMutableList()
        val index = currentList.indexOfFirst { it.id == userId }
        return if (index != -1) {
            currentList[index] = currentList[index].copy(role = newRole)
            _users.value = currentList
            true
        } else false
    }

    override fun updateStudentStatus(studentId: String, newStatus: String, performingUser: User?): Boolean {
        val currentList = _users.value.toMutableList()
        val index = currentList.indexOfFirst { it.id == studentId }
        return if (index != -1) {
            currentList[index] = currentList[index].copy(status = newStatus)
            _users.value = currentList
            true
        } else false
    }

    override fun promoteToTeacher(userId: String, performingUser: User?): Boolean {
        val currentList = _users.value.toMutableList()
        val index = currentList.indexOfFirst { it.id == userId }
        return if (index != -1) {
            currentList[index] = currentList[index].copy(
                role = UserRole.TEACHER,
                status = "ACTIVE",
                assignedTeacherId = null
            )
            _users.value = currentList
            true
        } else false
    }

    override fun registerUserByAdmin(user: User, password: String, performingUser: User?): Result<User> {
        val currentList = _users.value.toMutableList()
        if (currentList.any { it.email.equals(user.email, ignoreCase = true) }) {
            return Result.failure(IllegalArgumentException("User exists"))
        }
        currentList.add(user)
        _users.value = currentList
        return Result.success(user)
    }

    override suspend fun refreshUsers(): List<User> = _users.value

    override fun registerStudentByManager(
        name: String,
        email: String,
        password: String,
        phoneNumber: String,
        currentJuz: Int,
        targetSabaq: String,
        targetSabqi: String,
        targetManzil: String,
        assignedGroup: String,
        teacherId: String?,
        performingUser: User?
    ): Result<User> {
        val currentList = _users.value.toMutableList()
        if (currentList.any { it.email.equals(email, ignoreCase = true) }) {
            return Result.failure(IllegalArgumentException("Student with email $email already exists"))
        }

        // Automatic load-balancing if teacherId is null or blank
        val resolvedTeacherId = if (!teacherId.isNullOrBlank()) {
            teacherId
        } else {
            val teachers = currentList.filter { it.role == UserRole.TEACHER && it.status.equals("ACTIVE", ignoreCase = true) }
            teachers.minByOrNull { t -> currentList.count { it.assignedTeacherId == t.id } }?.id
        }

        val studentId = "student_${java.util.UUID.randomUUID().toString().take(8)}"
        val student = User(
            id = studentId,
            name = name.trim(),
            email = email.trim(),
            role = UserRole.STUDENT,
            status = "ACTIVE",
            phoneNumber = phoneNumber.trim(),
            assignedTeacherId = resolvedTeacherId,
            studentProfile = StudentProfile(
                currentJuz = currentJuz,
                dailySabaqTarget = targetSabaq,
                dailySabqiTarget = targetSabqi,
                dailyManzilTarget = targetManzil,
                assignedGroup = assignedGroup
            )
        )
        currentList.add(student)
        _users.value = currentList
        return Result.success(student)
    }

    override fun getLoginHistory(): Flow<List<LoginHistoryRecord>> = _loginHistory

    override fun addLoginHistory(record: LoginHistoryRecord) {
        val current = _loginHistory.value.toMutableList()
        current.add(0, record)
        _loginHistory.value = current
    }

    override fun login(email: String): User? {
        val foundUser = _users.value.find { it.email.equals(email, ignoreCase = true) }
            ?: _users.value.firstOrNull()

        if (foundUser != null) {
            addLoginHistory(
                LoginHistoryRecord(
                    userId = foundUser.id,
                    userName = foundUser.name,
                    role = foundUser.role,
                    loginTimestamp = System.currentTimeMillis()
                )
            )
        }
        return foundUser
    }
}
