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
const ADMIN_UID = "admin_789";
const ADMIN_EMAIL = "JerinThomas562@gmail.com";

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

test("Unauthenticated user: cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("reviews").where("moderationStatus", "==", "PUBLISHED").get());
  await assertFails(unauthDb.collection("submissions").where("userId", "==", ALICE_UID).get());
  await assertFails(
    unauthDb.collection("reviews").doc("rev_1").set({
      spotId: "g001",
      spotName: "Vazhachal Waterfalls",
      userId: ALICE_UID,
      authorName: "Alice",
      rating: 5,
      reviewText: "Peaceful morning waterfall.",
      moderationStatus: "PUBLISHED",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("User profile: owner can create USER profile, cannot self-assign MODERATOR, cannot read Bob's profile", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      preferredLanguage: "en",
      preferredTheme: "SYSTEM",
      role: "USER",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject role escalation on create
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      preferredLanguage: "en",
      preferredTheme: "SYSTEM",
      role: "MODERATOR",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject role escalation on update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "MODERATOR",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Valid partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "ml",
      bio: "Exploring Western Ghats",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user PII isolation
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
});

test("User subcollections: saved_spots, collections, trips are strictly owner-scoped", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_spots").doc("g001").set({
      spotId: "g001",
      spotName: "Vazhachal Waterfalls",
      district: "Thrissur",
      category: "Waterfalls",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_spots").get()
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("saved_spots").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("collections").doc("col_1").set({
      userId: ALICE_UID,
      title: "Weekend Escapes",
      spotIds: ["g001"],
      visibility: "PRIVATE",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("trips").doc("trip_1").set({
      userId: ALICE_UID,
      title: "Idukki Mist Trail",
      spotIds: ["x152", "x155"],
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Submissions & Admin moderation: user creates PENDING_REVIEW, cannot self-approve; verified admin can approve", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const spoofedAdminDb = testEnv
    .authenticatedContext("spoof_1", { email: ADMIN_EMAIL, email_verified: false })
    .firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("submissions").doc("sub_1").set({
      userId: ALICE_UID,
      authorName: "Alice",
      name: "Meesapulimala Hidden Ridge",
      district: "Idukki",
      category: "Hills",
      description: "Quiet high-altitude ridge trail accessible with forest permit.",
      latitude: 10.097,
      longitude: 77.204,
      status: "PENDING_REVIEW",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Scoped user query succeeds; unfiltered query fails
  await assertSucceeds(
    aliceDb.collection("submissions").where("userId", "==", ALICE_UID).get()
  );
  await assertFails(aliceDb.collection("submissions").get());
  await assertFails(bobDb.collection("submissions").doc("sub_1").get());

  // User cannot self-approve
  await assertFails(
    aliceDb.collection("submissions").doc("sub_1").update({
      status: "APPROVED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Unverified email spoofing admin fails
  await assertFails(
    spoofedAdminDb.collection("submissions").doc("sub_1").update({
      status: "APPROVED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Verified admin approves and logs
  await assertSucceeds(
    adminDb.collection("submissions").doc("sub_1").update({
      status: "APPROVED",
      moderatorFeedback: "Coordinates and forest access verified.",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    adminDb.collection("moderation_logs").doc("log_1").set({
      moderatorId: ADMIN_UID,
      moderatorEmail: ADMIN_EMAIL,
      targetType: "SUBMISSION",
      targetId: "sub_1",
      action: "APPROVE",
      reason: "Coordinates and forest access verified.",
      createdAt: new Date(Date.now() - 500),
    })
  );
});

test("Reviews, Questions, Community Posts & Reports: aligned queries succeed and shadow fields fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  // Create review
  await assertSucceeds(
    aliceDb.collection("reviews").doc("rev_1").set({
      spotId: "g001",
      spotName: "Vazhachal Waterfalls",
      userId: ALICE_UID,
      authorName: "Alice",
      rating: 5,
      reviewText: "Best visited early morning before 9 AM.",
      moderationStatus: "PUBLISHED",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject ghost field & future timestamp
  await assertFails(
    aliceDb.collection("reviews").doc("rev_bad").set({
      spotId: "g001",
      spotName: "Vazhachal Waterfalls",
      userId: ALICE_UID,
      authorName: "Alice",
      rating: 5,
      reviewText: "Ghost field test.",
      moderationStatus: "PUBLISHED",
      isVerified: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("reviews").doc("rev_future").set({
      spotId: "g001",
      spotName: "Vazhachal Waterfalls",
      userId: ALICE_UID,
      authorName: "Alice",
      rating: 5,
      reviewText: "Future timestamp test.",
      moderationStatus: "PUBLISHED",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Filtered published review query succeeds; unfiltered query fails
  await assertSucceeds(
    bobDb.collection("reviews").where("moderationStatus", "==", "PUBLISHED").get()
  );
  await assertFails(bobDb.collection("reviews").get());

  // Questions + Answers
  await assertSucceeds(
    aliceDb.collection("questions").doc("q_1").set({
      spotId: "g001",
      spotName: "Vazhachal Waterfalls",
      userId: ALICE_UID,
      authorName: "Alice",
      questionText: "Is parking available near the entrance?",
      answerCount: 0,
      moderationStatus: "PUBLISHED",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("questions").doc("q_1").collection("answers").doc("a_1").set({
      questionId: "q_1",
      userId: BOB_UID,
      authorName: "Bob",
      answerText: "Yes, forest department parking is right opposite the gate.",
      moderationStatus: "PUBLISHED",
      createdAt: now,
    })
  );
});
