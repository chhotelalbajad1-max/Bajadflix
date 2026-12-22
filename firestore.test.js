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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any user collections", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("watchlist").get());
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("watchlist").doc("solaris-eclipse").set({
      userId: ALICE_UID,
      mediaId: "solaris-eclipse",
      title: "SOLARIS ECLIPSE",
      createdAt: now,
    })
  );
});

test("Owner can create/update profile; cross-user read and privilege injection fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Viewer",
      email: "alice@example.com",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update preserving createdAt
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice B.",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Shadow update / privilege escalation rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "admin",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Tampered future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Future Alice",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Cross-user read & write rejected
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hijack", updatedAt: created }));
});

test("Watchlist bookmark create/list/delete works for owner only", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("watchlist").doc("solaris-eclipse").set({
      userId: ALICE_UID,
      mediaId: "solaris-eclipse",
      title: "SOLARIS ECLIPSE",
      createdAt: now,
    })
  );

  // Reject extra @DocumentId 'id' field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("watchlist").doc("zero-sector").set({
      id: "zero-sector",
      userId: ALICE_UID,
      mediaId: "zero-sector",
      title: "ZERO SECTOR",
      createdAt: now,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("watchlist").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("watchlist").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("watchlist").doc("solaris-eclipse").delete());
});

test("Watch progress create, partial update, and bounds checks", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("progress").doc("vermilion-keep").set({
      userId: ALICE_UID,
      mediaId: "vermilion-keep",
      episodeId: "vk-s1-e1",
      positionMs: 42000,
      durationMs: 734000,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("progress").doc("vermilion-keep").update({
      positionMs: 120000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Immutable createdAt mutation fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("progress").doc("vermilion-keep").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Negative position fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("progress").doc("vermilion-keep").update({
      positionMs: -10,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Preferences and catalog overrides enforce strict schema and ownership", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("preferences").doc("settings").set({
      userId: ALICE_UID,
      preferredSubtitleLang: "hi",
      defaultPlaybackSpeed: 1.25,
      autoPlayNext: true,
      serverUrl: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Invalid subtitle enum rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("preferences").doc("settings").update({
      preferredSubtitleLang: "klingon",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("catalog_overrides").doc("solaris-eclipse").set({
      userId: ALICE_UID,
      mediaId: "solaris-eclipse",
      title: "SOLARIS ECLIPSE",
      synopsis: "Updated synopsis",
      releaseYear: 2026,
      rating: 9.2,
      genresCsv: "Sci-Fi,Thriller",
      featured: true,
      visible: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("catalog_overrides").get());
});
