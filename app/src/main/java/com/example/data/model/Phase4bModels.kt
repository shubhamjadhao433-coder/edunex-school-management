package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale

@Keep
@IgnoreExtraProperties
data class IdClaimRecord(
    @DocumentId val id: String = "",
    val generatedId: String = "",
    val schoolId: String = "",
    val schoolOwnerId: String = "",
    val role: String = "STUDENT",
    val entityId: String = "",
    val activationCodeHash: String = "",
    val activationStatus: String = "INVITED",
    val claimedUid: String? = null,
    val submittedClaimHash: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AccountInviteRecord(
    @DocumentId val id: String = "",
    val generatedId: String = "",
    val schoolId: String = "",
    val schoolOwnerId: String = "",
    val role: String = "STUDENT",
    val entityId: String = "",
    val fullName: String = "",
    val activationCode: String = "",
    val activationStatus: String = "INVITED",
    val claimedUid: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DepartmentItem(
    @DocumentId val id: String = "",
    val schoolId: String = "",
    val schoolOwnerId: String = "",
    val name: String = "",
    val code: String = "",
    val hodName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CourseProgram(
    @DocumentId val id: String = "",
    val schoolId: String = "",
    val schoolOwnerId: String = "",
    val departmentId: String = "",
    val departmentName: String = "",
    val name: String = "",
    val code: String = "",
    val durationSemesters: Long = 6L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SemesterTerm(
    @DocumentId val id: String = "",
    val schoolId: String = "",
    val schoolOwnerId: String = "",
    val courseId: String = "",
    val courseName: String = "",
    val name: String = "",
    val semesterNumber: Long = 1L,
    val academicYear: String = "2026-27",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HomeworkAssignment(
    @DocumentId val id: String = "",
    val schoolId: String = "",
    val schoolOwnerId: String = "",
    val accessibleUids: List<String> = emptyList(),
    val title: String = "",
    val description: String = "",
    val className: String = "",
    val section: String = "A",
    val subject: String = "",
    val dueDate: String = "",
    val teacherUid: String = "",
    val teacherName: String = "",
    val maxMarks: Long = 20L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AssignmentSubmission(
    @DocumentId val id: String = "",
    val schoolId: String = "",
    val schoolOwnerId: String = "",
    val accessibleUids: List<String> = emptyList(),
    val assignmentId: String = "",
    val studentId: String = "",
    val studentUid: String = "",
    val studentName: String = "",
    val submissionNote: String = "",
    val attachmentName: String? = null,
    val status: String = "SUBMITTED",
    val marksObtained: Long? = null,
    val teacherFeedback: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExamSchedule(
    @DocumentId val id: String = "",
    val schoolId: String = "",
    val schoolOwnerId: String = "",
    val accessibleUids: List<String> = emptyList(),
    val examName: String = "",
    val className: String = "",
    val section: String = "A",
    val subject: String = "",
    val examDate: String = "",
    val startTime: String = "09:00",
    val endTime: String = "12:00",
    val room: String = "",
    val maxMarks: Long = 100L,
    val passingMarks: Long = 35L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExamResult(
    @DocumentId val id: String = "",
    val schoolId: String = "",
    val schoolOwnerId: String = "",
    val accessibleUids: List<String> = emptyList(),
    val examId: String = "",
    val examName: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val studentUid: String? = null,
    val parentUids: List<String> = emptyList(),
    val className: String = "",
    val subject: String = "",
    val marksObtained: Double = 0.0,
    val maxMarks: Double = 100.0,
    val percentage: Double = 0.0,
    val grade: String = "B",
    val remarks: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TimetableEntry(
    @DocumentId val id: String = "",
    val schoolId: String = "",
    val schoolOwnerId: String = "",
    val accessibleUids: List<String> = emptyList(),
    val dayOfWeek: String = "MONDAY",
    val periodLabel: String = "Period 1",
    val startTime: String = "09:00",
    val endTime: String = "09:45",
    val className: String = "",
    val section: String = "A",
    val subject: String = "",
    val teacherName: String = "",
    val room: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AcademicCalendarEvent(
    @DocumentId val id: String = "",
    val schoolId: String = "",
    val schoolOwnerId: String = "",
    val accessibleUids: List<String> = emptyList(),
    val title: String = "",
    val eventDate: String = "",
    val category: String = "EVENT",
    val description: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TeacherMessage(
    @DocumentId val id: String = "",
    val schoolId: String = "",
    val schoolOwnerId: String = "",
    val participantUids: List<String> = emptyList(),
    val senderUid: String = "",
    val senderName: String = "",
    val senderRole: String = "",
    val recipientUid: String = "",
    val recipientName: String = "",
    val studentId: String? = null,
    val studentName: String? = null,
    val body: String = "",
    val readByUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object Phase4bValidator {
    private const val CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private val secureRandom = SecureRandom()

    fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun normalizeGeneratedId(raw: String): String =
        raw.trim().uppercase(Locale.ROOT).replace(" ", "")

    fun normalizeActivationCode(raw: String): String =
        raw.trim().uppercase(Locale.ROOT).replace(" ", "")

    fun buildClaimHash(generatedId: String, activationCode: String): String {
        val cleanId = normalizeGeneratedId(generatedId)
        val cleanCode = normalizeActivationCode(activationCode)
        return sha256Hex("$cleanId:$cleanCode")
    }

    fun generateInstitutionCode(institutionType: InstitutionType, seedName: String): String {
        val prefix = if (institutionType == InstitutionType.COLLEGE) "COL" else "SCH"
        val alpha = seedName.uppercase(Locale.ROOT)
            .filter { it.isLetterOrDigit() }
            .take(3)
            .padEnd(3, 'X')
        val digits = (100 + secureRandom.nextInt(900)).toString()
        return "$prefix$alpha$digits"
    }

    fun formatMemberGeneratedId(institutionCode: String, kind: String, seq: Long): String {
        val cleanInst = institutionCode.trim().uppercase(Locale.ROOT)
            .filter { it.isLetterOrDigit() }
            .ifEmpty { "CAMPUS" }
        val cleanKind = if (kind.uppercase(Locale.ROOT).startsWith("T")) "TCH" else "STU"
        val padded = seq.coerceAtLeast(1L).toString().padStart(4, '0')
        return "EDU-$cleanInst-$cleanKind-$padded"
    }

    fun generateOneTimeClaimCode(length: Int = 8): String {
        val sb = StringBuilder(length)
        repeat(length) {
            sb.append(CODE_ALPHABET[secureRandom.nextInt(CODE_ALPHABET.length)])
        }
        return sb.toString()
    }

    fun normalizeRegLockKey(prefix: String, raw: String): String {
        val cleaned = raw.trim().lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(80)
        return "${prefix}_$cleaned"
    }

    fun computeResultGrade(obtained: Double, max: Double): Pair<Double, String> {
        if (max <= 0.0) return 0.0 to "N/A"
        val pct = ((obtained.coerceIn(0.0, max) * 100.0) / max)
        val rounded = kotlin.math.round(pct * 10.0) / 10.0
        val grade = when {
            rounded >= 90.0 -> "A+"
            rounded >= 80.0 -> "A"
            rounded >= 70.0 -> "B+"
            rounded >= 60.0 -> "B"
            rounded >= 50.0 -> "C"
            rounded >= 35.0 -> "D"
            else -> "F"
        }
        return rounded to grade
    }

    fun buildGeneratedIdsCsv(
        students: List<Student>,
        teachers: List<Teacher>,
        invites: List<AccountInviteRecord>
    ): String {
        val inviteMap = invites.associateBy { it.generatedId }
        val header = "Type,Name,GeneratedId,ClassOrDepartment,ActivationStatus,InviteCode"
        val stuRows = students.filter { it.generatedId.isNotBlank() }.map { s ->
            val inv = inviteMap[s.generatedId]
            listOf(
                "STUDENT",
                s.fullName,
                s.generatedId,
                "${s.className}-${s.section}",
                s.activationStatus,
                if (s.activationStatus == "INVITED") (inv?.activationCode ?: "") else "CLAIMED"
            )
        }
        val tchRows = teachers.filter { it.generatedId.isNotBlank() }.map { t ->
            val inv = inviteMap[t.generatedId]
            listOf(
                "TEACHER",
                t.fullName,
                t.generatedId,
                t.department,
                t.activationStatus,
                if (t.activationStatus == "INVITED") (inv?.activationCode ?: "") else "CLAIMED"
            )
        }
        val allRows = (stuRows + tchRows).joinToString("\n") { row ->
            row.joinToString(",") { cell -> "\"${cell.replace("\"", "\"\"")}\"" }
        }
        return if (allRows.isBlank()) header else "$header\n$allRows"
    }
}
