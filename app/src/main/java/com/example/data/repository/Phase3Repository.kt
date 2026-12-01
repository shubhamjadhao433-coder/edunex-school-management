package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.AcademicYear
import com.example.data.model.ClassSection
import com.example.data.model.IdCardRecord
import com.example.data.model.ParentLinkStatus
import com.example.data.model.ParentProfile
import com.example.data.model.ParentStudentLink
import com.example.data.model.PersonDocument
import com.example.data.model.Phase3Validator
import com.example.data.model.School
import com.example.data.model.SchoolClass
import com.example.data.model.StaffCategory
import com.example.data.model.StaffMember
import com.example.data.model.Student
import com.example.data.model.StudentEnrollment
import com.example.data.model.StudentMedicalNote
import com.example.data.model.StudentPromotionRecord
import com.example.data.model.StudentTransferRecord
import com.example.data.model.SubjectItem
import com.example.data.model.Teacher
import com.example.data.model.TeacherClassAssignment
import com.example.data.model.TeacherSubjectAssignment
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class Phase3Repository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun schoolDoc(schoolId: String) = db.collection("schools").document(schoolId)

    private fun <T> Flow<T>.logErrors(uid: String, operation: OperationType, path: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(exceptionToLog, operation, path)
            }
            throw error
        }

    private fun staffAccessibleUids(school: School, actorUid: String): List<String> =
        (listOf(school.ownerId, actorUid) + school.memberUids).distinct().take(50)

    // ==================== OBSERVERS ====================

    fun observeLinkedStudentsForParent(schoolId: String, parentUid: String): Flow<List<Student>> = flow {
        require(schoolId.isNotBlank() && parentUid.isNotBlank())
        val path = "schools/$schoolId/students"
        emitAll(
            schoolDoc(schoolId).collection("students")
                .whereArrayContains("parentUids", parentUid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Student::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.fullName }
                }
                .logErrors(parentUid, OperationType.LIST, path)
        )
    }

    fun observeSelfTeacherRecord(schoolId: String, uid: String): Flow<List<Teacher>> = flow {
        require(schoolId.isNotBlank() && uid.isNotBlank())
        val path = "schools/$schoolId/teachers"
        emitAll(
            schoolDoc(schoolId).collection("teachers")
                .whereEqualTo("teacherUid", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Teacher::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeStaff(schoolId: String, uid: String, canViewStaff: Boolean): Flow<List<StaffMember>> = flow {
        if (!canViewStaff) {
            emit(emptyList())
            return@flow
        }
        val path = "schools/$schoolId/staff"
        emitAll(
            schoolDoc(schoolId).collection("staff")
                .snapshots()
                .map { snap ->
                    snap.toObjects(StaffMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.fullName }
                }
                .logErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeAcademicYears(schoolId: String, uid: String): Flow<List<AcademicYear>> = flow {
        val path = "schools/$schoolId/academic_years"
        emitAll(
            schoolDoc(schoolId).collection("academic_years")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AcademicYear::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.startDate }
                }
                .logErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeSubjects(schoolId: String, uid: String): Flow<List<SubjectItem>> = flow {
        val path = "schools/$schoolId/subjects"
        emitAll(
            schoolDoc(schoolId).collection("subjects")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SubjectItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name }
                }
                .logErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeClasses(schoolId: String, uid: String): Flow<List<SchoolClass>> = flow {
        val path = "schools/$schoolId/classes"
        emitAll(
            schoolDoc(schoolId).collection("classes")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SchoolClass::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name }
                }
                .logErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeSections(schoolId: String, uid: String): Flow<List<ClassSection>> = flow {
        val path = "schools/$schoolId/sections"
        emitAll(
            schoolDoc(schoolId).collection("sections")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ClassSection::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { "${it.className}-${it.name}" }
                }
                .logErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeEnrollments(schoolId: String, uid: String, isLeadershipOrAdmin: Boolean): Flow<List<StudentEnrollment>> = flow {
        val path = "schools/$schoolId/student_enrollments"
        val col = schoolDoc(schoolId).collection("student_enrollments")
        val query = if (isLeadershipOrAdmin) col else col.whereArrayContains("accessibleUids", uid)
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(StudentEnrollment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeTeacherClassAssignments(schoolId: String, uid: String): Flow<List<TeacherClassAssignment>> = flow {
        val path = "schools/$schoolId/teacher_class_assignments"
        emitAll(
            schoolDoc(schoolId).collection("teacher_class_assignments")
                .snapshots()
                .map { snap ->
                    snap.toObjects(TeacherClassAssignment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeTeacherSubjectAssignments(schoolId: String, uid: String): Flow<List<TeacherSubjectAssignment>> = flow {
        val path = "schools/$schoolId/teacher_subject_assignments"
        emitAll(
            schoolDoc(schoolId).collection("teacher_subject_assignments")
                .snapshots()
                .map { snap ->
                    snap.toObjects(TeacherSubjectAssignment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeParents(schoolId: String, uid: String, isLeadershipOrAdmin: Boolean): Flow<List<ParentProfile>> = flow {
        val path = "schools/$schoolId/parents"
        val col = schoolDoc(schoolId).collection("parents")
        val query = if (isLeadershipOrAdmin) col else col.whereEqualTo("parentUid", uid)
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(ParentProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.fullName }
                }
                .logErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeParentStudentLinks(schoolId: String, uid: String, isLeadershipOrAdmin: Boolean): Flow<List<ParentStudentLink>> = flow {
        val path = "schools/$schoolId/parent_students"
        val col = schoolDoc(schoolId).collection("parent_students")
        val query = if (isLeadershipOrAdmin) {
            col
        } else {
            col.whereEqualTo("parentUid", uid).whereEqualTo("status", ParentLinkStatus.VERIFIED.name)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(ParentStudentLink::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeMedicalNotes(schoolId: String, uid: String, canViewMedical: Boolean): Flow<List<StudentMedicalNote>> = flow {
        if (!canViewMedical) {
            emit(emptyList())
            return@flow
        }
        val path = "schools/$schoolId/student_medical_notes"
        emitAll(
            schoolDoc(schoolId).collection("student_medical_notes")
                .snapshots()
                .map { snap ->
                    snap.toObjects(StudentMedicalNote::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeStudentDocuments(schoolId: String, uid: String, isLeadershipOrAdmin: Boolean): Flow<List<PersonDocument>> = flow {
        val path = "schools/$schoolId/student_documents"
        val col = schoolDoc(schoolId).collection("student_documents")
        val query = if (isLeadershipOrAdmin) {
            col
        } else {
            col.whereEqualTo("restrictedAccess", false).whereArrayContains("accessibleUids", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(PersonDocument::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeEmployeeDocuments(schoolId: String, uid: String, isLeadershipOrAdmin: Boolean): Flow<List<PersonDocument>> = flow {
        val path = "schools/$schoolId/employee_documents"
        val col = schoolDoc(schoolId).collection("employee_documents")
        val query = if (isLeadershipOrAdmin) {
            col
        } else {
            col.whereEqualTo("restrictedAccess", false).whereEqualTo("ownerEntityId", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(PersonDocument::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeTransfers(schoolId: String, uid: String, isLeadershipOrAdmin: Boolean): Flow<List<StudentTransferRecord>> = flow {
        val path = "schools/$schoolId/student_transfers"
        val col = schoolDoc(schoolId).collection("student_transfers")
        val query = if (isLeadershipOrAdmin) col else col.whereArrayContains("accessibleUids", uid)
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(StudentTransferRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logErrors(uid, OperationType.LIST, path)
        )
    }

    fun observePromotions(schoolId: String, uid: String, isLeadershipOrAdmin: Boolean): Flow<List<StudentPromotionRecord>> = flow {
        val path = "schools/$schoolId/student_promotions"
        val col = schoolDoc(schoolId).collection("student_promotions")
        val query = if (isLeadershipOrAdmin) col else col.whereArrayContains("accessibleUids", uid)
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(StudentPromotionRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeIdCards(schoolId: String, uid: String, isLeadershipOrAdmin: Boolean): Flow<List<IdCardRecord>> = flow {
        val path = "schools/$schoolId/student_id_cards"
        val col = schoolDoc(schoolId).collection("student_id_cards")
        val query = if (isLeadershipOrAdmin) col else col.whereArrayContains("accessibleUids", uid)
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(IdCardRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logErrors(uid, OperationType.LIST, path)
        )
    }

    // ==================== STUDENT LIFECYCLE ====================

    suspend fun saveStudentFull(
        school: School,
        existingStudents: List<Student>,
        editingStudent: Student?,
        admissionNo: String,
        fullName: String,
        photoName: String?,
        photoUri: String?,
        dateOfBirth: String,
        gender: String,
        bloodGroup: String?,
        nationality: String,
        address: String,
        pinCode: String,
        admissionDate: String,
        academicYearId: String,
        academicYear: String,
        classId: String,
        className: String,
        sectionId: String,
        section: String,
        rollNumber: Long,
        previousSchool: String?,
        previousClass: String?,
        fatherName: String,
        motherName: String,
        guardianName: String?,
        parentPhone: String,
        secondaryPhone: String?,
        parentEmail: String?,
        relationship: String,
        guardianAddress: String,
        emergencyContact: String,
        medicalAllergies: String,
        medicalConditions: String,
        medicalInstructions: String,
        canWriteMedical: Boolean
    ): Result<String> {
        var path = "schools/${school.id}/students"
        return try {
            val uid = requireUserId()
            if (editingStudent == null) {
                require(school.verificationStatus == com.example.data.model.VerificationStatus.APPROVED.name) {
                    "Institution must be APPROVED by Super Admin before admitting students."
                }
            }
            val primaryParentDisplay = fatherName.trim().ifEmpty { guardianName?.trim().orEmpty() }
                .ifEmpty { motherName.trim() }
            val err = Phase3Validator.validateStudentInput(
                admissionNo, fullName, className, section, rollNumber,
                primaryParentDisplay, parentPhone, pinCode
            )
            require(err == null) { err ?: "Invalid student details" }
            require(
                Phase3Validator.isAdmissionNoUnique(admissionNo, existingStudents, editingStudent?.id)
            ) { "Admission number ${admissionNo.trim()} already exists in this school." }

            val cleanAdm = admissionNo.trim()
            val cleanName = fullName.trim()
            val cleanClass = className.trim()
            val cleanSection = section.trim().uppercase(Locale.ROOT)
            val cleanYear = academicYear.trim().ifEmpty { school.academicYear }
            val resolvedYearId = academicYearId.ifBlank { Phase3Validator.normalizeKey(cleanYear) }

            val col = schoolDoc(school.id).collection("students")
            val docRef = if (editingStudent != null) col.document(editingStudent.id) else col.document()
            path = docRef.path
            val accessible = staffAccessibleUids(school, uid)

            val batch = db.batch()
            if (editingStudent == null) {
                val payload = mapOf(
                    "schoolId" to school.id,
                    "schoolOwnerId" to school.ownerId,
                    "accessibleUids" to accessible,
                    "admissionNo" to cleanAdm,
                    "fullName" to cleanName,
                    "className" to cleanClass,
                    "section" to cleanSection,
                    "rollNumber" to rollNumber,
                    "parentName" to primaryParentDisplay,
                    "parentPhone" to parentPhone.trim(),
                    "parentEmail" to parentEmail?.trim()?.takeIf { it.isNotBlank() }?.take(120),
                    "parentUids" to emptyList<String>(),
                    "academicYearId" to resolvedYearId,
                    "academicYear" to cleanYear,
                    "classId" to classId,
                    "sectionId" to sectionId,
                    "photoName" to photoName?.takeIf { it.isNotBlank() },
                    "photoUri" to photoUri?.takeIf { it.isNotBlank() },
                    "dateOfBirth" to dateOfBirth.trim(),
                    "gender" to gender.trim(),
                    "bloodGroup" to bloodGroup?.trim()?.takeIf { it.isNotBlank() },
                    "nationality" to nationality.trim().ifEmpty { "Indian" },
                    "address" to address.trim(),
                    "pinCode" to pinCode.trim(),
                    "admissionDate" to admissionDate.trim(),
                    "previousSchool" to previousSchool?.trim()?.takeIf { it.isNotBlank() },
                    "previousClass" to previousClass?.trim()?.takeIf { it.isNotBlank() },
                    "fatherName" to fatherName.trim(),
                    "motherName" to motherName.trim(),
                    "guardianName" to guardianName?.trim()?.takeIf { it.isNotBlank() },
                    "secondaryPhone" to secondaryPhone?.trim()?.takeIf { it.isNotBlank() },
                    "relationship" to relationship.trim().ifEmpty { "Parent" },
                    "guardianAddress" to guardianAddress.trim(),
                    "emergencyContact" to emergencyContact.trim(),
                    "archived" to false,
                    "status" to "ACTIVE",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                batch.set(docRef, payload)
            } else {
                val updates = mutableMapOf<String, Any>(
                    "admissionNo" to cleanAdm,
                    "fullName" to cleanName,
                    "className" to cleanClass,
                    "section" to cleanSection,
                    "rollNumber" to rollNumber,
                    "parentName" to primaryParentDisplay,
                    "parentPhone" to parentPhone.trim(),
                    "academicYearId" to resolvedYearId,
                    "academicYear" to cleanYear,
                    "classId" to classId,
                    "sectionId" to sectionId,
                    "dateOfBirth" to dateOfBirth.trim(),
                    "gender" to gender.trim(),
                    "nationality" to nationality.trim().ifEmpty { "Indian" },
                    "address" to address.trim(),
                    "pinCode" to pinCode.trim(),
                    "admissionDate" to admissionDate.trim(),
                    "fatherName" to fatherName.trim(),
                    "motherName" to motherName.trim(),
                    "relationship" to relationship.trim().ifEmpty { "Parent" },
                    "guardianAddress" to guardianAddress.trim(),
                    "emergencyContact" to emergencyContact.trim(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                parentEmail?.trim()?.let { updates["parentEmail"] = it }
                photoName?.takeIf { it.isNotBlank() }?.let { updates["photoName"] = it }
                photoUri?.takeIf { it.isNotBlank() }?.let { updates["photoUri"] = it }
                bloodGroup?.trim()?.let { updates["bloodGroup"] = it }
                previousSchool?.trim()?.let { updates["previousSchool"] = it }
                previousClass?.trim()?.let { updates["previousClass"] = it }
                guardianName?.trim()?.let { updates["guardianName"] = it }
                secondaryPhone?.trim()?.let { updates["secondaryPhone"] = it }
                batch.update(docRef, updates)
            }

            // Deterministic Year Enrollment record
            val enrollmentId = Phase3Validator.deterministicEnrollmentId(docRef.id, resolvedYearId)
            val enrollmentRef = schoolDoc(school.id).collection("student_enrollments").document(enrollmentId)
            val enrollmentAccessible = (accessible + (editingStudent?.parentUids ?: emptyList()) + listOfNotNull(editingStudent?.studentUid)).distinct().take(50)
            batch.set(
                enrollmentRef,
                mapOf(
                    "schoolId" to school.id,
                    "schoolOwnerId" to school.ownerId,
                    "accessibleUids" to enrollmentAccessible,
                    "studentId" to docRef.id,
                    "studentName" to cleanName,
                    "admissionNo" to cleanAdm,
                    "academicYearId" to resolvedYearId,
                    "academicYearName" to cleanYear,
                    "classId" to classId,
                    "className" to cleanClass,
                    "sectionId" to sectionId,
                    "sectionName" to cleanSection,
                    "rollNumber" to rollNumber,
                    "status" to "ENROLLED",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            // Restricted medical notes (if authorized & provided)
            if (canWriteMedical && (medicalAllergies.isNotBlank() || medicalConditions.isNotBlank() || medicalInstructions.isNotBlank())) {
                val medRef = schoolDoc(school.id).collection("student_medical_notes").document(docRef.id)
                batch.set(
                    medRef,
                    mapOf(
                        "schoolId" to school.id,
                        "schoolOwnerId" to school.ownerId,
                        "studentId" to docRef.id,
                        "studentName" to cleanName,
                        "allergies" to medicalAllergies.trim(),
                        "conditions" to medicalConditions.trim(),
                        "emergencyInstructions" to medicalInstructions.trim(),
                        "doctorContact" to emergencyContact.trim(),
                        "updatedByName" to (auth.currentUser?.displayName ?: "School Admin"),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()
            logAudit(
                school,
                if (editingStudent == null) "STUDENT_ADMITTED" else "STUDENT_UPDATED",
                "${if (editingStudent == null) "Admitted" else "Updated"} $cleanName ($cleanAdm • $cleanClass-$cleanSection)"
            )
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun archiveOrRestoreStudent(school: School, student: Student, archive: Boolean, reason: String = ""): Result<Unit> {
        val path = "schools/${school.id}/students/${student.id}"
        return try {
            requireUserId()
            schoolDoc(school.id).collection("students").document(student.id)
                .update(
                    mapOf(
                        "archived" to archive,
                        "status" to if (archive) "ARCHIVED" else "ACTIVE",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            logAudit(
                school,
                if (archive) "STUDENT_ARCHIVED" else "STUDENT_RESTORED",
                "${if (archive) "Archived" else "Restored"} ${student.fullName} (${student.admissionNo})",
                reason = reason.takeIf { it.isNotBlank() }
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveMedicalNote(
        school: School,
        student: Student,
        allergies: String,
        conditions: String,
        emergencyInstructions: String,
        doctorContact: String
    ): Result<Unit> {
        val ref = schoolDoc(school.id).collection("student_medical_notes").document(student.id)
        return try {
            requireUserId()
            val snap = ref.get().await()
            val payload = mutableMapOf<String, Any>(
                "schoolId" to school.id,
                "schoolOwnerId" to school.ownerId,
                "studentId" to student.id,
                "studentName" to student.fullName,
                "allergies" to allergies.trim(),
                "conditions" to conditions.trim(),
                "emergencyInstructions" to emergencyInstructions.trim(),
                "doctorContact" to doctorContact.trim(),
                "updatedByName" to (auth.currentUser?.displayName ?: "School Admin"),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!snap.exists()) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                ref.set(payload).await()
            } else {
                ref.update(payload).await()
            }
            logAudit(school, "MEDICAL_NOTE_UPDATED", "Updated restricted medical notes for ${student.fullName}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun transferStudent(
        school: School,
        student: Student,
        newClassId: String,
        newClassName: String,
        newSectionId: String,
        newSectionName: String,
        newRollNumber: Long,
        transferType: String,
        reason: String,
        markAsTransferredOut: Boolean = false
    ): Result<Unit> {
        val stuRef = schoolDoc(school.id).collection("students").document(student.id)
        return try {
            val uid = requireUserId()
            val actorName = auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "School Admin"
            val cleanClass = newClassName.trim().ifEmpty { student.className }
            val cleanSec = newSectionName.trim().uppercase(Locale.ROOT).ifEmpty { student.section }
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date())
            val accessible = (staffAccessibleUids(school, uid) + student.parentUids).distinct().take(50)

            val batch = db.batch()
            val stuUpdates = mutableMapOf<String, Any>(
                "classId" to newClassId,
                "className" to cleanClass,
                "sectionId" to newSectionId,
                "section" to cleanSec,
                "rollNumber" to newRollNumber,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (markAsTransferredOut) {
                stuUpdates["status"] = "TRANSFERRED"
                stuUpdates["archived"] = true
            }
            batch.update(stuRef, stuUpdates)

            val yearId = student.academicYearId.ifBlank { Phase3Validator.normalizeKey(student.academicYear.ifBlank { school.academicYear }) }
            val enrollRef = schoolDoc(school.id).collection("student_enrollments")
                .document(Phase3Validator.deterministicEnrollmentId(student.id, yearId))
            batch.set(
                enrollRef,
                mapOf(
                    "schoolId" to school.id,
                    "schoolOwnerId" to school.ownerId,
                    "accessibleUids" to accessible,
                    "studentId" to student.id,
                    "studentName" to student.fullName,
                    "admissionNo" to student.admissionNo,
                    "academicYearId" to yearId,
                    "academicYearName" to student.academicYear.ifBlank { school.academicYear },
                    "classId" to newClassId,
                    "className" to cleanClass,
                    "sectionId" to newSectionId,
                    "sectionName" to cleanSec,
                    "rollNumber" to newRollNumber,
                    "status" to if (markAsTransferredOut) "TRANSFERRED" else "ENROLLED",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val transferRef = schoolDoc(school.id).collection("student_transfers").document()
            batch.set(
                transferRef,
                mapOf(
                    "schoolId" to school.id,
                    "schoolOwnerId" to school.ownerId,
                    "accessibleUids" to accessible,
                    "studentId" to student.id,
                    "studentName" to student.fullName,
                    "admissionNo" to student.admissionNo,
                    "academicYearId" to yearId,
                    "previousClass" to student.className,
                    "previousSection" to student.section,
                    "newClass" to cleanClass,
                    "newSection" to cleanSec,
                    "transferType" to transferType,
                    "transferDate" to today,
                    "reason" to reason.trim(),
                    "authorizedByUid" to uid,
                    "authorizedByName" to actorName,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            logAudit(
                school,
                "STUDENT_TRANSFERRED",
                "Transferred ${student.fullName} from ${student.className}-${student.section} to $cleanClass-$cleanSec",
                reason = reason
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, stuRef.path)
            Result.failure(e)
        }
    }

    suspend fun promoteStudentsBatch(
        school: School,
        students: List<Student>,
        enrollments: List<StudentEnrollment>,
        targetYear: AcademicYear,
        targetClassId: String,
        targetClassName: String,
        targetSectionId: String,
        targetSectionName: String
    ): Result<Int> {
        val path = "schools/${school.id}/student_promotions"
        return try {
            val uid = requireUserId()
            require(students.isNotEmpty()) { "Select at least one student to promote" }
            val actorName = auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "School Admin"
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date())
            val cleanClass = targetClassName.trim()
            val cleanSec = targetSectionName.trim().uppercase(Locale.ROOT)
            require(cleanClass.isNotEmpty() && cleanSec.isNotEmpty()) { "Target class and section required" }

            val previews = Phase3Validator.buildPromotionPreview(
                students, enrollments, targetYear.id, cleanClass, cleanSec
            )
            val eligible = previews.filter { !it.alreadyEnrolledInTargetYear }
            require(eligible.isNotEmpty()) {
                "All selected students are already enrolled in ${targetYear.name}."
            }

            val batch = db.batch()
            val baseAccessible = staffAccessibleUids(school, uid)

            eligible.forEach { item ->
                val s = item.student
                val enrollmentId = Phase3Validator.deterministicEnrollmentId(s.id, targetYear.id)
                val enrollRef = schoolDoc(school.id).collection("student_enrollments").document(enrollmentId)
                // Verify server-side existence as well
                if (enrollRef.get().await().exists()) {
                    throw IllegalStateException("${s.fullName} is already enrolled in ${targetYear.name}")
                }
                val accessible = (baseAccessible + s.parentUids).distinct().take(50)

                val stuRef = schoolDoc(school.id).collection("students").document(s.id)
                batch.update(
                    stuRef,
                    mapOf(
                        "academicYearId" to targetYear.id,
                        "academicYear" to targetYear.name,
                        "classId" to targetClassId,
                        "className" to cleanClass,
                        "sectionId" to targetSectionId,
                        "section" to cleanSec,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                batch.set(
                    enrollRef,
                    mapOf(
                        "schoolId" to school.id,
                        "schoolOwnerId" to school.ownerId,
                        "accessibleUids" to accessible,
                        "studentId" to s.id,
                        "studentName" to s.fullName,
                        "admissionNo" to s.admissionNo,
                        "academicYearId" to targetYear.id,
                        "academicYearName" to targetYear.name,
                        "classId" to targetClassId,
                        "className" to cleanClass,
                        "sectionId" to targetSectionId,
                        "sectionName" to cleanSec,
                        "rollNumber" to s.rollNumber,
                        "status" to "ENROLLED",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val promoRef = schoolDoc(school.id).collection("student_promotions").document()
                batch.set(
                    promoRef,
                    mapOf(
                        "schoolId" to school.id,
                        "schoolOwnerId" to school.ownerId,
                        "accessibleUids" to accessible,
                        "studentId" to s.id,
                        "studentName" to s.fullName,
                        "admissionNo" to s.admissionNo,
                        "fromAcademicYearId" to s.academicYearId.ifBlank { Phase3Validator.normalizeKey(s.academicYear) },
                        "fromAcademicYearName" to s.academicYear.ifBlank { school.academicYear },
                        "toAcademicYearId" to targetYear.id,
                        "toAcademicYearName" to targetYear.name,
                        "fromClass" to s.className,
                        "fromSection" to s.section,
                        "toClass" to cleanClass,
                        "toSection" to cleanSec,
                        "promotionDate" to today,
                        "promotedByUid" to uid,
                        "promotedByName" to actorName,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()
            logAudit(
                school,
                "STUDENTS_PROMOTED",
                "Promoted ${eligible.size} student(s) to $cleanClass-$cleanSec (${targetYear.name})"
            )
            Result.success(eligible.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // ==================== TEACHERS & STAFF ====================

    suspend fun saveTeacherFull(
        school: School,
        existingTeachers: List<Teacher>,
        existingStaff: List<StaffMember>,
        editingTeacher: Teacher?,
        employeeCode: String,
        fullName: String,
        photoName: String?,
        photoUri: String?,
        dateOfBirth: String,
        gender: String,
        phone: String,
        email: String,
        address: String,
        qualification: String,
        specialization: String,
        experienceYears: Long,
        joiningDate: String,
        department: String,
        designation: String,
        assignedSubjects: String,
        assignedClasses: String,
        monthlySalaryInr: Long,
        status: String
    ): Result<String> {
        var path = "schools/${school.id}/teachers"
        return try {
            val uid = requireUserId()
            if (editingTeacher == null) {
                require(school.verificationStatus == com.example.data.model.VerificationStatus.APPROVED.name) {
                    "Institution must be APPROVED by Super Admin before adding teachers."
                }
            }
            require(fullName.trim().length in 2..80) { "Teacher full name must be 2 to 80 characters" }
            require(employeeCode.trim().isNotEmpty()) { "Employee ID is required" }
            require(
                Phase3Validator.isEmployeeCodeUnique(employeeCode, existingTeachers, existingStaff, editingTeacher?.id)
            ) { "Employee ID ${employeeCode.trim()} already exists in this school." }
            require(phone.trim().length in 7..20) { "Contact phone must be 7 to 20 digits" }
            require(email.trim().length in 3..120) { "Valid email is required" }

            val col = schoolDoc(school.id).collection("teachers")
            val docRef = if (editingTeacher != null) col.document(editingTeacher.id) else col.document()
            path = docRef.path
            val accessible = staffAccessibleUids(school, uid)
            val cleanSubject = assignedSubjects.trim().ifEmpty { specialization.trim().ifEmpty { "General" } }.take(60)
            val cleanClasses = assignedClasses.trim().ifEmpty { "Unassigned" }.take(80)

            val batch = db.batch()
            if (editingTeacher == null) {
                val payload = mapOf(
                    "schoolId" to school.id,
                    "schoolOwnerId" to school.ownerId,
                    "accessibleUids" to accessible,
                    "employeeCode" to employeeCode.trim(),
                    "fullName" to fullName.trim(),
                    "subject" to cleanSubject,
                    "assignedSubjects" to assignedSubjects.trim(),
                    "assignedClasses" to cleanClasses,
                    "phone" to phone.trim(),
                    "email" to email.trim(),
                    "monthlySalaryInr" to monthlySalaryInr.coerceIn(0L, 1000000L),
                    "photoName" to photoName?.takeIf { it.isNotBlank() },
                    "photoUri" to photoUri?.takeIf { it.isNotBlank() },
                    "dateOfBirth" to dateOfBirth.trim(),
                    "gender" to gender.trim(),
                    "address" to address.trim(),
                    "qualification" to qualification.trim(),
                    "specialization" to specialization.trim(),
                    "experienceYears" to experienceYears.coerceAtLeast(0L),
                    "joiningDate" to joiningDate.trim(),
                    "department" to department.trim().ifEmpty { "Academics" },
                    "designation" to designation.trim().ifEmpty { "Teacher" },
                    "archived" to false,
                    "status" to status,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                batch.set(docRef, payload)
            } else {
                val updates = mutableMapOf<String, Any>(
                    "employeeCode" to employeeCode.trim(),
                    "fullName" to fullName.trim(),
                    "subject" to cleanSubject,
                    "assignedSubjects" to assignedSubjects.trim(),
                    "assignedClasses" to cleanClasses,
                    "phone" to phone.trim(),
                    "email" to email.trim(),
                    "monthlySalaryInr" to monthlySalaryInr.coerceIn(0L, 1000000L),
                    "dateOfBirth" to dateOfBirth.trim(),
                    "gender" to gender.trim(),
                    "address" to address.trim(),
                    "qualification" to qualification.trim(),
                    "specialization" to specialization.trim(),
                    "experienceYears" to experienceYears.coerceAtLeast(0L),
                    "joiningDate" to joiningDate.trim(),
                    "department" to department.trim().ifEmpty { "Academics" },
                    "designation" to designation.trim().ifEmpty { "Teacher" },
                    "status" to status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                photoName?.takeIf { it.isNotBlank() }?.let { updates["photoName"] = it }
                photoUri?.takeIf { it.isNotBlank() }?.let { updates["photoUri"] = it }
                batch.update(docRef, updates)
            }

            // Sensitive HR Compensation record
            val hrRef = schoolDoc(school.id).collection("staff_hr_compensation").document(docRef.id)
            batch.set(
                hrRef,
                mapOf(
                    "schoolId" to school.id,
                    "schoolOwnerId" to school.ownerId,
                    "personId" to docRef.id,
                    "personType" to "TEACHER",
                    "fullName" to fullName.trim(),
                    "monthlySalaryInr" to monthlySalaryInr.coerceIn(0L, 1000000L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            logAudit(
                school,
                if (editingTeacher == null) "TEACHER_ADDED" else "TEACHER_UPDATED",
                "${if (editingTeacher == null) "Added" else "Updated"} teacher ${fullName.trim()} (${employeeCode.trim()})"
            )
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun archiveOrRestoreTeacher(school: School, teacher: Teacher, archive: Boolean): Result<Unit> {
        val ref = schoolDoc(school.id).collection("teachers").document(teacher.id)
        return try {
            requireUserId()
            ref.update(
                mapOf(
                    "archived" to archive,
                    "status" to if (archive) "ARCHIVED" else "ACTIVE",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAudit(school, if (archive) "TEACHER_ARCHIVED" else "TEACHER_RESTORED", "${teacher.fullName} (${teacher.employeeCode})")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun assignTeacherToClassAndSubjects(
        school: School,
        teacher: Teacher,
        schoolClass: SchoolClass,
        sectionName: String,
        subjects: List<SubjectItem>,
        isClassTeacher: Boolean
    ): Result<Unit> {
        val path = "schools/${school.id}/teacher_class_assignments"
        return try {
            val uid = requireUserId()
            val accessible = staffAccessibleUids(school, uid)
            val batch = db.batch()
            val cleanSec = sectionName.trim().uppercase(Locale.ROOT)
            val assignId = "${teacher.id}_${schoolClass.id}_${Phase3Validator.normalizeKey(cleanSec)}"
            val classAssignRef = schoolDoc(school.id).collection("teacher_class_assignments").document(assignId)
            batch.set(
                classAssignRef,
                mapOf(
                    "schoolId" to school.id,
                    "schoolOwnerId" to school.ownerId,
                    "accessibleUids" to accessible,
                    "teacherId" to teacher.id,
                    "teacherName" to teacher.fullName,
                    "classId" to schoolClass.id,
                    "className" to schoolClass.name,
                    "sectionId" to Phase3Validator.deterministicSectionId(schoolClass.id, cleanSec),
                    "sectionName" to cleanSec,
                    "academicYearId" to schoolClass.academicYearId,
                    "isClassTeacher" to isClassTeacher,
                    "status" to "ACTIVE",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            subjects.forEach { subj ->
                val sAssignId = "${teacher.id}_${schoolClass.id}_${subj.id}"
                val subjAssignRef = schoolDoc(school.id).collection("teacher_subject_assignments").document(sAssignId)
                batch.set(
                    subjAssignRef,
                    mapOf(
                        "schoolId" to school.id,
                        "schoolOwnerId" to school.ownerId,
                        "accessibleUids" to accessible,
                        "teacherId" to teacher.id,
                        "teacherName" to teacher.fullName,
                        "subjectId" to subj.id,
                        "subjectName" to subj.name,
                        "classId" to schoolClass.id,
                        "className" to schoolClass.name,
                        "sectionName" to cleanSec,
                        "academicYearId" to schoolClass.academicYearId,
                        "status" to "ACTIVE",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            val classLabel = "${schoolClass.name}-$cleanSec"
            val mergedClasses = (teacher.assignedClasses.split(",").map { it.trim() }.filter { it.isNotEmpty() && it != "Unassigned" } + classLabel)
                .distinct().joinToString(", ").take(80)
            val mergedSubjects = (teacher.assignedSubjects.split(",").map { it.trim() }.filter { it.isNotEmpty() } + subjects.map { it.name })
                .distinct().joinToString(", ")
            batch.update(
                schoolDoc(school.id).collection("teachers").document(teacher.id),
                mapOf(
                    "assignedClasses" to mergedClasses.ifEmpty { classLabel },
                    "assignedSubjects" to mergedSubjects,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (isClassTeacher) {
                batch.update(
                    schoolDoc(school.id).collection("classes").document(schoolClass.id),
                    mapOf(
                        "classTeacherId" to teacher.id,
                        "classTeacherName" to teacher.fullName,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            logAudit(school, "TEACHER_ASSIGNED", "Assigned ${teacher.fullName} to $classLabel")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveStaffMember(
        school: School,
        existingStaff: List<StaffMember>,
        existingTeachers: List<Teacher>,
        editingStaff: StaffMember?,
        employeeCode: String,
        fullName: String,
        category: StaffCategory,
        department: String,
        designation: String,
        phone: String,
        email: String,
        address: String,
        joiningDate: String,
        photoName: String?,
        photoUri: String?,
        monthlySalaryInr: Long,
        status: String
    ): Result<String> {
        var path = "schools/${school.id}/staff"
        return try {
            val uid = requireUserId()
            if (editingStaff == null) {
                require(school.verificationStatus == com.example.data.model.VerificationStatus.APPROVED.name) {
                    "Institution must be APPROVED by Super Admin before adding staff."
                }
            }
            require(fullName.trim().length in 2..80) { "Staff full name must be 2 to 80 characters" }
            require(employeeCode.trim().isNotEmpty()) { "Employee ID is required" }
            require(
                Phase3Validator.isEmployeeCodeUnique(employeeCode, existingTeachers, existingStaff, editingStaff?.id)
            ) { "Employee ID ${employeeCode.trim()} already exists in this school." }
            require(phone.trim().length in 7..20) { "Contact phone must be 7 to 20 digits" }

            val col = schoolDoc(school.id).collection("staff")
            val docRef = if (editingStaff != null) col.document(editingStaff.id) else col.document()
            path = docRef.path
            val accessible = staffAccessibleUids(school, uid)

            val batch = db.batch()
            if (editingStaff == null) {
                val payload = mapOf(
                    "schoolId" to school.id,
                    "schoolOwnerId" to school.ownerId,
                    "accessibleUids" to accessible,
                    "employeeCode" to employeeCode.trim(),
                    "fullName" to fullName.trim(),
                    "category" to category.name,
                    "department" to department.trim().ifEmpty { category.titleEn },
                    "designation" to designation.trim().ifEmpty { category.titleEn },
                    "phone" to phone.trim(),
                    "email" to email.trim(),
                    "address" to address.trim(),
                    "joiningDate" to joiningDate.trim(),
                    "photoName" to photoName?.takeIf { it.isNotBlank() },
                    "photoUri" to photoUri?.takeIf { it.isNotBlank() },
                    "monthlySalaryInr" to monthlySalaryInr.coerceIn(0L, 1000000L),
                    "status" to status,
                    "archived" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                batch.set(docRef, payload)
            } else {
                val updates = mutableMapOf<String, Any>(
                    "employeeCode" to employeeCode.trim(),
                    "fullName" to fullName.trim(),
                    "category" to category.name,
                    "department" to department.trim().ifEmpty { category.titleEn },
                    "designation" to designation.trim().ifEmpty { category.titleEn },
                    "phone" to phone.trim(),
                    "email" to email.trim(),
                    "address" to address.trim(),
                    "joiningDate" to joiningDate.trim(),
                    "monthlySalaryInr" to monthlySalaryInr.coerceIn(0L, 1000000L),
                    "status" to status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                photoName?.takeIf { it.isNotBlank() }?.let { updates["photoName"] = it }
                photoUri?.takeIf { it.isNotBlank() }?.let { updates["photoUri"] = it }
                batch.update(docRef, updates)
            }

            val hrRef = schoolDoc(school.id).collection("staff_hr_compensation").document(docRef.id)
            batch.set(
                hrRef,
                mapOf(
                    "schoolId" to school.id,
                    "schoolOwnerId" to school.ownerId,
                    "personId" to docRef.id,
                    "personType" to "STAFF",
                    "fullName" to fullName.trim(),
                    "monthlySalaryInr" to monthlySalaryInr.coerceIn(0L, 1000000L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            logAudit(school, if (editingStaff == null) "STAFF_ADDED" else "STAFF_UPDATED", "${fullName.trim()} (${category.titleEn})")
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun archiveOrRestoreStaff(school: School, staff: StaffMember, archive: Boolean): Result<Unit> {
        val ref = schoolDoc(school.id).collection("staff").document(staff.id)
        return try {
            requireUserId()
            ref.update(
                mapOf(
                    "archived" to archive,
                    "status" to if (archive) "ARCHIVED" else "ACTIVE",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAudit(school, if (archive) "STAFF_ARCHIVED" else "STAFF_RESTORED", "${staff.fullName} (${staff.employeeCode})")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    // ==================== ACADEMIC STRUCTURE ====================

    suspend fun saveAcademicYear(
        school: School,
        existingYears: List<AcademicYear>,
        editingYear: AcademicYear?,
        name: String,
        startDate: String,
        endDate: String,
        markCurrent: Boolean
    ): Result<String> {
        var path = "schools/${school.id}/academic_years"
        return try {
            val uid = requireUserId()
            require(name.trim().length in 2..40) { "Academic year name required (e.g. 2026-27)" }
            require(
                !Phase3Validator.hasOverlappingAcademicYear(startDate, endDate, existingYears, editingYear?.id)
            ) { "Academic year dates are invalid or overlap an existing active academic year." }

            val col = schoolDoc(school.id).collection("academic_years")
            val docId = editingYear?.id ?: "ay_${Phase3Validator.normalizeKey(name)}"
            val docRef = col.document(docId)
            path = docRef.path
            val accessible = staffAccessibleUids(school, uid)

            val batch = db.batch()
            if (markCurrent) {
                existingYears.filter { it.isCurrent && it.id != docId }.forEach { other ->
                    batch.update(
                        col.document(other.id),
                        mapOf("isCurrent" to false, "updatedAt" to FieldValue.serverTimestamp())
                    )
                }
                batch.update(
                    schoolDoc(school.id),
                    mapOf("academicYear" to name.trim(), "updatedAt" to FieldValue.serverTimestamp())
                )
            }

            if (editingYear == null) {
                batch.set(
                    docRef,
                    mapOf(
                        "schoolId" to school.id,
                        "schoolOwnerId" to school.ownerId,
                        "accessibleUids" to accessible,
                        "name" to name.trim(),
                        "startDate" to startDate.trim(),
                        "endDate" to endDate.trim(),
                        "isCurrent" to markCurrent,
                        "status" to "ACTIVE",
                        "archived" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.update(
                    docRef,
                    mapOf(
                        "name" to name.trim(),
                        "startDate" to startDate.trim(),
                        "endDate" to endDate.trim(),
                        "isCurrent" to markCurrent,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            logAudit(school, "ACADEMIC_YEAR_SAVED", "${name.trim()} (Current=$markCurrent)")
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun archiveAcademicYear(school: School, year: AcademicYear): Result<Unit> {
        val ref = schoolDoc(school.id).collection("academic_years").document(year.id)
        return try {
            requireUserId()
            ref.update(
                mapOf(
                    "isCurrent" to false,
                    "archived" to true,
                    "status" to "ARCHIVED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAudit(school, "ACADEMIC_YEAR_ARCHIVED", "Archived ${year.name}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun saveSubject(
        school: School,
        editingSubject: SubjectItem?,
        name: String,
        code: String,
        department: String,
        description: String
    ): Result<String> {
        val col = schoolDoc(school.id).collection("subjects")
        val docRef = if (editingSubject != null) col.document(editingSubject.id) else col.document()
        return try {
            val uid = requireUserId()
            require(name.trim().isNotEmpty()) { "Subject name is required" }
            require(code.trim().isNotEmpty()) { "Subject code is required" }
            val accessible = staffAccessibleUids(school, uid)
            if (editingSubject == null) {
                docRef.set(
                    mapOf(
                        "schoolId" to school.id,
                        "schoolOwnerId" to school.ownerId,
                        "accessibleUids" to accessible,
                        "name" to name.trim(),
                        "code" to code.trim().uppercase(Locale.ROOT),
                        "department" to department.trim().ifEmpty { "Academics" },
                        "description" to description.trim(),
                        "status" to "ACTIVE",
                        "archived" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "name" to name.trim(),
                        "code" to code.trim().uppercase(Locale.ROOT),
                        "department" to department.trim().ifEmpty { "Academics" },
                        "description" to description.trim(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            logAudit(school, "SUBJECT_SAVED", "${name.trim()} (${code.trim().uppercase(Locale.ROOT)})")
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveSchoolClass(
        school: School,
        existingClasses: List<SchoolClass>,
        editingClass: SchoolClass?,
        academicYearId: String,
        academicYearName: String,
        name: String,
        code: String,
        classTeacher: Teacher?,
        capacity: Long,
        selectedSubjects: List<SubjectItem>
    ): Result<String> {
        val col = schoolDoc(school.id).collection("classes")
        val docRef = if (editingClass != null) col.document(editingClass.id) else col.document()
        return try {
            val uid = requireUserId()
            val cleanName = name.trim()
            require(cleanName.isNotEmpty()) { "Class name is required" }
            require(capacity in 1L..500L) { "Class capacity must be between 1 and 500" }
            val dup = existingClasses.any {
                it.id != editingClass?.id && !it.archived &&
                    it.academicYearId == academicYearId &&
                    it.name.trim().equals(cleanName, ignoreCase = true)
            }
            require(!dup) { "Class '$cleanName' already exists in $academicYearName" }

            val accessible = staffAccessibleUids(school, uid)
            if (editingClass == null) {
                docRef.set(
                    mapOf(
                        "schoolId" to school.id,
                        "schoolOwnerId" to school.ownerId,
                        "accessibleUids" to accessible,
                        "academicYearId" to academicYearId,
                        "academicYearName" to academicYearName,
                        "name" to cleanName,
                        "code" to code.trim().uppercase(Locale.ROOT).ifEmpty { Phase3Validator.normalizeKey(cleanName).uppercase(Locale.ROOT) },
                        "classTeacherId" to (classTeacher?.id ?: ""),
                        "classTeacherName" to (classTeacher?.fullName ?: ""),
                        "capacity" to capacity,
                        "subjectIds" to selectedSubjects.map { it.id },
                        "subjectNames" to selectedSubjects.map { it.name },
                        "status" to "ACTIVE",
                        "archived" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "name" to cleanName,
                        "code" to code.trim().uppercase(Locale.ROOT),
                        "classTeacherId" to (classTeacher?.id ?: ""),
                        "classTeacherName" to (classTeacher?.fullName ?: ""),
                        "capacity" to capacity,
                        "subjectIds" to selectedSubjects.map { it.id },
                        "subjectNames" to selectedSubjects.map { it.name },
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            logAudit(school, "CLASS_SAVED", "Saved $cleanName ($academicYearName)")
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun archiveSchoolClass(school: School, schoolClass: SchoolClass): Result<Unit> {
        val ref = schoolDoc(school.id).collection("classes").document(schoolClass.id)
        return try {
            requireUserId()
            ref.update(
                mapOf(
                    "archived" to true,
                    "status" to "ARCHIVED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAudit(school, "CLASS_ARCHIVED", "Archived ${schoolClass.name}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun saveClassSection(
        school: School,
        existingSections: List<ClassSection>,
        editingSection: ClassSection?,
        schoolClass: SchoolClass,
        sectionName: String,
        classTeacher: Teacher?,
        capacity: Long
    ): Result<String> {
        val cleanName = sectionName.trim().uppercase(Locale.ROOT)
        val col = schoolDoc(school.id).collection("sections")
        val targetId = editingSection?.id ?: Phase3Validator.deterministicSectionId(schoolClass.id, cleanName)
        val docRef = col.document(targetId)
        return try {
            val uid = requireUserId()
            require(cleanName.isNotEmpty() && cleanName.length <= 10) { "Section name must be 1 to 10 characters" }
            require(capacity in 1L..250L) { "Section capacity must be between 1 and 250" }
            require(
                Phase3Validator.isSectionNameUnique(
                    schoolClass.id,
                    schoolClass.academicYearId,
                    cleanName,
                    existingSections,
                    editingSection?.id
                )
            ) { "Section '$cleanName' already exists in ${schoolClass.name} (${schoolClass.academicYearName})." }

            val accessible = staffAccessibleUids(school, uid)
            if (editingSection == null) {
                docRef.set(
                    mapOf(
                        "schoolId" to school.id,
                        "schoolOwnerId" to school.ownerId,
                        "accessibleUids" to accessible,
                        "classId" to schoolClass.id,
                        "className" to schoolClass.name,
                        "academicYearId" to schoolClass.academicYearId,
                        "academicYearName" to schoolClass.academicYearName,
                        "name" to cleanName,
                        "normalizedName" to Phase3Validator.normalizeKey(cleanName),
                        "classTeacherId" to (classTeacher?.id ?: ""),
                        "classTeacherName" to (classTeacher?.fullName ?: ""),
                        "capacity" to capacity,
                        "status" to "ACTIVE",
                        "archived" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "classTeacherId" to (classTeacher?.id ?: ""),
                        "classTeacherName" to (classTeacher?.fullName ?: ""),
                        "capacity" to capacity,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            logAudit(school, "SECTION_SAVED", "Saved ${schoolClass.name}-$cleanName")
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun archiveClassSection(school: School, section: ClassSection): Result<Unit> {
        val ref = schoolDoc(school.id).collection("sections").document(section.id)
        return try {
            requireUserId()
            ref.update(
                mapOf(
                    "archived" to true,
                    "status" to "ARCHIVED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAudit(school, "SECTION_ARCHIVED", "Archived ${section.className}-${section.name}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    // ==================== PARENT LINKING & DOCUMENTS ====================

    suspend fun createOrLinkParentToStudent(
        school: School,
        student: Student,
        existingLinks: List<ParentStudentLink>,
        parentFullName: String,
        parentPhone: String,
        parentEmail: String,
        secondaryGuardianName: String?,
        secondaryGuardianPhone: String?,
        parentUid: String?,
        relationship: String,
        isPrimaryGuardian: Boolean,
        verifiedImmediately: Boolean
    ): Result<Unit> {
        val path = "schools/${school.id}/parent_students"
        return try {
            val uid = requireUserId()
            require(parentFullName.trim().length in 2..80) { "Parent full name required" }
            require(parentPhone.trim().length in 7..20) { "Verified parent contact phone required" }
            val activeCount = Phase3Validator.countVerifiedParentsForStudent(student.id, existingLinks)
            val parentKey = parentUid?.trim()?.takeIf { it.isNotBlank() }
                ?: "par_${Phase3Validator.normalizeKey(parentPhone)}"
            val linkId = Phase3Validator.deterministicParentLinkId(parentKey, student.id)
            val alreadyExists = existingLinks.any { it.id == linkId && it.status != ParentLinkStatus.REVOKED.name }
            if (!alreadyExists && activeCount >= 2) {
                throw IllegalStateException("This student already has two active guardians linked. Revoke one before adding another.")
            }

            val accessible = staffAccessibleUids(school, uid)
            val batch = db.batch()
            val parentRef = schoolDoc(school.id).collection("parents").document(parentKey)
            val parentPayload = mutableMapOf<String, Any>(
                "schoolId" to school.id,
                "schoolOwnerId" to school.ownerId,
                "accessibleUids" to (accessible + listOfNotNull(parentUid?.trim()?.takeIf { it.isNotBlank() })).distinct().take(50),
                "fullName" to parentFullName.trim(),
                "phone" to parentPhone.trim(),
                "email" to parentEmail.trim(),
                "address" to student.guardianAddress.ifBlank { student.address },
                "status" to "ACTIVE",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            parentUid?.trim()?.takeIf { it.isNotBlank() }?.let { parentPayload["parentUid"] = it }
            secondaryGuardianName?.trim()?.takeIf { it.isNotBlank() }?.let { parentPayload["secondaryGuardianName"] = it }
            secondaryGuardianPhone?.trim()?.takeIf { it.isNotBlank() }?.let { parentPayload["secondaryGuardianPhone"] = it }
            batch.set(parentRef, parentPayload)

            val cleanParentUid = parentUid?.trim()?.takeIf { it.isNotBlank() }
            val status = if (verifiedImmediately && cleanParentUid != null) {
                ParentLinkStatus.VERIFIED.name
            } else if (verifiedImmediately) {
                ParentLinkStatus.VERIFIED.name
            } else {
                ParentLinkStatus.PENDING.name
            }
            val linkRef = schoolDoc(school.id).collection("parent_students").document(linkId)
            val linkPayload = mutableMapOf<String, Any>(
                "schoolId" to school.id,
                "schoolOwnerId" to school.ownerId,
                "parentId" to parentKey,
                "parentName" to parentFullName.trim(),
                "parentPhone" to parentPhone.trim(),
                "parentEmail" to parentEmail.trim(),
                "studentId" to student.id,
                "studentName" to student.fullName,
                "admissionNo" to student.admissionNo,
                "className" to student.className,
                "section" to student.section,
                "relationship" to relationship.trim().ifEmpty { "Parent" },
                "isPrimaryGuardian" to isPrimaryGuardian,
                "inviteCode" to "PAR-${(10000..99999).random()}",
                "status" to status,
                "verifiedByName" to (auth.currentUser?.displayName ?: "School Admin"),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanParentUid != null) linkPayload["parentUid"] = cleanParentUid
            batch.set(linkRef, linkPayload)

            if (cleanParentUid != null && status == ParentLinkStatus.VERIFIED.name) {
                val stuRef = schoolDoc(school.id).collection("students").document(student.id)
                val updatedParentUids = (student.parentUids + cleanParentUid).distinct()
                batch.update(
                    stuRef,
                    mapOf(
                        "parentUid" to (student.parentUid ?: cleanParentUid),
                        "parentUids" to updatedParentUids,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            logAudit(
                school,
                "PARENT_LINKED",
                "Linked ${parentFullName.trim()} to ${student.fullName} ($status)"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateParentLinkStatus(
        school: School,
        link: ParentStudentLink,
        student: Student?,
        newStatus: ParentLinkStatus
    ): Result<Unit> {
        val linkRef = schoolDoc(school.id).collection("parent_students").document(link.id)
        return try {
            requireUserId()
            val batch = db.batch()
            batch.update(
                linkRef,
                mapOf(
                    "status" to newStatus.name,
                    "verifiedByName" to (auth.currentUser?.displayName ?: "School Admin"),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val pUid = link.parentUid?.takeIf { it.isNotBlank() }
            if (student != null && pUid != null) {
                val stuRef = schoolDoc(school.id).collection("students").document(student.id)
                val nextUids = when (newStatus) {
                    ParentLinkStatus.VERIFIED -> (student.parentUids + pUid).distinct()
                    ParentLinkStatus.REVOKED, ParentLinkStatus.PENDING -> student.parentUids.filterNot { it == pUid }
                }
                batch.update(
                    stuRef,
                    mapOf(
                        "parentUids" to nextUids,
                        "parentUid" to (nextUids.firstOrNull() ?: ""),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            logAudit(
                school,
                "PARENT_LINK_${newStatus.name}",
                "${newStatus.name} parent link for ${link.parentName} -> ${link.studentName}"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, linkRef.path)
            Result.failure(e)
        }
    }

    suspend fun uploadPersonDocument(
        school: School,
        isStudentDocument: Boolean,
        ownerEntityId: String,
        ownerName: String,
        category: String,
        fileName: String,
        fileUri: String?,
        restrictedAccess: Boolean,
        extraAccessibleUids: List<String> = emptyList()
    ): Result<Unit> {
        val colName = if (isStudentDocument) "student_documents" else "employee_documents"
        val docRef = schoolDoc(school.id).collection(colName).document()
        return try {
            val uid = requireUserId()
            require(fileName.trim().isNotEmpty()) { "Document filename is required" }
            val accessible = if (restrictedAccess) {
                listOf(school.ownerId, uid).distinct()
            } else {
                (staffAccessibleUids(school, uid) + extraAccessibleUids).distinct().take(50)
            }
            val payload = mutableMapOf<String, Any>(
                "schoolId" to school.id,
                "schoolOwnerId" to school.ownerId,
                "accessibleUids" to accessible,
                "personType" to if (isStudentDocument) "STUDENT" else "EMPLOYEE",
                "ownerEntityId" to ownerEntityId,
                "ownerName" to ownerName,
                "category" to category.trim().ifEmpty { "General" },
                "fileName" to fileName.trim().take(120),
                "restrictedAccess" to restrictedAccess,
                "uploadedByUid" to uid,
                "uploadedByName" to (auth.currentUser?.displayName ?: "School Admin"),
                "status" to "ACTIVE",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            fileUri?.takeIf { it.isNotBlank() }?.let { payload["fileUri"] = it }
            docRef.set(payload).await()
            logAudit(school, "DOCUMENT_UPLOADED", "Uploaded ${fileName.trim()} for $ownerName (Restricted=$restrictedAccess)")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun recordIdCardIssuance(
        school: School,
        personType: String,
        personId: String,
        personName: String,
        identifierCode: String,
        subtitle: String,
        academicYear: String,
        contactPhone: String,
        parentUids: List<String> = emptyList(),
        studentUid: String? = null
    ): Result<String> {
        val cardId = "${personType.lowercase(Locale.ROOT)}_$personId"
        val ref = schoolDoc(school.id).collection("student_id_cards").document(cardId)
        return try {
            val uid = requireUserId()
            val serial = "ID-${school.joinCode}-${(10000..99999).random()}"
            val accessible = (staffAccessibleUids(school, uid) + parentUids + listOfNotNull(studentUid?.takeIf { it.isNotBlank() })).distinct().take(50)
            ref.set(
                mapOf(
                    "schoolId" to school.id,
                    "schoolOwnerId" to school.ownerId,
                    "accessibleUids" to accessible,
                    "personType" to personType,
                    "personId" to personId,
                    "personName" to personName,
                    "identifierCode" to identifierCode,
                    "subtitle" to subtitle,
                    "academicYear" to academicYear.ifBlank { school.academicYear },
                    "cardSerial" to serial,
                    "contactPhone" to contactPhone,
                    "issuedByName" to (auth.currentUser?.displayName ?: "School Admin"),
                    "status" to "ACTIVE",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAudit(school, "ID_CARD_GENERATED", "Generated $personType ID Card $serial for $personName")
            Result.success(serial)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    private suspend fun logAudit(
        school: School,
        action: String,
        details: String,
        reason: String? = null
    ) {
        try {
            val user = auth.currentUser ?: return
            val docRef = db.collection("audit_logs").document()
            val payload = mutableMapOf<String, Any>(
                "actorUid" to user.uid,
                "actorName" to (user.displayName?.takeIf { it.isNotBlank() } ?: user.email ?: "User").take(80),
                "schoolId" to school.id.take(128),
                "schoolOwnerId" to school.ownerId.take(128),
                "schoolName" to school.schoolName.take(120),
                "action" to action.take(100),
                "details" to details.take(300),
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (!reason.isNullOrBlank()) payload["reason"] = reason.trim().take(300)
            docRef.set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Non-blocking audit trail
        }
    }
}
