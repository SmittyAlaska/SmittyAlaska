const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_001";
const BOB_UID = "bob_uid_002";
const CAROL_UID = "carol_uid_003";
const SEASON_ID = "season_2026_s1";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfile(uid, name = "Alice") {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    displayName: name,
    soloRating: 1200,
    soloWins: 0,
    soloLosses: 0,
    teamRating: 1200,
    teamWins: 0,
    teamLosses: 0,
    seasonSoloPoints: 0,
    seasonTeamPoints: 0,
    currentSeasonId: SEASON_ID,
    createdAt: now,
    updatedAt: now,
  };
}

function validRoom(hostId, status = "WAITING") {
  const now = new Date(Date.now() - 2000);
  return {
    roomCode: "CRIB42",
    hostId,
    mode: "FOUR_PLAYER_TEAMS",
    playStyle: "RANDOM",
    status,
    seasonId: SEASON_ID,
    seatCount: 4,
    memberUids: [hostId],
    seatLabels: ["Alice", "Open Seat", "Bot North", "Bot East"],
    seatKinds: ["HUMAN", "HUMAN", "BOT", "BOT"],
    scores: [0, 0, 0, 0],
    turnIndex: 0,
    dealerIndex: 0,
    phase: "DISCARD",
    deckOrder: [0, 1, 2, 3],
    hands: { "0": [4, 5, 6, 7, 8], "1": [9, 10, 11, 12, 13] },
    crib: [],
    starter: -1,
    playPile: [],
    playTotal: 0,
    passedSeats: [],
    winnerIndex: -1,
    lastAction: "Waiting for players",
    createdAt: now,
    updatedAt: now,
  };
}

function validTournament(hostId, format = "TEAM_VS_TEAM") {
  const now = new Date(Date.now() - 2000);
  return {
    title: "Winter Parlor Cup",
    format,
    mode: format === "TEAM_VS_TEAM" ? "FOUR_PLAYER_TEAMS" : "TWO_PLAYER",
    status: "OPEN",
    seasonId: SEASON_ID,
    hostId,
    maxEntries: 4,
    entryIds: ["team_alpha"],
    entryNames: ["Brass Kings"],
    participantUids: [hostId],
    roundOneResults: [],
    roundTwoResults: [],
    createdAt: now,
    updatedAt: now,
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

test("Unauthenticated users are denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("public_players").where("seasonId", "==", SEASON_ID).get());
  await assertFails(unauthDb.collection("teams").where("seasonId", "==", SEASON_ID).get());
  await assertFails(unauthDb.collection("game_rooms").where("status", "==", "WAITING").get());
  await assertFails(unauthDb.collection("tournaments").where("seasonId", "==", SEASON_ID).get());
});

test("User profile enforces owner-only access, immutable fields, and timestamp bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID)));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hack", updatedAt: new Date(Date.now() - 1000) }));

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      soloRating: 1228,
      soloWins: 1,
      seasonSoloPoints: 40,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      soloRating: 1250,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject extra @DocumentId field on create
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      ...validProfile(BOB_UID, "Bob"),
      id: BOB_UID,
    })
  );
});

test("Match history subcollection allows owner create/list and rejects updates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const record = {
    mode: "THREE_PLAYER",
    playStyle: "LADDER",
    seasonId: SEASON_ID,
    won: true,
    playerScore: 121,
    bestOpponentScore: 108,
    ratingDelta: 24,
    seasonPointsEarned: 40,
    summary: "Won 3-player PvPvP ladder match",
    createdAt: new Date(Date.now() - 1000),
  };

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("match_history").doc("m_1").set(record)
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("match_history").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("match_history").get()
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("match_history").doc("m_1").update({ playerScore: 200 })
  );
});

test("Public leaderboard query requires season filter and restricts writes to owner", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const entry = {
    userId: ALICE_UID,
    displayName: "Alice",
    soloRating: 1240,
    seasonSoloPoints: 80,
    seasonId: SEASON_ID,
    wins: 2,
    losses: 0,
    updatedAt: new Date(Date.now() - 1000),
  };

  await assertSucceeds(aliceDb.collection("public_players").doc(ALICE_UID).set(entry));
  await assertFails(bobDb.collection("public_players").doc(ALICE_UID).update({ soloRating: 999, updatedAt: new Date(Date.now() - 500) }));
  await assertSucceeds(bobDb.collection("public_players").where("seasonId", "==", SEASON_ID).get());
  await assertFails(bobDb.collection("public_players").get());
});

test("Teams support creation, teammate join, and owner deletion", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("teams").doc("team_1").set({
      name: "Emerald Pegs",
      tag: "EMP",
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      memberNames: ["Alice"],
      teamRating: 1200,
      seasonId: SEASON_ID,
      seasonPoints: 0,
      wins: 0,
      losses: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Non-member cannot tamper with team rating
  await assertFails(
    bobDb.collection("teams").doc("team_1").update({ teamRating: 2500, updatedAt: new Date(Date.now() - 500) })
  );

  // Bob joins as second teammate
  await assertSucceeds(
    bobDb.collection("teams").doc("team_1").update({
      memberUids: [ALICE_UID, BOB_UID],
      memberNames: ["Alice", "Bob"],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Third player cannot squeeze into a 2-player team
  await assertFails(
    carolDb.collection("teams").doc("team_1").update({
      memberUids: [ALICE_UID, BOB_UID, CAROL_UID],
      memberNames: ["Alice", "Bob", "Carol"],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(bobDb.collection("teams").where("seasonId", "==", SEASON_ID).get());
  await assertFails(bobDb.collection("teams").doc("team_1").delete());
  await assertSucceeds(aliceDb.collection("teams").doc("team_1").delete());
});

test("Game rooms allow lobby listing, seat join, state play, and lock when finished", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();

  await assertSucceeds(aliceDb.collection("game_rooms").doc("room_1").set(validRoom(ALICE_UID, "WAITING")));
  await assertSucceeds(bobDb.collection("game_rooms").where("status", "==", "WAITING").get());
  await assertFails(bobDb.collection("game_rooms").get());

  // Bob joins
  await assertSucceeds(
    bobDb.collection("game_rooms").doc("room_1").update({
      memberUids: [ALICE_UID, BOB_UID],
      seatLabels: ["Alice", "Bob", "Bot North", "Bot East"],
      seatKinds: ["HUMAN", "HUMAN", "BOT", "BOT"],
      status: "PLAYING",
      lastAction: "Bob joined the table",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Carol (not a member) cannot modify live match state
  await assertFails(
    carolDb.collection("game_rooms").doc("room_1").update({
      scores: [99, 0, 0, 0],
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Bob submits a valid move and finishes the game
  await assertSucceeds(
    bobDb.collection("game_rooms").doc("room_1").update({
      status: "FINISHED",
      winnerIndex: 0,
      scores: [121, 98, 121, 98],
      lastAction: "Team Brass wins 121-98",
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Terminal state lock blocks further updates
  await assertFails(
    aliceDb.collection("game_rooms").doc("room_1").update({
      scores: [121, 121, 121, 121],
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Team vs team tournaments support join and bracket advancement", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("tournaments").doc("tour_1").set(validTournament(ALICE_UID, "TEAM_VS_TEAM"))
  );

  await assertSucceeds(
    bobDb.collection("tournaments").doc("tour_1").update({
      entryIds: ["team_alpha", "team_beta"],
      entryNames: ["Brass Kings", "Crimson Jacks"],
      participantUids: [ALICE_UID, BOB_UID],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(
    aliceDb.collection("tournaments").doc("tour_1").update({
      status: "COMPLETED",
      roundOneResults: [1, 2],
      roundTwoResults: [1],
      finalWinnerId: "team_alpha",
      finalWinnerName: "Brass Kings",
      updatedAt: new Date(Date.now() - 300),
    })
  );

  await assertFails(
    bobDb.collection("tournaments").doc("tour_1").update({
      finalWinnerName: "Crimson Jacks",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});
