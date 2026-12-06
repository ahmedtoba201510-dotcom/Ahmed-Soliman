const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_mgr_01";
const BOB_UID = "bob_tech_02";
const CHARLIE_UID = "charlie_outsider_03";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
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

async function seedWorkspaceAndInvite(workspaceId = "ws_qanater_1", code = "QNT482", members = [ALICE_UID]) {
  const created = pastDate(20000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("workspaces").doc(workspaceId).set({
      name: "Qanater Residence",
      location: "Al-Qanater El-Khairia",
      inviteCode: code,
      ownerId: ALICE_UID,
      ownerName: "Alice Manager",
      memberUids: members,
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("inviteCodes").doc(code).set({
      workspaceId,
      workspaceName: "Qanater Residence",
      ownerId: ALICE_UID,
      createdAt: created,
    });
  });
}

test("Unauthenticated users cannot read or write any collection", async () => {
  await seedWorkspaceAndInvite();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  await assertFails(unauthDb.collection("workspaces").where("memberUids", "array-contains", ALICE_UID).get());
  await assertFails(unauthDb.collection("inviteCodes").doc("QNT482").get());
  await assertFails(unauthDb.collection("workOrders").where("memberUids", "array-contains", ALICE_UID).get());
  await assertFails(unauthDb.collection("pmSchedules").where("memberUids", "array-contains", ALICE_UID).get());
  await assertFails(unauthDb.collection("assets").where("memberUids", "array-contains", ALICE_UID).get());
});

test("Workspace + InviteCode atomic batch creation succeeds and enforces anti-scraping on inviteCodes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = pastDate(2000);

  const batch = aliceDb.batch();
  batch.set(aliceDb.collection("workspaces").doc("ws_new_01"), {
    name: "Qanater Towers",
    location: "Block A-D",
    inviteCode: "QNT991",
    ownerId: ALICE_UID,
    ownerName: "Alice",
    memberUids: [ALICE_UID],
    createdAt: now,
    updatedAt: now,
  });
  batch.set(aliceDb.collection("inviteCodes").doc("QNT991"), {
    workspaceId: "ws_new_01",
    workspaceName: "Qanater Towers",
    ownerId: ALICE_UID,
    createdAt: now,
  });
  await assertSucceeds(batch.commit());

  // Signed-in teammate can lookup exact invite code via get(), but NEVER list all invite codes
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertSucceeds(bobDb.collection("inviteCodes").doc("QNT991").get());
  await assertFails(bobDb.collection("inviteCodes").get());

  // Unfiltered workspaces list query fails; memberUids-scoped query succeeds
  await assertFails(aliceDb.collection("workspaces").get());
  await assertSucceeds(
    aliceDb.collection("workspaces").where("memberUids", "array-contains", ALICE_UID).get()
  );
});

test("Teammate can join workspace via valid invite code and outsider cannot hijack workspace", async () => {
  await seedWorkspaceAndInvite("ws_qanater_1", "QNT482", [ALICE_UID]);
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  // Bob cannot read workspace before joining
  await assertFails(bobDb.collection("workspaces").doc("ws_qanater_1").get());

  // Bob joins by appending only his own UID
  await assertSucceeds(
    bobDb.collection("workspaces").doc("ws_qanater_1").update({
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: pastDate(1000),
    })
  );

  // Now Bob can read workspace
  await assertSucceeds(bobDb.collection("workspaces").doc("ws_qanater_1").get());

  // Bob cannot rename workspace (owner-only) or inject ghost field
  await assertFails(
    bobDb.collection("workspaces").doc("ws_qanater_1").update({
      name: "Hijacked Compound",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    charlieDb.collection("workspaces").doc("ws_qanater_1").update({
      memberUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
      isAdmin: true,
      updatedAt: pastDate(500),
    })
  );
});

test("WorkOrder create, workflow progression, terminal closed lock, and query alignment", async () => {
  await seedWorkspaceAndInvite("ws_qanater_1", "QNT482", [ALICE_UID, BOB_UID]);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const created = pastDate(10000);

  // Valid Kotlin create payload (no `id` key, no explicit null optional keys)
  await assertSucceeds(
    aliceDb.collection("workOrders").doc("wo_001").set({
      workspaceId: "ws_qanater_1",
      memberUids: [ALICE_UID, BOB_UID],
      ticketNumber: "WO-1001",
      title: "Walk-in freezer #2 temperature alarm",
      description: "Evaporator frost build-up causing temp rise above -12C",
      category: "refrigeration",
      priority: "emergency",
      status: "open",
      location: "Cold Zone - Freezer #2",
      reporterId: ALICE_UID,
      reporterName: "Alice Manager",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject `@DocumentId` id field in write payload and future timestamp
  await assertFails(
    aliceDb.collection("workOrders").doc("wo_bad_id").set({
      id: "wo_bad_id",
      workspaceId: "ws_qanater_1",
      memberUids: [ALICE_UID, BOB_UID],
      ticketNumber: "WO-1002",
      title: "Bad payload with id",
      category: "hvac",
      priority: "high",
      status: "open",
      location: "Lobby",
      reporterId: ALICE_UID,
      reporterName: "Alice",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    aliceDb.collection("workOrders").doc("wo_future").set({
      workspaceId: "ws_qanater_1",
      memberUids: [ALICE_UID, BOB_UID],
      ticketNumber: "WO-1003",
      title: "Tampered future time",
      category: "hvac",
      priority: "low",
      status: "open",
      location: "Lobby",
      reporterId: ALICE_UID,
      reporterName: "Alice",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Query alignment: scoped array-contains succeeds; unfiltered list fails
  await assertSucceeds(
    bobDb.collection("workOrders").where("memberUids", "array-contains", BOB_UID).get()
  );
  await assertFails(bobDb.collection("workOrders").get());

  // Outsider Charlie cannot read or modify work order
  await assertFails(charlieDb.collection("workOrders").doc("wo_001").get());
  await assertFails(
    charlieDb.collection("workOrders").doc("wo_001").update({
      status: "in_progress",
      updatedAt: pastDate(1000),
    })
  );

  // Skipping stages directly from open -> closed or open -> resolved is rejected
  await assertFails(
    bobDb.collection("workOrders").doc("wo_001").update({
      status: "closed",
      updatedAt: pastDate(4000),
    })
  );
  await assertFails(
    bobDb.collection("workOrders").doc("wo_001").update({
      status: "resolved",
      updatedAt: pastDate(4000),
    })
  );

  // Teammate Bob claims ticket (open -> in_progress), resolves (in_progress -> resolved), then closes (resolved -> closed)
  await assertSucceeds(
    bobDb.collection("workOrders").doc("wo_001").update({
      status: "in_progress",
      assigneeName: "Bob Technician",
      updatedAt: pastDate(3500),
    })
  );
  // Skipping in_progress -> closed is rejected
  await assertFails(
    bobDb.collection("workOrders").doc("wo_001").update({
      status: "closed",
      updatedAt: pastDate(3000),
    })
  );
  await assertSucceeds(
    bobDb.collection("workOrders").doc("wo_001").update({
      status: "resolved",
      resolutionNotes: "Cleaned condenser coils and reset pressure switch",
      updatedAt: pastDate(2500),
    })
  );
  await assertSucceeds(
    bobDb.collection("workOrders").doc("wo_001").update({
      status: "closed",
      updatedAt: pastDate(2000),
    })
  );

  // Terminal state lock: once closed, workflow updates are rejected
  await assertFails(
    aliceDb.collection("workOrders").doc("wo_001").update({
      status: "open",
      updatedAt: pastDate(1000),
    })
  );
});

test("PreventiveSchedule create, checklist completion, and immutable/monotonic guards", async () => {
  await seedWorkspaceAndInvite("ws_qanater_1", "QNT482", [ALICE_UID, BOB_UID]);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("pmSchedules").doc("pm_001").set({
      workspaceId: "ws_qanater_1",
      memberUids: [ALICE_UID, BOB_UID],
      title: "Weekly Standby Generator Test",
      category: "electrical",
      location: "Generator Room G1",
      frequency: "weekly",
      nextDueEpochMs: Date.now() + 86400000,
      checklistItems: ["Check oil level", "Inspect coolant", "Run 15-min load test"],
      checkedIndices: [],
      completionCount: 0,
      createdBy: ALICE_UID,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Bob checks steps and completes inspection cycle
  await assertSucceeds(
    bobDb.collection("pmSchedules").doc("pm_001").update({
      checkedIndices: [0, 1],
      updatedAt: pastDate(3000),
    })
  );
  await assertSucceeds(
    bobDb.collection("pmSchedules").doc("pm_001").update({
      checkedIndices: [],
      nextDueEpochMs: Date.now() + 7 * 86400000,
      lastCompletedAt: pastDate(1000),
      lastCompletedBy: "Bob Technician",
      lastNotes: "Battery voltage 26.4V, normal load test",
      completionCount: 1,
      updatedAt: pastDate(1000),
    })
  );

  // Decrementing completionCount must fail
  await assertFails(
    bobDb.collection("pmSchedules").doc("pm_001").update({
      completionCount: 0,
      updatedAt: pastDate(500),
    })
  );

  // Scoped query succeeds; unfiltered query fails
  await assertSucceeds(
    aliceDb.collection("pmSchedules").where("memberUids", "array-contains", ALICE_UID).get()
  );
  await assertFails(aliceDb.collection("pmSchedules").get());
});

test("Asset inventory create, condition updates, validation bounds, and member isolation", async () => {
  await seedWorkspaceAndInvite("ws_qanater_1", "QNT482", [ALICE_UID, BOB_UID]);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("assets").doc("asset_001").set({
      workspaceId: "ws_qanater_1",
      memberUids: [ALICE_UID, BOB_UID],
      assetCode: "PUMP-B1-02",
      name: "Domestic Water Booster Pump #2",
      category: "plumbing",
      location: "Basement 1 Pump Room",
      manufacturer: "Grundfos",
      modelNumber: "CR-32-4",
      condition: "operational",
      notes: "Serviced every 90 days",
      createdBy: ALICE_UID,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Bob updates condition to needs_service
  await assertSucceeds(
    bobDb.collection("assets").doc("asset_001").update({
      condition: "needs_service",
      notes: "Mechanical seal minor drip",
      updatedAt: pastDate(1000),
    })
  );

  // Invalid condition enum fails
  await assertFails(
    bobDb.collection("assets").doc("asset_001").update({
      condition: "broken_invalid",
      updatedAt: pastDate(500),
    })
  );

  // Outsider cannot read or delete asset; member non-creator non-owner Bob cannot delete Alice's asset
  await assertFails(charlieDb.collection("assets").doc("asset_001").get());
  await assertFails(bobDb.collection("assets").doc("asset_001").delete());
  await assertSucceeds(aliceDb.collection("assets").doc("asset_001").delete());
});

test("Branch WorkOrder with MEP/Civil/Fire multi-select faults and TicketPhotos before/after security", async () => {
  await seedWorkspaceAndInvite("ws_qanater_1", "QNT482", [ALICE_UID, BOB_UID]);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const created = pastDate(10000);

  // Create branch-scoped WorkOrder with mainCategory, selectedFaults, and beforePhotoCount
  await assertSucceeds(
    aliceDb.collection("workOrders").doc("wo_branch_01").set({
      workspaceId: "ws_qanater_1",
      memberUids: [ALICE_UID, BOB_UID],
      ticketNumber: "WO-2044",
      title: "Walk-in Chiller High Temperature (+1 more)",
      category: "refrigeration",
      mainCategory: "mep",
      selectedFaults: ["mep_chiller_high_temp", "mep_evaporator_ice"],
      priority: "emergency",
      status: "open",
      region: "Jeddah",
      branchCode: "Jeddah001",
      branchName: "Rahmanyah",
      location: "Jeddah • Jeddah001 (Rahmanyah)",
      reporterId: ALICE_UID,
      reporterName: "Alice Manager",
      beforePhotoCount: 1,
      afterPhotoCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject invalid mainCategory
  await assertFails(
    aliceDb.collection("workOrders").doc("wo_bad_pillar").set({
      workspaceId: "ws_qanater_1",
      memberUids: [ALICE_UID, BOB_UID],
      ticketNumber: "WO-2045",
      title: "Invalid Pillar",
      category: "hvac",
      mainCategory: "unknown_pillar",
      priority: "low",
      status: "open",
      location: "Jeddah001",
      reporterId: ALICE_UID,
      reporterName: "Alice",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Alice uploads a BEFORE photo, Bob uploads an AFTER photo
  await assertSucceeds(
    aliceDb.collection("ticketPhotos").doc("photo_before_1").set({
      workspaceId: "ws_qanater_1",
      workOrderId: "wo_branch_01",
      memberUids: [ALICE_UID, BOB_UID],
      stage: "before",
      imageBase64: "data_base64_sample_jpeg_payload_before_001",
      uploadedBy: ALICE_UID,
      uploadedByName: "Alice Manager",
      createdAt: pastDate(5000),
    })
  );
  await assertSucceeds(
    bobDb.collection("ticketPhotos").doc("photo_after_1").set({
      workspaceId: "ws_qanater_1",
      workOrderId: "wo_branch_01",
      memberUids: [ALICE_UID, BOB_UID],
      stage: "after",
      imageBase64: "data_base64_sample_jpeg_payload_after_001",
      uploadedBy: BOB_UID,
      uploadedByName: "Bob Technician",
      createdAt: pastDate(3000),
    })
  );

  // Reject invalid stage
  await assertFails(
    bobDb.collection("ticketPhotos").doc("photo_bad_stage").set({
      workspaceId: "ws_qanater_1",
      workOrderId: "wo_branch_01",
      memberUids: [ALICE_UID, BOB_UID],
      stage: "during",
      imageBase64: "data_base64_sample_jpeg_payload_bad",
      uploadedBy: BOB_UID,
      uploadedByName: "Bob",
      createdAt: pastDate(2000),
    })
  );

  // Scoped list query succeeds for member, unfiltered fails, outsider fails
  await assertSucceeds(
    bobDb.collection("ticketPhotos").where("memberUids", "array-contains", BOB_UID).get()
  );
  await assertFails(bobDb.collection("ticketPhotos").get());
  await assertFails(charlieDb.collection("ticketPhotos").doc("photo_before_1").get());

  // Bob cannot delete Alice's photo, but Bob can delete his own and owner Alice can delete any
  await assertFails(bobDb.collection("ticketPhotos").doc("photo_before_1").delete());
  await assertSucceeds(bobDb.collection("ticketPhotos").doc("photo_after_1").delete());
  await assertSucceeds(aliceDb.collection("ticketPhotos").doc("photo_before_1").delete());
});

test("Contractors (FTC, EPTA, Qanater, Al Nahid, Protection Plan, Semat) and Signage category rules", async () => {
  await seedWorkspaceAndInvite("ws_qanater_1", "QNT482", [ALICE_UID, BOB_UID]);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  // Create Signage ticket assigned to Semat
  await assertSucceeds(
    aliceDb.collection("workOrders").doc("wo_signage_01").set({
      workspaceId: "ws_qanater_1",
      memberUids: [ALICE_UID, BOB_UID],
      ticketNumber: "WO-3010",
      title: "Main Storefront Fascia Sign Light Out / Dim",
      category: "general",
      mainCategory: "signage",
      selectedFaults: ["sign_fascia_light_out"],
      priority: "high",
      status: "open",
      region: "Jeddah",
      branchCode: "Jeddah001",
      branchName: "Rahmanyah",
      location: "Jeddah • Jeddah001 (Rahmanyah)",
      reporterId: ALICE_UID,
      reporterName: "Alice Manager",
      contractorName: "Semat",
      contractorScope: "signage_maintenance",
      beforePhotoCount: 1,
      afterPhotoCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject invalid contractorScope enum
  await assertFails(
    aliceDb.collection("workOrders").doc("wo_bad_scope").set({
      workspaceId: "ws_qanater_1",
      memberUids: [ALICE_UID, BOB_UID],
      ticketNumber: "WO-3011",
      title: "Bad Contractor Scope",
      category: "refrigeration",
      mainCategory: "mep",
      priority: "high",
      status: "open",
      location: "Jeddah001",
      reporterId: ALICE_UID,
      reporterName: "Alice",
      contractorName: "FTC",
      contractorScope: "invalid_scope",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reassign contractor & progress through gated stages
  await assertSucceeds(
    bobDb.collection("workOrders").doc("wo_signage_01").update({
      contractorName: "Semat",
      contractorScope: "signage_maintenance",
      assigneeName: "Eng. Sami",
      status: "in_progress",
      updatedAt: pastDate(5000),
    })
  );
  await assertSucceeds(
    bobDb.collection("workOrders").doc("wo_signage_01").update({
      status: "resolved",
      afterPhotoCount: 1,
      resolutionNotes: "Replaced LED power supply and tested signage illumination",
      updatedAt: pastDate(3000),
    })
  );
  // QA can return resolved -> in_progress if rework needed, then back to resolved -> closed
  await assertSucceeds(
    aliceDb.collection("workOrders").doc("wo_signage_01").update({
      status: "in_progress",
      updatedAt: pastDate(2500),
    })
  );
  await assertSucceeds(
    bobDb.collection("workOrders").doc("wo_signage_01").update({
      status: "resolved",
      updatedAt: pastDate(2000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("workOrders").doc("wo_signage_01").update({
      status: "closed",
      updatedAt: pastDate(1000),
    })
  );
});


