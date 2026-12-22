const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const ADMIN_EMAIL = "amhubaib@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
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

test("Unauthenticated users are denied all reads and writes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("students").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("payments").get());
});

test("User profile enforces ownership and blocks self-assigned ADMIN role", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);

  // Regular user cannot self-assign ADMIN
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      role: "ADMIN",
      languageCode: "bn",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid STUDENT_PARENT profile succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      role: "STUDENT_PARENT",
      languageCode: "bn",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cannot escalate role on update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "TEACHER",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Valid language toggle succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      languageCode: "en",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Bootstrap admin requires verified email", async () => {
  const spoofDb = testEnv.authenticatedContext("spoof_1", { email: ADMIN_EMAIL, email_verified: false }).firestore();
  const adminDb = testEnv.authenticatedContext("admin_1", { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);

  await assertFails(
    spoofDb.collection("users").doc("spoof_1").set({
      userId: "spoof_1",
      displayName: "Spoof",
      email: ADMIN_EMAIL,
      role: "ADMIN",
      languageCode: "bn",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    adminDb.collection("users").doc("admin_1").set({
      userId: "admin_1",
      displayName: "Principal",
      email: ADMIN_EMAIL,
      role: "ADMIN",
      languageCode: "bn",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Students CRUD, shadow field rejection, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  const validStudent = {
    rollNumber: 1,
    studentCode: "BAHS-2026-9A-01",
    nameBn: "তানভীর আহমেদ",
    nameEn: "Tanvir Ahmed",
    gender: "BOY",
    classLevel: 9,
    section: "A",
    groupName: "SCIENCE",
    parentName: "রফিকুল ইসলাম",
    parentPhone: "01711000001",
    address: "Barahatia, Lohagara",
    admissionDate: "2026-01-10",
    bloodGroup: "O+",
    status: "ACTIVE",
    meritScore: 88.5,
    admissionFeePaid: true,
    createdAt: now,
    updatedAt: now,
  };

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("students").doc("stu_1").set(validStudent)
  );

  // Optional motherName, dateOfBirth, and photoBase64 are also allowed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("students").doc("stu_opt").set({
      ...validStudent,
      motherName: "মিসেস সালমা বেগম",
      dateOfBirth: "2011-04-12",
      address: "",
      photoBase64: "iVBORw0KGgoAAAANSUhEUg==",
    })
  );

  // Reject @DocumentId 'id' ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("students").doc("stu_2").set({
      ...validStudent,
      id: "stu_2",
    })
  );

  // Reject cross-user read and list
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("students").doc("stu_1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("students").get());

  // Owner list succeeds
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("students").get());

  // Partial update preserving createdAt succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("students").doc("stu_1").update({
      status: "INACTIVE",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Mutating createdAt fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("students").doc("stu_1").update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Marks entry validates sum invariant (theory + mcq + practical == total)", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  // Valid ICT mark (25 theory + 25 mcq + 25 practical = 75)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("marks").doc("m_1").set({
      examTerm: "ANNUAL",
      academicYear: 2026,
      studentId: "stu_1",
      classLevel: 9,
      section: "A",
      groupName: "SCIENCE",
      subjectCode: "ICT",
      theory: 25,
      mcq: 25,
      practical: 25,
      total: 75,
      teacherRemark: "Excellent",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Mismatched total rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("marks").doc("m_bad").set({
      examTerm: "ANNUAL",
      academicYear: 2026,
      studentId: "stu_1",
      classLevel: 9,
      section: "A",
      groupName: "SCIENCE",
      subjectCode: "ICT",
      theory: 25,
      mcq: 25,
      practical: 25,
      total: 90,
      teacherRemark: "Tampered",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("marks").doc("m_future").set({
      examTerm: "ANNUAL",
      academicYear: 2026,
      studentId: "stu_1",
      classLevel: 9,
      section: "A",
      groupName: "SCIENCE",
      subjectCode: "MATH",
      theory: 60,
      mcq: 20,
      practical: 0,
      total: 80,
      teacherRemark: "Future",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Attendance, Admissions, Payments, Notices, and Teachers validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("attendance").doc("2026-12-22_9_A").set({
      dateKey: "2026-12-22",
      classLevel: 9,
      section: "A",
      entries: { stu_1: "PRESENT" },
      presentCount: 1,
      absentCount: 0,
      absentAlertSent: false,
      takenByName: "Headmaster",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("admissions").doc("adm_1").set({
      applicantNameBn: "রাফি",
      applicantNameEn: "Rafi",
      gender: "BOY",
      targetClass: 6,
      groupName: "GENERAL",
      parentName: "Karim",
      parentPhone: "01811000001",
      address: "Barahatia",
      bloodGroup: "A+",
      previousSchool: "Barahatia Govt Primary",
      meritScore: 82.0,
      admissionFee: 1500,
      feePaid: false,
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("payments").doc("pay_1").set({
      receiptNo: "BAHS-REC-1001",
      studentId: "stu_1",
      studentName: "Tanvir Ahmed",
      studentRoll: 1,
      classLevel: 9,
      section: "A",
      feeType: "TUITION",
      monthLabel: "December 2026",
      amount: 500,
      method: "BKASH",
      transactionRef: "BKS20261222A1",
      status: "PAID",
      collectedByName: "Office Staff",
      paymentDate: "2026-12-22",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notices").doc("not_1").set({
      titleBn: "বার্ষিক পরীক্ষা",
      titleEn: "Annual Exam",
      bodyBn: "পরীক্ষা শুরু হবে ১ ডিসেম্বর।",
      bodyEn: "Exam begins on December 1.",
      category: "EXAM",
      priority: "HIGH",
      authorName: "Principal",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("teachers").doc("tch_1").set({
      nameBn: "মোহাম্মদ আলী",
      nameEn: "Mohammad Ali",
      designation: "Senior Teacher",
      phone: "01711000099",
      email: "ali@bahs.edu.bd",
      assignedClass: 9,
      assignedSection: "A",
      subjects: "Physics, Mathematics",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Extended ERP modules (routine, homework, leaves, conduct, ledger, library, calendar, certs, roleLinks)", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 4000);
  const base = aliceDb.collection("users").doc(ALICE_UID);

  await assertSucceeds(base.collection("routines").doc("r_1").set({
    classLevel: 9, section: "A", dayOfWeek: "SUN", periodNumber: 1, timeSlot: "09:00-09:45",
    subjectName: "Physics", teacherName: "Ali Sir", roomNumber: "201", substituted: false, substituteTeacher: "",
    createdAt: now, updatedAt: now,
  }));
  await assertSucceeds(base.collection("homework").doc("hw_1").set({
    classLevel: 9, section: "A", subjectName: "Math", title: "Exercise 3.1", details: "Solve 1-5",
    dueDate: "2026-12-25", assignedBy: "Rahman Sir", createdAt: now, updatedAt: now,
  }));
  await assertSucceeds(base.collection("leaves").doc("lv_1").set({
    applicantType: "STUDENT", applicantId: "stu_1", applicantName: "Tanvir", classLevel: 9, section: "A",
    fromDate: "2026-12-23", toDate: "2026-12-24", reason: "Fever", status: "PENDING", approvedBy: "",
    createdAt: now, updatedAt: now,
  }));
  await assertSucceeds(base.collection("conductLogs").doc("cl_1").set({
    studentId: "stu_1", studentName: "Tanvir", classLevel: 9, section: "A", logType: "ACHIEVEMENT",
    title: "Debate Winner", details: "1st place", dateKey: "2026-12-22", recordedBy: "Headmaster",
    createdAt: now, updatedAt: now,
  }));
  await assertSucceeds(base.collection("ledger").doc("lg_1").set({
    entryType: "EXPENSE", category: "SALARY", title: "December Teacher Payroll", amount: 120000,
    dateKey: "2026-12-22", reference: "PAY-DEC", recordedBy: "Accountant", createdAt: now, updatedAt: now,
  }));
  await assertSucceeds(base.collection("library").doc("lb_1").set({
    accessionNo: "LIB-101", bookTitle: "Physics Part 1", author: "NCTB", studentId: "stu_1",
    studentName: "Tanvir", issueDate: "2026-12-20", dueDate: "2026-12-30", returnedDate: "", status: "ISSUED",
    createdAt: now, updatedAt: now,
  }));
  await assertSucceeds(base.collection("calendar").doc("cal_1").set({
    titleBn: "বার্ষিক ক্রীড়া", titleEn: "Annual Sports Day", dateKey: "2027-01-15",
    eventType: "SPORTS", details: "School field", createdAt: now, updatedAt: now,
  }));
  await assertSucceeds(base.collection("certificates").doc("cert_1").set({
    serialNo: "BAHS-TC-2026-01", certType: "TESTIMONIAL", studentId: "stu_1", studentName: "Tanvir",
    classLevel: 10, section: "A", rollNumber: 1, issuedDate: "2026-12-22", remarks: "Good moral character",
    createdAt: now, updatedAt: now,
  }));
  await assertSucceeds(base.collection("roleLinks").doc("rl_1").set({
    memberEmail: "teacher@bahs.edu.bd", memberName: "Ali Sir", memberRole: "TEACHER",
    assignedClass: 9, assignedSection: "A", linkedStudentCode: "", createdAt: now, updatedAt: now,
  }));

  // Cross-user read denied on new collections
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("ledger").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("certificates").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("roleLinks").get());
});

test("Public website sync bridge (bahslc.edu.bd) protects PII and enforces admin writes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext("admin_1", { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const now = new Date(Date.now() - 4000);

  // Admin can publish public notice, calendar, routine, and non-PII result summary
  const pubNotice = {
    titleBn: "ভর্তি বিজ্ঞপ্তি ২০২৭",
    titleEn: "Admission Notice 2027",
    bodyBn: "অনলাইন আবেদন চলছে।",
    bodyEn: "Online applications open.",
    category: "GENERAL",
    priority: "HIGH",
    authorName: "Headmaster",
    createdAt: now,
    updatedAt: now,
  };
  await assertSucceeds(adminDb.collection("publicNotices").doc("pn_1").set(pubNotice));
  await assertFails(aliceDb.collection("publicNotices").doc("pn_bad").set(pubNotice));
  await assertFails(unauthDb.collection("publicNotices").doc("pn_bad").set(pubNotice));

  const pubEvent = {
    titleBn: "বার্ষিক পরীক্ষা",
    titleEn: "Annual Exam",
    dateKey: "2027-01-20",
    eventType: "EXAM",
    details: "Starts 10 AM",
    createdAt: now,
    updatedAt: now,
  };
  await assertSucceeds(adminDb.collection("publicCalendar").doc("pc_1").set(pubEvent));
  await assertFails(aliceDb.collection("publicCalendar").doc("pc_bad").set(pubEvent));

  const pubRoutine = {
    classLevel: 9,
    section: "A",
    dayOfWeek: "SUN",
    periodNumber: 1,
    timeSlot: "09:00-09:45",
    subjectName: "Physics",
    teacherName: "Ali Sir",
    roomNumber: "201",
    substituted: false,
    substituteTeacher: "",
    createdAt: now,
    updatedAt: now,
  };
  await assertSucceeds(adminDb.collection("publicRoutines").doc("pr_1").set(pubRoutine));
  await assertFails(aliceDb.collection("publicRoutines").doc("pr_bad").set(pubRoutine));

  const pubResult = {
    studentCode: "BAHS-2026-9A-01",
    studentName: "Tanvir Ahmed",
    rollNumber: 1,
    classLevel: 9,
    section: "A",
    examTerm: "ANNUAL",
    academicYear: 2026,
    totalObtained: 820,
    totalPossible: 1000,
    gpa: 5.0,
    overallGrade: "A+",
    passedAll: true,
    createdAt: now,
    updatedAt: now,
  };
  await assertSucceeds(adminDb.collection("publicResults").doc("res_1").set(pubResult));
  await assertFails(aliceDb.collection("publicResults").doc("res_bad").set(pubResult));
  // Reject extra private fields like parentPhone on publicResults
  await assertFails(adminDb.collection("publicResults").doc("res_pii").set({ ...pubResult, parentPhone: "01711000001" }));

  // Unauthenticated website visitors CAN read public feeds
  await assertSucceeds(unauthDb.collection("publicNotices").get());
  await assertSucceeds(unauthDb.collection("publicCalendar").get());
  await assertSucceeds(unauthDb.collection("publicRoutines").get());
  await assertSucceeds(unauthDb.collection("publicResults").get());

  // Unauthenticated website visitors CAN submit a PENDING online admission
  const pubAdmission = {
    applicantNameBn: "সাব্বির হোসেন",
    applicantNameEn: "Sabbir Hossain",
    gender: "BOY",
    targetClass: 6,
    groupName: "GENERAL",
    parentName: "Kamrul Islam",
    parentPhone: "01812345678",
    address: "Barahatia, Lohagara",
    bloodGroup: "O+",
    previousSchool: "Barahatia Primary",
    status: "PENDING",
    sourceSite: "bahslc.edu.bd",
    createdAt: now,
    updatedAt: now,
  };
  await assertSucceeds(unauthDb.collection("publicAdmissions").doc("padm_1").set(pubAdmission));

  // Public cannot submit pre-APPROVED admission
  await assertFails(unauthDb.collection("publicAdmissions").doc("padm_bad").set({ ...pubAdmission, status: "APPROVED" }));

  // Public and non-admin users CANNOT read/list/update/delete submitted admissions (zero PII leak)
  await assertFails(unauthDb.collection("publicAdmissions").doc("padm_1").get());
  await assertFails(unauthDb.collection("publicAdmissions").get());
  await assertFails(aliceDb.collection("publicAdmissions").get());
  await assertFails(aliceDb.collection("publicAdmissions").doc("padm_1").update({ status: "APPROVED", updatedAt: new Date(Date.now() - 1000) }));

  // Admin CAN read, update, and delete publicAdmissions
  await assertSucceeds(adminDb.collection("publicAdmissions").get());
  await assertSucceeds(adminDb.collection("publicAdmissions").doc("padm_1").update({ status: "APPROVED", updatedAt: new Date(Date.now() - 1000) }));
  await assertSucceeds(adminDb.collection("publicAdmissions").doc("padm_1").delete());
});

test("Teacher accounts stay private and public teachers/fees/tracking status stay read-only", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext("admin_1", { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const now = new Date(Date.now() - 4000);

  // Admin creates hashed teacher account inside private workspace
  await assertSucceeds(
    adminDb.collection("users").doc("admin_1").collection("teacherAccounts").doc("ali_physics").set({
      username: "ali_physics",
      displayName: "Ali Sir",
      designation: "Senior Teacher",
      role: "TEACHER",
      assignedClass: 9,
      assignedSection: "A",
      linkedEmail: "ali@bahslc.edu.bd",
      passwordSalt: "c2FsdF92YWx1ZV8xMjM0",
      passwordHash: "aGFzaF92YWx1ZV92ZXJ5X2xvbmdfMTIzNDU2Nzg=",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  // Public and other users CANNOT read hashed teacher credentials
  await assertFails(unauthDb.collection("users").doc("admin_1").collection("teacherAccounts").get());
  await assertFails(bobDb.collection("users").doc("admin_1").collection("teacherAccounts").get());

  // Public Teachers (qualification, staffType, phone, photoBase64 explicitly requested; NO email/passwordHash!)
  await assertSucceeds(adminDb.collection("publicTeachers").doc("pt_1").set({
    nameBn: "মোহাম্মদ আলী",
    nameEn: "Mohammad Ali",
    designation: "Senior Teacher",
    qualification: "M.Sc (Physics), B.Ed",
    staffType: "TEACHER",
    phone: "01711000001",
    assignedClass: 9,
    assignedSection: "A",
    subjects: "Physics, Math",
    photoBase64: "iVBORw0KGgoAAAANSUhEUg==",
    createdAt: now,
    updatedAt: now,
  }));
  await assertFails(adminDb.collection("publicTeachers").doc("pt_bad").set({
    nameBn: "মোহাম্মদ আলী",
    nameEn: "Mohammad Ali",
    designation: "Senior Teacher",
    assignedClass: 9,
    assignedSection: "A",
    subjects: "Physics",
    email: "private@bahslc.edu.bd",
    createdAt: now,
    updatedAt: now,
  }));
  await assertSucceeds(unauthDb.collection("publicTeachers").get());
  await assertFails(unauthDb.collection("publicTeachers").doc("pt_1").delete());

  // Public Fees schedule
  await assertSucceeds(adminDb.collection("publicFees").doc("class_9").set({
    classLevel: 9,
    tuitionFee: 500,
    admissionFee: 2000,
    examFee: 600,
    sessionFee: 1000,
    sportsFee: 300,
    note: "Monthly tuition due by 10th",
    createdAt: now,
    updatedAt: now,
  }));
  await assertSucceeds(unauthDb.collection("publicFees").get());
  await assertFails(bobDb.collection("publicFees").doc("class_9").update({ tuitionFee: 0, updatedAt: new Date(Date.now() - 1000) }));

  // Public Admission Status: exact get() by trackingCode allowed, list() strictly forbidden!
  await assertSucceeds(adminDb.collection("publicAdmissionStatus").doc("BAHS26101").set({
    trackingCode: "BAHS26101",
    applicantName: "Sabbir Hossain",
    targetClass: 6,
    groupName: "GENERAL",
    status: "APPROVED",
    remarks: "Visit office with birth certificate",
    createdAt: now,
    updatedAt: now,
  }));
  await assertSucceeds(unauthDb.collection("publicAdmissionStatus").doc("BAHS26101").get());
  await assertFails(unauthDb.collection("publicAdmissionStatus").get());
  await assertFails(bobDb.collection("publicAdmissionStatus").doc("BAHS26101").update({ status: "REJECTED", updatedAt: new Date(Date.now() - 1000) }));

  // Public Student Summary PDF lookup: exact get() allowed, list() forbidden for public, PII blocked
  const summaryData = {
    studentCode: "BAHS-2026-0001",
    studentName: "Tanvir Ahmed",
    rollNumber: 1,
    classLevel: 9,
    section: "A",
    groupName: "SCIENCE",
    academicYear: 2026,
    examTerm: "ANNUAL",
    totalObtained: 840,
    totalPossible: 1000,
    gpa: 4.75,
    overallGrade: "A",
    passedAll: true,
    subjectsText: "BAN: 80 (A+) | ENG: 76 (A) | MAT: 88 (A+)",
    attendancePresent: 170,
    attendanceTotal: 185,
    attendancePercent: 91.9,
    tuitionPaid: 4500,
    tuitionDue: 500,
    examFeePaid: 600,
    otherFeesPaid: 1000,
    totalPaid: 6100,
    totalDue: 500,
    paymentHistoryText: "TUITION Oct: BDT 500 (PAID) | EXAM Annual: BDT 600 (PAID)",
    createdAt: now,
    updatedAt: now,
  };
  await assertSucceeds(adminDb.collection("publicStudentSummaries").doc("2026_C9_A_R1").set(summaryData));
  await assertSucceeds(unauthDb.collection("publicStudentSummaries").doc("2026_C9_A_R1").get());
  await assertFails(unauthDb.collection("publicStudentSummaries").get());
  await assertFails(adminDb.collection("publicStudentSummaries").doc("2026_C9_A_R2").set({ ...summaryData, parentPhone: "01711000000" }));
  await assertFails(bobDb.collection("publicStudentSummaries").doc("2026_C9_A_R1").delete());
});


