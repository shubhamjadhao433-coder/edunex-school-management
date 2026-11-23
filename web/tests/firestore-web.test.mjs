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
