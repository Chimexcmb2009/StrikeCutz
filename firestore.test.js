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
const ADMIN_UID = "admin_chimex";
const ADMIN_EMAIL = "anifranciscaomeje@gmail.com";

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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("payment_requests").get());
  await assertFails(unauthDb.collection("app_config").doc("main").get());
});

test("User registration prevents self-granting ADMIN role or proUnlocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 1000);

  // Valid regular user creation succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "AliceGamer",
      email: "alice@example.com",
      role: "USER",
      proUnlocked: false,
      verificationChannel: "GOOGLE",
      channelVerified: true,
      biometricEnabled: false,
      windowStartedAtMs: 1700000000000,
      cooldownUntilMs: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Regular user cannot self-promote to ADMIN or proUnlocked
  await assertFails(
    aliceDb.collection("users").doc("alice_hacked").set({
      userId: "alice_hacked",
      displayName: "Hacker",
      role: "ADMIN",
      proUnlocked: true,
      verificationChannel: "GOOGLE",
      channelVerified: true,
      biometricEnabled: false,
      windowStartedAtMs: 1700000000000,
      cooldownUntilMs: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Regular user cannot escalate proUnlocked on update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      proUnlocked: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Email spoofing test: unverified admin email is rejected", async () => {
  const spoofDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(
    spoofDb.collection("app_config").doc("main").set({
      githubRepo: "ChimexCMB/StrikeCut",
      palmpayAccountName: "ChimexCMB",
      palmpayAccountNumber: "9012345678",
      palmpayBankName: "PalmPay",
      proPriceLabel: "NGN 2500",
      updatedAt: now,
    })
  );
});

test("Cross-user isolation on users and projects subcollections", async () => {
  const now = new Date(Date.now() - 2000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      email: "bob@example.com",
      role: "USER",
      proUnlocked: false,
      verificationChannel: "GOOGLE",
      channelVerified: true,
      biometricEnabled: false,
      windowStartedAtMs: 1700000000000,
      cooldownUntilMs: 0,
      createdAt: now,
      updatedAt: now,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("projects").get());

  // Owner project creation & list succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_1").set({
      userId: ALICE_UID,
      title: "Blood Strike Ace",
      platformName: "TIKTOK",
      aspectLabel: "9:16",
      lutLabel: "Demon Red",
      clipCount: 2,
      totalDurationMs: 14500,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("projects").get());
});

test("PalmPay payment requests: user submits PENDING, only verified Admin can APPROVE & unlock Pro", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      role: "USER",
      proUnlocked: false,
      verificationChannel: "GOOGLE",
      channelVerified: true,
      biometricEnabled: false,
      windowStartedAtMs: 1700000000000,
      cooldownUntilMs: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // User cannot submit pre-approved payment request
  await assertFails(
    aliceDb.collection("payment_requests").doc("req_fake").set({
      userId: ALICE_UID,
      senderName: "Alice",
      palmpayRef: "PP-999999",
      amountNaira: 2500,
      status: "APPROVED",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid PENDING submission succeeds
  await assertSucceeds(
    aliceDb.collection("payment_requests").doc("req_1").set({
      userId: ALICE_UID,
      userEmail: "alice@example.com",
      senderName: "Alice Gamer",
      palmpayRef: "PP-884422",
      amountNaira: 2500,
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Filtered query matches rule; unfiltered list fails for non-admin
  await assertSucceeds(aliceDb.collection("payment_requests").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("payment_requests").get());

  // Regular user cannot approve own request
  await assertFails(
    aliceDb.collection("payment_requests").doc("req_1").update({
      status: "APPROVED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Verified Admin approves payment request & unlocks Pro on Alice's user doc
  await assertSucceeds(
    adminDb.collection("payment_requests").doc("req_1").update({
      status: "APPROVED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      proUnlocked: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    adminDb.collection("app_config").doc("main").set({
      githubRepo: "ChimexCMB/StrikeCut",
      palmpayAccountName: "ChimexCMB",
      palmpayAccountNumber: "8100000000",
      palmpayBankName: "PalmPay",
      proPriceLabel: "NGN 2,500",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
