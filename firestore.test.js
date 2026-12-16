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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

function buildUserProfilePayload(uid, nickname, publicId, accountType = "GOOGLE", ts = new Date(Date.now() - 1000)) {
  return {
    userId: uid,
    nickname,
    publicId,
    accountType,
    soundEnabled: true,
    musicEnabled: true,
    sfxVolume: 1.0,
    musicVolume: 0.7,
    vibrationEnabled: true,
    notificationsEnabled: false,
    level: 1,
    xp: 0,
    coins: 300,
    equippedSkinId: "skin_01",
    avatarPath: "avatars/default/avatar_01_cavaleiro.png",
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
    level: 1,
    equippedSkinId: "skin_01",
    avatarPath: "avatars/default/avatar_01_cavaleiro.png",
    gamesPlayed: 0,
    wins: 0,
    onlineStatus: "ONLINE",
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated user: cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("public_profiles").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("friend_requests").doc("req1").get());
});

test("Economic fields and inventory writes are strictly blocked on client", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 3000);

  const batch = aliceDb.batch();
  batch.set(aliceDb.collection("public_ids").doc(ALICE_PUBLIC_ID), { userId: ALICE_UID, createdAt: ts });
  batch.set(aliceDb.collection("public_profiles").doc(ALICE_UID), buildPublicProfilePayload(ALICE_UID, "Alice_RC", ALICE_PUBLIC_ID, "GOOGLE", ts));
  batch.set(aliceDb.collection("users").doc(ALICE_UID), buildUserProfilePayload(ALICE_UID, "Alice_RC", ALICE_PUBLIC_ID, "GOOGLE", ts));
  await assertSucceeds(batch.commit());

  // Cannot forge coins, xp, or level
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).update({ coins: 99999, updatedAt: new Date(Date.now() - 500) }));
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).update({ xp: 5000, level: 20, updatedAt: new Date(Date.now() - 500) }));

  // Cannot directly write inventory or roulette logs
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).collection("inventory").doc("skin_46").set({ source: "HACK", unlockedAt: ts }));
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).collection("roulette_logs").doc("spin_1").set({ rewardType: "SKIN", coinsGranted: 9999, createdAt: ts }));

  // Cannot equip unowned skin
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).update({ equippedSkinId: "skin_46", updatedAt: new Date(Date.now() - 500) }));

  // Can equip starter skin skin_02
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).update({ equippedSkinId: "skin_02", updatedAt: new Date(Date.now() - 500) }));

  // Can update independent audio settings & volume bounds
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).update({
    soundEnabled: false,
    musicEnabled: true,
    sfxVolume: 0.5,
    musicVolume: 0.85,
    updatedAt: new Date(Date.now() - 300),
  }));
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).update({
    musicVolume: 2.0,
    updatedAt: new Date(Date.now() - 200),
  }));
});

test("Friend request flow and cross-user privacy enforcement", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 4000);

  // Seed Alice & Bob
  const b1 = aliceDb.batch();
  b1.set(aliceDb.collection("public_ids").doc(ALICE_PUBLIC_ID), { userId: ALICE_UID, createdAt: ts });
  b1.set(aliceDb.collection("public_profiles").doc(ALICE_UID), buildPublicProfilePayload(ALICE_UID, "Alice_RC", ALICE_PUBLIC_ID, "GOOGLE", ts));
  b1.set(aliceDb.collection("users").doc(ALICE_UID), buildUserProfilePayload(ALICE_UID, "Alice_RC", ALICE_PUBLIC_ID, "GOOGLE", ts));
  await assertSucceeds(b1.commit());

  const b2 = bobDb.batch();
  b2.set(bobDb.collection("public_ids").doc(BOB_PUBLIC_ID), { userId: BOB_UID, createdAt: ts });
  b2.set(bobDb.collection("public_profiles").doc(BOB_UID), buildPublicProfilePayload(BOB_UID, "Bob_RC", BOB_PUBLIC_ID, "GOOGLE", ts));
  b2.set(bobDb.collection("users").doc(BOB_UID), buildUserProfilePayload(BOB_UID, "Bob_RC", BOB_PUBLIC_ID, "GOOGLE", ts));
  await assertSucceeds(b2.commit());

  // Bounded search allowed, unbounded list on public_profiles denied
  await assertFails(aliceDb.collection("public_profiles").get());
  await assertSucceeds(aliceDb.collection("public_profiles").limit(10).get());

  // Alice sends friend request to Bob
  await assertSucceeds(
    aliceDb.collection("friend_requests").doc(`${ALICE_UID}_${BOB_UID}`).set({
      fromUid: ALICE_UID,
      fromNickname: "Alice_RC",
      fromPublicId: ALICE_PUBLIC_ID,
      fromLevel: 1,
      toUid: BOB_UID,
      toNickname: "Bob_RC",
      toPublicId: BOB_PUBLIC_ID,
      status: "PENDING",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob queries incoming requests and accepts
  await assertSucceeds(bobDb.collection("friend_requests").where("toUid", "==", BOB_UID).get());
  const updateTs = new Date(Date.now() - 500);
  await assertSucceeds(
    bobDb.collection("friend_requests").doc(`${ALICE_UID}_${BOB_UID}`).update({
      status: "ACCEPTED",
      updatedAt: updateTs,
    })
  );

  // Bob creates friend entries for both Alice and Bob in a batch
  const friendBatch = bobDb.batch();
  friendBatch.set(bobDb.collection("users").doc(BOB_UID).collection("friends").doc(ALICE_UID), {
    nickname: "Alice_RC",
    publicId: ALICE_PUBLIC_ID,
    level: 1,
    equippedSkinId: "skin_01",
    avatarPath: "avatars/default/avatar_01_cavaleiro.png",
    onlineStatus: "ONLINE",
    addedAt: updateTs,
  });
  friendBatch.set(bobDb.collection("users").doc(ALICE_UID).collection("friends").doc(BOB_UID), {
    nickname: "Bob_RC",
    publicId: BOB_PUBLIC_ID,
    level: 1,
    equippedSkinId: "skin_01",
    avatarPath: "avatars/default/avatar_01_cavaleiro.png",
    onlineStatus: "ONLINE",
    addedAt: updateTs,
  });
  await assertSucceeds(friendBatch.commit());

  // Third party cannot tamper with Bob's friends or requests
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("friends").doc(BOB_UID).set({
      nickname: "Hack",
      publicId: "RC000000",
      level: 1,
      equippedSkinId: "skin_01",
      avatarPath: "avatars/default/avatar_01_cavaleiro.png",
      onlineStatus: "ONLINE",
      addedAt: updateTs,
    })
  );
});
