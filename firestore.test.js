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

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validReelPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    creatorHandle: "@creator_india",
    creatorName: "Sample Creator",
    caption: "Neon dance reel from Mumbai #TikTokIndia",
    hashtags: ["#TikTokIndia", "#Mumbai"],
    audioTrack: "Monsoon Neon Mix • DJ Tejas",
    filterName: "Mumbai Neon",
    privacy: "Everyone",
    allowComments: true,
    allowDuet: true,
    videoUrl: "https://firebasestorage.googleapis.com/v0/b/test/o/reel_1.mp4",
    storagePath: `reels/${uid}/reel_1.mp4`,
    durationSeconds: 15,
    trimStartMs: 0,
    trimEndMs: 15000,
    likesCount: 0,
    commentsCount: 0,
    sharesCount: 0,
    createdAt: now,
    updatedAt: now,
    ...overrides,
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

test("Unauthenticated users cannot read or write reels or user profiles", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("reels").where("privacy", "==", "Everyone").get());
  await assertFails(unauthDb.collection("reels").doc("reel_1").set(validReelPayload(ALICE_UID)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
});

test("Authenticated creator can publish reel with valid Kotlin-aligned payload and optional coverUrl", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("reels").doc("reel_alice_1").set(
      validReelPayload(ALICE_UID, {
        coverUrl: "https://firebasestorage.googleapis.com/v0/b/test/o/cover_1.jpg",
      })
    )
  );

  // Partial update of caption & privacy succeeds while preserving userId & createdAt
  await assertSucceeds(
    aliceDb.collection("reels").doc("reel_alice_1").update({
      caption: "Updated caption #BharatCreators",
      privacy: "Friends",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Rejects ghost fields, @DocumentId 'id' inside payload, future timestamps, and spoofed userId", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Ghost field isVerified
  await assertFails(
    aliceDb.collection("reels").doc("reel_bad_1").set(validReelPayload(ALICE_UID, { isVerified: true }))
  );

  // @DocumentId `id` field inside body must be rejected
  await assertFails(
    aliceDb.collection("reels").doc("reel_bad_2").set(validReelPayload(ALICE_UID, { id: "reel_bad_2" }))
  );

  // Spoofed owner UID
  await assertFails(
    aliceDb.collection("reels").doc("reel_bad_3").set(validReelPayload(BOB_UID))
  );

  // Future timestamp
  await assertFails(
    aliceDb.collection("reels").doc("reel_bad_4").set(
      validReelPayload(ALICE_UID, { createdAt: new Date(Date.now() + 60000) })
    )
  );
});

test("Cross-user isolation: Alice cannot edit, delete, or read Bob's Only Me reel, nor run unfiltered list when private docs exist", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("reels").doc("bob_private").set(
      validReelPayload(BOB_UID, { privacy: "Only Me" })
    );
    await context.firestore().collection("reels").doc("bob_public").set(
      validReelPayload(BOB_UID, { privacy: "Everyone" })
    );
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await assertFails(aliceDb.collection("reels").doc("bob_private").get());
  await assertSucceeds(aliceDb.collection("reels").doc("bob_public").get());
  await assertFails(
    aliceDb.collection("reels").doc("bob_public").update({
      caption: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(aliceDb.collection("reels").doc("bob_public").delete());

  // Filtered queries succeed
  await assertSucceeds(aliceDb.collection("reels").where("userId", "==", ALICE_UID).get());
  await assertSucceeds(aliceDb.collection("reels").where("privacy", "==", "Everyone").get());

  // Unfiltered query must fail
  await assertFails(aliceDb.collection("reels").get());
});

test("User profile rules enforce strict owner-only read and write", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Sample Creator",
      handle: "@creator_india",
      bio: "Creator",
      city: "Mumbai",
      createdAt: now,
      updatedAt: now,
    })
  );

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
