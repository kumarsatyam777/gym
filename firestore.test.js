const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const OWNER_A = "owner_a_uid";
const OWNER_B = "owner_b_uid";
const CLIENT_1 = "client_1_uid";
const CLIENT_2 = "client_2_uid";
const SUPER_ADMIN_EMAIL = "krsatyampersonal@gmail.com";

let testEnv;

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

const pastDate = () => new Date(Date.now() - 2000);
const futureDate = () => new Date(Date.now() + 60000);

function baseProfile(uid, role = "CLIENT", gymId = "") {
  const data = {
    userId: uid,
    displayName: "Aarav Sharma",
    role,
    proteinTargetG: 120,
    calorieTargetKcal: 2200,
    waterTargetMl: 3000,
    shareNutritionWithGym: false,
    onboardingDone: true,
    createdAt: pastDate(),
    updatedAt: pastDate(),
  };
  if (gymId) data.gymId = gymId;
  return data;
}

test("Unauthenticated users cannot read or write any data", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(CLIENT_1).get());
  await assertFails(db.collection("gyms").doc("gym_a").get());
  await assertFails(db.collection("users").doc(CLIENT_1).set(baseProfile(CLIENT_1)));
});

test("User profile isolation and role self-escalation prevention", async () => {
  const c1 = testEnv.authenticatedContext(CLIENT_1).firestore();
  const c2 = testEnv.authenticatedContext(CLIENT_2).firestore();

  await assertSucceeds(c1.collection("users").doc(CLIENT_1).set(baseProfile(CLIENT_1, "CLIENT")));
  await assertFails(c2.collection("users").doc(CLIENT_1).get());
  await assertFails(c2.collection("users").doc(CLIENT_1).update({ displayName: "Hack", updatedAt: pastDate() }));

  // Reject self-assigned SUPER_ADMIN role
  await assertFails(c2.collection("users").doc(CLIENT_2).set(baseProfile(CLIENT_2, "SUPER_ADMIN")));

  // Reject future timestamps
  await assertFails(
    c2.collection("users").doc(CLIENT_2).set({
      ...baseProfile(CLIENT_2),
      createdAt: futureDate(),
      updatedAt: futureDate(),
    })
  );

  // Reject @DocumentId "id" field in payload
  await assertFails(
    c2.collection("users").doc(CLIENT_2).set({
      id: CLIENT_2,
      ...baseProfile(CLIENT_2),
    })
  );
});

test("Personal meal, water, weight, and workout isolation", async () => {
  const c1 = testEnv.authenticatedContext(CLIENT_1).firestore();
  const c2 = testEnv.authenticatedContext(CLIENT_2).firestore();
  const now = pastDate();

  await assertSucceeds(
    c1.collection("users").doc(CLIENT_1).collection("meals").doc("meal_1").set({
      userId: CLIENT_1,
      dateKey: "2026-12-23",
      category: "LUNCH",
      name: "Dal and Paneer Bowl",
      servingLabel: "1 bowl",
      servings: 1,
      calories: 520,
      proteinG: 28,
      carbsG: 48,
      fatG: 22,
      fiberG: 9,
      source: "AI_SCAN",
      ingredients: ["Yellow dal", "Grilled paneer", "Roti"],
      favorite: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Owner updates meal name partially
  await assertSucceeds(
    c1.collection("users").doc(CLIENT_1).collection("meals").doc("meal_1").update({
      name: "Dal & Paneer Thali",
      proteinG: 30,
      updatedAt: pastDate(),
    })
  );

  // Cross-user read & write denied
  await assertFails(c2.collection("users").doc(CLIENT_1).collection("meals").get());
  await assertFails(c2.collection("users").doc(CLIENT_1).collection("meals").doc("meal_1").delete());

  // Water log create & immutable update denied
  await assertSucceeds(
    c1.collection("users").doc(CLIENT_1).collection("water_logs").doc("w_1").set({
      userId: CLIENT_1,
      dateKey: "2026-12-23",
      amountMl: 500,
      containerLabel: "Bottle",
      createdAt: pastDate(),
    })
  );
  await assertFails(
    c1.collection("users").doc(CLIENT_1).collection("water_logs").doc("w_1").update({ amountMl: 999 })
  );
});

test("Multi-tenant gym isolation: Owner A and Owner B cannot cross-access", async () => {
  const oa = testEnv.authenticatedContext(OWNER_A).firestore();
  const ob = testEnv.authenticatedContext(OWNER_B).firestore();
  const c1 = testEnv.authenticatedContext(CLIENT_1).firestore();
  const now = pastDate();

  // Owner A creates Gym A + join code + plan + member + payment
  await assertSucceeds(
    oa.collection("gyms").doc("gym_a").set({
      ownerUid: OWNER_A,
      name: "Iron Sage Studio",
      joinCode: "IRON2026",
      city: "Bengaluru",
      contactPhone: "+919876543210",
      subscriptionPlan: "PRO",
      status: "ACTIVE",
      remindersEnabled: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    oa.collection("gym_codes").doc("IRON2026").set({
      gymId: "gym_a",
      gymName: "Iron Sage Studio",
      city: "Bengaluru",
      ownerUid: OWNER_A,
      active: true,
      createdAt: now,
    })
  );
  await assertSucceeds(
    oa.collection("gyms").doc("gym_a").collection("members").doc("mem_1").set({
      ownerUid: OWNER_A,
      gymId: "gym_a",
      linkedUserId: CLIENT_1,
      fullName: "Aarav Sharma",
      planName: "Quarterly Strength",
      status: "ACTIVE",
      paymentStatus: "PENDING",
      amountDueInr: 4500,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    oa.collection("gyms").doc("gym_a").collection("payments").doc("pay_1").set({
      ownerUid: OWNER_A,
      gymId: "gym_a",
      memberId: "mem_1",
      memberName: "Aarav Sharma",
      linkedUserId: CLIENT_1,
      planName: "Quarterly Strength",
      amountInr: 2000,
      method: "UPI",
      status: "COMPLETED",
      receiptNo: "VS-1001",
      dateKey: "2026-12-23",
      createdAt: now,
    })
  );

  // Owner B cannot read/modify Gym A or its members/payments
  await assertFails(ob.collection("gyms").doc("gym_a").get());
  await assertFails(ob.collection("gyms").doc("gym_a").collection("members").doc("mem_1").get());
  await assertFails(
    ob.collection("gyms").doc("gym_a").collection("members").where("ownerUid", "==", OWNER_A).get()
  );
  await assertFails(
    ob.collection("gyms").doc("gym_a").collection("payments").doc("pay_1").update({ status: "REFUNDED" })
  );

  // Owner A's aligned query succeeds
  await assertSucceeds(
    oa.collection("gyms").doc("gym_a").collection("members").where("ownerUid", "==", OWNER_A).get()
  );

  // Client 1 can read own linked member & payment records using filtered query
  await assertSucceeds(
    c1.collection("gyms").doc("gym_a").collection("members").where("linkedUserId", "==", CLIENT_1).get()
  );
  await assertSucceeds(
    c1.collection("gyms").doc("gym_a").collection("payments").where("linkedUserId", "==", CLIENT_1).get()
  );

  // Client 1 cannot delete payments or spoof ownerUid
  await assertFails(c1.collection("gyms").doc("gym_a").collection("payments").doc("pay_1").delete());
  await assertFails(oa.collection("gyms").doc("gym_a").collection("payments").doc("pay_1").delete());

  // Unfiltered list on gyms fails for Owner A
  await assertFails(oa.collection("gyms").get());
});

test("Super Admin verified email vs unverified spoofing test", async () => {
  const now = pastDate();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("gyms").doc("gym_x").set({
      ownerUid: OWNER_A,
      name: "Apex Barbell",
      joinCode: "APEX2026",
      subscriptionPlan: "FREE",
      status: "ACTIVE",
      createdAt: now,
      updatedAt: now,
    });
  });

  const spoofedAdmin = testEnv.authenticatedContext("spoof_uid", {
    email: SUPER_ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  const realAdmin = testEnv.authenticatedContext("admin_uid", {
    email: SUPER_ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  await assertFails(spoofedAdmin.collection("gyms").get());
  await assertFails(spoofedAdmin.collection("gyms").doc("gym_x").update({ status: "SUSPENDED", updatedAt: pastDate() }));

  await assertSucceeds(realAdmin.collection("gyms").get());
  await assertSucceeds(realAdmin.collection("gyms").doc("gym_x").update({ status: "SUSPENDED", updatedAt: pastDate() }));
});
