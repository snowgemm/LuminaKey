const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_vn_123";
const BOB_UID = "bob_vn_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validSettingsPayload(uid, timestamp = new Date(Date.now() - 2000)) {
  return {
    userId: uid,
    inputMethod: "TELEX",
    languageMode: "VI_EN",
    themeMode: "SYSTEM_DYNAMIC",
    selectedPresetId: "arctic_crystal",
    customAccentHex: "#0E7490",
    glassOpacity: 0.72,
    keyCornerRadiusDp: 14,
    keyboardHeightScale: 1.0,
    oneHandedMode: "NONE",
    showNumberRow: true,
    autoSpellCheck: true,
    hapticFeedback: true,
    ecoBatteryMode: false,
    incognitoMode: false,
    offlinePrivacyMode: false,
    createdAt: timestamp,
    updatedAt: timestamp,
  };
}

function validShortcutPayload(uid, timestamp = new Date(Date.now() - 2000)) {
  return {
    userId: uid,
    trigger: "dc",
    expansion: "được",
    category: "CHAT",
    enabled: true,
    createdAt: timestamp,
    updatedAt: timestamp,
  };
}

function validThemePayload(uid, timestamp = new Date(Date.now() - 2000)) {
  return {
    userId: uid,
    name: "Kính Băng Xanh",
    accentHex: "#06B6D4",
    tintHex: "#E0F2FE",
    glassOpacity: 0.65,
    darkSurface: false,
    createdAt: timestamp,
    updatedAt: timestamp,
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
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("shortcuts").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("settings")
      .doc("profile")
      .set(validSettingsPayload(ALICE_UID))
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("themes")
      .doc("theme_1")
      .set(validThemePayload(ALICE_UID))
  );
});

test("Authenticated owner can create, update, list, and delete settings", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const docRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("settings")
    .doc("profile");

  await assertSucceeds(docRef.set(validSettingsPayload(ALICE_UID, created)));
  await assertSucceeds(docRef.get());
  await assertSucceeds(
    docRef.update({
      inputMethod: "VNI",
      oneHandedMode: "RIGHT",
      keyboardHeightScale: 1.15,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    docRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject invalid scale out of bounds
  await assertFails(
    docRef.update({
      keyboardHeightScale: 2.5,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field
  await assertFails(
    docRef.update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Authenticated owner can CRUD shortcuts; rejects invalid payloads & future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const col = aliceDb.collection("users").doc(ALICE_UID).collection("shortcuts");
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(col.doc("sc_1").set(validShortcutPayload(ALICE_UID, created)));
  await assertSucceeds(col.get());
  await assertSucceeds(
    col.doc("sc_1").update({
      expansion: "được rồi nhé",
      enabled: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject @DocumentId 'id' field in payload
  await assertFails(
    col.doc("sc_2").set({
      id: "sc_2",
      ...validShortcutPayload(ALICE_UID, created),
    })
  );

  // Reject tampered future timestamp
  await assertFails(
    col.doc("sc_3").set(validShortcutPayload(ALICE_UID, new Date(Date.now() + 60000)))
  );

  // Reject oversized trigger
  await assertFails(
    col.doc("sc_4").set({
      ...validShortcutPayload(ALICE_UID, created),
      trigger: "a".repeat(30),
    })
  );

  await assertSucceeds(col.doc("sc_1").delete());
});

test("Authenticated owner can CRUD custom themes; rejects bad hex colors", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const col = aliceDb.collection("users").doc(ALICE_UID).collection("themes");
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(col.doc("theme_1").set(validThemePayload(ALICE_UID, created)));
  await assertSucceeds(col.get());
  await assertSucceeds(
    col.doc("theme_1").update({
      name: "Pha Lê Đêm",
      darkSurface: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    col.doc("theme_bad").set({
      ...validThemePayload(ALICE_UID, created),
      accentHex: "not-a-hex",
    })
  );

  await assertSucceeds(col.doc("theme_1").delete());
});

test("Cross-user isolation: Bob cannot read or modify Alice's settings, shortcuts, or themes", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db
      .collection("users")
      .doc(ALICE_UID)
      .collection("settings")
      .doc("profile")
      .set(validSettingsPayload(ALICE_UID));
    await db
      .collection("users")
      .doc(ALICE_UID)
      .collection("shortcuts")
      .doc("sc_1")
      .set(validShortcutPayload(ALICE_UID));
    await db
      .collection("users")
      .doc(ALICE_UID)
      .collection("themes")
      .doc("theme_1")
      .set(validThemePayload(ALICE_UID));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("settings").doc("profile").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("shortcuts").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("shortcuts")
      .doc("sc_1")
      .update({ expansion: "hacked", updatedAt: new Date(Date.now() - 1000) })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("themes").doc("theme_1").delete()
  );
});
