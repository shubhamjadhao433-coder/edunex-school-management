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

test("Phase 3: Medical notes, HR salary privacy, restricted docs, and cross-school isolation", async () => {
  const TEACHER_UID = "teacher_alpha_1";
  const ACCOUNTANT_UID = "accountant_alpha_1";
  const PARENT_UID = "parent_alpha_1";
  await seedSchool("school_alpha", OWNER_UID, [OWNER_UID, TEACHER_UID, ACCOUNTANT_UID, PARENT_UID]);
  await seedSchool("school_beta", OTHER_UID, [OTHER_UID]);

  const created = pastDate(10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const alphaRef = db.collection("schools").doc("school_alpha");
    await alphaRef.collection("members").doc(TEACHER_UID).set({
      schoolId: "school_alpha", schoolOwnerId: OWNER_UID, memberUid: TEACHER_UID,
      displayName: "Kavita Teacher", email: "kavita@alpha.edu.in", role: "TEACHER", status: "ACTIVE",
      createdAt: created, updatedAt: created,
    });
    await alphaRef.collection("members").doc(ACCOUNTANT_UID).set({
      schoolId: "school_alpha", schoolOwnerId: OWNER_UID, memberUid: ACCOUNTANT_UID,
      displayName: "Ramesh Accountant", email: "ramesh@alpha.edu.in", role: "ACCOUNTANT", status: "ACTIVE",
      createdAt: created, updatedAt: created,
    });
    await alphaRef.collection("members").doc(PARENT_UID).set({
      schoolId: "school_alpha", schoolOwnerId: OWNER_UID, memberUid: PARENT_UID,
      displayName: "Sunil Parent", email: "sunil@alpha.edu.in", role: "PARENT", status: "ACTIVE",
      createdAt: created, updatedAt: created,
    });
  });

  const ownerDb = testEnv.authenticatedContext(OWNER_UID, { email: "owner@alpha.edu.in", email_verified: true }).firestore();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID, { email: "kavita@alpha.edu.in", email_verified: true }).firestore();
  const accountantDb = testEnv.authenticatedContext(ACCOUNTANT_UID, { email: "ramesh@alpha.edu.in", email_verified: true }).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID, { email: "sunil@alpha.edu.in", email_verified: true }).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID, { email: "other@beta.edu.in", email_verified: true }).firestore();

  const alphaOwnerRef = ownerDb.collection("schools").doc("school_alpha");

  // 1. Owner creates student, restricted medical note, teacher, staff, HR compensation & restricted document
  await assertSucceeds(alphaOwnerRef.collection("students").doc("stu_1").set({
    schoolId: "school_alpha", schoolOwnerId: OWNER_UID, accessibleUids: [OWNER_UID, TEACHER_UID],
    admissionNo: "ADM-301", fullName: "Aarav Deshmukh", className: "Class 8", section: "A",
    rollNumber: 1, parentName: "Sunil Deshmukh", parentPhone: "+919823011223",
    status: "ACTIVE", archived: false, createdAt: created, updatedAt: created,
  }));

  await assertSucceeds(alphaOwnerRef.collection("student_medical_notes").doc("stu_1").set({
    schoolId: "school_alpha", schoolOwnerId: OWNER_UID, studentId: "stu_1",
    studentName: "Aarav Deshmukh", allergies: "Peanut allergy", conditions: "Mild asthma",
    emergencyInstructions: "Keep inhaler nearby", createdAt: created, updatedAt: created,
  }));

  await assertSucceeds(alphaOwnerRef.collection("staff_hr_compensation").doc("tch_1").set({
    schoolId: "school_alpha", schoolOwnerId: OWNER_UID, personId: "tch_1",
    monthlySalaryInr: 48000, panMasked: "ABCDE****F", createdAt: created, updatedAt: created,
  }));

  await assertSucceeds(alphaOwnerRef.collection("staff").doc("stf_1").set({
    schoolId: "school_alpha", schoolOwnerId: OWNER_UID, accessibleUids: [OWNER_UID, ACCOUNTANT_UID],
    employeeCode: "STF-01", fullName: "Suresh Librarian", category: "LIBRARIAN",
    department: "Library", designation: "Head Librarian", phone: "+919811009988",
    status: "ACTIVE", archived: false, createdAt: created, updatedAt: created,
  }));

  await assertSucceeds(alphaOwnerRef.collection("student_documents").doc("doc_restricted").set({
    schoolId: "school_alpha", schoolOwnerId: OWNER_UID, accessibleUids: [OWNER_UID, PARENT_UID],
    personType: "STUDENT", ownerEntityId: "stu_1", category: "Medical", fileName: "medical_report.pdf",
    restrictedAccess: true, createdAt: created, updatedAt: created,
  }));

  // 2. Medical notes strictly blocked from Teacher, Accountant, Parent, and Cross-School Owner
  await assertFails(teacherDb.collection("schools").doc("school_alpha").collection("student_medical_notes").doc("stu_1").get());
  await assertFails(accountantDb.collection("schools").doc("school_alpha").collection("student_medical_notes").doc("stu_1").get());
  await assertFails(parentDb.collection("schools").doc("school_alpha").collection("student_medical_notes").doc("stu_1").get());
  await assertFails(otherDb.collection("schools").doc("school_alpha").collection("student_medical_notes").doc("stu_1").get());

  // 3. Teacher & Parent CANNOT read/write HR compensation or staff directory; Accountant CAN read HR/Staff
  await assertSucceeds(accountantDb.collection("schools").doc("school_alpha").collection("staff_hr_compensation").doc("tch_1").get());
  await assertSucceeds(accountantDb.collection("schools").doc("school_alpha").collection("staff").doc("stf_1").get());
  await assertFails(teacherDb.collection("schools").doc("school_alpha").collection("staff_hr_compensation").doc("tch_1").get());
  await assertFails(teacherDb.collection("schools").doc("school_alpha").collection("staff").doc("stf_1").get());
  await assertFails(parentDb.collection("schools").doc("school_alpha").collection("staff_hr_compensation").doc("tch_1").get());

  // 4. Restricted documents blocked from Teacher and Parent
  await assertFails(teacherDb.collection("schools").doc("school_alpha").collection("student_documents").doc("doc_restricted").get());
  await assertFails(parentDb.collection("schools").doc("school_alpha").collection("student_documents").doc("doc_restricted").get());
  await assertSucceeds(ownerDb.collection("schools").doc("school_alpha").collection("student_documents").doc("doc_restricted").get());

  // 5. Cross-school access blocked on Phase 3 collections
  await assertFails(otherDb.collection("schools").doc("school_alpha").collection("staff").doc("stf_1").get());
});

test("Phase 3: Parent linking isolation, anti-self-linking guard, academics & immutable transfers/promotions", async () => {
  const PARENT_UID = "parent_verified_1";
  const OTHER_PARENT_UID = "parent_unlinked_2";
  await seedSchool("school_alpha", OWNER_UID, [OWNER_UID, PARENT_UID, OTHER_PARENT_UID]);

  const created = pastDate(10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const alphaRef = ctx.firestore().collection("schools").doc("school_alpha");
    await alphaRef.collection("members").doc(PARENT_UID).set({
      schoolId: "school_alpha", schoolOwnerId: OWNER_UID, memberUid: PARENT_UID,
      displayName: "Sunil Parent", email: "sunil@alpha.edu.in", role: "PARENT", status: "ACTIVE",
      createdAt: created, updatedAt: created,
    });
    await alphaRef.collection("members").doc(OTHER_PARENT_UID).set({
      schoolId: "school_alpha", schoolOwnerId: OWNER_UID, memberUid: OTHER_PARENT_UID,
      displayName: "Other Parent", email: "otherparent@alpha.edu.in", role: "PARENT", status: "ACTIVE",
      createdAt: created, updatedAt: created,
    });
  });

  const ownerDb = testEnv.authenticatedContext(OWNER_UID, { email: "owner@alpha.edu.in", email_verified: true }).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID, { email: "sunil@alpha.edu.in", email_verified: true }).firestore();
  const otherParentDb = testEnv.authenticatedContext(OTHER_PARENT_UID, { email: "otherparent@alpha.edu.in", email_verified: true }).firestore();

  const alphaOwner = ownerDb.collection("schools").doc("school_alpha");

  // Create linked and unlinked student (note: even if OTHER_PARENT_UID were in accessibleUids, PARENT role check blocks!)
  await assertSucceeds(alphaOwner.collection("students").doc("stu_linked").set({
    schoolId: "school_alpha", schoolOwnerId: OWNER_UID, accessibleUids: [OWNER_UID, PARENT_UID],
    admissionNo: "ADM-401", fullName: "Linked Child", className: "Class 5", section: "A",
    rollNumber: 4, parentName: "Sunil Parent", parentPhone: "+919823011223",
    parentUid: PARENT_UID, parentUids: [PARENT_UID],
    status: "ACTIVE", archived: false, createdAt: created, updatedAt: created,
  }));
  await assertSucceeds(alphaOwner.collection("students").doc("stu_unlinked").set({
    schoolId: "school_alpha", schoolOwnerId: OWNER_UID, accessibleUids: [OWNER_UID, OTHER_PARENT_UID],
    admissionNo: "ADM-402", fullName: "Unlinked Child", className: "Class 5", section: "B",
    rollNumber: 9, parentName: "Someone Else", parentPhone: "+919823000000",
    status: "ACTIVE", archived: false, createdAt: created, updatedAt: created,
  }));

  // Owner creates verified link; Parent CANNOT self-link or alter verification status
  await assertSucceeds(alphaOwner.collection("parent_students").doc("par1_stu_linked").set({
    schoolId: "school_alpha", schoolOwnerId: OWNER_UID,
    parentId: "par1", parentUid: PARENT_UID, parentName: "Sunil Parent",
    studentId: "stu_linked", studentName: "Linked Child", relationship: "Father",
    status: "VERIFIED", createdAt: created, updatedAt: created,
  }));
  await assertFails(
    otherParentDb.collection("schools").doc("school_alpha").collection("parent_students").doc("hack_link").set({
      schoolId: "school_alpha", schoolOwnerId: OWNER_UID,
      parentId: "par_hack", parentUid: OTHER_PARENT_UID,
      studentId: "stu_linked", relationship: "Father", status: "VERIFIED",
      createdAt: created, updatedAt: created,
    })
  );

  // Verified parent CAN read linked child & verified link, CANNOT read unlinked child
  await assertSucceeds(parentDb.collection("schools").doc("school_alpha").collection("students").doc("stu_linked").get());
  await assertSucceeds(parentDb.collection("schools").doc("school_alpha").collection("parent_students").doc("par1_stu_linked").get());
  await assertFails(parentDb.collection("schools").doc("school_alpha").collection("students").doc("stu_unlinked").get());
  await assertFails(otherParentDb.collection("schools").doc("school_alpha").collection("students").doc("stu_linked").get());

  // Academic Year, Class, Section, Transfer & Promotion immutability
  await assertSucceeds(alphaOwner.collection("academic_years").doc("ay_2026_27").set({
    schoolId: "school_alpha", schoolOwnerId: OWNER_UID, name: "2026-27",
    startDate: "2026-04-01", endDate: "2027-03-31", isCurrent: true, status: "ACTIVE",
    createdAt: created, updatedAt: created,
  }));
  await assertSucceeds(alphaOwner.collection("classes").doc("cls_5").set({
    schoolId: "school_alpha", schoolOwnerId: OWNER_UID, academicYearId: "ay_2026_27",
    name: "Grade 5", capacity: 40, status: "ACTIVE", createdAt: created, updatedAt: created,
  }));
  await assertSucceeds(alphaOwner.collection("sections").doc("cls_5_a").set({
    schoolId: "school_alpha", schoolOwnerId: OWNER_UID, classId: "cls_5", academicYearId: "ay_2026_27",
    name: "A", capacity: 40, status: "ACTIVE", createdAt: created, updatedAt: created,
  }));
  await assertSucceeds(alphaOwner.collection("student_transfers").doc("tr_1").set({
    schoolId: "school_alpha", schoolOwnerId: OWNER_UID, accessibleUids: [OWNER_UID, PARENT_UID],
    studentId: "stu_linked", previousClass: "Grade 5", previousSection: "A",
    newClass: "Grade 5", newSection: "B", transferDate: "2026-11-22", authorizedByUid: OWNER_UID,
    createdAt: created,
  }));
  await assertSucceeds(alphaOwner.collection("student_promotions").doc("pr_1").set({
    schoolId: "school_alpha", schoolOwnerId: OWNER_UID, accessibleUids: [OWNER_UID, PARENT_UID],
    studentId: "stu_linked", fromAcademicYearId: "ay_2025_26", toAcademicYearId: "ay_2026_27",
    fromClass: "Grade 4", toClass: "Grade 5", promotedByUid: OWNER_UID, createdAt: created,
  }));

  // Transfer & Promotion audit history cannot be updated or deleted
  await assertFails(alphaOwner.collection("student_transfers").doc("tr_1").update({ reason: "tampered" }));
  await assertFails(alphaOwner.collection("student_promotions").doc("pr_1").delete());
});

test("Phase 4A: Attendance RBAC (Teacher student-only + read-only own attendance), Fees, Partial Payments, Immutable Receipts & Parent Isolation", async () => {
  const TEACHER_UID = "p4_teacher_1";
  const OTHER_TEACHER_UID = "p4_teacher_2";
  const ACCOUNTANT_UID = "p4_accountant_1";
  const PARENT_UID = "p4_parent_1";
  const UNLINKED_PARENT_UID = "p4_parent_2";

  await seedSchool("school_alpha", OWNER_UID, [
    OWNER_UID,
    TEACHER_UID,
    OTHER_TEACHER_UID,
    ACCOUNTANT_UID,
    PARENT_UID,
    UNLINKED_PARENT_UID,
  ]);
  await seedSchool("school_beta", OTHER_UID, [OTHER_UID]);

  const created = pastDate(10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const alphaRef = db.collection("schools").doc("school_alpha");
    await alphaRef.collection("members").doc(TEACHER_UID).set({
      schoolId: "school_alpha", schoolOwnerId: OWNER_UID, memberUid: TEACHER_UID,
      displayName: "Kavita Teacher", email: "kavita@alpha.edu.in", role: "TEACHER", status: "ACTIVE",
      createdAt: created, updatedAt: created,
    });
    await alphaRef.collection("members").doc(OTHER_TEACHER_UID).set({
      schoolId: "school_alpha", schoolOwnerId: OWNER_UID, memberUid: OTHER_TEACHER_UID,
      displayName: "Rohan Teacher", email: "rohan@alpha.edu.in", role: "TEACHER", status: "ACTIVE",
      createdAt: created, updatedAt: created,
    });
    await alphaRef.collection("members").doc(ACCOUNTANT_UID).set({
      schoolId: "school_alpha", schoolOwnerId: OWNER_UID, memberUid: ACCOUNTANT_UID,
      displayName: "Suresh Accountant", email: "suresh@alpha.edu.in", role: "ACCOUNTANT", status: "ACTIVE",
      createdAt: created, updatedAt: created,
    });
    await alphaRef.collection("members").doc(PARENT_UID).set({
      schoolId: "school_alpha", schoolOwnerId: OWNER_UID, memberUid: PARENT_UID,
      displayName: "Sunil Parent", email: "sunil@alpha.edu.in", role: "PARENT", status: "ACTIVE",
      createdAt: created, updatedAt: created,
    });
    await alphaRef.collection("members").doc(UNLINKED_PARENT_UID).set({
      schoolId: "school_alpha", schoolOwnerId: OWNER_UID, memberUid: UNLINKED_PARENT_UID,
      displayName: "Other Parent", email: "other@alpha.edu.in", role: "PARENT", status: "ACTIVE",
      createdAt: created, updatedAt: created,
    });
  });

  const ownerDb = testEnv.authenticatedContext(OWNER_UID, { email: "owner@alpha.edu.in", email_verified: true }).firestore();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID, { email: "kavita@alpha.edu.in", email_verified: true }).firestore();
  const accountantDb = testEnv.authenticatedContext(ACCOUNTANT_UID, { email: "suresh@alpha.edu.in", email_verified: true }).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID, { email: "sunil@alpha.edu.in", email_verified: true }).firestore();
  const unlinkedParentDb = testEnv.authenticatedContext(UNLINKED_PARENT_UID, { email: "other@alpha.edu.in", email_verified: true }).firestore();
  const otherSchoolDb = testEnv.authenticatedContext(OTHER_UID, { email: "other@beta.edu.in", email_verified: true }).firestore();

  const alphaOwner = ownerDb.collection("schools").doc("school_alpha");
  const alphaTeacher = teacherDb.collection("schools").doc("school_alpha");
  const alphaAccountant = accountantDb.collection("schools").doc("school_alpha");
  const alphaParent = parentDb.collection("schools").doc("school_alpha");

  // 1. Teacher CAN mark & update student attendance (including LEAVE & MORNING session)
  await assertSucceeds(
    alphaTeacher.collection("attendance").doc("stu_1_ay2026_2026-11-26_MORNING").set({
      schoolId: "school_alpha",
      schoolOwnerId: OWNER_UID,
      accessibleUids: [OWNER_UID, TEACHER_UID],
      parentUid: PARENT_UID,
      parentUids: [PARENT_UID],
      studentId: "stu_1",
      studentName: "Aarav Deshmukh",
      className: "Class 8",
      section: "A",
      academicYearId: "ay2026",
      academicYear: "2026-27",
      dateKey: "2026-11-26",
      session: "MORNING",
      status: "LEAVE",
      remarks: "Medical leave",
      markedByUid: TEACHER_UID,
      markedByName: "Kavita Teacher",
      markedByRole: "TEACHER",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    alphaTeacher.collection("attendance").doc("stu_1_ay2026_2026-11-26_MORNING").update({
      status: "PRESENT",
      remarks: "Joined late",
      updatedAt: pastDate(1000),
    })
  );

  // Accountant & Parent CANNOT write student attendance
  await assertFails(
    alphaAccountant.collection("attendance").doc("stu_1_ay2026_2026-11-27_DAILY").set({
      schoolId: "school_alpha",
      schoolOwnerId: OWNER_UID,
      accessibleUids: [OWNER_UID, ACCOUNTANT_UID],
      studentId: "stu_1",
      studentName: "Aarav Deshmukh",
      className: "Class 8",
      section: "A",
      dateKey: "2026-11-27",
      status: "PRESENT",
      markedByName: "Suresh",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    alphaParent.collection("attendance").doc("stu_1_ay2026_2026-11-26_MORNING").update({
      status: "PRESENT",
      updatedAt: pastDate(500),
    })
  );

  // 2. Teacher Attendance: Owner CAN mark & correct; Teacher CANNOT create/update even own; Teacher reads ONLY own
  await assertSucceeds(
    alphaOwner.collection("teacher_attendance").doc("tch_1_ay2026_2026-11-26").set({
      schoolId: "school_alpha",
      schoolOwnerId: OWNER_UID,
      teacherId: "tch_1",
      teacherUid: TEACHER_UID,
      teacherName: "Kavita Teacher",
      employeeCode: "TCH-101",
      department: "Science",
      academicYearId: "ay2026",
      academicYear: "2026-27",
      dateKey: "2026-11-26",
      status: "PRESENT",
      checkInTime: "08:25",
      markedByUid: OWNER_UID,
      markedByName: "Dr. Owner",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    alphaOwner.collection("teacher_attendance").doc("tch_2_ay2026_2026-11-26").set({
      schoolId: "school_alpha",
      schoolOwnerId: OWNER_UID,
      teacherId: "tch_2",
      teacherUid: OTHER_TEACHER_UID,
      teacherName: "Rohan Teacher",
      employeeCode: "TCH-102",
      dateKey: "2026-11-26",
      status: "LATE",
      markedByUid: OWNER_UID,
      markedByName: "Dr. Owner",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    alphaOwner.collection("teacher_attendance").doc("tch_1_ay2026_2026-11-26").update({
      status: "LATE",
      checkInTime: "09:10",
      correctedByUid: OWNER_UID,
      correctedByName: "Dr. Owner",
      updatedAt: pastDate(1000),
    })
  );

  // Teacher reads own OK, denied reading other teacher or updating/creating own
  await assertSucceeds(alphaTeacher.collection("teacher_attendance").doc("tch_1_ay2026_2026-11-26").get());
  await assertFails(alphaTeacher.collection("teacher_attendance").doc("tch_2_ay2026_2026-11-26").get());
  await assertFails(
    alphaTeacher.collection("teacher_attendance").doc("tch_1_ay2026_2026-11-26").update({
      status: "PRESENT",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    alphaTeacher.collection("teacher_attendance").doc("tch_1_ay2026_2026-11-27").set({
      schoolId: "school_alpha",
      schoolOwnerId: OWNER_UID,
      teacherId: "tch_1",
      teacherUid: TEACHER_UID,
      teacherName: "Kavita Teacher",
      dateKey: "2026-11-27",
      status: "PRESENT",
      markedByUid: TEACHER_UID,
      markedByName: "Kavita Teacher",
      createdAt: created,
      updatedAt: created,
    })
  );

  // 3. Fees & Structures & Partial Payments & Immutable Receipts
  await assertSucceeds(
    alphaAccountant.collection("fee_structures").doc("fs_term2").set({
      schoolId: "school_alpha",
      schoolOwnerId: OWNER_UID,
      academicYearId: "ay2026",
      academicYear: "2026-27",
      name: "Term 2 Tuition",
      category: "TUITION",
      amountInr: 10000,
      frequency: "TERM",
      applicableClassId: "cls_8",
      applicableClassName: "Class 8",
      dueDate: "2026-12-05",
      active: true,
      createdByUid: ACCOUNTANT_UID,
      createdByName: "Suresh Accountant",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Teacher CANNOT create fee structure
  await assertFails(
    alphaTeacher.collection("fee_structures").doc("fs_hack").set({
      schoolId: "school_alpha",
      schoolOwnerId: OWNER_UID,
      academicYearId: "ay2026",
      academicYear: "2026-27",
      name: "Hack Fee",
      category: "TUITION",
      amountInr: 500,
      frequency: "ONE_TIME",
      applicableClassId: "ALL",
      applicableClassName: "All Classes",
      active: true,
      createdByUid: TEACHER_UID,
      createdByName: "Kavita",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Accountant creates fee invoice for stu_1 (net = 10000 - 1000 + 0 = 9000)
  await assertSucceeds(
    alphaAccountant.collection("fees").doc("fee_stu1_term2").set({
      schoolId: "school_alpha",
      schoolOwnerId: OWNER_UID,
      accessibleUids: [OWNER_UID, ACCOUNTANT_UID],
      parentUid: PARENT_UID,
      parentUids: [PARENT_UID],
      studentId: "stu_1",
      studentName: "Aarav Deshmukh",
      className: "Class 8",
      section: "A",
      academicYearId: "ay2026",
      academicYear: "2026-27",
      feeStructureId: "fs_term2",
      category: "TUITION",
      title: "Term 2 Tuition",
      amountInr: 10000,
      discountInr: 1000,
      lateFeeInr: 0,
      paidAmountInr: 0,
      dueDate: "2026-12-05",
      status: "PENDING",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Teacher CANNOT read fee invoice
  await assertFails(alphaTeacher.collection("fees").doc("fee_stu1_term2").get());

  // Linked Parent CAN read attendance & fee invoice & submit UTR reference (AWAITING_VERIFICATION)
  await assertSucceeds(alphaParent.collection("attendance").doc("stu_1_ay2026_2026-11-26_MORNING").get());
  await assertSucceeds(alphaParent.collection("fees").doc("fee_stu1_term2").get());
  await assertSucceeds(
    alphaParent.collection("fees").doc("fee_stu1_term2").update({
      status: "AWAITING_VERIFICATION",
      paymentMethod: "UPI",
      paymentReference: "UTR-44556677",
      updatedAt: pastDate(2000),
    })
  );
  // Parent CANNOT self-mark PAID or read unlinked child's fee
  await assertFails(
    alphaParent.collection("fees").doc("fee_stu1_term2").update({
      status: "PAID",
      paidAmountInr: 9000,
      updatedAt: pastDate(1500),
    })
  );
  await assertFails(
    unlinkedParentDb.collection("schools").doc("school_alpha").collection("fees").doc("fee_stu1_term2").get()
  );

  // Accountant CANNOT overpay (paidAmountInr > 9000 net)
  await assertFails(
    alphaAccountant.collection("fees").doc("fee_stu1_term2").update({
      paidAmountInr: 9500,
      status: "PAID",
      updatedAt: pastDate(1200),
    })
  );

  // Accountant records partial payment (4000) + immutable receipt
  await assertSucceeds(
    alphaAccountant.collection("fees").doc("fee_stu1_term2").update({
      paidAmountInr: 4000,
      status: "PARTIAL",
      lastPaymentDate: "2026-11-26",
      receiptNumber: "RCP-261126-100001",
      paymentMethod: "UPI",
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    alphaAccountant.collection("fee_payments").doc("pay_1").set({
      schoolId: "school_alpha",
      schoolOwnerId: OWNER_UID,
      accessibleUids: [OWNER_UID, ACCOUNTANT_UID],
      parentUid: PARENT_UID,
      parentUids: [PARENT_UID],
      feeId: "fee_stu1_term2",
      feeTitle: "Term 2 Tuition",
      category: "TUITION",
      studentId: "stu_1",
      studentName: "Aarav Deshmukh",
      className: "Class 8",
      section: "A",
      receiptNumber: "RCP-261126-100001",
      totalInvoiceAmountInr: 9000,
      amountPaidInr: 4000,
      remainingBalanceInr: 5000,
      paymentDate: "2026-11-26",
      paymentMethod: "UPI",
      referenceNumber: "UTR-44556677",
      recordedByUid: ACCOUNTANT_UID,
      recordedByName: "Suresh Accountant",
      schoolName: "Bharat Vidya Mandir",
      createdAt: created,
    })
  );

  // Linked Parent CAN read fee_payments receipt; Unlinked parent & Cross-school owner CANNOT
  await assertSucceeds(alphaParent.collection("fee_payments").doc("pay_1").get());
  await assertFails(
    unlinkedParentDb.collection("schools").doc("school_alpha").collection("fee_payments").doc("pay_1").get()
  );
  await assertFails(
    otherSchoolDb.collection("schools").doc("school_alpha").collection("fee_payments").doc("pay_1").get()
  );

  // Fee Payments are strictly IMMUTABLE (no update, no delete even by Accountant or Owner)
  await assertFails(
    alphaAccountant.collection("fee_payments").doc("pay_1").update({ amountPaidInr: 5000 })
  );
  await assertFails(
    alphaOwner.collection("fee_payments").doc("pay_1").delete()
  );

  // Accountant completes balance (5000 -> 9000 PAID), after which PAID fee cannot be tampered by Accountant
  await assertSucceeds(
    alphaAccountant.collection("fees").doc("fee_stu1_term2").update({
      paidAmountInr: 9000,
      status: "PAID",
      lastPaymentDate: "2026-11-26",
      receiptNumber: "RCP-261126-100002",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    alphaAccountant.collection("fees").doc("fee_stu1_term2").update({
      paidAmountInr: 1000,
      status: "PARTIAL",
      updatedAt: pastDate(200),
    })
  );
});

test("Phase 4B & 5 Security: Super Admin /admins/{uid} & claim, STUDENT self-scope, targeted notifications & FCM tokens", async () => {
  const STUDENT_1_UID = "p4b_student_1";
  const STUDENT_2_UID = "p4b_student_2";
  const ACCOUNTANT_UID = "p4b_accountant_1";
  const EXTRA_ADMIN_UID = "extra_super_admin_uid";
  await seedSchool("school_alpha", OWNER_UID, [OWNER_UID, ACCOUNTANT_UID, STUDENT_1_UID, STUDENT_2_UID]);

  const created = pastDate(10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const alphaRef = db.collection("schools").doc("school_alpha");
    await db.collection("admins").doc(EXTRA_ADMIN_UID).set({
      email: "ops.admin@edunex.in",
      active: true,
      createdAt: created,
    });
    await alphaRef.collection("members").doc(ACCOUNTANT_UID).set({
      schoolId: "school_alpha", schoolOwnerId: OWNER_UID, memberUid: ACCOUNTANT_UID,
      displayName: "Acc", email: "acc@alpha.edu.in", role: "ACCOUNTANT", status: "ACTIVE",
      createdAt: created, updatedAt: created,
    });
    await alphaRef.collection("members").doc(STUDENT_1_UID).set({
      schoolId: "school_alpha", schoolOwnerId: OWNER_UID, memberUid: STUDENT_1_UID,
      displayName: "Aarav Student", email: "aarav@alpha.edu.in", role: "STUDENT", status: "ACTIVE",
      credentialId: "ADM-501", createdAt: created, updatedAt: created,
    });
    await alphaRef.collection("members").doc(STUDENT_2_UID).set({
      schoolId: "school_alpha", schoolOwnerId: OWNER_UID, memberUid: STUDENT_2_UID,
      displayName: "Diya Student", email: "diya@alpha.edu.in", role: "STUDENT", status: "ACTIVE",
      credentialId: "ADM-502", createdAt: created, updatedAt: created,
    });
  });

  const ownerDb = testEnv.authenticatedContext(OWNER_UID, { email: "owner@alpha.edu.in", email_verified: true }).firestore();
  const stu1Db = testEnv.authenticatedContext(STUDENT_1_UID, { email: "aarav@alpha.edu.in", email_verified: true }).firestore();
  const stu2Db = testEnv.authenticatedContext(STUDENT_2_UID, { email: "diya@alpha.edu.in", email_verified: true }).firestore();
  const extraAdminDb = testEnv.authenticatedContext(EXTRA_ADMIN_UID, { email: "ops.admin@edunex.in", email_verified: true }).firestore();
  const claimAdminDb = testEnv.authenticatedContext("claim_super_uid", { email: "claim@edunex.in", email_verified: true, superAdmin: true }).firestore();

  const alphaOwner = ownerDb.collection("schools").doc("school_alpha");

  // Extra admin via /admins/{uid} and custom claim admin can read platform schools & plans
  await assertSucceeds(extraAdminDb.collection("schools").get());
  await assertSucceeds(claimAdminDb.collection("schools").get());
  await assertFails(stu1Db.collection("admins").doc(STUDENT_1_UID).set({ active: true }));

  // Owner creates Student 1 & Student 2 records, attendance, fee, and payment receipt
  await assertSucceeds(
    alphaOwner.collection("students").doc("stu_501").set({
      schoolId: "school_alpha", schoolOwnerId: OWNER_UID,
      accessibleUids: [OWNER_UID, STUDENT_1_UID], studentUid: STUDENT_1_UID,
      admissionNo: "ADM-501", fullName: "Aarav Student", className: "Class 9", section: "A",
      rollNumber: 1, parentName: "Raj", parentPhone: "9811111111",
      status: "ACTIVE", archived: false, createdAt: created, updatedAt: created,
    })
  );
  await assertSucceeds(
    alphaOwner.collection("students").doc("stu_502").set({
      schoolId: "school_alpha", schoolOwnerId: OWNER_UID,
      accessibleUids: [OWNER_UID, STUDENT_2_UID], studentUid: STUDENT_2_UID,
      admissionNo: "ADM-502", fullName: "Diya Student", className: "Class 9", section: "A",
      rollNumber: 2, parentName: "Mohan", parentPhone: "9822222222",
      status: "ACTIVE", archived: false, createdAt: created, updatedAt: created,
    })
  );
  await assertSucceeds(
    alphaOwner.collection("fees").doc("fee_501").set({
      schoolId: "school_alpha", schoolOwnerId: OWNER_UID,
      accessibleUids: [OWNER_UID, ACCOUNTANT_UID, STUDENT_1_UID], studentUid: STUDENT_1_UID,
      studentId: "stu_501", studentName: "Aarav Student", className: "Class 9",
      title: "Annual Lab", amountInr: 2000, discountInr: 0, lateFeeInr: 0, paidAmountInr: 2000,
      dueDate: "2026-12-01", status: "PAID", receiptNumber: "RCP-261201-501",
      createdAt: created, updatedAt: created,
    })
  );

  // Student 1 reads OWN profile & fee; denied reading Student 2 or writing Student 1
  await assertSucceeds(stu1Db.collection("schools").doc("school_alpha").collection("students").doc("stu_501").get());
  await assertSucceeds(stu1Db.collection("schools").doc("school_alpha").collection("fees").doc("fee_501").get());
  await assertFails(stu1Db.collection("schools").doc("school_alpha").collection("students").doc("stu_502").get());
  await assertFails(
    stu1Db.collection("schools").doc("school_alpha").collection("fees").doc("fee_501").update({
      status: "AWAITING_VERIFICATION", updatedAt: pastDate(500),
    })
  );
  await assertFails(stu2Db.collection("schools").doc("school_alpha").collection("fees").doc("fee_501").get());

  // Targeted notifications: isolated to targetUids, recipient can mark readByUids only
  await assertSucceeds(
    alphaOwner.collection("notifications").doc("notif_501").set({
      schoolId: "school_alpha", schoolOwnerId: OWNER_UID,
      accessibleUids: [OWNER_UID, STUDENT_1_UID],
      targetUids: [STUDENT_1_UID],
      studentId: "stu_501",
      dedupKey: "fee_501_paid",
      readByUids: [],
      deepLinkSection: "FEES",
      title: "Fee Receipt Issued",
      message: "Your ₹2,000 fee payment is confirmed.",
      category: "FEE_ALERT",
      targetRole: "STUDENT",
      senderName: "Dr. Owner",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(stu1Db.collection("schools").doc("school_alpha").collection("notifications").doc("notif_501").get());
  await assertFails(stu2Db.collection("schools").doc("school_alpha").collection("notifications").doc("notif_501").get());
  await assertSucceeds(
    stu1Db.collection("schools").doc("school_alpha").collection("notifications").doc("notif_501").update({
      readByUids: [STUDENT_1_UID],
      updatedAt: pastDate(400),
    })
  );
  await assertFails(
    stu1Db.collection("schools").doc("school_alpha").collection("notifications").doc("notif_501").update({
      title: "Tampered Title",
      updatedAt: pastDate(300),
    })
  );

  // User FCM token registration: own token allowed, other user denied
  await assertSucceeds(
    stu1Db.collection("users").doc(STUDENT_1_UID).collection("fcm_tokens").doc("tok_1").set({
      token: "fcm_sample_token_abc",
      platform: "android",
      updatedAt: created,
    })
  );
  await assertFails(
    stu2Db.collection("users").doc(STUDENT_1_UID).collection("fcm_tokens").doc("tok_1").get()
  );
});



