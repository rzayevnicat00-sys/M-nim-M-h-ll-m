const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_resident_1";
const BOB_UID = "bob_resident_2";
const ADMIN_EMAIL = "rzayevnicat00@gmail.com";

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

test("Unauthenticated users are denied across all collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("reports").where("visibility", "==", "PUBLIC").get());
  await assertFails(unauth.collection("posts").where("visibility", "==", "PUBLIC").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("channels").where("visibility", "==", "PUBLIC").get());
});

test("User profile creation blocks self-assigned role escalation and isolates PII", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Valid resident profile (no PII)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Aylin Məmmədova",
      username: "aylin_yasamal",
      city: "Bakı",
      district: "Yasamal",
      settlement: "Yasamal qəsəbəsi",
      neighborhood: "Yeni Yasamal",
      role: "RESIDENT",
      verifiedStatus: "UNVERIFIED",
      trustScore: 100,
      preferredLanguage: "az",
      darkMode: "SYSTEM",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Privilege escalation on create must fail
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      username: "bob_admin",
      city: "Bakı",
      district: "Nəsimi",
      neighborhood: "28 May",
      role: "SUPER_ADMIN",
      verifiedStatus: "UNVERIFIED",
      trustScore: 100,
      preferredLanguage: "az",
      darkMode: "SYSTEM",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Private PII doc
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("private").doc("info").set({
      userId: ALICE_UID,
      email: "aylin@example.az",
      phone: "+994501234567",
      streetAddress: "Əsəd Əhmədov küç. 14",
      pushEnabled: true,
      smsEnabled: false,
      emailNotifEnabled: true,
      inAppEnabled: true,
      locationPrecision: "APPROXIMATE",
      updatedAt: now,
    })
  );

  // Bob cannot read Alice's profile or private PII
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("private").doc("info").get());
});

test("Civic report lifecycle: create, public query, upvote, terminal lock, and admin email verification", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const realAdminDb = testEnv.authenticatedContext("admin_1", {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const spoofedAdminDb = testEnv.authenticatedContext("spoof_1", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();

  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("reports").doc("rep_001").set({
      userId: ALICE_UID,
      authorDisplayName: "Aylin M.",
      anonymous: false,
      visibility: "PUBLIC",
      title: "Küçə işıqları yanmır",
      description: "Yeni Yasamalda 3 gündür axşam küçə işıqları sönüb.",
      category: "LIGHTING",
      urgency: "HIGH",
      status: "ROUTED",
      city: "Bakı",
      district: "Yasamal",
      settlement: "Yasamal qəsəbəsi",
      neighborhood: "Yeni Yasamal",
      streetAddress: "M. Xiyabani küç.",
      latitude: 40.3882,
      longitude: 49.8015,
      approximateLocation: false,
      assignedAgencyId: "agency_baku_lighting",
      assignedAgencyName: "Bakı Şəhər İşıqlandırma İdarəsi",
      upvotesCount: 0,
      duplicateCount: 0,
      resolutionConfirmedByAuthor: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Unfiltered list fails; filtered public list succeeds
  await assertFails(bobDb.collection("reports").get());
  await assertSucceeds(bobDb.collection("reports").where("visibility", "==", "PUBLIC").get());

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("reports").doc("rep_future").set({
      userId: ALICE_UID,
      authorDisplayName: "Aylin M.",
      anonymous: false,
      visibility: "PUBLIC",
      title: "Gələcək tarixli test",
      description: "Səhv vaxt damğası rədd edilməlidir.",
      category: "ROAD",
      urgency: "LOW",
      status: "NEW",
      city: "Bakı",
      district: "Yasamal",
      neighborhood: "Yeni Yasamal",
      latitude: 40.38,
      longitude: 49.80,
      approximateLocation: true,
      assignedAgencyId: "agency_aayda",
      assignedAgencyName: "AAYDA",
      upvotesCount: 0,
      duplicateCount: 0,
      resolutionConfirmedByAuthor: false,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: created,
    })
  );

  // Neighbor upvote succeeds (+1 only)
  await assertSucceeds(
    bobDb.collection("reports").doc("rep_001").update({
      upvotesCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Spoofed unverified email admin cannot mark resolved
  await assertFails(
    spoofedAdminDb.collection("reports").doc("rep_001").update({
      status: "RESOLVED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Verified admin marks resolved
  await assertSucceeds(
    realAdminDb.collection("reports").doc("rep_001").update({
      status: "RESOLVED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Terminal lock blocks further neighbor upvotes once RESOLVED
  await assertFails(
    bobDb.collection("reports").doc("rep_001").update({
      upvotesCount: 2,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Author can confirm resolution
  await assertSucceeds(
    aliceDb.collection("reports").doc("rep_001").update({
      resolutionConfirmedByAuthor: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Community posts, comments, messaging channels, and immutable audit logs", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 3000);

  await assertSucceeds(
    aliceDb.collection("posts").doc("post_1").set({
      userId: ALICE_UID,
      authorName: "Aylin M.",
      authorRole: "RESIDENT",
      type: "LOST_FOUND",
      scope: "NEIGHBORHOOD",
      visibility: "PUBLIC",
      city: "Bakı",
      district: "Yasamal",
      neighborhood: "Yeni Yasamal",
      title: "İtmiş açar dəsti tapılıb",
      body: "3-cü binanın həyətində qara breloklu açar tapılıb.",
      lostFoundKind: "FOUND",
      pollVotesA: 0,
      pollVotesB: 0,
      likesCount: 0,
      commentsCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").collection("comments").doc("c_1").set({
      postId: "post_1",
      userId: BOB_UID,
      authorName: "Tural Ə.",
      visibility: "PUBLIC",
      text: "Təşəkkürlər, qonşuya xəbər verdim!",
      createdAt: now,
    })
  );

  // Private direct channel isolated to members
  await assertSucceeds(
    aliceDb.collection("channels").doc("ch_dm_1").set({
      title: "Aylin & Tural",
      channelType: "DIRECT",
      visibility: "PRIVATE",
      city: "Bakı",
      neighborhood: "Yeni Yasamal",
      createdBy: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      lastMessageText: "Salam qonşu",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("channels").doc("ch_dm_1").collection("messages").doc("msg_1").set({
      channelId: "ch_dm_1",
      senderId: ALICE_UID,
      senderName: "Aylin M.",
      visibility: "PRIVATE",
      memberUids: [ALICE_UID, BOB_UID],
      text: "Salam qonşu, açar məndədir.",
      edited: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Audit logs are append-only
  await assertSucceeds(
    aliceDb.collection("audit_logs").doc("log_1").set({
      userId: ALICE_UID,
      actorName: "Aylin M.",
      action: "CREATE_REPORT",
      targetPath: "reports/rep_001",
      details: "Created lighting issue report",
      createdAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("audit_logs").doc("log_1").update({ details: "Tampered" })
  );
  await assertFails(
    aliceDb.collection("audit_logs").doc("log_1").delete()
  );
});
