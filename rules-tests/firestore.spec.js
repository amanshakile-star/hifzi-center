const {
  assertFails,
  assertSucceeds,
  initializeTestEnvironment,
} = require("@firebase/rules-unit-testing");
const fs = require("fs");
const path = require("path");
const { doc, getDoc, setDoc, updateDoc, deleteDoc, serverTimestamp } = require("firebase/firestore");

let testEnv;
const PROJECT_ID = "hifzi-tracker";
const RULES_PATH = path.resolve(__dirname, "../firestore.rules");

describe("Hifzi Center Firestore Security Rules Suite", () => {
  before(async () => {
    testEnv = await initializeTestEnvironment({
      projectId: PROJECT_ID,
      firestore: {
        rules: fs.readFileSync(RULES_PATH, "utf8"),
        host: "127.0.0.1",
        port: 8080,
      },
    });
  });

  beforeEach(async () => {
    await testEnv.clearFirestore();

    // Seed baseline entities in context with security rules disabled
    await testEnv.withSecurityRulesDisabled(async (context) => {
      const db = context.firestore();

      // 1. Teacher Manager
      await setDoc(doc(db, "profiles/manager_uid"), {
        id: "manager_uid",
        email: "manager@hifzi.org",
        name: "Principal Ibrahim",
        role: "TEACHER_MANAGER",
        status: "ACTIVE",
        assigned_teacher_id: null,
      });

      // 2. Assigned Teacher 1
      await setDoc(doc(db, "profiles/teacher_1"), {
        id: "teacher_1",
        email: "teacher1@hifzi.org",
        name: "Ustadh Ahmad",
        role: "TEACHER",
        status: "ACTIVE",
        assigned_teacher_id: null,
      });

      // 3. Unassigned Teacher 2
      await setDoc(doc(db, "profiles/teacher_2"), {
        id: "teacher_2",
        email: "teacher2@hifzi.org",
        name: "Ustadh Bilal",
        role: "TEACHER",
        status: "ACTIVE",
        assigned_teacher_id: null,
      });

      // 4. Student 1 (Assigned to Teacher 1)
      await setDoc(doc(db, "profiles/student_1"), {
        id: "student_1",
        email: "student1@hifzi.org",
        name: "Zayd",
        role: "STUDENT",
        status: "ACTIVE",
        assigned_teacher_id: "teacher_1",
      });

      await setDoc(doc(db, "student_profiles/student_1"), {
        user_id: "student_1",
        assigned_teacher_id: "teacher_1",
        target_sabaq: "1 Page",
        target_sabqi: "0.5 Juz",
        target_manzil: "1 Juz",
        total_ayahs_memorized: 50,
        total_surahs_completed: 1,
        current_juz: 1,
      });

      // 5. Assignment for Student 1 with Teacher 1
      await setDoc(doc(db, "assignments/assign_100"), {
        id: "assign_100",
        student_id: "student_1",
        teacher_id: "teacher_1",
        surah_number: 1,
        surah_name: "Al-Fatihah",
        start_ayah: 1,
        end_ayah: 7,
        log_type: "SABAQ",
        status: "ASSIGNED",
      });
    });
  });

  after(async () => {
    if (testEnv) {
      await testEnv.cleanup();
    }
  });

  // 1. REGISTRATION AND ACCOUNT ACTIVATION
  describe("Registration & Account Activation", () => {
    it("Student can self-register with role STUDENT and status PENDING", async () => {
      const studentCtx = testEnv.authenticatedContext("new_student", { email: "new@student.org" });
      const db = studentCtx.firestore();

      await assertSucceeds(
        setDoc(doc(db, "profiles/new_student"), {
          id: "new_student",
          name: "New Student",
          email: "new@student.org",
          role: "STUDENT",
          status: "PENDING",
          assigned_teacher_id: null,
          created_at: serverTimestamp(),
          updated_at: serverTimestamp(),
        })
      );
    });

    it("MALICIOUS: Self-registration with status ACTIVE is REJECTED", async () => {
      const studentCtx = testEnv.authenticatedContext("hacker_std", { email: "hacker@test.com" });
      const db = studentCtx.firestore();

      await assertFails(
        setDoc(doc(db, "profiles/hacker_std"), {
          id: "hacker_std",
          name: "Hacker",
          email: "hacker@test.com",
          role: "STUDENT",
          status: "ACTIVE", // Violates PENDING requirement
          assigned_teacher_id: null,
          created_at: serverTimestamp(),
          updated_at: serverTimestamp(),
        })
      );
    });

    it("MALICIOUS: Self-registration with role TEACHER is REJECTED", async () => {
      const studentCtx = testEnv.authenticatedContext("fake_teacher", { email: "fake@test.com" });
      const db = studentCtx.firestore();

      await assertFails(
        setDoc(doc(db, "profiles/fake_teacher"), {
          id: "fake_teacher",
          name: "Fake Teacher",
          email: "fake@test.com",
          role: "TEACHER", // Role escalation
          status: "PENDING",
          assigned_teacher_id: null,
          created_at: serverTimestamp(),
          updated_at: serverTimestamp(),
        })
      );
    });

    it("Teacher Manager can approve PENDING student and assign teacher", async () => {
      await testEnv.withSecurityRulesDisabled(async (context) => {
        await setDoc(doc(context.firestore(), "profiles/pending_user"), {
          id: "pending_user",
          email: "p@student.org",
          name: "Pending",
          role: "STUDENT",
          status: "PENDING",
          assigned_teacher_id: null,
        });
      });

      const managerCtx = testEnv.authenticatedContext("manager_uid");
      const db = managerCtx.firestore();

      await assertSucceeds(
        updateDoc(doc(db, "profiles/pending_user"), {
          status: "ACTIVE",
          assigned_teacher_id: "teacher_1",
          updated_at: serverTimestamp(),
        })
      );
    });
  });

  // 2. TEACHER ISOLATION & STUDENT PROFILES
  describe("Teacher Student Isolation", () => {
    it("Teacher 1 can read assigned Student 1 profile", async () => {
      const t1 = testEnv.authenticatedContext("teacher_1").firestore();
      await assertSucceeds(getDoc(doc(t1, "profiles/student_1")));
    });

    it("Teacher 2 CANNOT read unassigned Student 1 profile", async () => {
      const t2 = testEnv.authenticatedContext("teacher_2").firestore();
      await assertFails(getDoc(doc(t2, "profiles/student_1")));
    });

    it("MALICIOUS: Student cannot forge total_ayahs_memorized in student_profiles", async () => {
      const std = testEnv.authenticatedContext("student_1").firestore();
      await assertFails(
        updateDoc(doc(std, "student_profiles/student_1"), {
          total_ayahs_memorized: 6236,
          updated_at: serverTimestamp(),
        })
      );
    });

    it("Student CAN update their own daily learning targets", async () => {
      const std = testEnv.authenticatedContext("student_1").firestore();
      await assertSucceeds(
        updateDoc(doc(std, "student_profiles/student_1"), {
          target_sabaq: "2 Pages",
          updated_at: serverTimestamp(),
        })
      );
    });
  });

  // 3. ASSIGNMENT & SUBMISSION WORKFLOW
  describe("Assignment & Submission Lifecycle", () => {
    it("Student 1 can submit audio recitation for their own assignment", async () => {
      const std = testEnv.authenticatedContext("student_1").firestore();

      await assertSucceeds(
        updateDoc(doc(std, "assignments/assign_100"), {
          status: "SUBMITTED",
          submission_timestamp: serverTimestamp(),
          audio_recording_path: "recordings/assign_100_take1.m4a",
          student_notes: "Completed with Tajweed",
        })
      );

      await assertSucceeds(
        setDoc(doc(std, "submissions/sub_100"), {
          id: "sub_100",
          assignment_id: "assign_100",
          student_id: "student_1",
          teacher_id: "teacher_1",
          surah_number: 1,
          start_ayah: 1,
          end_ayah: 7,
          log_type: "SABAQ",
          audio_recording_url: "recordings/assign_100_take1.m4a",
          status: "SUBMITTED",
          attempt_number: 1,
          submitted_at: serverTimestamp(),
          reviewed_at: null,
          feedback: null,
        })
      );
    });

    it("MALICIOUS: Student cannot submit recitation for another student's assignment", async () => {
      const std2 = testEnv.authenticatedContext("student_2").firestore();
      await assertFails(
        setDoc(doc(std2, "submissions/sub_hack"), {
          id: "sub_hack",
          assignment_id: "assign_100",
          student_id: "student_2",
          teacher_id: "teacher_1",
          surah_number: 1,
          start_ayah: 1,
          end_ayah: 7,
          audio_recording_url: "recordings/fake.m4a",
          status: "SUBMITTED",
          attempt_number: 1,
          submitted_at: serverTimestamp(),
        })
      );
    });

    it("MALICIOUS: Student cannot self-approve recitation or create verified progress", async () => {
      const std = testEnv.authenticatedContext("student_1").firestore();
      await assertFails(
        setDoc(doc(std, "verified_progress/ver_self"), {
          id: "ver_self",
          student_id: "student_1",
          verified_by_teacher_id: "student_1",
          surah_number: 1,
          start_ayah: 1,
          end_ayah: 7,
          status: "VERIFIED",
          verified_timestamp: serverTimestamp(),
        })
      );
    });

    it("Assigned Teacher 1 can review submission and verify progress", async () => {
      const t1 = testEnv.authenticatedContext("teacher_1").firestore();

      await assertSucceeds(
        setDoc(doc(t1, "teacher_reviews/rev_100"), {
          id: "rev_100",
          assignment_id: "assign_100",
          student_id: "student_1",
          teacher_id: "teacher_1",
          teacher_name: "Ustadh Ahmad",
          rating: 5,
          grade: "EXCELLENT",
          written_feedback: "MashaAllah, perfect recitation",
          voice_feedback_url: null,
          reviewed_at: serverTimestamp(),
        })
      );

      await assertSucceeds(
        setDoc(doc(t1, "verified_progress/ver_student_1_1_1_7"), {
          id: "ver_student_1_1_1_7",
          student_id: "student_1",
          verified_by_teacher_id: "teacher_1",
          surah_number: 1,
          start_ayah: 1,
          end_ayah: 7,
          status: "VERIFIED",
          notes: "Mumtaz",
          verified_timestamp: serverTimestamp(),
        })
      );
    });

    it("MALICIOUS: Unassigned Teacher 2 CANNOT verify progress for Student 1", async () => {
      const t2 = testEnv.authenticatedContext("teacher_2").firestore();
      await assertFails(
        setDoc(doc(t2, "verified_progress/ver_illegal"), {
          id: "ver_illegal",
          student_id: "student_1",
          verified_by_teacher_id: "teacher_2",
          surah_number: 1,
          start_ayah: 1,
          end_ayah: 7,
          status: "VERIFIED",
          verified_timestamp: serverTimestamp(),
        })
      );
    });
  });

  // 4. AUDIT LOG INTEGRITY & TAMPER-RESISTANCE
  describe("Audit Log Integrity", () => {
    it("User can append an authentic audit log as themselves", async () => {
      const std = testEnv.authenticatedContext("student_1").firestore();
      await assertSucceeds(
        setDoc(doc(std, "audit_logs/audit_1"), {
          id: "audit_1",
          actor_user_id: "student_1",
          action: "SUBMIT_ASSIGNMENT",
          target_user_id: "student_1",
          details: "Submitted assignment 100",
          timestamp: serverTimestamp(),
        })
      );
    });

    it("MALICIOUS: User cannot forge audit log with another actor_user_id", async () => {
      const std = testEnv.authenticatedContext("student_1").firestore();
      await assertFails(
        setDoc(doc(std, "audit_logs/audit_forge"), {
          id: "audit_forge",
          actor_user_id: "teacher_1",
          action: "DELETE_ASSIGNMENT",
          timestamp: serverTimestamp(),
        })
      );
    });

    it("MALICIOUS: Audit log cannot be modified or deleted by anyone", async () => {
      await testEnv.withSecurityRulesDisabled(async (context) => {
        await setDoc(doc(context.firestore(), "audit_logs/audit_permanent"), {
          id: "audit_permanent",
          actor_user_id: "manager_uid",
          action: "SYSTEM_INIT",
          timestamp: new Date(),
        });
      });

      const manager = testEnv.authenticatedContext("manager_uid").firestore();

      await assertFails(
        updateDoc(doc(manager, "audit_logs/audit_permanent"), {
          details: "Tampered details",
        })
      );

      await assertFails(deleteDoc(doc(manager, "audit_logs/audit_permanent")));
    });
  });

  // 5. PRIVILEGE BOUNDARIES & UNAUTHENTICATED RESTRICTIONS
  describe("Privilege Boundaries & Unauthenticated Restrictions", () => {
    it("Unauthenticated user is denied access to profiles and assignments", async () => {
      const anonDb = testEnv.unauthenticatedContext().firestore();
      await assertFails(getDoc(doc(anonDb, "profiles/student_1")));
      await assertFails(getDoc(doc(anonDb, "assignments/assign_100")));
    });

    it("MALICIOUS: Teacher cannot escalate their own role to TEACHER_MANAGER", async () => {
      const t1 = testEnv.authenticatedContext("teacher_1").firestore();
      await assertFails(
        updateDoc(doc(t1, "profiles/teacher_1"), {
          role: "TEACHER_MANAGER",
        })
      );
    });

    it("MALICIOUS: Teacher cannot assign students to themselves", async () => {
      const t1 = testEnv.authenticatedContext("teacher_1").firestore();
      await assertFails(
        updateDoc(doc(t1, "profiles/student_1"), {
          assigned_teacher_id: "teacher_1",
        })
      );
    });

    it("MALICIOUS: Verified progress cannot be modified or deleted by any user", async () => {
      await testEnv.withSecurityRulesDisabled(async (context) => {
        await setDoc(doc(context.firestore(), "verified_progress/ver_locked"), {
          id: "ver_locked",
          student_id: "student_1",
          verified_by_teacher_id: "teacher_1",
          surah_number: 1,
          start_ayah: 1,
          end_ayah: 7,
          status: "VERIFIED",
        });
      });

      const teacher1 = testEnv.authenticatedContext("teacher_1").firestore();
      await assertFails(
        updateDoc(doc(teacher1, "verified_progress/ver_locked"), {
          status: "REVOKED",
        })
      );
      await assertFails(deleteDoc(doc(teacher1, "verified_progress/ver_locked")));
    });
  });

  // 6. STUDENT LESSON TARGET LOCKS, PRIVATE STUDENT TASKS & NOTIFICATIONS
  describe("Student Lesson Target Locks, Private Student Tasks & Notifications", () => {
    it("SECURITY: Student cannot overwrite teacher-controlled targets in student_profiles", async () => {
      const s1 = testEnv.authenticatedContext("student_1").firestore();
      await assertFails(
        updateDoc(doc(s1, "student_profiles/student_1"), {
          target_sabaq: "Al-Fatihah (1-7)",
        })
      );
    });

    it("WORKFLOW: Assigned teacher CAN update student_profiles lesson limits, unassigned teacher CANNOT", async () => {
      const t1 = testEnv.authenticatedContext("teacher_1").firestore();
      await assertSucceeds(
        updateDoc(doc(t1, "student_profiles/student_1"), {
          target_sabaq: "Al-Baqarah (1-10)",
          target_sabqi: "Al-Baqarah (11-20)",
          target_manzil: "Al-Mulk (1-30)",
        })
      );

      const t2 = testEnv.authenticatedContext("teacher_2").firestore();
      await assertFails(getDoc(doc(t2, "student_profiles/student_1")));
      await assertFails(
        updateDoc(doc(t2, "student_profiles/student_1"), {
          target_sabaq: "Hijacked",
        })
      );
    });

    it("PRIVACY: Private student tasks are isolated strictly to the owning student", async () => {
      const s1 = testEnv.authenticatedContext("student_1").firestore();
      await assertSucceeds(
        setDoc(doc(s1, "student_private_tasks/student_1/tasks/pt_1"), {
          id: "pt_1",
          student_id: "student_1",
          title: "Personal Surah Al-Kahf Friday Review",
          goal_type: "READING",
          surah_number: 18,
          start_ayah: 1,
          end_ayah: 10,
          target_sessions: 3,
          completed_sessions: 0,
          is_completed: false,
        })
      );
      await assertSucceeds(getDoc(doc(s1, "student_private_tasks/student_1/tasks/pt_1")));

      // Teachers and Teacher Managers MUST NOT read private student tasks
      const t1 = testEnv.authenticatedContext("teacher_1").firestore();
      const mgr = testEnv.authenticatedContext("manager_uid").firestore();
      await assertFails(getDoc(doc(t1, "student_private_tasks/student_1/tasks/pt_1")));
      await assertFails(getDoc(doc(mgr, "student_private_tasks/student_1/tasks/pt_1")));
    });

    it("NOTIFICATIONS: Teacher can notify student, student can mark read, student cannot read or forge others", async () => {
      const t1 = testEnv.authenticatedContext("teacher_1").firestore();
      await assertSucceeds(
        setDoc(doc(t1, "notifications/notif_1"), {
          id: "notif_1",
          recipient_id: "student_1",
          sender_id: "teacher_1",
          sender_name: "Ustadh Ahmad",
          type: "LESSON_UPDATED",
          title: "Lesson Updated",
          message: "Sabaq updated to Al-Baqarah 1-10",
          target_route: "assigned_lessons",
          related_id: "",
          is_read: false,
          created_at: Date.now(),
        })
      );

      const s1 = testEnv.authenticatedContext("student_1").firestore();
      await assertSucceeds(getDoc(doc(s1, "notifications/notif_1")));
      await assertSucceeds(updateDoc(doc(s1, "notifications/notif_1"), { is_read: true }));

      const t2 = testEnv.authenticatedContext("teacher_2").firestore();
      await assertFails(getDoc(doc(t2, "notifications/notif_1")));
    });
  });
});

