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

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validCarPayload(ownerUid, overrides = {}) {
  const past = new Date(Date.now() - 5000);
  return {
    userId: ownerUid,
    brand: "Toyota",
    model: "Camry 70",
    year: 2021,
    priceUsd: 24500,
    mileageKm: 42000,
    engineVolume: 2.5,
    fuelType: "Бензин",
    transmission: "Автомат",
    bodyType: "Седан",
    driveType: "Алдыңкы",
    steeringWheel: "Сол руль",
    color: "Ак",
    city: "Бишкек",
    description: "Жакшы абалда, боёксуз.",
    sellerName: "Азамат",
    contactPhone: "+996700123456",
    photoUrls: ["https://res.cloudinary.com/demo/image/upload/camry.jpg"],
    cloudinaryPublicIds: ["camry"],
    status: "ACTIVE",
    promotionTier: "FREE",
    customsCleared: true,
    negotiable: true,
    createdAt: past,
    updatedAt: past,
    ...overrides,
  };
}

function validPaymentPayload(userUid, paymentId, carId, overrides = {}) {
  const past = new Date(Date.now() - 5000);
  return {
    userId: userUid,
    paymentId,
    carId,
    carTitle: "Toyota Camry 70 2021",
    planId: "VIP",
    amountKgs: 450,
    cardType: "FINIK_QR",
    status: "PENDING",
    mode: "SANDBOX_PREVIEW",
    note: "Finik тест төлөм",
    createdAt: past,
    updatedAt: past,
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated user: denied all reads and writes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("cars").where("status", "==", "ACTIVE").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("cars").doc("car_1").set(validCarPayload(ALICE_UID)));
});

test("Users profile: owner CRUD succeeds, cross-user denied, shadow field rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Азамат",
      email: "azamat@example.com",
      phone: "+996700123456",
      city: "Бишкек",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Cross-user read & write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Хакер", updatedAt: new Date(Date.now() - 1000) }));

  // Shadow update with ghost field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Partial update by owner succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      city: "Ош",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Cars: create FREE ACTIVE, public ACTIVE query alignment, unfiltered list rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Owner creates valid listing
  await assertSucceeds(aliceDb.collection("cars").doc("car_1").set(validCarPayload(ALICE_UID)));

  // Reject creating with self-granted VIP
  await assertFails(
    aliceDb.collection("cars").doc("car_vip").set(validCarPayload(ALICE_UID, { promotionTier: "VIP" }))
  );

  // Reject @DocumentId `id` field inside body
  await assertFails(
    aliceDb.collection("cars").doc("car_id_bad").set(validCarPayload(ALICE_UID, { id: "car_id_bad" }))
  );

  // Bob can query ACTIVE cars (matches Kotlin query)
  await assertSucceeds(bobDb.collection("cars").where("status", "==", "ACTIVE").get());

  // Unfiltered list rejected by rules
  await assertFails(bobDb.collection("cars").get());

  // Alice can query own cars (matches Kotlin query)
  await assertSucceeds(aliceDb.collection("cars").where("userId", "==", ALICE_UID).get());

  // Bob cannot update or delete Alice's car
  await assertFails(bobDb.collection("cars").doc("car_1").update({ priceUsd: 1, updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(bobDb.collection("cars").doc("car_1").delete());

  // Alice can edit details & toggle SOLD
  await assertSucceeds(
    aliceDb.collection("cars").doc("car_1").update({
      priceUsd: 23900,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("cars").doc("car_1").update({
      status: "SOLD",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Once SOLD, Bob cannot read Alice's non-ACTIVE listing
  await assertFails(bobDb.collection("cars").doc("car_1").get());
});

test("Favorites: owner-scoped empty & populated list succeed, cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Empty list query succeeds
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("favorites").get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("favorites").doc("car_1").set({
      carId: "car_1",
      brand: "Toyota",
      model: "Camry 70",
      year: 2021,
      priceUsd: 24500,
      city: "Бишкек",
      createdAt: new Date(Date.now() - 2000),
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("favorites").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("favorites").doc("car_1").delete());
});

test("Finik payments & promotion activation: price integrity, terminal locking, and car boost gate", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("cars").doc("car_1").set(validCarPayload(ALICE_UID)));

  // Reject price tampering (VIP must be 450 KGS)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("payments").doc("pay_tampered")
      .set(validPaymentPayload(ALICE_UID, "pay_tampered", "car_1", { amountKgs: 1 }))
  );

  // Reject forging SUCCEEDED in LIVE mode
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("payments").doc("pay_live")
      .set(validPaymentPayload(ALICE_UID, "pay_live", "car_1", { mode: "LIVE" }))
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("payments").doc("pay_live")
      .update({ status: "SUCCEEDED", updatedAt: new Date(Date.now() - 1000) })
  );

  // Reject boosting car with unpaid/PENDING payment
  await assertFails(
    aliceDb.collection("cars").doc("car_1").update({
      promotionTier: "VIP",
      promotionPaymentId: "pay_live",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Valid SANDBOX_PREVIEW payment flow succeeds end-to-end
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("payments").doc("pay_demo")
      .set(validPaymentPayload(ALICE_UID, "pay_demo", "car_1", { mode: "SANDBOX_PREVIEW" }))
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("payments").doc("pay_demo")
      .update({ status: "SUCCEEDED", note: "Sandbox тест ырасталды", updatedAt: new Date(Date.now() - 1000) })
  );

  // Terminal state lock: cannot modify after SUCCEEDED
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("payments").doc("pay_demo")
      .update({ status: "CANCELED", updatedAt: new Date(Date.now() - 500) })
  );

  // Now boosting car_1 with matching SUCCEEDED payment succeeds
  await assertSucceeds(
    aliceDb.collection("cars").doc("car_1").update({
      promotionTier: "VIP",
      promotionPaymentId: "pay_demo",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob cannot read Alice's payments
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("payments").doc("pay_demo").get());
});
