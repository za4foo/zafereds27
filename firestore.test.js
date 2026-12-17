const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_zafer_1";
const ADMIN_EMAIL = "zaferedis10.com@gmail.com";
const USER_A_UID = "user_alpha_1";
const USER_B_UID = "user_beta_2";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validChannelCreatePayload(overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    name: "Z9foh Sport",
    nameKu: "زافو وەرزشی",
    category: "SPORTS",
    streamUrl: "https://example.com/live/sport.m3u8",
    qualityBadge: "FHD",
    tagline: "Live Kurdish Sports",
    accentColorHex: 0xFFFF2E4C,
    status: "published",
    createdBy: ADMIN_UID,
    createdAt: now,
    updatedAt: now,
    ...overrides,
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

test("Unauthenticated user can read published channels but cannot read hidden channels or write", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("channels").doc("pub_1").set(validChannelCreatePayload({ status: "published" }));
    await db.collection("channels").doc("hid_1").set(validChannelCreatePayload({ status: "hidden" }));
  });

  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertSucceeds(unauthDb.collection("channels").where("status", "==", "published").get());
  await assertSucceeds(unauthDb.collection("channels").doc("pub_1").get());
  await assertFails(unauthDb.collection("channels").doc("hid_1").get());
  await assertFails(unauthDb.collection("channels").doc("pub_1").set(validChannelCreatePayload()));
  await assertFails(unauthDb.collection("users").doc(USER_A_UID).collection("favorites").get());
});

test("Regular signed-in user: filtered published query & published get succeed; hidden/unfiltered/writes fail", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("channels").doc("pub_1").set(validChannelCreatePayload({ status: "published" }));
    await db.collection("channels").doc("hid_1").set(validChannelCreatePayload({ status: "hidden" }));
  });

  const userDb = testEnv
    .authenticatedContext(USER_A_UID, {
      email: "viewer@gmail.com",
      email_verified: true,
    })
    .firestore();

  await assertSucceeds(userDb.collection("channels").where("status", "==", "published").get());
  await assertSucceeds(userDb.collection("channels").doc("pub_1").get());

  await assertFails(userDb.collection("channels").doc("hid_1").get());
  await assertFails(userDb.collection("channels").get());
  await assertFails(
    userDb.collection("channels").doc("user_ch").set(validChannelCreatePayload({ createdBy: USER_A_UID }))
  );
  await assertFails(
    userDb.collection("channels").doc("pub_1").update({ name: "Hijacked", updatedAt: new Date(Date.now() - 500) })
  );
  await assertFails(userDb.collection("channels").doc("pub_1").delete());
});

test("Verified admin: create, partial update, unfiltered list (published + hidden), and delete succeed", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();

  await assertSucceeds(adminDb.collection("channels").doc("ch_1").set(validChannelCreatePayload()));
  await assertSucceeds(
    adminDb
      .collection("channels")
      .doc("ch_2")
      .set(
        validChannelCreatePayload({
          status: "hidden",
          logoUrl: "https://example.com/logo.png",
        })
      )
  );

  const snap = await assertSucceeds(adminDb.collection("channels").get());
  if (snap.size !== 2) {
    throw new Error(`Expected 2 channels for admin list, got ${snap.size}`);
  }

  await assertSucceeds(
    adminDb.collection("channels").doc("ch_1").update({
      name: "Z9foh Sport HD",
      status: "hidden",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(adminDb.collection("channels").doc("ch_2").delete());
});

test("Per-user favorites: owner create/list/get/delete succeed; update and cross-user access fail", async () => {
  const aliceDb = testEnv.authenticatedContext(USER_A_UID).firestore();
  const bobDb = testEnv.authenticatedContext(USER_B_UID).firestore();

  const favRef = aliceDb.collection("users").doc(USER_A_UID).collection("favorites").doc("rudaw_tv");

  await assertSucceeds(
    favRef.set({
      userId: USER_A_UID,
      channelId: "rudaw_tv",
      createdAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(favRef.get());
  await assertSucceeds(aliceDb.collection("users").doc(USER_A_UID).collection("favorites").get());
  await assertFails(favRef.update({ channelId: "waar_tv" }));

  await assertFails(bobDb.collection("users").doc(USER_A_UID).collection("favorites").get());
  await assertFails(bobDb.collection("users").doc(USER_A_UID).collection("favorites").doc("rudaw_tv").delete());
  await assertSucceeds(favRef.delete());
});
