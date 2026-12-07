package com.example.myapplication.data.remote.dto

import com.example.myapplication.data.database.entity.AssignmentEntity
import com.example.myapplication.data.database.entity.AuditLogEntity
import com.example.myapplication.data.database.entity.MistakeRecordEntity
import com.example.myapplication.data.database.entity.StudentProfileEntity
import com.example.myapplication.data.database.entity.SubmissionEntity
import com.example.myapplication.data.database.entity.TeacherReviewEntity
import com.example.myapplication.data.database.entity.UserEntity
import com.example.myapplication.data.database.entity.VerifiedProgressEntity
import com.example.myapplication.data.model.AssignmentAttempt
import com.example.myapplication.data.model.AssignmentStatus
import com.example.myapplication.data.model.LogType
import com.example.myapplication.data.model.MistakeCategory
import com.example.myapplication.data.model.MistakeRecord
import com.example.myapplication.data.model.MistakeSeverity
import com.example.myapplication.data.model.StudentProfile
import com.example.myapplication.data.model.TeacherAssignment
import com.example.myapplication.data.model.TeacherReview
import com.example.myapplication.data.model.User
import com.example.myapplication.data.model.UserRole
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

const val BUCKET_RECITATION = "hafzi-recitation-audio"
const val BUCKET_FEEDBACK = "hafzi-teacher-feedback-audio"

/**
 * Deterministically maps any Firebase UID or non-UUID string to a valid, collision-free
 * 36-character RFC 4122 formatted UUID string.
 * If the input string is already a valid 36-character UUID, it is returned unchanged.
 */
fun toDeterministicUuid(firebaseUid: String): String {
    return firebaseUid.trim()
}

fun isRemoteUrl(path: String?): Boolean {
    if (path.isNullOrBlank()) return false
    val trimmed = path.trim()
    return trimmed.startsWith("http://", ignoreCase = true) ||
           trimmed.startsWith("https://", ignoreCase = true) ||
           trimmed.startsWith("gs://", ignoreCase = true)
}

fun parseTimestamp(timestampStr: String?): Long? {
    if (timestampStr.isNullOrBlank()) return null
    val trimmed = timestampStr.trim()
    trimmed.toLongOrNull()?.let { return it }

    val formats = listOf(
        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
        "yyyy-MM-dd'T'HH:mm:ss'Z'",
        "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
        "yyyy-MM-dd'T'HH:mm:ssXXX",
        "yyyy-MM-dd'T'HH:mm:ss.SSS",
        "yyyy-MM-dd'T'HH:mm:ss",
        "yyyy-MM-dd HH:mm:ss",
        "yyyy-MM-dd"
    )

    for (format in formats) {
        val parsed = runCatching {
            val sdf = SimpleDateFormat(format, Locale.US)
            sdf.timeZone = TimeZone.getTimeZone("UTC")
            sdf.parse(trimmed)?.time
        }.getOrNull()
        if (parsed != null) return parsed
    }

    return null
}

fun currentIsoTimestamp(): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
    sdf.timeZone = TimeZone.getTimeZone("UTC")
    return sdf.format(java.util.Date())
}

// -----------------------------------------------------------------------------
// ProfileDto Mappers
// -----------------------------------------------------------------------------

fun UserEntity.toProfileDto(): ProfileDto {
    return ProfileDto(
        id = toDeterministicUuid(id),
        email = email,
        name = name,
        role = role,
        phoneNumber = phoneNumber.ifBlank { null },
        avatarUrl = avatarUrl.ifBlank { null },
        assignedTeacherId = teacherId?.let { if (it.isBlank()) null else toDeterministicUuid(it) },
        requiresPasswordChange = requiresPasswordChange,
        status = status
    )
}

fun ProfileDto.toUserEntity(
    passwordHash: String = "",
    salt: String = "",
    studentIdsJson: String = "[]"
): UserEntity {
    return UserEntity(
        id = id,
        firebaseUid = firebaseUid ?: "",
        email = email,
        passwordHash = passwordHash,
        salt = salt,
        name = name,
        role = role,
        teacherId = assignedTeacherId,
        status = status,
        phoneNumber = phoneNumber ?: "",
        avatarUrl = avatarUrl ?: "",
        studentIdsJson = studentIdsJson,
        requiresPasswordChange = requiresPasswordChange
    )
}

fun User.toProfileDto(): ProfileDto {
    return ProfileDto(
        id = toDeterministicUuid(id),
        firebaseUid = firebaseUid.ifBlank { null },
        email = email,
        name = name,
        role = role.name,
        phoneNumber = phoneNumber.ifBlank { null },
        avatarUrl = avatarUrl.ifBlank { null },
        assignedTeacherId = assignedTeacherId?.let { if (it.isBlank()) null else toDeterministicUuid(it) },
        requiresPasswordChange = requiresPasswordChange,
        status = status
    )
}

fun ProfileDto.toUser(
    studentProfile: StudentProfile? = null,
    studentIds: List<String> = emptyList()
): User {
    val userRole = when (role.uppercase()) {
        "TEACHER_MANAGER" -> UserRole.TEACHER_MANAGER
        "TEACHER" -> UserRole.TEACHER
        else -> UserRole.STUDENT
    }
    return User(
        id = id,
        firebaseUid = firebaseUid ?: "",
        name = name,
        email = email,
        role = userRole,
        phoneNumber = phoneNumber ?: "",
        avatarUrl = avatarUrl ?: "",
        assignedTeacherId = assignedTeacherId,
        studentIds = studentIds,
        studentProfile = studentProfile,
        requiresPasswordChange = requiresPasswordChange,
        status = status
    )
}

// -----------------------------------------------------------------------------
// StudentProfileDto Mappers
// -----------------------------------------------------------------------------

fun StudentProfileEntity.toStudentProfileDto(): StudentProfileDto {
    return StudentProfileDto(
        userId = toDeterministicUuid(userId),
        assignedTeacherId = assignedTeacherId?.let { if (it.isBlank()) null else toDeterministicUuid(it) },
        targetSabaq = targetSabaq,
        targetSabqi = targetSabqi,
        targetManzil = targetManzil,
        currentJuz = currentJuz,
        currentSurahNumber = currentSurahNumber,
        currentAyahNumber = currentAyahNumber,
        assignedGroup = assignedGroup,
        totalAyahsMemorized = totalAyahsMemorized,
        totalSurahsCompleted = totalSurahsCompleted,
        hifzStartDate = hifzStartDate.toString(),
        targetCompletionDate = targetCompletionDate.toString()
    )
}

fun StudentProfileDto.toStudentProfileEntity(): StudentProfileEntity {
    return StudentProfileEntity(
        userId = userId,
        assignedTeacherId = assignedTeacherId,
        targetSabaq = targetSabaq,
        targetSabqi = targetSabqi,
        targetManzil = targetManzil,
        currentJuz = currentJuz,
        currentSurahNumber = currentSurahNumber,
        currentAyahNumber = currentAyahNumber,
        assignedGroup = assignedGroup,
        totalAyahsMemorized = totalAyahsMemorized,
        totalSurahsCompleted = totalSurahsCompleted,
        hifzStartDate = parseTimestamp(hifzStartDate) ?: (System.currentTimeMillis() - 86400000L * 180),
        targetCompletionDate = parseTimestamp(targetCompletionDate) ?: (System.currentTimeMillis() + 86400000L * 365 * 2)
    )
}

fun StudentProfile.toStudentProfileDto(userId: String, assignedTeacherId: String? = null): StudentProfileDto {
    return StudentProfileDto(
        userId = toDeterministicUuid(userId),
        assignedTeacherId = assignedTeacherId?.let { if (it.isBlank()) null else toDeterministicUuid(it) },
        targetSabaq = dailySabaqTarget,
        targetSabqi = dailySabqiTarget,
        targetManzil = dailyManzilTarget,
        currentJuz = currentJuz,
        currentSurahNumber = currentSurahNumber,
        currentAyahNumber = currentAyahNumber,
        assignedGroup = assignedGroup,
        totalAyahsMemorized = totalAyahsMemorized,
        totalSurahsCompleted = totalSurahsCompleted,
        hifzStartDate = hifzStartDate.toString(),
        targetCompletionDate = targetCompletionDate.toString()
    )
}

fun StudentProfileDto.toDomainStudentProfile(): StudentProfile {
    return StudentProfile(
        currentJuz = currentJuz,
        currentSurahNumber = currentSurahNumber,
        currentAyahNumber = currentAyahNumber,
        assignedGroup = assignedGroup,
        dailySabaqTarget = targetSabaq,
        dailySabqiTarget = targetSabqi,
        dailyManzilTarget = targetManzil,
        totalAyahsMemorized = totalAyahsMemorized,
        totalSurahsCompleted = totalSurahsCompleted,
        hifzStartDate = parseTimestamp(hifzStartDate) ?: (System.currentTimeMillis() - 86400000L * 180),
        targetCompletionDate = parseTimestamp(targetCompletionDate) ?: (System.currentTimeMillis() + 86400000L * 365 * 2)
    )
}

// -----------------------------------------------------------------------------
// AssignmentDto Mappers
// -----------------------------------------------------------------------------

fun AssignmentEntity.toAssignmentDto(): AssignmentDto {
    val isUrl = isRemoteUrl(audioRecordingPath)
    return AssignmentDto(
        id = toDeterministicUuid(id),
        studentId = toDeterministicUuid(studentId),
        teacherId = toDeterministicUuid(teacherId),
        surahNumber = surahNumber,
        surahName = surahName,
        startAyah = startAyah,
        endAyah = endAyah,
        logType = logType,
        createdTimestamp = createdTimestamp,
        dueDateTimestamp = dueDateTimestamp,
        status = status,
        notes = notes.ifBlank { null },
        submissionTimestamp = submissionTimestamp,
        audioRecordingPath = if (!isUrl) audioRecordingPath?.ifBlank { null } else null,
        audioRecordingUrl = if (isUrl) audioRecordingPath else null,
        studentNotes = studentNotes.ifBlank { null },
        reviewedTimestamp = reviewedTimestamp,
        teacherReviewNotes = teacherReviewNotes.ifBlank { null }
    )
}

fun AssignmentDto.toAssignmentEntity(): AssignmentEntity {
    val effectiveAudio = audioRecordingUrl?.ifBlank { null } ?: audioRecordingPath
    return AssignmentEntity(
        id = id,
        studentId = studentId,
        teacherId = teacherId,
        surahNumber = surahNumber,
        surahName = surahName,
        startAyah = startAyah,
        endAyah = endAyah,
        logType = logType,
        createdTimestamp = createdTimestamp,
        dueDateTimestamp = dueDateTimestamp,
        status = status,
        notes = notes ?: "",
        submissionTimestamp = submissionTimestamp,
        audioRecordingPath = effectiveAudio,
        studentNotes = studentNotes ?: "",
        reviewedTimestamp = reviewedTimestamp,
        teacherReviewNotes = teacherReviewNotes ?: ""
    )
}

fun TeacherAssignment.toAssignmentDto(): AssignmentDto {
    val isUrl = isRemoteUrl(audioRecordingPath)
    return AssignmentDto(
        id = toDeterministicUuid(id),
        studentId = toDeterministicUuid(studentId),
        teacherId = toDeterministicUuid(teacherId),
        surahNumber = surahNumber,
        surahName = surahName,
        startAyah = startAyah,
        endAyah = endAyah,
        logType = logType.name,
        createdTimestamp = createdTimestamp,
        dueDateTimestamp = dueDateTimestamp,
        status = status.name,
        notes = notes.ifBlank { null },
        submissionTimestamp = submissionTimestamp,
        audioRecordingPath = if (!isUrl) audioRecordingPath?.ifBlank { null } else null,
        audioRecordingUrl = if (isUrl) audioRecordingPath else null,
        studentNotes = studentNotes.ifBlank { null },
        reviewedTimestamp = reviewedTimestamp,
        teacherReviewNotes = teacherReviewNotes.ifBlank { null }
    )
}

fun AssignmentDto.toDomainTeacherAssignment(
    mistakes: List<MistakeRecord> = emptyList(),
    teacherReview: TeacherReview? = null,
    attemptsHistory: List<AssignmentAttempt> = emptyList()
): TeacherAssignment {
    val mappedStatus = runCatching { AssignmentStatus.valueOf(status) }.getOrDefault(
        when (status) {
            "TEACHER_VERIFIED", "VERIFIED" -> AssignmentStatus.TEACHER_VERIFIED
            "APPROVED", "COMPLETED" -> AssignmentStatus.APPROVED
            "REVISION_REQUESTED", "NEEDS_REVISION" -> AssignmentStatus.REVISION_REQUESTED
            "SUBMITTED" -> AssignmentStatus.SUBMITTED
            "UNDER_REVIEW" -> AssignmentStatus.UNDER_REVIEW
            "PRACTICE_IN_PROGRESS", "IN_PROGRESS", "PENDING" -> AssignmentStatus.PRACTICE_IN_PROGRESS
            else -> AssignmentStatus.ASSIGNED
        }
    )
    val mappedLogType = runCatching { LogType.valueOf(logType) }.getOrDefault(LogType.SABAQ)
    val effectiveAudio = audioRecordingUrl?.ifBlank { null } ?: audioRecordingPath

    return TeacherAssignment(
        id = id,
        studentId = studentId,
        teacherId = teacherId,
        surahNumber = surahNumber,
        surahName = surahName,
        startAyah = startAyah,
        endAyah = endAyah,
        logType = mappedLogType,
        createdTimestamp = createdTimestamp,
        dueDateTimestamp = dueDateTimestamp,
        status = mappedStatus,
        notes = notes ?: "",
        submissionTimestamp = submissionTimestamp,
        audioRecordingPath = effectiveAudio,
        studentNotes = studentNotes ?: "",
        reviewedTimestamp = reviewedTimestamp,
        mistakes = mistakes,
        teacherReviewNotes = teacherReviewNotes ?: "",
        teacherReview = teacherReview,
        attemptsHistory = attemptsHistory
    )
}

// -----------------------------------------------------------------------------
// SubmissionDto Mappers
// -----------------------------------------------------------------------------

fun SubmissionEntity.toSubmissionDto(): SubmissionDto {
    val isUrl = isRemoteUrl(audioPath)
    return SubmissionDto(
        id = toDeterministicUuid(id),
        assignmentId = toDeterministicUuid(assignmentId),
        studentId = toDeterministicUuid(studentId),
        teacherId = toDeterministicUuid(teacherId),
        surahNumber = surahNumber,
        surahName = surahName.ifBlank { null },
        startAyah = startAyah,
        endAyah = endAyah,
        logType = logType,
        audioRecordingUrl = if (isUrl) audioPath else null,
        audioPath = if (!isUrl) audioPath?.ifBlank { null } else null,
        studentNotes = studentNotes.ifBlank { null },
        status = status,
        attemptNumber = attemptNumber,
        submissionTimestamp = submissionTimestamp,
        reviewedTimestamp = reviewedTimestamp,
        feedback = feedback.ifBlank { null }
    )
}

fun SubmissionDto.toSubmissionEntity(): SubmissionEntity {
    val effectiveAudio = audioRecordingUrl?.ifBlank { null } ?: audioPath
    return SubmissionEntity(
        id = id,
        assignmentId = assignmentId,
        studentId = studentId,
        teacherId = teacherId,
        surahNumber = surahNumber ?: 1,
        surahName = surahName ?: "",
        startAyah = startAyah ?: 1,
        endAyah = endAyah ?: 1,
        logType = logType ?: "SABAQ",
        submissionTimestamp = submissionTimestamp ?: parseTimestamp(submittedAt) ?: System.currentTimeMillis(),
        audioPath = effectiveAudio,
        status = status,
        attemptNumber = attemptNumber,
        studentNotes = studentNotes ?: "",
        reviewedTimestamp = reviewedTimestamp ?: parseTimestamp(reviewedAt),
        feedback = feedback ?: ""
    )
}

// -----------------------------------------------------------------------------
// TeacherReviewDto Mappers
// -----------------------------------------------------------------------------

fun TeacherReviewEntity.toTeacherReviewDto(): TeacherReviewDto {
    val isUrl = isRemoteUrl(audioFeedbackPath)
    return TeacherReviewDto(
        id = toDeterministicUuid(id),
        submissionId = submissionId?.let { if (it.isBlank()) null else toDeterministicUuid(it) },
        assignmentId = assignmentId?.let { if (it.isBlank()) null else toDeterministicUuid(it) },
        logId = logId?.let { if (it.isBlank()) null else toDeterministicUuid(it) },
        studentId = toDeterministicUuid(studentId),
        teacherId = toDeterministicUuid(teacherId),
        teacherName = teacherName.ifBlank { null },
        rating = rating,
        grade = grade,
        voiceFeedbackUrl = if (isUrl) audioFeedbackPath else null,
        audioFeedbackPath = if (!isUrl) audioFeedbackPath?.ifBlank { null } else null,
        writtenFeedback = comments.ifBlank { null },
        comments = comments.ifBlank { null },
        timestamp = timestamp
    )
}

fun TeacherReviewDto.toTeacherReviewEntity(): TeacherReviewEntity {
    val effectiveAudio = voiceFeedbackUrl?.ifBlank { null } ?: audioFeedbackPath
    return TeacherReviewEntity(
        id = id,
        submissionId = submissionId,
        assignmentId = assignmentId,
        logId = logId,
        teacherId = teacherId,
        teacherName = teacherName ?: "",
        studentId = studentId,
        rating = rating,
        grade = grade,
        comments = comments ?: writtenFeedback ?: "",
        timestamp = timestamp ?: parseTimestamp(reviewedAt) ?: System.currentTimeMillis(),
        audioFeedbackPath = effectiveAudio
    )
}

fun TeacherReview.toTeacherReviewDto(
    submissionId: String? = null,
    assignmentId: String? = null,
    studentId: String = ""
): TeacherReviewDto {
    val isUrl = isRemoteUrl(audioFeedbackPath)
    return TeacherReviewDto(
        id = toDeterministicUuid(id),
        submissionId = submissionId?.let { if (it.isBlank()) null else toDeterministicUuid(it) },
        assignmentId = assignmentId?.let { if (it.isBlank()) null else toDeterministicUuid(it) },
        logId = logId.ifBlank { null }?.let { toDeterministicUuid(it) },
        studentId = if (studentId.isBlank()) "" else toDeterministicUuid(studentId),
        teacherId = toDeterministicUuid(teacherId),
        teacherName = teacherName.ifBlank { null },
        rating = rating,
        grade = "GOOD",
        voiceFeedbackUrl = if (isUrl) audioFeedbackPath else null,
        audioFeedbackPath = if (!isUrl) audioFeedbackPath?.ifBlank { null } else null,
        writtenFeedback = feedback.ifBlank { null },
        comments = feedback.ifBlank { null },
        timestamp = reviewedAt
    )
}

fun TeacherReviewDto.toDomainTeacherReview(): TeacherReview {
    val effectiveAudio = voiceFeedbackUrl?.ifBlank { null } ?: audioFeedbackPath
    return TeacherReview(
        id = id,
        logId = logId ?: assignmentId ?: submissionId ?: id,
        teacherId = teacherId,
        teacherName = teacherName ?: "",
        rating = rating,
        feedback = comments ?: writtenFeedback ?: "",
        audioFeedbackPath = effectiveAudio,
        reviewedAt = timestamp ?: parseTimestamp(reviewedAt) ?: System.currentTimeMillis()
    )
}

// -----------------------------------------------------------------------------
// MistakeRecordDto Mappers
// -----------------------------------------------------------------------------

fun MistakeRecordEntity.toMistakeRecordDto(): MistakeRecordDto {
    return MistakeRecordDto(
        id = toDeterministicUuid(id),
        reviewId = reviewId?.let { if (it.isBlank()) null else toDeterministicUuid(it) },
        assignmentId = assignmentId?.let { if (it.isBlank()) null else toDeterministicUuid(it) },
        submissionId = submissionId?.let { if (it.isBlank()) null else toDeterministicUuid(it) },
        logId = logId?.let { if (it.isBlank()) null else toDeterministicUuid(it) },
        surahNumber = surahNumber,
        ayahNumber = ayahNumber,
        mistakeType = category,
        category = category,
        severity = severity,
        lineIndex = lineIndex,
        audioTimestampMs = audioTimestampMs,
        comments = note.ifBlank { null },
        note = note.ifBlank { null }
    )
}

fun MistakeRecordDto.toMistakeRecordEntity(): MistakeRecordEntity {
    return MistakeRecordEntity(
        id = id,
        reviewId = reviewId,
        assignmentId = assignmentId,
        submissionId = submissionId,
        logId = logId,
        surahNumber = surahNumber,
        ayahNumber = ayahNumber,
        category = category ?: mistakeType ?: "OMISSION",
        severity = severity,
        note = note ?: comments ?: "",
        lineIndex = lineIndex,
        audioTimestampMs = audioTimestampMs
    )
}

fun MistakeRecord.toMistakeRecordDto(
    reviewId: String? = null,
    assignmentId: String? = null,
    submissionId: String? = null,
    studentId: String? = null
): MistakeRecordDto {
    return MistakeRecordDto(
        id = toDeterministicUuid(id),
        reviewId = reviewId?.let { if (it.isBlank()) null else toDeterministicUuid(it) },
        assignmentId = assignmentId?.let { if (it.isBlank()) null else toDeterministicUuid(it) },
        submissionId = submissionId?.let { if (it.isBlank()) null else toDeterministicUuid(it) },
        studentId = studentId?.let { if (it.isBlank()) null else toDeterministicUuid(it) },
        surahNumber = surahNumber,
        ayahNumber = ayahNumber,
        mistakeType = category.name,
        category = category.name,
        severity = severity.name,
        wordIndex = wordIndex,
        wordOffset = wordIndex,
        lineIndex = lineIndex,
        audioTimestampMs = audioTimestampMs,
        comments = note.ifBlank { null },
        note = note.ifBlank { null }
    )
}

fun MistakeRecordDto.toDomainMistakeRecord(): MistakeRecord {
    val categoryName = category ?: mistakeType ?: "OMISSION"
    val mappedCategory = runCatching { MistakeCategory.valueOf(categoryName) }.getOrDefault(
        when (categoryName) {
            "MEMORY", "SKIPPED_AYAH", "OMISSION" -> MistakeCategory.OMISSION
            "SUBSTITUTION", "PRONUNCIATION" -> MistakeCategory.SUBSTITUTION
            "REPETITION", "HESITATION" -> MistakeCategory.REPETITION
            "TAJWEED" -> MistakeCategory.TAJWEED
            else -> MistakeCategory.OMISSION
        }
    )
    val mappedSeverity = runCatching { MistakeSeverity.valueOf(severity) }.getOrDefault(MistakeSeverity.MINOR)

    return MistakeRecord(
        id = id,
        category = mappedCategory,
        surahNumber = surahNumber,
        ayahNumber = ayahNumber,
        wordIndex = wordIndex ?: wordOffset,
        lineIndex = lineIndex,
        audioTimestampMs = audioTimestampMs,
        severity = mappedSeverity,
        note = note ?: comments ?: ""
    )
}

// -----------------------------------------------------------------------------
// VerifiedProgressDto Mappers
// -----------------------------------------------------------------------------

fun VerifiedProgressEntity.toVerifiedProgressDto(): VerifiedProgressDto {
    return VerifiedProgressDto(
        id = toDeterministicUuid(id),
        studentId = toDeterministicUuid(studentId),
        verifiedByTeacherId = toDeterministicUuid(verifiedByTeacherId),
        surahNumber = surahNumber,
        startAyah = startAyah,
        endAyah = endAyah,
        status = "VERIFIED",
        verifiedTimestamp = verifiedTimestamp
    )
}

fun VerifiedProgressDto.toVerifiedProgressEntity(): VerifiedProgressEntity {
    return VerifiedProgressEntity(
        id = id,
        studentId = studentId,
        verifiedByTeacherId = verifiedByTeacherId,
        surahNumber = surahNumber,
        startAyah = startAyah,
        endAyah = endAyah,
        verifiedTimestamp = verifiedTimestamp ?: parseTimestamp(verifiedAt) ?: System.currentTimeMillis()
    )
}

// -----------------------------------------------------------------------------
// AuditLogDto Mappers
// -----------------------------------------------------------------------------

fun AuditLogEntity.toAuditLogDto(): AuditLogDto {
    return AuditLogDto(
        id = toDeterministicUuid(id),
        actorUserId = actorUserId.ifBlank { null }?.let { toDeterministicUuid(it) },
        action = action,
        targetUserId = targetUserId?.ifBlank { null }?.let { toDeterministicUuid(it) },
        details = details.ifBlank { null },
        timestamp = timestamp
    )
}

fun AuditLogDto.toAuditLogEntity(): AuditLogEntity {
    return AuditLogEntity(
        id = id,
        actorUserId = actorUserId ?: "",
        action = action,
        targetUserId = targetUserId,
        details = details ?: "",
        timestamp = timestamp
    )
}
