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

function validFolderPayload(uid, overrides = {}) {
  const past = new Date(Date.now() - 5000);
  return {
    userId: uid,
    name: "Faturalar",
    colorHex: "#0F766E",
    clientCreatedAt: 1700000000000,
    createdAt: past,
    updatedAt: past,
    ...overrides,
  };
}

function validDocPayload(uid, overrides = {}) {
  const past = new Date(Date.now() - 5000);
  return {
    userId: uid,
    title: "Elektrik Faturasi",
    categoryKey: "INVOICE",
    watermarkText: "",
    extractedText: "Tutar: 450 TL",
    tags: ["fatura", "enerji"],
    receiptMerchant: "Enerjisa",
    receiptDate: "2026-12-01",
    receiptVat: "45.00",
    receiptTotal: "450.00",
    receiptCurrency: "TL",
    reminderNote: "",
    favorite: true,
    pinned: false,
    locked: false,
    pageCount: 1,
    clientCreatedAt: 1700000000000,
    clientUpdatedAt: 1700000005000,
    createdAt: past,
    updatedAt: past,
    ...overrides,
  };
}

function validPagePayload(uid, docSyncId, overrides = {}) {
  const past = new Date(Date.now() - 5000);
  return {
    userId: uid,
    docSyncId,
    pageIndex: 0,
    filterName: "AUTO",
    brightness: 0.0,
    contrast: 1.0,
    rotationDegrees: 0,
    quadTopLeftX: 0.02,
    quadTopLeftY: 0.02,
    quadTopRightX: 0.98,
    quadTopRightY: 0.02,
    quadBottomRightX: 0.98,
    quadBottomRightY: 0.98,
    quadBottomLeftX: 0.02,
    quadBottomLeftY: 0.98,
    aiDetected: true,
    imageBase64: "ZmFrZV9qcGVnX2J5dGVz",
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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated context: denies reads and writes across all sync collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/cloud_folders`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/cloud_documents`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/cloud_pages`).get());
  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/cloud_folders`).doc("folder_1").set(validFolderPayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/cloud_documents`).doc("doc_1").set(validDocPayload(ALICE_UID))
  );
});

test("Owner: full Kotlin-mirrored create, list, update, and delete flow succeeds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Empty subcollection list queries must succeed cleanly
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/cloud_folders`).get());
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/cloud_documents`).get());
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/cloud_pages`).where("docSyncId", "==", "doc_1").get());

  // 1. Create folder
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/cloud_folders`).doc("folder_1").set(validFolderPayload(ALICE_UID))
  );

  // 2. Create document referencing folder_1 (no `id` field)
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/cloud_documents`).doc("doc_1").set(
      validDocPayload(ALICE_UID, { folderSyncId: "folder_1" })
    )
  );

  // 3. Create page referencing doc_1
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/cloud_pages`).doc("page_1").set(
      validPagePayload(ALICE_UID, "doc_1")
    )
  );

  // 4. Partial update on document preserving createdAt & clientCreatedAt
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/cloud_documents`).doc("doc_1").update({
      title: "Guncellenmis Fatura",
      pinned: true,
      favorite: false,
      clientUpdatedAt: 1700000015000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // 5. Partial update on page preserving docSyncId & createdAt
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/cloud_pages`).doc("page_1").update({
      filterName: "BW",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // 6. Owner deletes page & doc
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/cloud_pages`).doc("page_1").delete());
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/cloud_documents`).doc("doc_1").delete());
});

test("Cross-user isolation: Bob cannot read, list, create, update, or delete Alice's backup", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const adminDb = context.firestore();
    await adminDb.collection(`users/${ALICE_UID}/cloud_folders`).doc("folder_1").set(validFolderPayload(ALICE_UID));
    await adminDb.collection(`users/${ALICE_UID}/cloud_documents`).doc("doc_1").set(validDocPayload(ALICE_UID));
    await adminDb.collection(`users/${ALICE_UID}/cloud_pages`).doc("page_1").set(validPagePayload(ALICE_UID, "doc_1"));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection(`users/${ALICE_UID}/cloud_folders`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/cloud_documents`).doc("doc_1").get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/cloud_documents`).doc("doc_1").update({ title: "Hacked" }));
  await assertFails(bobDb.collection(`users/${ALICE_UID}/cloud_pages`).doc("page_1").delete());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/cloud_documents`).doc("doc_2").set(validDocPayload(BOB_UID)));
});

test("Schema & integrity guards: rejects ghost fields, id field, future timestamps, orphan refs, and immutable edits", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Reject `@DocumentId` `id` leaked into payload
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/cloud_documents`).doc("doc_bad_id").set(
      validDocPayload(ALICE_UID, { id: "doc_bad_id" })
    )
  );

  // Reject ghost field (shadow attack)
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/cloud_documents`).doc("doc_ghost").set(
      validDocPayload(ALICE_UID, { isAdmin: true })
    )
  );

  // Reject future client timestamp tampering
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/cloud_documents`).doc("doc_future").set(
      validDocPayload(ALICE_UID, { createdAt: new Date(Date.now() + 60000) })
    )
  );

  // Reject orphaned folder reference on document create
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/cloud_documents`).doc("doc_orphan_folder").set(
      validDocPayload(ALICE_UID, { folderSyncId: "non_existent_folder" })
    )
  );

  // Reject orphaned page create when parent docSyncId does not exist
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/cloud_pages`).doc("page_orphan").set(
      validPagePayload(ALICE_UID, "missing_doc")
    )
  );

  // Reject immutable field modification (`createdAt`, `clientCreatedAt`) on update
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/cloud_documents`).doc("doc_imm").set(validDocPayload(ALICE_UID))
  );
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/cloud_documents`).doc("doc_imm").update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/cloud_documents`).doc("doc_imm").update({
      clientCreatedAt: 123456,
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Reject oversized imageBase64 (> 700,000 chars)
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/cloud_pages`).doc("page_huge").set(
      validPagePayload(ALICE_UID, "doc_imm", { imageBase64: "A".repeat(700001) })
    )
  );

  // Reject invalid path ID characters
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/cloud_folders`).doc("bad folder!").set(validFolderPayload(ALICE_UID))
  );
});
