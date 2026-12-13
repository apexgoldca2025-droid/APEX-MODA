const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_alfredo";
const ADMIN_EMAIL = "belandrialfredo@gmail.com";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProductPayload(overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    name: "Camisa Obsidian Sastrería",
    description: "Algodón egipcio negro con botones dorados.",
    category: "CAMISA",
    catalogScope: "PUBLIC",
    price: 89.0,
    available: true,
    imageKey: "shirt_obsidian",
    sizeStock: { S: 4, M: 8, L: 6, XL: 2 },
    totalSold: 0,
    revenueGenerated: 0.0,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validOrderPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    customerName: "Alice",
    customerEmail: "alice@example.com",
    itemsSummary: "Camisa Obsidian Sastrería (M) x1",
    sizeTags: ["M"],
    primaryCategory: "CAMISA",
    totalUnits: 1,
    totalAmount: 89.0,
    shirtsCount: 1,
    pantsCount: 0,
    shirtsRevenue: 89.0,
    pantsRevenue: 0.0,
    status: "COMPLETADO",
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

test("Unauthenticated visitor: can read PUBLIC catalog/categories/settings for shared links, cannot write or read orders", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const now = new Date(Date.now() - 2000);
    await ctx.firestore().collection("categories").doc("cat_camisa").set({
      code: "CAMISA",
      displayName: "Camisas",
      singularName: "Camisa",
      defaultSizes: ["S", "M", "L", "XL"],
      sortOrder: 1,
      createdAt: now,
    });
    await ctx.firestore().collection("products").doc("prod_public").set(validProductPayload());
    await ctx.firestore().collection("settings").doc("embroidery_pricing").set({
      prices: { "1 bordado": 15, "2 bordados": 18 },
      updatedAt: now,
    });
    await ctx.firestore().collection("orders").doc("ord_private").set(validOrderPayload(ALICE_UID));
  });

  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertSucceeds(unauthDb.collection("categories").get());
  await assertSucceeds(unauthDb.collection("products").where("catalogScope", "==", "PUBLIC").get());
  await assertSucceeds(unauthDb.collection("settings").doc("embroidery_pricing").get());

  // Unauthenticated visitors cannot write anything or read orders
  await assertFails(unauthDb.collection("products").get());
  await assertFails(unauthDb.collection("products").doc("prod_1").set(validProductPayload()));
  await assertFails(unauthDb.collection("categories").doc("cat_hack").set({
    code: "HACK",
    displayName: "Hack",
    singularName: "Hack",
    defaultSizes: ["S"],
    sortOrder: 9,
    createdAt: new Date(Date.now() - 1000),
  }));
  await assertFails(unauthDb.collection("orders").where("userId", "==", ALICE_UID).get());
  await assertFails(unauthDb.collection("orders").doc("ord_1").set(validOrderPayload(ALICE_UID)));
});

test("Admin: can create, update sizes/prices/availability, and delete products; rejects @DocumentId field", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();

  await assertSucceeds(adminDb.collection("products").doc("prod_camisa_1").set(validProductPayload()));

  // Partial update of price, availability, and sizeStock
  await assertSucceeds(
    adminDb.collection("products").doc("prod_camisa_1").update({
      price: 95.0,
      available: false,
      sizeStock: { S: 10, M: 12, L: 5, XL: 0 },
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    adminDb.collection("products").doc("prod_camisa_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost 'id' field in create payload
  await assertFails(
    adminDb.collection("products").doc("prod_camisa_2").set(validProductPayload({ id: "prod_camisa_2" }))
  );

  // Admin can delete product
  await assertSucceeds(adminDb.collection("products").doc("prod_camisa_1").delete());
});

test("Spoofed unverified admin email is rejected", async () => {
  const spoofDb = testEnv
    .authenticatedContext("spoof_uid", { email: ADMIN_EMAIL, email_verified: false })
    .firestore();

  await assertFails(spoofDb.collection("products").doc("prod_spoof").set(validProductPayload()));
});

test("Customer: can query scoped catalog and complete purchase batch, cannot tamper price or delete products", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("products").doc("prod_1").set(validProductPayload());
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();

  // Scoped catalog query succeeds; unfiltered query fails
  await assertSucceeds(aliceDb.collection("products").where("catalogScope", "==", "PUBLIC").get());
  await assertFails(aliceDb.collection("products").get());

  // Customer cannot create or delete products
  await assertFails(aliceDb.collection("products").doc("prod_2").set(validProductPayload()));
  await assertFails(aliceDb.collection("products").doc("prod_1").delete());

  // Customer cannot tamper with price
  await assertFails(
    aliceDb.collection("products").doc("prod_1").update({
      price: 1.0,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Customer can submit valid order and purchase stock update
  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_alice_1").set(validOrderPayload(ALICE_UID))
  );
  await assertSucceeds(
    aliceDb.collection("products").doc("prod_1").update({
      sizeStock: { S: 4, M: 7, L: 6, XL: 2 },
      totalSold: 1,
      revenueGenerated: 89.0,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Orders isolation: customer can only read own orders; admin can list all orders and update status", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("orders").doc("ord_bob").set(validOrderPayload(BOB_UID));
    await ctx.firestore().collection("orders").doc("ord_alice").set(validOrderPayload(ALICE_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();

  await assertSucceeds(aliceDb.collection("orders").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("orders").get());
  await assertFails(aliceDb.collection("orders").doc("ord_bob").get());
  await assertFails(
    aliceDb.collection("orders").doc("ord_alice").update({
      status: "ENTREGADO",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Admin can list all orders and update status
  await assertSucceeds(adminDb.collection("orders").get());
  await assertSucceeds(
    adminDb.collection("orders").doc("ord_bob").update({
      status: "EN_CAMINO",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Categories: admin can add/delete custom tabs like Gorras and create products in them; customers can only read", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true })
    .firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  const catPayload = {
    code: "GORRAS",
    displayName: "Gorras",
    singularName: "Gorras",
    defaultSizes: ["Única"],
    sortOrder: 3,
    createdAt: new Date(Date.now() - 1000),
  };

  await assertSucceeds(unauthDb.collection("categories").get());
  await assertFails(aliceDb.collection("categories").doc("cat_gorras").set(catPayload));
  await assertSucceeds(adminDb.collection("categories").doc("cat_gorras").set(catPayload));
  await assertSucceeds(aliceDb.collection("categories").get());

  // Admin can publish a product in custom category GORRAS with embroideryPrices & compressed data URL
  await assertSucceeds(
    adminDb.collection("products").doc("prod_gorra_1").set(
      validProductPayload({
        name: "Gorra Azul Apex",
        category: "GORRAS",
        imageKey: "data:image/jpeg;base64,/9j/4AAQSkZJRgABAQAAAQABAAD/",
        sizeStock: { "ÚNICA": 10 },
        embroideryPrices: { "1 bordado": 15, "2 bordados": 18, "3 bordados": 21 }
      })
    )
  );
  // Reject oversized imageKey (> 200000 chars)
  await assertFails(
    adminDb.collection("products").doc("prod_gorra_big").set(
      validProductPayload({
        name: "Gorra Oversized",
        category: "GORRAS",
        imageKey: "x".repeat(200005),
      })
    )
  );
  await assertFails(aliceDb.collection("categories").doc("cat_gorras").delete());
  await assertSucceeds(adminDb.collection("categories").doc("cat_gorras").delete());
});

test("Settings: admin can save embroidery prices; customers can read but cannot write", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true })
    .firestore();

  const settingsPayload = {
    prices: { "1 bordado": 15, "2 bordados": 18, "3 bordados": 21, "4 bordados": 24, "5 bordados": 27, "Sin bordado": 12 },
    updatedAt: new Date(Date.now() - 1000),
  };

  await assertFails(aliceDb.collection("settings").doc("embroidery_pricing").set(settingsPayload));
  await assertSucceeds(adminDb.collection("settings").doc("embroidery_pricing").set(settingsPayload));
  await assertSucceeds(aliceDb.collection("settings").doc("embroidery_pricing").get());
});

