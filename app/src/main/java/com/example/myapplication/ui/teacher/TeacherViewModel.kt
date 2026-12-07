package com.example.myapplication.ui.teacher

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.audio.AudioRecordPlayerHelper
import com.example.myapplication.audio.PlaybackState
import com.example.myapplication.data.model.AppNotification
import com.example.myapplication.data.model.AssignmentStatus
import com.example.myapplication.data.model.Ayah
import com.example.myapplication.data.model.HifzGrade
import com.example.myapplication.data.model.HifzLog
import com.example.myapplication.data.model.LogStatus
import com.example.myapplication.data.model.LogType
import com.example.myapplication.data.model.MistakeCategory
import com.example.myapplication.data.model.MistakeRecord
import com.example.myapplication.data.model.MistakeSeverity
import com.example.myapplication.data.model.NotificationType
import com.example.myapplication.data.model.Portion
import com.example.myapplication.data.model.RevisionSchedule
import com.example.myapplication.data.model.Surah
import com.example.myapplication.data.database.HafziDatabase
import com.example.myapplication.data.model.TeacherAssignment
import com.example.myapplication.data.model.TeacherAssignmentFilter
import com.example.myapplication.data.model.TeacherReview
import com.example.myapplication.data.model.User
import com.example.myapplication.data.model.UserRole
import com.example.myapplication.data.repository.AuthRepository
import com.example.myapplication.data.repository.FirebaseAuthRepository
import com.example.myapplication.data.repository.FirestoreHifziRepository
import com.example.myapplication.data.repository.FirestoreNotificationRepository
import com.example.myapplication.data.repository.FirestoreUserRepository
import com.example.myapplication.data.repository.HifzRepository
import com.example.myapplication.data.repository.LocalQuranRepository
import com.example.myapplication.data.repository.NotificationRepository
import com.example.myapplication.data.repository.QuranRepository
import com.example.myapplication.data.repository.UserRepository
import com.example.myapplication.data.source.MockData
import com.example.myapplication.data.source.QuranCanonicalData
import com.example.myapplication.data.source.QuranRangeValidator
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

class TeacherViewModel @JvmOverloads constructor(
    application: Application,
    private val authRepository: AuthRepository = FirebaseAuthRepository(),
    private val userRepository: UserRepository = FirestoreUserRepository(authRepository = authRepository),
    private val hifzRepository: HifzRepository = FirestoreHifziRepository(userRepository = userRepository, authRepository = authRepository),
    private val quranRepository: QuranRepository = LocalQuranRepository(),
    private val notificationRepository: NotificationRepository = FirestoreNotificationRepository()
) : AndroidViewModel(application) {

    val audioHelper = AudioRecordPlayerHelper(application.applicationContext)

    // Current Teacher User
    private val _currentTeacher = MutableStateFlow<User>(MockData.teacher1)
    val currentTeacher: StateFlow<User> = _currentTeacher.asStateFlow()

    // Submissions Filter State
    private val _selectedStatusFilter = MutableStateFlow("ALL") // ALL, PENDING, PASSED, REVISION, OVERDUE, RECENTLY_COMPLETED
    val selectedStatusFilter: StateFlow<String> = _selectedStatusFilter.asStateFlow()

    private val _selectedTypeFilter = MutableStateFlow("ALL") // ALL, SABAQ, SABQI, MANZIL
    val selectedTypeFilter: StateFlow<String> = _selectedTypeFilter.asStateFlow()

    // Filtered assignments for current teacher
    val teacherAssignments: StateFlow<List<TeacherAssignment>> = combine(
        _currentTeacher.flatMapLatest { teacher ->
            if (teacher.role == UserRole.TEACHER_MANAGER) {
                hifzRepository.getAllAssignments()
            } else {
                hifzRepository.getAssignmentsForTeacher(teacher.id)
            }
        },
        _currentTeacher,
        _selectedStatusFilter,
        _selectedTypeFilter
    ) { assignments, teacher, statusFilter, typeFilter ->
        assignments.filter { assign ->
            val matchesTeacher = assign.teacherId == teacher.id || teacher.role == UserRole.TEACHER_MANAGER || teacher.studentIds.contains(assign.studentId)
            val matchesStatus = when (statusFilter) {
                "PENDING" -> assign.status == AssignmentStatus.SUBMITTED || assign.status == AssignmentStatus.UNDER_REVIEW
                "PASSED", "APPROVED" -> assign.status == AssignmentStatus.APPROVED
                "REVISION" -> assign.status == AssignmentStatus.REVISION_REQUESTED
                "OVERDUE" -> assign.isOverdue
                else -> true
            }
            val matchesType = when (typeFilter) {
                "SABAQ" -> assign.logType == LogType.SABAQ
                "SABQI" -> assign.logType == LogType.SABQI
                "MANZIL" -> assign.logType == LogType.MANZIL
                else -> true
            }
            matchesTeacher && matchesStatus && matchesType
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Filtered logs for current teacher
    val teacherSubmissions: StateFlow<List<HifzLog>> = combine(
        _currentTeacher.flatMapLatest { teacher ->
            if (teacher.role == UserRole.TEACHER_MANAGER) {
                hifzRepository.getAllLogs()
            } else {
                hifzRepository.getLogsForTeacher(teacher.id)
            }
        },
        _currentTeacher,
        _selectedStatusFilter,
        _selectedTypeFilter
    ) { logs, teacher, statusFilter, typeFilter ->
        logs.filter { log ->
            val matchesTeacher = log.teacherId == teacher.id || teacher.role == UserRole.TEACHER_MANAGER
            val matchesStatus = when (statusFilter) {
                "PENDING" -> log.status == LogStatus.PENDING_REVIEW
                "PASSED" -> log.status == LogStatus.PASSED
                "REVISION" -> log.status == LogStatus.NEEDS_REVISION || log.status == LogStatus.REPEAT
                else -> true
            }
            val matchesType = when (typeFilter) {
                "SABAQ" -> log.logType == LogType.SABAQ
                "SABQI" -> log.logType == LogType.SABQI
                "MANZIL" -> log.logType == LogType.MANZIL
                else -> true
            }
            matchesTeacher && matchesStatus && matchesType
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pendingCount: StateFlow<Int> = combine(teacherAssignments, teacherSubmissions) { assignments, logs ->
        assignments.count { it.status == AssignmentStatus.SUBMITTED || it.status == AssignmentStatus.UNDER_REVIEW } +
                logs.count { it.status == LogStatus.PENDING_REVIEW }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // --- EVALUATION WORKSPACE STATE ---

    private val _selectedAssignment = MutableStateFlow<TeacherAssignment?>(null)
    val selectedAssignment: StateFlow<TeacherAssignment?> = _selectedAssignment.asStateFlow()

    private val _selectedLog = MutableStateFlow<HifzLog?>(null)
    val selectedLog: StateFlow<HifzLog?> = _selectedLog.asStateFlow()

    private val _evaluatedAyahs = MutableStateFlow<List<Ayah>>(emptyList())
    val evaluatedAyahs: StateFlow<List<Ayah>> = _evaluatedAyahs.asStateFlow()

    private val _workingMistakes = MutableStateFlow<List<MistakeRecord>>(emptyList())
    val workingMistakes: StateFlow<List<MistakeRecord>> = _workingMistakes.asStateFlow()

    private val _workingRating = MutableStateFlow(4)
    val workingRating: StateFlow<Int> = _workingRating.asStateFlow()

    private val _workingGrade = MutableStateFlow(HifzGrade.GOOD)
    val workingGrade: StateFlow<HifzGrade> = _workingGrade.asStateFlow()

    private val _workingFeedback = MutableStateFlow("")
    val workingFeedback: StateFlow<String> = _workingFeedback.asStateFlow()

    // Mistake Tagging Dialog
    private val _isMistakeDialogOpen = MutableStateFlow(false)
    val isMistakeDialogOpen: StateFlow<Boolean> = _isMistakeDialogOpen.asStateFlow()

    private val _tagAyahNumber = MutableStateFlow(1)
    val tagAyahNumber: StateFlow<Int> = _tagAyahNumber.asStateFlow()

    private val _tagCategory = MutableStateFlow(MistakeCategory.OMISSION)
    val tagCategory: StateFlow<MistakeCategory> = _tagCategory.asStateFlow()

    private val _tagSeverity = MutableStateFlow(MistakeSeverity.MINOR)
    val tagSeverity: StateFlow<MistakeSeverity> = _tagSeverity.asStateFlow()

    private val _tagNote = MutableStateFlow("")
    val tagNote: StateFlow<String> = _tagNote.asStateFlow()

    // Audio Playback Delegated
    val playbackState: StateFlow<PlaybackState> = audioHelper.playbackState
    val playbackPositionMs: StateFlow<Long> = audioHelper.playbackPositionMs
    val playbackDurationMs: StateFlow<Long> = audioHelper.playbackDurationMs
    val currentPlayingUri: StateFlow<String?> = audioHelper.currentPlayingUri

    // --- REVISION SCHEDULING STATE ---

    val surahs: StateFlow<List<Surah>> = quranRepository.surahs

    val assignedStudents: StateFlow<List<User>> = combine(
        userRepository.users,
        _currentTeacher
    ) { users, teacher ->
        if (teacher.role == UserRole.TEACHER_MANAGER) {
            users.filter { it.role == UserRole.STUDENT }
        } else {
            users.filter { it.role == UserRole.STUDENT && (it.assignedTeacherId == teacher.id || teacher.studentIds.contains(it.id)) }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedStudent = MutableStateFlow<User?>(MockData.student1)
    val selectedStudent: StateFlow<User?> = _selectedStudent.asStateFlow()

    private val _currentSchedule = MutableStateFlow<RevisionSchedule?>(null)
    val currentSchedule: StateFlow<RevisionSchedule?> = _currentSchedule.asStateFlow()

    // Target Forms
    private val _sabaqSurah = MutableStateFlow<Surah>(MockData.surahsList.first { it.number == 2 })
    val sabaqSurah: StateFlow<Surah> = _sabaqSurah.asStateFlow()
    private val _sabaqStart = MutableStateFlow(1)
    val sabaqStart: StateFlow<Int> = _sabaqStart.asStateFlow()
    private val _sabaqEnd = MutableStateFlow(5)
    val sabaqEnd: StateFlow<Int> = _sabaqEnd.asStateFlow()

    private val _sabqiSurah = MutableStateFlow<Surah>(MockData.surahsList.first { it.number == 1 })
    val sabqiSurah: StateFlow<Surah> = _sabqiSurah.asStateFlow()
    private val _sabqiStart = MutableStateFlow(1)
    val sabqiStart: StateFlow<Int> = _sabqiStart.asStateFlow()
    private val _sabqiEnd = MutableStateFlow(7)
    val sabqiEnd: StateFlow<Int> = _sabqiEnd.asStateFlow()

    private val _manzilSurah = MutableStateFlow<Surah>(MockData.surahsList.first { it.number == 112 })
    val manzilSurah: StateFlow<Surah> = _manzilSurah.asStateFlow()
    private val _manzilStart = MutableStateFlow(1)
    val manzilStart: StateFlow<Int> = _manzilStart.asStateFlow()
    private val _manzilEnd = MutableStateFlow(4)
    val manzilEnd: StateFlow<Int> = _manzilEnd.asStateFlow()

    private val _scheduleNotes = MutableStateFlow("")
    val scheduleNotes: StateFlow<String> = _scheduleNotes.asStateFlow()

    private var scheduleListenerJob: Job? = null

    init {
        // Default select first submission or assignment if available
        hifzRepository.assignments.value.firstOrNull()?.let { selectAssignmentForEvaluation(it) }
            ?: hifzRepository.logs.value.firstOrNull()?.let { selectLogForEvaluation(it) }

        viewModelScope.launch {
            assignedStudents.collect { students ->
                val current = _selectedStudent.value
                if (students.isNotEmpty() && (current == null || students.none { it.id == current.id })) {
                    selectStudentForSchedule(students.first())
                } else if (students.isEmpty() && current?.id == MockData.student1.id) {
                    _selectedStudent.value = null
                }
            }
        }
    }

    fun setTeacherUser(user: User) {
        _currentTeacher.value = user
        viewModelScope.launch {
            userRepository.refreshUsers()
        }
    }

    fun setStatusFilter(filter: String) {
        _selectedStatusFilter.value = filter
    }

    fun setTypeFilter(filter: String) {
        _selectedTypeFilter.value = filter
    }

    // --- EVALUATION WORKSPACE ACTIONS ---

    fun selectAssignmentForEvaluation(assignment: TeacherAssignment) {
        _selectedAssignment.value = assignment
        _selectedLog.value = null
        _workingMistakes.value = assignment.mistakes
        _workingRating.value = assignment.teacherReview?.rating ?: 4
        _workingFeedback.value = assignment.teacherReviewNotes.ifBlank { assignment.teacherReview?.feedback ?: "" }

        viewModelScope.launch {
            quranRepository.getAyahsForSurah(assignment.surahNumber).collect { ayahsList ->
                _evaluatedAyahs.value = ayahsList.filter {
                    it.numberInSurah in assignment.startAyah..assignment.endAyah
                }
            }
        }
    }

    fun selectLogForEvaluation(log: HifzLog) {
        _selectedLog.value = log
        _selectedAssignment.value = null
        _workingMistakes.value = log.mistakes
        _workingRating.value = log.teacherReview?.rating ?: 4
        _workingGrade.value = log.grade
        _workingFeedback.value = log.teacherReview?.feedback ?: ""

        viewModelScope.launch {
            quranRepository.getAyahsForSurah(log.surahNumber).collect { ayahsList ->
                _evaluatedAyahs.value = ayahsList.filter {
                    it.numberInSurah in log.startAyah..log.endAyah
                }
            }
        }
    }

    fun openMistakeDialog(ayahNumber: Int = 1) {
        _tagAyahNumber.value = ayahNumber
        _tagCategory.value = MistakeCategory.OMISSION
        _tagSeverity.value = MistakeSeverity.MINOR
        _tagNote.value = ""
        _isMistakeDialogOpen.value = true
    }

    fun closeMistakeDialog() {
        _isMistakeDialogOpen.value = false
    }

    fun setTagCategory(category: MistakeCategory) {
        _tagCategory.value = category
    }

    fun setTagSeverity(severity: MistakeSeverity) {
        _tagSeverity.value = severity
    }

    fun setTagAyahNumber(ayah: Int) {
        _tagAyahNumber.value = ayah
    }

    fun setTagNote(note: String) {
        _tagNote.value = note
    }

    fun addMistakeTag() {
        val surahNum = _selectedAssignment.value?.surahNumber ?: _selectedLog.value?.surahNumber ?: 1
        val currentAudioPos = playbackPositionMs.value

        val newMistake = MistakeRecord(
            id = "mstk_${UUID.randomUUID().toString().take(6)}",
            category = _tagCategory.value,
            surahNumber = surahNum,
            ayahNumber = _tagAyahNumber.value,
            audioTimestampMs = if (currentAudioPos > 0) currentAudioPos else null,
            severity = _tagSeverity.value,
            note = _tagNote.value.ifBlank { "${_tagCategory.value.displayName} in Ayah ${_tagAyahNumber.value}" }
        )

        val updatedList = _workingMistakes.value.toMutableList()
        updatedList.add(newMistake)
        _workingMistakes.value = updatedList
        _isMistakeDialogOpen.value = false
    }

    fun removeMistakeTag(mistakeId: String) {
        val updated = _workingMistakes.value.filter { it.id != mistakeId }
        _workingMistakes.value = updated
    }

    fun setWorkingRating(rating: Int) {
        _workingRating.value = rating
    }

    fun setWorkingGrade(grade: HifzGrade) {
        _workingGrade.value = grade
    }

    fun setWorkingFeedback(feedback: String) {
        _workingFeedback.value = feedback
    }

    fun playRecitation(audioPath: String?) {
        if (!audioPath.isNullOrBlank()) {
            audioHelper.playAudio(audioPath)
        }
    }

    fun pauseRecitation() {
        audioHelper.pausePlayback()
    }

    fun resumeRecitation() {
        audioHelper.resumePlayback()
    }

    fun seekRecitationTo(positionMs: Long) {
        audioHelper.seekTo(positionMs)
    }

    fun evaluateAssignmentSubmission(isApproved: Boolean): Boolean {
        val assignment = _selectedAssignment.value ?: return false
        val teacher = _currentTeacher.value

        val success = hifzRepository.evaluateSubmission(
            assignmentId = assignment.id,
            teacherId = teacher.id,
            isApproved = isApproved,
            mistakes = _workingMistakes.value,
            feedback = _workingFeedback.value,
            performingUser = teacher
        )

        if (success) {
            val updatedAssignment = hifzRepository.getAssignmentById(assignment.id)
            if (updatedAssignment != null) {
                _selectedAssignment.value = updatedAssignment
            }
            viewModelScope.launch {
                notificationRepository.sendNotification(
                    AppNotification(
                        recipientId = assignment.studentId,
                        senderId = teacher.id,
                        senderName = teacher.name,
                        type = NotificationType.SUBMISSION_REVIEWED,
                        title = if (isApproved) "Recitation Approved" else "Revision Requested",
                        message = if (isApproved) {
                            "${teacher.name} approved ${assignment.surahName} (${assignment.startAyah}–${assignment.endAyah})."
                        } else {
                            "${teacher.name} requested revision for ${assignment.surahName} (${assignment.startAyah}–${assignment.endAyah})."
                        },
                        targetRoute = "assigned_lessons",
                        relatedId = assignment.id
                    )
                )
            }
        }
        return success
    }

    fun submitEvaluationDecision(status: LogStatus): Boolean {
        if (_selectedAssignment.value != null) {
            val isApproved = status == LogStatus.PASSED
            return evaluateAssignmentSubmission(isApproved)
        }

        val log = _selectedLog.value ?: return false
        val teacher = _currentTeacher.value

        val review = TeacherReview(
            id = log.teacherReview?.id ?: "rev_${UUID.randomUUID().toString().take(6)}",
            logId = log.id,
            teacherId = teacher.id,
            teacherName = teacher.name,
            rating = _workingRating.value,
            feedback = _workingFeedback.value,
            reviewedAt = System.currentTimeMillis()
        )

        val success = hifzRepository.updateLogWithReview(
            logId = log.id,
            status = status,
            grade = _workingGrade.value,
            mistakes = _workingMistakes.value,
            review = review
        )

        if (success) {
            val updatedLog = hifzRepository.getLogById(log.id)
            if (updatedLog != null) {
                _selectedLog.value = updatedLog
            }
            viewModelScope.launch {
                notificationRepository.sendNotification(
                    AppNotification(
                        recipientId = log.studentId,
                        senderId = teacher.id,
                        senderName = teacher.name,
                        type = NotificationType.SUBMISSION_REVIEWED,
                        title = "Hifz Log Evaluated (${status.name.replace("_", " ")})",
                        message = "${teacher.name} reviewed ${log.surahName} (${log.startAyah}–${log.endAyah}): ${_workingFeedback.value.ifBlank { status.name }}",
                        targetRoute = "daily_log",
                        relatedId = log.id
                    )
                )
            }
        }
        return success
    }

    // --- ASSIGNMENT CREATION ACTIONS ---

    fun createAssignmentsForStudents(
        studentIds: List<String>,
        surahNumber: Int,
        surahName: String,
        startAyah: Int,
        endAyah: Int,
        logType: LogType = LogType.SABAQ,
        dueDateTimestamp: Long? = null,
        notes: String = ""
    ): List<TeacherAssignment> {
        val teacher = _currentTeacher.value
        val created = hifzRepository.createAssignments(
            teacherId = teacher.id,
            studentIds = studentIds,
            surahNumber = surahNumber,
            surahName = surahName,
            startAyah = startAyah,
            endAyah = endAyah,
            logType = logType,
            dueDateTimestamp = dueDateTimestamp,
            notes = notes,
            performingUser = teacher
        )
        if (created.isNotEmpty()) {
            viewModelScope.launch {
                created.forEach { assignment ->
                    notificationRepository.sendNotification(
                        AppNotification(
                            recipientId = assignment.studentId,
                            senderId = teacher.id,
                            senderName = teacher.name,
                            type = NotificationType.ASSIGNMENT_CREATED,
                            title = "New ${logType.displayName} Assignment",
                            message = "${teacher.name} assigned $surahName (Ayahs $startAyah–$endAyah)." +
                                if (notes.isNotBlank()) " \"$notes\"" else "",
                            targetRoute = "assigned_lessons",
                            relatedId = assignment.id
                        )
                    )
                }
            }
        }
        return created
    }

    // --- REVISION SCHEDULING ACTIONS ---

    fun selectStudentForSchedule(student: User) {
        _selectedStudent.value = student
        scheduleListenerJob?.cancel()
        scheduleListenerJob = viewModelScope.launch {
            hifzRepository.getRevisionSchedule(student.id).collect { schedule ->
                _currentSchedule.value = schedule
                if (schedule != null) {
                    QuranCanonicalData.allSurahs.find { it.number == schedule.sabaqTarget.surahNumber }?.let { s ->
                        _sabaqSurah.value = s
                        _sabaqStart.value = schedule.sabaqTarget.startAyah.coerceIn(1, s.totalAyahs)
                        _sabaqEnd.value = schedule.sabaqTarget.endAyah.coerceIn(_sabaqStart.value, s.totalAyahs)
                    }
                    QuranCanonicalData.allSurahs.find { it.number == schedule.sabqiTarget.surahNumber }?.let { s ->
                        _sabqiSurah.value = s
                        _sabqiStart.value = schedule.sabqiTarget.startAyah.coerceIn(1, s.totalAyahs)
                        _sabqiEnd.value = schedule.sabqiTarget.endAyah.coerceIn(_sabqiStart.value, s.totalAyahs)
                    }
                    QuranCanonicalData.allSurahs.find { it.number == schedule.manzilTarget.surahNumber }?.let { s ->
                        _manzilSurah.value = s
                        _manzilStart.value = schedule.manzilTarget.startAyah.coerceIn(1, s.totalAyahs)
                        _manzilEnd.value = schedule.manzilTarget.endAyah.coerceIn(_manzilStart.value, s.totalAyahs)
                    }
                    _scheduleNotes.value = schedule.notes
                } else {
                    _scheduleNotes.value = ""
                }
            }
        }
    }

    fun setSabaqTarget(surah: Surah, start: Int, end: Int) {
        val (safeStart, safeEnd) = if (surah.number != _sabaqSurah.value.number) {
            QuranRangeValidator.revalidateForNewSurah(surah, start.toString(), end.toString())
        } else {
            val s = start.coerceIn(1, surah.totalAyahs)
            s to end.coerceIn(s, surah.totalAyahs)
        }
        _sabaqSurah.value = surah
        _sabaqStart.value = safeStart
        _sabaqEnd.value = safeEnd
    }

    fun setSabqiTarget(surah: Surah, start: Int, end: Int) {
        val (safeStart, safeEnd) = if (surah.number != _sabqiSurah.value.number) {
            QuranRangeValidator.revalidateForNewSurah(surah, start.toString(), end.toString())
        } else {
            val s = start.coerceIn(1, surah.totalAyahs)
            s to end.coerceIn(s, surah.totalAyahs)
        }
        _sabqiSurah.value = surah
        _sabqiStart.value = safeStart
        _sabqiEnd.value = safeEnd
    }

    fun setManzilTarget(surah: Surah, start: Int, end: Int) {
        val (safeStart, safeEnd) = if (surah.number != _manzilSurah.value.number) {
            QuranRangeValidator.revalidateForNewSurah(surah, start.toString(), end.toString())
        } else {
            val s = start.coerceIn(1, surah.totalAyahs)
            s to end.coerceIn(s, surah.totalAyahs)
        }
        _manzilSurah.value = surah
        _manzilStart.value = safeStart
        _manzilEnd.value = safeEnd
    }

    fun setScheduleNotes(notes: String) {
        _scheduleNotes.value = notes
    }

    fun saveRevisionSchedule(): Boolean = saveRevisionScheduleResult(alsoCreateSabaqAssignment = false).isSuccess

    fun saveRevisionScheduleResult(alsoCreateSabaqAssignment: Boolean = false): Result<Unit> {
        val student = _selectedStudent.value
            ?: return Result.failure(IllegalStateException("Please select a student first"))
        val teacher = _currentTeacher.value

        val sabaqCheck = QuranRangeValidator.validateAyahRange(
            _sabaqSurah.value, _sabaqStart.value.toString(), _sabaqEnd.value.toString()
        )
        if (!sabaqCheck.isValid) {
            return Result.failure(IllegalArgumentException("Sabaq: ${sabaqCheck.summaryError}"))
        }
        val sabqiCheck = QuranRangeValidator.validateAyahRange(
            _sabqiSurah.value, _sabqiStart.value.toString(), _sabqiEnd.value.toString()
        )
        if (!sabqiCheck.isValid) {
            return Result.failure(IllegalArgumentException("Sabqi: ${sabqiCheck.summaryError}"))
        }
        val manzilCheck = QuranRangeValidator.validateAyahRange(
            _manzilSurah.value, _manzilStart.value.toString(), _manzilEnd.value.toString()
        )
        if (!manzilCheck.isValid) {
            return Result.failure(IllegalArgumentException("Manzil: ${manzilCheck.summaryError}"))
        }

        val sabaqPortion = Portion(
            surahNumber = _sabaqSurah.value.number,
            surahName = _sabaqSurah.value.nameEnglish,
            startAyah = _sabaqStart.value,
            endAyah = _sabaqEnd.value,
            juzNumber = _sabaqSurah.value.juzStartNumber
        )
        val sabqiPortion = Portion(
            surahNumber = _sabqiSurah.value.number,
            surahName = _sabqiSurah.value.nameEnglish,
            startAyah = _sabqiStart.value,
            endAyah = _sabqiEnd.value,
            juzNumber = _sabqiSurah.value.juzStartNumber
        )
        val manzilPortion = Portion(
            surahNumber = _manzilSurah.value.number,
            surahName = _manzilSurah.value.nameEnglish,
            startAyah = _manzilStart.value,
            endAyah = _manzilEnd.value,
            juzNumber = _manzilSurah.value.juzStartNumber
        )

        val schedule = RevisionSchedule(
            id = _currentSchedule.value?.id ?: "sched_${UUID.randomUUID().toString().take(6)}",
            studentId = student.id,
            studentName = student.name,
            scheduleDate = System.currentTimeMillis(),
            sabaqTarget = sabaqPortion,
            sabqiTarget = sabqiPortion,
            manzilTarget = manzilPortion,
            isCompleted = false,
            notes = _scheduleNotes.value.trim(),
            teacherId = teacher.id,
            teacherName = teacher.name,
            assignmentStatus = "ASSIGNED"
        )

        val scheduleResult = hifzRepository.updateRevisionScheduleResult(schedule, teacher)
        if (scheduleResult.isFailure) {
            return scheduleResult
        }

        val sabaqTargetText = "${sabaqPortion.surahName} (${sabaqPortion.startAyah}-${sabaqPortion.endAyah})"
        val sabqiTargetText = "${sabqiPortion.surahName} (${sabqiPortion.startAyah}-${sabqiPortion.endAyah})"
        val manzilTargetText = "${manzilPortion.surahName} (${manzilPortion.startAyah}-${manzilPortion.endAyah})"

        // Update ONLY student_profiles/{studentId} (not profiles/{studentId}!) so teacher rules succeed
        userRepository.updateStudentTargets(
            studentId = student.id,
            targetSabaq = sabaqTargetText,
            targetSabqi = sabqiTargetText,
            targetManzil = manzilTargetText,
            performingUser = teacher
        )

        if (alsoCreateSabaqAssignment) {
            runCatching {
                hifzRepository.createAssignments(
                    teacherId = teacher.id,
                    studentIds = listOf(student.id),
                    surahNumber = sabaqPortion.surahNumber,
                    surahName = sabaqPortion.surahName,
                    startAyah = sabaqPortion.startAyah,
                    endAyah = sabaqPortion.endAyah,
                    logType = LogType.SABAQ,
                    notes = _scheduleNotes.value.trim(),
                    performingUser = teacher
                )
            }
        }

        // Send live Notification to the student
        viewModelScope.launch {
            notificationRepository.sendNotification(
                AppNotification(
                    recipientId = student.id,
                    senderId = teacher.id,
                    senderName = teacher.name,
                    type = NotificationType.LESSON_UPDATED,
                    title = "Daily Hifz Limits Updated",
                    message = "Sabaq: $sabaqTargetText • Sabqi: $sabqiTargetText • Manzil: $manzilTargetText" +
                        if (_scheduleNotes.value.isNotBlank()) " — \"${_scheduleNotes.value.trim()}\"" else "",
                    targetRoute = "assigned_lessons",
                    relatedId = student.id
                )
            )
        }

        return Result.success(Unit)
    }

    override fun onCleared() {
        super.onCleared()
        audioHelper.release()
    }
}
