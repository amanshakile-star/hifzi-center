package com.example.myapplication

import com.example.myapplication.data.database.entity.AssignmentEntity
import com.example.myapplication.data.database.entity.AuditLogEntity
import com.example.myapplication.data.database.entity.MistakeRecordEntity
import com.example.myapplication.data.database.entity.StudentProfileEntity
import com.example.myapplication.data.database.entity.SubmissionEntity
import com.example.myapplication.data.database.entity.TeacherReviewEntity
import com.example.myapplication.data.database.entity.UserEntity
import com.example.myapplication.data.database.entity.VerifiedProgressEntity
import com.example.myapplication.data.model.LogType
import com.example.myapplication.data.model.MistakeCategory
import com.example.myapplication.data.model.MistakeRecord
import com.example.myapplication.data.model.MistakeSeverity
import com.example.myapplication.data.model.StudentProfile
import com.example.myapplication.data.model.TeacherAssignment
import com.example.myapplication.data.model.TeacherReview
import com.example.myapplication.data.model.User
import com.example.myapplication.data.model.UserRole
import com.example.myapplication.data.remote.dto.AssignmentDto
import com.example.myapplication.data.remote.dto.AuditLogDto
import com.example.myapplication.data.remote.dto.MistakeRecordDto
import com.example.myapplication.data.remote.dto.ProfileDto
import com.example.myapplication.data.remote.dto.StudentProfileDto
import com.example.myapplication.data.remote.dto.SubmissionDto
import com.example.myapplication.data.remote.dto.TeacherReviewDto
import com.example.myapplication.data.remote.dto.VerifiedProgressDto
import com.example.myapplication.data.remote.dto.parseTimestamp
import com.example.myapplication.data.remote.dto.toAssignmentDto
import com.example.myapplication.data.remote.dto.toAssignmentEntity
import com.example.myapplication.data.remote.dto.toAuditLogDto
import com.example.myapplication.data.remote.dto.toAuditLogEntity
import com.example.myapplication.data.remote.dto.toDeterministicUuid
import com.example.myapplication.data.remote.dto.toDomainMistakeRecord
import com.example.myapplication.data.remote.dto.toDomainStudentProfile
import com.example.myapplication.data.remote.dto.toDomainTeacherAssignment
import com.example.myapplication.data.remote.dto.toDomainTeacherReview
import com.example.myapplication.data.remote.dto.toMistakeRecordDto
import com.example.myapplication.data.remote.dto.toMistakeRecordEntity
import com.example.myapplication.data.remote.dto.toProfileDto
import com.example.myapplication.data.remote.dto.toStudentProfileDto
import com.example.myapplication.data.remote.dto.toStudentProfileEntity
import com.example.myapplication.data.remote.dto.toSubmissionDto
import com.example.myapplication.data.remote.dto.toSubmissionEntity
import com.example.myapplication.data.remote.dto.toTeacherReviewDto
import com.example.myapplication.data.remote.dto.toTeacherReviewEntity
import com.example.myapplication.data.remote.dto.toUser
import com.example.myapplication.data.remote.dto.toUserEntity
import com.example.myapplication.data.remote.dto.toVerifiedProgressDto
import com.example.myapplication.data.remote.dto.toVerifiedProgressEntity
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RemoteDtoMappingTest {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    @Test
    fun testProfileDtoSerializationAndRoundTrip() {
        val userEntity = UserEntity(
            id = "user-123",
            email = "student@example.com",
            passwordHash = "hash123",
            salt = "salt123",
            name = "Student User",
            role = "STUDENT",
            teacherId = "teacher-99",
            status = "ACTIVE",
            phoneNumber = "+123456789",
            avatarUrl = "https://example.com/avatar.png",
            requiresPasswordChange = true
        )

        val dto = userEntity.toProfileDto()
        assertEquals(toDeterministicUuid("user-123"), dto.id)
        assertEquals("student@example.com", dto.email)
        assertEquals("STUDENT", dto.role)
        assertEquals("+123456789", dto.phoneNumber)
        assertEquals("https://example.com/avatar.png", dto.avatarUrl)

        val jsonStr = json.encodeToString(dto)
        assertTrue(jsonStr.contains(dto.id))
        assertTrue(jsonStr.contains("assigned_teacher_id"))

        val decodedDto = json.decodeFromString<ProfileDto>(jsonStr)
        val roundTripEntity = decodedDto.toUserEntity(passwordHash = "hash123", salt = "salt123")

        assertEquals(dto.id, roundTripEntity.id)
        assertEquals(userEntity.email, roundTripEntity.email)
        assertEquals(userEntity.role, roundTripEntity.role)
        assertEquals(toDeterministicUuid("teacher-99"), roundTripEntity.teacherId)
        assertEquals(userEntity.phoneNumber, roundTripEntity.phoneNumber)
        assertEquals(userEntity.avatarUrl, roundTripEntity.avatarUrl)
        assertEquals(userEntity.requiresPasswordChange, roundTripEntity.requiresPasswordChange)
    }

    @Test
    fun testUserProfileDtoDomainMapping() {
        val domainUser = User(
            id = "user-456",
            name = "Teacher User",
            email = "teacher@example.com",
            role = UserRole.TEACHER,
            phoneNumber = "555-0100",
            avatarUrl = "",
            assignedTeacherId = null,
            requiresPasswordChange = false
        )

        val dto = domainUser.toProfileDto()
        assertEquals("TEACHER", dto.role)
        assertNull(dto.avatarUrl)

        val reconstructedUser = dto.toUser()
        assertEquals(toDeterministicUuid(domainUser.id), reconstructedUser.id)
        assertEquals(domainUser.email, reconstructedUser.email)
        assertEquals(domainUser.role, reconstructedUser.role)
        assertEquals(domainUser.phoneNumber, reconstructedUser.phoneNumber)
    }

    @Test
    fun testStudentProfileDtoPreservesTargetUnitsAndRoundTrip() {
        val entity = StudentProfileEntity(
            userId = "student-1",
            assignedTeacherId = "teacher-1",
            targetSabaq = "2 Pages",
            targetSabqi = "1 Juz",
            targetManzil = "2 Juz",
            currentJuz = 15,
            currentSurahNumber = 18,
            currentAyahNumber = 1,
            assignedGroup = "Group B",
            totalAyahsMemorized = 3000,
            totalSurahsCompleted = 15,
            hifzStartDate = 1700000000000L,
            targetCompletionDate = 1750000000000L
        )

        val dto = entity.toStudentProfileDto()
        assertEquals("2 Pages", dto.targetSabaq)
        assertEquals("1 Juz", dto.targetSabqi)
        assertEquals("2 Juz", dto.targetManzil)

        val jsonStr = json.encodeToString(dto)
        val decodedDto = json.decodeFromString<StudentProfileDto>(jsonStr)
        val roundTripEntity = decodedDto.toStudentProfileEntity()

        assertEquals(toDeterministicUuid(entity.userId), roundTripEntity.userId)
        assertEquals("2 Pages", roundTripEntity.targetSabaq)
        assertEquals("1 Juz", roundTripEntity.targetSabqi)
        assertEquals("2 Juz", roundTripEntity.targetManzil)
        assertEquals(entity.currentJuz, roundTripEntity.currentJuz)

        val domainModel = decodedDto.toDomainStudentProfile()
        assertEquals("2 Pages", domainModel.dailySabaqTarget)
        assertEquals("1 Juz", domainModel.dailySabqiTarget)
        assertEquals("2 Juz", domainModel.dailyManzilTarget)
    }

    @Test
    fun testAssignmentDtoStatusAndAudioPathPreservation() {
        val statuses = listOf(
            "ASSIGNED", "PRACTICE_IN_PROGRESS", "PENDING", "SUBMITTED",
            "UNDER_REVIEW", "REVIEWED", "REVISION_REQUESTED", "VERIFIED",
            "APPROVED", "COMPLETED", "OVERDUE", "REJECTED"
        )

        for (st in statuses) {
            val localAudioEntity = AssignmentEntity(
                id = "assign-$st",
                studentId = "s-1",
                teacherId = "t-1",
                surahNumber = 2,
                surahName = "Al-Baqarah",
                startAyah = 1,
                endAyah = 5,
                logType = "SABAQ",
                status = st,
                audioRecordingPath = "/storage/emulated/0/audio.mp3"
            )

            val dto = localAudioEntity.toAssignmentDto()
            assertEquals(st, dto.status)
            assertEquals("/storage/emulated/0/audio.mp3", dto.audioRecordingPath)
            assertNull(dto.audioRecordingUrl)

            val roundTripEntity = dto.toAssignmentEntity()
            assertEquals(st, roundTripEntity.status)
            assertEquals("/storage/emulated/0/audio.mp3", roundTripEntity.audioRecordingPath)

            val remoteAudioEntity = localAudioEntity.copy(
                audioRecordingPath = "https://firebasestorage.googleapis.com/v0/b/hifzi-tracker.appspot.com/o/recordings%2Faudio.mp3"
            )
            val remoteDto = remoteAudioEntity.toAssignmentDto()
            assertEquals("https://firebasestorage.googleapis.com/v0/b/hifzi-tracker.appspot.com/o/recordings%2Faudio.mp3", remoteDto.audioRecordingUrl)
            assertNull(remoteDto.audioRecordingPath)

            val remoteRoundTrip = remoteDto.toAssignmentEntity()
            assertEquals("https://firebasestorage.googleapis.com/v0/b/hifzi-tracker.appspot.com/o/recordings%2Faudio.mp3", remoteRoundTrip.audioRecordingPath)
        }
    }

    @Test
    fun testSubmissionDtoStatusAndAudioPathPreservation() {
        val submissionStatuses = listOf("SUBMITTED", "UNDER_REVIEW", "APPROVED", "NEEDS_REVISION", "REJECTED")

        for (st in submissionStatuses) {
            val entity = SubmissionEntity(
                id = "sub-$st",
                assignmentId = "assign-1",
                studentId = "s-1",
                teacherId = "t-1",
                surahNumber = 1,
                surahName = "Al-Fatihah",
                startAyah = 1,
                endAyah = 7,
                status = st,
                audioPath = "https://firebasestorage.googleapis.com/v0/b/hifzi-tracker.appspot.com/o/audio.mp3"
            )

            val dto = entity.toSubmissionDto()
            assertEquals(st, dto.status)
            assertEquals("https://firebasestorage.googleapis.com/v0/b/hifzi-tracker.appspot.com/o/audio.mp3", dto.audioRecordingUrl)

            val roundTripEntity = dto.toSubmissionEntity()
            assertEquals(st, roundTripEntity.status)
            assertEquals("https://firebasestorage.googleapis.com/v0/b/hifzi-tracker.appspot.com/o/audio.mp3", roundTripEntity.audioPath)
        }
    }

    @Test
    fun testMistakeRecordDtoCategoryPreservation() {
        val categories = listOf(
            "OMISSION", "SUBSTITUTION", "REPETITION", "TAJWEED",
            "MEMORY", "PRONUNCIATION", "HESITATION", "SKIPPED_AYAH", "OTHER"
        )

        for (cat in categories) {
            val entity = MistakeRecordEntity(
                id = "mistake-$cat",
                surahNumber = 114,
                ayahNumber = 1,
                category = cat,
                severity = "MAJOR",
                note = "Mistake in $cat"
            )

            val dto = entity.toMistakeRecordDto()
            assertEquals(cat, dto.category)
            assertEquals(cat, dto.mistakeType)

            val jsonStr = json.encodeToString(dto)
            val decodedDto = json.decodeFromString<MistakeRecordDto>(jsonStr)
            val roundTripEntity = decodedDto.toMistakeRecordEntity()

            assertEquals(cat, roundTripEntity.category)
            assertEquals("Mistake in $cat", roundTripEntity.note)

            val domainMistake = decodedDto.toDomainMistakeRecord()
            assertNotNull(domainMistake.category)
        }
    }

    @Test
    fun testTeacherReviewDtoMapping() {
        val entity = TeacherReviewEntity(
            id = "review-1",
            submissionId = "sub-1",
            assignmentId = "assign-1",
            teacherId = "t-1",
            teacherName = "Sheikh Ahmad",
            studentId = "s-1",
            rating = 5,
            grade = "EXCELLENT",
            comments = "Mashallah excellent recitation",
            audioFeedbackPath = "https://firebasestorage.googleapis.com/v0/b/hifzi-tracker.appspot.com/o/voice_feedback.mp3"
        )

        val dto = entity.toTeacherReviewDto()
        assertEquals(toDeterministicUuid("review-1"), dto.id)
        assertEquals("EXCELLENT", dto.grade)
        assertEquals("https://firebasestorage.googleapis.com/v0/b/hifzi-tracker.appspot.com/o/voice_feedback.mp3", dto.voiceFeedbackUrl)

        val jsonStr = json.encodeToString(dto)
        val decodedDto = json.decodeFromString<TeacherReviewDto>(jsonStr)
        val roundTripEntity = decodedDto.toTeacherReviewEntity()

        assertEquals(dto.id, roundTripEntity.id)
        assertEquals(entity.grade, roundTripEntity.grade)
        assertEquals(entity.comments, roundTripEntity.comments)
        assertEquals("https://firebasestorage.googleapis.com/v0/b/hifzi-tracker.appspot.com/o/voice_feedback.mp3", roundTripEntity.audioFeedbackPath)

        val domainModel = decodedDto.toDomainTeacherReview()
        assertEquals(dto.id, domainModel.id)
        assertEquals("Mashallah excellent recitation", domainModel.feedback)
    }

    @Test
    fun testVerifiedProgressDtoMapping() {
        val entity = VerifiedProgressEntity(
            id = "vp-1",
            studentId = "s-1",
            surahNumber = 36,
            startAyah = 1,
            endAyah = 83,
            verifiedTimestamp = 1700000000000L,
            verifiedByTeacherId = "t-1"
        )

        val dto = entity.toVerifiedProgressDto()
        assertEquals(toDeterministicUuid("vp-1"), dto.id)
        assertEquals(36, dto.surahNumber)
        assertEquals("VERIFIED", dto.status)

        val jsonStr = json.encodeToString(dto)
        val decodedDto = json.decodeFromString<VerifiedProgressDto>(jsonStr)
        val roundTripEntity = decodedDto.toVerifiedProgressEntity()

        assertEquals(dto.id, roundTripEntity.id)
        assertEquals(entity.surahNumber, roundTripEntity.surahNumber)
        assertEquals(entity.startAyah, roundTripEntity.startAyah)
        assertEquals(entity.endAyah, roundTripEntity.endAyah)
    }

    @Test
    fun testAuditLogDtoMapping() {
        val entity = AuditLogEntity(
            id = "log-1",
            actorUserId = "u-1",
            action = "USER_LOGIN",
            targetUserId = "u-1",
            details = "Logged in from Android Studio",
            timestamp = 1700000000000L
        )

        val dto = entity.toAuditLogDto()
        assertEquals("USER_LOGIN", dto.action)
        assertEquals("Logged in from Android Studio", dto.details)

        val jsonStr = json.encodeToString(dto)
        val decodedDto = json.decodeFromString<AuditLogDto>(jsonStr)
        val roundTripEntity = decodedDto.toAuditLogEntity()

        assertEquals(dto.id, roundTripEntity.id)
        assertEquals(entity.action, roundTripEntity.action)
        assertEquals(entity.details, roundTripEntity.details)
    }

    @Test
    fun testTimestampParsingUtils() {
        assertEquals(1700000000000L, parseTimestamp("1700000000000"))
        assertNotNull(parseTimestamp("2024-01-01T00:00:00Z"))
        assertNull(parseTimestamp(null))
        assertNull(parseTimestamp(""))
    }
}
