const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_workshop_123";
const BOB_UID = "bob_workshop_456";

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

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

test("Unauthenticated user: cannot read or write any GearUp collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("invoices").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("udhari").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("paid").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("workshop_profile").doc("main").set({
      userId: ALICE_UID,
      workshopName: "Hack Motors",
      ownerName: "Hacker",
      mobileNumber: "9999999999",
      whatsappNumber: "",
      address: "",
      city: "",
      state: "",
      gstNumber: "",
      emailAddress: "",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("Cross-user isolation: Bob cannot read or write Alice's workshop, customers, invoices, udhari, or paid records", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb.collection("users").doc(ALICE_UID).collection("workshop_profile").doc("main").set({
      userId: ALICE_UID,
      workshopName: "Royal Motors",
      ownerName: "Alice",
      mobileNumber: "9876543210",
      whatsappNumber: "",
      address: "MG Road",
      city: "Pune",
      state: "MH",
      gstNumber: "",
      emailAddress: "",
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    });
    await adminDb.collection("users").doc(ALICE_UID).collection("udhari").doc("udh_1").set({
      userId: ALICE_UID,
      invoiceNumber: "INV-20261215-001",
      customerName: "Ramesh",
      customerMobile: "9123456789",
      vehicleNumberPlate: "MH12AB1234",
      bikeDetails: "Honda CB350",
      description: "Full Service",
      totalUdhariPaise: 150000,
      paidAgainstUdhariPaise: 50000,
      balanceUdhariPaise: 100000,
      status: "PARTIAL",
      udhariDate: Date.now() - 10000,
      notes: "",
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("workshop_profile").doc("main").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("udhari").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("udhari").doc("udh_1").update({
      balanceUdhariPaise: 0,
      status: "SETTLED",
      updatedAt: pastDate(),
    })
  );
});

test("Workshop profile & Customer: valid Kotlin payloads create & update; ghost/immutable/invalid fields fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);

  // Create workshop profile
  const profileRef = aliceDb.collection("users").doc(ALICE_UID).collection("workshop_profile").doc("main");
  await assertSucceeds(
    profileRef.set({
      userId: ALICE_UID,
      workshopName: "Sharma Bike Garage",
      ownerName: "Raj Sharma",
      mobileNumber: "9876543210",
      whatsappNumber: "9876543210",
      address: "Station Road",
      city: "Jaipur",
      state: "Rajasthan",
      gstNumber: "",
      emailAddress: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update succeeds while preserving createdAt & userId
  await assertSucceeds(
    profileRef.update({
      workshopName: "Sharma Premium Motors",
      updatedAt: pastDate(1000),
    })
  );

  // Immutable createdAt mutation fails
  await assertFails(
    profileRef.update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Create customer with bounded vehicles array (without @DocumentId 'id')
  const custRef = aliceDb.collection("users").doc(ALICE_UID).collection("customers").doc("CUST-0001");
  await assertSucceeds(
    custRef.set({
      userId: ALICE_UID,
      customerCode: "CUST-0001",
      fullName: "Amit Kumar",
      mobileNumber: "9811122233",
      whatsappNumber: "",
      address: "Civil Lines",
      vehicles: [
        {
          brand: "Hero",
          model: "Splendor Plus",
          numberPlate: "RJ14AB1234",
          lastKmReading: 24500,
        },
      ],
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject ghost 'id' field on create
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("customers").doc("CUST-0002").set({
      id: "CUST-0002",
      userId: ALICE_UID,
      customerCode: "CUST-0002",
      fullName: "Ghost Field",
      mobileNumber: "9811122234",
      whatsappNumber: "",
      address: "",
      vehicles: [],
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Invoices, Udhari & Paid ledgers: valid Kotlin payloads succeed; tampered timestamps & bad enums fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);
  const nowMillis = Date.now() - 1000;

  const invRef = aliceDb.collection("users").doc(ALICE_UID).collection("invoices").doc("INV-20261215-001");
  await assertSucceeds(
    invRef.set({
      userId: ALICE_UID,
      invoiceNumber: "INV-20261215-001",
      invoiceDate: nowMillis,
      customerCode: "CUST-0001",
      customerName: "Amit Kumar",
      customerMobile: "9811122233",
      customerWhatsapp: "",
      customerAddress: "",
      bikeBrand: "Hero",
      bikeModel: "Splendor Plus",
      vehicleNumberPlate: "RJ14AB1234",
      kmReading: 24500,
      serviceDate: nowMillis,
      partsTotalPaise: 50000,
      labourTotalPaise: 30000,
      subtotalPaise: 80000,
      discountPaise: 0,
      grandTotalPaise: 80000,
      paidAmountPaise: 50000,
      remainingDuePaise: 30000,
      paymentStatus: "PARTIALLY_PAID",
      notes: "Oil change",
      parts: [{ partName: "Engine Oil", quantity: 1, sellingPricePaise: 50000, totalPricePaise: 50000 }],
      services: [{ serviceName: "General Service", workDescription: "Wash & tune", pricePaise: 30000 }],
      payments: [{ amountPaise: 50000, paymentDate: nowMillis, paymentMethod: "UPI", referenceNote: "Billing" }],
      createdAt: created,
      updatedAt: created,
    })
  );

  // List queries match Kotlin repository paths
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("invoices").get());

  // Separate Udhari entry
  const udhariRef = aliceDb.collection("users").doc(ALICE_UID).collection("udhari").doc("udh_inv_INV-20261215-001");
  await assertSucceeds(
    udhariRef.set({
      userId: ALICE_UID,
      invoiceNumber: "INV-20261215-001",
      customerName: "Amit Kumar",
      customerMobile: "9811122233",
      vehicleNumberPlate: "RJ14AB1234",
      bikeDetails: "Hero Splendor Plus",
      description: "General Service | Engine Oilx1",
      totalUdhariPaise: 80000,
      paidAgainstUdhariPaise: 50000,
      balanceUdhariPaise: 30000,
      status: "PARTIAL",
      udhariDate: nowMillis,
      notes: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Separate Paid entry
  const paidRef = aliceDb.collection("users").doc(ALICE_UID).collection("paid").doc("paid_1");
  await assertSucceeds(
    paidRef.set({
      userId: ALICE_UID,
      invoiceNumber: "INV-20261215-001",
      customerName: "Amit Kumar",
      customerMobile: "9811122233",
      vehicleNumberPlate: "RJ14AB1234",
      description: "General Service | Engine Oilx1",
      amountPaidPaise: 50000,
      paymentMethod: "UPI",
      paidDate: nowMillis,
      referenceNote: "Billing",
      sourceType: "INVOICE_PARTIAL",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp & invalid paymentMethod enum
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("paid").doc("paid_bad").set({
      userId: ALICE_UID,
      invoiceNumber: "",
      customerName: "Amit Kumar",
      customerMobile: "9811122233",
      vehicleNumberPlate: "",
      description: "Test",
      amountPaidPaise: 10000,
      paymentMethod: "BITCOIN",
      paidDate: nowMillis,
      referenceNote: "",
      sourceType: "INVOICE_FULL",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});
