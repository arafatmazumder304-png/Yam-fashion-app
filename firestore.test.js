const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_customer_123";
const BOB_UID = "bob_customer_456";
const ADMIN_UID = "admin_sadiya_001";
const ADMIN_EMAIL = "sadiya84999@gmail.com";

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

test("Unauthenticated users: denied read and write across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("products").get());
  await assertFails(unauthDb.collection("categories").get());
  await assertFails(unauthDb.collection("banners").get());
  await assertFails(unauthDb.collection("coupons").get());
  await assertFails(unauthDb.collection("orders").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("orders").doc("ord_1").set({
      orderNumber: "MN-1001",
      userId: ALICE_UID,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("User profiles & addresses: strict owner isolation, no cross-user access or shadow fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const ts = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Laurent",
      email: "alice@example.com",
      phone: "+8801711000000",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject shadow field (privilege escalation attempt)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(),
    })
  );

  // Reject cross-user read/list
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());

  // Address subcollection
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("addresses").doc("addr_1").set({
      userId: ALICE_UID,
      label: "Home",
      recipientName: "Alice Laurent",
      phone: "+8801711000000",
      streetAddress: "House 14, Road 7, Banani",
      city: "Dhaka",
      district: "Dhaka",
      defaultAddress: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("addresses").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("addresses").get());
});

test("Email spoofing defense: unverified admin email is rejected for admin mutations", async () => {
  const spoofedAdminDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();

  const ts = pastDate();
  await assertFails(
    spoofedAdminDb.collection("categories").doc("cat_women").set({
      name: "Women",
      slug: "women",
      imageKey: "drawable:img_collection_women",
      sortOrder: 1,
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Verified Admin: manages categories, products, coupons, banners, settings", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();

  const ts = pastDate(10000);

  // Admin creates category
  await assertSucceeds(
    adminDb.collection("categories").doc("cat_women").set({
      name: "Women",
      slug: "women",
      imageKey: "drawable:img_collection_women",
      sortOrder: 1,
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Customer cannot create category
  await assertFails(
    aliceDb.collection("categories").doc("cat_hacked").set({
      name: "Hacked",
      slug: "hacked",
      imageKey: "",
      sortOrder: 1,
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Admin creates product (no "id" field in map!)
  await assertSucceeds(
    adminDb.collection("products").doc("prod_blazer").set({
      title: "Structured Linen Blazer",
      brand: "Maison Noir",
      description: "Tailored ivory linen blazer with horn buttons.",
      categoryId: "cat_women",
      categoryName: "Women",
      originalPrice: 185.0,
      discountedPrice: 149.0,
      imageUrls: ["drawable:img_collection_women"],
      sizes: ["XS", "S", "M", "L"],
      colors: ["Ivory", "Obsidian", "Sand"],
      stockCount: 24,
      rating: 4.8,
      reviewCount: 12,
      salesCount: 40,
      featured: true,
      trending: true,
      newArrival: true,
      flashSale: false,
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Customer cannot tamper with product price
  await assertFails(
    aliceDb.collection("products").doc("prod_blazer").update({
      discountedPrice: 1.0,
      updatedAt: pastDate(),
    })
  );

  // Customer can read products and categories
  await assertSucceeds(aliceDb.collection("products").get());
  await assertSucceeds(aliceDb.collection("categories").get());

  // Admin creates coupon & app settings
  await assertSucceeds(
    adminDb.collection("coupons").doc("noir15").set({
      code: "NOIR15",
      description: "15% off orders over $100",
      discountType: "PERCENTAGE",
      discountValue: 15.0,
      minOrderAmount: 100.0,
      maxDiscountAmount: 60.0,
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    adminDb.collection("app_settings").doc("storefront").set({
      storeName: "Maison Noir",
      deliveryFee: 8.0,
      freeShippingThreshold: 150.0,
      flashSaleTitle: "Autumn Atelier Edit",
      flashSaleActive: true,
      supportEmail: "concierge@maisonnoir.shop",
      supportPhone: "+8801700000000",
      updatedAt: ts,
    })
  );
});

test("Cart, Wishlist, Reviews & Orders: Kotlin-mirrored flows and state locks", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  const ts = pastDate(10000);

  await assertSucceeds(
    adminDb.collection("products").doc("prod_coat").set({
      title: "Charcoal Wool Overcoat",
      brand: "Maison Noir",
      description: "Double-breasted virgin wool overcoat.",
      categoryId: "cat_women",
      categoryName: "Women",
      originalPrice: 320.0,
      discountedPrice: 280.0,
      imageUrls: ["drawable:img_hero_editorial"],
      sizes: ["S", "M", "L"],
      colors: ["Charcoal", "Black"],
      stockCount: 15,
      rating: 4.9,
      reviewCount: 4,
      salesCount: 18,
      featured: true,
      trending: true,
      newArrival: true,
      flashSale: true,
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Cart CRUD
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cart").doc("item_1").set({
      userId: ALICE_UID,
      productId: "prod_coat",
      productTitle: "Charcoal Wool Overcoat",
      productImage: "drawable:img_hero_editorial",
      unitPrice: 280.0,
      originalPrice: 320.0,
      selectedSize: "M",
      selectedColor: "Charcoal",
      quantity: 1,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cart").doc("item_1").update({
      quantity: 2,
      updatedAt: pastDate(),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("cart").get());

  // Wishlist add/remove
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("wishlist").doc("prod_coat").set({
      userId: ALICE_UID,
      productId: "prod_coat",
      productTitle: "Charcoal Wool Overcoat",
      productImage: "drawable:img_hero_editorial",
      price: 280.0,
      originalPrice: 320.0,
      categoryName: "Women",
      createdAt: ts,
    })
  );

  // Review creation
  await assertSucceeds(
    aliceDb.collection("products").doc("prod_coat").collection("reviews").doc("rev_1").set({
      productId: "prod_coat",
      userId: ALICE_UID,
      authorName: "Alice Laurent",
      rating: 5,
      comment: "Impeccable drape and warmth.",
      verifiedPurchase: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Order creation: cannot forge PAID status from client!
  await assertFails(
    aliceDb.collection("orders").doc("ord_forged").set({
      orderNumber: "MN-9999",
      userId: ALICE_UID,
      customerName: "Alice Laurent",
      customerEmail: "alice@example.com",
      phone: "+8801711000000",
      streetAddress: "14 Banani",
      city: "Dhaka",
      district: "Dhaka",
      items: [{ productId: "prod_coat", title: "Charcoal Wool Overcoat", size: "M", color: "Charcoal", quantity: 1, unitPrice: 280.0 }],
      subtotal: 280.0,
      discountAmount: 0.0,
      deliveryFee: 0.0,
      totalAmount: 280.0,
      paymentMethod: "BKASH",
      paymentStatus: "PAID",
      status: "PENDING",
      returnRequested: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid order creation (COD -> UNPAID, PENDING)
  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_101").set({
      orderNumber: "MN-101",
      userId: ALICE_UID,
      customerName: "Alice Laurent",
      customerEmail: "alice@example.com",
      phone: "+8801711000000",
      streetAddress: "14 Banani",
      city: "Dhaka",
      district: "Dhaka",
      items: [{ productId: "prod_coat", title: "Charcoal Wool Overcoat", size: "M", color: "Charcoal", quantity: 1, unitPrice: 280.0 }],
      subtotal: 280.0,
      discountAmount: 0.0,
      deliveryFee: 0.0,
      totalAmount: 280.0,
      paymentMethod: "COD",
      paymentStatus: "UNPAID",
      status: "PENDING",
      returnRequested: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Customer query aligned with security rule
  await assertSucceeds(aliceDb.collection("orders").where("userId", "==", ALICE_UID).get());
  // Unfiltered query by non-admin fails
  await assertFails(aliceDb.collection("orders").get());
  // Admin can list all orders
  await assertSucceeds(adminDb.collection("orders").get());

  // Customer cannot self-promote order to DELIVERED
  await assertFails(
    aliceDb.collection("orders").doc("ord_101").update({
      status: "DELIVERED",
      updatedAt: pastDate(),
    })
  );

  // Customer can cancel eligible PENDING order
  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_101").update({
      status: "CANCELLED",
      cancelReason: "Ordered wrong size",
      updatedAt: pastDate(),
    })
  );

  // Terminal state lock: customer cannot modify CANCELLED order anymore
  await assertFails(
    aliceDb.collection("orders").doc("ord_101").update({
      status: "CANCELLED",
      cancelReason: "Changed mind",
      updatedAt: pastDate(),
    })
  );
});
