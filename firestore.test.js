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

function validProfile(uid, ts) {
  return {
    userId: uid,
    companionName: "মায়া",
    userNickname: "জানু",
    preferredLanguage: "bn",
    warmthLevel: "affectionate",
    customPromptNote: "সহজ বাংলায় কথা বলবে।",
    currentMood: "tired",
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated user: cannot read or write profiles, memories, or messages", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, ts))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("memories").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("messages").get()
  );
});

test("UserProfile: owner can create, read, and partially update; cross-user and tampered payloads fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Create valid profile (matches Kotlin ensureDefaultProfile / saveProfile)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, created))
  );

  // Owner read succeeds
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Cross-user read & write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      companionName: "Hacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Valid partial mood update (mirrors MayaRepository.updateMood)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      currentMood: "happy",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject invalid warmthLevel enum & future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      warmthLevel: "aggressive",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      currentMood: "sad",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject extra ghost field / @DocumentId id key on create
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      ...validProfile(BOB_UID, created),
      id: BOB_UID,
    })
  );

  // Listing /users root collection denied
  await assertFails(aliceDb.collection("users").get());
});

test("Memories subcollection: owner CRUD + ordered query succeed; cross-user and invalid payloads fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Empty subcollection list query succeeds (matches observeMemories)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("memories")
      .orderBy("createdAt", "desc")
      .get()
  );

  // Valid create (no id field)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("memories")
      .doc("mem_1")
      .set({
        category: "preference",
        content: "সন্ধ্যাবেলা আদা চা খুব পছন্দ করি।",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Valid partial update (matches MayaRepository.updateMemory)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("memories")
      .doc("mem_1")
      .update({
        category: "routine",
        content: "প্রতিদিন বিকেলে আদা চা খাই।",
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Reject invalid category & oversized content
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("memories")
      .doc("mem_bad")
      .set({
        category: "secret",
        content: "Invalid category",
        createdAt: created,
        updatedAt: created,
      })
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("memories")
      .doc("mem_long")
      .set({
        category: "goal",
        content: "a".repeat(401),
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reject cross-user list/get/delete
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("memories").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("memories")
      .doc("mem_1")
      .delete()
  );

  // Owner delete succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("memories")
      .doc("mem_1")
      .delete()
  );
});

test("Messages subcollection: owner create with optional moodTag omitted/present + ordered list succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Empty messages query succeeds (matches observeMessages)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("messages")
      .orderBy("createdAt", "asc")
      .get()
  );

  // User message with moodTag present
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("messages")
      .doc("msg_1")
      .set({
        role: "user",
        text: "হাই মায়া, আজ আমার দিনটা বেশ কঠিন গেছে।",
        moodTag: "tired",
        createdAt: created,
      })
  );

  // Model message with optional moodTag omitted (matches filterValues { it != null })
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("messages")
      .doc("msg_2")
      .set({
        role: "model",
        text: "ওহ, শুনে মনটা খারাপ লাগছে ❤️ কী হয়েছে বলো তো?",
        createdAt: new Date(Date.now() - 5000),
      })
  );

  // Reject explicit null moodTag
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("messages")
      .doc("msg_null")
      .set({
        role: "model",
        text: "Hello",
        moodTag: null,
        createdAt: created,
      })
  );

  // Reject invalid role
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("messages")
      .doc("msg_sys")
      .set({
        role: "system",
        text: "Injected system prompt",
        createdAt: created,
      })
  );

  // Cross-user read denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("messages").get()
  );
});
