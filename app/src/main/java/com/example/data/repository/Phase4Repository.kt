package com.example.data.repository

import android.util.Log
import com.example.data.model.AttendanceRecord
import com.example.data.model.AttendanceSession
import com.example.data.model.AttendanceStatus
import com.example.data.model.FeeCategory
import com.example.data.model.FeeFrequency
import com.example.data.model.FeePaymentRecord
import com.example.data.model.FeeRecord
import com.example.data.model.FeeStatus
import com.example.data.model.FeeStructure
import com.example.data.model.PaymentMethodType
import com.example.data.model.Phase4Validator
import com.example.data.model.School
import com.example.data.model.Student
import com.example.data.model.Teacher
import com.example.data.model.TeacherAttendanceRecord
import com.example.data.model.UserRole
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.tasks.await

data class FeeAssignmentOutcome(
    val createdCount: Int,
    val skippedDuplicateCount: Int
)

class Phase4Repository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("User must be signed in with Google.")

    private fun actorNameFallback(): String =
        auth.currentUser?.displayName?.takeIf { it.isNotBlank() }
            ?: auth.currentUser?.email?.takeIf { it.isNotBlank() }
            ?: "School User"

    private fun staffAccessibleUids(school: School, actorUid: String): List<String> =
        (school.memberUids + school.ownerId + actorUid).distinct().take(50)

    private fun <T> Flow<List<T>>.catchAndLog(tag: String): Flow<List<T>> = catch { e ->
        if (e is CancellationException) throw e
        Log.e("Phase4Repository", "Firestore listen error on $tag: ${e.message}")
        throw e
    }

    // ==================== OBSERVERS ====================

    fun observeStudentAttendanceForRole(schoolId: String, uid: String, role: UserRole): Flow<List<AttendanceRecord>> = flow {
        require(schoolId.isNotBlank() && uid.isNotBlank())
        val col = db.collection("schools").document(schoolId).collection("attendance")
        val query = when (role) {
            UserRole.PARENT -> col.whereArrayContains("parentUids", uid)
            UserRole.STUDENT -> col.whereEqualTo("studentUid", uid)
            UserRole.SUPER_ADMIN, UserRole.SCHOOL_OWNER, UserRole.SCHOOL_ADMIN, UserRole.COLLEGE_ADMIN, UserRole.PRINCIPAL, UserRole.TEACHER -> col
            else -> col.whereArrayContains("accessibleUids", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(AttendanceRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.dateKey }
                }
                .catchAndLog("schools/$schoolId/attendance")
        )
    }

    fun observeTeacherAttendanceForRole(schoolId: String, uid: String, role: UserRole): Flow<List<TeacherAttendanceRecord>> = flow {
        require(schoolId.isNotBlank() && uid.isNotBlank())
        val col = db.collection("schools").document(schoolId).collection("teacher_attendance")
        val query = when (role) {
            UserRole.SUPER_ADMIN, UserRole.SCHOOL_OWNER, UserRole.SCHOOL_ADMIN, UserRole.COLLEGE_ADMIN, UserRole.PRINCIPAL -> col
            UserRole.TEACHER -> col.whereEqualTo("teacherUid", uid)
            else -> {
                emitAll(flowOf(emptyList()))
                return@flow
            }
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(TeacherAttendanceRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.dateKey }
                }
                .catchAndLog("schools/$schoolId/teacher_attendance")
        )
    }

    fun observeFeeStructures(schoolId: String): Flow<List<FeeStructure>> = flow {
        require(schoolId.isNotBlank())
        emitAll(
            db.collection("schools").document(schoolId).collection("fee_structures")
                .snapshots()
                .map { snap ->
                    snap.toObjects(FeeStructure::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catchAndLog("schools/$schoolId/fee_structures")
        )
    }

    fun observeFeesForRole(schoolId: String, uid: String, role: UserRole): Flow<List<FeeRecord>> = flow {
        require(schoolId.isNotBlank() && uid.isNotBlank())
        val col = db.collection("schools").document(schoolId).collection("fees")
        val query = when (role) {
            UserRole.SUPER_ADMIN, UserRole.SCHOOL_OWNER, UserRole.SCHOOL_ADMIN, UserRole.COLLEGE_ADMIN, UserRole.PRINCIPAL, UserRole.ACCOUNTANT -> col
            UserRole.PARENT -> col.whereArrayContains("parentUids", uid)
            UserRole.STUDENT -> col.whereEqualTo("studentUid", uid)
            else -> {
                emitAll(flowOf(emptyList()))
                return@flow
            }
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(FeeRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catchAndLog("schools/$schoolId/fees")
        )
    }

    fun observeFeePaymentsForRole(schoolId: String, uid: String, role: UserRole): Flow<List<FeePaymentRecord>> = flow {
        require(schoolId.isNotBlank() && uid.isNotBlank())
        val col = db.collection("schools").document(schoolId).collection("fee_payments")
        val query = when (role) {
            UserRole.SUPER_ADMIN, UserRole.SCHOOL_OWNER, UserRole.SCHOOL_ADMIN, UserRole.COLLEGE_ADMIN, UserRole.PRINCIPAL, UserRole.ACCOUNTANT -> col
            UserRole.PARENT -> col.whereArrayContains("parentUids", uid)
            UserRole.STUDENT -> col.whereEqualTo("studentUid", uid)
            else -> {
                emitAll(flowOf(emptyList()))
                return@flow
            }
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(FeePaymentRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catchAndLog("schools/$schoolId/fee_payments")
        )
    }

    private suspend fun writeAuditLog(
        school: School,
        action: String,
        details: String
    ) {
        val uid = auth.currentUser?.uid ?: return
        runCatching {
            db.collection("audit_logs").document().set(
                mapOf(
                    "actorUid" to uid,
                    "actorName" to actorNameFallback().take(80),
                    "schoolId" to school.id,
                    "schoolOwnerId" to school.ownerId,
                    "schoolName" to school.schoolName.take(120),
                    "action" to action.take(100),
                    "details" to details.take(300),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    // ==================== STUDENT ATTENDANCE ====================

    suspend fun saveBatchStudentAttendance(
        school: School,
        entries: List<Triple<Student, AttendanceStatus, String?>>,
        dateKey: String,
        session: AttendanceSession,
        academicYearId: String,
        academicYearName: String,
        markedByName: String,
        markedByRole: UserRole,
        existingRecords: List<AttendanceRecord>
    ): Result<Int> {
        return try {
            val uid = requireUid()
            require(entries.isNotEmpty()) { "No students selected for attendance." }
            val cleanDate = dateKey.trim()
            require(cleanDate.length in 8..20) { "Invalid attendance date." }

            val existingById = existingRecords.associateBy { it.id }
            val accessible = staffAccessibleUids(school, uid)
            val marker = markedByName.trim().take(80).ifEmpty { actorNameFallback().take(80) }
            val attCol = db.collection("schools").document(school.id).collection("attendance")

            entries.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { (student, status, remark) ->
                    val docId = Phase4Validator.deterministicStudentAttendanceId(
                        studentId = student.id,
                        academicYearId = academicYearId,
                        dateKey = cleanDate,
                        session = session
                    )
                    val legacyId = "${student.id}_${cleanDate.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")}"
                    val targetId = if (session == AttendanceSession.DAILY && existingById.containsKey(legacyId) && !existingById.containsKey(docId)) {
                        legacyId
                    } else {
                        docId
                    }
                    val docRef = attCol.document(targetId)
                    val cleanRemark = remark?.trim()?.take(200)?.takeIf { it.isNotEmpty() }
                    val parentUids = (student.parentUids + listOfNotNull(student.parentUid)).distinct().take(10)

                    if (existingById.containsKey(targetId)) {
                        val updates = mutableMapOf<String, Any>(
                            "status" to status.name,
                            "session" to session.name,
                            "markedByUid" to uid,
                            "markedByName" to marker,
                            "markedByRole" to markedByRole.name,
                            "accessibleUids" to accessible,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                        if (cleanRemark != null) updates["remarks"] = cleanRemark
                        if (academicYearId.isNotBlank()) updates["academicYearId"] = academicYearId
                        if (academicYearName.isNotBlank()) updates["academicYear"] = academicYearName
                        if (!student.studentUid.isNullOrBlank()) updates["studentUid"] = student.studentUid.take(128)
                        if (parentUids.isNotEmpty()) {
                            updates["parentUids"] = parentUids
                            updates["parentUid"] = parentUids.first()
                        }
                        batch.update(docRef, updates)
                    } else {
                        val payload = mutableMapOf<String, Any>(
                            "schoolId" to school.id,
                            "schoolOwnerId" to school.ownerId,
                            "accessibleUids" to accessible,
                            "studentId" to student.id,
                            "studentName" to student.fullName.take(80),
                            "classId" to student.classId.take(128),
                            "className" to student.className.take(30),
                            "sectionId" to student.sectionId.take(128),
                            "section" to student.section.take(10),
                            "academicYearId" to academicYearId.take(128),
                            "academicYear" to academicYearName.ifBlank { school.academicYear }.take(40),
                            "dateKey" to cleanDate,
                            "session" to session.name,
                            "status" to status.name,
                            "markedByUid" to uid,
                            "markedByName" to marker,
                            "markedByRole" to markedByRole.name,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                        if (cleanRemark != null) payload["remarks"] = cleanRemark
                        if (!student.studentUid.isNullOrBlank()) payload["studentUid"] = student.studentUid.take(128)
                        if (parentUids.isNotEmpty()) {
                            payload["parentUid"] = parentUids.first()
                            payload["parentUids"] = parentUids
                        }
                        batch.set(docRef, payload)
                    }
                }
                batch.commit().await()
            }

            // Emit deduped targeted attendance alerts for ABSENT / LATE statuses
            entries.filter { (_, st, _) -> st == AttendanceStatus.ABSENT || st == AttendanceStatus.LATE }
                .forEach { (student, st, _) ->
                    val parentUids = (student.parentUids + listOfNotNull(student.parentUid)).distinct()
                    val recipients = (parentUids + listOfNotNull(student.studentUid)).filter { it.isNotBlank() }.distinct()
                    val targetUids = if (recipients.isNotEmpty()) recipients else listOf(school.ownerId)
                    val dedupKey = "att_${student.id}_${cleanDate}_${session.name}_${st.name}"
                    emitTargetedNotificationBestEffort(
                        school = school,
                        title = "${st.name} Alert: ${student.fullName}",
                        message = "${student.fullName} (${student.className}-${student.section}) was marked ${st.name} on $cleanDate (${session.name}).",
                        category = "ATTENDANCE",
                        targetRole = if (parentUids.isNotEmpty()) "PARENT" else "STUDENT",
                        senderName = marker,
                        targetUids = targetUids,
                        studentId = student.id,
                        dedupKey = dedupKey,
                        deepLinkSection = "ATTENDANCE"
                    )
                }

            writeAuditLog(
                school = school,
                action = "STUDENT_ATTENDANCE_SAVED",
                details = "Saved ${entries.size} student attendance record(s) for $cleanDate (${session.name})"
            )
            Result.success(entries.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ==================== TEACHER ATTENDANCE ====================

    suspend fun markOrCorrectTeacherAttendance(
        school: School,
        teacher: Teacher,
        dateKey: String,
        status: AttendanceStatus,
        checkInTime: String?,
        remarks: String?,
        academicYearId: String,
        academicYearName: String,
        actorName: String,
        existingRecord: TeacherAttendanceRecord?
    ): Result<Unit> {
        return try {
            val uid = requireUid()
            val cleanDate = dateKey.trim()
            require(cleanDate.length in 8..20) { "Invalid date format (YYYY-MM-DD)." }
            val docId = existingRecord?.id?.takeIf { it.isNotBlank() }
                ?: Phase4Validator.deterministicTeacherAttendanceId(teacher.id, academicYearId, cleanDate)
            val docRef = db.collection("schools").document(school.id)
                .collection("teacher_attendance").document(docId)
            val cleanCheckIn = checkInTime?.trim()?.take(20)?.takeIf { it.isNotEmpty() }
            val cleanRemarks = remarks?.trim()?.take(200)?.takeIf { it.isNotEmpty() }
            val cleanActor = actorName.trim().take(80).ifEmpty { actorNameFallback().take(80) }

            val snap = docRef.get().await()
            if (snap.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "status" to status.name,
                    "correctedByUid" to uid,
                    "correctedByName" to cleanActor,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanCheckIn != null) updates["checkInTime"] = cleanCheckIn
                if (cleanRemarks != null) updates["remarks"] = cleanRemarks
                if (!teacher.teacherUid.isNullOrBlank()) updates["teacherUid"] = teacher.teacherUid
                docRef.update(updates).await()
            } else {
                val payload = mutableMapOf<String, Any>(
                    "schoolId" to school.id,
                    "schoolOwnerId" to school.ownerId,
                    "teacherId" to teacher.id,
                    "teacherName" to teacher.fullName.take(80),
                    "employeeCode" to teacher.employeeCode.take(40),
                    "department" to teacher.department.take(60),
                    "academicYearId" to academicYearId.take(128),
                    "academicYear" to academicYearName.ifBlank { school.academicYear }.take(40),
                    "dateKey" to cleanDate,
                    "status" to status.name,
                    "markedByUid" to uid,
                    "markedByName" to cleanActor,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!teacher.teacherUid.isNullOrBlank()) payload["teacherUid"] = teacher.teacherUid.take(128)
                if (cleanCheckIn != null) payload["checkInTime"] = cleanCheckIn
                if (cleanRemarks != null) payload["remarks"] = cleanRemarks
                docRef.set(payload).await()
            }

            writeAuditLog(
                school = school,
                action = if (snap.exists()) "TEACHER_ATTENDANCE_CORRECTED" else "TEACHER_ATTENDANCE_MARKED",
                details = "${teacher.fullName} marked ${status.name} for $cleanDate by $cleanActor"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ==================== FEE STRUCTURES ====================

    suspend fun saveFeeStructure(
        school: School,
        editingStructure: FeeStructure?,
        name: String,
        category: FeeCategory,
        customCategoryName: String?,
        amountInr: Long,
        frequency: FeeFrequency,
        applicableClassId: String,
        applicableClassName: String,
        academicYearId: String,
        academicYearName: String,
        dueDate: String?,
        description: String?,
        active: Boolean,
        actorName: String
    ): Result<Unit> {
        return try {
            val uid = requireUid()
            val cleanName = name.trim()
            require(cleanName.length in 2..80) { "Fee structure name must be 2 to 80 characters." }
            require(amountInr in 1L..1000000L) { "Amount must be between ₹1 and ₹10,00,000." }

            val col = db.collection("schools").document(school.id).collection("fee_structures")
            val docRef = if (editingStructure != null && editingStructure.id.isNotBlank()) {
                col.document(editingStructure.id)
            } else {
                col.document()
            }
            val cleanCustomCat = if (category == FeeCategory.OTHER) {
                customCategoryName?.trim()?.take(50)?.takeIf { it.isNotEmpty() }
            } else null
            val cleanDue = dueDate?.trim()?.take(30)?.takeIf { it.isNotEmpty() }
            val cleanDesc = description?.trim()?.take(200)?.takeIf { it.isNotEmpty() }

            if (editingStructure != null && editingStructure.id.isNotBlank()) {
                val updates = mutableMapOf<String, Any>(
                    "name" to cleanName,
                    "category" to category.name,
                    "amountInr" to amountInr,
                    "frequency" to frequency.name,
                    "applicableClassId" to applicableClassId.ifBlank { "ALL" }.take(128),
                    "applicableClassName" to applicableClassName.ifBlank { "All Classes" }.take(50),
                    "academicYearId" to academicYearId.ifBlank { "ay_default" }.take(128),
                    "academicYear" to academicYearName.ifBlank { school.academicYear }.take(40),
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanCustomCat != null) updates["customCategoryName"] = cleanCustomCat
                if (cleanDue != null) updates["dueDate"] = cleanDue
                if (cleanDesc != null) updates["description"] = cleanDesc
                docRef.update(updates).await()
            } else {
                val payload = mutableMapOf<String, Any>(
                    "schoolId" to school.id,
                    "schoolOwnerId" to school.ownerId,
                    "academicYearId" to academicYearId.ifBlank { "ay_default" }.take(128),
                    "academicYear" to academicYearName.ifBlank { school.academicYear }.take(40),
                    "name" to cleanName,
                    "category" to category.name,
                    "amountInr" to amountInr,
                    "frequency" to frequency.name,
                    "applicableClassId" to applicableClassId.ifBlank { "ALL" }.take(128),
                    "applicableClassName" to applicableClassName.ifBlank { "All Classes" }.take(50),
                    "active" to active,
                    "createdByUid" to uid,
                    "createdByName" to actorName.trim().take(80).ifEmpty { actorNameFallback().take(80) },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanCustomCat != null) payload["customCategoryName"] = cleanCustomCat
                if (cleanDue != null) payload["dueDate"] = cleanDue
                if (cleanDesc != null) payload["description"] = cleanDesc
                docRef.set(payload).await()
            }

            writeAuditLog(
                school = school,
                action = "FEE_STRUCTURE_SAVED",
                details = "Saved fee structure '$cleanName' (₹$amountInr, ${category.name}) for $applicableClassName"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ==================== FEE ASSIGNMENT & INVOICING ====================

    suspend fun assignFeesToStudents(
        school: School,
        targetStudents: List<Student>,
        title: String,
        category: FeeCategory,
        customCategory: String?,
        amountInr: Long,
        discountInr: Long,
        lateFeeInr: Long,
        dueDate: String,
        academicYearId: String,
        academicYearName: String,
        feeStructureId: String?,
        existingFees: List<FeeRecord>
    ): Result<FeeAssignmentOutcome> {
        return try {
            val uid = requireUid()
            require(targetStudents.isNotEmpty()) { "Select at least one student or class." }
            val cleanTitle = title.trim()
            require(cleanTitle.length in 2..80) { "Fee title must be 2 to 80 characters." }
            require(amountInr in 1L..1000000L) { "Amount must be between ₹1 and ₹10,00,000." }
            require(discountInr in 0L..500000L) { "Invalid discount." }
            require(lateFeeInr in 0L..100000L) { "Invalid late fee." }
            require(discountInr <= amountInr) { "Discount cannot exceed base fee amount." }
            val cleanDue = dueDate.trim()
            require(cleanDue.length in 4..30) { "Valid due date is required." }

            val feeCol = db.collection("schools").document(school.id).collection("fees")
            val accessible = staffAccessibleUids(school, uid)
            val cleanYearId = academicYearId.ifBlank { "ay_default" }.take(128)
            val cleanYearName = academicYearName.ifBlank { school.academicYear }.take(40)
            val cleanCustomCat = if (category == FeeCategory.OTHER) {
                customCategory?.trim()?.take(50)?.takeIf { it.isNotEmpty() }
            } else null

            var created = 0
            var skipped = 0
            val toWrite = mutableListOf<Pair<String?, Student>>()

            targetStudents.forEach { stu ->
                if (!feeStructureId.isNullOrBlank()) {
                    val detId = Phase4Validator.deterministicFeeInvoiceId(stu.id, feeStructureId, cleanYearId)
                    val alreadyExists = existingFees.any {
                        it.id == detId || (it.studentId == stu.id && it.feeStructureId == feeStructureId && it.academicYearId == cleanYearId)
                    }
                    if (alreadyExists) {
                        skipped++
                    } else {
                        toWrite.add(detId to stu)
                    }
                } else {
                    toWrite.add(null to stu)
                }
            }

            toWrite.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { (detId, stu) ->
                    val docRef = if (detId != null) feeCol.document(detId) else feeCol.document()
                    val parentUids = (stu.parentUids + listOfNotNull(stu.parentUid)).distinct().take(10)
                    val payload = mutableMapOf<String, Any>(
                        "schoolId" to school.id,
                        "schoolOwnerId" to school.ownerId,
                        "accessibleUids" to accessible,
                        "studentId" to stu.id,
                        "studentName" to stu.fullName.take(80),
                        "classId" to stu.classId.take(128),
                        "className" to "${stu.className}-${stu.section}".take(40),
                        "section" to stu.section.take(20),
                        "sectionId" to stu.sectionId.take(128),
                        "academicYearId" to cleanYearId,
                        "academicYear" to cleanYearName,
                        "category" to category.name,
                        "title" to cleanTitle,
                        "amountInr" to amountInr,
                        "discountInr" to discountInr,
                        "lateFeeInr" to lateFeeInr,
                        "paidAmountInr" to 0L,
                        "dueDate" to cleanDue,
                        "status" to FeeStatus.PENDING.name,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (!feeStructureId.isNullOrBlank()) payload["feeStructureId"] = feeStructureId.take(128)
                    if (cleanCustomCat != null) payload["customCategory"] = cleanCustomCat
                    if (!stu.studentUid.isNullOrBlank()) payload["studentUid"] = stu.studentUid.take(128)
                    if (parentUids.isNotEmpty()) {
                        payload["parentUid"] = parentUids.first()
                        payload["parentUids"] = parentUids
                    }
                    batch.set(docRef, payload)
                    created++
                }
                batch.commit().await()
            }

            toWrite.forEach { (detId, stu) ->
                val parentUids = (stu.parentUids + listOfNotNull(stu.parentUid)).distinct()
                val recipients = (parentUids + listOfNotNull(stu.studentUid)).filter { it.isNotBlank() }.distinct()
                if (recipients.isNotEmpty()) {
                    val netAmt = (amountInr - discountInr + lateFeeInr).coerceAtLeast(1L)
                    val dedup = "fee_due_${detId ?: stu.id}_${cleanDue}_${cleanTitle.take(24)}"
                    emitTargetedNotificationBestEffort(
                        school = school,
                        title = "New Fee Invoice: $cleanTitle",
                        message = "₹$netAmt due on $cleanDue for ${stu.fullName}.",
                        category = "FEE_ALERT",
                        targetRole = if (parentUids.isNotEmpty()) "PARENT" else "STUDENT",
                        senderName = actorNameFallback(),
                        targetUids = recipients,
                        studentId = stu.id,
                        dedupKey = dedup,
                        deepLinkSection = "FEES"
                    )
                }
            }

            if (created > 0) {
                writeAuditLog(
                    school = school,
                    action = "FEES_ASSIGNED",
                    details = "Assigned '$cleanTitle' (₹$amountInr) to $created student(s); skipped $skipped duplicate(s)"
                )
            }
            Result.success(FeeAssignmentOutcome(createdCount = created, skippedDuplicateCount = skipped))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ==================== PARTIAL / FULL FEE PAYMENTS & ATOMIC TRANSACTION RECEIPTS ====================

    suspend fun recordFeePaymentAndIssueReceipt(
        school: School,
        fee: FeeRecord,
        student: Student?,
        amountPaidInr: Long,
        paymentDate: String,
        paymentMethod: PaymentMethodType,
        customMethodName: String?,
        referenceNumber: String?,
        remarks: String?,
        recordedByName: String,
        clientRequestId: String? = null
    ): Result<FeePaymentRecord> {
        return try {
            val uid = requireUid()
            val cleanDate = paymentDate.trim()
            require(cleanDate.length in 8..20) { "Valid payment date is required (YYYY-MM-DD)." }
            require(amountPaidInr > 0L) { "Payment amount must be greater than ₹0." }

            val schoolDoc = db.collection("schools").document(school.id)
            val feeRef = schoolDoc.collection("fees").document(fee.id)
            val cleanReqId = clientRequestId?.trim()?.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")?.takeIf { it.length >= 6 }?.take(120)
            val paymentRef = if (cleanReqId != null) {
                schoolDoc.collection("fee_payments").document(cleanReqId)
            } else {
                schoolDoc.collection("fee_payments").document()
            }

            val cleanCollector = recordedByName.trim().take(80).ifEmpty { actorNameFallback().take(80) }
            val cleanRemarks = remarks?.trim()?.take(200)?.takeIf { it.isNotEmpty() }
            val cleanCustomMethod = if (paymentMethod == PaymentMethodType.OTHER) {
                customMethodName?.trim()?.take(50)?.takeIf { it.isNotEmpty() }
            } else null

            val issuedRecord = db.runTransaction { tx ->
                // Idempotent replay check when deterministic clientRequestId is provided
                if (cleanReqId != null) {
                    val existingPaymentSnap = tx.get(paymentRef)
                    if (existingPaymentSnap.exists()) {
                        return@runTransaction existingPaymentSnap.toObject(
                            FeePaymentRecord::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: throw IllegalStateException("Duplicate payment request already processed.")
                    }
                }

                val snap = tx.get(feeRef)
                require(snap.exists()) { "Fee invoice no longer exists." }
                val latestFee = snap.toObject(FeeRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: throw IllegalStateException("Could not read fee invoice.")
                require(latestFee.status != FeeStatus.PAID.name) { "This fee invoice is already marked PAID." }

                val netPayable = latestFee.netPayableInr
                val existingPaid = latestFee.effectivePaidAmountInr
                val currentRemaining = (netPayable - existingPaid).coerceAtLeast(0L)
                val validationError = Phase4Validator.validatePaymentAmount(amountPaidInr, currentRemaining)
                require(validationError == null) { validationError ?: "Invalid payment amount." }

                val newPaidTotal = existingPaid + amountPaidInr
                val newRemaining = (netPayable - newPaidTotal).coerceAtLeast(0L)
                val newStatus = if (newRemaining == 0L) FeeStatus.PAID else FeeStatus.PARTIAL
                val receiptNumber = Phase4Validator.generateReceiptNumber(cleanDate)
                val cleanRef = referenceNumber?.trim()?.take(80)?.takeIf { it.isNotEmpty() } ?: latestFee.paymentReference

                val parentUids = (latestFee.parentUids + listOfNotNull(latestFee.parentUid) + (student?.parentUids.orEmpty()) + listOfNotNull(student?.parentUid))
                    .distinct()
                    .take(10)
                val resolvedStudentUid = latestFee.studentUid?.takeIf { it.isNotBlank() } ?: student?.studentUid?.takeIf { it.isNotBlank() }
                val accessible = (latestFee.accessibleUids + staffAccessibleUids(school, uid) + listOfNotNull(resolvedStudentUid)).distinct().take(50)

                val admissionNo = student?.admissionNo ?: ""
                val sectionName = latestFee.section.ifBlank { student?.section ?: "" }
                val academicYearId = latestFee.academicYearId.ifBlank { student?.academicYearId ?: "" }
                val academicYear = latestFee.academicYear.ifBlank { student?.academicYear ?: school.academicYear }

                val feeUpdates = mutableMapOf<String, Any>(
                    "paidAmountInr" to newPaidTotal,
                    "status" to newStatus.name,
                    "lastPaymentDate" to cleanDate,
                    "receiptNumber" to receiptNumber,
                    "paymentMethod" to paymentMethod.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!cleanRef.isNullOrBlank()) feeUpdates["paymentReference"] = cleanRef
                if (!resolvedStudentUid.isNullOrBlank()) feeUpdates["studentUid"] = resolvedStudentUid.take(128)
                if (parentUids.isNotEmpty()) {
                    feeUpdates["parentUid"] = parentUids.first()
                    feeUpdates["parentUids"] = parentUids
                }
                tx.update(feeRef, feeUpdates)

                val paymentPayload = mutableMapOf<String, Any>(
                    "schoolId" to school.id,
                    "schoolOwnerId" to school.ownerId,
                    "accessibleUids" to accessible,
                    "feeId" to fee.id,
                    "feeTitle" to latestFee.title.take(80),
                    "category" to latestFee.category.ifBlank { FeeCategory.TUITION.name }.take(40),
                    "studentId" to latestFee.studentId,
                    "studentName" to latestFee.studentName.take(80),
                    "admissionNo" to admissionNo.take(40),
                    "className" to latestFee.className.take(40),
                    "section" to sectionName.take(20),
                    "academicYearId" to academicYearId.take(128),
                    "academicYear" to academicYear.take(40),
                    "receiptNumber" to receiptNumber,
                    "totalInvoiceAmountInr" to netPayable,
                    "amountPaidInr" to amountPaidInr,
                    "remainingBalanceInr" to newRemaining,
                    "paymentDate" to cleanDate,
                    "paymentMethod" to paymentMethod.name,
                    "recordedByUid" to uid,
                    "recordedByName" to cleanCollector,
                    "schoolName" to school.schoolName.take(120),
                    "createdAt" to FieldValue.serverTimestamp()
                )
                if (cleanCustomMethod != null) paymentPayload["customMethodName"] = cleanCustomMethod
                if (!cleanRef.isNullOrBlank()) paymentPayload["referenceNumber"] = cleanRef
                if (cleanRemarks != null) paymentPayload["remarks"] = cleanRemarks
                if (!resolvedStudentUid.isNullOrBlank()) paymentPayload["studentUid"] = resolvedStudentUid.take(128)
                if (parentUids.isNotEmpty()) {
                    paymentPayload["parentUid"] = parentUids.first()
                    paymentPayload["parentUids"] = parentUids
                }
                tx.set(paymentRef, paymentPayload)

                FeePaymentRecord(
                    id = paymentRef.id,
                    schoolId = school.id,
                    schoolOwnerId = school.ownerId,
                    accessibleUids = accessible,
                    feeId = fee.id,
                    feeTitle = latestFee.title,
                    category = latestFee.category.ifBlank { FeeCategory.TUITION.name },
                    studentId = latestFee.studentId,
                    studentName = latestFee.studentName,
                    admissionNo = admissionNo,
                    className = latestFee.className,
                    section = sectionName,
                    academicYearId = academicYearId,
                    academicYear = academicYear,
                    receiptNumber = receiptNumber,
                    totalInvoiceAmountInr = netPayable,
                    amountPaidInr = amountPaidInr,
                    remainingBalanceInr = newRemaining,
                    paymentDate = cleanDate,
                    paymentMethod = paymentMethod.name,
                    customMethodName = cleanCustomMethod,
                    referenceNumber = cleanRef,
                    remarks = cleanRemarks,
                    recordedByUid = uid,
                    recordedByName = cleanCollector,
                    schoolName = school.schoolName,
                    parentUid = parentUids.firstOrNull(),
                    parentUids = parentUids,
                    studentUid = resolvedStudentUid
                )
            }.await()

            writeAuditLog(
                school = school,
                action = "FEE_PAYMENT_RECORDED",
                details = "Receipt ${issuedRecord.receiptNumber} • ₹${issuedRecord.amountPaidInr} paid by ${issuedRecord.studentName} (balance ₹${issuedRecord.remainingBalanceInr})"
            )

            val recipients = (issuedRecord.parentUids + listOfNotNull(issuedRecord.studentUid)).filter { it.isNotBlank() }.distinct()
            if (recipients.isNotEmpty()) {
                emitTargetedNotificationBestEffort(
                    school = school,
                    title = "Fee Receipt ${issuedRecord.receiptNumber}",
                    message = "₹${issuedRecord.amountPaidInr} received for ${issuedRecord.studentName} (${issuedRecord.feeTitle}). Balance: ₹${issuedRecord.remainingBalanceInr}.",
                    category = "FEE_ALERT",
                    targetRole = if (issuedRecord.parentUids.isNotEmpty()) "PARENT" else "STUDENT",
                    senderName = cleanCollector,
                    targetUids = recipients,
                    studentId = issuedRecord.studentId,
                    dedupKey = "fee_rcp_${issuedRecord.id}",
                    deepLinkSection = "FEES"
                )
            }

            Result.success(issuedRecord)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun syncOverdueFeeReminders(
        school: School,
        fees: List<FeeRecord>,
        todayDateKey: String
    ): Int {
        val overdue = fees.filter { Phase4Validator.isInvoiceOverdue(it, todayDateKey) }
        var sent = 0
        overdue.forEach { fee ->
            val recipients = (fee.parentUids + listOfNotNull(fee.parentUid) + listOfNotNull(fee.studentUid))
                .filter { it.isNotBlank() }.distinct()
            if (recipients.isNotEmpty()) {
                val monthKey = todayDateKey.take(7)
                val dedupKey = "fee_overdue_${fee.id}_$monthKey"
                val created = emitTargetedNotificationBestEffort(
                    school = school,
                    title = "Overdue Fee Reminder: ${fee.title}",
                    message = "₹${fee.pendingAmountInr} pending for ${fee.studentName} (Due ${fee.dueDate}). Please pay or submit reference.",
                    category = "FEE_ALERT",
                    targetRole = if (fee.parentUids.isNotEmpty() || !fee.parentUid.isNullOrBlank()) "PARENT" else "STUDENT",
                    senderName = school.schoolName,
                    targetUids = recipients,
                    studentId = fee.studentId,
                    dedupKey = dedupKey,
                    deepLinkSection = "FEES"
                )
                if (created) sent++
            }
        }
        return sent
    }

    private suspend fun emitTargetedNotificationBestEffort(
        school: School,
        title: String,
        message: String,
        category: String,
        targetRole: String,
        senderName: String,
        targetUids: List<String>,
        studentId: String,
        dedupKey: String,
        deepLinkSection: String
    ): Boolean {
        return try {
            val safeId = dedupKey.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
            val docRef = db.collection("schools").document(school.id).collection("notifications").document(safeId)
            if (docRef.get().await().exists()) return false
            val cleanTargetUids = targetUids.filter { it.isNotBlank() }.distinct().take(50)
            val accessible = (listOf(school.ownerId) + cleanTargetUids).distinct().take(50)
            val payload = mutableMapOf<String, Any>(
                "schoolId" to school.id,
                "schoolOwnerId" to school.ownerId,
                "accessibleUids" to accessible,
                "title" to title.trim().take(100),
                "message" to message.trim().take(500),
                "category" to category,
                "targetRole" to targetRole,
                "senderName" to senderName.trim().take(80).ifEmpty { school.schoolName.take(80) },
                "targetUids" to cleanTargetUids,
                "studentId" to studentId.take(128),
                "dedupKey" to dedupKey.take(160),
                "deepLinkSection" to deepLinkSection.take(40),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            true
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }
}
