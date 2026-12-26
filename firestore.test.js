const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_mulhim_123";
const BOB_UID = "bob_mulhim_456";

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

test("Unauthenticated user cannot read or write brands or assets", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/brands`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/assets`).get());
  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/brands`).doc("brand_1").set({
      name: "نور",
      industry: "أزياء",
      audience: "شباب",
      tone: "عصري",
      dialect: "مصري",
      usp: "خامات طبيعية",
      activeFlag: true,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Owner can create, update, list, and delete brand profiles without ghost fields or @DocumentId id", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/brands`).doc("brand_1").set({
      name: "قهوة نجد",
      industry: "مأكولات ومشروبات",
      audience: "محبي القهوة المختصة 20-38",
      tone: "فاخر ودافئ",
      dialect: "خليجي",
      usp: "تحميص يومي لحبوب مختصة",
      slogan: "كل رشفة قصة",
      mission: "نقدم تجربة قهوة أصيلة بلمسة عصرية",
      colorPalette: ["#1C1917", "#D4A017", "#F5F0E6"],
      voicePillars: ["أصيل", "دافئ", "ملهم"],
      activeFlag: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/brands`).get());

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/brands`).doc("brand_1").update({
      slogan: "مذاق يلهم يومك",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/brands`).doc("brand_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field / @DocumentId id
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/brands`).doc("brand_2").set({
      id: "brand_2",
      name: "Test",
      industry: "Tech",
      audience: "All",
      tone: "Bold",
      dialect: "فصحى",
      usp: "Fast",
      activeFlag: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/brands`).doc("brand_future").set({
      name: "Future",
      industry: "Tech",
      audience: "All",
      tone: "Bold",
      dialect: "فصحى",
      usp: "Fast",
      activeFlag: false,
      createdAt: new Date(Date.now() + 120000),
      updatedAt: new Date(Date.now() + 120000),
    })
  );

  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/brands`).doc("brand_1").delete());
});

test("Owner can create, pin, update, and list ad assets; cross-user access denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/assets`).doc("asset_1").set({
      brandId: "brand_1",
      brandName: "قهوة نجد",
      assetType: "CAMPAIGN",
      platform: "Instagram",
      title: "حملة إطلاق الشتاء",
      content: "نص الحملة الإعلانية الكامل...",
      score: 92,
      pinned: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/assets`).get());

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/assets`).doc("asset_1").update({
      pinned: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Invalid assetType rejected
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/assets`).doc("asset_bad").set({
      brandId: "brand_1",
      brandName: "قهوة نجد",
      assetType: "INVALID_TYPE",
      platform: "TikTok",
      title: "خطأ",
      content: "نص",
      pinned: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Cross-user isolation enforced
  await assertFails(bobDb.collection(`users/${ALICE_UID}/assets`).doc("asset_1").get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/assets`).get());
  await assertFails(
    bobDb.collection(`users/${ALICE_UID}/assets`).doc("asset_1").update({
      pinned: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection(`users/${ALICE_UID}/assets`).doc("asset_1").delete());
});
