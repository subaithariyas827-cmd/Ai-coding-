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

test("Unauthenticated user: cannot read, list, or write snippets", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("snippets").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("snippets").doc("snip_1").set({
      userId: ALICE_UID,
      title: "Unauthorized",
      language: "python",
      code: "print(1)",
      starred: false,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Authenticated owner: valid Kotlin-mirrored create, list, partial update, and delete succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const collectionRef = aliceDb.collection("users").doc(ALICE_UID).collection("snippets");

  // Empty list query succeeds
  await assertSucceeds(collectionRef.get());

  // Create payload (no @DocumentId `id` key, optional fields omitted or valid)
  await assertSucceeds(
    collectionRef.doc("snip_1").set({
      userId: ALICE_UID,
      title: "Fibonacci",
      language: "python",
      code: "def fib(n):\n  return n if n < 2 else fib(n-1)+fib(n-2)",
      lastOutput: "55",
      lastRunMode: "ai_sandbox",
      starred: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // List query succeeds with items
  await assertSucceeds(collectionRef.get());

  // Partial update preserves userId and createdAt
  await assertSucceeds(
    collectionRef.doc("snip_1").update({
      title: "Fibonacci Fast",
      code: "print(55)",
      starred: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Delete succeeds
  await assertSucceeds(collectionRef.doc("snip_1").delete());
});

test("Security bounds: reject cross-user access, ghost fields, invalid language, and immutable mutations", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("snippets").doc("snip_a").set({
      userId: ALICE_UID,
      title: "Alice Code",
      language: "javascript",
      code: "console.log('hi')",
      starred: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Cross-user read/list/write/delete denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("snippets").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("snippets").doc("snip_a").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("snippets").doc("snip_a").update({
      title: "Hacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("snippets").doc("snip_a").delete());

  // Ghost field & @DocumentId `id` key rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("snippets").doc("snip_ghost").set({
      id: "snip_ghost",
      userId: ALICE_UID,
      title: "Bad",
      language: "python",
      code: "print(1)",
      starred: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Invalid language rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("snippets").doc("snip_lang").set({
      userId: ALICE_UID,
      title: "Bad Lang",
      language: "malbolge",
      code: "???",
      starred: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("snippets").doc("snip_future").set({
      userId: ALICE_UID,
      title: "Future",
      language: "python",
      code: "print(1)",
      starred: false,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Immutable createdAt change rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("snippets").doc("snip_a").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
