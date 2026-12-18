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

test("Unauthenticated users are denied on all Folio collections", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 1000);
  await assertFails(db.collection(`users/${ALICE_UID}/pages`).get());
  await assertFails(db.collection(`users/${ALICE_UID}/databases`).get());
  await assertFails(
    db.doc(`users/${ALICE_UID}/pages/page_1`).set({
      userId: ALICE_UID,
      title: "Nope",
      icon: "📄",
      coverKey: "",
      parentPageId: "",
      fontStyle: "SANS",
      fullWidth: false,
      smallText: false,
      favorite: false,
      trashed: false,
      tags: [],
      snippet: "",
      position: 0,
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Owner can create, update, query, and delete workspace meta, pages, and blocks", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);

  // Meta
  await assertSucceeds(
    db.doc(`users/${ALICE_UID}/meta/workspace`).set({
      userId: ALICE_UID,
      seeded: true,
      themeMode: "SYSTEM",
      workspaceName: "Alice's Folio",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    db.doc(`users/${ALICE_UID}/meta/workspace`).update({
      themeMode: "DARK",
      updatedAt: updated,
    })
  );

  // Page (matches Kotlin FolioPage write map: no 'id', optional coverUri omitted)
  await assertSucceeds(
    db.doc(`users/${ALICE_UID}/pages/page_1`).set({
      userId: ALICE_UID,
      title: "Architecture Notes",
      icon: "📐",
      coverKey: "architecture",
      parentPageId: "",
      fontStyle: "SERIF",
      fullWidth: false,
      smallText: false,
      favorite: true,
      trashed: false,
      tags: ["design", "specs"],
      snippet: "System overview and design invariants.",
      position: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Query alignment
  await assertSucceeds(db.collection(`users/${ALICE_UID}/pages`).get());

  // Partial update preserving createdAt & userId
  await assertSucceeds(
    db.doc(`users/${ALICE_UID}/pages/page_1`).update({
      title: "Updated Architecture Notes",
      favorite: false,
      updatedAt: updated,
    })
  );

  // Block creation & partial update
  await assertSucceeds(
    db.doc(`users/${ALICE_UID}/pages/page_1/blocks/blk_1`).set({
      userId: ALICE_UID,
      pageId: "page_1",
      blockType: "TODO",
      content: "Verify rules in emulator",
      secondaryContent: "",
      checked: false,
      expanded: false,
      colorTag: "",
      linkedPageId: "",
      position: 0,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    db.doc(`users/${ALICE_UID}/pages/page_1/blocks/blk_1`).update({
      checked: true,
      updatedAt: updated,
    })
  );
  await assertSucceeds(
    db.collection(`users/${ALICE_UID}/pages/page_1/blocks`).orderBy("position").get()
  );

  await assertSucceeds(db.doc(`users/${ALICE_UID}/pages/page_1/blocks/blk_1`).delete());
  await assertSucceeds(db.doc(`users/${ALICE_UID}/pages/page_1`).delete());
});

test("Owner can manage databases and records across views", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    db.doc(`users/${ALICE_UID}/databases/db_tasks`).set({
      userId: ALICE_UID,
      title: "Project Roadmap",
      icon: "🗂️",
      description: "Track engineering milestones.",
      defaultView: "BOARD",
      favorite: true,
      trashed: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    db.doc(`users/${ALICE_UID}/databases/db_tasks/records/rec_1`).set({
      userId: ALICE_UID,
      databaseId: "db_tasks",
      title: "Ship block editor",
      notes: "Support slash commands and markdown export.",
      status: "IN_PROGRESS",
      priority: "HIGH",
      dueDate: "2026-12-30",
      tags: ["android", "v1"],
      position: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    db.doc(`users/${ALICE_UID}/databases/db_tasks/records/rec_1`).update({
      status: "DONE",
      updatedAt: updated,
    })
  );

  await assertSucceeds(db.collection(`users/${ALICE_UID}/databases`).get());
  await assertSucceeds(
    db.collection(`users/${ALICE_UID}/databases/db_tasks/records`).orderBy("position").get()
  );
});

test("Cross-user isolation and schema hardening block malicious writes", async () => {
  const created = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().doc(`users/${BOB_UID}/pages/bob_page`).set({
      userId: BOB_UID,
      title: "Bob Private Note",
      icon: "🔒",
      coverKey: "",
      parentPageId: "",
      fontStyle: "SANS",
      fullWidth: false,
      smallText: false,
      favorite: false,
      trashed: false,
      tags: [],
      snippet: "Secret",
      position: 0,
      createdAt: created,
      updatedAt: created,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.doc(`users/${BOB_UID}/pages/bob_page`).get());
  await assertFails(aliceDb.collection(`users/${BOB_UID}/pages`).get());
  await assertFails(
    aliceDb.doc(`users/${BOB_UID}/pages/bob_page`).update({
      title: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field / @DocumentId 'id' field
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/pages/page_bad_id`).set({
      id: "page_bad_id",
      userId: ALICE_UID,
      title: "Bad",
      icon: "📄",
      coverKey: "",
      parentPageId: "",
      fontStyle: "SANS",
      fullWidth: false,
      smallText: false,
      favorite: false,
      trashed: false,
      tags: [],
      snippet: "",
      position: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/pages/page_future`).set({
      userId: ALICE_UID,
      title: "Future",
      icon: "📄",
      coverKey: "",
      parentPageId: "",
      fontStyle: "SANS",
      fullWidth: false,
      smallText: false,
      favorite: false,
      trashed: false,
      tags: [],
      snippet: "",
      position: 0,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject invalid enum
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/databases/db_bad`).set({
      userId: ALICE_UID,
      title: "Bad DB",
      icon: "📁",
      description: "",
      defaultView: "UNKNOWN_VIEW",
      favorite: false,
      trashed: false,
      createdAt: created,
      updatedAt: created,
    })
  );
});
