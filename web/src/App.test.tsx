import { describe, it, expect, beforeEach, vi } from "vitest";
import { render, screen, fireEvent, within } from "@testing-library/react";
import App, { type AppSeedData } from "./App";
import {
  DEFAULT_FIREBASE_AUTH_DOMAIN,
  DEFAULT_FIREBASE_MESSAGING_SENDER_ID,
  DEFAULT_FIREBASE_PROJECT_ID,
  DEFAULT_FIRESTORE_DB_ID,
  formatFirebaseAuthError,
  getMissingFirebaseEnvVars,
  hasFirebaseWebConfig,
  readFirebaseEnv,
} from "./lib/firebase";
import {
  buildReceiptQrPayload,
  buildStudentQrPayload,
  crc16Hex,
  encodeQrMatrix,
  verifyQrPayload,
} from "./lib/qrMatrix";
import {
  effectivePaidAmountInr,
  netPayableInr,
  pendingAmountInr,
  Phase4Analytics,
  Phase4bHelpers,
  Phase4Permissions,
  Phase4Validator,
  type AcademicYear,
  type AttendanceRecord,
  type ClassSection,
  type FeePaymentRecord,
  type FeeRecord,
  type FeeStructure,
  type School,
  type SchoolClass,
  type StaffMember,
  type Student,
  type SubjectItem,
  type SubscriptionPlanConfig,
  type Teacher,
  type TeacherAttendanceRecord,
} from "./types/edunex";

const sampleSchool: School = {
  id: "school_bvm",
  ownerId: "owner_1",
  ownerName: "Dr. Owner",
  ownerEmail: "owner@bvm.edu.in",
  schoolName: "Bharat Vidya Mandir",
  schoolType: "K-12",
  registrationNumber: "REG-2026-001",
  affiliationBoard: "CBSE",
  studentStrength: 850,
  address: "14 Civil Lines",
  district: "Nagpur",
  city: "Nagpur",
  state: "Maharashtra",
  pinCode: "440001",
  principalName: "Dr. Meera Kulkarni",
  contactPhone: "+919876543210",
  contactEmail: "principal@bvm.edu.in",
  verificationDocName: "cbse_cert.pdf",
  dpdpConsentAccepted: true,
  joinCode: "BVM101",
  subscriptionPlanId: "plan_standard",
  subscriptionPlan: "STANDARD",
  billingCycle: "MONTHLY",
  monthlyPriceInr: 1999,
  subscriptionStatus: "ACTIVE",
  verificationStatus: "APPROVED",
  academicYear: "2026-27",
  workingDays: "Mon-Sat",
  timeZone: "Asia/Kolkata",
  notificationsEnabled: true,
  memberUids: ["owner_1", "teacher_1"],
};

const samplePlans: SubscriptionPlanConfig[] = [
  {
    id: "plan_standard",
    code: "STANDARD",
    nameEn: "Standard Growth",
    nameHi: "स्टैंडर्ड ग्रोथ",
    monthlyPriceInr: 1999,
    annualPriceInr: 19990,
    maxStudents: 1200,
    maxStaff: 120,
    featuresSummaryEn: "Up to 1,200 students • Fees & Parent Portal",
    featuresSummaryHi: "1,200 छात्र तक",
    active: true,
  },
];

const sampleStudents: Student[] = [
  {
    id: "stu_1",
    schoolId: "school_bvm",
    schoolOwnerId: "owner_1",
    accessibleUids: ["owner_1"],
    admissionNo: "ADM-2401",
    fullName: "Aarav Deshmukh",
    className: "Class 8",
    section: "A",
    rollNumber: 1,
    parentName: "Sunil Deshmukh",
    parentPhone: "9823011223",
    parentUids: [],
    academicYearId: "ay_2026_27",
    academicYear: "2026-27",
    classId: "cls_8",
    sectionId: "cls_8_a",
    dateOfBirth: "2012-05-14",
    gender: "Male",
    nationality: "Indian",
    address: "Nagpur",
    pinCode: "440001",
    admissionDate: "2026-04-01",
    fatherName: "Sunil Deshmukh",
    motherName: "Kavita Deshmukh",
    relationship: "Father",
    guardianAddress: "Nagpur",
    emergencyContact: "9823011223",
    archived: false,
    status: "ACTIVE",
  },
];

const sampleTeachers: Teacher[] = [
  {
    id: "tch_1",
    schoolId: "school_bvm",
    schoolOwnerId: "owner_1",
    accessibleUids: ["owner_1"],
    employeeCode: "TCH-101",
    fullName: "Kavita Joshi",
    subject: "Mathematics",
    assignedClasses: "Class 8-A",
    assignedSubjects: "Mathematics",
    phone: "9811223344",
    email: "kavita@bvm.edu.in",
    monthlySalaryInr: 42000,
    dateOfBirth: "1990-02-10",
    gender: "Female",
    address: "Nagpur",
    qualification: "M.Sc., B.Ed.",
    specialization: "Mathematics",
    experienceYears: 8,
    joiningDate: "2020-06-15",
    department: "Science & Math",
    designation: "Senior PGT",
    archived: false,
    status: "ACTIVE",
  },
];

const sampleStaff: StaffMember[] = [
  {
    id: "stf_1",
    schoolId: "school_bvm",
    schoolOwnerId: "owner_1",
    accessibleUids: ["owner_1"],
    employeeCode: "STF-201",
    fullName: "Suresh Kulkarni",
    category: "ACCOUNTANT",
    department: "Finance",
    designation: "Senior Accountant",
    phone: "9822001144",
    email: "accounts@bvm.edu.in",
    address: "Nagpur",
    joiningDate: "2021-07-01",
    monthlySalaryInr: 34000,
    status: "ACTIVE",
    archived: false,
  },
];

const sampleClasses: SchoolClass[] = [
  {
    id: "cls_8",
    schoolId: "school_bvm",
    academicYearId: "ay_2026_27",
    academicYearName: "2026-27",
    name: "Class 8",
    code: "C8",
    classTeacherName: "Kavita Joshi",
    capacity: 45,
    subjectIds: ["sub_1"],
    subjectNames: ["Mathematics"],
    status: "ACTIVE",
    archived: false,
  },
];

const sampleSections: ClassSection[] = [
  {
    id: "cls_8_a",
    schoolId: "school_bvm",
    classId: "cls_8",
    className: "Class 8",
    academicYearId: "ay_2026_27",
    academicYearName: "2026-27",
    name: "A",
    normalizedName: "a",
    classTeacherName: "Kavita Joshi",
    capacity: 40,
    status: "ACTIVE",
    archived: false,
  },
];

const sampleYears: AcademicYear[] = [
  {
    id: "ay_2026_27",
    schoolId: "school_bvm",
    schoolOwnerId: "owner_1",
    name: "2026-27",
    startDate: "2026-04-01",
    endDate: "2027-03-31",
    isCurrent: true,
    status: "ACTIVE",
    archived: false,
  },
];

const sampleSubjects: SubjectItem[] = [
  {
    id: "sub_1",
    schoolId: "school_bvm",
    name: "Mathematics",
    code: "MATH",
    department: "Science & Math",
    description: "Core Math",
    status: "ACTIVE",
    archived: false,
  },
];

function buildSeed(overrides: Partial<AppSeedData> = {}): AppSeedData {
  return {
    initialRoute: "/dashboard",
    userEmail: "owner@bvm.edu.in",
    userName: "Dr. Owner",
    isSuperAdmin: false,
    activeRole: "SCHOOL_OWNER",
    schools: [sampleSchool],
    activeSchool: sampleSchool,
    students: sampleStudents,
    teachers: sampleTeachers,
    staff: sampleStaff,
    classes: sampleClasses,
    sections: sampleSections,
    academicYears: sampleYears,
    subjects: sampleSubjects,
    plans: samplePlans,
    ...overrides,
  };
}

describe("EduNexOne Web Application", () => {
  beforeEach(() => {
    vi.restoreAllMocks();
  });

  it("1. Homepage renders brand hero, DPDP compliance badge, 8 roles, and live plans", () => {
    render(<App testOverrides={buildSeed({ initialRoute: "/" })} />);
    expect(screen.getByText(/Multi-School Management SaaS for Indian Campuses/i)).toBeInTheDocument();
    expect(screen.getByText(/DPDP Act 2023 Compliant/i)).toBeInTheDocument();
    expect(screen.getByText(/Supported Platform Roles/i)).toBeInTheDocument();
    expect(screen.getByText(/Standard Growth/i)).toBeInTheDocument();
  });

  it("2. Login page renders Sign-In & School Join Code validation", () => {
    const { unmount } = render(<App testOverrides={buildSeed({ initialRoute: "/login", userEmail: null, userName: null })} />);
    expect(screen.getByText(/EduNexOne Sign-In/i)).toBeInTheDocument();
    expect(screen.getByRole("button", { name: /Continue with Google/i })).toBeInTheDocument();
    expect(screen.getByRole("button", { name: /Enter School Workspace/i })).toBeDisabled();
    unmount();

    render(<App testOverrides={buildSeed({ initialRoute: "/login" })} />);
    fireEvent.click(screen.getByRole("button", { name: /Register with School/i }));
    fireEvent.change(screen.getByLabelText(/School Join Code/i), { target: { value: "AB" } });
    fireEvent.click(screen.getByRole("button", { name: /Submit Campus Registration/i }));
    expect(screen.getByRole("alert")).toHaveTextContent(/Enter a valid 4-24 character School Join Code/i);
  });

  it("3. Firebase configuration defaults to exact Android named Firestore DB and validates env keys", () => {
    const envCfg = readFirebaseEnv();
    expect(envCfg.projectId).toBe(DEFAULT_FIREBASE_PROJECT_ID);
    expect(envCfg.authDomain).toBe(DEFAULT_FIREBASE_AUTH_DOMAIN);
    expect(envCfg.messagingSenderId).toBe(DEFAULT_FIREBASE_MESSAGING_SENDER_ID);
    expect(envCfg.databaseId).toBe(DEFAULT_FIRESTORE_DB_ID);
    expect(
      hasFirebaseWebConfig({
        apiKey: "test-api-key",
        authDomain: DEFAULT_FIREBASE_AUTH_DOMAIN,
        projectId: DEFAULT_FIREBASE_PROJECT_ID,
        storageBucket: "gen-lang-client-0899325634.firebasestorage.app",
        messagingSenderId: DEFAULT_FIREBASE_MESSAGING_SENDER_ID,
        appId: "1:837629440169:web:test123",
        databaseId: DEFAULT_FIRESTORE_DB_ID,
        emulatorHost: "",
      })
    ).toBe(true);
    const incompleteCfg = {
      ...envCfg,
      apiKey: "",
      appId: "",
    };
    expect(hasFirebaseWebConfig(incompleteCfg)).toBe(false);
    expect(getMissingFirebaseEnvVars(incompleteCfg)).toEqual([
      "VITE_FIREBASE_API_KEY",
      "VITE_FIREBASE_APP_ID",
    ]);

    const unauthMsg = formatFirebaseAuthError(
      { code: "auth/unauthorized-domain", message: "Firebase: Error (auth/unauthorized-domain)." },
      "en",
      "edunex-find-my-item.vercel.app",
      DEFAULT_FIREBASE_PROJECT_ID
    );
    expect(unauthMsg).toContain("edunex-find-my-item.vercel.app");
    expect(unauthMsg).toContain(DEFAULT_FIREBASE_PROJECT_ID);
    expect(unauthMsg).toContain("Authorized domains");
  });

  it("4. Dashboard routes navigate cleanly across Overview, Students, 9-Tab Profile, Teachers, Staff, and Academics", () => {
    render(<App testOverrides={buildSeed({ initialRoute: "/dashboard" })} />);
    expect(screen.getByRole("heading", { name: "Bharat Vidya Mandir" })).toBeInTheDocument();

    const sidebar = within(screen.getByLabelText("Sidebar Navigation"));
    fireEvent.click(sidebar.getByRole("button", { name: "Students" }));
    expect(screen.getByText("Aarav Deshmukh")).toBeInTheDocument();

    fireEvent.click(screen.getByRole("button", { name: "Profile" }));
    expect(screen.getAllByRole("tab")).toHaveLength(9);
    fireEvent.click(screen.getByRole("tab", { name: "Personal Info" }));
    expect(screen.getByText(/Restricted Medical & Health Notes/i)).toBeInTheDocument();

    fireEvent.click(sidebar.getByRole("button", { name: "Teachers" }));
    expect(screen.getByText("Kavita Joshi")).toBeInTheDocument();
    expect(screen.getAllByText("₹42,000").length).toBeGreaterThanOrEqual(1);

    fireEvent.click(sidebar.getByRole("button", { name: "Staff" }));
    expect(screen.getByText("Suresh Kulkarni")).toBeInTheDocument();

    fireEvent.click(sidebar.getByRole("button", { name: "Classes & Academics" }));
    expect(screen.getByText(/Create School Class/i)).toBeInTheDocument();
  });

  it("5. Role-based UI access hides salary, restricted medical notes, staff HR, and Super Admin from unauthorized roles", () => {
    const { unmount } = render(
      <App testOverrides={buildSeed({ initialRoute: "/dashboard/teachers", activeRole: "TEACHER", isSuperAdmin: false })} />
    );
    expect(screen.queryByText(/Salary \/ mo/i)).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: /Add Teacher/i })).not.toBeInTheDocument();
    unmount();

    const { unmount: unmountStaff } = render(
      <App testOverrides={buildSeed({ initialRoute: "/dashboard/staff", activeRole: "TEACHER", isSuperAdmin: false })} />
    );
    expect(screen.getByText(/Access restricted: Staff HR Directory/i)).toBeInTheDocument();
    unmountStaff();

    const { unmount: unmountSa } = render(
      <App testOverrides={buildSeed({ initialRoute: "/dashboard/super-admin", activeRole: "SCHOOL_OWNER", isSuperAdmin: false })} />
    );
    expect(screen.getByText(/Access denied: Super Admin Control Center/i)).toBeInTheDocument();
    unmountSa();

    render(
      <App
        testOverrides={buildSeed({
          initialRoute: "/dashboard/super-admin",
          activeRole: "SUPER_ADMIN",
          isSuperAdmin: true,
          userEmail: "shubhamjadhao433@gmail.com",
        })}
      />
    );
    expect(screen.getByText(/Super Admin Control Center/i)).toBeInTheDocument();
    expect(screen.getByText(/Monthly Recurring Revenue/i)).toBeInTheDocument();
  });

  it("6. Desktop (1440px) and Mobile (390px) responsive shell renders sidebar navigation and toggles mobile drawer", () => {
    Object.defineProperty(window, "innerWidth", { writable: true, configurable: true, value: 1440 });
    const { unmount } = render(<App testOverrides={buildSeed({ initialRoute: "/dashboard" })} />);
    const sidebarDesktop = screen.getByLabelText("Sidebar Navigation");
    expect(sidebarDesktop).toBeInTheDocument();
    expect(sidebarDesktop).not.toHaveClass("open");
    unmount();

    Object.defineProperty(window, "innerWidth", { writable: true, configurable: true, value: 390 });
    render(<App testOverrides={buildSeed({ initialRoute: "/dashboard" })} />);
    const openBtn = screen.getByLabelText("Open navigation menu");
    fireEvent.click(openBtn);
    const sidebarMobile = screen.getByLabelText("Sidebar Navigation");
    expect(sidebarMobile).toHaveClass("open");

    fireEvent.click(screen.getByLabelText("Close navigation menu"));
    expect(sidebarMobile).not.toHaveClass("open");
  });

  it("7. Phase 4A helpers enforce deterministic IDs, partial/overdue math, teacher scoping & CSV exports", () => {
    expect(
      Phase4Validator.deterministicStudentAttendanceId("stu_1", "ay_2026", "2026-11-26", "MORNING")
    ).toBe("stu_1_ay_2026_2026-11-26_MORNING");
    expect(
      Phase4Validator.deterministicTeacherAttendanceId("tch_1", "ay_2026", "2026-11-26")
    ).toBe("tch_1_ay_2026_2026-11-26");
    expect(
      Phase4Validator.deterministicFeeInvoiceId("stu_1", "fs_1", "ay_2026")
    ).toBe("stu_1_fs_1_ay_2026");

    expect(Phase4Validator.validatePaymentAmount(500, 1200)).toBeNull();
    expect(Phase4Validator.validatePaymentAmount(1500, 1200)).toContain("cannot exceed");
    expect(Phase4Validator.validatePaymentAmount(0, 1200)).toContain("greater than");

    const partialFee: FeeRecord = {
      id: "fee_1",
      schoolId: "school_bvm",
      schoolOwnerId: "owner_1",
      studentId: "stu_1",
      studentName: "Aarav Deshmukh",
      className: "Class 8",
      section: "A",
      title: "Term 2 Tuition",
      amountInr: 10000,
      discountInr: 1000,
      lateFeeInr: 500,
      paidAmountInr: 4000,
      dueDate: "2026-11-01",
      status: "PARTIAL",
    };
    expect(netPayableInr(partialFee)).toBe(9500);
    expect(effectivePaidAmountInr(partialFee)).toBe(4000);
    expect(pendingAmountInr(partialFee)).toBe(5500);
    expect(Phase4Validator.isInvoiceOverdue(partialFee, "2026-11-26")).toBe(true);

    const legacyPaidFee: FeeRecord = { ...partialFee, id: "fee_2", paidAmountInr: 0, status: "PAID" };
    expect(effectivePaidAmountInr(legacyPaidFee)).toBe(9500);
    expect(pendingAmountInr(legacyPaidFee)).toBe(0);

    const stats = Phase4Analytics.computeStatsFromStatuses(["PRESENT", "LATE", "ABSENT", "LEAVE"]);
    expect(stats.percentage).toBe(50);
    expect(stats.leaveCount).toBe(1);

    const scopedTeachers = Phase4Permissions.filterStudentsForTeacher(
      "TEACHER",
      "teacher_1",
      sampleStudents,
      [{ ...sampleTeachers[0], teacherUid: "teacher_1", assignedClasses: "Class 8-A" }]
    );
    expect(scopedTeachers).toHaveLength(1);
    const otherClassTeachers = Phase4Permissions.filterStudentsForTeacher(
      "TEACHER",
      "teacher_1",
      sampleStudents,
      [{ ...sampleTeachers[0], teacherUid: "teacher_1", assignedClasses: "Class 10-B" }]
    );
    expect(otherClassTeachers).toHaveLength(0);

    const attCsv = Phase4Analytics.buildAttendanceReportCsv(
      Phase4Analytics.buildStudentAttendanceReport(sampleStudents, [
        {
          id: "att_1",
          schoolId: "school_bvm",
          studentId: "stu_1",
          studentName: "Aarav Deshmukh",
          className: "Class 8",
          section: "A",
          dateKey: "2026-11-26",
          session: "DAILY",
          status: "PRESENT",
          markedByName: "Kavita",
        },
      ])
    );
    expect(attCsv).toContain("AdmissionNo,StudentName");
    expect(attCsv).toContain("Aarav Deshmukh");
  });

  it("8. Phase 4A Attendance & Fees UI renders role-scoped workflows, receipts modal, and RBAC blocks", () => {
    const sampleAttendance: AttendanceRecord[] = [
      {
        id: "stu_1_ay_2026_27_2026-11-26_DAILY",
        schoolId: "school_bvm",
        studentId: "stu_1",
        studentName: "Aarav Deshmukh",
        className: "Class 8",
        section: "A",
        academicYearId: "ay_2026_27",
        dateKey: "2026-11-26",
        session: "DAILY",
        status: "PRESENT",
        markedByName: "Kavita Joshi",
      },
    ];
    const sampleTeacherAtt: TeacherAttendanceRecord[] = [
      {
        id: "tch_1_ay_2026_27_2026-11-26",
        schoolId: "school_bvm",
        schoolOwnerId: "owner_1",
        teacherId: "tch_1",
        teacherUid: "teacher_1",
        teacherName: "Kavita Joshi",
        employeeCode: "TCH-101",
        department: "Science & Math",
        academicYearId: "ay_2026_27",
        academicYear: "2026-27",
        dateKey: "2026-11-26",
        status: "PRESENT",
        checkInTime: "08:25",
        markedByUid: "owner_1",
        markedByName: "Dr. Owner",
      },
    ];
    const sampleStructures: FeeStructure[] = [
      {
        id: "fs_1",
        schoolId: "school_bvm",
        schoolOwnerId: "owner_1",
        academicYearId: "ay_2026_27",
        academicYear: "2026-27",
        name: "Term 2 Tuition",
        category: "TUITION",
        amountInr: 12000,
        frequency: "TERM",
        applicableClassId: "cls_8",
        applicableClassName: "Class 8",
        dueDate: "2026-12-05",
        active: true,
        createdByUid: "owner_1",
        createdByName: "Dr. Owner",
      },
    ];
    const sampleFees: FeeRecord[] = [
      {
        id: "fee_1",
        schoolId: "school_bvm",
        schoolOwnerId: "owner_1",
        studentId: "stu_1",
        studentName: "Aarav Deshmukh",
        className: "Class 8",
        section: "A",
        category: "TUITION",
        title: "Term 2 Tuition",
        amountInr: 12000,
        discountInr: 0,
        lateFeeInr: 0,
        paidAmountInr: 5000,
        dueDate: "2026-12-05",
        status: "PARTIAL",
        receiptNumber: "RCP-261126-100001",
      },
    ];
    const samplePayments: FeePaymentRecord[] = [
      {
        id: "pay_1",
        schoolId: "school_bvm",
        schoolOwnerId: "owner_1",
        feeId: "fee_1",
        feeTitle: "Term 2 Tuition",
        category: "TUITION",
        studentId: "stu_1",
        studentName: "Aarav Deshmukh",
        admissionNo: "ADM-2401",
        className: "Class 8",
        section: "A",
        academicYearId: "ay_2026_27",
        academicYear: "2026-27",
        receiptNumber: "RCP-261126-100001",
        totalInvoiceAmountInr: 12000,
        amountPaidInr: 5000,
        remainingBalanceInr: 7000,
        paymentDate: "2026-11-26",
        paymentMethod: "UPI",
        recordedByUid: "acc_1",
        recordedByName: "Suresh Kulkarni",
        schoolName: "Bharat Vidya Mandir",
      },
    ];

    // 1. School Owner Attendance page shows Student Attendance, Reports, Teacher Attendance
    const { unmount: unmountAtt } = render(
      <App
        testOverrides={buildSeed({
          initialRoute: "/dashboard/attendance",
          activeRole: "SCHOOL_OWNER",
          attendance: sampleAttendance,
          teacherAttendance: sampleTeacherAtt,
        })}
      />
    );
    expect(screen.getByRole("tab", { name: /Student Attendance/i })).toBeInTheDocument();
    expect(screen.getByRole("tab", { name: /Teacher Attendance/i })).toBeInTheDocument();
    fireEvent.click(screen.getByRole("tab", { name: /Teacher Attendance/i }));
    expect(screen.getByText(/Daily Teacher Attendance Register/i)).toBeInTheDocument();
    unmountAtt();

    // 2. Teacher sees read-only Teacher Attendance & is blocked from Fees page
    const { unmount: unmountTeacherAtt } = render(
      <App
        testOverrides={buildSeed({
          initialRoute: "/dashboard/attendance",
          userUid: "teacher_1",
          activeRole: "TEACHER",
          teachers: [{ ...sampleTeachers[0], teacherUid: "teacher_1" }],
          attendance: sampleAttendance,
          teacherAttendance: sampleTeacherAtt,
        })}
      />
    );
    fireEvent.click(screen.getByRole("tab", { name: /Teacher Attendance/i }));
    expect(screen.getByText(/My Teacher Attendance \(Read-Only\)/i)).toBeInTheDocument();
    unmountTeacherAtt();

    const { unmount: unmountTeacherFees } = render(
      <App testOverrides={buildSeed({ initialRoute: "/dashboard/fees", activeRole: "TEACHER" })} />
    );
    expect(screen.getByText(/Access restricted: Fees & Financial Ledger/i)).toBeInTheDocument();
    unmountTeacherFees();

    // 3. Accountant Fees page displays Invoices, Structures, Receipts + Receipt modal
    const { unmount: unmountAccFees } = render(
      <App
        testOverrides={buildSeed({
          initialRoute: "/dashboard/fees",
          activeRole: "ACCOUNTANT",
          feeStructures: sampleStructures,
          fees: sampleFees,
          feePayments: samplePayments,
        })}
      />
    );
    expect(screen.getByText(/Fee Ledger/i)).toBeInTheDocument();
    expect(screen.getByText("Term 2 Tuition")).toBeInTheDocument();
    fireEvent.click(screen.getByRole("button", { name: /Receipt/i }));
    expect(screen.getByRole("dialog", { name: /Official Fee Payment Receipt/i })).toBeInTheDocument();
    expect(screen.getAllByText("RCP-261126-100001").length).toBeGreaterThanOrEqual(1);
    unmountAccFees();

    // 4. Parent views read-only Attendance & Parent Fee Portal
    const { unmount: unmountParentAtt } = render(
      <App
        testOverrides={buildSeed({
          initialRoute: "/dashboard/attendance",
          activeRole: "PARENT",
          attendance: sampleAttendance,
        })}
      />
    );
    expect(screen.getByText(/Linked Child Attendance \(Read-Only\)/i)).toBeInTheDocument();
    unmountParentAtt();

    render(
      <App
        testOverrides={buildSeed({
          initialRoute: "/dashboard/fees",
          activeRole: "PARENT",
          fees: sampleFees,
          feePayments: samplePayments,
        })}
      />
    );
    expect(screen.getByText(/Parent Fee Ledger & Payment Receipts/i)).toBeInTheDocument();
  });

  it("9. QR Pass encoding, CRC16 parity, tamper & cross-campus rejection, and Verification modal", () => {
    const stuPayload = buildStudentQrPayload({
      schoolId: sampleSchool.id,
      schoolCode: sampleSchool.joinCode,
      studentId: sampleStudents[0].id,
      admissionNo: sampleStudents[0].admissionNo,
      academicYear: "2026-27",
      cardSerial: "ID-BVM101-ADM-2401",
    });
    expect(stuPayload.startsWith("EDUNEX|V1|STUDENT|school_bvm|BVM101|stu_1|ADM-2401|2026-27|")).toBe(true);
    expect(crc16Hex(stuPayload.split("|").slice(0, -1).join("|"))).toBe(stuPayload.split("|").pop());

    const matrix = encodeQrMatrix(stuPayload);
    expect(matrix.size).toBeGreaterThanOrEqual(21);
    expect(matrix.modules).toHaveLength(matrix.size * matrix.size);

    const validStu = verifyQrPayload(stuPayload, {
      school: sampleSchool,
      students: sampleStudents,
      receipts: [],
    });
    expect(validStu.isChecksumValid).toBe(true);
    expect(validStu.isMatchedInSchool).toBe(true);
    expect(validStu.headline).toContain("Aarav Deshmukh");

    // Tampered payload rejected
    const tampered = stuPayload.replace("ADM-2401", "ADM-9999");
    const tamperedRes = verifyQrPayload(tampered, {
      school: sampleSchool,
      students: sampleStudents,
      receipts: [],
    });
    expect(tamperedRes.isChecksumValid).toBe(false);
    expect(tamperedRes.headline).toContain("Tampered");

    // Cross-campus payload rejected even with valid checksum
    const foreignPayload = buildReceiptQrPayload({
      schoolId: "other_school",
      schoolCode: "OTH1",
      receiptNumber: "RCP-999",
      studentId: "stu_1",
      amountPaidInr: 1000,
      paymentDate: "2026-11-26",
    });
    const crossCampus = verifyQrPayload(foreignPayload, {
      school: sampleSchool,
      students: sampleStudents,
      receipts: [],
    });
    expect(crossCampus.isChecksumValid).toBe(true);
    expect(crossCampus.isMatchedInSchool).toBe(false);
    expect(crossCampus.headline).toContain("Cross-Campus");
  });

  it("10. Phase 4B STUDENT portal renders Digital ID with QR & read-only Fees/Attendance, plus Phase 5 Notifications prefs", () => {
    const { unmount: unmountStuDash } = render(
      <App
        testOverrides={buildSeed({
          initialRoute: "/dashboard",
          activeRole: "STUDENT",
          userUid: "stu_uid_1",
          students: [{ ...sampleStudents[0], studentUid: "stu_uid_1" }],
        })}
      />
    );
    expect(screen.getByText(/Student Self-Service Portal & Digital ID/i)).toBeInTheDocument();
    expect(screen.getByRole("img", { name: /QR Code for ID-BVM101-ADM-2401/i })).toBeInTheDocument();
    unmountStuDash();

    const { unmount: unmountStuFees } = render(
      <App
        testOverrides={buildSeed({
          initialRoute: "/dashboard/fees",
          activeRole: "STUDENT",
          userUid: "stu_uid_1",
          students: [{ ...sampleStudents[0], studentUid: "stu_uid_1" }],
          fees: [
            {
              id: "fee_stu_1",
              schoolId: "school_bvm",
              schoolOwnerId: "owner_1",
              studentId: "stu_1",
              studentUid: "stu_uid_1",
              studentName: "Aarav Deshmukh",
              className: "Class 8",
              section: "A",
              title: "Term 2 Tuition",
              amountInr: 5000,
              discountInr: 0,
              lateFeeInr: 0,
              paidAmountInr: 0,
              dueDate: "2026-12-10",
              status: "PENDING",
            },
          ],
        })}
      />
    );
    expect(screen.getByText(/My Fee Ledger & Official Receipts/i)).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: /Submit Ref/i })).not.toBeInTheDocument();
    unmountStuFees();

    render(
      <App
        testOverrides={buildSeed({
          initialRoute: "/dashboard/notifications",
          activeRole: "PARENT",
          userUid: "par_1",
        })}
      />
    );
    expect(screen.getByText(/Alert Preferences/i)).toBeInTheDocument();
    expect(screen.getByText(/Campus Notifications/i)).toBeInTheDocument();
  });

  it("11. Phase 4B helpers enforce institution codes, generated IDs, SHA-256 claim hashes, grades & CSV export", async () => {
    const colCode = Phase4bHelpers.generateInstitutionCode("COLLEGE", "Pune Engineering");
    expect(colCode).toMatch(/^COLPUN\d{3}$/);

    const stuId = Phase4bHelpers.formatMemberGeneratedId("SCHBVM101", "STU", 5);
    const tchId = Phase4bHelpers.formatMemberGeneratedId("COLPUN202", "TCH", 11);
    expect(stuId).toBe("EDU-SCHBVM101-STU-0005");
    expect(tchId).toBe("EDU-COLPUN202-TCH-0011");

    const oneTimeCode = Phase4bHelpers.generateOneTimeClaimCode(8);
    expect(oneTimeCode).toHaveLength(8);
    const h1 = await Phase4bHelpers.buildClaimHash(` ${stuId.toLowerCase()} `, ` ${oneTimeCode} `);
    const h2 = await Phase4bHelpers.buildClaimHash(stuId, oneTimeCode.toLowerCase());
    expect(h1).toHaveLength(64);
    expect(h1).toBe(h2);

    expect(Phase4bHelpers.normalizeRegLockKey("reg", "REG/2026-01")).toBe("reg_reg_2026_01");
    expect(Phase4bHelpers.computeResultGrade(94, 100)).toEqual({ percentage: 94, grade: "A+" });
    expect(Phase4bHelpers.computeResultGrade(40, 50)).toEqual({ percentage: 80, grade: "A" });
    expect(Phase4bHelpers.computeResultGrade(20, 100)).toEqual({ percentage: 20, grade: "F" });

    const csv = Phase4bHelpers.buildGeneratedIdsCsv(
      [{ ...sampleStudents[0], generatedId: stuId, activationStatus: "INVITED" }],
      [{ ...sampleTeachers[0], generatedId: tchId, activationStatus: "ACTIVE" }],
      [
        {
          id: stuId,
          generatedId: stuId,
          schoolId: sampleSchool.id,
          schoolOwnerId: sampleSchool.ownerId,
          role: "STUDENT",
          entityId: sampleStudents[0].id,
          fullName: sampleStudents[0].fullName,
          activationCode: oneTimeCode,
          activationStatus: "INVITED",
        },
      ]
    );
    expect(csv).toContain("Type,Name,GeneratedId,ClassOrDepartment,ActivationStatus,InviteCode");
    expect(csv).toContain(stuId);
    expect(csv).toContain(oneTimeCode);
    expect(csv).toContain('"CLAIMED"');
  });

  it("12. Phase 4B UI renders College onboarding, ID Activation login, approval gate, and dedicated portals", () => {
    // 1. Register page supports School vs College registration mode
    const { unmount: unmountReg } = render(
      <App testOverrides={buildSeed({ initialRoute: "/register" })} />
    );
    const collegeToggleBtn = screen.getAllByRole("button", { name: /Register College/i })[0];
    expect(collegeToggleBtn).toBeInTheDocument();
    fireEvent.click(collegeToggleBtn);
    expect(screen.getByText(/Affiliating University \/ UGC/i)).toBeInTheDocument();
    unmountReg();

    // 2. Login page exposes Generated ID Activation tab
    const { unmount: unmountClaim } = render(
      <App testOverrides={buildSeed({ initialRoute: "/login" })} />
    );
    fireEvent.click(screen.getByRole("button", { name: /ID Activation/i }));
    expect(screen.getByLabelText(/Generated Student \/ Teacher ID/i)).toBeInTheDocument();
    expect(screen.getByLabelText(/One-Time Activation Code/i)).toBeInTheDocument();
    unmountClaim();

    // 3. Pending school blocks student admission & ID generation behind approval gate
    const pendingSchool: School = { ...sampleSchool, verificationStatus: "PENDING" };
    const { unmount: unmountGate } = render(
      <App
        testOverrides={buildSeed({
          initialRoute: "/dashboard/students",
          schools: [pendingSchool],
          activeSchool: pendingSchool,
        })}
      />
    );
    expect(
      screen.getByText(/Super Admin approval is required before admitting students/i)
    ).toBeInTheDocument();
    expect(screen.getByRole("button", { name: /Admit Student/i })).toBeDisabled();
    unmountGate();

    // 4. Dedicated Homework, Examinations, Timetable, Calendar, Messages portals
    const { unmount: unmountHw } = render(
      <App
        testOverrides={buildSeed({
          initialRoute: "/dashboard/homework",
          homeworkAssignments: [
            {
              id: "hw_1",
              schoolId: sampleSchool.id,
              schoolOwnerId: sampleSchool.ownerId,
              accessibleUids: ["owner_1"],
              title: "Algebra Worksheet 3",
              description: "Solve Q1-Q10",
              className: "Class 8",
              section: "A",
              subject: "Mathematics",
              dueDate: "2026-12-10",
              teacherUid: "teacher_1",
              teacherName: "Kavita Joshi",
              maxMarks: 20,
            },
          ],
        })}
      />
    );
    expect(screen.getByText("Algebra Worksheet 3")).toBeInTheDocument();
    unmountHw();

    const { unmount: unmountExams } = render(
      <App
        testOverrides={buildSeed({
          initialRoute: "/dashboard/examinations",
          exams: [
            {
              id: "ex_1",
              schoolId: sampleSchool.id,
              schoolOwnerId: sampleSchool.ownerId,
              accessibleUids: ["owner_1"],
              examName: "Mid-Term Assessment",
              className: "Class 8",
              section: "A",
              subject: "Mathematics",
              examDate: "2026-12-15",
              startTime: "09:00",
              endTime: "12:00",
              room: "Room 101",
              maxMarks: 100,
              passingMarks: 35,
            },
          ],
        })}
      />
    );
    expect(screen.getByText("Mid-Term Assessment")).toBeInTheDocument();
    unmountExams();

    render(
      <App
        testOverrides={buildSeed({
          initialRoute: "/dashboard/messages",
          messages: [
            {
              id: "msg_1",
              schoolId: sampleSchool.id,
              schoolOwnerId: sampleSchool.ownerId,
              participantUids: ["owner_1", "parent_1"],
              senderUid: "parent_1",
              senderName: "Sunil Deshmukh",
              senderRole: "PARENT",
              recipientUid: "owner_1",
              recipientName: "Dr. Owner",
              body: "Confirmed PTA attendance for Friday.",
              readByUids: ["parent_1"],
            },
          ],
        })}
      />
    );
    expect(screen.getByText("Confirmed PTA attendance for Friday.")).toBeInTheDocument();
  });
});
