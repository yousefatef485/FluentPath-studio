const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validUserProgress(uid, now = new Date(Date.now() - 2000)) {
  return {
    userId: uid,
    displayName: "Yousef",
    currentLevel: "B1",
    accent: "US",
    xp: 0,
    streakDays: 1,
    lastActiveDate: "2026-12-01",
    completedLessonIds: [],
    masteredWordIds: [],
    completedReadingIds: [],
    completedSpeakingIds: [],
    createdAt: now,
    updatedAt: now,
  };
}

function validBookmark(now = new Date(Date.now() - 2000)) {
  return {
    word: "Accomplish",
    phonetic: "/əˈkɑːm.plɪʃ/",
    arabicMeaning: "يُنجز / يُحقق",
    example: "You can accomplish anything with consistency.",
    category: "A1–A2: Everyday Essentials",
    createdAt: now,
    updatedAt: now,
  };
}

function validWritingEntry(now = new Date(Date.now() - 2000)) {
  return {
    level: "B1",
    originalText: "I am practicing english every morning.",
    correctedText: "I practice English every morning.",
    feedbackArabic: "أحسنت! انتبه لكتابة English بحرف كبير.",
    score: 88,
    createdAt: now,
    updatedAt: now,
  };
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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validUserProgress(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("bookmarks").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("writing_history").get()
  );
});

test("Owner can create, read, and partially update their own UserProgress", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserProgress(ALICE_UID, created))
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Partial update mirroring Kotlin ProgressRepository
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      xp: 120,
      currentLevel: "B2",
      accent: "UK",
      completedLessonIds: ["a1-1", "a1-2"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject listing /users root collection
  await assertFails(aliceDb.collection("users").get());
});

test("UserProgress rejects ghost fields, id field, immutable mutations, invalid enums, and future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Ghost field / shadow write
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...validUserProgress(ALICE_UID, created),
      isAdmin: true,
    })
  );

  // Invalid CEFR level
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...validUserProgress(ALICE_UID, created),
      currentLevel: "Z9",
    })
  );

  // Future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set(
      validUserProgress(ALICE_UID, new Date(Date.now() + 60000))
    )
  );

  // Valid create, then attempt immutable field mutation
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserProgress(ALICE_UID, created))
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      userId: BOB_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Cross-user access is denied across profile, bookmarks, and writing history", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(BOB_UID).set(validUserProgress(BOB_UID));
    await db
      .collection("users")
      .doc(BOB_UID)
      .collection("bookmarks")
      .doc("word_w1")
      .set(validBookmark());
    await db
      .collection("users")
      .doc(BOB_UID)
      .collection("writing_history")
      .doc("entry_1")
      .set(validWritingEntry());
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).update({ xp: 999, updatedAt: new Date(Date.now() - 1000) })
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("bookmarks").get()
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("bookmarks").doc("word_w1").delete()
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("writing_history").get()
  );
});

test("Owner can list empty/populated bookmarks, create, delete, and @DocumentId id key is rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bookmarksCol = aliceDb.collection("users").doc(ALICE_UID).collection("bookmarks");

  // Empty subcollection list must succeed
  await assertSucceeds(bookmarksCol.get());

  // Valid create
  await assertSucceeds(bookmarksCol.doc("word_w1").set(validBookmark()));

  // Reject @DocumentId "id" inside payload
  await assertFails(
    bookmarksCol.doc("word_w2").set({
      id: "word_w2",
      ...validBookmark(),
    })
  );

  // List & delete succeed
  await assertSucceeds(bookmarksCol.get());
  await assertSucceeds(bookmarksCol.doc("word_w1").delete());
});

test("Owner can create, list, and delete writing_history entries and invalid score is rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const historyCol = aliceDb.collection("users").doc(ALICE_UID).collection("writing_history");

  // Empty subcollection list must succeed
  await assertSucceeds(historyCol.get());

  // Valid create
  await assertSucceeds(historyCol.doc("eval_1").set(validWritingEntry()));

  // Reject out-of-range score
  await assertFails(
    historyCol.doc("eval_bad").set({
      ...validWritingEntry(),
      score: 150,
    })
  );

  // List & delete succeed
  await assertSucceeds(historyCol.get());
  await assertSucceeds(historyCol.doc("eval_1").delete());
});

test("app_config/latest_release and curriculum collections are read-only and reject all client writes", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("app_config").doc("latest_release").set({
      versionCode: 2,
      versionName: "1.0.2",
      releaseNotes: "New features",
      downloadUrl: "https://github.com/yousefatef485/FluentPath/releases/latest",
    });
    await db.collection("curriculum_vocab").doc("cloud_v1").set({
      word: "Resilient",
      phonetic: "/rɪˈzɪl.jənt/",
      arabicMeaning: "مرن وقادر على التعافي",
      exampleEn: "Resilient learners keep improving daily.",
      exampleAr: "المتعلمون المرنون يتحسنون يومياً.",
      level: "B2",
      domain: "daily_life",
    });
    await db.collection("curriculum_lessons").doc("cloud_l1").set({
      level: "B2",
      titleEn: "Mixed Conditionals",
      titleAr: "الجمل الشرطية المختلطة",
      explanationAr: "تُستخدم للربط بين شرط في الماضي ونتيجة في الحاضر.",
      examplesJson: "[]",
      quizJson: "[]",
    });
  });

  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Read allowed for latest_release & curriculum collections
  await assertSucceeds(unauthDb.collection("app_config").doc("latest_release").get());
  await assertSucceeds(aliceDb.collection("app_config").doc("latest_release").get());
  await assertSucceeds(unauthDb.collection("curriculum_vocab").get());
  await assertSucceeds(aliceDb.collection("curriculum_lessons").get());

  // Other app_config docs & listing app_config must fail
  await assertFails(aliceDb.collection("app_config").doc("secrets").get());
  await assertFails(aliceDb.collection("app_config").get());

  // All client writes must fail
  await assertFails(
    aliceDb.collection("app_config").doc("latest_release").set({ versionCode: 99 })
  );
  await assertFails(
    aliceDb.collection("curriculum_vocab").doc("hack").set({ word: "hack" })
  );
  await assertFails(
    aliceDb.collection("curriculum_lessons").doc("hack").set({ titleEn: "hack" })
  );
  await assertSucceeds(unauthDb.collection("cloud_books").get());
  await assertSucceeds(aliceDb.collection("cloud_books").get());
  await assertFails(
    aliceDb.collection("cloud_books").doc("hack").set({ title: "hack" })
  );
});
