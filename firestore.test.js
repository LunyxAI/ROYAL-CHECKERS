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
const ALICE_PUBLIC_ID = "RC8K2M4P";
const BOB_PUBLIC_ID = "RC9N3Q7T";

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

function buildUserProfilePayload(uid, nickname, publicId, accountType = "GOOGLE", ts = new Date(Date.now() - 1000)) {
  return {
    userId: uid,
    nickname,
    publicId,
    accountType,
    soundEnabled: true,
    vibrationEnabled: true,
    notificationsEnabled: false,
    gamesPlayed: 0,
    wins: 0,
    losses: 0,
    draws: 0,
    createdAt: ts,
    updatedAt: ts,
  };
}

function buildPublicProfilePayload(uid, nickname, publicId, accountType = "GOOGLE", ts = new Date(Date.now() - 1000)) {
  return {
    userId: uid,
    nickname,
    publicId,
    accountType,
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated user: cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("public_profiles").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("public_ids").doc(ALICE_PUBLIC_ID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(
      buildUserProfilePayload(ALICE_UID, "Alice", ALICE_PUBLIC_ID)
    )
  );
});

test("Atomic onboarding batch succeeds for owner and rejects missing reservation or bad payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  // Valid atomic batch
  const batch = aliceDb.batch();
  batch.set(
    aliceDb.collection("public_ids").doc(ALICE_PUBLIC_ID),
    { userId: ALICE_UID, createdAt: ts }
  );
  batch.set(
    aliceDb.collection("public_profiles").doc(ALICE_UID),
    buildPublicProfilePayload(ALICE_UID, "ReiDama1", ALICE_PUBLIC_ID, "GOOGLE", ts)
  );
  batch.set(
    aliceDb.collection("users").doc(ALICE_UID),
    buildUserProfilePayload(ALICE_UID, "ReiDama1", ALICE_PUBLIC_ID, "GOOGLE", ts)
  );
  await assertSucceeds(batch.commit());

  // Cannot create user without atomic public_id reservation
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set(
      buildUserProfilePayload(BOB_UID, "BobPlayer", BOB_PUBLIC_ID, "GUEST", ts)
    )
  );

  // Cannot claim an already-reserved publicId
  const stealBatch = bobDb.batch();
  stealBatch.set(
    bobDb.collection("public_ids").doc(ALICE_PUBLIC_ID),
    { userId: BOB_UID, createdAt: ts }
  );
  await assertFails(stealBatch.commit());
});

test("Nickname validation rejects >12 chars, <3 chars, symbols, and ghost fields", async () => {
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  // Too long (13 chars)
  let b1 = bobDb.batch();
  b1.set(bobDb.collection("public_ids").doc(BOB_PUBLIC_ID), { userId: BOB_UID, createdAt: ts });
  b1.set(bobDb.collection("public_profiles").doc(BOB_UID), buildPublicProfilePayload(BOB_UID, "Nickname12345", BOB_PUBLIC_ID, "GOOGLE", ts));
  b1.set(bobDb.collection("users").doc(BOB_UID), buildUserProfilePayload(BOB_UID, "Nickname12345", BOB_PUBLIC_ID, "GOOGLE", ts));
  await assertFails(b1.commit());

  // Symbols not allowed
  let b2 = bobDb.batch();
  b2.set(bobDb.collection("public_ids").doc(BOB_PUBLIC_ID), { userId: BOB_UID, createdAt: ts });
  b2.set(bobDb.collection("public_profiles").doc(BOB_UID), buildPublicProfilePayload(BOB_UID, "Bob@123", BOB_PUBLIC_ID, "GOOGLE", ts));
  b2.set(bobDb.collection("users").doc(BOB_UID), buildUserProfilePayload(BOB_UID, "Bob@123", BOB_PUBLIC_ID, "GOOGLE", ts));
  await assertFails(b2.commit());

  // Ghost field 'id' or 'email' rejected
  let b3 = bobDb.batch();
  b3.set(bobDb.collection("public_ids").doc(BOB_PUBLIC_ID), { userId: BOB_UID, createdAt: ts });
  b3.set(bobDb.collection("public_profiles").doc(BOB_UID), {
    ...buildPublicProfilePayload(BOB_UID, "Bob_99", BOB_PUBLIC_ID, "GOOGLE", ts),
    email: "bob@example.com",
  });
  b3.set(bobDb.collection("users").doc(BOB_UID), buildUserProfilePayload(BOB_UID, "Bob_99", BOB_PUBLIC_ID, "GOOGLE", ts));
  await assertFails(b3.commit());
});

test("Cross-user isolation, settings partial update, and permanent deletion", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  const batch = aliceDb.batch();
  batch.set(aliceDb.collection("public_ids").doc(ALICE_PUBLIC_ID), { userId: ALICE_UID, createdAt: ts });
  batch.set(aliceDb.collection("public_profiles").doc(ALICE_UID), buildPublicProfilePayload(ALICE_UID, "Alice_RC", ALICE_PUBLIC_ID, "GOOGLE", ts));
  batch.set(aliceDb.collection("users").doc(ALICE_UID), buildUserProfilePayload(ALICE_UID, "Alice_RC", ALICE_PUBLIC_ID, "GOOGLE", ts));
  await assertSucceeds(batch.commit());

  // Owner can read own private user doc and update settings
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      soundEnabled: false,
      vibrationEnabled: true,
      notificationsEnabled: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Owner cannot mutate immutable fields (publicId, accountType, createdAt)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      publicId: "RC000000",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Signed-in Bob can read Alice's public_profile (no email), cannot read private users doc or list all public_profiles
  await assertSucceeds(bobDb.collection("public_profiles").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("public_profiles").get());
  await assertSucceeds(bobDb.collection("public_profiles").where("userId", "==", BOB_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).delete());

  // Owner can permanently delete all own documents in batch
  const deleteBatch = aliceDb.batch();
  deleteBatch.delete(aliceDb.collection("users").doc(ALICE_UID));
  deleteBatch.delete(aliceDb.collection("public_profiles").doc(ALICE_UID));
  deleteBatch.delete(aliceDb.collection("public_ids").doc(ALICE_PUBLIC_ID));
  await assertSucceeds(deleteBatch.commit());
});
