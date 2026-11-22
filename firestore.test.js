const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const OWNER_UID = "school_owner_1";
const OTHER_UID = "other_school_owner_2";
const STAFF_UID = "teacher_staff_3";
const SUPER_ADMIN_EMAIL = "shubhamjadhao433@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function pastDate(msOffset = 5000) {
  return new Date(Date.now() - msOffset);
}

function buildSchoolPayload(ownerUid, overrides = {}) {
  const created = pastDate(10000);
  return {
    ownerId: ownerUid,
    ownerName: "Dr. Owner",
    ownerEmail: "owner@bvm.edu.in",
    schoolName: "Bharat Vidya Mandir",
    schoolLogoName: "bvm_crest.png",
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
    verificationDocName: "cbse_affiliation_cert.jpg",
    dpdpConsentAccepted: true,
    joinCode: "BVM101",
    subscriptionPlanId: "plan_standard",
    subscriptionPlan: "STANDARD",
    billingCycle: "MONTHLY",
    monthlyPriceInr: 1999,
    subscriptionStatus: "TRIAL",
    verificationStatus: "PENDING",
    academicYear: "2026-27",
    workingDays: "Mon-Sat",
    timeZone: "Asia/Kolkata",
    notificationsEnabled: true,
    memberUids: [ownerUid],
    createdAt: created,
    updatedAt: created,
    ...overrides,
  };
}

async function seedSchool(schoolId = "school_alpha", ownerUid = OWNER_UID, members = [OWNER_UID]) {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("schools").doc(schoolId).set(
      buildSchoolPayload(ownerUid, { memberUids: members })
    );
  });
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("schools").get());
  await assertFails(unauthDb.collection("subscription_plans").where("active", "==", true).get());
  await assertFails(unauthDb.collection("users").doc(OWNER_UID).get());
  await assertFails(unauthDb.collectionGroup("students").get());
  await assertFails(
    unauthDb.collection("schools").doc("school_1").collection("students").get()
  );
});

test("Configurable subscription plans: only Super Admin can create/edit; users can list active plans", async () => {
  const superDb = testEnv.authenticatedContext("super_uid", {
    email: SUPER_ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, {
    email: "owner@bvm.edu.in",
    email_verified: true,
  }).firestore();
  const created = pastDate(10000);

  await assertFails(
    ownerDb.collection("subscription_plans").doc("plan_basic").set({
      code: "BASIC",
      nameEn: "Basic",
      nameHi: "बेसिक",
      monthlyPriceInr: 999,
      annualPriceInr: 9990,
      maxStudents: 300,
      maxStaff: 30,
      featuresSummaryEn: "Core students & attendance",
      featuresSummaryHi: "छात्र और उपस्थिति",
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    superDb.collection("subscription_plans").doc("plan_standard").set({
      code: "STANDARD",
      nameEn: "Standard",
      nameHi: "स्टैंडर्ड",
      monthlyPriceInr: 1999,
      annualPriceInr: 19990,
      maxStudents: 1200,
      maxStaff: 120,
      featuresSummaryEn: "Fees, attendance & parent portal",
      featuresSummaryHi: "फीस, उपस्थिति और अभिभावक पोर्टल",
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    superDb.collection("subscription_plans").doc("plan_legacy").set({
      code: "LEGACY",
      nameEn: "Legacy",
      nameHi: "लीगेसी",
      monthlyPriceInr: 499,
      annualPriceInr: 4990,
      maxStudents: 100,
      maxStaff: 10,
      featuresSummaryEn: "Archived plan",
      featuresSummaryHi: "पुराना प्लान",
      active: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  const activeSnap = await assertSucceeds(
    ownerDb.collection("subscription_plans").where("active", "==", true).get()
  );
  if (activeSnap.size !== 1) {
    throw new Error(`Expected 1 active plan, got ${activeSnap.size}`);
  }
  await assertFails(ownerDb.collection("subscription_plans").get());
});

test("School verification workflow, MORE_INFO_REQUIRED, locked sensitive fields, and audit logs", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, {
    email: "owner@bvm.edu.in",
    email_verified: true,
  }).firestore();
  const superAdminDb = testEnv.authenticatedContext("super_uid", {
    email: SUPER_ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const created = pastDate(10000);

  // Batch create school + join code + owner membership atomically
  const schoolRef = ownerDb.collection("schools").doc("school_bvm");
  const codeRef = ownerDb.collection("school_codes").doc("BVM2026");
  const ownerMemberRef = schoolRef.collection("members").doc(OWNER_UID);

  const batch = ownerDb.batch();
  batch.set(schoolRef, buildSchoolPayload(OWNER_UID, { joinCode: "BVM2026" }));
  batch.set(codeRef, {
    schoolId: "school_bvm",
    schoolName: "Bharat Vidya Mandir",
    ownerId: OWNER_UID,
    createdAt: created,
  });
  batch.set(ownerMemberRef, {
    schoolId: "school_bvm",
    schoolOwnerId: OWNER_UID,
    memberUid: OWNER_UID,
    displayName: "School Owner",
    email: "owner@bvm.edu.in",
    role: "SCHOOL_OWNER",
    status: "ACTIVE",
    createdAt: created,
    updatedAt: created,
  });
  await assertSucceeds(batch.commit());

  // School Owner CAN update settings (academicYear, workingDays, timeZone, principalName)
  await assertSucceeds(
    ownerDb.collection("schools").doc("school_bvm").update({
      academicYear: "2027-28",
      workingDays: "Mon-Fri",
      timeZone: "Asia/Kolkata",
      notificationsEnabled: false,
      updatedAt: pastDate(3000),
    })
  );

  // School Owner CANNOT mutate sensitive verification fields directly
  await assertFails(
    ownerDb.collection("schools").doc("school_bvm").update({
      registrationNumber: "HACKED-REG",
      updatedAt: pastDate(2500),
    })
  );
  await assertFails(
    ownerDb.collection("schools").doc("school_bvm").update({
      verificationStatus: "APPROVED",
      updatedAt: pastDate(2000),
    })
  );

  // Super Admin moves to MORE_INFO_REQUIRED with internal reviewNotes & infoRequestMessage
  await assertSucceeds(
    superAdminDb.collection("schools").doc("school_bvm").update({
      verificationStatus: "MORE_INFO_REQUIRED",
      infoRequestMessage: "Upload clearer CBSE affiliation stamp",
      reviewNotes: "First page blurry",
      updatedAt: pastDate(1500),
    })
  );

  // Owner CAN respond to MORE_INFO_REQUIRED by submitting updated verificationDocName -> UNDER_REVIEW
  await assertSucceeds(
    ownerDb.collection("schools").doc("school_bvm").update({
      verificationDocName: "cbse_stamp_hd.jpg",
      verificationStatus: "UNDER_REVIEW",
      updatedAt: pastDate(1000),
    })
  );

  // Super Admin approves and activates school + writes detailed audit log
  await assertSucceeds(
    superAdminDb.collection("schools").doc("school_bvm").update({
      verificationStatus: "APPROVED",
      subscriptionStatus: "ACTIVE",
      updatedAt: pastDate(500),
    })
  );
  await assertSucceeds(
    superAdminDb.collection("audit_logs").doc("audit_approve_1").set({
      actorUid: "super_uid",
      actorName: "Super Admin",
      schoolId: "school_bvm",
      schoolOwnerId: OWNER_UID,
      schoolName: "Bharat Vidya Mandir",
      action: "VERIFICATION_APPROVED",
      details: "Approved school registration after clear CBSE stamp review",
      reason: "Verified CBSE certificate",
      previousStatus: "UNDER_REVIEW",
      newStatus: "APPROVED",
      createdAt: pastDate(400),
    })
  );
  // Audit logs remain strictly immutable
  await assertFails(
    superAdminDb.collection("audit_logs").doc("audit_approve_1").update({ reason: "edited" })
  );
});

test("Multi-tenant school isolation, collectionGroup Super Admin guard, and support ticket lifecycle", async () => {
  await seedSchool("school_alpha", OWNER_UID, [OWNER_UID, STAFF_UID]);
  await seedSchool("school_beta", OTHER_UID, [OTHER_UID]);

  const ownerDb = testEnv.authenticatedContext(OWNER_UID, {
    email: "owner@alpha.edu.in",
    email_verified: true,
  }).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID, {
    email: "other@beta.edu.in",
    email_verified: true,
  }).firestore();
  const superDb = testEnv.authenticatedContext("super_uid", {
    email: SUPER_ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    ownerDb.collection("schools").doc("school_alpha").collection("students").doc("stu_1").set({
      schoolId: "school_alpha",
      schoolOwnerId: OWNER_UID,
      accessibleUids: [OWNER_UID, STAFF_UID],
      admissionNo: "ADM-01",
      fullName: "Rohan Verma",
      className: "Class 8",
      section: "A",
      rollNumber: 12,
      parentName: "Rajesh Verma",
      parentPhone: "9811122233",
      status: "ACTIVE",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Non-Super-Admin CANNOT perform platform-wide collectionGroup queries
  await assertFails(ownerDb.collectionGroup("students").get());
  await assertFails(otherDb.collectionGroup("fees").get());

  // Super Admin CAN query collectionGroup for real platform KPI counts
  const platformStudents = await assertSucceeds(superDb.collectionGroup("students").get());
  if (platformStudents.size !== 1) {
    throw new Error(`Expected 1 platform student, got ${platformStudents.size}`);
  }

  // Cross-school isolation
  const crossSnap = await assertSucceeds(
    otherDb
      .collection("schools")
      .doc("school_alpha")
      .collection("students")
      .where("accessibleUids", "array-contains", OTHER_UID)
      .get()
  );
  if (crossSnap.size !== 0) {
    throw new Error("Cross-tenant isolation breach");
  }
  await assertFails(otherDb.collection("schools").doc("school_alpha").collection("students").doc("stu_1").get());

  // Support Ticket 5-state lifecycle + assignment + internalNotes + resolvedAt
  await assertSucceeds(
    ownerDb.collection("support_tickets").doc("tkt_1").set({
      userId: OWNER_UID,
      schoolId: "school_alpha",
      schoolName: "Bharat Vidya Mandir",
      subject: "Need bulk admission import",
      description: "Looking for CSV guidance",
      status: "OPEN",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Normal user cannot resolve or assign their own ticket
  await assertFails(
    ownerDb.collection("support_tickets").doc("tkt_1").update({
      status: "RESOLVED",
      updatedAt: pastDate(1000),
    })
  );

  await assertSucceeds(
    superDb.collection("support_tickets").doc("tkt_1").update({
      status: "IN_PROGRESS",
      assignedTo: "Priya (Tier-2 Support)",
      internalNotes: "Checking CSV template",
      updatedAt: pastDate(900),
    })
  );

  await assertSucceeds(
    superDb.collection("support_tickets").doc("tkt_1").update({
      status: "RESOLVED",
      resolvedAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );
});

test("Multi-tenant school credential registration enforces pending status and blocks self-promotion", async () => {
  await seedSchool("school_alpha", OWNER_UID, [OWNER_UID]);
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, {
    email: "owner@alpha.edu.in",
    email_verified: true,
  }).firestore();
  const staffDb = testEnv.authenticatedContext(STAFF_UID, {
    email: "ananya.sharma@alpha.edu.in",
    email_verified: true,
  }).firestore();
  const created = pastDate(8000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("school_codes").doc("ALP101").set({
      schoolId: "school_alpha",
      schoolName: "Bharat Vidya Mandir",
      ownerId: OWNER_UID,
      createdAt: created,
    });
  });

  // Staff resolves join code and adds self to school memberUids + PENDING membership with school credentialId
  const codeSnap = await assertSucceeds(staffDb.collection("school_codes").doc("ALP101").get());
  if (!codeSnap.exists) throw new Error("Expected join code ALP101 to exist");

  await assertSucceeds(
    staffDb.collection("schools").doc("school_alpha").update({
      memberUids: [OWNER_UID, STAFF_UID],
      updatedAt: pastDate(4000),
    })
  );
  await assertSucceeds(
    staffDb.collection("schools").doc("school_alpha").collection("members").doc(STAFF_UID).set({
      schoolId: "school_alpha",
      schoolOwnerId: OWNER_UID,
      memberUid: STAFF_UID,
      displayName: "Ananya Sharma",
      email: "ananya.sharma@alpha.edu.in",
      role: "TEACHER",
      status: "PENDING",
      credentialId: "EMP-104",
      contactPhone: "+919876543211",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Staff CANNOT self-approve to ACTIVE or escalate role to SCHOOL_ADMIN
  await assertFails(
    staffDb.collection("schools").doc("school_alpha").collection("members").doc(STAFF_UID).update({
      status: "ACTIVE",
      updatedAt: pastDate(2000),
    })
  );
  await assertFails(
    staffDb.collection("schools").doc("school_alpha").collection("members").doc(STAFF_UID).update({
      role: "SCHOOL_ADMIN",
      updatedAt: pastDate(2000),
    })
  );

  // Staff CAN update their own credentialId/phone safely
  await assertSucceeds(
    staffDb.collection("schools").doc("school_alpha").collection("members").doc(STAFF_UID).update({
      credentialId: "EMP-105",
      updatedAt: pastDate(1500),
    })
  );

  // School Owner CAN approve the staff member
  await assertSucceeds(
    ownerDb.collection("schools").doc("school_alpha").collection("members").doc(STAFF_UID).update({
      status: "ACTIVE",
      updatedAt: pastDate(1000),
    })
  );
});
