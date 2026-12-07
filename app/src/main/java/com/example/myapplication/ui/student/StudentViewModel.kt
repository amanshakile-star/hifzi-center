package com.example.myapplication.ui.student

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.audio.AudioRecordPlayerHelper
import com.example.myapplication.audio.PlaybackState
import com.example.myapplication.audio.RecordingState
import com.example.myapplication.data.model.AppNotification
import com.example.myapplication.data.model.Ayah
import com.example.myapplication.data.model.HifzLog
import com.example.myapplication.data.model.LogType
import com.example.myapplication.data.model.NotificationType
import com.example.myapplication.data.model.PrivateGoalType
import com.example.myapplication.data.model.PrivateStudentTask
import com.example.myapplication.data.model.RevisionSchedule
import com.example.myapplication.data.model.Surah
import com.example.myapplication.data.model.TeacherAssignment
import com.example.myapplication.data.model.User
import com.example.myapplication.data.database.HafziDatabase
import com.example.myapplication.data.repository.AuthRepository
import com.example.myapplication.data.repository.FirebaseAuthRepository
import com.example.myapplication.data.repository.FirestoreHifziRepository
import com.example.myapplication.data.repository.FirestoreNotificationRepository
import com.example.myapplication.data.repository.FirestorePrivateTaskRepository
import com.example.myapplication.data.repository.FirestoreUserRepository
import com.example.myapplication.data.repository.HifzRepository
import com.example.myapplication.data.repository.LocalQuranRepository
import com.example.myapplication.data.repository.NotificationRepository
import com.example.myapplication.data.repository.PrivateTaskRepository
import com.example.myapplication.data.repository.QuranRepository
import com.example.myapplication.data.repository.UserRepository
import com.example.myapplication.data.source.MockData
import com.example.myapplication.data.source.QuranCanonicalData
import com.example.myapplication.data.source.QuranRangeValidator
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)
class StudentViewModel @JvmOverloads constructor(
    application: Application,
    private val authRepository: AuthRepository = FirebaseAuthRepository(),
    private val quranRepository: QuranRepository = LocalQuranRepository(),
    private val userRepository: UserRepository = FirestoreUserRepository(authRepository = authRepository),
    private val hifzRepository: HifzRepository = FirestoreHifziRepository(userRepository = userRepository, authRepository = authRepository),
    private val notificationRepository: NotificationRepository = FirestoreNotificationRepository(),
    private val privateTaskRepository: PrivateTaskRepository = FirestorePrivateTaskRepository()
) : AndroidViewModel(application) {

    val audioHelper = AudioRecordPlayerHelper(application.applicationContext)

    // Current Student (reactively merged with live Firestore userRepository.users)
    private val _student = MutableStateFlow<User>(MockData.student1)
    val student: StateFlow<User> = combine(_student, userRepository.users) { current, liveUsers ->
        liveUsers.find { it.id == current.id } ?: current
    }.stateIn(viewModelScope, SharingStarted.Eagerly, MockData.student1)

    val assignedTeacher: StateFlow<User?> = combine(student, userRepository.users) { current, liveUsers ->
        val tid = current.assignedTeacherId
        if (tid.isNullOrBlank()) null else liveUsers.find { it.id == tid } ?: userRepository.getUserById(tid)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun setStudent(user: User) {
        _student.value = user
    }

    // --- LIVE TEACHER-ASSIGNED REVISION SCHEDULE & ASSIGNMENTS ---

    val studentRevisionSchedule: StateFlow<RevisionSchedule?> = _student.flatMapLatest { std ->
        if (std.id.isBlank()) flowOf(null) else hifzRepository.getRevisionSchedule(std.id)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val studentAssignments: StateFlow<List<TeacherAssignment>> = _student.flatMapLatest { std ->
        hifzRepository.getAssignmentsForStudent(std.id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- PRIVATE STUDENT TASKS (STRICTLY STUDENT-ONLY) ---

    val privateTasks: StateFlow<List<PrivateStudentTask>> = _student.flatMapLatest { std ->
        if (std.id.isBlank()) flowOf(emptyList()) else privateTaskRepository.observeTasks(std.id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- QURAN READER STATE ---

    val surahs: StateFlow<List<Surah>> = quranRepository.surahs

    private val _selectedSurah = MutableStateFlow<Surah>(QuranCanonicalData.allSurahs.first { it.number == 1 })
    val selectedSurah: StateFlow<Surah> = _selectedSurah.asStateFlow()

    private val _selectedJuz = MutableStateFlow<Int?>(null)
    val selectedJuz: StateFlow<Int?> = _selectedJuz.asStateFlow()

    private val _currentAyahs = MutableStateFlow<List<Ayah>>(emptyList())
    val currentAyahs: StateFlow<List<Ayah>> = _currentAyahs.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchResults = MutableStateFlow<List<Ayah>>(emptyList())
    val searchResults: StateFlow<List<Ayah>> = _searchResults.asStateFlow()

    // Memorization Mode (Hide/Reveal Toggle)
    private val _isMemorizationModeEnabled = MutableStateFlow(false)
    val isMemorizationModeEnabled: StateFlow<Boolean> = _isMemorizationModeEnabled.asStateFlow()

    private val _revealedAyahNumbers = MutableStateFlow<Set<Int>>(emptySet())
    val revealedAyahNumbers: StateFlow<Set<Int>> = _revealedAyahNumbers.asStateFlow()

    private val _fontScale = MutableStateFlow(1.0f)
    val fontScale: StateFlow<Float> = _fontScale.asStateFlow()

    // Reader Recording Passage State
    private val _readerRecordStartAyah = MutableStateFlow(1)
    val readerRecordStartAyah: StateFlow<Int> = _readerRecordStartAyah.asStateFlow()

    private val _readerRecordEndAyah = MutableStateFlow(5)
    val readerRecordEndAyah: StateFlow<Int> = _readerRecordEndAyah.asStateFlow()

    // --- DAILY HIFZ LOG FORM STATE ---

    private val _logType = MutableStateFlow(LogType.SABAQ)
    val logType: StateFlow<LogType> = _logType.asStateFlow()

    private val _logSurah = MutableStateFlow<Surah>(QuranCanonicalData.allSurahs.first { it.number == 2 })
    val logSurah: StateFlow<Surah> = _logSurah.asStateFlow()

    private val _logStartAyah = MutableStateFlow(1)
    val logStartAyah: StateFlow<Int> = _logStartAyah.asStateFlow()

    private val _logEndAyah = MutableStateFlow(5)
    val logEndAyah: StateFlow<Int> = _logEndAyah.asStateFlow()

    private val _logJuz = MutableStateFlow(1)
    val logJuz: StateFlow<Int> = _logJuz.asStateFlow()

    private val _logPage = MutableStateFlow("2")
    val logPage: StateFlow<String> = _logPage.asStateFlow()

    private val _logNotes = MutableStateFlow("")
    val logNotes: StateFlow<String> = _logNotes.asStateFlow()

    private val _recordedAudioPath = MutableStateFlow<String?>(null)
    val recordedAudioPath: StateFlow<String?> = _recordedAudioPath.asStateFlow()

    // Log History
    private val _selectedHistoryFilter = MutableStateFlow("ALL")
    val selectedHistoryFilter: StateFlow<String> = _selectedHistoryFilter.asStateFlow()

    val studentLogs: StateFlow<List<HifzLog>> = combine(
        _student.flatMapLatest { hifzRepository.getLogsForStudent(it.id) },
        _selectedHistoryFilter
    ) { logs, filter ->
        when (filter) {
            "SABAQ" -> logs.filter { it.logType == LogType.SABAQ }
            "SABQI" -> logs.filter { it.logType == LogType.SABQI }
            "MANZIL" -> logs.filter { it.logType == LogType.MANZIL }
            else -> logs
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Audio recording & playback delegated flow properties
    val recordingState: StateFlow<RecordingState> = audioHelper.recordingState
    val recordingDurationMs: StateFlow<Long> = audioHelper.recordingDurationMs
    val playbackState: StateFlow<PlaybackState> = audioHelper.playbackState
    val playbackPositionMs: StateFlow<Long> = audioHelper.playbackPositionMs
    val playbackDurationMs: StateFlow<Long> = audioHelper.playbackDurationMs
    val currentPlayingUri: StateFlow<String?> = audioHelper.currentPlayingUri

    init {
        loadAyahsForSurah(1)
    }

    // --- QURAN READER ACTIONS ---

    fun selectSurah(surahNumber: Int) {
        val surah = surahs.value.find { it.number == surahNumber } ?: return
        _selectedSurah.value = surah
        _selectedJuz.value = null
        _revealedAyahNumbers.value = emptySet()
        _readerRecordStartAyah.value = 1
        _readerRecordEndAyah.value = surah.totalAyahs.coerceAtMost(5)
        loadAyahsForSurah(surahNumber)
    }

    fun selectJuz(juzNumber: Int) {
        _selectedJuz.value = juzNumber
        _revealedAyahNumbers.value = emptySet()
        viewModelScope.launch {
            quranRepository.getAyahsForJuz(juzNumber).collect { ayahsList ->
                _currentAyahs.value = ayahsList
                if (ayahsList.isNotEmpty()) {
                    val firstAyah = ayahsList.first()
                    surahs.value.find { it.number == firstAyah.surahNumber }?.let { surah ->
                        _selectedSurah.value = surah
                    }
                }
            }
        }
    }

    private fun loadAyahsForSurah(surahNumber: Int) {
        viewModelScope.launch {
            quranRepository.getAyahsForSurah(surahNumber).collect { ayahsList ->
                _currentAyahs.value = ayahsList
            }
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
        if (query.isBlank()) {
            _searchResults.value = emptyList()
            return
        }
        viewModelScope.launch {
            quranRepository.searchQuran(query).collect { results ->
                _searchResults.value = results
            }
        }
    }

    fun toggleMemorizationMode() {
        val newMode = !_isMemorizationModeEnabled.value
        _isMemorizationModeEnabled.value = newMode
        _revealedAyahNumbers.value = emptySet()
    }

    fun toggleAyahReveal(ayahNumber: Int) {
        val currentSet = _revealedAyahNumbers.value.toMutableSet()
        if (currentSet.contains(ayahNumber)) {
            currentSet.remove(ayahNumber)
        } else {
            currentSet.add(ayahNumber)
        }
        _revealedAyahNumbers.value = currentSet
    }

    fun revealAllAyahs() {
        _revealedAyahNumbers.value = _currentAyahs.value.map { it.numberInSurah }.toSet()
    }

    fun hideAllAyahs() {
        _revealedAyahNumbers.value = emptySet()
    }

    fun setFontScale(scale: Float) {
        _fontScale.value = scale
    }

    fun setReaderRecordRange(start: Int, end: Int) {
        _readerRecordStartAyah.value = start
        _readerRecordEndAyah.value = end
    }

    fun setRecordedAudioPath(path: String?) {
        _recordedAudioPath.value = path
    }

    // --- AUDIO RECORDING & PLAYBACK ACTIONS ---

    fun startRecording(): File? {
        val file = audioHelper.startRecording()
        file?.let {
            _recordedAudioPath.value = it.absolutePath
        }
        return file
    }

    fun pauseRecording() {
        audioHelper.pauseRecording()
    }

    fun resumeRecording() {
        audioHelper.resumeRecording()
    }

    fun stopRecording(): String? {
        val file = audioHelper.stopRecording()
        val path = file?.absolutePath
        _recordedAudioPath.value = path
        return path
    }

    fun cancelRecording() {
        audioHelper.cancelRecording()
        _recordedAudioPath.value = null
    }

    fun playAudio(path: String) {
        audioHelper.playAudio(path)
    }

    fun pausePlayback() {
        audioHelper.pausePlayback()
    }

    fun resumePlayback() {
        audioHelper.resumePlayback()
    }

    fun stopPlayback() {
        audioHelper.stopPlayback()
    }

    fun seekTo(positionMs: Long) {
        audioHelper.seekTo(positionMs)
    }

    // --- HIFZ LOG & ASSIGNMENT SUBMISSION ACTIONS ---

    fun setLogType(type: LogType) {
        _logType.value = type
    }

    fun setLogSurah(surah: Surah) {
        _logSurah.value = surah
        val (safeStart, safeEnd) = QuranRangeValidator.revalidateForNewSurah(
            newSurah = surah,
            currentStartText = _logStartAyah.value.toString(),
            currentEndText = _logEndAyah.value.toString()
        )
        _logStartAyah.value = safeStart
        _logEndAyah.value = safeEnd
        _logJuz.value = surah.juzStartNumber
    }

    fun setLogRange(start: Int, end: Int) {
        val maxAyah = _logSurah.value.totalAyahs.coerceAtLeast(1)
        val safeStart = start.coerceIn(1, maxAyah)
        val safeEnd = end.coerceIn(safeStart, maxAyah)
        _logStartAyah.value = safeStart
        _logEndAyah.value = safeEnd
    }

    fun prepareSubmissionForTarget(
        surahNumber: Int,
        startAyah: Int,
        endAyah: Int,
        type: LogType
    ) {
        val surah = surahs.value.find { it.number == surahNumber } ?: _logSurah.value
        val maxAyah = surah.totalAyahs.coerceAtLeast(1)
        val safeStart = startAyah.coerceIn(1, maxAyah)
        val safeEnd = endAyah.coerceIn(safeStart, maxAyah)
        _logType.value = type
        _logSurah.value = surah
        _logStartAyah.value = safeStart
        _logEndAyah.value = safeEnd
        _logJuz.value = surah.juzStartNumber
    }

    // --- PRIVATE STUDENT TASK ACTIONS ---

    suspend fun createPrivateTask(
        title: String,
        goalType: PrivateGoalType,
        surah: Surah,
        startAyah: Int,
        endAyah: Int,
        targetSessions: Int,
        personalNotes: String
    ): Result<PrivateStudentTask> {
        val currentStudent = student.value
        val task = PrivateStudentTask(
            studentId = currentStudent.id,
            title = title.trim(),
            goalType = goalType,
            surahNumber = surah.number,
            surahName = surah.nameEnglish,
            startAyah = startAyah,
            endAyah = endAyah,
            targetSessions = targetSessions.coerceAtLeast(1),
            completedSessions = 0,
            isCompleted = false,
            personalNotes = personalNotes.trim()
        )
        return privateTaskRepository.createTask(task)
    }

    fun incrementPrivateTaskSession(task: PrivateStudentTask) {
        val stdId = student.value.id
        viewModelScope.launch {
            privateTaskRepository.incrementSession(stdId, task)
        }
    }

    fun togglePrivateTaskCompleted(task: PrivateStudentTask) {
        val stdId = student.value.id
        viewModelScope.launch {
            privateTaskRepository.toggleCompleted(stdId, task.id, !task.isCompleted)
        }
    }

    fun deletePrivateTask(taskId: String) {
        val stdId = student.value.id
        viewModelScope.launch {
            privateTaskRepository.deleteTask(stdId, taskId)
        }
    }

    fun setLogStartAyah(ayah: Int) {
        _logStartAyah.value = ayah
        if (_logEndAyah.value < ayah) {
            _logEndAyah.value = ayah
        }
    }

    fun setLogEndAyah(ayah: Int) {
        _logEndAyah.value = ayah
        if (_logStartAyah.value > ayah) {
            _logStartAyah.value = ayah
        }
    }

    fun setLogJuz(juz: Int) {
        _logJuz.value = juz
    }

    fun setLogPage(page: String) {
        _logPage.value = page
    }

    fun setLogNotes(notes: String) {
        _logNotes.value = notes
    }

    fun setHistoryFilter(filter: String) {
        _selectedHistoryFilter.value = filter
    }

    fun prepareLogFromReaderPassage(surah: Surah, startAyah: Int, endAyah: Int, type: LogType = LogType.SABAQ) {
        _logSurah.value = surah
        _logStartAyah.value = startAyah
        _logEndAyah.value = endAyah
        _logType.value = type
        _logJuz.value = surah.juzStartNumber
    }

    fun submitAssignment(
        assignmentId: String,
        audioRecordingPath: String? = _recordedAudioPath.value,
        notes: String = _logNotes.value
    ): Boolean {
        return try {
            val currentStudent = student.value
            val success = hifzRepository.submitAssignment(
                assignmentId = assignmentId,
                studentId = currentStudent.id,
                audioRecordingPath = audioRecordingPath,
                notes = notes,
                performingUser = currentStudent
            )
            if (success) {
                val teacherId = currentStudent.assignedTeacherId
                if (!teacherId.isNullOrBlank()) {
                    viewModelScope.launch {
                        notificationRepository.sendNotification(
                            AppNotification(
                                recipientId = teacherId,
                                senderId = currentStudent.id,
                                senderName = currentStudent.name,
                                type = NotificationType.SUBMISSION_RECEIVED,
                                title = "New Assignment Submission",
                                message = "${currentStudent.name} submitted recitation for review.",
                                targetRoute = "teacher_review",
                                relatedId = assignmentId
                            )
                        )
                    }
                }
                _recordedAudioPath.value = null
                _logNotes.value = ""
            }
            success
        } catch (e: Exception) {
            android.util.Log.e("StudentViewModel", "submitAssignment error: ${e.message}", e)
            false
        }
    }

    fun submitHifzLog(): Boolean {
        return try {
            val currentStudent = student.value
            val teacher = assignedTeacher.value
            val surah = _logSurah.value
            val teacherId = teacher?.id ?: currentStudent.assignedTeacherId ?: "user_teacher_1"

            val newLog = HifzLog(
                id = "log_${UUID.randomUUID().toString().take(8)}",
                studentId = currentStudent.id,
                studentName = currentStudent.name,
                teacherId = teacherId,
                date = System.currentTimeMillis(),
                logType = _logType.value,
                surahNumber = surah.number,
                surahName = surah.nameEnglish,
                startAyah = _logStartAyah.value,
                endAyah = _logEndAyah.value,
                juzNumber = _logJuz.value,
                pageNumber = _logPage.value.toIntOrNull(),
                audioRecordingPath = _recordedAudioPath.value,
                notes = _logNotes.value
            )

            val addedLog = hifzRepository.addLog(newLog)
            val added = addedLog.id.isNotBlank()
            if (added) {
                if (!currentStudent.assignedTeacherId.isNullOrBlank()) {
                    viewModelScope.launch {
                        notificationRepository.sendNotification(
                            AppNotification(
                                recipientId = currentStudent.assignedTeacherId,
                                senderId = currentStudent.id,
                                senderName = currentStudent.name,
                                type = NotificationType.SUBMISSION_RECEIVED,
                                title = "New ${_logType.value.displayName} Recitation",
                                message = "${currentStudent.name} logged ${surah.nameEnglish} (${_logStartAyah.value}–${_logEndAyah.value}).",
                                targetRoute = "teacher_review",
                                relatedId = addedLog.id
                            )
                        )
                    }
                }
                _recordedAudioPath.value = null
                _logNotes.value = ""
            }
            added
        } catch (e: Exception) {
            android.util.Log.e("StudentViewModel", "submitHifzLog error: ${e.message}", e)
            false
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioHelper.release()
    }
}
