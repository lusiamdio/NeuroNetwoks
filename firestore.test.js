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
const ADMIN_UID = "admin_uid_999";
const ADMIN_EMAIL = "simao.lusimadio@gmail.com";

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

function baseProfile(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    uuid: "550e8400-e29b-41d4-a716-446655440000",
    fullName: "Alice Vance",
    jobTitle: "VP Engineering",
    company: "NeuroLabs",
    email: "alice@example.com",
    template: "executive",
    themeColor: "#06B6D4",
    status: "Active",
    role: "individual",
    plan: "Free",
    profileViews: 0,
    cardSaves: 0,
    aiCreditsUsed: 0,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

test("Unauthenticated users are denied everywhere", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).set(baseProfile(ALICE_UID)));
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("contacts").get());
  await assertFails(unauth.collection("broadcasts").get());
  await assertFails(unauth.collection("audit_logs").get());
});

test("User profile creation, update, and privilege escalation prevention", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(baseProfile(ALICE_UID)));

  // Reject self-assigned super_admin
  await assertFails(aliceDb.collection("users").doc(BOB_UID).set(baseProfile(BOB_UID, { role: "super_admin" })));
  // Reject cross-user profile creation
  await assertFails(aliceDb.collection("users").doc(BOB_UID).set(baseProfile(BOB_UID)));
  // Reject extra @DocumentId `id` field
  await assertFails(aliceDb.collection("users").doc("extra_id_user").set(baseProfile("extra_id_user", { id: "extra" })));

  // Valid partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      fullName: "Alice V. Vance",
      template: "luxury_gold",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject owner escalating own role or status
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "super_admin",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      status: "Suspended",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Reject self-assigned paid plan on create
  await assertFails(aliceDb.collection("users").doc("paid_user").set(baseProfile("paid_user", { plan: "Business" })));
  // Reject non-zero counters on create
  await assertFails(aliceDb.collection("users").doc("tamper_user").set(baseProfile("tamper_user", { profileViews: 999 })));
  // Reject owner self-upgrading plan or tampering with counters
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      plan: "Business",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      profileViews: 500,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      aiCreditsUsed: 5,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      fullName: "Future Alice",
      updatedAt: new Date(Date.now() + 120000),
    })
  );

  // Admin can update plan
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      plan: "Pro",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Owner can delete own profile (Play Store Account Deletion); other users cannot
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).delete());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).delete());
});

test("FCM tokens strict owner isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("fcm_tokens").doc("tok_1").set({
      userId: ALICE_UID,
      token: "fcm_valid_sample_token_123456",
      platform: "android",
      updatedAt: now,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("fcm_tokens").doc("tok_1").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("fcm_tokens").doc("tok_1").delete());
});

test("Contacts vault strict user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("contacts").doc("c_1").set({
      userId: ALICE_UID,
      uuid: "11111111-2222-4333-8444-555555555555",
      fullName: "Maya Lin",
      jobTitle: "Partner",
      company: "Vertex VC",
      opportunityType: "investor",
      contactScore: 94,
      aiTags: ["Series A", "AI Infra"],
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("contacts").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("contacts").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("contacts").doc("c_1").get());
});

test("Notes, notifications, and biometric credentials isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("n_1").set({
      userId: ALICE_UID,
      uuid: "aaaaaaaa-bbbb-4ccc-8ddd-eeeeeeeeeeee",
      title: "Call Summary",
      content: "Follow up on Q3 partnership.",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("notes").get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").doc("notif_1").set({
      userId: ALICE_UID,
      uuid: "bbbbbbbb-cccc-4ddd-8eee-ffffffffffff",
      type: "system",
      title: "Welcome",
      content: "Vault encrypted and synced.",
      priority: "normal",
      read: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").doc("notif_1").update({
      read: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("biometric_credentials").doc("bio_1").set({
      userId: ALICE_UID,
      uuid: "cccccccc-dddd-4eee-8fff-000000000000",
      userEmail: "alice@example.com",
      credentialId: "cred_android_biometric_1",
      type: "public-key",
      rawId: "raw_hash_123",
      createdAt: now,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("biometric_credentials").get());
});

test("Card comments filtered query alignment", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("card_comments").doc("cm_1").set({
      userId: ALICE_UID,
      cardId: "card_1",
      authorName: "Alice Vance",
      text: "Try tighter kerning on the title.",
      createdAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("card_comments").where("userId", "==", ALICE_UID).get()
  );
  await assertFails(aliceDb.collection("card_comments").get());
});

test("Admin RBAC requires verified email and blocks spoofed unverified token", async () => {
  const spoofDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: false }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);

  await assertFails(spoofDb.collection("audit_logs").get());
  await assertFails(
    spoofDb.collection("broadcasts").doc("b_1").set({
      adminId: ADMIN_UID,
      subject: "Spoof",
      body: "Blocked",
      priority: "urgent",
      createdAt: now,
    })
  );

  await assertSucceeds(
    adminDb.collection("broadcasts").doc("b_1").set({
      adminId: ADMIN_UID,
      subject: "System Upgrade",
      body: "Neural engine v4 deployed.",
      priority: "normal",
      createdAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("audit_logs").doc("log_1").set({
      adminId: ADMIN_UID,
      adminEmail: ADMIN_EMAIL,
      action: "BROADCAST_SENT",
      details: "Sent System Upgrade",
      level: "BROADCAST",
      createdAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("app_config").doc("global").set({
      signupsEnabled: true,
      copilotSpeed: "fast",
      maintenanceMode: false,
      updatedAt: now,
    })
  );
});

test("Proximity sessions allow public active discovery without PII", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("proximity_sessions").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Vance",
      jobTitle: "VP Engineering",
      company: "NeuroLabs",
      industry: "AI Infrastructure",
      matchScore: 92,
      distanceMeters: 180,
      active: true,
      updatedAt: now,
    })
  );
  // Reject email PII leak in proximity_sessions
  await assertFails(
    bobDb.collection("proximity_sessions").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      jobTitle: "CEO",
      company: "Corp",
      email: "bob@secret.com",
      active: true,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("proximity_sessions").where("active", "==", true).get()
  );
  await assertFails(bobDb.collection("proximity_sessions").get());
});
