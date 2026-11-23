export type UserRole =
  | "SUPER_ADMIN"
  | "SCHOOL_OWNER"
  | "SCHOOL_ADMIN"
  | "PRINCIPAL"
  | "TEACHER"
  | "ACCOUNTANT"
  | "PARENT"
  | "STUDENT";

export type BillingCycle = "MONTHLY" | "ANNUAL";
export type VerificationStatus =
  | "PENDING"
  | "UNDER_REVIEW"
  | "MORE_INFO_REQUIRED"
  | "APPROVED"
  | "REJECTED"
  | "SUSPENDED";
export type SubscriptionStatus = "TRIAL" | "ACTIVE" | "EXPIRED";
export type MembershipStatus = "PENDING" | "ACTIVE" | "SUSPENDED";
export type AttendanceStatus = "PRESENT" | "ABSENT" | "LATE";
export type FeeStatus = "PENDING" | "AWAITING_VERIFICATION" | "PAID";
export type NotificationCategory = "ANNOUNCEMENT" | "FEE_ALERT" | "ATTENDANCE" | "VERIFICATION";
export type TicketStatus = "OPEN" | "IN_PROGRESS" | "WAITING_FOR_RESPONSE" | "RESOLVED" | "CLOSED";
export type StaffCategory =
  | "ACCOUNTANT"
  | "RECEPTIONIST"
  | "LIBRARIAN"
  | "TRANSPORT_STAFF"
  | "OFFICE_STAFF"
  | "SECURITY_STAFF"
  | "OTHER";
export type ParentLinkStatus = "PENDING" | "VERIFIED" | "REVOKED";

export const USER_ROLES: { value: UserRole; labelEn: string; labelHi: string }[] = [
  { value: "SUPER_ADMIN", labelEn: "Super Admin", labelHi: "सुपर एडमिन" },
  { value: "SCHOOL_OWNER", labelEn: "School Owner", labelHi: "स्कूल मालिक" },
  { value: "SCHOOL_ADMIN", labelEn: "School Admin", labelHi: "स्कूल एडमिन" },
  { value: "PRINCIPAL", labelEn: "Principal", labelHi: "प्रधानाचार्य" },
  { value: "TEACHER", labelEn: "Teacher", labelHi: "शिक्षक" },
  { value: "ACCOUNTANT", labelEn: "Accountant", labelHi: "लेखाकार" },
  { value: "PARENT", labelEn: "Parent", labelHi: "अभिभावक" },
  { value: "STUDENT", labelEn: "Student", labelHi: "छात्र" },
];

export const STAFF_CATEGORIES: { value: StaffCategory; labelEn: string; labelHi: string }[] = [
  { value: "ACCOUNTANT", labelEn: "Accountant", labelHi: "लेखाकार" },
  { value: "RECEPTIONIST", labelEn: "Receptionist", labelHi: "रिसेप्शनिस्ट" },
  { value: "LIBRARIAN", labelEn: "Librarian", labelHi: "पुस्तकालयाध्यक्ष" },
  { value: "TRANSPORT_STAFF", labelEn: "Transport Staff", labelHi: "परिवहन कर्मचारी" },
  { value: "OFFICE_STAFF", labelEn: "Office Staff", labelHi: "कार्यालय कर्मचारी" },
  { value: "SECURITY_STAFF", labelEn: "Security Staff", labelHi: "सुरक्षा कर्मचारी" },
  { value: "OTHER", labelEn: "Other Staff", labelHi: "अन्य कर्मचारी" },
];

export interface TimestampLike {
  seconds?: number;
  toDate?: () => Date;
}

export interface UserProfile {
  id: string;
  userId: string;
  displayName: string;
  email: string;
  activeSchoolId?: string | null;
  activeSchoolName?: string | null;
  activeSchoolOwnerId?: string | null;
  activeRole: UserRole;
  language: "en" | "hi";
  darkMode: boolean;
  createdAt?: TimestampLike | null;
  updatedAt?: TimestampLike | null;
}

export interface SubscriptionPlanConfig {
  id: string;
  code: string;
  nameEn: string;
  nameHi: string;
  monthlyPriceInr: number;
  annualPriceInr: number;
  maxStudents: number;
  maxStaff: number;
  featuresSummaryEn: string;
  featuresSummaryHi: string;
  active: boolean;
}

export interface School {
  id: string;
  ownerId: string;
  ownerName: string;
  ownerEmail: string;
  schoolName: string;
  schoolLogoName?: string | null;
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
  joinCode: string;
  subscriptionPlanId: string;
  subscriptionPlan: string;
  billingCycle: BillingCycle;
  monthlyPriceInr: number;
  subscriptionStatus: SubscriptionStatus;
  verificationStatus: VerificationStatus;
  rejectionReason?: string | null;
  reviewNotes?: string | null;
  infoRequestMessage?: string | null;
  academicYear: string;
  workingDays: string;
  timeZone: string;
  notificationsEnabled: boolean;
  memberUids: string[];
  createdAt?: TimestampLike | null;
  updatedAt?: TimestampLike | null;
}

export interface SchoolMembership {
  id: string;
  schoolId: string;
  schoolOwnerId: string;
  memberUid: string;
  displayName: string;
  email: string;
  role: UserRole;
  status: MembershipStatus;
  credentialId?: string | null;
  contactPhone?: string | null;
}

export interface Student {
  id: string;
  schoolId: string;
  schoolOwnerId: string;
  accessibleUids: string[];
  admissionNo: string;
  fullName: string;
  className: string;
  section: string;
  rollNumber: number;
  parentName: string;
  parentPhone: string;
  parentEmail?: string | null;
  parentUid?: string | null;
  parentUids: string[];
  academicYearId: string;
  academicYear: string;
  classId: string;
  sectionId: string;
  photoName?: string | null;
  dateOfBirth: string;
  gender: string;
  bloodGroup?: string | null;
  nationality: string;
  address: string;
  pinCode: string;
  admissionDate: string;
  previousSchool?: string | null;
  previousClass?: string | null;
  fatherName: string;
  motherName: string;
  guardianName?: string | null;
  secondaryPhone?: string | null;
  relationship: string;
  guardianAddress: string;
  emergencyContact: string;
  archived: boolean;
  status: string;
  createdAt?: TimestampLike | null;
}

export interface Teacher {
  id: string;
  schoolId: string;
  schoolOwnerId: string;
  accessibleUids: string[];
  employeeCode: string;
  fullName: string;
  subject: string;
  assignedClasses: string;
  assignedSubjects: string;
  phone: string;
  email: string;
  monthlySalaryInr: number;
  dateOfBirth: string;
  gender: string;
  address: string;
  qualification: string;
  specialization: string;
  experienceYears: number;
  joiningDate: string;
  department: string;
  designation: string;
  teacherUid?: string | null;
  archived: boolean;
  status: string;
  createdAt?: TimestampLike | null;
}

export interface StaffMember {
  id: string;
  schoolId: string;
  schoolOwnerId: string;
  accessibleUids: string[];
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
  staffUid?: string | null;
  status: string;
  archived: boolean;
}

export interface AcademicYear {
  id: string;
  schoolId: string;
  schoolOwnerId: string;
  name: string;
  startDate: string;
  endDate: string;
  isCurrent: boolean;
  status: string;
  archived: boolean;
}

export interface SubjectItem {
  id: string;
  schoolId: string;
  name: string;
  code: string;
  department: string;
  description: string;
  status: string;
  archived: boolean;
}

export interface SchoolClass {
  id: string;
  schoolId: string;
  academicYearId: string;
  academicYearName: string;
  name: string;
  code: string;
  classTeacherId?: string | null;
  classTeacherName: string;
  capacity: number;
  subjectIds: string[];
  subjectNames: string[];
  status: string;
  archived: boolean;
}

export interface ClassSection {
  id: string;
  schoolId: string;
  classId: string;
  className: string;
  academicYearId: string;
  academicYearName: string;
  name: string;
  normalizedName: string;
  classTeacherId?: string | null;
  classTeacherName: string;
  capacity: number;
  status: string;
  archived: boolean;
}

export interface StudentEnrollment {
  id: string;
  schoolId: string;
  studentId: string;
  studentName: string;
  admissionNo: string;
  academicYearId: string;
  academicYearName: string;
  classId: string;
  className: string;
  sectionId: string;
  sectionName: string;
  rollNumber: number;
  status: string;
}

export interface ParentStudentLink {
  id: string;
  schoolId: string;
  parentId: string;
  parentUid?: string | null;
  parentName: string;
  parentPhone: string;
  parentEmail: string;
  studentId: string;
  studentName: string;
  admissionNo: string;
  className: string;
  section: string;
  relationship: string;
  isPrimaryGuardian: boolean;
  inviteCode: string;
  status: ParentLinkStatus;
  verifiedByName: string;
}

export interface StudentMedicalNote {
  id: string;
  schoolId: string;
  studentId: string;
  studentName: string;
  allergies: string;
  conditions: string;
  emergencyInstructions: string;
  doctorContact: string;
  updatedByName: string;
}

export interface PersonDocument {
  id: string;
  schoolId: string;
  personType: string;
  ownerEntityId: string;
  ownerName: string;
  category: string;
  fileName: string;
  fileUri?: string | null;
  restrictedAccess: boolean;
  uploadedByName: string;
  status: string;
}

export interface StudentTransferRecord {
  id: string;
  studentId: string;
  studentName: string;
  admissionNo: string;
  previousClass: string;
  previousSection: string;
  newClass: string;
  newSection: string;
  transferType: string;
  transferDate: string;
  reason: string;
  authorizedByName: string;
}

export interface StudentPromotionRecord {
  id: string;
  studentId: string;
  studentName: string;
  admissionNo: string;
  fromAcademicYearName: string;
  toAcademicYearName: string;
  fromClass: string;
  fromSection: string;
  toClass: string;
  toSection: string;
  promotionDate: string;
  promotedByName: string;
}

export interface AttendanceRecord {
  id: string;
  schoolId: string;
  studentId: string;
  studentName: string;
  className: string;
  section: string;
  dateKey: string;
  status: AttendanceStatus;
  markedByName: string;
}

export interface FeeRecord {
  id: string;
  schoolId: string;
  studentId: string;
  studentName: string;
  className: string;
  title: string;
  amountInr: number;
  discountInr: number;
  lateFeeInr: number;
  dueDate: string;
  status: FeeStatus;
  receiptNumber?: string | null;
  paymentMethod?: string | null;
  paymentReference?: string | null;
}

export interface SchoolNotification {
  id: string;
  schoolId: string;
  title: string;
  message: string;
  category: NotificationCategory;
  targetRole: string;
  senderName: string;
  createdAt?: TimestampLike | null;
}

export interface AuditLog {
  id: string;
  actorUid: string;
  actorName: string;
  schoolId: string;
  schoolName: string;
  action: string;
  details: string;
  reason?: string | null;
  previousStatus?: string | null;
  newStatus?: string | null;
  createdAt?: TimestampLike | null;
}

export interface SupportTicket {
  id: string;
  userId: string;
  schoolId: string;
  schoolName: string;
  subject: string;
  description: string;
  status: TicketStatus;
  assignedTo?: string | null;
  internalNotes?: string | null;
  createdAt?: TimestampLike | null;
}

export interface SavedSchoolTenant {
  schoolId: string;
  schoolName: string;
  joinCode: string;
  roleName: UserRole;
  credentialId: string;
}

const ADMIN_ROLES: Set<UserRole> = new Set([
  "SUPER_ADMIN",
  "SCHOOL_OWNER",
  "SCHOOL_ADMIN",
  "PRINCIPAL",
]);

export const Phase3Permissions = {
  canManageStudents: (role: UserRole) => ADMIN_ROLES.has(role),
  canAdmitOrEditStudents: (role: UserRole) => ADMIN_ROLES.has(role),
  canArchiveOrTransferStudents: (role: UserRole) => ADMIN_ROLES.has(role),
  canPromoteStudents: (role: UserRole) => ADMIN_ROLES.has(role),
  canViewMedicalNotes: (role: UserRole) => ADMIN_ROLES.has(role),
  canEditMedicalNotes: (role: UserRole) => ADMIN_ROLES.has(role),
  canManageTeachers: (role: UserRole) => ADMIN_ROLES.has(role),
  canViewSensitiveSalaryData: (role: UserRole) => ADMIN_ROLES.has(role) || role === "ACCOUNTANT",
  canManageStaff: (role: UserRole) => ADMIN_ROLES.has(role),
  canViewStaffDirectory: (role: UserRole) => ADMIN_ROLES.has(role) || role === "ACCOUNTANT",
  canManageAcademicStructure: (role: UserRole) => ADMIN_ROLES.has(role),
  canManageParentLinks: (role: UserRole) => ADMIN_ROLES.has(role),
  canExportAuthorizedRecords: (role: UserRole) => ADMIN_ROLES.has(role) || role === "ACCOUNTANT",
  canAccessRestrictedDocuments: (role: UserRole) => ADMIN_ROLES.has(role),
};

export const Phase3Validator = {
  normalizeKey: (raw: string): string =>
    raw.trim().toLowerCase().replace(/[^a-z0-9]+/g, "_").replace(/^_+|_+$/g, ""),

  isAdmissionNoUnique: (admissionNo: string, students: Student[], excludeStudentId?: string): boolean => {
    const clean = admissionNo.trim().toLowerCase();
    if (!clean) return false;
    return !students.some((s) => s.id !== excludeStudentId && s.admissionNo.trim().toLowerCase() === clean);
  },

  isEmployeeCodeUnique: (
    employeeCode: string,
    teachers: Teacher[],
    staff: StaffMember[],
    excludeId?: string
  ): boolean => {
    const clean = employeeCode.trim().toLowerCase();
    if (!clean) return false;
    return (
      !teachers.some((t) => t.id !== excludeId && t.employeeCode.trim().toLowerCase() === clean) &&
      !staff.some((st) => st.id !== excludeId && st.employeeCode.trim().toLowerCase() === clean)
    );
  },

  isSectionNameUnique: (
    classId: string,
    academicYearId: string,
    sectionName: string,
    sections: ClassSection[],
    excludeSectionId?: string
  ): boolean => {
    const norm = Phase3Validator.normalizeKey(sectionName);
    if (!norm) return false;
    return !sections.some(
      (sec) =>
        sec.id !== excludeSectionId &&
        !sec.archived &&
        sec.classId === classId &&
        sec.academicYearId === academicYearId &&
        Phase3Validator.normalizeKey(sec.name) === norm
    );
  },

  hasOverlappingAcademicYear: (
    startDate: string,
    endDate: string,
    existingYears: AcademicYear[],
    excludeYearId?: string
  ): boolean => {
    const s = startDate.trim();
    const e = endDate.trim();
    if (s.length < 10 || e.length < 10 || s > e) return true;
    return existingYears
      .filter((y) => y.id !== excludeYearId && !y.archived && y.status !== "ARCHIVED")
      .some((other) => {
        const os = other.startDate.trim();
        const oe = other.endDate.trim();
        return os.length >= 10 && oe.length >= 10 && s <= oe && os <= e;
      });
  },

  deterministicSectionId: (classId: string, sectionName: string) =>
    `${classId}_${Phase3Validator.normalizeKey(sectionName)}`,

  deterministicEnrollmentId: (studentId: string, academicYearId: string) =>
    `${studentId}_${academicYearId}`,

  deterministicParentLinkId: (parentId: string, studentId: string) =>
    `${parentId}_${studentId}`,

  countVerifiedParentsForStudent: (studentId: string, links: ParentStudentLink[]) =>
    links.filter((l) => l.studentId === studentId && l.status !== "REVOKED").length,
};

export function netPayableInr(fee: FeeRecord): number {
  return Math.max(0, (fee.amountInr || 0) - (fee.discountInr || 0) + (fee.lateFeeInr || 0));
}

export function computeSuperAdminKpis(
  schools: School[],
  students: Student[],
  teachers: Teacher[],
  fees: FeeRecord[]
) {
  const pendingApplications = schools.filter((s) =>
    ["PENDING", "UNDER_REVIEW", "MORE_INFO_REQUIRED"].includes(s.verificationStatus)
  ).length;
  const approvedSchools = schools.filter((s) => s.verificationStatus === "APPROVED").length;
  const rejectedSchools = schools.filter((s) => s.verificationStatus === "REJECTED").length;
  const suspendedSchools = schools.filter((s) => s.verificationStatus === "SUSPENDED").length;
  const activeSchools = schools.filter(
    (s) => s.verificationStatus === "APPROVED" && s.subscriptionStatus !== "EXPIRED"
  ).length;
  const activeSubscriptions = schools.filter((s) => s.subscriptionStatus === "ACTIVE").length;
  const expiredSubscriptions = schools.filter((s) => s.subscriptionStatus === "EXPIRED").length;
  const trialSubscriptions = schools.filter((s) => s.subscriptionStatus === "TRIAL").length;
  const mrrInr = schools
    .filter((s) => s.subscriptionStatus === "ACTIVE")
    .reduce((acc, s) => acc + (s.monthlyPriceInr || 0), 0);
  const feePaidTotal = fees
    .filter((f) => f.status === "PAID")
    .reduce((acc, f) => acc + netPayableInr(f), 0);
  return {
    totalSchools: schools.length,
    pendingApplications,
    approvedSchools,
    rejectedSchools,
    activeSchools,
    suspendedSchools,
    totalStudents: students.length,
    totalTeachers: teachers.length,
    activeSubscriptions,
    expiredSubscriptions,
    trialSubscriptions,
    mrrInr,
    annualRevenueInr: mrrInr * 12,
    totalPaymentsInr: feePaidTotal + mrrInr,
  };
}

export function computeSchoolAdminKpis(
  students: Student[],
  teachers: Teacher[],
  staff: StaffMember[],
  classes: SchoolClass[],
  attendance: AttendanceRecord[],
  fees: FeeRecord[],
  todayDateKey: string
) {
  const activeStudents = students.filter((s) => !s.archived && s.status === "ACTIVE");
  const activeTeachers = teachers.filter((t) => !t.archived && t.status !== "ARCHIVED");
  const activeStaff = staff.filter((st) => !st.archived && st.status !== "ARCHIVED");
  const activeClasses = classes.filter((c) => !c.archived);
  const todays = attendance.filter((a) => a.dateKey === todayDateKey);
  const todaysPresent = todays.filter((a) => a.status === "PRESENT" || a.status === "LATE").length;
  const todaysAbsent = todays.filter((a) => a.status === "ABSENT").length;
  const feesCollectedInr = fees
    .filter((f) => f.status === "PAID")
    .reduce((acc, f) => acc + netPayableInr(f), 0);
  const pendingFeesInr = fees
    .filter((f) => f.status !== "PAID")
    .reduce((acc, f) => acc + netPayableInr(f), 0);
  const distinctClassSections =
    activeClasses.length > 0
      ? activeClasses.length
      : new Set(activeStudents.map((s) => `${s.className}-${s.section}`)).size;

  return {
    totalStudents: activeStudents.length,
    totalTeachers: activeTeachers.length,
    totalStaff: activeTeachers.length + activeStaff.length,
    totalClasses: distinctClassSections,
    todaysPresent,
    todaysAbsent,
    feesCollectedInr,
    pendingFeesInr,
  };
}

export function buildStudentsCsv(students: Student[]): string {
  const header = "AdmissionNo,FullName,Class,Section,RollNo,AcademicYear,ParentName,ParentPhone,Status";
  const rows = students.map((s) =>
    [
      s.admissionNo,
      s.fullName,
      s.className,
      s.section,
      String(s.rollNumber),
      s.academicYear,
      s.parentName,
      s.parentPhone,
      s.archived ? "ARCHIVED" : s.status,
    ]
      .map((cell) => `"${String(cell ?? "").replaceAll('"', '""')}"`)
      .join(",")
  );
  return [header, ...rows].join("\n");
}
