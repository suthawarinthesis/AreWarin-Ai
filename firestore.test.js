const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_arewarin_01";
const BOB_UID = "bob_arewarin_02";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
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

test("Unauthenticated users cannot read or write any AreWarin collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("conversations").get()
  );
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("memories").get()
  );
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("study_plans").get()
  );
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("schedules").get()
  );
});

test("UserProfile: owner create, partial updates, and privilege/shadow-field protections", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(5000);

  // Valid create (FREE tier only)
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Warin Learner",
      email: "warin@example.com",
      depthLevel: "UNIVERSITY",
      answerMode: "STEP_BY_STEP",
      focusSubjects: ["Cell Biology", "Genetics"],
      memoryEnabled: true,
      onboardingDone: true,
      serviceTier: "FREE",
      aiCallsToday: 0,
      visionCallsToday: 0,
      visualCallsToday: 0,
      lastUsageDate: "2026-12-10",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Owner read succeeds; Bob read denied; list users denied
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).get());
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(alice.collection("users").get());

  // Valid preferences update including firstName, lastName, nickname
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      firstName: "สุธาวรินทร์",
      lastName: "สุขใจ",
      nickname: "วริน",
      displayName: "สุธาวรินทร์ สุขใจ",
      depthLevel: "RESEARCH",
      memoryEnabled: false,
      updatedAt: pastDate(1000),
    })
  );

  // Valid usage counter update
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      aiCallsToday: 3,
      visualCallsToday: 1,
      lastUsageDate: "2026-12-10",
      updatedAt: pastDate(500),
    })
  );

  // Reject self-upgrade to PREMIUM
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      serviceTier: "PREMIUM",
      updatedAt: pastDate(500),
    })
  );

  // Reject shadow ghost field
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(500),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(100),
      updatedAt: pastDate(100),
    })
  );

  // Reject future timestamp
  await assertFails(
    bob.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      depthLevel: "SCHOOL",
      answerMode: "CONCISE",
      memoryEnabled: true,
      onboardingDone: true,
      serviceTier: "FREE",
      aiCallsToday: 0,
      visionCallsToday: 0,
      visualCallsToday: 0,
      lastUsageDate: "2026-12-10",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Conversations and Messages: create, list, visual attachment update, and cross-user denial", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(4000);

  const convRef = alice
    .collection("users")
    .doc(ALICE_UID)
    .collection("conversations")
    .doc("conv_bio_1");

  await assertSucceeds(
    convRef.set({
      userId: ALICE_UID,
      title: "DNA Replication Mechanisms",
      module: "BIOLOGY",
      bioDomain: "MOLECULAR_BIOLOGY",
      depthLevel: "UNIVERSITY",
      answerMode: "STEP_BY_STEP",
      lastMessagePreview: "อธิบายกลไก Helicase และ DNA Polymerase",
      messageCount: 1,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject extra @DocumentId 'id' field
  await assertFails(
    alice
      .collection("users")
      .doc(ALICE_UID)
      .collection("conversations")
      .doc("conv_bad")
      .set({
        id: "conv_bad",
        userId: ALICE_UID,
        title: "Invalid",
        module: "ASSISTANT",
        bioDomain: "",
        depthLevel: "SCHOOL",
        answerMode: "CONCISE",
        lastMessagePreview: "",
        messageCount: 0,
        createdAt: now,
        updatedAt: now,
      })
  );

  // Message create + visual update
  const msgRef = convRef.collection("messages").doc("msg_1");
  await assertSucceeds(
    msgRef.set({
      userId: ALICE_UID,
      role: "ASSISTANT",
      text: "DNA Replication เริ่มจากการคลายเกลียวคู่ด้วยเอนไซม์ Helicase...",
      answerMode: "STEP_BY_STEP",
      depthLevel: "UNIVERSITY",
      attachedImageAnalyzed: false,
      visualType: "DIAGRAM",
      visualTitle: "DNA Replication Fork",
      visualSubtitle: "เอนไซม์หลักและทิศทางการสังเคราะห์สายใหม่",
      visualNodes: [
        { id: "n1", label: "Helicase", detail: "คลายเกลียวคู่ DNA", group: "Enzyme" },
        { id: "n2", label: "DNA Polymerase III", detail: "สังเคราะห์สาย 5'->3'", group: "Enzyme" },
      ],
      visualLinks: [{ from: "n1", to: "n2", label: "เปิด Replication Fork" }],
      visualMetrics: [],
      citations: [
        {
          index: 1,
          title: "DNA replication mechanisms in eukaryotes",
          authors: "Bell SP, Labib K",
          journal: "Genetics",
          year: 2016,
          doi: "10.1534/genetics.115.186452",
          url: "https://doi.org/10.1534/genetics.115.186452",
          source: "OpenAlex",
        },
      ],
      createdAt: now,
    })
  );

  await assertSucceeds(
    msgRef.update({
      citations: [
        {
          index: 1,
          title: "Updated verified study",
          authors: "Smith A",
          journal: "Nature",
          year: 2024,
          doi: "10.1038/example",
          url: "https://doi.org/10.1038/example",
          source: "PubMed",
        },
      ],
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("conversations").get()
  );
  await assertSucceeds(convRef.collection("messages").get());

  // Cross-user denied
  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("conversations").get()
  );
  await assertFails(
    bob
      .collection("users")
      .doc(ALICE_UID)
      .collection("conversations")
      .doc("conv_bio_1")
      .collection("messages")
      .doc("msg_1")
      .get()
  );
});

test("Teaching Studio Lessons, Learning Memory, Study Plans, and Smart Timetable", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(3000);

  // 1. Teaching Lesson
  const lessonRef = alice
    .collection("users")
    .doc(ALICE_UID)
    .collection("lessons")
    .doc("lesson_dna_1");
  await assertSucceeds(
    lessonRef.set({
      userId: ALICE_UID,
      topic: "DNA Replication",
      subject: "Molecular Biology",
      depthLevel: "UNIVERSITY",
      currentStepIndex: 0,
      totalSteps: 3,
      completed: false,
      summary: "",
      steps: [
        {
          title: "1. โครงสร้างเกลียวคู่และจุดเริ่มต้น (Origin of Replication)",
          explanation: "DNA ประกอบด้วยสายพอลินิวคลีโอไทด์สองสายแบบ antiparallel",
          analogy: "เหมือนซิปเสื้อที่เปิดออกจากจุดเริ่มต้น",
          checkQuestion: "ทำไมสาย DNA จึงต้องสังเคราะห์ในทิศทาง 5' ไป 3'?",
          completed: false,
        },
      ],
      sideQuestions: [],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    lessonRef.update({
      currentStepIndex: 1,
      sideQuestions: [
        { stepIndex: 0, question: "Primase สร้างอะไร?", answer: "สร้าง RNA primer" },
      ],
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("lessons").get());

  // 2. Learning Memory
  const memRef = alice
    .collection("users")
    .doc(ALICE_UID)
    .collection("memories")
    .doc("mem_1");
  await assertSucceeds(
    memRef.set({
      userId: ALICE_UID,
      layer: "LEARNING",
      category: "Molecular Biology",
      title: "จุดที่ยังสับสนเรื่อง Okazaki Fragments",
      content: "ต้องทบทวนการเชื่อมด้วย DNA Ligase บน Lagging Strand",
      needsReview: true,
      sourceConversationId: "conv_bio_1",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    memRef.update({
      needsReview: false,
      content: "เข้าใจการเชื่อม Okazaki Fragments แล้ว",
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("memories").get());

  // 3. Study Plan
  const planRef = alice
    .collection("users")
    .doc(ALICE_UID)
    .collection("study_plans")
    .doc("plan_bio_14d");
  await assertSucceeds(
    planRef.set({
      userId: ALICE_UID,
      title: "แผนอ่านชีววิทยา 14 วัน",
      goal: "ทบทวนชีววิทยาครบก่อนสอบกลางภาค",
      subject: "Biology",
      totalDays: 14,
      targetDate: "2026-12-24",
      items: [
        {
          itemId: "item_1",
          dayNumber: 1,
          title: "Cell Structure & Organelles",
          subtopics: "Membrane, Mitochondria, Chloroplast",
          estimatedMinutes: 60,
          priority: "HIGH",
          done: false,
          scheduledInTimetable: false,
        },
      ],
      progressPercent: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    planRef.update({
      progressPercent: 100,
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("study_plans").get()
  );

  // 4. Smart Timetable Schedule
  const schedRef = alice
    .collection("users")
    .doc(ALICE_UID)
    .collection("schedules")
    .doc("sched_1");
  await assertSucceeds(
    schedRef.set({
      userId: ALICE_UID,
      title: "อ่าน Cell Structure & Organelles",
      category: "STUDY",
      dateIso: "2026-12-11",
      dayOfWeek: 5,
      startTime: "19:00",
      endTime: "20:00",
      notes: "เชื่อมจากแผนอ่านชีววิทยา 14 วัน",
      reminderEnabled: true,
      linkedPlanId: "plan_bio_14d",
      linkedPlanItemId: "item_1",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("schedules").get()
  );

  // Cross-user isolation on all 4 collections
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("lessons").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("memories").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("study_plans").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("schedules").get());
});
