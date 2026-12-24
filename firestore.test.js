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

test("Unauthenticated users cannot read or write any collection or parent user doc", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("shortcuts").limit(10).get()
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

test("Parent /users/{uid} document denies direct read and write even for owner", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).set({ role: "admin" }));
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).get());
});

test("Settings enforces singleton profile doc, disables list, and validates schema & monotonic timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const settingsCol = aliceDb.collection("users").doc(ALICE_UID).collection("settings");
  const profileRef = settingsCol.doc("profile");

  await assertSucceeds(profileRef.set(validSettingsPayload(ALICE_UID, created)));
  await assertSucceeds(profileRef.get());

  // Listing settings subcollection is disabled (singleton profile only)
  await assertFails(settingsCol.limit(5).get());

  // Arbitrary settingId other than 'profile' is rejected
  await assertFails(
    settingsCol.doc("other_profile").set(validSettingsPayload(ALICE_UID, created))
  );
  await assertFails(settingsCol.doc("other_profile").get());

  // Valid update succeeds
  const updatedTime = new Date(Date.now() - 1000);
  await assertSucceeds(
    profileRef.update({
      inputMethod: "VNI",
      oneHandedMode: "RIGHT",
      keyboardHeightScale: 1.15,
      updatedAt: updatedTime,
    })
  );

  // Reject backward updatedAt timestamp
  await assertFails(
    profileRef.update({
      inputMethod: "TELEX",
      updatedAt: new Date(created.getTime() - 1000),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    profileRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject blank selectedPresetId
  await assertFails(
    profileRef.update({
      selectedPresetId: "   ",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject invalid scale out of bounds
  await assertFails(
    profileRef.update({
      keyboardHeightScale: 2.5,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field
  await assertFails(
    profileRef.update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(profileRef.delete());
});

test("Shortcuts enforces bounded queries (<= 100), indexed filters, non-blank text, and CRUD validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const col = aliceDb.collection("users").doc(ALICE_UID).collection("shortcuts");
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(col.doc("sc_1").set(validShortcutPayload(ALICE_UID, created)));

  // Unbounded or oversized list queries must be rejected
  await assertFails(col.get());
  await assertFails(col.orderBy("createdAt", "desc").limit(101).get());

  // Bounded pagination and server-side filtered queries mirror production queries
  await assertSucceeds(col.orderBy("createdAt", "desc").limit(21).get());
  await assertSucceeds(
    col.where("category", "==", "CHAT").orderBy("createdAt", "desc").limit(21).get()
  );
  await assertSucceeds(
    col.where("enabled", "==", true).orderBy("createdAt", "desc").limit(50).get()
  );

  // Multi-line non-blank expansion is valid
  await assertSucceeds(
    col.doc("sc_1").update({
      expansion: "Cảm ơn bạn rất nhiều!\nChúc một ngày tốt lành.",
      enabled: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject whitespace-only trigger or expansion
  await assertFails(
    col.doc("sc_blank_trigger").set({
      ...validShortcutPayload(ALICE_UID, created),
      trigger: "   ",
    })
  );
  await assertFails(
    col.doc("sc_blank_exp").set({
      ...validShortcutPayload(ALICE_UID, created),
      expansion: " \n\t ",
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

test("Custom themes enforces bounded queries and supports atomic WriteBatch with settings/profile", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const themesCol = aliceDb.collection("users").doc(ALICE_UID).collection("themes");
  const settingsRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("settings")
    .doc("profile");
  const created = new Date(Date.now() - 5000);

  // Unbounded or oversized list queries rejected
  await assertFails(themesCol.get());
  await assertFails(themesCol.orderBy("createdAt", "desc").limit(101).get());

  // Atomic WriteBatch: create theme + create settings/profile together
  const createBatch = aliceDb.batch();
  createBatch.set(themesCol.doc("theme_1"), validThemePayload(ALICE_UID, created));
  createBatch.set(settingsRef, {
    ...validSettingsPayload(ALICE_UID, created),
    themeMode: "CUSTOM",
    customAccentHex: "#06B6D4",
    glassOpacity: 0.65,
  });
  await assertSucceeds(createBatch.commit());

  // Bounded list query succeeds
  await assertSucceeds(themesCol.orderBy("createdAt", "desc").limit(16).get());

  // Atomic WriteBatch: create second theme + update existing settings/profile
  const updateTime = new Date(Date.now() - 1000);
  const activateBatch = aliceDb.batch();
  activateBatch.set(themesCol.doc("theme_2"), {
    ...validThemePayload(ALICE_UID, updateTime),
    name: "Pha Lê Đêm",
    accentHex: "#6366F1",
    darkSurface: true,
  });
  activateBatch.update(settingsRef, {
    themeMode: "CUSTOM",
    customAccentHex: "#6366F1",
    glassOpacity: 0.65,
    updatedAt: updateTime,
  });
  await assertSucceeds(activateBatch.commit());

  // Reject blank theme name and invalid hex
  await assertFails(
    themesCol.doc("theme_blank").set({
      ...validThemePayload(ALICE_UID, created),
      name: "   ",
    })
  );
  await assertFails(
    themesCol.doc("theme_bad").set({
      ...validThemePayload(ALICE_UID, created),
      accentHex: "not-a-hex",
    })
  );

  await assertSucceeds(themesCol.doc("theme_1").delete());
  await assertSucceeds(themesCol.doc("theme_2").delete());
});

test("Cross-user isolation: Bob cannot read, list, create, update, delete, or batch-write Alice's data", async () => {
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
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("shortcuts")
      .orderBy("createdAt", "desc")
      .limit(20)
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("themes")
      .orderBy("createdAt", "desc")
      .limit(15)
      .get()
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
  // Bob cannot spoof userId inside his own subcollection
  await assertFails(
    bobDb
      .collection("users")
      .doc(BOB_UID)
      .collection("shortcuts")
      .doc("sc_spoof")
      .set(validShortcutPayload(ALICE_UID))
  );
});

test("Shared /appConfig/openrouter enforces verified admin writes, signed-in singleton reads, and blocks spoofing", async () => {
  const ADMIN_UID = "owner_admin_001";
  const nowPast = new Date(Date.now() - 2000);
  const validConfig = (uid) => ({
    openRouterApiKey: "sk-or-v1-test-shared-free-key",
    defaultModel: "openrouter/free",
    enabled: true,
    updatedByUid: uid,
    updatedAt: nowPast,
  });

  // 1. Unauthenticated user cannot read or write /appConfig/openrouter
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("appConfig").doc("openrouter").get());
  await assertFails(unauthDb.collection("appConfig").doc("openrouter").set(validConfig(ADMIN_UID)));

  // 2. Spoofed admin email with email_verified: false MUST be denied write
  const spoofedAdminDb = testEnv
    .authenticatedContext("spoof_uid", {
      email: "sn2429490@gmail.com",
      email_verified: false,
    })
    .firestore();
  await assertFails(
    spoofedAdminDb.collection("appConfig").doc("openrouter").set(validConfig("spoof_uid"))
  );

  // 3. Regular signed-in user CANNOT write /appConfig/openrouter or /admins/{uid}
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true })
    .firestore();
  await assertFails(aliceDb.collection("appConfig").doc("openrouter").set(validConfig(ALICE_UID)));
  await assertFails(aliceDb.collection("admins").doc(ALICE_UID).set({ grantedAt: nowPast }));

  // 4. Verified app owner CAN write valid config; invalid / shadow / future payloads are rejected
  const ownerDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: "sn2429490@gmail.com",
      email_verified: true,
    })
    .firestore();
  await assertSucceeds(
    ownerDb.collection("appConfig").doc("openrouter").set(validConfig(ADMIN_UID))
  );
  // Shadow field injection rejected
  await assertFails(
    ownerDb
      .collection("appConfig")
      .doc("openrouter")
      .set({ ...validConfig(ADMIN_UID), extraHack: true })
  );
  // Wrong doc ID rejected
  await assertFails(
    ownerDb.collection("appConfig").doc("other_doc").set(validConfig(ADMIN_UID))
  );
  // Future timestamp rejected
  await assertFails(
    ownerDb
      .collection("appConfig")
      .doc("openrouter")
      .set({ ...validConfig(ADMIN_UID), updatedAt: new Date(Date.now() + 60000) })
  );

  // 5. Regular signed-in user CAN get singleton /appConfig/openrouter, CANNOT list /appConfig or update/delete
  await assertSucceeds(aliceDb.collection("appConfig").doc("openrouter").get());
  await assertFails(aliceDb.collection("appConfig").get());
  await assertFails(
    aliceDb.collection("appConfig").doc("openrouter").update({ enabled: false })
  );
  await assertFails(aliceDb.collection("appConfig").doc("openrouter").delete());
});


// --- Cộng đồng ---
const firebase = require("firebase/compat/app");
require("firebase/compat/firestore");

const CAROL_UID = "carol_vn_789";
const DAN_UID = "dan_vn_000";
const now = () => firebase.firestore.FieldValue.serverTimestamp();
const plus = (n) => firebase.firestore.FieldValue.increment(n);
const bytes = (n) => firebase.firestore.Blob.fromUint8Array(new Uint8Array(n));
const dbOf = (uid, token) => testEnv.authenticatedContext(uid, token).firestore();
const adminDb = () => dbOf("admin_owner", { email: "sn2429490@gmail.com", email_verified: true });
const look = (db, id = "look_1") => db.collection("communityThemes").doc(id);
const photo = (db, i, id = "look_1") => db.collection("communityPhotos").doc(id).collection("parts").doc(String(i));
const mark = (db, kind, uid, id = "look_1") => look(db, id).collection(kind).doc(uid);

function oldLook(uid, extra = {}) {
  return {
    authorUid: uid, authorName: "Lan", name: "Biển", description: "", category: "PASTEL",
    accentHex: "#0E7490", tintHex: "#E0F2FE", keyFillHex: "#FFFFFF", keyTextHex: "#0F172A",
    glassOpacity: 0.7, glassBlurDp: 10, darkSurface: false, keyShapeStyle: "SQUIRCLE",
    keyMaterialStyle: "LIQUID_GLASS", keyFontStyle: "BE_VIETNAM", wallpaperPresetId: "",
    likesCount: 0, downloadsCount: 0, createdAt: now(), updatedAt: now(), ...extra,
  };
}
const newLook = (uid, extra = {}) =>
  oldLook(uid, { look: "{}", photoBytes: 1000, photoParts: 1, sizeBytes: 1002, reportsCount: 0, ...extra });

function publish(db, uid, extra = {}, parts = 1, size = 1000) {
  const batch = db.batch().set(look(db), newLook(uid, { photoParts: parts, ...extra }));
  for (let i = 0; i < parts; i++) batch.set(photo(db, i), { data: bytes(size) });
  return batch.commit();
}
const count = (db, uid, field, kind, by = 1) =>
  db.batch().set(mark(db, kind, uid), { at: now() }).update(look(db), field, plus(by)).commit();
const seed = (fn) => testEnv.withSecurityRulesDisabled((c) => fn(c.firestore()));

test("Community: publish with photo; oversized, foreign and unknown data refused", async () => {
  const alice = dbOf(ALICE_UID);
  await assertFails(publish(alice, BOB_UID));
  await assertFails(publish(alice, ALICE_UID, { secret: "x" }));
  await assertFails(publish(alice, ALICE_UID, { look: "a".repeat(16001) }));
  await assertFails(publish(alice, ALICE_UID, { photoBytes: 614401 }));
  await assertFails(publish(alice, ALICE_UID, { photoParts: 7 }, 7));
  await assertFails(publish(alice, ALICE_UID, {}, 1, 102401));
  await assertFails(publish(alice, ALICE_UID, { likesCount: 5 }));
  await assertFails(publish(alice, ALICE_UID, { reportsCount: 1 }));
  await assertSucceeds(publish(alice, ALICE_UID, {}, 6, 102400));
  await assertSucceeds(photo(dbOf(BOB_UID), 0).get());
  await assertFails(photo(testEnv.unauthenticatedContext().firestore(), 0).get());
  await assertFails(photo(dbOf(BOB_UID), 0).set({ data: bytes(10) }));
  await assertFails(photo(alice, 0).set({ data: bytes(10) }));
  await assertSucceeds(dbOf(BOB_UID).collection("communityThemes").get());
});

test("Community: one like and one download per account, counters cannot jump", async () => {
  await publish(dbOf(ALICE_UID), ALICE_UID);
  const bob = dbOf(BOB_UID);
  await assertFails(look(bob).update("likesCount", plus(1)));
  await assertFails(mark(bob, "likes", BOB_UID).set({ at: now() }));
  await assertFails(count(bob, BOB_UID, "likesCount", "likes", 2));
  await assertFails(count(bob, CAROL_UID, "likesCount", "likes"));
  await assertSucceeds(count(bob, BOB_UID, "likesCount", "likes"));
  await assertFails(count(bob, BOB_UID, "likesCount", "likes"));
  await assertFails(look(bob).update("likesCount", plus(1)));
  await assertFails(mark(bob, "likes", BOB_UID).delete());
  await assertFails(look(bob).update("likesCount", plus(-1)));
  await assertSucceeds(bob.batch().delete(mark(bob, "likes", BOB_UID)).update(look(bob), "likesCount", plus(-1)).commit());
  await assertSucceeds(count(bob, BOB_UID, "downloadsCount", "downloads"));
  await assertFails(count(bob, BOB_UID, "downloadsCount", "downloads"));
  await assertFails(mark(bob, "downloads", BOB_UID).delete());
  await assertFails(look(bob).update("name", "Của Bob"));
  await assertFails(look(dbOf(ALICE_UID)).update("downloadsCount", 999));
  await assertFails(look(dbOf(ALICE_UID)).update("reportsCount", 0.0 + 5));
});

test("Community: three reports hide the photo until the owner clears them; delete", async () => {
  const alice = dbOf(ALICE_UID);
  await publish(alice, ALICE_UID);
  for (const uid of [BOB_UID, CAROL_UID]) await count(dbOf(uid), uid, "reportsCount", "reports");
  await assertFails(count(dbOf(BOB_UID), BOB_UID, "reportsCount", "reports"));
  await assertSucceeds(photo(dbOf(DAN_UID), 0).get());
  await assertSucceeds(count(dbOf(DAN_UID), DAN_UID, "reportsCount", "reports"));
  await assertFails(photo(dbOf("eve_1"), 0).get());
  await assertSucceeds(photo(alice, 0).get());
  await assertFails(look(alice).update("reportsCount", 0));
  await assertSucceeds(look(adminDb()).update("reportsCount", 0));
  await assertSucceeds(photo(dbOf("eve_1"), 0).get());
  await assertFails(look(dbOf(BOB_UID)).delete());
  await assertFails(photo(dbOf(BOB_UID), 0).delete());
  await assertSucceeds(alice.batch().delete(photo(alice, 0)).delete(look(alice)).commit());
});

test("Community: looks published by older apps still open and can be liked and reported", async () => {
  await seed((db) => look(db).set(oldLook(ALICE_UID, { createdAt: new Date(), updatedAt: new Date() })));
  const bob = dbOf(BOB_UID);
  await assertSucceeds(look(bob).get());
  await assertSucceeds(count(bob, BOB_UID, "likesCount", "likes"));
  await assertSucceeds(count(bob, BOB_UID, "reportsCount", "reports"));
});

test("Community: a user marks themselves active at most once a day, with no extra fields", async () => {
  const alice = dbOf(ALICE_UID);
  const doc = alice.collection("communityUsers").doc(ALICE_UID);
  await assertFails(doc.set({ joinedAt: now(), lastActive: now(), name: "A" }));
  await assertFails(doc.set({ joinedAt: new Date(0), lastActive: now() }));
  await assertFails(dbOf(BOB_UID).collection("communityUsers").doc(ALICE_UID).set({ joinedAt: now(), lastActive: now() }));
  await assertSucceeds(doc.set({ joinedAt: now(), lastActive: now() }));
  await assertFails(doc.update({ lastActive: now() }));
  await assertFails(doc.delete());
  const old = new Date(Date.now() - 22 * 3600 * 1000);
  await seed((db) => db.collection("communityUsers").doc(ALICE_UID).set({ joinedAt: old, lastActive: old }));
  await assertFails(doc.update({ joinedAt: now(), lastActive: now() }));
  await assertSucceeds(doc.update({ lastActive: now() }));
  await assertSucceeds(dbOf(BOB_UID).collection("communityUsers").get());
});
