import React, { useEffect, useMemo, useRef, useState } from "react";
import {
  getRedirectResult,
  onAuthStateChanged,
  signInWithPopup,
  signInWithRedirect,
  signOut,
  type User,
} from "firebase/auth";
import type { Firestore } from "firebase/firestore";
import type { AppLang } from "./i18n/strings";
import {
  formatFirebaseAuthError,
  getFirebaseClients,
  getMissingFirebaseEnvVars,
  hasFirebaseWebConfig,
} from "./lib/firebase";
import {
  archiveAcademicYear,
  archiveClassSection,
  archiveOrRestoreStaff,
  archiveOrRestoreStudent,
  archiveOrRestoreTeacher,
  archiveSchoolClass,
  assignFeesToStudents,
  assignTeacherToClassAndSubjects,
  createFeeInvoice,
  createOrLinkParentToStudent,
  createSupportTicket,
  ensureUserProfile,
  isVerifiedSuperAdminUser,
  joinSchoolByCode,
  markAllNotificationsRead,
  markNotificationRead,
  markOrCorrectTeacherAttendance,
  markStudentAttendance,
  observeAllSchoolsForSuperAdmin,
  observeAuditLogs,
  observeDocuments,
  observeMySchools,
  observeNotifications,
  observeParentLinks,
  observeSchoolMembers,
  observeSchoolSubcollection,
  observeSubscriptionPlans,
  observeSuperAdminCollectionGroup,
  observeSupportTickets,
  observeUserProfile,
  promoteStudentsBatch,
  publishNotification,
  recordFeePaymentAndIssueReceipt,
  resolveSuperAdminAccess,
  saveAcademicYear,
  saveBatchStudentAttendance,
  saveClassSection,
  saveFeeStructure,
  saveMedicalNote,
  saveSchoolClass,
  saveStaffMember,
  saveStudentFull,
  saveSubject,
  saveSubscriptionPlan,
  saveTeacherFull,
  seedSampleCampusData,
  seedStarterSubscriptionPlans,
  submitParentPaymentReference,
  syncOverdueFeeReminders,
  transferStudent,
  updateNotificationPrefs,
  updateParentLinkStatus,
  updateSchoolMemberStatusAndRole,
  updateSchoolProfileAndSettings,
  updateSchoolVerificationAndPlan,
  updateSupportTicketAdmin,
  updateUserWorkspace,
  uploadPersonDocument,
  verifyAndMarkFeePaid,
} from "./services/edunexService";
import {
  claimGeneratedAccountWithId,
  gradeHomeworkSubmission,
  issueGeneratedIdInvite,
  observePhase4bSubcollection,
  registerInstitutionWithGuard,
  resubmitInstitutionApplication,
  saveCalendarEvent,
  saveCourseProgram,
  saveDepartment,
  saveExamResult,
  saveExamSchedule,
  saveHomeworkAssignment,
  saveSemesterTerm,
  saveTimetableEntry,
  sendTeacherParentMessage,
  submitHomeworkWork,
  toggleMemberActivationStatus,
} from "./services/phase4bService";
import type {
  AcademicCalendarEvent,
  AcademicYear,
  AccountInviteRecord,
  AssignmentSubmission,
  AttendanceRecord,
  AuditLog,
  ClassSection,
  CourseProgram,
  DepartmentItem,
  ExamResult,
  ExamSchedule,
  FeePaymentRecord,
  FeeRecord,
  FeeStructure,
  HomeworkAssignment,
  ParentStudentLink,
  PersonDocument,
  SavedSchoolTenant,
  School,
  SchoolClass,
  SchoolMembership,
  SchoolNotification,
  SemesterTerm,
  StaffMember,
  Student,
  StudentEnrollment,
  StudentMedicalNote,
  StudentPromotionRecord,
  StudentTransferRecord,
  SubjectItem,
  SubscriptionPlanConfig,
  SupportTicket,
  Teacher,
  TeacherAttendanceRecord,
  TeacherMessage,
  TimetableEntry,
  UserProfile,
  UserRole,
} from "./types/edunex";
import { LayoutShell } from "./components/LayoutShell";
import { HomePage } from "./pages/HomePage";
import { LoginPage } from "./pages/LoginPage";
import { SchoolOnboardingPage } from "./pages/SchoolOnboardingPage";
import { SuperAdminPage } from "./pages/SuperAdminPage";
import { SchoolDashboardPage } from "./pages/SchoolDashboardPage";
import { StudentsPage } from "./pages/StudentsPage";
import { StudentProfilePage } from "./pages/StudentProfilePage";
import { TeachersStaffPage } from "./pages/TeachersStaffPage";
import { AcademicsPage } from "./pages/AcademicsPage";
import { AttendancePage } from "./pages/AttendancePage";
import { FeesPage } from "./pages/FeesPage";
import { Phase4bPortalsPage } from "./pages/Phase4bPortalsPage";

const SAVED_TENANTS_KEY = "edunex_saved_tenants_v1";

function loadSavedTenants(): SavedSchoolTenant[] {
  try {
    const raw = localStorage.getItem(SAVED_TENANTS_KEY);
    return raw ? (JSON.parse(raw) as SavedSchoolTenant[]) : [];
  } catch {
    return [];
  }
}

function saveTenantShortcut(tenant: SavedSchoolTenant) {
  try {
    const existing = loadSavedTenants().filter((t) => t.schoolId !== tenant.schoolId);
    localStorage.setItem(SAVED_TENANTS_KEY, JSON.stringify([tenant, ...existing].slice(0, 8)));
  } catch {
    // Ignore storage errors
  }
}

export interface AppSeedData {
  initialRoute?: string;
  userUid?: string;
  userEmail?: string | null;
  userName?: string | null;
  isSuperAdmin?: boolean;
  activeRole?: UserRole;
  schools?: School[];
  activeSchool?: School | null;
  students?: Student[];
  teachers?: Teacher[];
  staff?: StaffMember[];
  classes?: SchoolClass[];
  sections?: ClassSection[];
  academicYears?: AcademicYear[];
  subjects?: SubjectItem[];
  plans?: SubscriptionPlanConfig[];
  attendance?: AttendanceRecord[];
  teacherAttendance?: TeacherAttendanceRecord[];
  feeStructures?: FeeStructure[];
  fees?: FeeRecord[];
  feePayments?: FeePaymentRecord[];
  members?: SchoolMembership[];
  accountInvites?: AccountInviteRecord[];
  departments?: DepartmentItem[];
  courses?: CourseProgram[];
  semesters?: SemesterTerm[];
  homeworkAssignments?: HomeworkAssignment[];
  assignmentSubmissions?: AssignmentSubmission[];
  exams?: ExamSchedule[];
  examResults?: ExamResult[];
  timetable?: TimetableEntry[];
  calendarEvents?: AcademicCalendarEvent[];
  messages?: TeacherMessage[];
}

export const App: React.FC<{ testOverrides?: AppSeedData }> = ({ testOverrides }) => {
  const isTestMode = Boolean(testOverrides);
  const clients = useMemo(() => (isTestMode ? null : getFirebaseClients()), [isTestMode]);
  const missingFirebaseVars = useMemo(() => (isTestMode ? [] : getMissingFirebaseEnvVars()), [isTestMode]);
  const hasConfig = isTestMode ? true : hasFirebaseWebConfig();

  const [route, setRoute] = useState<string>(
    () => testOverrides?.initialRoute ?? (typeof window !== "undefined" ? window.location.pathname || "/" : "/")
  );
  const [lang, setLang] = useState<AppLang>("en");
  const [darkMode, setDarkMode] = useState(false);
  const [searchQuery, setSearchQuery] = useState("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const [authUser, setAuthUser] = useState<User | null>(null);
  const [profile, setProfile] = useState<UserProfile | null>(null);
  const [plans, setPlans] = useState<SubscriptionPlanConfig[]>(testOverrides?.plans || []);
  const [mySchools, setMySchools] = useState<School[]>(testOverrides?.schools || []);
  const [allSchools, setAllSchools] = useState<School[]>(testOverrides?.schools || []);
  const [members, setMembers] = useState<SchoolMembership[]>(testOverrides?.members || []);
  const [accountInvites, setAccountInvites] = useState<AccountInviteRecord[]>(testOverrides?.accountInvites || []);
  const [students, setStudents] = useState<Student[]>(testOverrides?.students || []);
  const [teachers, setTeachers] = useState<Teacher[]>(testOverrides?.teachers || []);
  const [staff, setStaff] = useState<StaffMember[]>(testOverrides?.staff || []);
  const [classes, setClasses] = useState<SchoolClass[]>(testOverrides?.classes || []);
  const [sections, setSections] = useState<ClassSection[]>(testOverrides?.sections || []);
  const [academicYears, setAcademicYears] = useState<AcademicYear[]>(testOverrides?.academicYears || []);
  const [subjects, setSubjects] = useState<SubjectItem[]>(testOverrides?.subjects || []);
  const [departments, setDepartments] = useState<DepartmentItem[]>(testOverrides?.departments || []);
  const [courses, setCourses] = useState<CourseProgram[]>(testOverrides?.courses || []);
  const [semesters, setSemesters] = useState<SemesterTerm[]>(testOverrides?.semesters || []);
  const [homeworkAssignments, setHomeworkAssignments] = useState<HomeworkAssignment[]>(
    testOverrides?.homeworkAssignments || []
  );
  const [assignmentSubmissions, setAssignmentSubmissions] = useState<AssignmentSubmission[]>(
    testOverrides?.assignmentSubmissions || []
  );
  const [exams, setExams] = useState<ExamSchedule[]>(testOverrides?.exams || []);
  const [examResults, setExamResults] = useState<ExamResult[]>(testOverrides?.examResults || []);
  const [timetable, setTimetable] = useState<TimetableEntry[]>(testOverrides?.timetable || []);
  const [calendarEvents, setCalendarEvents] = useState<AcademicCalendarEvent[]>(
    testOverrides?.calendarEvents || []
  );
  const [messages, setMessages] = useState<TeacherMessage[]>(testOverrides?.messages || []);
  const [enrollments, setEnrollments] = useState<StudentEnrollment[]>([]);
  const [parentLinks, setParentLinks] = useState<ParentStudentLink[]>([]);
  const [medicalNotes, setMedicalNotes] = useState<StudentMedicalNote[]>([]);
  const [studentDocs, setStudentDocs] = useState<PersonDocument[]>([]);
  const [transfers, setTransfers] = useState<StudentTransferRecord[]>([]);
  const [promotions, setPromotions] = useState<StudentPromotionRecord[]>([]);
  const [attendance, setAttendance] = useState<AttendanceRecord[]>(testOverrides?.attendance || []);
  const [teacherAttendance, setTeacherAttendance] = useState<TeacherAttendanceRecord[]>(
    testOverrides?.teacherAttendance || []
  );
  const [feeStructures, setFeeStructures] = useState<FeeStructure[]>(testOverrides?.feeStructures || []);
  const [fees, setFees] = useState<FeeRecord[]>(testOverrides?.fees || []);
  const [feePayments, setFeePayments] = useState<FeePaymentRecord[]>(testOverrides?.feePayments || []);
  const [notifications, setNotifications] = useState<SchoolNotification[]>([]);
  const [tickets, setTickets] = useState<SupportTicket[]>([]);
  const [auditLogs, setAuditLogs] = useState<AuditLog[]>([]);
  const [saStudents, setSaStudents] = useState<Student[]>([]);
  const [saTeachers, setSaTeachers] = useState<Teacher[]>([]);
  const [saFees, setSaFees] = useState<FeeRecord[]>([]);
  const [savedTenants, setSavedTenants] = useState<SavedSchoolTenant[]>(() => loadSavedTenants());
  const [isSuperAdminVerified, setIsSuperAdminVerified] = useState<boolean>(
    () => testOverrides?.isSuperAdmin ?? false
  );
  const overdueSyncKeyRef = useRef<string>("");

  const navigate = (to: string) => {
    setRoute(to);
    if (!isTestMode && typeof window !== "undefined" && window.location.pathname !== to) {
      window.history.pushState({}, "", to);
    }
  };

  useEffect(() => {
    if (isTestMode || typeof window === "undefined") return;
    const onPop = () => setRoute(window.location.pathname || "/");
    window.addEventListener("popstate", onPop);
    return () => window.removeEventListener("popstate", onPop);
  }, [isTestMode]);

  useEffect(() => {
    if (typeof document !== "undefined") {
      document.documentElement.setAttribute("data-theme", darkMode ? "dark" : "light");
    }
  }, [darkMode]);

  useEffect(() => {
    if (!clients) return;
    getRedirectResult(clients.auth)
      .then((res) => {
        if (res?.user) {
          navigate("/dashboard");
        }
      })
      .catch((e) => {
        setError(formatFirebaseAuthError(e, lang));
      });
    const unsubAuth = onAuthStateChanged(clients.auth, async (user) => {
      setAuthUser(user);
      if (!user) {
        setProfile(null);
        setMySchools([]);
        setIsSuperAdminVerified(false);
        return;
      }
      try {
        const ensured = await ensureUserProfile(clients.db, user, lang, darkMode);
        setProfile(ensured);
        setLang(ensured.language || "en");
        setDarkMode(Boolean(ensured.darkMode));
      } catch (e) {
        setError((e as Error).message);
      }
    });
    return () => unsubAuth();
  }, [clients]);

  useEffect(() => {
    if (testOverrides?.isSuperAdmin !== undefined) {
      setIsSuperAdminVerified(testOverrides.isSuperAdmin);
      return;
    }
    if (!authUser) {
      setIsSuperAdminVerified(false);
      return;
    }
    let cancelled = false;
    setIsSuperAdminVerified(isVerifiedSuperAdminUser(authUser));
    if (clients) {
      resolveSuperAdminAccess(clients.db, authUser)
        .then((verified) => {
          if (!cancelled) setIsSuperAdminVerified(verified);
        })
        .catch(() => {});
    }
    return () => {
      cancelled = true;
    };
  }, [clients, authUser, testOverrides?.isSuperAdmin]);

  const isSuperAdmin = testOverrides?.isSuperAdmin ?? isSuperAdminVerified;

  // Plans & user profile + my schools
  useEffect(() => {
    if (!clients) return;
    const db: Firestore = clients.db;
    const unsubs: (() => void)[] = [];
    unsubs.push(
      observeSubscriptionPlans(db, isSuperAdmin, setPlans, (e) => setError(e.message))
    );
    if (authUser) {
      unsubs.push(observeUserProfile(db, authUser.uid, setProfile, (e) => setError(e.message)));
      unsubs.push(observeMySchools(db, authUser.uid, setMySchools, (e) => setError(e.message)));
      unsubs.push(observeSupportTickets(db, authUser.uid, isSuperAdmin, setTickets, (e) => setError(e.message)));
      const ownsSchool = mySchools.some((s) => s.ownerId === authUser.uid);
      unsubs.push(observeAuditLogs(db, authUser.uid, isSuperAdmin, ownsSchool, setAuditLogs, () => {}));
    }
    if (isSuperAdmin && authUser) {
      unsubs.push(observeAllSchoolsForSuperAdmin(db, setAllSchools, (e) => setError(e.message)));
      unsubs.push(observeSuperAdminCollectionGroup<Student>(db, "students", setSaStudents, () => {}));
      unsubs.push(observeSuperAdminCollectionGroup<Teacher>(db, "teachers", setSaTeachers, () => {}));
      unsubs.push(observeSuperAdminCollectionGroup<FeeRecord>(db, "fees", setSaFees, () => {}));
    }
    return () => unsubs.forEach((u) => u());
  }, [clients, authUser, isSuperAdmin]);

  const activeSchool = useMemo(() => {
    if (testOverrides?.activeSchool !== undefined) return testOverrides.activeSchool;
    const list = mySchools.length > 0 ? mySchools : isSuperAdmin ? allSchools : [];
    return list.find((s) => s.id === profile?.activeSchoolId) || list[0] || null;
  }, [testOverrides, mySchools, allSchools, profile?.activeSchoolId, isSuperAdmin]);

  const activeRole: UserRole = useMemo(() => {
    if (testOverrides?.activeRole) return testOverrides.activeRole;
    if (isSuperAdmin) return "SUPER_ADMIN";
    if (activeSchool && authUser && activeSchool.ownerId === authUser.uid) {
      return activeSchool.institutionType === "COLLEGE" ? "COLLEGE_ADMIN" : "SCHOOL_OWNER";
    }
    const myMembership = authUser ? members.find((m) => m.memberUid === authUser.uid) : undefined;
    if (myMembership?.role) return myMembership.role;
    return profile?.activeRole || "TEACHER";
  }, [testOverrides, isSuperAdmin, activeSchool, authUser, members, profile?.activeRole]);

  // Active school subcollections
  useEffect(() => {
    if (!clients || !authUser || !activeSchool) return;
    const db = clients.db;
    const sid = activeSchool.id;
    const uid = authUser.uid;
    const isLeadership = ["SUPER_ADMIN", "SCHOOL_OWNER", "SCHOOL_ADMIN", "COLLEGE_ADMIN", "PRINCIPAL"].includes(activeRole);
    const isFinanceOrLeadership = isLeadership || activeRole === "ACCOUNTANT";
    const isParent = activeRole === "PARENT";
    const isStudent = activeRole === "STUDENT";
    const isTeacher = activeRole === "TEACHER";
    const onErr = (e: Error) => setError(e.message);

    const unsubs = [
      observeSchoolMembers(db, sid, activeSchool.ownerId, uid, isSuperAdmin, setMembers, () => {}),
      observeSchoolSubcollection<SchoolClass>(db, sid, "classes", uid, {}, setClasses, () => {}),
      observeSchoolSubcollection<ClassSection>(db, sid, "sections", uid, {}, setSections, () => {}),
      observeSchoolSubcollection<AcademicYear>(db, sid, "academic_years", uid, {}, setAcademicYears, () => {}),
      observeSchoolSubcollection<SubjectItem>(db, sid, "subjects", uid, {}, setSubjects, () => {}),
      observeSchoolSubcollection<StudentEnrollment>(
        db,
        sid,
        "student_enrollments",
        uid,
        isSuperAdmin || isLeadership ? {} : { filterByAccessible: true },
        setEnrollments,
        () => {}
      ),
      observeSchoolSubcollection<StudentTransferRecord>(
        db,
        sid,
        "student_transfers",
        uid,
        isSuperAdmin || isLeadership ? {} : { filterByAccessible: true },
        setTransfers,
        () => {}
      ),
      observeSchoolSubcollection<StudentPromotionRecord>(
        db,
        sid,
        "student_promotions",
        uid,
        isSuperAdmin || isLeadership ? {} : { filterByAccessible: true },
        setPromotions,
        () => {}
      ),
      observeSchoolSubcollection<AttendanceRecord>(
        db,
        sid,
        "attendance",
        uid,
        isSuperAdmin
          ? {}
          : isParent
          ? { parentOnlyUid: uid }
          : isStudent
          ? { selfStudentUid: uid }
          : { filterByAccessible: true },
        setAttendance,
        () => {}
      ),
      observeSchoolSubcollection<FeeRecord>(
        db,
        sid,
        "fees",
        uid,
        isSuperAdmin
          ? {}
          : isParent
          ? { parentOnlyUid: uid }
          : isStudent
          ? { selfStudentUid: uid }
          : { filterByAccessible: true },
        setFees,
        () => {}
      ),
      observeSchoolSubcollection<FeeStructure>(
        db,
        sid,
        "fee_structures",
        uid,
        {},
        setFeeStructures,
        () => {}
      ),
      observeSchoolSubcollection<FeePaymentRecord>(
        db,
        sid,
        "fee_payments",
        uid,
        isSuperAdmin
          ? {}
          : isParent
          ? { parentOnlyUid: uid }
          : isStudent
          ? { selfStudentUid: uid }
          : { filterByAccessible: true },
        setFeePayments,
        () => {}
      ),
      observeNotifications(db, sid, uid, isLeadership || isSuperAdmin, setNotifications, () => {}),
      observeParentLinks(db, sid, uid, isLeadership || isSuperAdmin, setParentLinks, () => {}),
      observeDocuments(db, sid, "student_documents", uid, isLeadership || isSuperAdmin, setStudentDocs, () => {}),
      observeSchoolSubcollection<Student>(
        db,
        sid,
        "students",
        uid,
        isSuperAdmin
          ? {}
          : isParent
          ? { parentOnlyUid: uid }
          : isStudent
          ? { selfStudentUid: uid }
          : { filterByAccessible: true },
        setStudents,
        onErr
      ),
    ];
    if (isSuperAdmin || isLeadership || isTeacher) {
      unsubs.push(
        observeSchoolSubcollection<TeacherAttendanceRecord>(
          db,
          sid,
          "teacher_attendance",
          uid,
          isSuperAdmin || isLeadership ? {} : { selfTeacherUid: uid },
          setTeacherAttendance,
          () => {}
        )
      );
    } else {
      setTeacherAttendance([]);
    }
    if (isSuperAdmin || isFinanceOrLeadership || isTeacher) {
      unsubs.push(
        observeSchoolSubcollection<Teacher>(
          db,
          sid,
          "teachers",
          uid,
          isSuperAdmin || isFinanceOrLeadership ? {} : { selfTeacherUid: uid },
          setTeachers,
          () => {}
        )
      );
    } else {
      setTeachers([]);
    }
    if (isSuperAdmin || isFinanceOrLeadership) {
      unsubs.push(observeSchoolSubcollection<StaffMember>(db, sid, "staff", uid, {}, setStaff, () => {}));
    } else {
      setStaff([]);
    }
    if (isLeadership || isSuperAdmin) {
      unsubs.push(
        observeSchoolSubcollection<StudentMedicalNote>(db, sid, "student_medical_notes", uid, {}, setMedicalNotes, () => {})
      );
      unsubs.push(
        observePhase4bSubcollection<AccountInviteRecord>(
          db,
          sid,
          "account_invites",
          uid,
          activeRole,
          setAccountInvites,
          () => {}
        )
      );
    } else {
      setMedicalNotes([]);
      setAccountInvites([]);
    }
    unsubs.push(
      observePhase4bSubcollection<DepartmentItem>(db, sid, "departments", uid, activeRole, setDepartments, () => {}),
      observePhase4bSubcollection<CourseProgram>(db, sid, "courses", uid, activeRole, setCourses, () => {}),
      observePhase4bSubcollection<SemesterTerm>(db, sid, "semesters", uid, activeRole, setSemesters, () => {}),
      observePhase4bSubcollection<HomeworkAssignment>(
        db,
        sid,
        "homework_assignments",
        uid,
        activeRole,
        setHomeworkAssignments,
        () => {}
      ),
      observePhase4bSubcollection<AssignmentSubmission>(
        db,
        sid,
        "assignment_submissions",
        uid,
        activeRole,
        setAssignmentSubmissions,
        () => {}
      ),
      observePhase4bSubcollection<ExamSchedule>(db, sid, "exams", uid, activeRole, setExams, () => {}),
      observePhase4bSubcollection<ExamResult>(db, sid, "exam_results", uid, activeRole, setExamResults, () => {}),
      observePhase4bSubcollection<TimetableEntry>(db, sid, "timetable_entries", uid, activeRole, setTimetable, () => {}),
      observePhase4bSubcollection<AcademicCalendarEvent>(
        db,
        sid,
        "academic_calendar",
        uid,
        activeRole,
        setCalendarEvents,
        () => {}
      ),
      observePhase4bSubcollection<TeacherMessage>(
        db,
        sid,
        "teacher_messages",
        uid,
        activeRole,
        setMessages,
        () => {}
      )
    );
    return () => unsubs.forEach((u) => u());
  }, [clients, authUser, activeSchool, activeRole, isSuperAdmin]);

  useEffect(() => {
    if (!clients || !authUser || !activeSchool || fees.length === 0) return;
    const isFinanceOrLeadership = [
      "SUPER_ADMIN",
      "SCHOOL_OWNER",
      "SCHOOL_ADMIN",
      "COLLEGE_ADMIN",
      "PRINCIPAL",
      "ACCOUNTANT",
    ].includes(activeRole);
    if (!isFinanceOrLeadership && !isSuperAdmin) return;
    const today = new Date().toISOString().slice(0, 10);
    const syncKey = `${activeSchool.id}_${today}`;
    if (overdueSyncKeyRef.current === syncKey) return;
    overdueSyncKeyRef.current = syncKey;
    syncOverdueFeeReminders(clients.db, authUser, activeSchool, fees, notifications).catch(() => {});
  }, [clients, authUser, activeSchool, activeRole, isSuperAdmin, fees, notifications]);

  const userEmail = testOverrides?.userEmail ?? authUser?.email ?? null;
  const userName = testOverrides?.userName ?? profile?.displayName ?? authUser?.displayName ?? null;
  const isSignedIn = Boolean(userEmail);

  const handleGoogleSignIn = async () => {
    if (!clients) return;
    setBusy(true);
    setError(null);
    try {
      await signInWithPopup(clients.auth, clients.googleProvider);
      navigate("/dashboard");
    } catch (e) {
      const code =
        typeof e === "object" && e !== null && "code" in e
          ? String((e as { code?: unknown }).code || "")
          : "";
      if (code === "auth/popup-blocked" || code === "auth/operation-not-supported-in-this-environment") {
        try {
          await signInWithRedirect(clients.auth, clients.googleProvider);
          return;
        } catch (redirectErr) {
          setError(formatFirebaseAuthError(redirectErr, lang));
        }
      } else {
        setError(formatFirebaseAuthError(e, lang));
      }
    } finally {
      setBusy(false);
    }
  };

  const handleSignOut = async () => {
    if (!clients) return;
    overdueSyncKeyRef.current = "";
    await signOut(clients.auth);
    setAuthUser(null);
    setProfile(null);
    setIsSuperAdminVerified(false);
    setMySchools([]);
    setAllSchools([]);
    setMembers([]);
    setAccountInvites([]);
    setStudents([]);
    setTeachers([]);
    setStaff([]);
    setClasses([]);
    setSections([]);
    setAcademicYears([]);
    setSubjects([]);
    setDepartments([]);
    setCourses([]);
    setSemesters([]);
    setHomeworkAssignments([]);
    setAssignmentSubmissions([]);
    setExams([]);
    setExamResults([]);
    setTimetable([]);
    setCalendarEvents([]);
    setMessages([]);
    setEnrollments([]);
    setParentLinks([]);
    setMedicalNotes([]);
    setStudentDocs([]);
    setTransfers([]);
    setPromotions([]);
    setAttendance([]);
    setTeacherAttendance([]);
    setFeeStructures([]);
    setFees([]);
    setFeePayments([]);
    setNotifications([]);
    setTickets([]);
    setAuditLogs([]);
    setSaStudents([]);
    setSaTeachers([]);
    setSaFees([]);
    navigate("/");
  };

  const toggleLang = async () => {
    const next: AppLang = lang === "en" ? "hi" : "en";
    setLang(next);
    if (clients && authUser) {
      await updateUserWorkspace(clients.db, authUser, { language: next }).catch(() => {});
    }
  };

  const toggleDark = async () => {
    const next = !darkMode;
    setDarkMode(next);
    if (clients && authUser) {
      await updateUserWorkspace(clients.db, authUser, { darkMode: next }).catch(() => {});
    }
  };

  if (route === "/" || route === "") {
    return (
      <HomePage
        lang={lang}
        onToggleLang={toggleLang}
        darkMode={darkMode}
        onToggleDark={toggleDark}
        navigate={navigate}
        plans={plans}
        isSignedIn={isSignedIn}
        hasFirebaseConfig={hasConfig}
        missingFirebaseVars={missingFirebaseVars}
      />
    );
  }

  if (route === "/login") {
    return (
      <LoginPage
        lang={lang}
        navigate={navigate}
        hasFirebaseConfig={hasConfig}
        missingFirebaseVars={missingFirebaseVars}
        isSignedIn={isSignedIn}
        userEmail={userEmail}
        userName={userName}
        schools={mySchools}
        savedTenants={savedTenants}
        busy={busy}
        error={error}
        onGoogleSignIn={handleGoogleSignIn}
        onJoinSchool={async ({ joinCode, role, fullName, credentialId, contactPhone }) => {
          if (!clients || !authUser) return;
          setBusy(true);
          setError(null);
          try {
            const sid = await joinSchoolByCode(clients.db, authUser, joinCode, role, fullName, credentialId, contactPhone);
            saveTenantShortcut({
              schoolId: sid,
              schoolName: joinCode,
              joinCode,
              roleName: role,
              credentialId: credentialId || "",
            });
            setSavedTenants(loadSavedTenants());
            navigate("/dashboard");
          } catch (e) {
            setError((e as Error).message);
          } finally {
            setBusy(false);
          }
        }}
        onClaimGeneratedId={async ({ generatedId, activationCode }) => {
          if (!clients || !authUser) return;
          setBusy(true);
          setError(null);
          try {
            const res = await claimGeneratedAccountWithId(clients.db, authUser, generatedId, activationCode);
            saveTenantShortcut({
              schoolId: res.schoolId,
              schoolName: res.schoolName,
              joinCode: res.generatedId,
              roleName: res.role,
              credentialId: res.generatedId,
            });
            setSavedTenants(loadSavedTenants());
            navigate("/dashboard");
          } catch (e) {
            setError((e as Error).message);
          } finally {
            setBusy(false);
          }
        }}
        onSelectSchool={async (s) => {
          if (clients && authUser) {
            await updateUserWorkspace(clients.db, authUser, {
              activeSchoolId: s.id,
              activeSchoolName: s.schoolName,
              activeSchoolOwnerId: s.ownerId,
            });
          }
        }}
      />
    );
  }

  if (route === "/register") {
    return (
      <SchoolOnboardingPage
        lang={lang}
        navigate={navigate}
        isSignedIn={isSignedIn}
        plans={plans}
        mySchools={mySchools}
        busy={busy}
        onRegisterSchool={async (input) => {
          if (!clients || !authUser) return;
          setBusy(true);
          try {
            await registerInstitutionWithGuard(clients.db, authUser, input);
          } finally {
            setBusy(false);
          }
        }}
        onResubmitApplication={async (s, input) => {
          if (!clients || !authUser) return;
          await resubmitInstitutionApplication(clients.db, s, input);
        }}
      />
    );
  }

  // Dashboard shell routes
  const studentProfileMatch = route.match(/^\/dashboard\/students\/([^/]+)$/);

  const renderDashboardContent = () => {
    if (route === "/dashboard/super-admin") {
      return (
        <SuperAdminPage
          lang={lang}
          isSuperAdmin={isSuperAdmin}
          schools={isTestMode ? allSchools : isSuperAdmin ? allSchools : []}
          students={isTestMode ? students : saStudents}
          teachers={isTestMode ? teachers : saTeachers}
          fees={isTestMode ? fees : saFees}
          plans={plans}
          tickets={tickets}
          auditLogs={auditLogs}
          searchQuery={searchQuery}
          onUpdateSchoolStatus={async (s, verif, sub, opts) => {
            if (!clients || !authUser) return;
            await updateSchoolVerificationAndPlan(clients.db, authUser, s, verif, sub, opts);
          }}
          onSeedPlans={async () => {
            if (!clients || !authUser) return;
            await seedStarterSubscriptionPlans(clients.db, authUser);
          }}
          onSavePlan={async (plan) => {
            if (!clients || !authUser) return;
            await saveSubscriptionPlan(clients.db, authUser, plan);
          }}
          onUpdateTicket={async (id, status, assignedTo, notes) => {
            if (!clients || !authUser) return;
            await updateSupportTicketAdmin(clients.db, authUser, id, status, assignedTo, notes);
          }}
        />
      );
    }

    if (studentProfileMatch) {
      return (
        <StudentProfilePage
          lang={lang}
          navigate={navigate}
          studentId={studentProfileMatch[1]}
          school={activeSchool}
          activeRole={activeRole}
          students={students}
          classes={classes}
          sections={sections}
          parentLinks={parentLinks}
          medicalNotes={medicalNotes}
          documents={studentDocs}
          attendance={attendance}
          fees={fees}
          transfers={transfers}
          promotions={promotions}
          onSaveMedicalNote={async (stu, note) => {
            if (!clients || !authUser || !activeSchool) return;
            await saveMedicalNote(clients.db, authUser, activeSchool, stu, note);
          }}
          onUploadDocument={async (input) => {
            if (!clients || !authUser || !activeSchool) return;
            await uploadPersonDocument(clients.db, authUser, activeSchool, input);
          }}
          onTransferStudent={async (stu, input) => {
            if (!clients || !authUser || !activeSchool) return;
            await transferStudent(clients.db, authUser, activeSchool, stu, input);
          }}
          onArchiveStudent={async (stu, archive) => {
            if (!clients || !authUser || !activeSchool) return;
            await archiveOrRestoreStudent(clients.db, authUser, activeSchool, stu, archive);
          }}
        />
      );
    }

    if (route === "/dashboard/students" && activeRole === "STUDENT") {
      return (
        <StudentProfilePage
          lang={lang}
          navigate={navigate}
          studentId={students[0]?.id || "me"}
          school={activeSchool}
          activeRole={activeRole}
          students={students}
          classes={classes}
          sections={sections}
          parentLinks={parentLinks}
          medicalNotes={medicalNotes}
          documents={studentDocs}
          attendance={attendance}
          fees={fees}
          transfers={transfers}
          promotions={promotions}
          onSaveMedicalNote={async () => {}}
          onUploadDocument={async () => {}}
          onTransferStudent={async () => {}}
          onArchiveStudent={async () => {}}
        />
      );
    }

    if (route === "/dashboard/students" || route === "/dashboard/parent-linking") {
      return (
        <StudentsPage
          mode={route === "/dashboard/parent-linking" ? "PARENT_LINKING" : "STUDENTS"}
          lang={lang}
          navigate={navigate}
          school={activeSchool}
          activeRole={activeRole}
          students={students}
          classes={classes}
          sections={sections}
          academicYears={academicYears}
          parentLinks={parentLinks}
          searchQuery={searchQuery}
          onSaveStudent={async (editing, input) => {
            if (!clients || !authUser || !activeSchool) return;
            await saveStudentFull(clients.db, authUser, activeSchool, students, editing, input);
          }}
          onArchiveStudent={async (stu, archive) => {
            if (!clients || !authUser || !activeSchool) return;
            await archiveOrRestoreStudent(clients.db, authUser, activeSchool, stu, archive);
          }}
          onLinkParent={async (stu, input) => {
            if (!clients || !authUser || !activeSchool) return;
            await createOrLinkParentToStudent(clients.db, authUser, activeSchool, stu, parentLinks, input);
          }}
          onUpdateLinkStatus={async (lnk, status) => {
            if (!clients || !authUser || !activeSchool) return;
            const stu = students.find((s) => s.id === lnk.studentId);
            await updateParentLinkStatus(clients.db, authUser, activeSchool, lnk, stu, status);
          }}
          teachers={teachers}
          accountInvites={accountInvites}
          onIssueInvite={async (stu) => {
            if (!clients || !activeSchool) return null;
            return issueGeneratedIdInvite(
              clients.db,
              activeSchool,
              "STUDENT",
              stu.id,
              stu.fullName,
              stu.generatedId || undefined
            );
          }}
          onToggleActivation={async (stu, activate) => {
            if (!clients || !activeSchool || !stu.generatedId) return;
            await toggleMemberActivationStatus(
              clients.db,
              activeSchool.id,
              "STUDENT",
              stu.id,
              stu.generatedId,
              activate
            );
          }}
        />
      );
    }

    if (route === "/dashboard/teachers" || route === "/dashboard/staff") {
      return (
        <TeachersStaffPage
          mode={route === "/dashboard/staff" ? "STAFF" : "TEACHERS"}
          lang={lang}
          school={activeSchool}
          activeRole={activeRole}
          teachers={teachers}
          staff={staff}
          classes={classes}
          subjects={subjects}
          searchQuery={searchQuery}
          onSaveTeacher={async (editing, input) => {
            if (!clients || !authUser || !activeSchool) return;
            await saveTeacherFull(clients.db, authUser, activeSchool, teachers, staff, editing, input);
          }}
          onArchiveTeacher={async (tc, archive) => {
            if (!clients || !activeSchool) return;
            await archiveOrRestoreTeacher(clients.db, activeSchool, tc, archive);
          }}
          onAssignTeacher={async (tc, cls, sec, subs, isCt) => {
            if (!clients || !authUser || !activeSchool) return;
            await assignTeacherToClassAndSubjects(clients.db, authUser, activeSchool, tc, cls, sec, subs, isCt);
          }}
          onSaveStaff={async (editing, input) => {
            if (!clients || !authUser || !activeSchool) return;
            await saveStaffMember(clients.db, authUser, activeSchool, staff, teachers, editing, input);
          }}
          onArchiveStaff={async (st, archive) => {
            if (!clients || !activeSchool) return;
            await archiveOrRestoreStaff(clients.db, activeSchool, st, archive);
          }}
          students={students}
          accountInvites={accountInvites}
          onIssueTeacherInvite={async (tc) => {
            if (!clients || !activeSchool) return null;
            return issueGeneratedIdInvite(
              clients.db,
              activeSchool,
              "TEACHER",
              tc.id,
              tc.fullName,
              tc.generatedId || undefined
            );
          }}
          onToggleTeacherActivation={async (tc, activate) => {
            if (!clients || !activeSchool || !tc.generatedId) return;
            await toggleMemberActivationStatus(
              clients.db,
              activeSchool.id,
              "TEACHER",
              tc.id,
              tc.generatedId,
              activate
            );
          }}
        />
      );
    }

    if (route === "/dashboard/academics") {
      return (
        <AcademicsPage
          lang={lang}
          school={activeSchool}
          activeRole={activeRole}
          classes={classes}
          sections={sections}
          academicYears={academicYears}
          subjects={subjects}
          teachers={teachers}
          students={students}
          enrollments={enrollments}
          transfers={transfers}
          promotions={promotions}
          onSaveAcademicYear={async (editing, input) => {
            if (!clients || !authUser || !activeSchool) return;
            await saveAcademicYear(clients.db, authUser, activeSchool, academicYears, editing, input);
          }}
          onArchiveAcademicYear={async (ay) => {
            if (!clients || !activeSchool) return;
            await archiveAcademicYear(clients.db, activeSchool, ay);
          }}
          onSaveSubject={async (editing, input) => {
            if (!clients || !authUser || !activeSchool) return;
            await saveSubject(clients.db, authUser, activeSchool, editing, input);
          }}
          onSaveClass={async (editing, input) => {
            if (!clients || !authUser || !activeSchool) return;
            await saveSchoolClass(clients.db, authUser, activeSchool, classes, editing, input);
          }}
          onArchiveClass={async (c) => {
            if (!clients || !activeSchool) return;
            await archiveSchoolClass(clients.db, activeSchool, c);
          }}
          onSaveSection={async (editing, cls, input) => {
            if (!clients || !authUser || !activeSchool) return;
            await saveClassSection(clients.db, authUser, activeSchool, sections, editing, cls, input);
          }}
          onArchiveSection={async (sec) => {
            if (!clients || !activeSchool) return;
            await archiveClassSection(clients.db, activeSchool, sec);
          }}
          onPromoteStudents={async (picked, yr, cid, cname, sid, sname) => {
            if (!clients || !authUser || !activeSchool) return 0;
            return promoteStudentsBatch(clients.db, authUser, activeSchool, picked, enrollments, yr, cid, cname, sid, sname);
          }}
          departments={departments}
          courses={courses}
          semesters={semesters}
          onSaveDepartment={async (name, code, hodName) => {
            if (!clients || !activeSchool) return;
            await saveDepartment(clients.db, activeSchool, name, code, hodName);
          }}
          onSaveCourse={async (dept, name, code, durationSemesters) => {
            if (!clients || !activeSchool) return;
            await saveCourseProgram(clients.db, activeSchool, dept, name, code, durationSemesters);
          }}
          onSaveSemester={async (course, name, semesterNumber, academicYear) => {
            if (!clients || !activeSchool) return;
            await saveSemesterTerm(clients.db, activeSchool, course, name, semesterNumber, academicYear);
          }}
        />
      );
    }

    if (route === "/dashboard/attendance") {
      return (
        <AttendancePage
          lang={lang}
          school={activeSchool}
          activeRole={activeRole}
          actorUid={testOverrides?.userUid || authUser?.uid || ""}
          students={students}
          teachers={teachers}
          classes={classes}
          sections={sections}
          academicYears={academicYears}
          attendance={attendance}
          teacherAttendance={teacherAttendance}
          searchQuery={searchQuery}
          onSaveBatchStudentAttendance={async (entries, input) => {
            if (!clients || !authUser || !activeSchool) return entries.length;
            return saveBatchStudentAttendance(clients.db, authUser, activeSchool, entries, input, attendance);
          }}
          onMarkOrCorrectTeacherAttendance={async (tc, input, existing) => {
            if (!clients || !authUser || !activeSchool) return;
            await markOrCorrectTeacherAttendance(clients.db, authUser, activeSchool, tc, input, existing);
          }}
        />
      );
    }

    if (route === "/dashboard/fees") {
      return (
        <FeesPage
          lang={lang}
          school={activeSchool}
          activeRole={activeRole}
          students={students}
          classes={classes}
          academicYears={academicYears}
          feeStructures={feeStructures}
          fees={fees}
          feePayments={feePayments}
          searchQuery={searchQuery}
          onSaveFeeStructure={async (editing, input) => {
            if (!clients || !authUser || !activeSchool) return;
            await saveFeeStructure(clients.db, authUser, activeSchool, editing, input);
          }}
          onAssignFeesToStudents={async (targets, input) => {
            if (!clients || !authUser || !activeSchool) {
              return { createdCount: targets.length, skippedDuplicateCount: 0 };
            }
            return assignFeesToStudents(clients.db, authUser, activeSchool, targets, input, fees);
          }}
          onRecordFeePayment={async (fee, student, input) => {
            if (!clients || !authUser || !activeSchool) return undefined;
            return recordFeePaymentAndIssueReceipt(clients.db, authUser, activeSchool, fee, student, input);
          }}
          onSubmitParentPaymentRef={async (fee, method, ref) => {
            if (!clients || !activeSchool) return;
            await submitParentPaymentReference(clients.db, activeSchool, fee, method, ref, authUser);
          }}
        />
      );
    }

    const portalRouteMap: Record<
      string,
      Parameters<typeof Phase4bPortalsPage>[0]["section"]
    > = {
      "/dashboard/homework": "HOMEWORK",
      "/dashboard/examinations": "EXAMINATIONS",
      "/dashboard/timetable": "TIMETABLE",
      "/dashboard/calendar": "CALENDAR",
      "/dashboard/messages": "MESSAGES",
    };
    const portalSection = portalRouteMap[route];
    if (portalSection) {
      return (
        <Phase4bPortalsPage
          section={portalSection}
          lang={lang}
          school={activeSchool}
          activeRole={activeRole}
          currentUid={testOverrides?.userUid || authUser?.uid || ""}
          students={students}
          members={members}
          homeworkAssignments={homeworkAssignments}
          assignmentSubmissions={assignmentSubmissions}
          exams={exams}
          examResults={examResults}
          timetable={timetable}
          calendarEvents={calendarEvents}
          messages={messages}
          onSaveHomework={async (input) => {
            if (!clients || !authUser || !activeSchool) return;
            await saveHomeworkAssignment(clients.db, authUser, activeSchool, input, students);
          }}
          onSubmitHomework={async (assignment, stu, note, att) => {
            if (!clients || !authUser || !activeSchool) return;
            await submitHomeworkWork(clients.db, authUser, activeSchool, assignment, stu, note, att);
          }}
          onGradeSubmission={async (submissionId, marks, feedback) => {
            if (!clients || !activeSchool) return;
            await gradeHomeworkSubmission(clients.db, activeSchool.id, submissionId, marks, feedback);
          }}
          onSaveExamSchedule={async (input) => {
            if (!clients || !authUser || !activeSchool) return;
            await saveExamSchedule(clients.db, authUser, activeSchool, input, students);
          }}
          onSaveExamResult={async (exam, stu, marks, remarks) => {
            if (!clients || !authUser || !activeSchool) return;
            await saveExamResult(clients.db, authUser, activeSchool, exam, stu, marks, remarks);
          }}
          onSaveTimetableEntry={async (input) => {
            if (!clients || !authUser || !activeSchool) return;
            await saveTimetableEntry(clients.db, authUser, activeSchool, input);
          }}
          onSaveCalendarEvent={async (input) => {
            if (!clients || !authUser || !activeSchool) return;
            await saveCalendarEvent(clients.db, authUser, activeSchool, input);
          }}
          onSendMessage={async (input) => {
            if (!clients || !authUser || !activeSchool) return;
            await sendTeacherParentMessage(clients.db, authUser, activeSchool, {
              senderRole: activeRole,
              ...input,
            });
          }}
        />
      );
    }

    const sectionMap: Record<string, Parameters<typeof SchoolDashboardPage>[0]["section"]> = {
      "/dashboard": "DASHBOARD",
      "/dashboard/school-admin": "DASHBOARD",
      "/dashboard/attendance": "ATTENDANCE",
      "/dashboard/fees": "FEES",
      "/dashboard/notifications": "NOTIFICATIONS",
      "/dashboard/settings": "SETTINGS",
      "/dashboard/subscription": "SUBSCRIPTION",
      "/dashboard/profile": "PROFILE",
      "/dashboard/support": "SUPPORT",
    };

    const section = sectionMap[route] || "DASHBOARD";

    return (
      <SchoolDashboardPage
        section={section}
        lang={lang}
        navigate={navigate}
        school={activeSchool}
        activeRole={activeRole}
        students={students}
        teachers={teachers}
        staff={staff}
        classes={classes}
        attendance={attendance}
        fees={fees}
        notifications={notifications}
        members={members}
        tickets={tickets}
        onSeedSampleData={async () => {
          if (!clients || !authUser || !activeSchool) return;
          await seedSampleCampusData(clients.db, authUser, activeSchool);
        }}
        onMarkAttendance={async (stu, dk, status) => {
          if (!clients || !authUser || !activeSchool) return;
          await markStudentAttendance(clients.db, authUser, activeSchool, stu, dk, status, userName || "Staff");
        }}
        onCreateInvoice={async (stu, input) => {
          if (!clients || !authUser || !activeSchool) return;
          await createFeeInvoice(clients.db, authUser, activeSchool, stu, input);
        }}
        onSubmitParentPaymentRef={async (fee, method, ref) => {
          if (!clients || !activeSchool) return;
          await submitParentPaymentReference(clients.db, activeSchool, fee, method, ref, authUser);
        }}
        onVerifyFeePaid={async (fee, method) => {
          if (!clients || !authUser || !activeSchool) return;
          await verifyAndMarkFeePaid(clients.db, authUser, activeSchool, fee, method);
        }}
        onPublishNotification={async (input) => {
          if (!clients || !authUser || !activeSchool) return;
          await publishNotification(clients.db, authUser, activeSchool, input);
        }}
        onUpdateMember={async (uid, role, status) => {
          if (!clients || !authUser || !activeSchool) return;
          await updateSchoolMemberStatusAndRole(clients.db, authUser, activeSchool, uid, role, status);
        }}
        onUpdateSettings={async (patch) => {
          if (!clients || !authUser || !activeSchool) return;
          await updateSchoolProfileAndSettings(clients.db, authUser, activeSchool, patch);
        }}
        onCreateTicket={async (subj, desc) => {
          if (!clients || !authUser) return;
          await createSupportTicket(
            clients.db,
            authUser,
            activeSchool?.id || "platform",
            activeSchool?.schoolName || "EduNexOne",
            subj,
            desc
          );
        }}
        currentUid={testOverrides?.userUid || authUser?.uid || null}
        profile={profile}
        feePayments={feePayments}
        onMarkNotificationRead={async (nid) => {
          if (!clients || !authUser || !activeSchool) return;
          await markNotificationRead(clients.db, activeSchool.id, nid, authUser.uid);
        }}
        onMarkAllNotificationsRead={async () => {
          if (!clients || !authUser || !activeSchool) return;
          await markAllNotificationsRead(clients.db, activeSchool.id, notifications, authUser.uid);
        }}
        onUpdateNotificationPrefs={async (prefs) => {
          if (!clients || !authUser) return;
          await updateNotificationPrefs(clients.db, authUser, prefs);
        }}
      />
    );
  };

  return (
    <LayoutShell
      route={route}
      navigate={navigate}
      lang={lang}
      onToggleLang={toggleLang}
      darkMode={darkMode}
      onToggleDark={toggleDark}
      userUid={testOverrides?.userUid || authUser?.uid || null}
      myStudentId={activeRole === "STUDENT" ? students[0]?.id || "me" : null}
      userEmail={userEmail}
      userName={userName}
      profile={profile}
      activeSchool={activeSchool}
      schools={mySchools}
      activeRole={activeRole}
      isSuperAdmin={isSuperAdmin}
      notifications={notifications}
      searchQuery={searchQuery}
      onSearchChange={setSearchQuery}
      onSwitchSchool={async (s) => {
        if (clients && authUser) {
          await updateUserWorkspace(clients.db, authUser, {
            activeSchoolId: s.id,
            activeSchoolName: s.schoolName,
            activeSchoolOwnerId: s.ownerId,
          });
        }
      }}
      onSignOut={handleSignOut}
    >
      {error && (
        <div className="banner banner-error" role="alert">
          <span>{error}</span>
          <button type="button" className="btn btn-sm" onClick={() => setError(null)}>
            Dismiss
          </button>
        </div>
      )}
      {!isSignedIn && !isTestMode && (
        <div className="banner">
          <span>Please sign in with Google to load live Firebase campus data.</span>
          <button type="button" className="btn btn-primary btn-sm" onClick={() => navigate("/login")}>
            Sign In
          </button>
        </div>
      )}
      {renderDashboardContent()}
    </LayoutShell>
  );
};

export default App;
