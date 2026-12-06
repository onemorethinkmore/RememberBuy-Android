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
const CAROL_UID = "carol_789";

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

// --- Unauthenticated Bounds ---
test("Unauthenticated user: cannot read or write lists", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("lists").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("lists").doc("list1").set({
      userId: ALICE_UID,
      name: "Groceries",
      colorHex: "#4CAF50",
      iconName: "cart",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(unauthDb.collection("sharedLists").where("memberUids", "array-contains", ALICE_UID).get());
  await assertFails(unauthDb.collection("listInvites").doc("ABC12345").get());
});

test("Unauthenticated user: cannot read or write items", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("items").get());
});

// --- Cross-user Isolation ---
test("Authenticated user: cannot read another user's private lists or items", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const now = new Date(Date.now() - 1000);
    await context.firestore().collection("users").doc(ALICE_UID).collection("lists").doc("list1").set({
      userId: ALICE_UID,
      name: "Alice List",
      colorHex: "#4CAF50",
      iconName: "cart",
      createdAt: now,
      updatedAt: now,
    });
    await context.firestore().collection("users").doc(ALICE_UID).collection("items").doc("item1").set({
      userId: ALICE_UID,
      listId: "list1",
      name: "Apple",
      category: "生果",
      quantity: 3,
      isPurchased: false,
      createdAt: now,
      updatedAt: now,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("lists").doc("list1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("items").doc("item1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("lists").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("items").get());
});

// --- User Authorized Operations & Schema Validation ---
test("Authenticated user: can create, read, update, and delete own shopping list", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const listRef = aliceDb.collection("users").doc(ALICE_UID).collection("lists").doc("list1");
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    listRef.set({
      userId: ALICE_UID,
      name: "Supermarket Trip",
      colorHex: "#2E7D32",
      iconName: "cart",
      budget: 500,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(listRef.get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("lists").get());

  await assertSucceeds(
    listRef.update({
      name: "Costco Trip",
      budget: 1500,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(listRef.delete());
});

test("Authenticated user: can create, read, update, and delete own shopping item", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const itemRef = aliceDb.collection("users").doc(ALICE_UID).collection("items").doc("item1");
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    itemRef.set({
      userId: ALICE_UID,
      listId: "list1",
      name: "Fresh Milk",
      category: "飲料",
      quantity: 2,
      unit: "瓶",
      price: 85,
      isPurchased: false,
      notes: "低脂鮮奶",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(itemRef.get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("items").get());

  await assertSucceeds(
    itemRef.update({
      isPurchased: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(itemRef.delete());
});

// --- Malicious / Invalid Payload Rejection ---
test("Malicious write: cannot spoof userId or inject invalid quantity", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const itemRef = aliceDb.collection("users").doc(ALICE_UID).collection("items").doc("item2");
  const now = new Date(Date.now() - 1000);

  await assertFails(
    itemRef.set({
      userId: BOB_UID,
      listId: "list1",
      name: "Milk",
      category: "飲料",
      quantity: 1,
      isPurchased: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    itemRef.set({
      userId: ALICE_UID,
      listId: "list1",
      name: "Milk",
      category: "飲料",
      quantity: 0,
      isPurchased: false,
      createdAt: now,
      updatedAt: now,
    })
  );
});

// --- Storage Items Tests ---
test("StorageItems: unauthenticated and cross-user access denied; owner CRUD succeeds", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("storageItems").get());

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const storageRef = aliceDb.collection("users").doc(ALICE_UID).collection("storageItems").doc("store1");
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    storageRef.set({
      userId: ALICE_UID,
      name: "米",
      category: "乾貨",
      quantity: 2,
      unit: "袋",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("storageItems").get());

  await assertSucceeds(
    storageRef.update({
      quantity: 0,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("storageItems").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("storageItems").doc("store1").delete());

  await assertFails(
    storageRef.update({
      quantity: -1,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  await assertSucceeds(storageRef.delete());
});

// --- Collaborative Shared Lists, Invites, Members & Items Tests ---
test("SharedLists: owner creates list + invite; member joins with invite code; real-time item collab; revocation works", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();

  const created = new Date(Date.now() - 5000);
  const inviteCode = "SHOP8899";
  const listRef = aliceDb.collection("sharedLists").doc("shared_1");

  // 1. Owner creates shared list
  await assertSucceeds(
    listRef.set({
      ownerId: ALICE_UID,
      ownerName: "Alice",
      name: "家庭共用購物單",
      colorHex: "#8B5CF6",
      iconName: "cart",
      budget: 800,
      inviteCode,
      memberUids: [ALICE_UID],
      createdAt: created,
      updatedAt: created,
    })
  );

  // 2. Owner adds self to members subcollection
  await assertSucceeds(
    listRef.collection("members").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice",
      role: "owner",
      joinedAt: created,
    })
  );

  // 3. Owner publishes invite lookup document
  await assertSucceeds(
    aliceDb.collection("listInvites").doc(inviteCode).set({
      listId: "shared_1",
      ownerId: ALICE_UID,
      listName: "家庭共用購物單",
      createdAt: created,
    })
  );

  // Security check: Unfiltered query on sharedLists and listInvites must fail
  await assertFails(bobDb.collection("sharedLists").get());
  await assertFails(bobDb.collection("listInvites").get());

  // Security check: Non-member Bob cannot read shared list or its items before joining
  await assertFails(bobDb.collection("sharedLists").doc("shared_1").get());
  await assertFails(bobDb.collection("sharedLists").doc("shared_1").collection("items").get());

  // Security check: Bob cannot join without the correct inviteCode
  await assertFails(
    bobDb.collection("sharedLists").doc("shared_1").update({
      memberUids: [ALICE_UID, BOB_UID],
      joinCodeAttempt: "WRONGCODE",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // 4. Bob looks up invite by exact code and joins
  await assertSucceeds(bobDb.collection("listInvites").doc(inviteCode).get());
  await assertSucceeds(
    bobDb.collection("sharedLists").doc("shared_1").update({
      memberUids: [ALICE_UID, BOB_UID],
      joinCodeAttempt: inviteCode,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Security check: Bob cannot escalate himself to 'owner' in members subcollection
  await assertFails(
    bobDb.collection("sharedLists").doc("shared_1").collection("members").doc(BOB_UID).set({
      uid: BOB_UID,
      displayName: "Bob",
      role: "owner",
      joinedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob adds himself as 'editor'
  await assertSucceeds(
    bobDb.collection("sharedLists").doc("shared_1").collection("members").doc(BOB_UID).set({
      uid: BOB_UID,
      displayName: "Bob",
      role: "editor",
      joinedAt: new Date(Date.now() - 1000),
    })
  );

  // 5. Bob can query his sharedLists and read/write shared items
  await assertSucceeds(bobDb.collection("sharedLists").where("memberUids", "array-contains", BOB_UID).get());
  const bobItemRef = bobDb.collection("sharedLists").doc("shared_1").collection("items").doc("item_1");
  await assertSucceeds(
    bobItemRef.set({
      userId: BOB_UID,
      listId: "shared_1",
      name: "鮮奶",
      category: "飲料",
      quantity: 2,
      unit: "瓶",
      price: 28,
      isPurchased: false,
      updatedByUid: BOB_UID,
      updatedByName: "Bob",
      createdAt: new Date(Date.now() - 900),
      updatedAt: new Date(Date.now() - 900),
    })
  );

  // Alice sees and toggles Bob's item
  await assertSucceeds(aliceDb.collection("sharedLists").doc("shared_1").collection("items").get());
  await assertSucceeds(
    aliceDb.collection("sharedLists").doc("shared_1").collection("items").doc("item_1").update({
      isPurchased: true,
      updatedByUid: ALICE_UID,
      updatedByName: "Alice",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Shadow update with ghost field must fail
  await assertFails(
    bobItemRef.update({
      isPurchased: false,
      ghostAdmin: true,
      updatedByUid: BOB_UID,
      updatedByName: "Bob",
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Non-member Carol cannot read or write items
  await assertFails(carolDb.collection("sharedLists").doc("shared_1").collection("items").get());

  // 6. Owner removes Bob -> Bob immediately loses access to items
  await assertSucceeds(
    listRef.update({
      memberUids: [ALICE_UID],
      updatedAt: new Date(Date.now() - 300),
    })
  );
  await assertFails(bobDb.collection("sharedLists").doc("shared_1").collection("items").get());
  await assertFails(
    bobItemRef.update({
      isPurchased: false,
      updatedByUid: BOB_UID,
      updatedByName: "Bob",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("SharedLists: non-owner cannot delete list, can leave self; third member can join with same code", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const inviteCode = "JOIN1234";

  await assertSucceeds(
    aliceDb.collection("sharedLists").doc("shared_2").set({
      ownerId: ALICE_UID,
      ownerName: "Alice",
      name: "露營採購",
      colorHex: "#18B26B",
      iconName: "party",
      inviteCode,
      memberUids: [ALICE_UID],
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("listInvites").doc(inviteCode).set({
      listId: "shared_2",
      ownerId: ALICE_UID,
      listName: "露營採購",
      createdAt: created,
    })
  );

  // Bob joins
  await assertSucceeds(
    bobDb.collection("sharedLists").doc("shared_2").update({
      memberUids: [ALICE_UID, BOB_UID],
      joinCodeAttempt: inviteCode,
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Carol also joins with same inviteCode (joinCodeAttempt already equals inviteCode)
  await assertSucceeds(
    carolDb.collection("sharedLists").doc("shared_2").update({
      memberUids: [ALICE_UID, BOB_UID, CAROL_UID],
      joinCodeAttempt: inviteCode,
      updatedAt: new Date(Date.now() - 1500),
    })
  );

  // Bob cannot delete Alice's shared list
  await assertFails(bobDb.collection("sharedLists").doc("shared_2").delete());

  // Bob cannot kick Carol out
  await assertFails(
    bobDb.collection("sharedLists").doc("shared_2").update({
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob can remove himself (leave)
  await assertSucceeds(
    bobDb.collection("sharedLists").doc("shared_2").update({
      memberUids: [ALICE_UID, CAROL_UID],
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
