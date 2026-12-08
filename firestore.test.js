const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_EMAIL = "rupeshhshinde854@gmail.com";
const OTHER_EMAIL_1 = "rupeshshinde854@gmail.com";
const OTHER_EMAIL_2 = "rupeshshinde2520@gmail.com";
const ADMIN_UID = "admin_uid_001";
const SECONDARY_ADMIN_UID = "admin_uid_002";
const PLAYER_ALICE = "player_alice_123";
const PLAYER_BOB = "player_bob_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function adminContext() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
}

function spoofedUnverifiedAdminContext() {
  return testEnv.authenticatedContext("spoof_uid_999", {
    email: ADMIN_EMAIL,
    email_verified: false,
  });
}

function playerContext(uid) {
  return testEnv.authenticatedContext(uid, {
    email: `${uid}@example.com`,
    email_verified: true,
  });
}

function sampleTournamentPayload(createdBy = ADMIN_UID, pastDate = new Date(Date.now() - 2000)) {
  return {
    title: "MH^LEGACY Solo Clash #1",
    mode: "SOLO",
    mapName: "Bermuda",
    scheduleLabel: "Tonight 8:30 PM IST",
    killPoints: 25,
    firstPrizePoints: 500,
    secondPrizePoints: 300,
    thirdPrizePoints: 150,
    winnerBadge: "Gold Crown",
    maxSlots: 48,
    approvedCount: 0,
    status: "UPCOMING",
    roomPublished: false,
    sortOrder: Math.floor(Date.now() / 1000),
    visibility: "PUBLIC",
    createdBy,
    createdAt: pastDate,
    updatedAt: pastDate,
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

test("Unauthenticated users are denied read and write access across all collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("tournaments").where("visibility", "==", "PUBLIC").get());
  await assertFails(unauth.collection("registrations").where("userId", "==", PLAYER_ALICE).get());
  await assertFails(unauth.collection("leaderboard").where("visibility", "==", "PUBLIC").get());
  await assertFails(unauth.collection("match_history").where("visibility", "==", "PUBLIC").get());
  await assertFails(unauth.collection("room_alerts").where("recipientUids", "array-contains", PLAYER_ALICE).get());
  await assertFails(unauth.collection("tournaments").doc("t_1").set(sampleTournamentPayload()));
});

test("Email spoofing attack with email_verified=false is rejected from admin actions", async () => {
  const spoofDb = spoofedUnverifiedAdminContext().firestore();
  await assertFails(spoofDb.collection("tournaments").doc("t_spoof").set(sampleTournamentPayload("spoof_uid_999")));
});

test("Admin can create/update tournaments; players cannot modify or create tournaments", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = playerContext(PLAYER_ALICE).firestore();

  await assertSucceeds(adminDb.collection("tournaments").doc("t_1").set(sampleTournamentPayload()));
  await assertFails(aliceDb.collection("tournaments").doc("t_2").set(sampleTournamentPayload(PLAYER_ALICE)));
  await assertFails(
    aliceDb.collection("tournaments").doc("t_1").update({
      title: "Hacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Admin partial update succeeds
  await assertSucceeds(
    adminDb.collection("tournaments").doc("t_1").update({
      status: "LIVE",
      roomPublished: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Admin can create a DUO lobby with entryLabel and private Room ID & Password atomically
  const batch = adminDb.batch();
  const duoRef = adminDb.collection("tournaments").doc("t_duo_live");
  batch.set(duoRef, {
    ...sampleTournamentPayload(),
    title: "MH^LEGACY Duo Cup",
    mode: "DUO",
    entryLabel: "FREE ENTRY",
    maxSlots: 24,
    status: "LIVE",
    roomPublished: true,
  });
  batch.set(duoRef.collection("private").doc("credentials"), {
    tournamentId: "t_duo_live",
    roomId: "99224466",
    roomPassword: "DUO99",
    published: true,
    updatedBy: ADMIN_UID,
    updatedAt: new Date(Date.now() - 500),
  });
  await assertSucceeds(batch.commit());

  // Shadow field injection rejected even for admin
  await assertFails(
    adminDb.collection("tournaments").doc("t_1").update({
      ghostField: "bad",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Player aligned query succeeds, unfiltered fails
  await assertSucceeds(aliceDb.collection("tournaments").where("visibility", "==", "PUBLIC").get());
  await assertFails(aliceDb.collection("tournaments").get());

  // Only rupeshhshinde854@gmail.com is bootstrapped admin; all other emails fail admin writes
  const otherDb1 = testEnv.authenticatedContext("other_uid_1", {
    email: OTHER_EMAIL_1,
    email_verified: true,
  }).firestore();
  await assertFails(otherDb1.collection("tournaments").doc("t_other_1").set(sampleTournamentPayload("other_uid_1")));

  const otherDb2 = testEnv.authenticatedContext("other_uid_2", {
    email: OTHER_EMAIL_2,
    email_verified: true,
  }).firestore();
  await assertFails(otherDb2.collection("tournaments").doc("t_other_2").set(sampleTournamentPayload("other_uid_2")));
});

test("Secondary admin via /admins/{uid} works and players cannot self-promote", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("admins").doc(SECONDARY_ADMIN_UID).set({
      uid: SECONDARY_ADMIN_UID,
      role: "ADMIN",
      createdAt: new Date(Date.now() - 5000),
    });
  });

  const secAdminDb = playerContext(SECONDARY_ADMIN_UID).firestore();
  const aliceDb = playerContext(PLAYER_ALICE).firestore();

  // Own admin check allowed
  await assertSucceeds(secAdminDb.collection("admins").doc(SECONDARY_ADMIN_UID).get());
  await assertSucceeds(aliceDb.collection("admins").doc(PLAYER_ALICE).get());
  // Cross-user admin check denied
  await assertFails(aliceDb.collection("admins").doc(SECONDARY_ADMIN_UID).get());
  // Self-promotion denied
  await assertFails(
    aliceDb.collection("admins").doc(PLAYER_ALICE).set({
      uid: PLAYER_ALICE,
      role: "ADMIN",
      createdAt: new Date(Date.now() - 500),
    })
  );
  // Secondary admin can create tournament
  await assertSucceeds(secAdminDb.collection("tournaments").doc("t_sec").set(sampleTournamentPayload(SECONDARY_ADMIN_UID)));
});

test("Player registration privacy, self-approval prevention, and admin approval workflow", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = playerContext(PLAYER_ALICE).firestore();
  const bobDb = playerContext(PLAYER_BOB).firestore();
  const past = new Date(Date.now() - 2000);

  await assertSucceeds(adminDb.collection("tournaments").doc("t_1").set(sampleTournamentPayload()));

  const validReg = {
    tournamentId: "t_1",
    tournamentTitle: "MH^LEGACY Solo Clash #1",
    mode: "SOLO",
    userId: PLAYER_ALICE,
    playerIgn: "ALICE_FF",
    playerUid: "2481904593",
    maskedUid: "2481••••93",
    squadNote: "Ready for Bermuda",
    status: "PENDING",
    createdAt: past,
    updatedAt: past,
  };

  // Player cannot self-approve on creation
  await assertFails(
    aliceDb.collection("registrations").doc(`t_1_${PLAYER_ALICE}`).set({
      ...validReg,
      status: "APPROVED",
    })
  );

  // Player cannot register under someone else's userId
  await assertFails(
    aliceDb.collection("registrations").doc(`t_1_${PLAYER_BOB}`).set({
      ...validReg,
      userId: PLAYER_BOB,
    })
  );

  // Valid registration succeeds
  await assertSucceeds(
    aliceDb.collection("registrations").doc(`t_1_${PLAYER_ALICE}`).set(validReg)
  );

  // Bob cannot read Alice's private registration or list unfiltered registrations
  await assertFails(bobDb.collection("registrations").doc(`t_1_${PLAYER_ALICE}`).get());
  await assertFails(bobDb.collection("registrations").get());

  // Alice can list her own registrations
  await assertSucceeds(aliceDb.collection("registrations").where("userId", "==", PLAYER_ALICE).get());

  // Alice cannot update her own status to APPROVED
  await assertFails(
    aliceDb.collection("registrations").doc(`t_1_${PLAYER_ALICE}`).update({
      status: "APPROVED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Admin can list all registrations and approve Alice
  await assertSucceeds(adminDb.collection("registrations").get());
  await assertSucceeds(
    adminDb.collection("registrations").doc(`t_1_${PLAYER_ALICE}`).update({
      status: "APPROVED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Private Room ID & Password credentials are gated to admins and approved registrants only", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = playerContext(PLAYER_ALICE).firestore();
  const bobDb = playerContext(PLAYER_BOB).firestore();
  const past = new Date(Date.now() - 2000);

  await assertSucceeds(adminDb.collection("tournaments").doc("t_1").set(sampleTournamentPayload()));
  await assertSucceeds(
    aliceDb.collection("registrations").doc(`t_1_${PLAYER_ALICE}`).set({
      tournamentId: "t_1",
      tournamentTitle: "MH^LEGACY Solo Clash #1",
      mode: "SOLO",
      userId: PLAYER_ALICE,
      playerIgn: "ALICE_FF",
      playerUid: "2481904593",
      maskedUid: "2481••••93",
      status: "PENDING",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Admin writes room credentials
  await assertSucceeds(
    adminDb.collection("tournaments").doc("t_1").collection("private").doc("credentials").set({
      tournamentId: "t_1",
      roomId: "84920173",
      roomPassword: "MH77",
      published: true,
      updatedBy: ADMIN_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Pending Alice and unregistered Bob cannot read room credentials
  await assertFails(aliceDb.collection("tournaments").doc("t_1").collection("private").doc("credentials").get());
  await assertFails(bobDb.collection("tournaments").doc("t_1").collection("private").doc("credentials").get());

  // Admin approves Alice -> now Alice can read room credentials, Bob still denied
  await assertSucceeds(
    adminDb.collection("registrations").doc(`t_1_${PLAYER_ALICE}`).update({
      status: "APPROVED",
      updatedAt: new Date(Date.now() - 300),
    })
  );
  await assertSucceeds(aliceDb.collection("tournaments").doc("t_1").collection("private").doc("credentials").get());
  await assertFails(bobDb.collection("tournaments").doc("t_1").collection("private").doc("credentials").get());
});

test("Real-time room_alerts are scoped to targeted recipientUids and admin-only writable", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = playerContext(PLAYER_ALICE).firestore();
  const bobDb = playerContext(PLAYER_BOB).firestore();
  const past = new Date(Date.now() - 2000);

  await assertSucceeds(adminDb.collection("tournaments").doc("t_1").set(sampleTournamentPayload()));

  const alertPayload = {
    tournamentId: "t_1",
    tournamentTitle: "MH^LEGACY Solo Clash #1",
    mode: "SOLO",
    title: "Room ID & Password Live",
    message: "Join 10 minutes early",
    roomId: "84920173",
    roomPassword: "MH77",
    audience: "APPROVED_ONLY",
    recipientUids: [PLAYER_ALICE],
    recipientCount: 1,
    recipientSummary: "ALICE_FF (2481••••93)",
    createdBy: ADMIN_UID,
    createdAt: past,
  };

  // Player cannot send room alerts
  await assertFails(aliceDb.collection("room_alerts").doc("alert_1").set({ ...alertPayload, createdBy: PLAYER_ALICE }));

  // Admin creates alert for Alice
  await assertSucceeds(adminDb.collection("room_alerts").doc("alert_1").set(alertPayload));

  // Alice can query her alerts; Bob gets empty/denied for alert_1
  await assertSucceeds(aliceDb.collection("room_alerts").where("recipientUids", "array-contains", PLAYER_ALICE).get());
  await assertFails(bobDb.collection("room_alerts").doc("alert_1").get());
  await assertFails(bobDb.collection("room_alerts").get());

  // Alice can mark alert read in her own /users/{uid}/read_alerts subcollection
  await assertSucceeds(
    aliceDb.collection("users").doc(PLAYER_ALICE).collection("read_alerts").doc("alert_1").set({
      alertId: "alert_1",
      readAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(PLAYER_ALICE).collection("read_alerts").doc("alert_1").set({
      alertId: "alert_1",
      readAt: new Date(Date.now() - 500),
    })
  );
});

test("Leaderboard & match history allow admin writes and visibility-scoped player reads", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = playerContext(PLAYER_ALICE).firestore();
  const past = new Date(Date.now() - 2000);

  const lbEntry = {
    playerIgn: "ALICE_FF",
    maskedUid: "2481••••93",
    preferredMode: "SOLO",
    badge: "Gold Crown",
    matchesPlayed: 1,
    wins: 1,
    verifiedKills: 7,
    prizePoints: 500,
    totalPoints: 675,
    visibility: "PUBLIC",
    createdAt: past,
    updatedAt: past,
  };

  const matchHistory = {
    tournamentId: "t_1",
    tournamentTitle: "MH^LEGACY Solo Clash #1",
    mode: "SOLO",
    mapName: "Bermuda",
    dateLabel: "Dec 7, 2026",
    winnerIgn: "ALICE_FF",
    winnerMaskedUid: "2481••••93",
    winnerPoints: 500,
    winnerBadge: "Gold Crown",
    topFraggerIgn: "ALICE_FF",
    topFraggerKills: 7,
    runnerUpIgn: "REAPER_IND",
    thirdPlaceIgn: "VIPER_MH",
    totalPointsAwarded: 1125,
    visibility: "PUBLIC",
    createdAt: past,
  };

  await assertFails(aliceDb.collection("leaderboard").doc("lb_1").set(lbEntry));
  await assertFails(aliceDb.collection("match_history").doc("mh_1").set(matchHistory));

  await assertSucceeds(adminDb.collection("leaderboard").doc("lb_1").set(lbEntry));
  await assertSucceeds(adminDb.collection("match_history").doc("mh_1").set(matchHistory));

  await assertSucceeds(aliceDb.collection("leaderboard").where("visibility", "==", "PUBLIC").get());
  await assertSucceeds(aliceDb.collection("match_history").where("visibility", "==", "PUBLIC").get());
  await assertFails(aliceDb.collection("leaderboard").get());
  await assertFails(aliceDb.collection("match_history").get());
});
