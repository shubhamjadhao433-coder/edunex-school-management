import {
  arrayUnion,
  collection,
  collectionGroup,
  doc,
  getDoc,
  getDocs,
  limit,
  onSnapshot,
  query,
  runTransaction,
  serverTimestamp,
  setDoc,
  updateDoc,
  where,
  writeBatch,
  type DocumentData,
  type Firestore,
  type Unsubscribe,
  type UpdateData,
} from "firebase/firestore";
import type { User } from "firebase/auth";
import { SUPER_ADMIN_EMAIL } from "../lib/firebase";
import {
  Phase3Validator,
  Phase4Validator,
  effectivePaidAmountInr,
  netPayableInr,
  type AcademicYear,
  type AttendanceRecord,
  type AttendanceSession,
  type AttendanceStatus,
  type AuditLog,
  type BillingCycle,
  type ClassSection,
  type FeeCategory,
  type FeeFrequency,
  type FeePaymentRecord,
  type FeeRecord,
  type FeeStructure,
  type MembershipStatus,
  type NotificationCategory,
  type NotificationPreferences,
  type ParentLinkStatus,
  type ParentStudentLink,
  type PaymentMethodType,
  type PersonDocument,
  type School,
  type SchoolClass,
  type SchoolMembership,
  type SchoolNotification,
  type StaffCategory,
  type StaffMember,
  type Student,
  type StudentEnrollment,
  type SubjectItem,
  type SubscriptionPlanConfig,
  type SubscriptionStatus,
  type SupportTicket,
  type Teacher,
  type TeacherAttendanceRecord,
  type TicketStatus,
  type UserProfile,
  type UserRole,
  type VerificationStatus,
} from "../types/edunex";

export function isVerifiedSuperAdminUser(user: User | null): boolean {
  if (!user || !user.email) return false;
  return user.email.toLowerCase() === SUPER_ADMIN_EMAIL.toLowerCase() && Boolean(user.emailVerified);
}

export async function resolveSuperAdminAccess(db: Firestore, user: User | null): Promise<boolean> {
  if (!user) return false;
  if (isVerifiedSuperAdminUser(user)) return true;
  try {
    const token = await user.getIdTokenResult();
    if (token?.claims?.superAdmin === true) return true;
  } catch {
    // Ignore token claim lookup errors
  }
  try {
    const snap = await getDoc(doc(db, "admins", user.uid));
    return snap.exists() && snap.data()?.active !== false;
  } catch {
    return false;
  }
}

function todayKey(): string {
  return new Date().toISOString().slice(0, 10);
}

function staffAccessibleUids(school: School, actorUid: string): string[] {
  return Array.from(new Set([school.ownerId, actorUid, ...(school.memberUids || [])])).slice(0, 50);
}

function buildNotificationAccessibleUids(
  school: School,
  actorUid: string,
  targetUids: string[]
): string[] {
  if (targetUids.length > 0) {
    return Array.from(new Set([school.ownerId, ...targetUids.filter(Boolean)])).slice(0, 50);
  }
  return staffAccessibleUids(school, actorUid);
}

function cleanDedupDocId(raw: string): string {
  return raw.trim().replace(/[^a-zA-Z0-9_-]/g, "_").slice(0, 120);
}

function mapDocs<T>(snap: { docs: Array<{ id: string; data: () => unknown }> }): T[] {
  return snap.docs.map((d) => ({ id: d.id, ...(d.data() as object) }) as T);
}

async function logAudit(
  db: Firestore,
  user: User,
  params: {
    schoolId: string;
    schoolName: string;
    action: string;
    details: string;
    schoolOwnerId?: string;
    reason?: string;
    previousStatus?: string;
    newStatus?: string;
  }
) {
  try {
    const payload: Record<string, unknown> = {
      actorUid: user.uid,
      actorName: (user.displayName || user.email || "User").slice(0, 80),
      schoolId: params.schoolId.slice(0, 128),
      schoolName: params.schoolName.slice(0, 120),
      action: params.action.slice(0, 100),
      details: params.details.slice(0, 300),
      createdAt: serverTimestamp(),
    };
    if (params.schoolOwnerId) payload.schoolOwnerId = params.schoolOwnerId.slice(0, 128);
    if (params.reason) payload.reason = params.reason.trim().slice(0, 300);
    if (params.previousStatus) payload.previousStatus = params.previousStatus.slice(0, 40);
    if (params.newStatus) payload.newStatus = params.newStatus.slice(0, 40);
    await setDoc(doc(collection(db, "audit_logs")), payload);
  } catch {
    // Non-blocking audit log
  }
}

export async function ensureUserProfile(
  db: Firestore,
  user: User,
  language: "en" | "hi",
  darkMode: boolean
): Promise<UserProfile> {
  const ref = doc(db, "users", user.uid);
  const existing = await getDoc(ref);
  if (existing.exists()) {
    return { id: existing.id, ...(existing.data() as Omit<UserProfile, "id">) };
  }
  const isSa = await resolveSuperAdminAccess(db, user);
  const role: UserRole = isSa ? "SUPER_ADMIN" : "SCHOOL_OWNER";
  const displayName = (user.displayName?.trim() || "EduNex User").slice(0, 80);
  const email = (user.email?.trim() || "user@edunexone.in").slice(0, 120);
  await setDoc(ref, {
    userId: user.uid,
    displayName,
    email,
    activeRole: role,
    language,
    darkMode,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  return {
    id: user.uid,
    userId: user.uid,
    displayName,
    email,
    activeRole: role,
    language,
    darkMode,
  };
}

export async function updateUserWorkspace(
  db: Firestore,
  user: User,
  patch: Partial<{
    displayName: string;
    activeSchoolId: string;
    activeSchoolName: string;
    activeSchoolOwnerId: string;
    activeRole: UserRole;
    language: "en" | "hi";
    darkMode: boolean;
  }>
) {
  const updates: UpdateData<DocumentData> = { updatedAt: serverTimestamp() };
  if (patch.displayName?.trim()) updates.displayName = patch.displayName.trim().slice(0, 80);
  if (patch.activeSchoolId !== undefined) updates.activeSchoolId = patch.activeSchoolId.slice(0, 128);
  if (patch.activeSchoolName !== undefined) updates.activeSchoolName = patch.activeSchoolName.slice(0, 120);
  if (patch.activeSchoolOwnerId !== undefined) updates.activeSchoolOwnerId = patch.activeSchoolOwnerId.slice(0, 128);
  if (patch.activeRole !== undefined) {
    if (patch.activeRole === "SUPER_ADMIN") {
      const isSa = await resolveSuperAdminAccess(db, user);
      updates.activeRole = isSa ? "SUPER_ADMIN" : "SCHOOL_OWNER";
    } else {
      updates.activeRole = patch.activeRole;
    }
  }
  if (patch.language) updates.language = patch.language === "hi" ? "hi" : "en";
  if (patch.darkMode !== undefined) updates.darkMode = patch.darkMode;
  await updateDoc(doc(db, "users", user.uid), updates);
}

export async function updateNotificationPrefs(
  db: Firestore,
  user: User,
  prefs: NotificationPreferences
) {
  await updateDoc(doc(db, "users", user.uid), {
    notificationPrefs: prefs,
    updatedAt: serverTimestamp(),
  });
}

// ==================== REALTIME OBSERVERS ====================

export function observeUserProfile(
  db: Firestore,
  uid: string,
  cb: (profile: UserProfile | null) => void,
  onErr: (e: Error) => void
): Unsubscribe {
  return onSnapshot(
    doc(db, "users", uid),
    (snap) => {
      cb(snap.exists() ? ({ id: snap.id, ...(snap.data() as Omit<UserProfile, "id">) }) : null);
    },
    onErr
  );
}

export function observeSubscriptionPlans(
  db: Firestore,
  isSuperAdmin: boolean,
  cb: (plans: SubscriptionPlanConfig[]) => void,
  onErr: (e: Error) => void
): Unsubscribe {
  const q = isSuperAdmin
    ? collection(db, "subscription_plans")
    : query(collection(db, "subscription_plans"), where("active", "==", true));
  return onSnapshot(
    q,
    (snap) => cb(mapDocs<SubscriptionPlanConfig>(snap).sort((a, b) => a.monthlyPriceInr - b.monthlyPriceInr)),
    onErr
  );
}

export function observeMySchools(
  db: Firestore,
  uid: string,
  cb: (schools: School[]) => void,
  onErr: (e: Error) => void
): Unsubscribe {
  return onSnapshot(
    query(collection(db, "schools"), where("memberUids", "array-contains", uid)),
    (snap) => cb(mapDocs<School>(snap).sort((a, b) => (b.createdAt?.seconds || 0) - (a.createdAt?.seconds || 0))),
    onErr
  );
}

export function observeAllSchoolsForSuperAdmin(
  db: Firestore,
  cb: (schools: School[]) => void,
  onErr: (e: Error) => void
): Unsubscribe {
  return onSnapshot(
    collection(db, "schools"),
    (snap) => cb(mapDocs<School>(snap).sort((a, b) => (b.createdAt?.seconds || 0) - (a.createdAt?.seconds || 0))),
    onErr
  );
}

export function observeSuperAdminCollectionGroup<T>(
  db: Firestore,
  groupName: "students" | "teachers" | "fees",
  cb: (items: T[]) => void,
  onErr: (e: Error) => void
): Unsubscribe {
  return onSnapshot(collectionGroup(db, groupName), (snap) => cb(mapDocs<T>(snap)), onErr);
}

export function observeSchoolMembers(
  db: Firestore,
  schoolId: string,
  schoolOwnerId: string,
  uid: string,
  isSuperAdmin: boolean,
  cb: (members: SchoolMembership[]) => void,
  onErr: (e: Error) => void
): Unsubscribe {
  const col = collection(db, "schools", schoolId, "members");
  const q = isSuperAdmin
    ? col
    : schoolOwnerId === uid
    ? query(col, where("schoolOwnerId", "==", uid))
    : query(col, where("memberUid", "==", uid));
  return onSnapshot(
    q,
    (snap) => cb(mapDocs<SchoolMembership>(snap).sort((a, b) => a.displayName.localeCompare(b.displayName))),
    onErr
  );
}

export function observeSchoolSubcollection<T>(
  db: Firestore,
  schoolId: string,
  subcollection: string,
  uid: string,
  options: {
    filterByAccessible?: boolean;
    parentOnlyUid?: string;
    selfStudentUid?: string;
    selfTeacherUid?: string;
    medicalAdmin?: boolean;
  },
  cb: (items: T[]) => void,
  onErr: (e: Error) => void
): Unsubscribe {
  const col = collection(db, "schools", schoolId, subcollection);
  let q: ReturnType<typeof query> | typeof col = col;
  if (options.selfStudentUid) {
    q = query(col, where("studentUid", "==", options.selfStudentUid));
  } else if (options.parentOnlyUid) {
    q = query(col, where("parentUids", "array-contains", options.parentOnlyUid));
  } else if (options.selfTeacherUid) {
    q = query(col, where("teacherUid", "==", options.selfTeacherUid));
  } else if (options.filterByAccessible) {
    q = query(col, where("accessibleUids", "array-contains", uid));
  }
  return onSnapshot(q, (snap) => cb(mapDocs<T>(snap)), onErr);
}

export function observeNotifications(
  db: Firestore,
  schoolId: string,
  uid: string,
  isLeadership: boolean,
  cb: (items: SchoolNotification[]) => void,
  onErr: (e: Error) => void
): Unsubscribe {
  const col = collection(db, "schools", schoolId, "notifications");
  const q = isLeadership ? col : query(col, where("accessibleUids", "array-contains", uid));
  return onSnapshot(
    q,
    (snap) => {
      const sorted = mapDocs<SchoolNotification>(snap).sort(
        (a, b) => (b.createdAt?.seconds || 0) - (a.createdAt?.seconds || 0)
      );
      cb(sorted);
    },
    onErr
  );
}

export function observeParentLinks(
  db: Firestore,
  schoolId: string,
  uid: string,
  isLeadershipOrAdmin: boolean,
  cb: (links: ParentStudentLink[]) => void,
  onErr: (e: Error) => void
): Unsubscribe {
  const col = collection(db, "schools", schoolId, "parent_students");
  const q = isLeadershipOrAdmin
    ? col
    : query(col, where("parentUid", "==", uid), where("status", "==", "VERIFIED"));
  return onSnapshot(q, (snap) => cb(mapDocs<ParentStudentLink>(snap)), onErr);
}

export function observeDocuments(
  db: Firestore,
  schoolId: string,
  colName: "student_documents" | "employee_documents",
  uid: string,
  isLeadershipOrAdmin: boolean,
  cb: (docs: PersonDocument[]) => void,
  onErr: (e: Error) => void
): Unsubscribe {
  const col = collection(db, "schools", schoolId, colName);
  const q = isLeadershipOrAdmin
    ? col
    : colName === "student_documents"
    ? query(col, where("restrictedAccess", "==", false), where("accessibleUids", "array-contains", uid))
    : query(col, where("restrictedAccess", "==", false), where("ownerEntityId", "==", uid));
  return onSnapshot(q, (snap) => cb(mapDocs<PersonDocument>(snap)), onErr);
}

export function observeAuditLogs(
  db: Firestore,
  uid: string,
  isSuperAdmin: boolean,
  isOwner: boolean,
  cb: (logs: AuditLog[]) => void,
  onErr: (e: Error) => void
): Unsubscribe {
  const col = collection(db, "audit_logs");
  const q = isSuperAdmin
    ? col
    : isOwner
    ? query(col, where("schoolOwnerId", "==", uid))
    : query(col, where("actorUid", "==", uid));
  return onSnapshot(
    q,
    (snap) => cb(mapDocs<AuditLog>(snap).sort((a, b) => (b.createdAt?.seconds || 0) - (a.createdAt?.seconds || 0))),
    onErr
  );
}

export function observeSupportTickets(
  db: Firestore,
  uid: string,
  isSuperAdmin: boolean,
  cb: (tickets: SupportTicket[]) => void,
  onErr: (e: Error) => void
): Unsubscribe {
  const col = collection(db, "support_tickets");
  const q = isSuperAdmin ? col : query(col, where("userId", "==", uid));
  return onSnapshot(
    q,
    (snap) => cb(mapDocs<SupportTicket>(snap).sort((a, b) => (b.createdAt?.seconds || 0) - (a.createdAt?.seconds || 0))),
    onErr
  );
}

// ==================== SCHOOL REGISTRATION & JOIN ====================

export async function registerSchool(
  db: Firestore,
  user: User,
  input: {
    schoolName: string;
    schoolType: string;
    registrationNumber: string;
    affiliationBoard: string;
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
  const schoolRef = doc(collection(db, "schools"));
  const prefix = input.schoolName
    .toUpperCase()
    .replace(/[^A-Z0-9]/g, "")
    .slice(0, 3)
    .padEnd(3, "S");
  const joinCode = `${prefix}${Math.floor(1000 + Math.random() * 9000)}`;
  const ownerDisplayName = (user.displayName || input.principalName).trim().slice(0, 80);
  const ownerEmail = (user.email || input.contactEmail).trim().slice(0, 120);

  const batch = writeBatch(db);
  batch.set(schoolRef, {
    ownerId: user.uid,
    ownerName: ownerDisplayName,
    ownerEmail,
    schoolName: input.schoolName.trim(),
    schoolType: input.schoolType.trim(),
    registrationNumber: input.registrationNumber.trim(),
    affiliationBoard: input.affiliationBoard.trim(),
    studentStrength: Math.max(1, Math.round(input.studentStrength)),
    address: input.address.trim(),
    district: input.district.trim(),
    city: (input.city || input.district).trim().slice(0, 80),
    state: input.state.trim(),
    pinCode: input.pinCode.trim(),
    principalName: input.principalName.trim(),
    contactPhone: input.contactPhone.trim(),
    contactEmail: input.contactEmail.trim(),
    verificationDocName: input.verificationDocName.trim() || "school_registration_doc.pdf",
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
  });
  batch.set(doc(db, "school_codes", joinCode), {
    schoolId: schoolRef.id,
    schoolName: input.schoolName.trim(),
    ownerId: user.uid,
    createdAt: serverTimestamp(),
  });
  batch.set(doc(db, "schools", schoolRef.id, "members", user.uid), {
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
  await batch.commit();

  await updateUserWorkspace(db, user, {
    activeSchoolId: schoolRef.id,
    activeSchoolName: input.schoolName.trim(),
    activeSchoolOwnerId: user.uid,
    activeRole: "SCHOOL_OWNER",
  });
  await logAudit(db, user, {
    schoolId: schoolRef.id,
    schoolName: input.schoolName.trim(),
    schoolOwnerId: user.uid,
    action: "SCHOOL_REGISTERED",
    details: `Registered ${input.schoolName.trim()} (${input.affiliationBoard}, ${input.district})`,
    previousStatus: "NEW",
    newStatus: "PENDING",
  });
  return schoolRef.id;
}

export async function joinSchoolByCode(
  db: Firestore,
  user: User,
  rawCode: string,
  role: UserRole,
  fullNameOverride?: string,
  credentialId?: string,
  contactPhone?: string
): Promise<string> {
  const code = rawCode.trim().toUpperCase().replace(/\s+/g, "");
  if (!/^[A-Z0-9_-]{4,24}$/.test(code)) throw new Error("Invalid school join code (4-24 alphanumeric characters).");
  const codeSnap = await getDoc(doc(db, "school_codes", code));
  if (!codeSnap.exists()) throw new Error(`No school found with join code ${code}.`);
  const schoolId = String(codeSnap.data().schoolId || "");
  const schoolName = String(codeSnap.data().schoolName || "School");
  const ownerId = String(codeSnap.data().ownerId || "");
  if (!schoolId) throw new Error("Malformed school join code record.");

  const schoolRef = doc(db, "schools", schoolId);
  try {
    await updateDoc(schoolRef, {
      memberUids: arrayUnion(user.uid),
      updatedAt: serverTimestamp(),
    });
  } catch (err) {
    const snap = await getDoc(schoolRef);
    const members = (snap.data()?.memberUids as string[] | undefined) || [];
    if (!members.includes(user.uid)) throw err;
  }

  const safeRole: UserRole = role === "SUPER_ADMIN" || role === "SCHOOL_OWNER" ? "TEACHER" : role;
  const resolvedName = (fullNameOverride?.trim() || user.displayName || "Campus Member").slice(0, 80);
  const memberRef = doc(db, "schools", schoolId, "members", user.uid);
  const memberSnap = await getDoc(memberRef);
  if (!memberSnap.exists()) {
    const payload: Record<string, unknown> = {
      schoolId,
      schoolOwnerId: ownerId,
      memberUid: user.uid,
      displayName: resolvedName,
      email: (user.email || "member@edunexone.in").slice(0, 120),
      role: safeRole,
      status: "PENDING",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    };
    if (credentialId?.trim()) payload.credentialId = credentialId.trim().slice(0, 60);
    if (contactPhone?.trim()) payload.contactPhone = contactPhone.trim().slice(0, 20);
    await setDoc(memberRef, payload);
  }
  await updateUserWorkspace(db, user, {
    displayName: fullNameOverride?.trim() ? resolvedName : undefined,
    activeSchoolId: schoolId,
    activeSchoolName: schoolName,
    activeSchoolOwnerId: ownerId,
    activeRole: safeRole,
  });
  await logAudit(db, user, {
    schoolId,
    schoolName,
    schoolOwnerId: ownerId,
    action: "MEMBER_JOINED",
    details: `Joined via code ${code} as ${safeRole}`,
  });
  return schoolId;
}

// ==================== SUPER ADMIN ACTIONS ====================

export async function seedStarterSubscriptionPlans(db: Firestore, user: User) {
  const starters = [
    {
      id: "plan_basic",
      code: "BASIC",
      nameEn: "Basic Campus",
      nameHi: "बेसिक कैंपस",
      monthlyPriceInr: 999,
      annualPriceInr: 9990,
      maxStudents: 300,
      maxStaff: 35,
      featuresSummaryEn: "Up to 300 students • Attendance & student records",
      featuresSummaryHi: "300 छात्र तक • उपस्थिति और छात्र रिकॉर्ड",
    },
    {
      id: "plan_standard",
      code: "STANDARD",
      nameEn: "Standard Growth",
      nameHi: "स्टैंडर्ड ग्रोथ",
      monthlyPriceInr: 1999,
      annualPriceInr: 19990,
      maxStudents: 1200,
      maxStaff: 120,
      featuresSummaryEn: "Up to 1,200 students • Fees, receipts & parent portal",
      featuresSummaryHi: "1,200 छात्र तक • फीस, रसीद और अभिभावक पोर्टल",
    },
    {
      id: "plan_premium",
      code: "PREMIUM",
      nameEn: "Premium Pro",
      nameHi: "प्रीमियम प्रो",
      monthlyPriceInr: 3999,
      annualPriceInr: 39990,
      maxStudents: 5000,
      maxStaff: 500,
      featuresSummaryEn: "Up to 5,000 students • Full analytics, payroll & alerts",
      featuresSummaryHi: "5,000 छात्र तक • पूर्ण रिपोर्ट, वेतन और सूचनाएँ",
    },
  ];
  const batch = writeBatch(db);
  for (const p of starters) {
    const ref = doc(db, "subscription_plans", p.id);
    const snap = await getDoc(ref);
    if (!snap.exists()) {
      batch.set(ref, {
        code: p.code,
        nameEn: p.nameEn,
        nameHi: p.nameHi,
        monthlyPriceInr: p.monthlyPriceInr,
        annualPriceInr: p.annualPriceInr,
        maxStudents: p.maxStudents,
        maxStaff: p.maxStaff,
        featuresSummaryEn: p.featuresSummaryEn,
        featuresSummaryHi: p.featuresSummaryHi,
        active: true,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      });
    }
  }
  await batch.commit();
  await logAudit(db, user, {
    schoolId: "platform",
    schoolName: "EduNexOne",
    action: "PLANS_INITIALIZED",
    details: "Initialized configurable starter plans",
  });
}

export async function saveSubscriptionPlan(
  db: Firestore,
  user: User,
  plan: Omit<SubscriptionPlanConfig, "id"> & { id?: string }
) {
  const cleanCode = plan.code.trim().toUpperCase().replace(/[^A-Z0-9_-]/g, "_");
  const docId = plan.id || `plan_${cleanCode.toLowerCase()}`;
  const ref = doc(db, "subscription_plans", docId);
  const exists = (await getDoc(ref)).exists();
  const payload = {
    code: cleanCode,
    nameEn: plan.nameEn.trim(),
    nameHi: plan.nameHi.trim(),
    monthlyPriceInr: Math.max(0, Math.round(plan.monthlyPriceInr)),
    annualPriceInr: Math.max(0, Math.round(plan.annualPriceInr)),
    maxStudents: Math.max(0, Math.round(plan.maxStudents)),
    maxStaff: Math.max(0, Math.round(plan.maxStaff)),
    featuresSummaryEn: plan.featuresSummaryEn.trim(),
    featuresSummaryHi: plan.featuresSummaryHi.trim(),
    active: plan.active,
    updatedAt: serverTimestamp(),
  };
  if (exists) {
    await updateDoc(ref, payload);
  } else {
    await setDoc(ref, { ...payload, createdAt: serverTimestamp() });
  }
  await logAudit(db, user, {
    schoolId: "platform",
    schoolName: "EduNexOne",
    action: "PLAN_CONFIGURED",
    details: `Configured ${cleanCode} (₹${payload.monthlyPriceInr}/mo)`,
  });
}

export async function updateSchoolVerificationAndPlan(
  db: Firestore,
  user: User,
  school: School,
  verificationStatus: VerificationStatus,
  subscriptionStatus: SubscriptionStatus,
  options?: { rejectionReason?: string; reviewNotes?: string; infoRequestMessage?: string; actionLabel?: string }
) {
  const updates: UpdateData<DocumentData> = {
    verificationStatus,
    subscriptionStatus,
    reviewedByUid: user.uid,
    updatedAt: serverTimestamp(),
  };
  if (verificationStatus === "APPROVED") updates.approvedAt = Date.now();
  if (verificationStatus === "REJECTED") updates.rejectedAt = Date.now();
  if (options?.rejectionReason?.trim()) updates.rejectionReason = options.rejectionReason.trim().slice(0, 300);
  if (options?.reviewNotes?.trim()) updates.reviewNotes = options.reviewNotes.trim().slice(0, 500);
  if (options?.infoRequestMessage?.trim()) updates.infoRequestMessage = options.infoRequestMessage.trim().slice(0, 400);
  await updateDoc(doc(db, "schools", school.id), updates);
  const reasonText = options?.rejectionReason || options?.infoRequestMessage || options?.reviewNotes;
  await logAudit(db, user, {
    schoolId: school.id,
    schoolName: school.schoolName,
    schoolOwnerId: school.ownerId,
    action: options?.actionLabel || `VERIFICATION_${verificationStatus}`,
    details: `${school.verificationStatus} -> ${verificationStatus}, subscription ${subscriptionStatus}`,
    reason: reasonText,
    previousStatus: school.verificationStatus,
    newStatus: verificationStatus,
  });
  await upsertTargetedNotification(db, user, school, {
    dedupKey: `verif_${school.id}_${verificationStatus}`,
    title: `Institution Verification: ${verificationStatus}`,
    message: reasonText || `${school.schoolName} verification status is now ${verificationStatus}.`,
    category: "VERIFICATION",
    targetRole: "SCHOOL_OWNER",
    targetUids: [school.ownerId],
    deepLinkSection: "PROFILE",
  });
}

export async function updateSupportTicketAdmin(
  db: Firestore,
  user: User,
  ticketId: string,
  status: TicketStatus,
  assignedTo?: string,
  internalNotes?: string
) {
  const updates: UpdateData<DocumentData> = { status, updatedAt: serverTimestamp() };
  if (assignedTo !== undefined) updates.assignedTo = assignedTo.trim().slice(0, 80);
  if (internalNotes !== undefined) updates.internalNotes = internalNotes.trim().slice(0, 500);
  if (status === "RESOLVED" || status === "CLOSED") updates.resolvedAt = serverTimestamp();
  await updateDoc(doc(db, "support_tickets", ticketId), updates);
  await logAudit(db, user, {
    schoolId: "platform",
    schoolName: "EduNexOne Support",
    action: `TICKET_${status}`,
    details: `Updated support ticket ${ticketId} -> ${status}`,
    newStatus: status,
  });
}

// ==================== SCHOOL ADMIN & PHASE 2 MODULES ====================

export async function updateSchoolMemberStatusAndRole(
  db: Firestore,
  user: User,
  school: School,
  memberUid: string,
  role: UserRole,
  status: MembershipStatus
) {
  const safeRole: UserRole = role === "SUPER_ADMIN" ? "TEACHER" : role;
  const memberRef = doc(db, "schools", school.id, "members", memberUid);
  const memberSnap = await getDoc(memberRef);
  await updateDoc(memberRef, {
    role: safeRole,
    status,
    updatedAt: serverTimestamp(),
  });

  if (safeRole === "STUDENT" && status === "ACTIVE") {
    const credId = String(memberSnap.data()?.credentialId || "").trim();
    if (credId) {
      const stuSnap = await getDocs(
        query(
          collection(db, "schools", school.id, "students"),
          where("admissionNo", "==", credId),
          limit(1)
        )
      );
      const stuDoc = stuSnap.docs[0];
      if (stuDoc) {
        const stuId = stuDoc.id;
        await updateDoc(stuDoc.ref, {
          studentUid: memberUid,
          accessibleUids: arrayUnion(memberUid),
          updatedAt: serverTimestamp(),
        });
        for (const subCol of [
          "attendance",
          "fees",
          "fee_payments",
          "student_enrollments",
          "student_id_cards",
        ]) {
          const matches = await getDocs(
            query(collection(db, "schools", school.id, subCol), where("studentId", "==", stuId))
          );
          for (const d of matches.docs) {
            const patch: UpdateData<DocumentData> = {
              accessibleUids: arrayUnion(memberUid),
              updatedAt: serverTimestamp(),
            };
            if (subCol !== "fee_payments" && subCol !== "student_enrollments" && subCol !== "student_id_cards") {
              patch.studentUid = memberUid;
            } else if (subCol === "fee_payments") {
              await updateDoc(d.ref, { studentUid: memberUid }).catch(() => {});
              continue;
            }
            await updateDoc(d.ref, patch).catch(() => {});
          }
        }
      }
    }
  }

  await logAudit(db, user, {
    schoolId: school.id,
    schoolName: school.schoolName,
    schoolOwnerId: school.ownerId,
    action: `MEMBER_${status}`,
    details: `Updated member ${memberUid} to ${safeRole} (${status})`,
  });
}

export async function updateSchoolProfileAndSettings(
  db: Firestore,
  user: User,
  school: School,
  patch: {
    schoolName: string;
    schoolType: string;
    studentStrength: number;
    address: string;
    district: string;
    city: string;
    state: string;
    pinCode: string;
    principalName: string;
    contactPhone: string;
    contactEmail: string;
    academicYear: string;
    workingDays: string;
    timeZone: string;
    notificationsEnabled: boolean;
  }
) {
  await updateDoc(doc(db, "schools", school.id), {
    schoolName: patch.schoolName.trim(),
    schoolType: patch.schoolType.trim(),
    studentStrength: Math.max(1, Math.round(patch.studentStrength)),
    address: patch.address.trim(),
    district: patch.district.trim(),
    city: (patch.city || patch.district).trim().slice(0, 80),
    state: patch.state.trim(),
    pinCode: patch.pinCode.trim(),
    principalName: patch.principalName.trim(),
    contactPhone: patch.contactPhone.trim(),
    contactEmail: patch.contactEmail.trim(),
    academicYear: patch.academicYear.trim(),
    workingDays: patch.workingDays.trim(),
    timeZone: patch.timeZone.trim(),
    notificationsEnabled: patch.notificationsEnabled,
    updatedAt: serverTimestamp(),
  });
  await logAudit(db, user, {
    schoolId: school.id,
    schoolName: patch.schoolName.trim(),
    schoolOwnerId: school.ownerId,
    action: "SCHOOL_SETTINGS_UPDATED",
    details: `Updated settings (${patch.academicYear}, ${patch.workingDays})`,
  });
}

export async function resubmitVerificationDoc(db: Firestore, user: User, school: School, docName: string) {
  await updateDoc(doc(db, "schools", school.id), {
    verificationDocName: docName.trim().slice(0, 120),
    verificationStatus: "UNDER_REVIEW",
    updatedAt: serverTimestamp(),
  });
  await logAudit(db, user, {
    schoolId: school.id,
    schoolName: school.schoolName,
    schoolOwnerId: school.ownerId,
    action: "VERIFICATION_RESUBMITTED",
    details: `Uploaded updated verification document: ${docName.trim()}`,
    previousStatus: school.verificationStatus,
    newStatus: "UNDER_REVIEW",
  });
}

export async function markStudentAttendance(
  db: Firestore,
  user: User,
  school: School,
  student: Student,
  dateKey: string,
  status: AttendanceStatus,
  markedByName: string
) {
  const parentUids = Array.from(
    new Set([...(student.parentUids || []), ...(student.parentUid ? [student.parentUid] : [])])
  );
  const docId = `${student.id}_${dateKey.replace(/[^a-zA-Z0-9_-]/g, "_")}`;
  const ref = doc(db, "schools", school.id, "attendance", docId);
  const snap = await getDoc(ref);
  if (snap.exists()) {
    const updates: UpdateData<DocumentData> = {
      status,
      markedByUid: user.uid,
      markedByName: markedByName.trim().slice(0, 80) || "Staff",
      updatedAt: serverTimestamp(),
    };
    if (student.studentUid) updates.studentUid = student.studentUid;
    await updateDoc(ref, updates);
  } else {
    const payload: Record<string, unknown> = {
      schoolId: school.id,
      schoolOwnerId: school.ownerId,
      accessibleUids: staffAccessibleUids(school, user.uid),
      parentUids,
      studentId: student.id,
      studentName: student.fullName,
      className: student.className,
      section: student.section,
      classId: student.classId || "",
      sectionId: student.sectionId || "",
      academicYearId: student.academicYearId || "default",
      academicYear: student.academicYear || school.academicYear,
      dateKey,
      session: "DAILY",
      status,
      markedByUid: user.uid,
      markedByName: markedByName.trim().slice(0, 80) || "Staff",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    };
    if (student.studentUid) payload.studentUid = student.studentUid;
    if (student.parentUid) payload.parentUid = student.parentUid;
    else if (parentUids[0]) payload.parentUid = parentUids[0];
    await setDoc(ref, payload);
  }
  if (status === "ABSENT" || status === "LATE") {
    const targets = Array.from(
      new Set([...parentUids, ...(student.studentUid ? [student.studentUid] : [])])
    ).filter(Boolean);
    await upsertTargetedNotification(db, user, school, {
      dedupKey: `att_${student.id}_${dateKey}_DAILY`,
      title: status === "ABSENT" ? `Absence Alert: ${student.fullName}` : `Late Arrival: ${student.fullName}`,
      message: `${student.fullName} (${student.className}-${student.section}) was marked ${status} on ${dateKey}.`,
      category: "ATTENDANCE",
      targetRole: "PARENT",
      targetUids: targets,
      studentId: student.id,
      deepLinkSection: "ATTENDANCE",
    });
  }
}

export async function createFeeInvoice(
  db: Firestore,
  user: User,
  school: School,
  student: Student,
  input: { title: string; amountInr: number; discountInr: number; lateFeeInr: number; dueDate: string }
) {
  const parentUids = Array.from(
    new Set([...(student.parentUids || []), ...(student.parentUid ? [student.parentUid] : [])])
  );
  const ref = doc(collection(db, "schools", school.id, "fees"));
  const payload: Record<string, unknown> = {
    schoolId: school.id,
    schoolOwnerId: school.ownerId,
    accessibleUids: staffAccessibleUids(school, user.uid),
    parentUids,
    studentId: student.id,
    studentName: student.fullName,
    className: `${student.className}-${student.section}`,
    classId: student.classId || "",
    section: student.section || "",
    sectionId: student.sectionId || "",
    academicYearId: student.academicYearId || "default",
    academicYear: student.academicYear || school.academicYear,
    category: "TUITION",
    title: input.title.trim(),
    amountInr: Math.max(1, Math.round(input.amountInr)),
    discountInr: Math.max(0, Math.round(input.discountInr)),
    lateFeeInr: Math.max(0, Math.round(input.lateFeeInr)),
    paidAmountInr: 0,
    dueDate: input.dueDate.trim(),
    status: "PENDING",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  };
  if (student.studentUid) payload.studentUid = student.studentUid;
  if (student.parentUid) payload.parentUid = student.parentUid;
  else if (parentUids[0]) payload.parentUid = parentUids[0];
  await setDoc(ref, payload);

  const targets = Array.from(
    new Set([...parentUids, ...(student.studentUid ? [student.studentUid] : [])])
  ).filter(Boolean);
  await upsertTargetedNotification(db, user, school, {
    dedupKey: `fee_due_${ref.id}`,
    title: `Fee Due: ${input.title.trim()}`,
    message: `₹${Math.max(1, Math.round(input.amountInr) - Math.max(0, Math.round(input.discountInr)) + Math.max(0, Math.round(input.lateFeeInr)))} due on ${input.dueDate.trim()} for ${student.fullName}.`,
    category: "FEE_ALERT",
    targetRole: "PARENT",
    targetUids: targets,
    studentId: student.id,
    deepLinkSection: "FEES",
  });

  await logAudit(db, user, {
    schoolId: school.id,
    schoolName: school.schoolName,
    schoolOwnerId: school.ownerId,
    action: "FEE_INVOICE_CREATED",
    details: `₹${input.amountInr} for ${student.fullName}`,
  });
}

export async function submitParentPaymentReference(
  db: Firestore,
  school: School,
  fee: FeeRecord,
  paymentMethod: string,
  paymentReference: string,
  actorUser?: User | null
) {
  await updateDoc(doc(db, "schools", school.id, "fees", fee.id), {
    status: "AWAITING_VERIFICATION",
    paymentMethod: paymentMethod.trim().slice(0, 40) || "UPI",
    paymentReference: paymentReference.trim().slice(0, 80),
    updatedAt: serverTimestamp(),
  });
  if (actorUser) {
    await upsertTargetedNotification(db, actorUser, school, {
      dedupKey: `fee_ref_${fee.id}`,
      title: `Payment Ref Submitted: ${fee.studentName}`,
      message: `${fee.title} (${paymentMethod.trim() || "UPI"} Ref: ${paymentReference.trim()}) is awaiting finance verification.`,
      category: "FEE_ALERT",
      targetRole: "ACCOUNTANT",
      targetUids: [school.ownerId],
      studentId: fee.studentId,
      deepLinkSection: "FEES",
    });
  }
}

export async function verifyAndMarkFeePaid(
  db: Firestore,
  user: User,
  school: School,
  fee: FeeRecord,
  paymentMethod: string
) {
  const feeRef = doc(db, "schools", school.id, "fees", fee.id);
  const paymentRef = doc(collection(db, "schools", school.id, "fee_payments"));
  const receipt = Phase4Validator.generateReceiptNumber(todayKey());
  const methodUpper = paymentMethod.toUpperCase().includes("UPI")
    ? "UPI"
    : paymentMethod.toUpperCase().includes("BANK")
    ? "BANK_TRANSFER"
    : paymentMethod.toUpperCase().includes("CHEQUE")
    ? "CHEQUE"
    : "CASH";

  const txOutcome = await runTransaction(db, async (tx) => {
    const snap = await tx.get(feeRef);
    const live = snap.exists() ? ({ id: snap.id, ...(snap.data() as Omit<FeeRecord, "id">) }) : fee;
    if (live.status === "PAID") {
      throw new Error("This invoice is already marked PAID.");
    }
    const net = netPayableInr(live);
    const alreadyPaid = effectivePaidAmountInr(live);
    const payAmount = Math.max(0, net - alreadyPaid);
    if (payAmount <= 0) {
      throw new Error("This invoice has zero remaining balance.");
    }

    const parentUids = Array.from(
      new Set([...(live.parentUids || fee.parentUids || []), ...(live.parentUid ? [live.parentUid] : fee.parentUid ? [fee.parentUid] : [])])
    );
    const stuUid = live.studentUid || fee.studentUid || null;

    tx.update(feeRef, {
      status: "PAID",
      paidAmountInr: net,
      lastPaymentDate: todayKey(),
      receiptNumber: receipt,
      paymentMethod: paymentMethod.trim().slice(0, 40) || "Cash",
      updatedAt: serverTimestamp(),
    });

    const paymentPayload: Record<string, unknown> = {
      schoolId: school.id,
      schoolOwnerId: school.ownerId,
      accessibleUids: staffAccessibleUids(school, user.uid),
      parentUids,
      feeId: live.id,
      feeTitle: live.title,
      category: live.category || "TUITION",
      studentId: live.studentId,
      studentName: live.studentName,
      admissionNo: "",
      className: live.className,
      section: live.section || "",
      academicYearId: live.academicYearId || "default",
      academicYear: live.academicYear || school.academicYear,
      receiptNumber: receipt,
      totalInvoiceAmountInr: net,
      amountPaidInr: payAmount,
      remainingBalanceInr: 0,
      paymentDate: todayKey(),
      paymentMethod: methodUpper,
      recordedByUid: user.uid,
      recordedByName: (user.displayName || user.email || "Accountant").slice(0, 80),
      schoolName: school.schoolName,
      createdAt: serverTimestamp(),
    };
    if (stuUid) paymentPayload.studentUid = stuUid;
    if (live.parentUid || parentUids[0]) paymentPayload.parentUid = live.parentUid || parentUids[0];
    if (live.paymentReference) paymentPayload.referenceNumber = live.paymentReference;
    tx.set(paymentRef, paymentPayload);

    return { payAmount, studentName: live.studentName, studentId: live.studentId, title: live.title, parentUids, stuUid };
  });

  const targets = Array.from(
    new Set([...txOutcome.parentUids, ...(txOutcome.stuUid ? [txOutcome.stuUid] : [])])
  ).filter(Boolean);
  await upsertTargetedNotification(db, user, school, {
    dedupKey: `fee_rcp_${receipt}`,
    title: `Fee Receipt Issued: ${receipt}`,
    message: `Paid ₹${txOutcome.payAmount.toLocaleString("en-IN")} for ${txOutcome.studentName} (${txOutcome.title}). Balance: ₹0.`,
    category: "FEE_ALERT",
    targetRole: "PARENT",
    targetUids: targets,
    studentId: txOutcome.studentId,
    deepLinkSection: "FEES",
  });

  await logAudit(db, user, {
    schoolId: school.id,
    schoolName: school.schoolName,
    schoolOwnerId: school.ownerId,
    action: "FEE_VERIFIED_PAID",
    details: `Receipt ${receipt} for ${txOutcome.studentName}`,
  });
  return receipt;
}

export async function publishNotification(
  db: Firestore,
  user: User,
  school: School,
  input: {
    title: string;
    message: string;
    category: NotificationCategory;
    targetRole: string;
    targetUids?: string[];
    studentId?: string | null;
    dedupKey?: string | null;
    deepLinkSection?: string | null;
  }
) {
  const cleanTargets = (input.targetUids || []).filter(Boolean);
  const docRef = input.dedupKey?.trim()
    ? doc(db, "schools", school.id, "notifications", cleanDedupDocId(input.dedupKey))
    : doc(collection(db, "schools", school.id, "notifications"));
  if (input.dedupKey?.trim()) {
    const existing = await getDoc(docRef).catch(() => null);
    if (existing?.exists()) return;
  }
  const payload: Record<string, unknown> = {
    schoolId: school.id,
    schoolOwnerId: school.ownerId,
    accessibleUids: buildNotificationAccessibleUids(school, user.uid, cleanTargets),
    title: input.title.trim().slice(0, 120),
    message: input.message.trim().slice(0, 500),
    category: input.category,
    targetRole: input.targetRole,
    senderName: (user.displayName || "School Admin").slice(0, 80),
    readByUids: [user.uid],
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  };
  if (cleanTargets.length > 0) payload.targetUids = cleanTargets.slice(0, 50);
  if (input.studentId?.trim()) payload.studentId = input.studentId.trim().slice(0, 128);
  if (input.dedupKey?.trim()) payload.dedupKey = input.dedupKey.trim().slice(0, 120);
  if (input.deepLinkSection?.trim()) payload.deepLinkSection = input.deepLinkSection.trim().slice(0, 40);
  await setDoc(docRef, payload);
}

export async function upsertTargetedNotification(
  db: Firestore,
  user: User,
  school: School,
  input: {
    dedupKey: string;
    title: string;
    message: string;
    category: NotificationCategory;
    targetRole: string;
    targetUids: string[];
    studentId?: string | null;
    deepLinkSection?: string | null;
  }
) {
  try {
    await publishNotification(db, user, school, input);
  } catch {
    // Best-effort notification delivery should not break primary operation
  }
}

export async function markNotificationRead(
  db: Firestore,
  schoolId: string,
  notificationId: string,
  uid: string
) {
  await updateDoc(doc(db, "schools", schoolId, "notifications", notificationId), {
    readByUids: arrayUnion(uid),
    updatedAt: serverTimestamp(),
  });
}

export async function markAllNotificationsRead(
  db: Firestore,
  schoolId: string,
  notifications: SchoolNotification[],
  uid: string
) {
  const unread = notifications.filter((n) => !(n.readByUids || []).includes(uid));
  for (let i = 0; i < unread.length; i += 200) {
    const batch = writeBatch(db);
    unread.slice(i, i + 200).forEach((n) => {
      batch.update(doc(db, "schools", schoolId, "notifications", n.id), {
        readByUids: arrayUnion(uid),
        updatedAt: serverTimestamp(),
      });
    });
    await batch.commit();
  }
}

export async function syncOverdueFeeReminders(
  db: Firestore,
  user: User,
  school: School,
  fees: FeeRecord[],
  existingNotifications: SchoolNotification[]
) {
  const existingKeys = new Set(existingNotifications.map((n) => n.dedupKey).filter(Boolean));
  const today = todayKey();
  const overdue = fees.filter((f) => Phase4Validator.isInvoiceOverdue(f, today)).slice(0, 20);
  for (const fee of overdue) {
    const key = `overdue_${fee.id}_${today}`;
    if (existingKeys.has(key)) continue;
    const targets = Array.from(
      new Set([...(fee.parentUids || []), ...(fee.parentUid ? [fee.parentUid] : []), ...(fee.studentUid ? [fee.studentUid] : [])])
    ).filter(Boolean);
    const pending = Math.max(0, netPayableInr(fee) - effectivePaidAmountInr(fee));
    await upsertTargetedNotification(db, user, school, {
      dedupKey: key,
      title: `Overdue Fee Reminder: ${fee.studentName}`,
      message: `${fee.title} balance ₹${pending.toLocaleString("en-IN")} was due on ${fee.dueDate}.`,
      category: "FEE_ALERT",
      targetRole: "PARENT",
      targetUids: targets,
      studentId: fee.studentId,
      deepLinkSection: "FEES",
    });
  }
}

export async function createSupportTicket(
  db: Firestore,
  user: User,
  schoolId: string,
  schoolName: string,
  subject: string,
  description: string
) {
  await setDoc(doc(collection(db, "support_tickets")), {
    userId: user.uid,
    schoolId: schoolId || "platform",
    schoolName: schoolName || "EduNexOne",
    subject: subject.trim(),
    description: description.trim(),
    status: "OPEN",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
}

// ==================== PHASE 3 PEOPLE & ACADEMICS ====================

export async function saveStudentFull(
  db: Firestore,
  user: User,
  school: School,
  existingStudents: Student[],
  editingStudent: Student | null,
  input: {
    admissionNo: string;
    fullName: string;
    dateOfBirth: string;
    gender: string;
    bloodGroup?: string;
    nationality: string;
    address: string;
    pinCode: string;
    admissionDate: string;
    academicYearId: string;
    academicYear: string;
    classId: string;
    className: string;
    sectionId: string;
    section: string;
    rollNumber: number;
    previousSchool?: string;
    previousClass?: string;
    fatherName: string;
    motherName: string;
    guardianName?: string;
    parentPhone: string;
    secondaryPhone?: string;
    parentEmail?: string;
    relationship: string;
    guardianAddress: string;
    emergencyContact: string;
    medicalAllergies?: string;
    medicalConditions?: string;
    medicalInstructions?: string;
    canWriteMedical: boolean;
  }
): Promise<string> {
  if (!editingStudent && school.verificationStatus !== "APPROVED") {
    throw new Error("Institution must be APPROVED by Super Admin before admitting active students.");
  }
  if (!Phase3Validator.isAdmissionNoUnique(input.admissionNo, existingStudents, editingStudent?.id)) {
    throw new Error(`Admission number ${input.admissionNo.trim()} already exists in this school.`);
  }
  const primaryParent =
    input.fatherName.trim() || input.guardianName?.trim() || input.motherName.trim() || "Parent";
  const cleanYear = input.academicYear.trim() || school.academicYear || "2026-27";
  const resolvedYearId = input.academicYearId || Phase3Validator.normalizeKey(cleanYear);
  const cleanSection = input.section.trim().toUpperCase();
  const col = collection(db, "schools", school.id, "students");
  const stuRef = editingStudent ? doc(col, editingStudent.id) : doc(col);
  const accessible = staffAccessibleUids(school, user.uid);
  const batch = writeBatch(db);

  const studentData: UpdateData<DocumentData> = {
    admissionNo: input.admissionNo.trim(),
    fullName: input.fullName.trim(),
    className: input.className.trim(),
    section: cleanSection,
    rollNumber: Math.max(1, Math.round(input.rollNumber)),
    parentName: primaryParent,
    parentPhone: input.parentPhone.trim(),
    academicYearId: resolvedYearId,
    academicYear: cleanYear,
    classId: input.classId,
    sectionId: input.sectionId,
    dateOfBirth: input.dateOfBirth.trim(),
    gender: input.gender.trim(),
    nationality: input.nationality.trim() || "Indian",
    address: input.address.trim(),
    pinCode: input.pinCode.trim(),
    admissionDate: input.admissionDate.trim() || todayKey(),
    fatherName: input.fatherName.trim(),
    motherName: input.motherName.trim(),
    relationship: input.relationship.trim() || "Parent",
    guardianAddress: input.guardianAddress.trim(),
    emergencyContact: input.emergencyContact.trim(),
    updatedAt: serverTimestamp(),
  };
  if (input.parentEmail?.trim()) studentData.parentEmail = input.parentEmail.trim();
  if (input.bloodGroup?.trim()) studentData.bloodGroup = input.bloodGroup.trim();
  if (input.previousSchool?.trim()) studentData.previousSchool = input.previousSchool.trim();
  if (input.previousClass?.trim()) studentData.previousClass = input.previousClass.trim();
  if (input.guardianName?.trim()) studentData.guardianName = input.guardianName.trim();
  if (input.secondaryPhone?.trim()) studentData.secondaryPhone = input.secondaryPhone.trim();

  if (!editingStudent) {
    batch.set(stuRef, {
      ...studentData,
      schoolId: school.id,
      schoolOwnerId: school.ownerId,
      accessibleUids: accessible,
      parentUids: [],
      archived: false,
      status: "ACTIVE",
      createdAt: serverTimestamp(),
    });
  } else {
    batch.update(stuRef, studentData);
  }

  const enrollId = Phase3Validator.deterministicEnrollmentId(stuRef.id, resolvedYearId);
  const enrollRef = doc(db, "schools", school.id, "student_enrollments", enrollId);
  batch.set(enrollRef, {
    schoolId: school.id,
    schoolOwnerId: school.ownerId,
    accessibleUids: Array.from(
      new Set([
        ...accessible,
        ...(editingStudent?.parentUids || []),
        ...(editingStudent?.studentUid ? [editingStudent.studentUid] : []),
      ])
    ).slice(0, 50),
    studentId: stuRef.id,
    studentName: input.fullName.trim(),
    admissionNo: input.admissionNo.trim(),
    academicYearId: resolvedYearId,
    academicYearName: cleanYear,
    classId: input.classId,
    className: input.className.trim(),
    sectionId: input.sectionId,
    sectionName: cleanSection,
    rollNumber: Math.max(1, Math.round(input.rollNumber)),
    status: "ENROLLED",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });

  if (
    input.canWriteMedical &&
    (input.medicalAllergies?.trim() || input.medicalConditions?.trim() || input.medicalInstructions?.trim())
  ) {
    batch.set(doc(db, "schools", school.id, "student_medical_notes", stuRef.id), {
      schoolId: school.id,
      schoolOwnerId: school.ownerId,
      studentId: stuRef.id,
      studentName: input.fullName.trim(),
      allergies: (input.medicalAllergies || "").trim(),
      conditions: (input.medicalConditions || "").trim(),
      emergencyInstructions: (input.medicalInstructions || "").trim(),
      doctorContact: input.emergencyContact.trim(),
      updatedByName: user.displayName || "School Admin",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
  }

  await batch.commit();
  await logAudit(db, user, {
    schoolId: school.id,
    schoolName: school.schoolName,
    schoolOwnerId: school.ownerId,
    action: editingStudent ? "STUDENT_UPDATED" : "STUDENT_ADMITTED",
    details: `${editingStudent ? "Updated" : "Admitted"} ${input.fullName.trim()} (${input.admissionNo.trim()})`,
  });
  return stuRef.id;
}

export async function archiveOrRestoreStudent(db: Firestore, user: User, school: School, student: Student, archive: boolean) {
  await updateDoc(doc(db, "schools", school.id, "students", student.id), {
    archived: archive,
    status: archive ? "ARCHIVED" : "ACTIVE",
    updatedAt: serverTimestamp(),
  });
  await logAudit(db, user, {
    schoolId: school.id,
    schoolName: school.schoolName,
    schoolOwnerId: school.ownerId,
    action: archive ? "STUDENT_ARCHIVED" : "STUDENT_RESTORED",
    details: `${archive ? "Archived" : "Restored"} ${student.fullName} (${student.admissionNo})`,
  });
}

export async function saveMedicalNote(
  db: Firestore,
  user: User,
  school: School,
  student: Student,
  note: { allergies: string; conditions: string; emergencyInstructions: string; doctorContact: string }
) {
  const ref = doc(db, "schools", school.id, "student_medical_notes", student.id);
  const exists = (await getDoc(ref)).exists();
  const payload = {
    schoolId: school.id,
    schoolOwnerId: school.ownerId,
    studentId: student.id,
    studentName: student.fullName,
    allergies: note.allergies.trim(),
    conditions: note.conditions.trim(),
    emergencyInstructions: note.emergencyInstructions.trim(),
    doctorContact: note.doctorContact.trim(),
    updatedByName: user.displayName || "School Admin",
    updatedAt: serverTimestamp(),
  };
  if (exists) await updateDoc(ref, payload);
  else await setDoc(ref, { ...payload, createdAt: serverTimestamp() });
}

export async function transferStudent(
  db: Firestore,
  user: User,
  school: School,
  student: Student,
  input: {
    newClassId: string;
    newClassName: string;
    newSectionId: string;
    newSectionName: string;
    newRollNumber: number;
    transferType: string;
    reason: string;
    markTransferredOut: boolean;
  }
) {
  const cleanSec = input.newSectionName.trim().toUpperCase() || student.section;
  const cleanClass = input.newClassName.trim() || student.className;
  const accessible = Array.from(new Set([...staffAccessibleUids(school, user.uid), ...(student.parentUids || [])])).slice(0, 50);
  const yearId = student.academicYearId || Phase3Validator.normalizeKey(student.academicYear || school.academicYear);
  const batch = writeBatch(db);
  batch.update(doc(db, "schools", school.id, "students", student.id), {
    classId: input.newClassId,
    className: cleanClass,
    sectionId: input.newSectionId,
    section: cleanSec,
    rollNumber: Math.max(1, Math.round(input.newRollNumber)),
    ...(input.markTransferredOut ? { status: "TRANSFERRED", archived: true } : {}),
    updatedAt: serverTimestamp(),
  });
  batch.set(doc(db, "schools", school.id, "student_enrollments", Phase3Validator.deterministicEnrollmentId(student.id, yearId)), {
    schoolId: school.id,
    schoolOwnerId: school.ownerId,
    accessibleUids: accessible,
    studentId: student.id,
    studentName: student.fullName,
    admissionNo: student.admissionNo,
    academicYearId: yearId,
    academicYearName: student.academicYear || school.academicYear,
    classId: input.newClassId,
    className: cleanClass,
    sectionId: input.newSectionId,
    sectionName: cleanSec,
    rollNumber: Math.max(1, Math.round(input.newRollNumber)),
    status: input.markTransferredOut ? "TRANSFERRED" : "ENROLLED",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  batch.set(doc(collection(db, "schools", school.id, "student_transfers")), {
    schoolId: school.id,
    schoolOwnerId: school.ownerId,
    accessibleUids: accessible,
    studentId: student.id,
    studentName: student.fullName,
    admissionNo: student.admissionNo,
    academicYearId: yearId,
    previousClass: student.className,
    previousSection: student.section,
    newClass: cleanClass,
    newSection: cleanSec,
    transferType: input.transferType,
    transferDate: todayKey(),
    reason: input.reason.trim(),
    authorizedByUid: user.uid,
    authorizedByName: user.displayName || "School Admin",
    createdAt: serverTimestamp(),
  });
  await batch.commit();
}

export async function promoteStudentsBatch(
  db: Firestore,
  user: User,
  school: School,
  students: Student[],
  enrollments: StudentEnrollment[],
  targetYear: AcademicYear,
  targetClassId: string,
  targetClassName: string,
  targetSectionId: string,
  targetSectionName: string
): Promise<number> {
  const existingSet = new Set(
    enrollments
      .filter((e) => e.academicYearId === targetYear.id && e.status === "ENROLLED")
      .map((e) => e.studentId)
  );
  const eligible = students.filter((s) => !existingSet.has(s.id));
  if (eligible.length === 0) throw new Error(`All selected students are already enrolled in ${targetYear.name}.`);

  const batch = writeBatch(db);
  const baseAccessible = staffAccessibleUids(school, user.uid);
  const cleanSec = targetSectionName.trim().toUpperCase();

  for (const s of eligible) {
    const enrollId = Phase3Validator.deterministicEnrollmentId(s.id, targetYear.id);
    const enrollRef = doc(db, "schools", school.id, "student_enrollments", enrollId);
    if ((await getDoc(enrollRef)).exists()) {
      throw new Error(`${s.fullName} is already enrolled in ${targetYear.name}.`);
    }
    const accessible = Array.from(new Set([...baseAccessible, ...(s.parentUids || [])])).slice(0, 50);
    batch.update(doc(db, "schools", school.id, "students", s.id), {
      academicYearId: targetYear.id,
      academicYear: targetYear.name,
      classId: targetClassId,
      className: targetClassName.trim(),
      sectionId: targetSectionId,
      section: cleanSec,
      updatedAt: serverTimestamp(),
    });
    batch.set(enrollRef, {
      schoolId: school.id,
      schoolOwnerId: school.ownerId,
      accessibleUids: accessible,
      studentId: s.id,
      studentName: s.fullName,
      admissionNo: s.admissionNo,
      academicYearId: targetYear.id,
      academicYearName: targetYear.name,
      classId: targetClassId,
      className: targetClassName.trim(),
      sectionId: targetSectionId,
      sectionName: cleanSec,
      rollNumber: s.rollNumber,
      status: "ENROLLED",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
    batch.set(doc(collection(db, "schools", school.id, "student_promotions")), {
      schoolId: school.id,
      schoolOwnerId: school.ownerId,
      accessibleUids: accessible,
      studentId: s.id,
      studentName: s.fullName,
      admissionNo: s.admissionNo,
      fromAcademicYearId: s.academicYearId || Phase3Validator.normalizeKey(s.academicYear),
      fromAcademicYearName: s.academicYear || school.academicYear,
      toAcademicYearId: targetYear.id,
      toAcademicYearName: targetYear.name,
      fromClass: s.className,
      fromSection: s.section,
      toClass: targetClassName.trim(),
      toSection: cleanSec,
      promotionDate: todayKey(),
      promotedByUid: user.uid,
      promotedByName: user.displayName || "School Admin",
      createdAt: serverTimestamp(),
    });
  }
  await batch.commit();
  return eligible.length;
}

export async function saveTeacherFull(
  db: Firestore,
  user: User,
  school: School,
  teachers: Teacher[],
  staff: StaffMember[],
  editing: Teacher | null,
  input: {
    employeeCode: string;
    fullName: string;
    dateOfBirth: string;
    gender: string;
    phone: string;
    email: string;
    address: string;
    qualification: string;
    specialization: string;
    experienceYears: number;
    joiningDate: string;
    department: string;
    designation: string;
    assignedSubjects: string;
    assignedClasses: string;
    monthlySalaryInr: number;
    status: string;
  }
) {
  if (!editing && school.verificationStatus !== "APPROVED") {
    throw new Error("Institution must be APPROVED by Super Admin before onboarding teachers.");
  }
  if (!Phase3Validator.isEmployeeCodeUnique(input.employeeCode, teachers, staff, editing?.id)) {
    throw new Error(`Employee ID ${input.employeeCode.trim()} already exists in this school.`);
  }
  const col = collection(db, "schools", school.id, "teachers");
  const ref = editing ? doc(col, editing.id) : doc(col);
  const batch = writeBatch(db);
  const common = {
    employeeCode: input.employeeCode.trim(),
    fullName: input.fullName.trim(),
    subject: (input.assignedSubjects.trim() || input.specialization.trim() || "General").slice(0, 60),
    assignedSubjects: input.assignedSubjects.trim(),
    assignedClasses: (input.assignedClasses.trim() || "Unassigned").slice(0, 80),
    phone: input.phone.trim(),
    email: input.email.trim(),
    monthlySalaryInr: Math.max(0, Math.min(1000000, Math.round(input.monthlySalaryInr))),
    dateOfBirth: input.dateOfBirth.trim(),
    gender: input.gender.trim(),
    address: input.address.trim(),
    qualification: input.qualification.trim(),
    specialization: input.specialization.trim(),
    experienceYears: Math.max(0, Math.round(input.experienceYears)),
    joiningDate: input.joiningDate.trim(),
    department: input.department.trim() || "Academics",
    designation: input.designation.trim() || "Teacher",
    status: input.status || "ACTIVE",
    updatedAt: serverTimestamp(),
  };
  if (!editing) {
    batch.set(ref, {
      ...common,
      schoolId: school.id,
      schoolOwnerId: school.ownerId,
      accessibleUids: staffAccessibleUids(school, user.uid),
      archived: false,
      createdAt: serverTimestamp(),
    });
  } else {
    batch.update(ref, common);
  }
  batch.set(doc(db, "schools", school.id, "staff_hr_compensation", ref.id), {
    schoolId: school.id,
    schoolOwnerId: school.ownerId,
    personId: ref.id,
    personType: "TEACHER",
    fullName: input.fullName.trim(),
    monthlySalaryInr: common.monthlySalaryInr,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  await batch.commit();
}

export async function archiveOrRestoreTeacher(db: Firestore, school: School, teacher: Teacher, archive: boolean) {
  await updateDoc(doc(db, "schools", school.id, "teachers", teacher.id), {
    archived: archive,
    status: archive ? "ARCHIVED" : "ACTIVE",
    updatedAt: serverTimestamp(),
  });
}

export async function assignTeacherToClassAndSubjects(
  db: Firestore,
  user: User,
  school: School,
  teacher: Teacher,
  schoolClass: SchoolClass,
  sectionName: string,
  subjects: SubjectItem[],
  isClassTeacher: boolean
) {
  const cleanSec = sectionName.trim().toUpperCase();
  const accessible = staffAccessibleUids(school, user.uid);
  const batch = writeBatch(db);
  batch.set(
    doc(
      db,
      "schools",
      school.id,
      "teacher_class_assignments",
      `${teacher.id}_${schoolClass.id}_${Phase3Validator.normalizeKey(cleanSec)}`
    ),
    {
      schoolId: school.id,
      schoolOwnerId: school.ownerId,
      accessibleUids: accessible,
      teacherId: teacher.id,
      teacherName: teacher.fullName,
      classId: schoolClass.id,
      className: schoolClass.name,
      sectionId: Phase3Validator.deterministicSectionId(schoolClass.id, cleanSec),
      sectionName: cleanSec,
      academicYearId: schoolClass.academicYearId,
      isClassTeacher,
      status: "ACTIVE",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    }
  );
  for (const subj of subjects) {
    batch.set(doc(db, "schools", school.id, "teacher_subject_assignments", `${teacher.id}_${schoolClass.id}_${subj.id}`), {
      schoolId: school.id,
      schoolOwnerId: school.ownerId,
      accessibleUids: accessible,
      teacherId: teacher.id,
      teacherName: teacher.fullName,
      subjectId: subj.id,
      subjectName: subj.name,
      classId: schoolClass.id,
      className: schoolClass.name,
      sectionName: cleanSec,
      academicYearId: schoolClass.academicYearId,
      status: "ACTIVE",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
  }
  const classLabel = `${schoolClass.name}-${cleanSec}`;
  const mergedClasses = Array.from(
    new Set([
      ...teacher.assignedClasses
        .split(",")
        .map((c) => c.trim())
        .filter((c) => c && c !== "Unassigned"),
      classLabel,
    ])
  )
    .join(", ")
    .slice(0, 80);
  const mergedSubjects = Array.from(
    new Set([
      ...teacher.assignedSubjects
        .split(",")
        .map((s) => s.trim())
        .filter(Boolean),
      ...subjects.map((s) => s.name),
    ])
  ).join(", ");
  batch.update(doc(db, "schools", school.id, "teachers", teacher.id), {
    assignedClasses: mergedClasses || classLabel,
    assignedSubjects: mergedSubjects,
    updatedAt: serverTimestamp(),
  });
  if (isClassTeacher) {
    batch.update(doc(db, "schools", school.id, "classes", schoolClass.id), {
      classTeacherId: teacher.id,
      classTeacherName: teacher.fullName,
      updatedAt: serverTimestamp(),
    });
  }
  await batch.commit();
}

export async function saveStaffMember(
  db: Firestore,
  user: User,
  school: School,
  staff: StaffMember[],
  teachers: Teacher[],
  editing: StaffMember | null,
  input: {
    employeeCode: string;
    fullName: string;
    category: StaffCategory;
    department: string;
    designation: string;
    phone: string;
    email: string;
    address: string;
    joiningDate: string;
    monthlySalaryInr: number;
    status: string;
  }
) {
  if (!editing && school.verificationStatus !== "APPROVED") {
    throw new Error("Institution must be APPROVED by Super Admin before onboarding staff.");
  }
  if (!Phase3Validator.isEmployeeCodeUnique(input.employeeCode, teachers, staff, editing?.id)) {
    throw new Error(`Employee ID ${input.employeeCode.trim()} already exists in this school.`);
  }
  const col = collection(db, "schools", school.id, "staff");
  const ref = editing ? doc(col, editing.id) : doc(col);
  const batch = writeBatch(db);
  const salary = Math.max(0, Math.min(1000000, Math.round(input.monthlySalaryInr)));
  const common = {
    employeeCode: input.employeeCode.trim(),
    fullName: input.fullName.trim(),
    category: input.category,
    department: input.department.trim() || input.category,
    designation: input.designation.trim() || input.category,
    phone: input.phone.trim(),
    email: input.email.trim(),
    address: input.address.trim(),
    joiningDate: input.joiningDate.trim(),
    monthlySalaryInr: salary,
    status: input.status || "ACTIVE",
    updatedAt: serverTimestamp(),
  };
  if (!editing) {
    batch.set(ref, {
      ...common,
      schoolId: school.id,
      schoolOwnerId: school.ownerId,
      accessibleUids: staffAccessibleUids(school, user.uid),
      archived: false,
      createdAt: serverTimestamp(),
    });
  } else {
    batch.update(ref, common);
  }
  batch.set(doc(db, "schools", school.id, "staff_hr_compensation", ref.id), {
    schoolId: school.id,
    schoolOwnerId: school.ownerId,
    personId: ref.id,
    personType: "STAFF",
    fullName: input.fullName.trim(),
    monthlySalaryInr: salary,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  await batch.commit();
}

export async function archiveOrRestoreStaff(db: Firestore, school: School, staff: StaffMember, archive: boolean) {
  await updateDoc(doc(db, "schools", school.id, "staff", staff.id), {
    archived: archive,
    status: archive ? "ARCHIVED" : "ACTIVE",
    updatedAt: serverTimestamp(),
  });
}

export async function saveAcademicYear(
  db: Firestore,
  user: User,
  school: School,
  existingYears: AcademicYear[],
  editing: AcademicYear | null,
  input: { name: string; startDate: string; endDate: string; isCurrent: boolean }
) {
  if (Phase3Validator.hasOverlappingAcademicYear(input.startDate, input.endDate, existingYears, editing?.id)) {
    throw new Error("Academic year dates are invalid or overlap an existing active academic year.");
  }
  const col = collection(db, "schools", school.id, "academic_years");
  const docId = editing?.id || `ay_${Phase3Validator.normalizeKey(input.name)}`;
  const batch = writeBatch(db);
  if (input.isCurrent) {
    for (const other of existingYears.filter((y) => y.isCurrent && y.id !== docId)) {
      batch.update(doc(col, other.id), { isCurrent: false, updatedAt: serverTimestamp() });
    }
    batch.update(doc(db, "schools", school.id), { academicYear: input.name.trim(), updatedAt: serverTimestamp() });
  }
  if (!editing) {
    batch.set(doc(col, docId), {
      schoolId: school.id,
      schoolOwnerId: school.ownerId,
      accessibleUids: staffAccessibleUids(school, user.uid),
      name: input.name.trim(),
      startDate: input.startDate.trim(),
      endDate: input.endDate.trim(),
      isCurrent: input.isCurrent,
      status: "ACTIVE",
      archived: false,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
  } else {
    batch.update(doc(col, docId), {
      name: input.name.trim(),
      startDate: input.startDate.trim(),
      endDate: input.endDate.trim(),
      isCurrent: input.isCurrent,
      updatedAt: serverTimestamp(),
    });
  }
  await batch.commit();
}

export async function archiveAcademicYear(db: Firestore, school: School, year: AcademicYear) {
  await updateDoc(doc(db, "schools", school.id, "academic_years", year.id), {
    isCurrent: false,
    archived: true,
    status: "ARCHIVED",
    updatedAt: serverTimestamp(),
  });
}

export async function saveSubject(
  db: Firestore,
  user: User,
  school: School,
  editing: SubjectItem | null,
  input: { name: string; code: string; department: string; description: string }
) {
  const col = collection(db, "schools", school.id, "subjects");
  const ref = editing ? doc(col, editing.id) : doc(col);
  const payload = {
    name: input.name.trim(),
    code: input.code.trim().toUpperCase(),
    department: input.department.trim() || "Academics",
    description: input.description.trim(),
    updatedAt: serverTimestamp(),
  };
  if (!editing) {
    await setDoc(ref, {
      ...payload,
      schoolId: school.id,
      schoolOwnerId: school.ownerId,
      accessibleUids: staffAccessibleUids(school, user.uid),
      status: "ACTIVE",
      archived: false,
      createdAt: serverTimestamp(),
    });
  } else {
    await updateDoc(ref, payload);
  }
}

export async function saveSchoolClass(
  db: Firestore,
  user: User,
  school: School,
  existingClasses: SchoolClass[],
  editing: SchoolClass | null,
  input: {
    academicYearId: string;
    academicYearName: string;
    name: string;
    code: string;
    classTeacher: Teacher | null;
    capacity: number;
    subjects: SubjectItem[];
  }
) {
  const cleanName = input.name.trim();
  const dup = existingClasses.some(
    (c) =>
      c.id !== editing?.id &&
      !c.archived &&
      c.academicYearId === input.academicYearId &&
      c.name.trim().toLowerCase() === cleanName.toLowerCase()
  );
  if (dup) throw new Error(`Class '${cleanName}' already exists in ${input.academicYearName}.`);
  const col = collection(db, "schools", school.id, "classes");
  const ref = editing ? doc(col, editing.id) : doc(col);
  const payload = {
    name: cleanName,
    code: input.code.trim().toUpperCase() || Phase3Validator.normalizeKey(cleanName).toUpperCase(),
    classTeacherId: input.classTeacher?.id || "",
    classTeacherName: input.classTeacher?.fullName || "",
    capacity: Math.max(1, Math.min(500, Math.round(input.capacity))),
    subjectIds: input.subjects.map((s) => s.id),
    subjectNames: input.subjects.map((s) => s.name),
    updatedAt: serverTimestamp(),
  };
  if (!editing) {
    await setDoc(ref, {
      ...payload,
      schoolId: school.id,
      schoolOwnerId: school.ownerId,
      accessibleUids: staffAccessibleUids(school, user.uid),
      academicYearId: input.academicYearId,
      academicYearName: input.academicYearName,
      status: "ACTIVE",
      archived: false,
      createdAt: serverTimestamp(),
    });
  } else {
    await updateDoc(ref, payload);
  }
}

export async function archiveSchoolClass(db: Firestore, school: School, schoolClass: SchoolClass) {
  await updateDoc(doc(db, "schools", school.id, "classes", schoolClass.id), {
    archived: true,
    status: "ARCHIVED",
    updatedAt: serverTimestamp(),
  });
}

export async function saveClassSection(
  db: Firestore,
  user: User,
  school: School,
  existingSections: ClassSection[],
  editing: ClassSection | null,
  schoolClass: SchoolClass,
  input: { sectionName: string; classTeacher: Teacher | null; capacity: number }
) {
  const cleanName = input.sectionName.trim().toUpperCase();
  if (!Phase3Validator.isSectionNameUnique(schoolClass.id, schoolClass.academicYearId, cleanName, existingSections, editing?.id)) {
    throw new Error(`Section '${cleanName}' already exists in ${schoolClass.name} (${schoolClass.academicYearName}).`);
  }
  const docId = editing?.id || Phase3Validator.deterministicSectionId(schoolClass.id, cleanName);
  const ref = doc(db, "schools", school.id, "sections", docId);
  if (!editing) {
    await setDoc(ref, {
      schoolId: school.id,
      schoolOwnerId: school.ownerId,
      accessibleUids: staffAccessibleUids(school, user.uid),
      classId: schoolClass.id,
      className: schoolClass.name,
      academicYearId: schoolClass.academicYearId,
      academicYearName: schoolClass.academicYearName,
      name: cleanName,
      normalizedName: Phase3Validator.normalizeKey(cleanName),
      classTeacherId: input.classTeacher?.id || "",
      classTeacherName: input.classTeacher?.fullName || "",
      capacity: Math.max(1, Math.min(250, Math.round(input.capacity))),
      status: "ACTIVE",
      archived: false,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
  } else {
    await updateDoc(ref, {
      classTeacherId: input.classTeacher?.id || "",
      classTeacherName: input.classTeacher?.fullName || "",
      capacity: Math.max(1, Math.min(250, Math.round(input.capacity))),
      updatedAt: serverTimestamp(),
    });
  }
}

export async function archiveClassSection(db: Firestore, school: School, section: ClassSection) {
  await updateDoc(doc(db, "schools", school.id, "sections", section.id), {
    archived: true,
    status: "ARCHIVED",
    updatedAt: serverTimestamp(),
  });
}

export async function createOrLinkParentToStudent(
  db: Firestore,
  user: User,
  school: School,
  student: Student,
  existingLinks: ParentStudentLink[],
  input: {
    parentFullName: string;
    parentPhone: string;
    parentEmail: string;
    parentUid?: string;
    relationship: string;
    isPrimaryGuardian: boolean;
    verifiedImmediately: boolean;
  }
) {
  const activeCount = Phase3Validator.countVerifiedParentsForStudent(student.id, existingLinks);
  const cleanParentUid = input.parentUid?.trim() || "";
  const parentKey = cleanParentUid || `par_${Phase3Validator.normalizeKey(input.parentPhone)}`;
  const linkId = Phase3Validator.deterministicParentLinkId(parentKey, student.id);
  const alreadyExists = existingLinks.some((l) => l.id === linkId && l.status !== "REVOKED");
  if (!alreadyExists && activeCount >= 2) {
    throw new Error("This student already has two active guardians linked.");
  }
  const accessible = Array.from(new Set([...staffAccessibleUids(school, user.uid), ...(cleanParentUid ? [cleanParentUid] : [])])).slice(0, 50);
  const batch = writeBatch(db);
  batch.set(doc(db, "schools", school.id, "parents", parentKey), {
    schoolId: school.id,
    schoolOwnerId: school.ownerId,
    accessibleUids: accessible,
    ...(cleanParentUid ? { parentUid: cleanParentUid } : {}),
    fullName: input.parentFullName.trim(),
    phone: input.parentPhone.trim(),
    email: input.parentEmail.trim(),
    address: student.guardianAddress || student.address,
    status: "ACTIVE",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  const status: ParentLinkStatus = input.verifiedImmediately ? "VERIFIED" : "PENDING";
  batch.set(doc(db, "schools", school.id, "parent_students", linkId), {
    schoolId: school.id,
    schoolOwnerId: school.ownerId,
    parentId: parentKey,
    ...(cleanParentUid ? { parentUid: cleanParentUid } : {}),
    parentName: input.parentFullName.trim(),
    parentPhone: input.parentPhone.trim(),
    parentEmail: input.parentEmail.trim(),
    studentId: student.id,
    studentName: student.fullName,
    admissionNo: student.admissionNo,
    className: student.className,
    section: student.section,
    relationship: input.relationship.trim() || "Parent",
    isPrimaryGuardian: input.isPrimaryGuardian,
    inviteCode: `PAR-${Math.floor(10000 + Math.random() * 90000)}`,
    status,
    verifiedByName: user.displayName || "School Admin",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  if (cleanParentUid && status === "VERIFIED") {
    const nextParentUids = Array.from(new Set([...(student.parentUids || []), cleanParentUid]));
    batch.update(doc(db, "schools", school.id, "students", student.id), {
      parentUid: student.parentUid || cleanParentUid,
      parentUids: nextParentUids,
      updatedAt: serverTimestamp(),
    });
  }
  await batch.commit();
}

export async function updateParentLinkStatus(
  db: Firestore,
  user: User,
  school: School,
  link: ParentStudentLink,
  student: Student | undefined,
  newStatus: ParentLinkStatus
) {
  const batch = writeBatch(db);
  batch.update(doc(db, "schools", school.id, "parent_students", link.id), {
    status: newStatus,
    verifiedByName: user.displayName || "School Admin",
    updatedAt: serverTimestamp(),
  });
  if (student && link.parentUid) {
    const nextUids =
      newStatus === "VERIFIED"
        ? Array.from(new Set([...(student.parentUids || []), link.parentUid]))
        : (student.parentUids || []).filter((id) => id !== link.parentUid);
    batch.update(doc(db, "schools", school.id, "students", student.id), {
      parentUids: nextUids,
      parentUid: nextUids[0] || "",
      updatedAt: serverTimestamp(),
    });
  }
  await batch.commit();
}

export async function uploadPersonDocument(
  db: Firestore,
  user: User,
  school: School,
  input: {
    isStudentDocument: boolean;
    ownerEntityId: string;
    ownerName: string;
    category: string;
    fileName: string;
    restrictedAccess: boolean;
    extraAccessibleUids?: string[];
  }
) {
  const colName = input.isStudentDocument ? "student_documents" : "employee_documents";
  const accessible = input.restrictedAccess
    ? Array.from(new Set([school.ownerId, user.uid]))
    : Array.from(new Set([...staffAccessibleUids(school, user.uid), ...(input.extraAccessibleUids || [])])).slice(0, 50);
  await setDoc(doc(collection(db, "schools", school.id, colName)), {
    schoolId: school.id,
    schoolOwnerId: school.ownerId,
    accessibleUids: accessible,
    personType: input.isStudentDocument ? "STUDENT" : "EMPLOYEE",
    ownerEntityId: input.ownerEntityId,
    ownerName: input.ownerName,
    category: input.category.trim() || "General",
    fileName: input.fileName.trim().slice(0, 120),
    restrictedAccess: input.restrictedAccess,
    uploadedByUid: user.uid,
    uploadedByName: user.displayName || "School Admin",
    status: "ACTIVE",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
}

export async function seedSampleCampusData(db: Firestore, user: User, school: School) {
  const accessible = staffAccessibleUids(school, user.uid);
  const ayId = "ay_2026_27";
  const ayName = school.academicYear || "2026-27";
  const today = todayKey();
  const batch = writeBatch(db);

  batch.set(doc(db, "schools", school.id, "academic_years", ayId), {
    schoolId: school.id,
    schoolOwnerId: school.ownerId,
    accessibleUids: accessible,
    name: ayName,
    startDate: "2026-04-01",
    endDate: "2027-03-31",
    isCurrent: true,
    status: "ACTIVE",
    archived: false,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });

  [
    ["sub_math", "Mathematics", "MATH", "Science & Math"],
    ["sub_sci", "Science", "SCI", "Science & Math"],
    ["sub_eng", "English", "ENG", "Languages"],
  ].forEach(([id, name, code, dept]) => {
    batch.set(doc(db, "schools", school.id, "subjects", id), {
      schoolId: school.id,
      schoolOwnerId: school.ownerId,
      accessibleUids: accessible,
      name,
      code,
      department: dept,
      description: "Core CBSE/State curriculum subject",
      status: "ACTIVE",
      archived: false,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
  });

  [
    ["cls_8", "Class 8", "C8", "sample_tch_1", "Kavita Joshi"],
    ["cls_9", "Class 9", "C9", "sample_tch_2", "Raghavendra Nair"],
    ["cls_10", "Class 10", "C10", "sample_tch_2", "Raghavendra Nair"],
  ].forEach(([id, name, code, ctId, ctName]) => {
    batch.set(doc(db, "schools", school.id, "classes", id), {
      schoolId: school.id,
      schoolOwnerId: school.ownerId,
      accessibleUids: accessible,
      academicYearId: ayId,
      academicYearName: ayName,
      name,
      code,
      classTeacherId: ctId,
      classTeacherName: ctName,
      capacity: 45,
      subjectIds: ["sub_math", "sub_sci", "sub_eng"],
      subjectNames: ["Mathematics", "Science", "English"],
      status: "ACTIVE",
      archived: false,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
  });

  [
    ["cls_8_a", "cls_8", "Class 8", "A", "a", "sample_tch_1", "Kavita Joshi"],
    ["cls_9_b", "cls_9", "Class 9", "B", "b", "sample_tch_2", "Raghavendra Nair"],
    ["cls_10_a", "cls_10", "Class 10", "A", "a", "sample_tch_2", "Raghavendra Nair"],
  ].forEach(([id, cid, cname, name, norm, ctId, ctName]) => {
    batch.set(doc(db, "schools", school.id, "sections", id), {
      schoolId: school.id,
      schoolOwnerId: school.ownerId,
      accessibleUids: accessible,
      classId: cid,
      className: cname,
      academicYearId: ayId,
      academicYearName: ayName,
      name,
      normalizedName: norm,
      classTeacherId: ctId,
      classTeacherName: ctName,
      capacity: 40,
      status: "ACTIVE",
      archived: false,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
  });

  const sampleStudents = [
    ["sample_stu_1", "ADM-2401", "Aarav Deshmukh", "Class 8", "A", 1, "Sunil Deshmukh", "9823011223", "cls_8", "cls_8_a", "Male"],
    ["sample_stu_2", "ADM-2402", "Ananya Sharma", "Class 8", "A", 2, "Priya Sharma", "9823044556", "cls_8", "cls_8_a", "Female"],
    ["sample_stu_3", "ADM-2403", "Kabir Verma", "Class 9", "B", 5, "Rajesh Verma", "9823077889", "cls_9", "cls_9_b", "Male"],
    ["sample_stu_4", "ADM-2404", "Diya Kulkarni", "Class 10", "A", 3, "Meera Kulkarni", "9823099001", "cls_10", "cls_10_a", "Female"],
  ] as const;

  sampleStudents.forEach(([sid, adm, name, cls, sec, roll, pname, phone, cid, secId, gender]) => {
    batch.set(doc(db, "schools", school.id, "students", sid), {
      schoolId: school.id,
      schoolOwnerId: school.ownerId,
      accessibleUids: accessible,
      admissionNo: adm,
      fullName: name,
      className: cls,
      section: sec,
      rollNumber: roll,
      parentName: pname,
      fatherName: pname,
      parentPhone: phone,
      parentUids: [],
      academicYearId: ayId,
      academicYear: ayName,
      classId: cid,
      sectionId: secId,
      gender,
      nationality: "Indian",
      admissionDate: today,
      archived: false,
      status: "ACTIVE",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
    batch.set(doc(db, "schools", school.id, "student_enrollments", `${sid}_${ayId}`), {
      schoolId: school.id,
      schoolOwnerId: school.ownerId,
      accessibleUids: accessible,
      studentId: sid,
      studentName: name,
      admissionNo: adm,
      academicYearId: ayId,
      academicYearName: ayName,
      classId: cid,
      className: cls,
      sectionId: secId,
      sectionName: sec,
      rollNumber: roll,
      status: "ENROLLED",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
  });

  batch.set(doc(db, "schools", school.id, "teachers", "sample_tch_1"), {
    schoolId: school.id,
    schoolOwnerId: school.ownerId,
    accessibleUids: accessible,
    employeeCode: "TCH-101",
    fullName: "Kavita Joshi",
    subject: "Mathematics",
    assignedSubjects: "Mathematics",
    assignedClasses: "Class 8-A, Class 9-B",
    department: "Science & Math",
    designation: "Senior PGT",
    qualification: "M.Sc., B.Ed.",
    experienceYears: 8,
    joiningDate: "2020-06-15",
    phone: "9811223344",
    email: "kavita@school.edu.in",
    monthlySalaryInr: 42000,
    archived: false,
    status: "ACTIVE",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  batch.set(doc(db, "schools", school.id, "teachers", "sample_tch_2"), {
    schoolId: school.id,
    schoolOwnerId: school.ownerId,
    accessibleUids: accessible,
    employeeCode: "TCH-102",
    fullName: "Raghavendra Nair",
    subject: "Science",
    assignedSubjects: "Science",
    assignedClasses: "Class 9-B, Class 10-A",
    department: "Science & Math",
    designation: "HOD Science",
    qualification: "M.Sc. Physics, B.Ed.",
    experienceYears: 11,
    joiningDate: "2018-04-10",
    phone: "9811556677",
    email: "raghav@school.edu.in",
    monthlySalaryInr: 45000,
    archived: false,
    status: "ACTIVE",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });

  batch.set(doc(db, "schools", school.id, "staff", "sample_stf_1"), {
    schoolId: school.id,
    schoolOwnerId: school.ownerId,
    accessibleUids: accessible,
    employeeCode: "STF-201",
    fullName: "Suresh Kulkarni",
    category: "ACCOUNTANT",
    department: "Finance & Accounts",
    designation: "Senior Accountant",
    phone: "9822001144",
    email: "accounts@school.edu.in",
    joiningDate: "2021-07-01",
    monthlySalaryInr: 34000,
    archived: false,
    status: "ACTIVE",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  batch.set(doc(db, "schools", school.id, "staff", "sample_stf_2"), {
    schoolId: school.id,
    schoolOwnerId: school.ownerId,
    accessibleUids: accessible,
    employeeCode: "STF-202",
    fullName: "Meenakshi Iyer",
    category: "LIBRARIAN",
    department: "Library",
    designation: "Chief Librarian",
    phone: "9822005588",
    email: "library@school.edu.in",
    joiningDate: "2022-04-12",
    monthlySalaryInr: 28000,
    archived: false,
    status: "ACTIVE",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });

  batch.set(doc(db, "schools", school.id, "fees", "sample_fee_1"), {
    schoolId: school.id,
    schoolOwnerId: school.ownerId,
    accessibleUids: accessible,
    studentId: "sample_stu_1",
    studentName: "Aarav Deshmukh",
    className: "Class 8-A",
    title: "Term 2 Tuition Fee",
    amountInr: 14500,
    discountInr: 1000,
    lateFeeInr: 0,
    dueDate: "2026-12-05",
    status: "PENDING",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  batch.set(doc(db, "schools", school.id, "fees", "sample_fee_2"), {
    schoolId: school.id,
    schoolOwnerId: school.ownerId,
    accessibleUids: accessible,
    studentId: "sample_stu_2",
    studentName: "Ananya Sharma",
    className: "Class 8-A",
    title: "Term 2 Tuition & Lab Fee",
    amountInr: 15500,
    discountInr: 0,
    lateFeeInr: 0,
    dueDate: "2026-11-15",
    status: "PAID",
    receiptNumber: "RCP-261115-4821",
    paymentMethod: "Cash",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });

  await batch.commit();
}

// ==================== PHASE 4A ACADEMIC OPERATIONS ====================

export async function saveBatchStudentAttendance(
  db: Firestore,
  user: User,
  school: School,
  entries: Array<{ student: Student; status: AttendanceStatus; remarks?: string | null }>,
  input: {
    dateKey: string;
    session: AttendanceSession;
    academicYearId: string;
    academicYearName: string;
    markedByRole: UserRole;
  },
  existingRecords: AttendanceRecord[]
): Promise<number> {
  if (entries.length === 0) throw new Error("Select at least one student to mark attendance.");
  const col = collection(db, "schools", school.id, "attendance");
  const markerName = (user.displayName || user.email || "Staff").trim().slice(0, 80);
  const accessible = staffAccessibleUids(school, user.uid);
  const existingMap = new Map(existingRecords.map((r) => [r.id, r]));

  for (let i = 0; i < entries.length; i += 250) {
    const chunk = entries.slice(i, i + 250);
    const batch = writeBatch(db);
    chunk.forEach(({ student, status, remarks }) => {
      const detId = Phase4Validator.deterministicStudentAttendanceId(
        student.id,
        input.academicYearId || student.academicYearId || "default",
        input.dateKey,
        input.session
      );
      const legacyId = `${student.id}_${input.dateKey.replace(/[^a-zA-Z0-9_-]/g, "_")}`;
      const existing =
        existingMap.get(detId) || (input.session === "DAILY" ? existingMap.get(legacyId) : undefined);
      const ref = existing ? doc(col, existing.id) : doc(col, detId);
      const cleanRemarks = remarks?.trim() || null;

      if (existing) {
        const updates: UpdateData<DocumentData> = {
          status,
          session: input.session,
          markedByUid: user.uid,
          markedByName: markerName,
          markedByRole: input.markedByRole,
          updatedAt: serverTimestamp(),
        };
        if (student.studentUid) updates.studentUid = student.studentUid;
        if (cleanRemarks) updates.remarks = cleanRemarks;
        batch.update(ref, updates);
      } else {
        const parentUids = Array.from(
          new Set([...(student.parentUids || []), ...(student.parentUid ? [student.parentUid] : [])])
        );
        const payload: Record<string, unknown> = {
          schoolId: school.id,
          schoolOwnerId: school.ownerId,
          accessibleUids: accessible,
          parentUids,
          studentId: student.id,
          studentName: student.fullName,
          className: student.className,
          section: student.section,
          classId: student.classId || "",
          sectionId: student.sectionId || "",
          academicYearId: input.academicYearId || student.academicYearId || "default",
          academicYear: input.academicYearName || student.academicYear || school.academicYear,
          dateKey: input.dateKey,
          session: input.session,
          status,
          markedByUid: user.uid,
          markedByName: markerName,
          markedByRole: input.markedByRole,
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp(),
        };
        if (student.studentUid) payload.studentUid = student.studentUid;
        if (student.parentUid) payload.parentUid = student.parentUid;
        else if (parentUids[0]) payload.parentUid = parentUids[0];
        if (cleanRemarks) payload.remarks = cleanRemarks;
        batch.set(ref, payload);
      }
    });
    await batch.commit();
  }

  for (const { student, status } of entries) {
    if (status === "ABSENT" || status === "LATE") {
      const targets = Array.from(
        new Set([...(student.parentUids || []), ...(student.parentUid ? [student.parentUid] : []), ...(student.studentUid ? [student.studentUid] : [])])
      ).filter(Boolean);
      await upsertTargetedNotification(db, user, school, {
        dedupKey: `att_${student.id}_${input.dateKey}_${input.session}`,
        title: status === "ABSENT" ? `Absence Alert: ${student.fullName}` : `Late Arrival: ${student.fullName}`,
        message: `${student.fullName} (${student.className}-${student.section}) was marked ${status} on ${input.dateKey} (${input.session}).`,
        category: "ATTENDANCE",
        targetRole: "PARENT",
        targetUids: targets,
        studentId: student.id,
        deepLinkSection: "ATTENDANCE",
      });
    }
  }

  await logAudit(db, user, {
    schoolId: school.id,
    schoolName: school.schoolName,
    schoolOwnerId: school.ownerId,
    action: "STUDENT_ATTENDANCE_BATCH",
    details: `Marked ${entries.length} student(s) on ${input.dateKey} (${input.session})`,
  });
  return entries.length;
}

export async function markOrCorrectTeacherAttendance(
  db: Firestore,
  user: User,
  school: School,
  teacher: Teacher,
  input: {
    dateKey: string;
    status: AttendanceStatus;
    checkInTime?: string | null;
    remarks?: string | null;
    academicYearId: string;
    academicYearName: string;
  },
  existingRecord?: TeacherAttendanceRecord | null
) {
  const actorName = (user.displayName || user.email || "School Admin").trim().slice(0, 80);
  const col = collection(db, "schools", school.id, "teacher_attendance");
  const detId = Phase4Validator.deterministicTeacherAttendanceId(
    teacher.id,
    input.academicYearId || "default",
    input.dateKey
  );
  const ref = existingRecord ? doc(col, existingRecord.id) : doc(col, detId);
  const exists = Boolean(existingRecord) || (await getDoc(ref)).exists();

  if (exists) {
    const updates: UpdateData<DocumentData> = {
      status: input.status,
      correctedByUid: user.uid,
      correctedByName: actorName,
      updatedAt: serverTimestamp(),
    };
    if (input.checkInTime?.trim()) updates.checkInTime = input.checkInTime.trim();
    if (input.remarks?.trim()) updates.remarks = input.remarks.trim();
    await updateDoc(ref, updates);
  } else {
    const payload: Record<string, unknown> = {
      schoolId: school.id,
      schoolOwnerId: school.ownerId,
      teacherId: teacher.id,
      teacherName: teacher.fullName,
      employeeCode: teacher.employeeCode,
      department: teacher.department,
      academicYearId: input.academicYearId || "default",
      academicYear: input.academicYearName || school.academicYear,
      dateKey: input.dateKey,
      status: input.status,
      markedByUid: user.uid,
      markedByName: actorName,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    };
    if (teacher.teacherUid) payload.teacherUid = teacher.teacherUid;
    if (input.checkInTime?.trim()) payload.checkInTime = input.checkInTime.trim();
    if (input.remarks?.trim()) payload.remarks = input.remarks.trim();
    await setDoc(ref, payload);
  }

  await logAudit(db, user, {
    schoolId: school.id,
    schoolName: school.schoolName,
    schoolOwnerId: school.ownerId,
    action: exists ? "TEACHER_ATTENDANCE_CORRECTED" : "TEACHER_ATTENDANCE_MARKED",
    details: `${teacher.fullName}: ${input.status} (${input.dateKey})`,
  });
}

export async function saveFeeStructure(
  db: Firestore,
  user: User,
  school: School,
  editing: FeeStructure | null,
  input: {
    name: string;
    category: FeeCategory;
    customCategoryName?: string | null;
    amountInr: number;
    frequency: FeeFrequency;
    applicableClassId: string;
    applicableClassName: string;
    academicYearId: string;
    academicYearName: string;
    dueDate?: string | null;
    description?: string | null;
    active: boolean;
  }
) {
  if (!input.name.trim()) throw new Error("Fee structure name is required.");
  if (!Number.isFinite(input.amountInr) || input.amountInr <= 0) {
    throw new Error("Fee amount must be greater than ₹0.");
  }
  const col = collection(db, "schools", school.id, "fee_structures");
  const ref = editing ? doc(col, editing.id) : doc(col);
  const payload: UpdateData<DocumentData> = {
    schoolId: school.id,
    schoolOwnerId: school.ownerId,
    academicYearId: input.academicYearId || "default",
    academicYear: input.academicYearName || school.academicYear,
    name: input.name.trim(),
    category: input.category,
    amountInr: Math.round(input.amountInr),
    frequency: input.frequency,
    applicableClassId: input.applicableClassId || "ALL",
    applicableClassName: input.applicableClassName || "All Classes",
    active: input.active,
    createdByUid: user.uid,
    createdByName: (user.displayName || user.email || "Accounts").slice(0, 80),
    updatedAt: serverTimestamp(),
  };
  if (input.category === "OTHER" && input.customCategoryName?.trim()) {
    payload.customCategoryName = input.customCategoryName.trim();
  }
  if (input.dueDate?.trim()) payload.dueDate = input.dueDate.trim();
  if (input.description?.trim()) payload.description = input.description.trim();

  if (editing) {
    await updateDoc(ref, payload);
  } else {
    await setDoc(ref, { ...payload, createdAt: serverTimestamp() });
  }
  await logAudit(db, user, {
    schoolId: school.id,
    schoolName: school.schoolName,
    schoolOwnerId: school.ownerId,
    action: editing ? "FEE_STRUCTURE_UPDATED" : "FEE_STRUCTURE_CREATED",
    details: `${input.name.trim()} (₹${Math.round(input.amountInr)})`,
  });
}

export async function assignFeesToStudents(
  db: Firestore,
  user: User,
  school: School,
  targetStudents: Student[],
  input: {
    title: string;
    category: FeeCategory;
    customCategory?: string | null;
    amountInr: number;
    discountInr: number;
    lateFeeInr: number;
    dueDate: string;
    academicYearId: string;
    academicYearName: string;
    feeStructureId?: string | null;
  },
  existingFees: FeeRecord[]
): Promise<{ createdCount: number; skippedDuplicateCount: number }> {
  if (targetStudents.length === 0) throw new Error("Select at least one active student.");
  if (!Number.isFinite(input.amountInr) || input.amountInr <= 0) {
    throw new Error("Fee amount must be greater than ₹0.");
  }
  if (input.discountInr > input.amountInr) {
    throw new Error("Discount cannot exceed base fee amount.");
  }

  const existingIds = new Set(existingFees.map((f) => f.id));
  const accessible = staffAccessibleUids(school, user.uid);
  const col = collection(db, "schools", school.id, "fees");
  let createdCount = 0;
  let skippedDuplicateCount = 0;

  const toCreate: Array<{ ref: ReturnType<typeof doc>; payload: Record<string, unknown> }> = [];
  for (const stu of targetStudents) {
    const resolvedAyId = input.academicYearId || stu.academicYearId || "default";
    const docRef = input.feeStructureId
      ? doc(col, Phase4Validator.deterministicFeeInvoiceId(stu.id, input.feeStructureId, resolvedAyId))
      : doc(col);
    if (input.feeStructureId && existingIds.has(docRef.id)) {
      skippedDuplicateCount++;
      continue;
    }
    const duplicateTitle =
      !input.feeStructureId &&
      existingFees.some(
        (f) =>
          f.studentId === stu.id &&
          f.title.trim().toLowerCase() === input.title.trim().toLowerCase() &&
          f.dueDate === input.dueDate
      );
    if (duplicateTitle) {
      skippedDuplicateCount++;
      continue;
    }
    const parentUids = Array.from(
      new Set([...(stu.parentUids || []), ...(stu.parentUid ? [stu.parentUid] : [])])
    );
    const payload: Record<string, unknown> = {
      schoolId: school.id,
      schoolOwnerId: school.ownerId,
      accessibleUids: accessible,
      parentUids,
      studentId: stu.id,
      studentName: stu.fullName,
      className: stu.className,
      section: stu.section,
      classId: stu.classId || "",
      sectionId: stu.sectionId || "",
      academicYearId: resolvedAyId,
      academicYear: input.academicYearName || stu.academicYear || school.academicYear,
      category: input.category,
      title: input.title.trim(),
      amountInr: Math.round(input.amountInr),
      discountInr: Math.max(0, Math.round(input.discountInr)),
      lateFeeInr: Math.max(0, Math.round(input.lateFeeInr)),
      paidAmountInr: 0,
      dueDate: input.dueDate.trim(),
      status: "PENDING",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    };
    if (input.feeStructureId) payload.feeStructureId = input.feeStructureId;
    if (input.customCategory?.trim()) payload.customCategory = input.customCategory.trim();
    if (stu.studentUid) payload.studentUid = stu.studentUid;
    if (stu.parentUid) payload.parentUid = stu.parentUid;
    else if (parentUids[0]) payload.parentUid = parentUids[0];

    toCreate.push({ ref: docRef, payload });
    createdCount++;
  }

  for (let i = 0; i < toCreate.length; i += 250) {
    const batch = writeBatch(db);
    toCreate.slice(i, i + 250).forEach((item) => batch.set(item.ref, item.payload));
    await batch.commit();
  }

  if (createdCount > 0) {
    const netAssigned = Math.max(0, Math.round(input.amountInr) - Math.max(0, Math.round(input.discountInr)) + Math.max(0, Math.round(input.lateFeeInr)));
    for (const item of toCreate.slice(0, 25)) {
      const stu = targetStudents.find((s) => s.id === item.payload.studentId);
      if (!stu) continue;
      const targets = Array.from(
        new Set([...(stu.parentUids || []), ...(stu.parentUid ? [stu.parentUid] : []), ...(stu.studentUid ? [stu.studentUid] : [])])
      ).filter(Boolean);
      await upsertTargetedNotification(db, user, school, {
        dedupKey: `fee_due_${item.ref.id}`,
        title: `Fee Due: ${input.title.trim()}`,
        message: `₹${netAssigned.toLocaleString("en-IN")} due on ${input.dueDate.trim()} for ${stu.fullName}.`,
        category: "FEE_ALERT",
        targetRole: "PARENT",
        targetUids: targets,
        studentId: stu.id,
        deepLinkSection: "FEES",
      });
    }
    await logAudit(db, user, {
      schoolId: school.id,
      schoolName: school.schoolName,
      schoolOwnerId: school.ownerId,
      action: "FEES_ASSIGNED",
      details: `Assigned '${input.title.trim()}' to ${createdCount} student(s) (skipped ${skippedDuplicateCount})`,
    });
  }
  return { createdCount, skippedDuplicateCount };
}

export async function recordFeePaymentAndIssueReceipt(
  db: Firestore,
  user: User,
  school: School,
  fee: FeeRecord,
  student: Student | undefined,
  input: {
    amountPaidInr: number;
    paymentDate: string;
    paymentMethod: PaymentMethodType;
    customMethodName?: string | null;
    referenceNumber?: string | null;
    remarks?: string | null;
    clientRequestId?: string | null;
  }
): Promise<FeePaymentRecord> {
  const feeRef = doc(db, "schools", school.id, "fees", fee.id);
  const paymentCol = collection(db, "schools", school.id, "fee_payments");
  const cleanClientReqId = input.clientRequestId?.trim().replace(/[^a-zA-Z0-9_-]/g, "_").slice(0, 120) || "";
  const paymentRef = cleanClientReqId ? doc(paymentCol, cleanClientReqId) : doc(paymentCol);
  const recorderName = (user.displayName || user.email || "Accounts").trim().slice(0, 80);

  const txResult = await runTransaction(db, async (tx) => {
    if (cleanClientReqId) {
      const existingPaymentSnap = await tx.get(paymentRef);
      if (existingPaymentSnap.exists()) {
        return {
          idempotentHit: true,
          record: {
            id: existingPaymentSnap.id,
            ...(existingPaymentSnap.data() as Omit<FeePaymentRecord, "id">),
          },
        };
      }
    }

    const latestSnap = await tx.get(feeRef);
    const liveFee: FeeRecord = latestSnap.exists()
      ? { ...fee, ...(latestSnap.data() as Partial<FeeRecord>), id: latestSnap.id }
      : fee;

    if (liveFee.status === "PAID") {
      throw new Error("This invoice is already fully paid.");
    }

    const totalNet = netPayableInr(liveFee);
    const alreadyPaid = effectivePaidAmountInr(liveFee);
    const remaining = Math.max(0, totalNet - alreadyPaid);

    const errMsg = Phase4Validator.validatePaymentAmount(input.amountPaidInr, remaining);
    if (errMsg) throw new Error(errMsg);

    const amountInt = Math.round(input.amountPaidInr);
    const newPaid = alreadyPaid + amountInt;
    const newRemaining = Math.max(0, totalNet - newPaid);
    const newStatus = newRemaining === 0 ? "PAID" : "PARTIAL";
    const receiptNumber = Phase4Validator.generateReceiptNumber(input.paymentDate);

    const parentUids = Array.from(
      new Set([
        ...(liveFee.parentUids || fee.parentUids || []),
        ...(student?.parentUids || []),
        ...(liveFee.parentUid ? [liveFee.parentUid] : fee.parentUid ? [fee.parentUid] : []),
        ...(student?.parentUid ? [student.parentUid] : []),
      ])
    );
    const resolvedStudentUid = liveFee.studentUid || fee.studentUid || student?.studentUid || null;
    const resolvedParentUid = liveFee.parentUid || fee.parentUid || student?.parentUid || parentUids[0] || null;

    const paymentPayload: Record<string, unknown> = {
      schoolId: school.id,
      schoolOwnerId: school.ownerId,
      accessibleUids: staffAccessibleUids(school, user.uid),
      parentUids,
      feeId: liveFee.id,
      feeTitle: liveFee.title,
      category: liveFee.category || "TUITION",
      studentId: liveFee.studentId,
      studentName: liveFee.studentName,
      admissionNo: student?.admissionNo || "",
      className: liveFee.className,
      section: liveFee.section || student?.section || "",
      academicYearId: liveFee.academicYearId || student?.academicYearId || "default",
      academicYear: liveFee.academicYear || student?.academicYear || school.academicYear,
      receiptNumber,
      totalInvoiceAmountInr: totalNet,
      amountPaidInr: amountInt,
      remainingBalanceInr: newRemaining,
      paymentDate: input.paymentDate,
      paymentMethod: input.paymentMethod,
      recordedByUid: user.uid,
      recordedByName: recorderName,
      schoolName: school.schoolName,
      createdAt: serverTimestamp(),
    };
    if (cleanClientReqId) paymentPayload.clientRequestId = cleanClientReqId;
    if (resolvedStudentUid) paymentPayload.studentUid = resolvedStudentUid;
    if (resolvedParentUid) paymentPayload.parentUid = resolvedParentUid;
    if (input.paymentMethod === "OTHER" && input.customMethodName?.trim()) {
      paymentPayload.customMethodName = input.customMethodName.trim();
    }
    if (input.referenceNumber?.trim()) paymentPayload.referenceNumber = input.referenceNumber.trim();
    if (input.remarks?.trim()) paymentPayload.remarks = input.remarks.trim();

    const feeUpdates: UpdateData<DocumentData> = {
      paidAmountInr: newPaid,
      status: newStatus,
      lastPaymentDate: input.paymentDate,
      receiptNumber,
      paymentMethod:
        input.paymentMethod === "OTHER" && input.customMethodName?.trim()
          ? input.customMethodName.trim()
          : input.paymentMethod,
      updatedAt: serverTimestamp(),
    };
    if (resolvedStudentUid && !liveFee.studentUid) feeUpdates.studentUid = resolvedStudentUid;
    if (input.referenceNumber?.trim()) feeUpdates.paymentReference = input.referenceNumber.trim();

    tx.update(feeRef, feeUpdates);
    tx.set(paymentRef, paymentPayload);

    return {
      idempotentHit: false,
      record: {
        id: paymentRef.id,
        schoolId: school.id,
        schoolOwnerId: school.ownerId,
        feeId: liveFee.id,
        feeTitle: liveFee.title,
        category: liveFee.category || "TUITION",
        studentId: liveFee.studentId,
        studentName: liveFee.studentName,
        admissionNo: student?.admissionNo || "",
        className: liveFee.className,
        section: liveFee.section || student?.section || "",
        academicYearId: liveFee.academicYearId || student?.academicYearId || "default",
        academicYear: liveFee.academicYear || student?.academicYear || school.academicYear,
        receiptNumber,
        totalInvoiceAmountInr: totalNet,
        amountPaidInr: amountInt,
        remainingBalanceInr: newRemaining,
        paymentDate: input.paymentDate,
        paymentMethod: input.paymentMethod,
        customMethodName: input.customMethodName?.trim() || null,
        referenceNumber: input.referenceNumber?.trim() || null,
        remarks: input.remarks?.trim() || null,
        recordedByUid: user.uid,
        recordedByName: recorderName,
        schoolName: school.schoolName,
        clientRequestId: cleanClientReqId || null,
        studentUid: resolvedStudentUid,
        parentUid: resolvedParentUid,
        parentUids,
      } satisfies FeePaymentRecord,
    };
  });

  if (!txResult.idempotentHit) {
    const rec = txResult.record;
    const targets = Array.from(
      new Set([...(rec.parentUids || []), ...(rec.parentUid ? [rec.parentUid] : []), ...(rec.studentUid ? [rec.studentUid] : [])])
    ).filter(Boolean);
    await upsertTargetedNotification(db, user, school, {
      dedupKey: `fee_rcp_${rec.receiptNumber}`,
      title: `Fee Receipt Issued: ${rec.receiptNumber}`,
      message: `Paid ₹${rec.amountPaidInr.toLocaleString("en-IN")} for ${rec.studentName} (${rec.feeTitle}). Balance: ₹${rec.remainingBalanceInr.toLocaleString("en-IN")}.`,
      category: "FEE_ALERT",
      targetRole: "PARENT",
      targetUids: targets,
      studentId: rec.studentId,
      deepLinkSection: "FEES",
    });

    await logAudit(db, user, {
      schoolId: school.id,
      schoolName: school.schoolName,
      schoolOwnerId: school.ownerId,
      action: "FEE_PAYMENT_RECORDED",
      details: `Receipt ${rec.receiptNumber}: ₹${rec.amountPaidInr} for ${rec.studentName} (Bal ₹${rec.remainingBalanceInr})`,
    });
  }

  return txResult.record;
}

