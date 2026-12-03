import {
  arrayUnion,
  collection,
  doc,
  getDoc,
  onSnapshot,
  query,
  runTransaction,
  serverTimestamp,
  setDoc,
  updateDoc,
  where,
  writeBatch,
  type Firestore,
  type Unsubscribe,
} from "firebase/firestore";
import type { User } from "firebase/auth";
import {
  Phase4bHelpers,
  type AcademicCalendarEvent,
  type BillingCycle,
  type CourseProgram,
  type DepartmentItem,
  type ExamSchedule,
  type HomeworkAssignment,
  type InstitutionType,
  type School,
  type Student,
  type SubscriptionPlanConfig,
  type TimetableEntry,
  type UserRole,
} from "../types/edunex";
import { updateUserWorkspace, upsertTargetedNotification } from "./edunexService";

function mapDocs<T>(snap: { docs: Array<{ id: string; data: () => unknown }> }): T[] {
  return snap.docs.map((d) => ({ id: d.id, ...(d.data() as object) }) as T);
}

function staffAccessibleUids(school: School, actorUid: string): string[] {
  return Array.from(new Set([school.ownerId, actorUid, ...(school.memberUids || [])])).slice(0, 50);
}

// ==================== PHASE 4B OBSERVERS ====================

export function observePhase4bSubcollection<T>(
  db: Firestore,
  schoolId: string,
  subcollection:
    | "account_invites"
    | "departments"
    | "courses"
    | "semesters"
    | "homework_assignments"
    | "assignment_submissions"
    | "exams"
    | "exam_results"
    | "timetable_entries"
    | "academic_calendar"
    | "teacher_messages",
  uid: string,
  role: UserRole,
  cb: (items: T[]) => void,
  onErr: (e: Error) => void
): Unsubscribe {
  const col = collection(db, "schools", schoolId, subcollection);
  let q: ReturnType<typeof query> | typeof col = col;

  if (subcollection === "exam_results") {
    if (role === "STUDENT") q = query(col, where("studentUid", "==", uid));
    else if (role === "PARENT") q = query(col, where("parentUids", "array-contains", uid));
  } else if (subcollection === "assignment_submissions") {
    if (role === "STUDENT" || role === "PARENT") q = query(col, where("accessibleUids", "array-contains", uid));
  } else if (subcollection === "teacher_messages") {
    const isAdmin = ["SUPER_ADMIN", "SCHOOL_OWNER", "SCHOOL_ADMIN", "COLLEGE_ADMIN", "PRINCIPAL"].includes(role);
    if (!isAdmin) q = query(col, where("participantUids", "array-contains", uid));
  }

  return onSnapshot(q, (snap) => cb(mapDocs<T>(snap)), onErr);
}

// ==================== INSTITUTION REGISTRATION & RESUBMISSION ====================

export async function registerInstitutionWithGuard(
  db: Firestore,
  user: User,
  input: {
    institutionType: InstitutionType;
    schoolName: string;
    schoolLogoName?: string;
    schoolType: string;
    registrationNumber: string;
    affiliationBoard: string;
    recognitionDetails: string;
    authorizedAdminName: string;
    website: string;
    studentStrength: number;
    address: string;
    district: string;
    city: string;
    state: string;
    pinCode: string;
    principalName: string;
    contactPhone: string;
    contactEmail: string;
    verificationDocName: string;
    dpdpConsentAccepted: boolean;
    selectedPlan: SubscriptionPlanConfig | null;
    billingCycle: BillingCycle;
  }
): Promise<string> {
  if (!input.dpdpConsentAccepted) throw new Error("DPDP Act 2023 consent is required.");
  const cleanName = input.schoolName.trim();
  const cleanReg = input.registrationNumber.trim();
  const cleanEmail = input.contactEmail.trim();
  if (cleanName.length < 2 || cleanReg.length < 2) {
    throw new Error("Institution name and registration number are required.");
  }

  const schoolRef = doc(collection(db, "schools"));
  const prefix = cleanName.toUpperCase().replace(/[^A-Z0-9]/g, "").slice(0, 3).padEnd(3, "S");
  const joinCode = `${prefix}${Math.floor(1000 + Math.random() * 9000)}`;
  const institutionCode = Phase4bHelpers.generateInstitutionCode(input.institutionType, cleanName);
  const regLockRef = doc(db, "institution_registrations", Phase4bHelpers.normalizeRegLockKey("reg", cleanReg));
  const emailLockRef = doc(db, "institution_registrations", Phase4bHelpers.normalizeRegLockKey("email", cleanEmail));
  const ownerDisplayName = (user.displayName || input.authorizedAdminName || input.principalName).trim().slice(0, 80);
  const ownerEmail = (user.email || cleanEmail).trim().slice(0, 120);

  await runTransaction(db, async (tx) => {
    const regSnap = await tx.get(regLockRef);
    if (regSnap.exists()) {
      throw new Error(`An institution with registration number '${cleanReg}' is already registered.`);
    }
    const mailSnap = await tx.get(emailLockRef);
    if (mailSnap.exists()) {
      throw new Error(`An institution with official email '${cleanEmail}' is already registered.`);
    }

    const schoolPayload: Record<string, unknown> = {
      ownerId: user.uid,
      ownerName: ownerDisplayName,
      ownerEmail,
      schoolName: cleanName,
      institutionType: input.institutionType,
      institutionCode,
      studentSeq: 0,
      teacherSeq: 0,
      schoolType: input.schoolType.trim() || (input.institutionType === "COLLEGE" ? "College" : "K-12"),
      registrationNumber: cleanReg,
      affiliationBoard: input.affiliationBoard.trim(),
      recognitionDetails: input.recognitionDetails.trim().slice(0, 160),
      authorizedAdminName: (input.authorizedAdminName || input.principalName).trim().slice(0, 80),
      website: input.website.trim().slice(0, 160),
      studentStrength: Math.max(1, Math.round(input.studentStrength)),
      address: input.address.trim(),
      district: input.district.trim(),
      city: (input.city || input.district).trim().slice(0, 80),
      state: input.state.trim(),
      pinCode: input.pinCode.trim(),
      principalName: input.principalName.trim(),
      contactPhone: input.contactPhone.trim(),
      contactEmail: cleanEmail,
      verificationDocName: input.verificationDocName.trim() || "institution_registration_doc.pdf",
      dpdpConsentAccepted: true,
      joinCode,
      subscriptionPlanId: input.selectedPlan?.id || "TRIAL_REQUEST",
      subscriptionPlan: input.selectedPlan?.code || "TRIAL_REQUEST",
      billingCycle: input.billingCycle,
      monthlyPriceInr: input.selectedPlan?.monthlyPriceInr ?? 0,
      subscriptionStatus: "TRIAL",
      verificationStatus: "PENDING",
      academicYear: "2026-27",
      workingDays: "Mon-Sat",
      timeZone: "Asia/Kolkata",
      notificationsEnabled: true,
      memberUids: [user.uid],
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    };
    if (input.schoolLogoName?.trim()) {
      schoolPayload.schoolLogoName = input.schoolLogoName.trim().slice(0, 120);
    }

    tx.set(schoolRef, schoolPayload);
    tx.set(doc(db, "school_codes", joinCode), {
      schoolId: schoolRef.id,
      schoolName: cleanName,
      ownerId: user.uid,
      createdAt: serverTimestamp(),
    });
    tx.set(doc(db, "schools", schoolRef.id, "members", user.uid), {
      schoolId: schoolRef.id,
      schoolOwnerId: user.uid,
      memberUid: user.uid,
      displayName: ownerDisplayName,
      email: ownerEmail,
      role: "SCHOOL_OWNER",
      status: "ACTIVE",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
    const lockPayload = {
      schoolId: schoolRef.id,
      ownerId: user.uid,
      institutionType: input.institutionType,
      registrationNumber: cleanReg,
      contactEmail: cleanEmail,
      createdAt: serverTimestamp(),
    };
    tx.set(regLockRef, lockPayload);
    tx.set(emailLockRef, lockPayload);
  });

  await updateUserWorkspace(db, user, {
    activeSchoolId: schoolRef.id,
    activeSchoolName: cleanName,
    activeSchoolOwnerId: user.uid,
    activeRole: input.institutionType === "COLLEGE" ? "COLLEGE_ADMIN" : "SCHOOL_OWNER",
  });
  return schoolRef.id;
}

export async function resubmitInstitutionApplication(
  db: Firestore,
  school: School,
  input: {
    schoolName: string;
    affiliationBoard: string;
    recognitionDetails: string;
    authorizedAdminName: string;
    website: string;
    address: string;
    district: string;
    state: string;
    pinCode: string;
    principalName: string;
    contactPhone: string;
    contactEmail: string;
    verificationDocName: string;
  }
) {
  await updateDoc(doc(db, "schools", school.id), {
    schoolName: input.schoolName.trim(),
    affiliationBoard: input.affiliationBoard.trim(),
    recognitionDetails: input.recognitionDetails.trim().slice(0, 160),
    authorizedAdminName: input.authorizedAdminName.trim().slice(0, 80),
    website: input.website.trim().slice(0, 160),
    address: input.address.trim(),
    district: input.district.trim(),
    state: input.state.trim(),
    pinCode: input.pinCode.trim(),
    principalName: input.principalName.trim(),
    contactPhone: input.contactPhone.trim(),
    contactEmail: input.contactEmail.trim(),
    verificationDocName: input.verificationDocName.trim() || school.verificationDocName,
    verificationStatus: "UNDER_REVIEW",
    updatedAt: serverTimestamp(),
  });
}

// ==================== GENERATED IDs & CLAIM WORKFLOW ====================

export async function issueGeneratedIdInvite(
  db: Firestore,
  school: School,
  role: "STUDENT" | "TEACHER",
  entityId: string,
  fullName: string,
  existingGeneratedId?: string
): Promise<{ generatedId: string; activationCode: string }> {
  if (school.verificationStatus !== "APPROVED") {
    throw new Error("Institution must be APPROVED by Super Admin before generating student/teacher credentials.");
  }
  const schoolRef = doc(db, "schools", school.id);
  const activationCode = Phase4bHelpers.generateOneTimeClaimCode(8);
  let assignedGeneratedId = existingGeneratedId?.trim().toUpperCase() || "";

  if (!assignedGeneratedId) {
    assignedGeneratedId = await runTransaction(db, async (tx) => {
      const sSnap = await tx.get(schoolRef);
      if (sSnap.data()?.verificationStatus !== "APPROVED") {
        throw new Error("Institution is awaiting Super Admin approval.");
      }
      const instCode =
        String(sSnap.data()?.institutionCode || "").trim() ||
        Phase4bHelpers.generateInstitutionCode(
          (sSnap.data()?.institutionType as InstitutionType) || "SCHOOL",
          String(sSnap.data()?.schoolName || school.schoolName)
        );
      const seqField = role === "TEACHER" ? "teacherSeq" : "studentSeq";
      const nextSeq = Number(sSnap.data()?.[seqField] || 0) + 1;
      tx.update(schoolRef, {
        institutionCode: instCode,
        [seqField]: nextSeq,
        updatedAt: serverTimestamp(),
      });
      return Phase4bHelpers.formatMemberGeneratedId(instCode, role === "TEACHER" ? "TCH" : "STU", nextSeq);
    });
  }

  const claimHash = await Phase4bHelpers.buildClaimHash(assignedGeneratedId, activationCode);
  const claimRef = doc(db, "id_claims", assignedGeneratedId);
  const inviteRef = doc(db, "schools", school.id, "account_invites", assignedGeneratedId);
  const [claimExisting, inviteExisting] = await Promise.all([getDoc(claimRef), getDoc(inviteRef)]);
  const batch = writeBatch(db);
  if (claimExisting.exists()) {
    batch.update(claimRef, {
      activationCodeHash: claimHash,
      activationStatus: "INVITED",
      claimedUid: null,
      updatedAt: serverTimestamp(),
    });
  } else {
    batch.set(claimRef, {
      generatedId: assignedGeneratedId,
      schoolId: school.id,
      schoolOwnerId: school.ownerId,
      role,
      entityId,
      activationCodeHash: claimHash,
      activationStatus: "INVITED",
      claimedUid: null,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
  }
  if (inviteExisting.exists()) {
    batch.update(inviteRef, {
      fullName: fullName.trim().slice(0, 80),
      activationCode,
      activationStatus: "INVITED",
      claimedUid: null,
      updatedAt: serverTimestamp(),
    });
  } else {
    batch.set(inviteRef, {
      generatedId: assignedGeneratedId,
      schoolId: school.id,
      schoolOwnerId: school.ownerId,
      role,
      entityId,
      fullName: fullName.trim().slice(0, 80),
      activationCode,
      activationStatus: "INVITED",
      claimedUid: null,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
  }
  batch.update(doc(db, "schools", school.id, role === "TEACHER" ? "teachers" : "students", entityId), {
    generatedId: assignedGeneratedId,
    activationStatus: "INVITED",
    updatedAt: serverTimestamp(),
  });
  await batch.commit();
  return { generatedId: assignedGeneratedId, activationCode };
}

export async function toggleMemberActivationStatus(
  db: Firestore,
  schoolId: string,
  role: "STUDENT" | "TEACHER",
  entityId: string,
  generatedId: string,
  activate: boolean
) {
  const status = activate ? "ACTIVE" : "DEACTIVATED";
  const batch = writeBatch(db);
  const claimRef = doc(db, "id_claims", generatedId);
  if ((await getDoc(claimRef)).exists()) {
    batch.update(claimRef, { activationStatus: status, updatedAt: serverTimestamp() });
  }
  const inviteRef = doc(db, "schools", schoolId, "account_invites", generatedId);
  if ((await getDoc(inviteRef)).exists()) {
    batch.update(inviteRef, { activationStatus: status, updatedAt: serverTimestamp() });
  }
  batch.update(doc(db, "schools", schoolId, role === "TEACHER" ? "teachers" : "students", entityId), {
    activationStatus: status,
    updatedAt: serverTimestamp(),
  });
  await batch.commit();
}

export async function claimGeneratedAccountWithId(
  db: Firestore,
  user: User,
  rawGeneratedId: string,
  rawActivationCode: string
): Promise<{ schoolId: string; schoolName: string; role: UserRole; generatedId: string }> {
  const genId = Phase4bHelpers.normalizeGeneratedId(rawGeneratedId);
  const code = Phase4bHelpers.normalizeActivationCode(rawActivationCode);
  if (genId.length < 8) throw new Error("Enter a valid Generated ID (e.g. EDU-SCH001-STU-0001).");
  if (code.length < 6) throw new Error("Enter the one-time Activation Code provided by your institution.");

  const submittedClaimHash = await Phase4bHelpers.buildClaimHash(genId, code);
  const claimRef = doc(db, "id_claims", genId);

  const claimed = await runTransaction(db, async (tx) => {
    const claimSnap = await tx.get(claimRef);
    if (!claimSnap.exists()) throw new Error(`No EduNex credential found for ID '${genId}'.`);
    const data = claimSnap.data();
    if (data.activationStatus === "DEACTIVATED") {
      throw new Error("This EduNex account has been deactivated by your institution.");
    }
    if (data.claimedUid && data.claimedUid !== user.uid) {
      throw new Error("This EduNex ID is already activated under another Google account.");
    }
    if (data.activationCodeHash !== submittedClaimHash) {
      throw new Error(`Invalid Activation Code for '${genId}'.`);
    }

    const schoolId = String(data.schoolId);
    const ownerId = String(data.schoolOwnerId);
    const role: UserRole = data.role === "TEACHER" ? "TEACHER" : "STUDENT";
    const entityId = String(data.entityId);

    const schoolRef = doc(db, "schools", schoolId);
    const sSnap = await tx.get(schoolRef);
    const schoolName = String(sSnap.data()?.schoolName || "EduNex Campus");
    const memberUids = (sSnap.data()?.memberUids as string[] | undefined) || [];
    const memberRef = doc(db, "schools", schoolId, "members", user.uid);
    const memberSnap = await tx.get(memberRef);
    const entityRef = doc(db, "schools", schoolId, role === "TEACHER" ? "teachers" : "students", entityId);

    tx.update(claimRef, {
      activationStatus: "ACTIVE",
      claimedUid: user.uid,
      submittedClaimHash,
      updatedAt: serverTimestamp(),
    });

    if (!memberSnap.exists()) {
      tx.set(memberRef, {
        schoolId,
        schoolOwnerId: ownerId,
        memberUid: user.uid,
        displayName: (user.displayName || genId).slice(0, 80),
        email: (user.email || "member@edunexone.in").slice(0, 120),
        role,
        status: "ACTIVE",
        credentialId: genId,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      });
    } else {
      tx.update(memberRef, {
        role,
        status: "ACTIVE",
        credentialId: genId,
        updatedAt: serverTimestamp(),
      });
    }

    if (!memberUids.includes(user.uid)) {
      tx.update(schoolRef, {
        memberUids: arrayUnion(user.uid),
        updatedAt: serverTimestamp(),
      });
    }

    tx.update(entityRef, {
      activationStatus: "ACTIVE",
      accessibleUids: arrayUnion(user.uid),
      ...(role === "TEACHER" ? { teacherUid: user.uid } : { studentUid: user.uid }),
      updatedAt: serverTimestamp(),
    });

    return { schoolId, schoolName, schoolOwnerId: ownerId, role, generatedId: genId };
  });

  await updateUserWorkspace(db, user, {
    activeSchoolId: claimed.schoolId,
    activeSchoolName: claimed.schoolName,
    activeSchoolOwnerId: claimed.schoolOwnerId,
    activeRole: claimed.role,
  });

  return {
    schoolId: claimed.schoolId,
    schoolName: claimed.schoolName,
    role: claimed.role,
    generatedId: claimed.generatedId,
  };
}

// ==================== COLLEGE ACADEMICS ====================

export async function saveDepartment(db: Firestore, school: School, name: string, code: string, hodName: string) {
  const ref = doc(collection(db, "schools", school.id, "departments"));
  await setDoc(ref, {
    schoolId: school.id,
    schoolOwnerId: school.ownerId,
    name: name.trim(),
    code: code.trim().toUpperCase(),
    hodName: hodName.trim(),
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
}

export async function saveCourseProgram(
  db: Firestore,
  school: School,
  dept: DepartmentItem,
  name: string,
  code: string,
  durationSemesters: number
) {
  const ref = doc(collection(db, "schools", school.id, "courses"));
  await setDoc(ref, {
    schoolId: school.id,
    schoolOwnerId: school.ownerId,
    departmentId: dept.id,
    departmentName: dept.name,
    name: name.trim(),
    code: code.trim().toUpperCase(),
    durationSemesters: Math.max(1, Math.min(12, Math.round(durationSemesters))),
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
}

export async function saveSemesterTerm(
  db: Firestore,
  school: School,
  course: CourseProgram,
  name: string,
  semesterNumber: number,
  academicYear: string
) {
  const ref = doc(collection(db, "schools", school.id, "semesters"));
  await setDoc(ref, {
    schoolId: school.id,
    schoolOwnerId: school.ownerId,
    courseId: course.id,
    courseName: course.name,
    name: name.trim(),
    semesterNumber: Math.max(1, Math.min(12, Math.round(semesterNumber))),
    academicYear: academicYear.trim() || school.academicYear,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
}

// ==================== PORTALS: HOMEWORK, EXAMS, TIMETABLE, CALENDAR, MESSAGES ====================

export async function saveHomeworkAssignment(
  db: Firestore,
  user: User,
  school: School,
  input: {
    title: string;
    description: string;
    className: string;
    section: string;
    subject: string;
    dueDate: string;
    maxMarks: number;
  },
  targetStudents: Student[]
) {
  const ref = doc(collection(db, "schools", school.id, "homework_assignments"));
  const targetUids = Array.from(
    new Set(targetStudents.flatMap((s) => [...(s.studentUid ? [s.studentUid] : []), ...(s.parentUids || [])]))
  );
  const accessible = Array.from(new Set([...staffAccessibleUids(school, user.uid), ...targetUids])).slice(0, 50);
  await setDoc(ref, {
    schoolId: school.id,
    schoolOwnerId: school.ownerId,
    accessibleUids: accessible,
    title: input.title.trim(),
    description: input.description.trim(),
    className: input.className.trim(),
    section: input.section.trim().toUpperCase() || "A",
    subject: input.subject.trim(),
    dueDate: input.dueDate.trim(),
    teacherUid: user.uid,
    teacherName: user.displayName || "Faculty",
    maxMarks: Math.max(1, Math.round(input.maxMarks)),
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  await upsertTargetedNotification(db, user, school, {
    dedupKey: `hw_${ref.id}`,
    title: `New Assignment: ${input.title.trim()}`,
    message: `${input.subject.trim()} (${input.className.trim()}-${input.section.trim()}) due ${input.dueDate.trim()}`,
    category: "HOMEWORK",
    targetRole: "STUDENT",
    targetUids,
    deepLinkSection: "HOMEWORK",
  });
}

export async function submitHomeworkWork(
  db: Firestore,
  user: User,
  school: School,
  assignment: HomeworkAssignment,
  student: Student,
  submissionNote: string,
  attachmentName?: string
) {
  const docId = `${assignment.id}_${student.id}`;
  const ref = doc(db, "schools", school.id, "assignment_submissions", docId);
  const existing = await getDoc(ref);
  if (existing.exists()) {
    await updateDoc(ref, {
      submissionNote: submissionNote.trim(),
      status: "RESUBMITTED",
      updatedAt: serverTimestamp(),
      ...(attachmentName?.trim() ? { attachmentName: attachmentName.trim() } : {}),
    });
    return;
  }
  const accessible = Array.from(
    new Set([school.ownerId, user.uid, assignment.teacherUid, ...(student.parentUids || [])])
  ).slice(0, 50);
  const payload: Record<string, unknown> = {
    schoolId: school.id,
    schoolOwnerId: school.ownerId,
    accessibleUids: accessible,
    assignmentId: assignment.id,
    studentId: student.id,
    studentUid: user.uid,
    studentName: student.fullName,
    submissionNote: submissionNote.trim(),
    status: "SUBMITTED",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  };
  if (attachmentName?.trim()) payload.attachmentName = attachmentName.trim();
  await setDoc(ref, payload);
}

export async function gradeHomeworkSubmission(
  db: Firestore,
  schoolId: string,
  submissionId: string,
  marksObtained: number,
  teacherFeedback: string
) {
  await updateDoc(doc(db, "schools", schoolId, "assignment_submissions", submissionId), {
    status: "GRADED",
    marksObtained: Math.max(0, Math.round(marksObtained)),
    teacherFeedback: teacherFeedback.trim(),
    updatedAt: serverTimestamp(),
  });
}

export async function saveExamSchedule(
  db: Firestore,
  user: User,
  school: School,
  input: {
    examName: string;
    className: string;
    section: string;
    subject: string;
    examDate: string;
    startTime: string;
    endTime: string;
    room: string;
    maxMarks: number;
    passingMarks: number;
  },
  targetStudents: Student[]
) {
  const ref = doc(collection(db, "schools", school.id, "exams"));
  const targetUids = Array.from(
    new Set(targetStudents.flatMap((s) => [...(s.studentUid ? [s.studentUid] : []), ...(s.parentUids || [])]))
  );
  const accessible = Array.from(new Set([...staffAccessibleUids(school, user.uid), ...targetUids])).slice(0, 50);
  await setDoc(ref, {
    schoolId: school.id,
    schoolOwnerId: school.ownerId,
    accessibleUids: accessible,
    examName: input.examName.trim(),
    className: input.className.trim(),
    section: input.section.trim().toUpperCase() || "A",
    subject: input.subject.trim(),
    examDate: input.examDate.trim(),
    startTime: input.startTime.trim() || "09:00",
    endTime: input.endTime.trim() || "12:00",
    room: input.room.trim(),
    maxMarks: Math.max(1, Math.round(input.maxMarks)),
    passingMarks: Math.max(0, Math.round(input.passingMarks)),
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  await upsertTargetedNotification(db, user, school, {
    dedupKey: `exam_${ref.id}`,
    title: `Exam Scheduled: ${input.examName.trim()}`,
    message: `${input.subject.trim()} (${input.className.trim()}) on ${input.examDate.trim()} (${input.startTime.trim()})`,
    category: "EXAM",
    targetRole: "ALL",
    targetUids,
    deepLinkSection: "EXAMINATIONS",
  });
}

export async function saveExamResult(
  db: Firestore,
  user: User,
  school: School,
  exam: ExamSchedule,
  student: Student,
  marksObtained: number,
  remarks: string
) {
  const maxMarks = Math.max(1, exam.maxMarks);
  const { percentage, grade } = Phase4bHelpers.computeResultGrade(marksObtained, maxMarks);
  const docId = `${exam.id}_${student.id}`;
  const targetUids = Array.from(
    new Set([...(student.studentUid ? [student.studentUid] : []), ...(student.parentUids || [])])
  );
  const accessible = Array.from(new Set([...staffAccessibleUids(school, user.uid), ...targetUids])).slice(0, 50);
  const payload: Record<string, unknown> = {
    schoolId: school.id,
    schoolOwnerId: school.ownerId,
    accessibleUids: accessible,
    examId: exam.id,
    examName: exam.examName,
    studentId: student.id,
    studentName: student.fullName,
    parentUids: student.parentUids || [],
    className: student.className,
    subject: exam.subject,
    marksObtained,
    maxMarks,
    percentage,
    grade,
    remarks: remarks.trim(),
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  };
  if (student.studentUid) payload.studentUid = student.studentUid;
  await setDoc(doc(db, "schools", school.id, "exam_results", docId), payload);
  await upsertTargetedNotification(db, user, school, {
    dedupKey: `res_${docId}`,
    title: `Result Published: ${exam.examName}`,
    message: `${student.fullName} scored ${marksObtained}/${maxMarks} (${grade}) in ${exam.subject}.`,
    category: "RESULT",
    targetRole: "PARENT",
    targetUids,
    deepLinkSection: "EXAMINATIONS",
  });
}

export async function saveTimetableEntry(
  db: Firestore,
  user: User,
  school: School,
  input: Omit<TimetableEntry, "id" | "schoolId" | "schoolOwnerId" | "accessibleUids">
) {
  const ref = doc(collection(db, "schools", school.id, "timetable_entries"));
  await setDoc(ref, {
    schoolId: school.id,
    schoolOwnerId: school.ownerId,
    accessibleUids: staffAccessibleUids(school, user.uid),
    dayOfWeek: input.dayOfWeek.trim().toUpperCase(),
    periodLabel: input.periodLabel.trim() || "Period 1",
    startTime: input.startTime.trim() || "09:00",
    endTime: input.endTime.trim() || "09:45",
    className: input.className.trim(),
    section: input.section.trim().toUpperCase() || "A",
    subject: input.subject.trim(),
    teacherName: input.teacherName.trim(),
    room: input.room.trim(),
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
}

export async function saveCalendarEvent(
  db: Firestore,
  user: User,
  school: School,
  input: Omit<AcademicCalendarEvent, "id" | "schoolId" | "schoolOwnerId" | "accessibleUids">
) {
  const ref = doc(collection(db, "schools", school.id, "academic_calendar"));
  await setDoc(ref, {
    schoolId: school.id,
    schoolOwnerId: school.ownerId,
    accessibleUids: staffAccessibleUids(school, user.uid),
    title: input.title.trim(),
    eventDate: input.eventDate.trim(),
    category: input.category,
    description: input.description.trim(),
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
}

export async function sendTeacherParentMessage(
  db: Firestore,
  user: User,
  school: School,
  input: {
    senderRole: UserRole;
    recipientUid: string;
    recipientName: string;
    student?: Student | null;
    body: string;
  }
) {
  const cleanBody = input.body.trim();
  if (!cleanBody) throw new Error("Message cannot be empty.");
  const ref = doc(collection(db, "schools", school.id, "teacher_messages"));
  const senderName = user.displayName || input.senderRole;
  const payload: Record<string, unknown> = {
    schoolId: school.id,
    schoolOwnerId: school.ownerId,
    participantUids: Array.from(new Set([user.uid, input.recipientUid, school.ownerId])),
    senderUid: user.uid,
    senderName,
    senderRole: input.senderRole,
    recipientUid: input.recipientUid,
    recipientName: input.recipientName.trim() || "Recipient",
    body: cleanBody,
    readByUids: [user.uid],
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  };
  if (input.student) {
    payload.studentId = input.student.id;
    payload.studentName = input.student.fullName;
  }
  await setDoc(ref, payload);
  await upsertTargetedNotification(db, user, school, {
    dedupKey: `msg_${ref.id}`,
    title: `Message from ${senderName}`,
    message: cleanBody.slice(0, 160),
    category: "MESSAGE",
    targetRole: input.senderRole === "PARENT" ? "TEACHER" : "PARENT",
    targetUids: [input.recipientUid],
    deepLinkSection: "MESSAGES",
  });
}
