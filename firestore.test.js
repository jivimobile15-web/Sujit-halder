const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_uid_1";
const TEACHER_UID = "teacher_uid_1";
const STUDENT_UID = "student_uid_1";
const OTHER_STUDENT_UID = "student_uid_2";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function nowPast() {
  return new Date(Date.now() - 2000);
}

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

async function seedSchoolUsers() {
  const ts = nowPast();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("teachers").doc("tch_1").set({
      teacherCode: "TCH-001",
      name: "Ananya Sen",
      mobile: "9000000001",
      email: "ananya@school.edu",
      assignedClasses: ["KG-I", "Class V"],
      assignedClassSections: ["KG-I|A", "Class V|A"],
      assignedSubjects: ["Bengali", "Mathematics"],
      passwordSalt: "salt1234",
      passwordHash: "a".repeat(64),
      active: true,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("students").doc("stu_1").set({
      studentCode: "RAV-001",
      name: "Aarav Roy",
      mobile: "9876543210",
      className: "Class V",
      sectionName: "A",
      rollNumber: 1,
      parentName: "Subrata Roy",
      passwordSalt: "salt5678",
      passwordHash: "b".repeat(64),
      active: true,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("students").doc("stu_2").set({
      studentCode: "RAV-002",
      name: "Diya Das",
      mobile: "9876543211",
      className: "KG-I",
      sectionName: "B",
      rollNumber: 2,
      parentName: "Ramesh Das",
      passwordSalt: "salt9999",
      passwordHash: "c".repeat(64),
      active: true,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("user_sessions").doc(TEACHER_UID).set({
      uid: TEACHER_UID,
      role: "TEACHER",
      profileId: "tch_1",
      displayName: "Ananya Sen",
      className: "",
      sectionName: "",
      assignedClasses: ["KG-I", "Class V"],
      assignedSubjects: ["Bengali", "Mathematics"],
      assignedClassSections: ["KG-I|A", "Class V|A"],
      teacherCode: "TCH-001",
      updatedAt: ts,
    });
    await db.collection("user_sessions").doc(STUDENT_UID).set({
      uid: STUDENT_UID,
      role: "STUDENT",
      profileId: "stu_1",
      displayName: "Aarav Roy",
      className: "Class V",
      sectionName: "A",
      assignedClasses: [],
      assignedSubjects: [],
      studentCode: "RAV-001",
      updatedAt: ts,
    });
    await db.collection("user_sessions").doc(OTHER_STUDENT_UID).set({
      uid: OTHER_STUDENT_UID,
      role: "STUDENT",
      profileId: "stu_2",
      displayName: "Diya Das",
      className: "KG-I",
      sectionName: "B",
      assignedClasses: [],
      assignedSubjects: [],
      studentCode: "RAV-002",
      updatedAt: ts,
    });
  });
}

test("Unauthenticated requests are denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("school_config").doc("main").get());
  await assertFails(unauthDb.collection("classes").get());
  await assertFails(unauthDb.collection("homeworks").get());
  await assertFails(unauthDb.collection("students").get());
});

test("Bootstrapped Admin requires verified email; spoofed unverified email is rejected", async () => {
  const spoofedDb = testEnv
    .authenticatedContext("spoof_uid", {
      email: "sujithalder15@gmail.com",
      email_verified: false,
    })
    .firestore();

  const ts = nowPast();
  await assertFails(
    spoofedDb.collection("school_config").doc("main").set({
      schoolName: "রাধারানী আদর্শ বিদ্যামন্দির",
      schoolSubtitle: "Radharani Adarsha Vidyamandir",
      address: "Kolkata",
      phone: "9800000000",
      logoKey: "lotus_lamp",
      homeworkSubmissionEnabled: true,
      academicSession: "2026",
      updatedBy: "spoof_uid",
      updatedAt: ts,
    })
  );

  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: "sujithalder15@gmail.com",
      email_verified: true,
    })
    .firestore();

  await assertSucceeds(
    adminDb.collection("school_config").doc("main").set({
      schoolName: "রাধারানী আদর্শ বিদ্যামন্দির",
      schoolSubtitle: "Radharani Adarsha Vidyamandir",
      address: "Kolkata",
      phone: "9800000000",
      logoKey: "lotus_lamp",
      homeworkSubmissionEnabled: true,
      academicSession: "2026",
      updatedBy: ADMIN_UID,
      updatedAt: ts,
    })
  );
});

test("Privilege escalation & shadow updates are blocked", async () => {
  await seedSchoolUsers();
  const studentDb = testEnv.authenticatedContext(STUDENT_UID).firestore();
  const ts = nowPast();

  // Student cannot claim ADMIN role
  await assertFails(
    studentDb.collection("user_sessions").doc(STUDENT_UID).set({
      uid: STUDENT_UID,
      role: "ADMIN",
      profileId: "admin",
      displayName: "Hacker",
      className: "",
      sectionName: "",
      assignedClasses: [],
      assignedSubjects: [],
      updatedAt: ts,
    })
  );

  // Student cannot spoof another class in user_sessions
  await assertFails(
    studentDb.collection("user_sessions").doc(STUDENT_UID).set({
      uid: STUDENT_UID,
      role: "STUDENT",
      profileId: "stu_1",
      displayName: "Aarav Roy",
      className: "KG-I",
      sectionName: "A",
      assignedClasses: [],
      assignedSubjects: [],
      updatedAt: ts,
    })
  );

  // Student cannot list students or login_lookup (PII protection)
  await assertFails(studentDb.collection("students").get());
  await assertFails(studentDb.collection("teachers").get());
  await assertFails(studentDb.collection("login_lookup").get());
  await assertFails(studentDb.collection("students").doc("stu_2").get());
});

test("Teacher homework CRUD & Student class/section isolation work with exact queries", async () => {
  await seedSchoolUsers();
  const ts = nowPast();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID).firestore();
  const studentDb = testEnv.authenticatedContext(STUDENT_UID).firestore();
  const otherStudentDb = testEnv.authenticatedContext(OTHER_STUDENT_UID).firestore();

  // Teacher can publish homework for assigned Class V + Mathematics
  await assertSucceeds(
    teacherDb.collection("homeworks").doc("hw_1").set({
      title: "Exercise 6.2",
      description: "Solve Q1 to Q10",
      className: "Class V",
      sectionName: "A",
      subjectName: "Mathematics",
      dateKey: "2026-12-01",
      teacherId: "tch_1",
      teacherName: "Ananya Sen",
      attachmentMetas: [],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Teacher CANNOT publish homework for unassigned Class III or unassigned Science
  await assertFails(
    teacherDb.collection("homeworks").doc("hw_unassigned").set({
      title: "Science Ch 1",
      description: "Read chapter",
      className: "Class III",
      sectionName: "A",
      subjectName: "Science",
      dateKey: "2026-12-01",
      teacherId: "tch_1",
      teacherName: "Ananya Sen",
      attachmentMetas: [],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject @DocumentId `id` field inside payload
  await assertFails(
    teacherDb.collection("homeworks").doc("hw_bad_id").set({
      id: "hw_bad_id",
      title: "Bad",
      description: "Should fail",
      className: "Class V",
      sectionName: "A",
      subjectName: "Mathematics",
      dateKey: "2026-12-01",
      teacherId: "tch_1",
      teacherName: "Ananya Sen",
      attachmentMetas: [],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Teacher query by teacherId succeeds
  await assertSucceeds(
    teacherDb.collection("homeworks").where("teacherId", "==", "tch_1").get()
  );

  // Student (Class V - A) filtered query succeeds; unfiltered query fails
  await assertSucceeds(
    studentDb
      .collection("homeworks")
      .where("className", "==", "Class V")
      .where("sectionName", "==", "A")
      .get()
  );
  await assertFails(studentDb.collection("homeworks").get());

  // Other student (KG-I - B) cannot read Class V - A homework
  await assertFails(otherStudentDb.collection("homeworks").doc("hw_1").get());
});

test("Homework view tracking, submission, teacher check/remark, and terminal lock", async () => {
  await seedSchoolUsers();
  const ts = nowPast();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID).firestore();
  const studentDb = testEnv.authenticatedContext(STUDENT_UID).firestore();

  // Student records viewed status
  await assertSucceeds(
    studentDb.collection("homework_views").doc("hw_1_stu_1").set({
      homeworkId: "hw_1",
      studentId: "stu_1",
      studentName: "Aarav Roy",
      studentCode: "RAV-001",
      className: "Class V",
      sectionName: "A",
      viewedAt: ts,
    })
  );

  // Student submits homework
  await assertSucceeds(
    studentDb.collection("homework_submissions").doc("hw_1_stu_1").set({
      homeworkId: "hw_1",
      homeworkTitle: "Exercise 6.2",
      studentId: "stu_1",
      studentName: "Aarav Roy",
      studentCode: "RAV-001",
      className: "Class V",
      sectionName: "A",
      subjectName: "Mathematics",
      note: "Completed all sums neatly",
      status: "SUBMITTED",
      teacherRemark: "",
      submittedAt: ts,
      updatedAt: ts,
    })
  );

  // Student cannot mark own submission CHECKED
  await assertFails(
    studentDb.collection("homework_submissions").doc("hw_1_stu_1").update({
      status: "CHECKED",
      teacherRemark: "Self approved",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Teacher can query homework_views, homework_submissions, and students scoped by className
  await assertSucceeds(
    teacherDb
      .collection("homework_views")
      .where("homeworkId", "==", "hw_1")
      .where("className", "==", "Class V")
      .get()
  );
  await assertFails(
    teacherDb.collection("homework_views").where("homeworkId", "==", "hw_1").get()
  );
  await assertSucceeds(
    teacherDb
      .collection("homework_submissions")
      .where("homeworkId", "==", "hw_1")
      .where("className", "==", "Class V")
      .get()
  );
  await assertSucceeds(
    teacherDb
      .collection("students")
      .where("className", "==", "Class V")
      .where("sectionName", "==", "A")
      .get()
  );

  // Teacher marks submission CHECKED with remark
  await assertSucceeds(
    teacherDb.collection("homework_submissions").doc("hw_1_stu_1").update({
      status: "CHECKED",
      teacherRemark: "Very good work!",
      checkedByTeacherId: "tch_1",
      checkedByTeacherName: "Ananya Sen",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Student cannot edit submission once CHECKED
  await assertFails(
    studentDb.collection("homework_submissions").doc("hw_1_stu_1").update({
      note: "Edited after check",
      status: "SUBMITTED",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Notifications filtered query succeeds for Student and unfiltered fails", async () => {
  await seedSchoolUsers();
  const ts = nowPast();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID).firestore();
  const studentDb = testEnv.authenticatedContext(STUDENT_UID).firestore();

  await assertSucceeds(
    teacherDb.collection("notifications").doc("notif_1").set({
      title: "New Homework",
      message: "New Mathematics homework has been added for Class V-A.",
      targetRole: "STUDENT",
      className: "Class V",
      sectionName: "A",
      homeworkId: "hw_1",
      senderName: "Ananya Sen",
      createdAt: ts,
    })
  );

  await assertSucceeds(
    studentDb
      .collection("notifications")
      .where("className", "in", ["Class V", "ALL"])
      .get()
  );
  await assertFails(studentDb.collection("notifications").get());
});

test("Admin login_lookup write and signed-in single-doc get succeed while list fails", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: "sujithalder15@gmail.com",
      email_verified: true,
    })
    .firestore();
  const ts = nowPast();
  await assertSucceeds(
    adminDb.collection("login_lookup").doc("stu_RAV_101").set({
      role: "STUDENT",
      profileId: "stu_sample_001",
      displayName: "Aarav Chatterjee",
      className: "KG-I",
      sectionName: "A",
      studentCode: "RAV-101",
      passwordSalt: "salt1234",
      passwordHash: "d".repeat(64),
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  const anySignedInDb = testEnv.authenticatedContext("fresh_user").firestore();
  await assertSucceeds(anySignedInDb.collection("login_lookup").doc("stu_RAV_101").get());
  await assertFails(anySignedInDb.collection("login_lookup").get());
});
