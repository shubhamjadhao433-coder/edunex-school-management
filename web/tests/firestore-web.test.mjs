import { initializeTestEnvironment, assertFails, assertSucceeds } from "@firebase/rules-unit-testing";
import { test, before, after, beforeEach } from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const RULES_PATH = path.resolve(__dirname, "../../firestore.rules");
const PROJECT_ID = process.env.GCP_PROJECT || "gen-lang-client-0899325634";
const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = Number.parseInt(emulatorPortStr || "8085", 10);

const OWNER_A = "owner_school_a";
const OWNER_B = "owner_school_b";
const TEACHER_A = "teacher_school_a";
const PARENT_A = "parent_school_a";
const SUPER_EMAIL = "shubhamjadhao433@gmail.com";

let testEnv;

before(async () => {
  const rules = fs.readFileSync(RULES_PATH, "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

const past = (ms = 5000) => new Date(Date.now() - ms);

function schoolDoc(ownerId, joinCode, memberUids) {
  const ts = past(10000);
  return {
    ownerId,
    ownerName: "Principal Owner",
    ownerEmail: "owner@school.edu.in",
    schoolName: `School ${joinCode}`,
    schoolType: "K-12",
    registrationNumber: `REG-${joinCode}`,
    affiliationBoard: "CBSE",
    studentStrength: 600,
    address: "10 Civil Lines",
    district: "Nagpur",
    city: "Nagpur",
    state: "Maharashtra",
    pinCode: "440001",
    principalName: "Dr. Principal",
    contactPhone: "+919876543210",
    contactEmail: "contact@school.edu.in",
    verificationDocName: "affiliation.pdf",
    dpdpConsentAccepted: true,
    joinCode,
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
    memberUids,
    createdAt: ts,
    updatedAt: ts,
  };
}

async function seedTwoSchools() {
  const ts = past(10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("schools").doc("school_a").set(schoolDoc(OWNER_A, "SCHA101", [OWNER_A, TEACHER_A, PARENT_A]));
    await db.collection("schools").doc("school_b").set(schoolDoc(OWNER_B, "SCHB202", [OWNER_B]));

    await db.collection("schools").doc("school_a").collection("members").doc(TEACHER_A).set({
      schoolId: "school_a",
      schoolOwnerId: OWNER_A,
      memberUid: TEACHER_A,
      displayName: "Teacher A",
      email: "teacher@a.in",
      role: "TEACHER",
      status: "ACTIVE",
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("schools").doc("school_a").collection("members").doc(PARENT_A).set({
      schoolId: "school_a",
      schoolOwnerId: OWNER_A,
      memberUid: PARENT_A,
      displayName: "Parent A",
      email: "parent@a.in",
      role: "PARENT",
      status: "ACTIVE",
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("schools").doc("school_b").collection("students").doc("stu_b1").set({
      schoolId: "school_b",
      schoolOwnerId: OWNER_B,
      accessibleUids: [OWNER_B],
      admissionNo: "ADM-B1",
      fullName: "Student Beta",
      className: "Class 9",
      section: "A",
      rollNumber: 1,
      parentName: "Parent Beta",
      parentPhone: "9811112222",
      archived: false,
      status: "ACTIVE",
      createdAt: ts,
      updatedAt: ts,
    });
  });
}

test("Web Firestore Connection & Auth Enforcement: unauthenticated access denied; School Owner writes students/teachers/staff", async () => {
  await seedTwoSchools();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("schools").doc("school_a").get());
  await assertFails(unauthDb.collection("schools").doc("school_a").collection("students").get());

  const ownerADb = testEnv.authenticatedContext(OWNER_A, { email: "owner@a.in", email_verified: true }).firestore();
  const ts = past(4000);
  await assertSucceeds(
    ownerADb.collection("schools").doc("school_a").collection("students").doc("stu_a1").set({
      schoolId: "school_a",
      schoolOwnerId: OWNER_A,
      accessibleUids: [OWNER_A, TEACHER_A],
      admissionNo: "ADM-A1",
      fullName: "Aarav Deshmukh",
      className: "Class 8",
      section: "A",
      rollNumber: 1,
      parentName: "Sunil Deshmukh",
      parentPhone: "9823011223",
      parentUids: [PARENT_A],
      archived: false,
      status: "ACTIVE",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  const snap = await assertSucceeds(ownerADb.collection("schools").doc("school_a").collection("students").doc("stu_a1").get());
  assert.equal(snap.data().fullName, "Aarav Deshmukh");
});

test("Role-Based Access Control: Teacher & Parent blocked from medical notes, salary compensation, and parent self-linking", async () => {
  await seedTwoSchools();
  const ts = past(3000);
  const ownerADb = testEnv.authenticatedContext(OWNER_A, { email: "owner@a.in", email_verified: true }).firestore();
  const teacherDb = testEnv.authenticatedContext(TEACHER_A, { email: "teacher@a.in", email_verified: true }).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_A, { email: "parent@a.in", email_verified: true }).firestore();

  // Owner writes sensitive medical note & HR salary
  await assertSucceeds(
    ownerADb.collection("schools").doc("school_a").collection("student_medical_notes").doc("stu_a1").set({
      schoolId: "school_a",
      schoolOwnerId: OWNER_A,
      studentId: "stu_a1",
      studentName: "Aarav",
      allergies: "Peanuts",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    ownerADb.collection("schools").doc("school_a").collection("staff_hr_compensation").doc("tch_1").set({
      schoolId: "school_a",
      schoolOwnerId: OWNER_A,
      personId: "tch_1",
      monthlySalaryInr: 42000,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Teacher & Parent cannot read or write medical notes or salary docs
  await assertFails(teacherDb.collection("schools").doc("school_a").collection("student_medical_notes").doc("stu_a1").get());
  await assertFails(parentDb.collection("schools").doc("school_a").collection("student_medical_notes").doc("stu_a1").get());
  await assertFails(teacherDb.collection("schools").doc("school_a").collection("staff_hr_compensation").doc("tch_1").get());
  await assertFails(
    parentDb.collection("schools").doc("school_a").collection("parent_students").doc("self_link").set({
      schoolId: "school_a",
      schoolOwnerId: OWNER_A,
      studentId: "stu_a1",
      parentUid: PARENT_A,
      status: "VERIFIED",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Cross-School Isolation: School A owner/teacher/parent cannot read or write School B records; Super Admin verified token works", async () => {
  await seedTwoSchools();
  const ownerADb = testEnv.authenticatedContext(OWNER_A, { email: "owner@a.in", email_verified: true }).firestore();
  const teacherADb = testEnv.authenticatedContext(TEACHER_A, { email: "teacher@a.in", email_verified: true }).firestore();
  const superDb = testEnv.authenticatedContext("super_1", { email: SUPER_EMAIL, email_verified: true }).firestore();

  await assertFails(ownerADb.collection("schools").doc("school_b").get());
  await assertFails(ownerADb.collection("schools").doc("school_b").collection("students").doc("stu_b1").get());
  await assertFails(teacherADb.collection("schools").doc("school_b").collection("students").get());
  await assertFails(
    ownerADb.collection("schools").doc("school_b").collection("classes").doc("cls_x").set({
      schoolId: "school_b",
      schoolOwnerId: OWNER_A,
      name: "Class X",
      createdAt: past(),
      updatedAt: past(),
    })
  );

  // Verified Super Admin can inspect platform analytics
  await assertSucceeds(superDb.collection("schools").get());
});

test("Phase 4A Web SDK Rules: Batch Student Attendance, Teacher Attendance RBAC, Partial Fees & Immutable Receipts", async () => {
  await seedTwoSchools();
  const ACCOUNTANT_A = "accountant_school_a";
  const ts = past(5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("schools").doc("school_a").update({
      memberUids: [OWNER_A, TEACHER_A, PARENT_A, ACCOUNTANT_A],
    });
    await db.collection("schools").doc("school_a").collection("members").doc(ACCOUNTANT_A).set({
      schoolId: "school_a",
      schoolOwnerId: OWNER_A,
      memberUid: ACCOUNTANT_A,
      displayName: "Accountant A",
      email: "acc@a.in",
      role: "ACCOUNTANT",
      status: "ACTIVE",
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const ownerDb = testEnv.authenticatedContext(OWNER_A, { email: "owner@a.in", email_verified: true }).firestore();
  const teacherDb = testEnv.authenticatedContext(TEACHER_A, { email: "teacher@a.in", email_verified: true }).firestore();
  const accDb = testEnv.authenticatedContext(ACCOUNTANT_A, { email: "acc@a.in", email_verified: true }).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_A, { email: "parent@a.in", email_verified: true }).firestore();

  // Teacher marks student attendance with LEAVE & MORNING session
  await assertSucceeds(
    teacherDb.collection("schools").doc("school_a").collection("attendance").doc("stu_a1_ay2026_2026-11-26_MORNING").set({
      schoolId: "school_a",
      schoolOwnerId: OWNER_A,
      accessibleUids: [OWNER_A, TEACHER_A],
      parentUid: PARENT_A,
      parentUids: [PARENT_A],
      studentId: "stu_a1",
      studentName: "Aarav Deshmukh",
      className: "Class 8",
      section: "A",
      dateKey: "2026-11-26",
      session: "MORNING",
      status: "LEAVE",
      markedByUid: TEACHER_A,
      markedByName: "Teacher A",
      markedByRole: "TEACHER",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Owner marks teacher attendance; Teacher reads own only and cannot update
  await assertSucceeds(
    ownerDb.collection("schools").doc("school_a").collection("teacher_attendance").doc("tch_a_2026-11-26").set({
      schoolId: "school_a",
      schoolOwnerId: OWNER_A,
      teacherId: "tch_a",
      teacherUid: TEACHER_A,
      teacherName: "Teacher A",
      dateKey: "2026-11-26",
      status: "PRESENT",
      checkInTime: "08:20",
      markedByUid: OWNER_A,
      markedByName: "Owner A",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    teacherDb.collection("schools").doc("school_a").collection("teacher_attendance").doc("tch_a_2026-11-26").get()
  );
  await assertFails(
    teacherDb.collection("schools").doc("school_a").collection("teacher_attendance").doc("tch_a_2026-11-26").update({
      status: "LATE",
      updatedAt: past(1000),
    })
  );

  // Accountant creates fee structure, invoice, partial payment & immutable receipt
  await assertSucceeds(
    accDb.collection("schools").doc("school_a").collection("fee_structures").doc("fs_1").set({
      schoolId: "school_a",
      schoolOwnerId: OWNER_A,
      academicYearId: "ay_2026",
      academicYear: "2026-27",
      name: "Lab Fee",
      category: "LAB",
      amountInr: 3000,
      frequency: "TERM",
      applicableClassId: "cls_8",
      applicableClassName: "Class 8",
      active: true,
      createdByUid: ACCOUNTANT_A,
      createdByName: "Accountant A",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    accDb.collection("schools").doc("school_a").collection("fees").doc("fee_a1").set({
      schoolId: "school_a",
      schoolOwnerId: OWNER_A,
      accessibleUids: [OWNER_A, ACCOUNTANT_A],
      parentUid: PARENT_A,
      parentUids: [PARENT_A],
      studentId: "stu_a1",
      studentName: "Aarav Deshmukh",
      className: "Class 8",
      section: "A",
      title: "Lab Fee",
      amountInr: 3000,
      discountInr: 0,
      lateFeeInr: 0,
      paidAmountInr: 1500,
      dueDate: "2026-12-10",
      status: "PARTIAL",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    accDb.collection("schools").doc("school_a").collection("fee_payments").doc("pay_a1").set({
      schoolId: "school_a",
      schoolOwnerId: OWNER_A,
      accessibleUids: [OWNER_A, ACCOUNTANT_A],
      parentUid: PARENT_A,
      parentUids: [PARENT_A],
      feeId: "fee_a1",
      feeTitle: "Lab Fee",
      studentId: "stu_a1",
      studentName: "Aarav Deshmukh",
      className: "Class 8",
      receiptNumber: "RCP-261126-222222",
      totalInvoiceAmountInr: 3000,
      amountPaidInr: 1500,
      remainingBalanceInr: 1500,
      paymentDate: "2026-11-26",
      paymentMethod: "UPI",
      recordedByUid: ACCOUNTANT_A,
      recordedByName: "Accountant A",
      schoolName: "School SCHA101",
      createdAt: ts,
    })
  );

  // Parent reads linked attendance, fee & receipt; cannot mutate fee_payments
  await assertSucceeds(parentDb.collection("schools").doc("school_a").collection("attendance").doc("stu_a1_ay2026_2026-11-26_MORNING").get());
  await assertSucceeds(parentDb.collection("schools").doc("school_a").collection("fees").doc("fee_a1").get());
  await assertSucceeds(parentDb.collection("schools").doc("school_a").collection("fee_payments").doc("pay_a1").get());
  await assertFails(accDb.collection("schools").doc("school_a").collection("fee_payments").doc("pay_a1").update({ amountPaidInr: 2000 }));
});

test("Phase 4B & 5 Web SDK Rules: STUDENT self-isolation, /admins/{uid} Super Admin, targeted notifications", async () => {
  await seedTwoSchools();
  const STUDENT_A = "student_school_a";
  const STUDENT_B = "student_school_a_other";
  const ADMIN_DOC_UID = "ops_admin_uid";
  const ts = past(5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("admins").doc(ADMIN_DOC_UID).set({ email: "ops@edunex.in", active: true, createdAt: ts });
    await db.collection("schools").doc("school_a").update({
      memberUids: [OWNER_A, TEACHER_A, PARENT_A, STUDENT_A, STUDENT_B],
    });
    await db.collection("schools").doc("school_a").collection("members").doc(STUDENT_A).set({
      schoolId: "school_a", schoolOwnerId: OWNER_A, memberUid: STUDENT_A,
      displayName: "Student One", email: "s1@a.in", role: "STUDENT", status: "ACTIVE",
      credentialId: "ADM-A1", createdAt: ts, updatedAt: ts,
    });
    await db.collection("schools").doc("school_a").collection("members").doc(STUDENT_B).set({
      schoolId: "school_a", schoolOwnerId: OWNER_A, memberUid: STUDENT_B,
      displayName: "Student Two", email: "s2@a.in", role: "STUDENT", status: "ACTIVE",
      credentialId: "ADM-A2", createdAt: ts, updatedAt: ts,
    });
  });

  const ownerDb = testEnv.authenticatedContext(OWNER_A, { email: "owner@a.in", email_verified: true }).firestore();
  const stuADb = testEnv.authenticatedContext(STUDENT_A, { email: "s1@a.in", email_verified: true }).firestore();
  const stuBDb = testEnv.authenticatedContext(STUDENT_B, { email: "s2@a.in", email_verified: true }).firestore();
  const adminDocDb = testEnv.authenticatedContext(ADMIN_DOC_UID, { email: "ops@edunex.in", email_verified: true }).firestore();

  await assertSucceeds(adminDocDb.collection("schools").get());
  await assertSucceeds(
    ownerDb.collection("schools").doc("school_a").collection("students").doc("stu_a1").set({
      schoolId: "school_a", schoolOwnerId: OWNER_A, accessibleUids: [OWNER_A, STUDENT_A], studentUid: STUDENT_A,
      admissionNo: "ADM-A1", fullName: "Student One", className: "Class 8", section: "A",
      rollNumber: 1, parentName: "Parent A", parentPhone: "9823011223",
      archived: false, status: "ACTIVE", createdAt: ts, updatedAt: ts,
    })
  );
  await assertSucceeds(
    ownerDb.collection("schools").doc("school_a").collection("notifications").doc("n_stu_a").set({
      schoolId: "school_a", schoolOwnerId: OWNER_A, accessibleUids: [OWNER_A, STUDENT_A],
      targetUids: [STUDENT_A], readByUids: [], dedupKey: "att_stu_a1", deepLinkSection: "ATTENDANCE",
      title: "Marked Present", message: "Present today", category: "ATTENDANCE", targetRole: "STUDENT",
      senderName: "Owner", createdAt: ts, updatedAt: ts,
    })
  );

  await assertSucceeds(stuADb.collection("schools").doc("school_a").collection("students").doc("stu_a1").get());
  await assertFails(stuBDb.collection("schools").doc("school_a").collection("students").doc("stu_a1").get());
  await assertSucceeds(stuADb.collection("schools").doc("school_a").collection("notifications").doc("n_stu_a").get());
  await assertFails(stuBDb.collection("schools").doc("school_a").collection("notifications").doc("n_stu_a").get());
  await assertSucceeds(
    stuADb.collection("schools").doc("school_a").collection("notifications").doc("n_stu_a").update({
      readByUids: [STUDENT_A], updatedAt: past(1000),
    })
  );
});


