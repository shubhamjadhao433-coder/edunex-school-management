export type UserRole =
  | "SUPER_ADMIN"
  | "SCHOOL_OWNER"
  | "SCHOOL_ADMIN"
  | "COLLEGE_ADMIN"
  | "PRINCIPAL"
  | "TEACHER"
  | "ACCOUNTANT"
  | "PARENT"
  | "STUDENT";

export type InstitutionType = "SCHOOL" | "COLLEGE";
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
export type AttendanceStatus = "PRESENT" | "ABSENT" | "LATE" | "LEAVE";
export type AttendanceSession = "DAILY" | "MORNING" | "AFTERNOON";
export type FeeStatus = "PENDING" | "PARTIAL" | "AWAITING_VERIFICATION" | "PAID";
export type FeeCategory =
  | "TUITION"
  | "ADMISSION"
  | "EXAMINATION"
  | "TRANSPORT"
  | "LIBRARY"
  | "LAB"
  | "OTHER";
export type FeeFrequency = "ONE_TIME" | "MONTHLY" | "QUARTERLY" | "TERM" | "ANNUAL";
export type PaymentMethodType = "CASH" | "BANK_TRANSFER" | "UPI" | "CHEQUE" | "OTHER";
export type NotificationCategory =
  | "ANNOUNCEMENT"
  | "FEE_ALERT"
  | "ATTENDANCE"
  | "VERIFICATION"
  | "HOMEWORK"
  | "EXAM"
  | "RESULT"
  | "ACCOUNT_ACTIVATION"
  | "MESSAGE";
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
  { value: "COLLEGE_ADMIN", labelEn: "College Admin", labelHi: "कॉलेज एडमिन" },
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

export interface NotificationPreferences {
  announcements: boolean;
  feeAlerts: boolean;
  attendanceAlerts: boolean;
  verificationAlerts: boolean;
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
  notificationPrefs?: Partial<NotificationPreferences> | null;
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
  institutionType?: InstitutionType;
  institutionCode?: string;
  studentSeq?: number;
  teacherSeq?: number;
  schoolType: string;
  registrationNumber: string;
  affiliationBoard: string;
  recognitionDetails?: string;
  authorizedAdminName?: string;
  website?: string;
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
  reviewedByUid?: string | null;
  approvedAt?: number | null;
  rejectedAt?: number | null;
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
  generatedId?: string;
  activationStatus?: string;
  courseId?: string;
  courseName?: string;
  departmentName?: string;
  semesterName?: string;
  fullName: string;
  className: string;
  section: string;
  rollNumber: number;
  parentName: string;
  parentPhone: string;
  parentEmail?: string | null;
  studentUid?: string | null;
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
  generatedId?: string;
  activationStatus?: string;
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
  classId?: string;
  sectionId?: string;
  academicYearId?: string;
  academicYear?: string;
  dateKey: string;
  session?: AttendanceSession;
  status: AttendanceStatus;
  remarks?: string | null;
  markedByUid?: string;
  markedByName: string;
  markedByRole?: string;
  studentUid?: string | null;
  parentUid?: string | null;
  parentUids?: string[];
}

export interface TeacherAttendanceRecord {
  id: string;
  schoolId: string;
  schoolOwnerId?: string;
  teacherId: string;
  teacherUid?: string | null;
  teacherName: string;
  employeeCode: string;
  department: string;
  academicYearId: string;
  academicYear: string;
  dateKey: string;
  status: AttendanceStatus;
  checkInTime?: string | null;
  remarks?: string | null;
  markedByUid: string;
  markedByName: string;
  correctedByUid?: string | null;
  correctedByName?: string | null;
}

export interface FeeStructure {
  id: string;
  schoolId: string;
  schoolOwnerId?: string;
  academicYearId: string;
  academicYear: string;
  name: string;
  category: FeeCategory;
  customCategoryName?: string | null;
  amountInr: number;
  frequency: FeeFrequency;
  applicableClassId: string;
  applicableClassName: string;
  dueDate?: string | null;
  description?: string | null;
  active: boolean;
  createdByUid?: string;
  createdByName?: string;
}

export interface FeeRecord {
  id: string;
  schoolId: string;
  schoolOwnerId?: string;
  studentId: string;
  studentName: string;
  className: string;
  classId?: string;
  section?: string;
  sectionId?: string;
  academicYearId?: string;
  academicYear?: string;
  feeStructureId?: string | null;
  category?: FeeCategory;
  customCategory?: string | null;
  title: string;
  amountInr: number;
  discountInr: number;
  lateFeeInr: number;
  paidAmountInr?: number;
  lastPaymentDate?: string | null;
  dueDate: string;
  status: FeeStatus;
  receiptNumber?: string | null;
  paymentMethod?: string | null;
  paymentReference?: string | null;
  studentUid?: string | null;
  parentUid?: string | null;
  parentUids?: string[];
}

export interface FeePaymentRecord {
  id: string;
  schoolId: string;
  schoolOwnerId?: string;
  feeId: string;
  feeTitle: string;
  category: FeeCategory | string;
  studentId: string;
  studentName: string;
  admissionNo: string;
  className: string;
  section: string;
  academicYearId: string;
  academicYear: string;
  receiptNumber: string;
  totalInvoiceAmountInr: number;
  amountPaidInr: number;
  remainingBalanceInr: number;
  paymentDate: string;
  paymentMethod: PaymentMethodType | string;
  customMethodName?: string | null;
  referenceNumber?: string | null;
  remarks?: string | null;
  recordedByUid: string;
  recordedByName: string;
  schoolName: string;
  clientRequestId?: string | null;
  studentUid?: string | null;
  parentUid?: string | null;
  parentUids?: string[];
}

export interface SchoolNotification {
  id: string;
  schoolId: string;
  title: string;
  message: string;
  category: NotificationCategory;
  targetRole: string;
  senderName: string;
  targetUids?: string[];
  studentId?: string | null;
  dedupKey?: string | null;
  readByUids?: string[];
  deepLinkSection?: string | null;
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
  "COLLEGE_ADMIN",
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

export function effectivePaidAmountInr(fee: FeeRecord): number {
  const net = netPayableInr(fee);
  if (fee.status === "PAID" && (!fee.paidAmountInr || fee.paidAmountInr <= 0)) {
    return net;
  }
  return Math.min(Math.max(0, fee.paidAmountInr || 0), net);
}

export function pendingAmountInr(fee: FeeRecord): number {
  return Math.max(0, netPayableInr(fee) - effectivePaidAmountInr(fee));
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
  const feePaidTotal = fees.reduce((acc, f) => acc + effectivePaidAmountInr(f), 0);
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
  const feesCollectedInr = fees.reduce((acc, f) => acc + effectivePaidAmountInr(f), 0);
  const pendingFeesInr = fees.reduce((acc, f) => acc + pendingAmountInr(f), 0);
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

// ==================== PHASE 4A MODELS, PERMISSIONS & ANALYTICS ====================

export interface AttendanceSummaryStats {
  totalDays: number;
  presentCount: number;
  absentCount: number;
  lateCount: number;
  leaveCount: number;
  percentage: number;
}

export interface StudentAttendanceReportRow {
  studentId: string;
  studentName: string;
  admissionNo: string;
  className: string;
  section: string;
  stats: AttendanceSummaryStats;
}

export interface ClassAttendanceReportRow {
  className: string;
  section: string;
  studentCount: number;
  stats: AttendanceSummaryStats;
}

export interface TeacherAttendanceReportRow {
  teacherId: string;
  teacherName: string;
  employeeCode: string;
  department: string;
  stats: AttendanceSummaryStats;
}

export interface StudentFeeSummaryRow {
  studentId: string;
  studentName: string;
  className: string;
  invoiceCount: number;
  totalBilledInr: number;
  totalPaidInr: number;
  totalPendingInr: number;
  overdueCount: number;
}

export interface ClassFeeSummaryRow {
  className: string;
  invoiceCount: number;
  totalBilledInr: number;
  totalDiscountInr: number;
  totalLateFeeInr: number;
  totalPaidInr: number;
  totalPendingInr: number;
  overdueCount: number;
}

const P4_LEADERSHIP: Set<UserRole> = new Set([
  "SUPER_ADMIN",
  "SCHOOL_OWNER",
  "SCHOOL_ADMIN",
  "COLLEGE_ADMIN",
  "PRINCIPAL",
]);

const P4_FINANCE: Set<UserRole> = new Set([
  "SUPER_ADMIN",
  "SCHOOL_OWNER",
  "SCHOOL_ADMIN",
  "COLLEGE_ADMIN",
  "PRINCIPAL",
  "ACCOUNTANT",
]);

export const Phase4Permissions = {
  canManageAllStudentAttendance: (role: UserRole) => P4_LEADERSHIP.has(role),
  canMarkStudentAttendance: (role: UserRole) => P4_LEADERSHIP.has(role) || role === "TEACHER",
  canViewStudentAttendanceReports: (role: UserRole) => P4_LEADERSHIP.has(role) || role === "TEACHER",
  canManageTeacherAttendance: (role: UserRole) => P4_LEADERSHIP.has(role),
  canViewOwnTeacherAttendance: (role: UserRole) => P4_LEADERSHIP.has(role) || role === "TEACHER",
  canManageFees: (role: UserRole) => P4_FINANCE.has(role),
  canSubmitParentPaymentRef: (role: UserRole) => role === "PARENT",

  filterStudentsForTeacher: (
    role: UserRole,
    uid: string,
    students: Student[],
    teachers: Teacher[]
  ): Student[] => {
    const active = students.filter((s) => !s.archived && s.status === "ACTIVE");
    if (P4_LEADERSHIP.has(role)) return active;
    if (role !== "TEACHER") return [];
    const myTeacher = teachers.find((t) => t.teacherUid === uid);
    if (!myTeacher) return [];
    const tokens = (myTeacher.assignedClasses || "")
      .split(/[,;|]/)
      .map((t) => t.trim().toLowerCase())
      .filter(Boolean);
    return active.filter((stu) => {
      const cls = (stu.className || "").trim().toLowerCase();
      const sec = (stu.section || "").trim().toLowerCase();
      return tokens.some(
        (tok) =>
          tok === `${cls}-${sec}` ||
          tok === `${cls} ${sec}` ||
          tok === cls ||
          (cls.startsWith("class ") && tok === `${cls.replace(/^class\s+/, "")}-${sec}`)
      );
    });
  },
};

export const Phase4Validator = {
  deterministicStudentAttendanceId: (
    studentId: string,
    academicYearId: string,
    dateKey: string,
    session: AttendanceSession
  ) => {
    const cleanYear = (academicYearId || "default").replace(/[^a-zA-Z0-9_-]/g, "_");
    const cleanDate = dateKey.replace(/[^a-zA-Z0-9_-]/g, "_");
    return `${studentId}_${cleanYear}_${cleanDate}_${session}`;
  },

  deterministicTeacherAttendanceId: (teacherId: string, academicYearId: string, dateKey: string) => {
    const cleanYear = (academicYearId || "default").replace(/[^a-zA-Z0-9_-]/g, "_");
    const cleanDate = dateKey.replace(/[^a-zA-Z0-9_-]/g, "_");
    return `${teacherId}_${cleanYear}_${cleanDate}`;
  },

  deterministicFeeInvoiceId: (studentId: string, feeStructureId: string, academicYearId: string) => {
    const cleanYear = (academicYearId || "default").replace(/[^a-zA-Z0-9_-]/g, "_");
    return `${studentId}_${feeStructureId}_${cleanYear}`;
  },

  generateReceiptNumber: (dateKey: string = new Date().toISOString().slice(0, 10)) => {
    const compact = dateKey.replaceAll("-", "").slice(-6).padStart(6, "0");
    const suffix = Math.floor(100000 + Math.random() * 900000);
    return `RCP-${compact}-${suffix}`;
  },

  validatePaymentAmount: (amountPaidInr: number, remainingBalanceInr: number): string | null => {
    if (remainingBalanceInr <= 0) return "This invoice is already fully paid.";
    if (!Number.isFinite(amountPaidInr) || amountPaidInr <= 0) {
      return "Payment amount must be greater than ₹0.";
    }
    if (amountPaidInr > remainingBalanceInr) {
      return `Payment amount (₹${amountPaidInr}) cannot exceed remaining balance (₹${remainingBalanceInr}).`;
    }
    return null;
  },

  isInvoiceOverdue: (fee: FeeRecord, todayKey: string): boolean => {
    if (fee.status === "PAID" || pendingAmountInr(fee) <= 0) return false;
    const due = (fee.dueDate || "").trim();
    return due.length >= 10 && due < todayKey;
  },
};

export const Phase4Analytics = {
  computeStatsFromStatuses: (statuses: AttendanceStatus[]): AttendanceSummaryStats => {
    if (statuses.length === 0) {
      return { totalDays: 0, presentCount: 0, absentCount: 0, lateCount: 0, leaveCount: 0, percentage: 0 };
    }
    const presentCount = statuses.filter((s) => s === "PRESENT").length;
    const absentCount = statuses.filter((s) => s === "ABSENT").length;
    const lateCount = statuses.filter((s) => s === "LATE").length;
    const leaveCount = statuses.filter((s) => s === "LEAVE").length;
    const pct = ((presentCount + lateCount) * 100) / statuses.length;
    return {
      totalDays: statuses.length,
      presentCount,
      absentCount,
      lateCount,
      leaveCount,
      percentage: Math.round(pct * 10) / 10,
    };
  },

  buildStudentAttendanceReport: (
    students: Student[],
    records: AttendanceRecord[],
    monthPrefix?: string
  ): StudentAttendanceReportRow[] => {
    const filtered = monthPrefix ? records.filter((r) => r.dateKey.startsWith(monthPrefix)) : records;
    return students
      .filter((s) => !s.archived)
      .map((stu) => {
        const recs = filtered.filter((r) => r.studentId === stu.id);
        return {
          studentId: stu.id,
          studentName: stu.fullName,
          admissionNo: stu.admissionNo,
          className: stu.className,
          section: stu.section,
          stats: Phase4Analytics.computeStatsFromStatuses(recs.map((r) => r.status)),
        };
      })
      .sort((a, b) => a.className.localeCompare(b.className) || a.studentName.localeCompare(b.studentName));
  },

  buildClassAttendanceReport: (
    records: AttendanceRecord[],
    monthPrefix?: string
  ): ClassAttendanceReportRow[] => {
    const filtered = monthPrefix ? records.filter((r) => r.dateKey.startsWith(monthPrefix)) : records;
    const map = new Map<string, AttendanceRecord[]>();
    filtered.forEach((r) => {
      const k = `${r.className || "Unassigned"}|||${r.section || "A"}`;
      const arr = map.get(k) || [];
      arr.push(r);
      map.set(k, arr);
    });
    return Array.from(map.entries())
      .map(([k, list]) => {
        const [className, section] = k.split("|||");
        return {
          className,
          section,
          studentCount: new Set(list.map((i) => i.studentId)).size,
          stats: Phase4Analytics.computeStatsFromStatuses(list.map((i) => i.status)),
        };
      })
      .sort((a, b) => a.className.localeCompare(b.className) || a.section.localeCompare(b.section));
  },

  buildTeacherAttendanceReport: (
    teachers: Teacher[],
    records: TeacherAttendanceRecord[],
    monthPrefix?: string
  ): TeacherAttendanceReportRow[] => {
    const filtered = monthPrefix ? records.filter((r) => r.dateKey.startsWith(monthPrefix)) : records;
    return teachers
      .filter((t) => !t.archived)
      .map((tch) => {
        const recs = filtered.filter((r) => r.teacherId === tch.id);
        return {
          teacherId: tch.id,
          teacherName: tch.fullName,
          employeeCode: tch.employeeCode,
          department: tch.department,
          stats: Phase4Analytics.computeStatsFromStatuses(recs.map((r) => r.status)),
        };
      })
      .sort((a, b) => a.teacherName.localeCompare(b.teacherName));
  },

  buildStudentFeeSummary: (fees: FeeRecord[], todayKey: string): StudentFeeSummaryRow[] => {
    const map = new Map<string, FeeRecord[]>();
    fees.forEach((f) => {
      const arr = map.get(f.studentId) || [];
      arr.push(f);
      map.set(f.studentId, arr);
    });
    return Array.from(map.entries())
      .map(([studentId, list]) => ({
        studentId,
        studentName: list[0]?.studentName || "Student",
        className: list[0]?.className || "",
        invoiceCount: list.length,
        totalBilledInr: list.reduce((a, f) => a + netPayableInr(f), 0),
        totalPaidInr: list.reduce((a, f) => a + effectivePaidAmountInr(f), 0),
        totalPendingInr: list.reduce((a, f) => a + pendingAmountInr(f), 0),
        overdueCount: list.filter((f) => Phase4Validator.isInvoiceOverdue(f, todayKey)).length,
      }))
      .sort((a, b) => b.totalPendingInr - a.totalPendingInr);
  },

  buildClassFeeSummary: (fees: FeeRecord[], todayKey: string): ClassFeeSummaryRow[] => {
    const map = new Map<string, FeeRecord[]>();
    fees.forEach((f) => {
      const cls = f.className || "Unassigned";
      const arr = map.get(cls) || [];
      arr.push(f);
      map.set(cls, arr);
    });
    return Array.from(map.entries())
      .map(([className, list]) => ({
        className,
        invoiceCount: list.length,
        totalBilledInr: list.reduce((a, f) => a + netPayableInr(f), 0),
        totalDiscountInr: list.reduce((a, f) => a + (f.discountInr || 0), 0),
        totalLateFeeInr: list.reduce((a, f) => a + (f.lateFeeInr || 0), 0),
        totalPaidInr: list.reduce((a, f) => a + effectivePaidAmountInr(f), 0),
        totalPendingInr: list.reduce((a, f) => a + pendingAmountInr(f), 0),
        overdueCount: list.filter((f) => Phase4Validator.isInvoiceOverdue(f, todayKey)).length,
      }))
      .sort((a, b) => a.className.localeCompare(b.className));
  },

  buildAttendanceReportCsv: (rows: StudentAttendanceReportRow[]): string => {
    const header = "AdmissionNo,StudentName,Class,Section,TotalDays,Present,Absent,Late,Leave,Percentage";
    const lines = rows.map((r) =>
      [
        r.admissionNo,
        r.studentName,
        r.className,
        r.section,
        String(r.stats.totalDays),
        String(r.stats.presentCount),
        String(r.stats.absentCount),
        String(r.stats.lateCount),
        String(r.stats.leaveCount),
        `${r.stats.percentage}%`,
      ]
        .map((c) => `"${String(c ?? "").replaceAll('"', '""')}"`)
        .join(",")
    );
    return [header, ...lines].join("\n");
  },

  buildFeeReportCsv: (rows: ClassFeeSummaryRow[]): string => {
    const header = "Class,Invoices,TotalBilledINR,DiscountsINR,LateFeesINR,CollectedINR,PendingINR,OverdueInvoices";
    const lines = rows.map((r) =>
      [
        r.className,
        String(r.invoiceCount),
        String(r.totalBilledInr),
        String(r.totalDiscountInr),
        String(r.totalLateFeeInr),
        String(r.totalPaidInr),
        String(r.totalPendingInr),
        String(r.overdueCount),
      ]
        .map((c) => `"${String(c ?? "").replaceAll('"', '""')}"`)
        .join(",")
    );
    return [header, ...lines].join("\n");
  },
};

// ==================== PHASE 4B MODELS & VALIDATORS ====================

export interface AccountInviteRecord {
  id: string;
  generatedId: string;
  schoolId: string;
  schoolOwnerId: string;
  role: "STUDENT" | "TEACHER";
  entityId: string;
  fullName: string;
  activationCode: string;
  activationStatus: "INVITED" | "ACTIVE" | "DEACTIVATED";
  claimedUid?: string | null;
}

export interface DepartmentItem {
  id: string;
  schoolId: string;
  schoolOwnerId: string;
  name: string;
  code: string;
  hodName: string;
}

export interface CourseProgram {
  id: string;
  schoolId: string;
  schoolOwnerId: string;
  departmentId: string;
  departmentName: string;
  name: string;
  code: string;
  durationSemesters: number;
}

export interface SemesterTerm {
  id: string;
  schoolId: string;
  schoolOwnerId: string;
  courseId: string;
  courseName: string;
  name: string;
  semesterNumber: number;
  academicYear: string;
}

export interface HomeworkAssignment {
  id: string;
  schoolId: string;
  schoolOwnerId: string;
  accessibleUids: string[];
  title: string;
  description: string;
  className: string;
  section: string;
  subject: string;
  dueDate: string;
  teacherUid: string;
  teacherName: string;
  maxMarks: number;
}

export interface AssignmentSubmission {
  id: string;
  schoolId: string;
  schoolOwnerId: string;
  accessibleUids: string[];
  assignmentId: string;
  studentId: string;
  studentUid: string;
  studentName: string;
  submissionNote: string;
  attachmentName?: string | null;
  status: "SUBMITTED" | "GRADED";
  marksObtained?: number | null;
  teacherFeedback?: string | null;
}

export interface ExamSchedule {
  id: string;
  schoolId: string;
  schoolOwnerId: string;
  accessibleUids: string[];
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
}

export interface ExamResult {
  id: string;
  schoolId: string;
  schoolOwnerId: string;
  accessibleUids: string[];
  examId: string;
  examName: string;
  studentId: string;
  studentName: string;
  studentUid?: string | null;
  parentUids: string[];
  className: string;
  subject: string;
  marksObtained: number;
  maxMarks: number;
  percentage: number;
  grade: string;
  remarks: string;
}

export interface TimetableEntry {
  id: string;
  schoolId: string;
  schoolOwnerId: string;
  accessibleUids: string[];
  dayOfWeek: string;
  periodLabel: string;
  startTime: string;
  endTime: string;
  className: string;
  section: string;
  subject: string;
  teacherName: string;
  room: string;
}

export interface AcademicCalendarEvent {
  id: string;
  schoolId: string;
  schoolOwnerId: string;
  accessibleUids: string[];
  title: string;
  eventDate: string;
  category: "HOLIDAY" | "EXAM" | "EVENT" | "MEETING";
  description: string;
}

export interface TeacherMessage {
  id: string;
  schoolId: string;
  schoolOwnerId: string;
  participantUids: string[];
  senderUid: string;
  senderName: string;
  senderRole: string;
  recipientUid: string;
  recipientName: string;
  studentId?: string | null;
  studentName?: string | null;
  body: string;
  readByUids: string[];
  createdAt?: TimestampLike | null;
}

const CLAIM_CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

export const Phase4bHelpers = {
  normalizeGeneratedId: (raw: string) => raw.trim().toUpperCase().replace(/\s+/g, ""),
  normalizeActivationCode: (raw: string) => raw.trim().toUpperCase().replace(/\s+/g, ""),

  sha256Hex: async (input: string): Promise<string> => {
    const encoder = new TextEncoder();
    const data = encoder.encode(input);
    const digest = await globalThis.crypto.subtle.digest("SHA-256", data);
    return Array.from(new Uint8Array(digest))
      .map((b) => b.toString(16).padStart(2, "0"))
      .join("");
  },

  buildClaimHash: async (generatedId: string, activationCode: string): Promise<string> => {
    const idClean = Phase4bHelpers.normalizeGeneratedId(generatedId);
    const codeClean = Phase4bHelpers.normalizeActivationCode(activationCode);
    return Phase4bHelpers.sha256Hex(`${idClean}:${codeClean}`);
  },

  generateInstitutionCode: (institutionType: InstitutionType, seedName: string): string => {
    const prefix = institutionType === "COLLEGE" ? "COL" : "SCH";
    const alpha = seedName.toUpperCase().replace(/[^A-Z0-9]/g, "").slice(0, 3).padEnd(3, "X");
    const digits = Math.floor(100 + Math.random() * 900);
    return `${prefix}${alpha}${digits}`;
  },

  formatMemberGeneratedId: (institutionCode: string, kind: "STU" | "TCH", seq: number): string => {
    const cleanInst = institutionCode.trim().toUpperCase().replace(/[^A-Z0-9]/g, "") || "CAMPUS";
    const padded = String(Math.max(1, seq)).padStart(4, "0");
    return `EDU-${cleanInst}-${kind}-${padded}`;
  },

  generateOneTimeClaimCode: (length = 8): string => {
    let out = "";
    const bytes = new Uint8Array(length);
    if (globalThis.crypto?.getRandomValues) {
      globalThis.crypto.getRandomValues(bytes);
    } else {
      for (let i = 0; i < length; i++) bytes[i] = Math.floor(Math.random() * 256);
    }
    for (let i = 0; i < length; i++) {
      out += CLAIM_CODE_ALPHABET[bytes[i] % CLAIM_CODE_ALPHABET.length];
    }
    return out;
  },

  normalizeRegLockKey: (prefix: string, raw: string): string => {
    const clean = raw.trim().toLowerCase().replace(/[^a-z0-9]+/g, "_").replace(/^_+|_+$/g, "").slice(0, 80);
    return `${prefix}_${clean}`;
  },

  computeResultGrade: (obtained: number, max: number): { percentage: number; grade: string } => {
    if (max <= 0) return { percentage: 0, grade: "N/A" };
    const clamped = Math.min(Math.max(0, obtained), max);
    const pct = Math.round(((clamped * 100) / max) * 10) / 10;
    const grade =
      pct >= 90 ? "A+" : pct >= 80 ? "A" : pct >= 70 ? "B+" : pct >= 60 ? "B" : pct >= 50 ? "C" : pct >= 35 ? "D" : "F";
    return { percentage: pct, grade };
  },

  buildGeneratedIdsCsv: (students: Student[], teachers: Teacher[], invites: AccountInviteRecord[]): string => {
    const invMap = new Map(invites.map((i) => [i.generatedId, i]));
    const header = "Type,Name,GeneratedId,ClassOrDepartment,ActivationStatus,InviteCode";
    const rows: string[] = [];
    for (const s of students) {
      if (!s.generatedId) continue;
      const inv = invMap.get(s.generatedId);
      rows.push(
        [
          "STUDENT",
          s.fullName,
          s.generatedId,
          `${s.className}-${s.section}`,
          s.activationStatus || "UNCLAIMED",
          s.activationStatus === "INVITED" ? inv?.activationCode || "" : "CLAIMED",
        ]
          .map((c) => `"${String(c).replaceAll('"', '""')}"`)
          .join(",")
      );
    }
    for (const t of teachers) {
      if (!t.generatedId) continue;
      const inv = invMap.get(t.generatedId);
      rows.push(
        [
          "TEACHER",
          t.fullName,
          t.generatedId,
          t.department,
          t.activationStatus || "UNCLAIMED",
          t.activationStatus === "INVITED" ? inv?.activationCode || "" : "CLAIMED",
        ]
          .map((c) => `"${String(c).replaceAll('"', '""')}"`)
          .join(",")
      );
    }
    return [header, ...rows].join("\n");
  },
};

