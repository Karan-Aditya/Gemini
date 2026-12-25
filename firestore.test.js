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
const CHARLIE_UID = "charlie_789";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function nowPast() {
  return new Date(Date.now() - 1000);
}

function validPrivateUserPayload(uid) {
  const t = nowPast();
  return {
    userId: uid,
    email: `${uid}@example.com`,
    birthYear: 1998,
    adultVerified: true,
    dailyPoints: 0,
    dailyInteractionDate: "2026-12-18",
    dailyInteractedIds: [],
    discoveryPaused: false,
    incognitoMode: false,
    hideName: false,
    autoBestPhoto: true,
    showExactCity: true,
    showLifestyleDetails: true,
    travelCity: "",
    latitude: 12.9716,
    longitude: 77.5946,
    preferredAgeMin: 22,
    preferredAgeMax: 34,
    preferredDistanceKm: 50,
    preferredGenders: ["Man", "Woman"],
    createdAt: t,
    updatedAt: t,
  };
}

function validProfilePayload(uid, name = "Meera") {
  const t = nowPast();
  return {
    userId: uid,
    displayName: name,
    age: 26,
    gender: "Woman",
    city: "Bengaluru, IN",
    latitude: 12.9716,
    longitude: 77.5946,
    bio: "Coffee, books, and weekend treks.",
    photoKey: "avatar_meera",
    photos: ["avatar_meera", "avatar_kavya"],
    intention: "Long-term relationship",
    interests: ["Travelling", "Coffee", "Hiking"],
    causes: ["Sustainability"],
    valuedQualities: ["Kindness", "Honesty"],
    prompts: ["Together, we could...::Explore filter coffee spots"],
    lifestyle: "Balanced & Mindful",
    personality: "Warm & Empathetic",
    communication: "Thoughtful daily check-ins",
    work: "Product Researcher",
    education: "NID Bengaluru",
    hometown: "Pune, IN",
    heightCm: 164,
    exercise: "Active",
    starSign: "Libra",
    educationLevel: "Postgraduate",
    drinking: "Socially",
    smoking: "No, I don't smoke",
    kids: "Not sure",
    haveKids: "Don't have kids",
    religion: "Spiritual",
    politics: "Moderate",
    pronouns: "she/her",
    languages: ["English", "Hindi", "Marathi"],
    discoveryStatus: "active",
    incognitoMode: false,
    hideName: false,
    bestPhotoEnabled: true,
    exposureCount: 0,
    showCity: true,
    showLifestyle: true,
    createdAt: t,
    updatedAt: t,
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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("profiles").where("discoveryStatus", "==", "active").get());
  await assertFails(unauthDb.collection("likes").doc("a_b").get());
  await assertFails(unauthDb.collection("matches").doc("a_b").get());
});

test("Private user PII isolation, 18+ age, and 10-200km radius bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const underage = validPrivateUserPayload(ALICE_UID);
  underage.birthYear = 2012;
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).set(underage));

  const badRadiusLow = validPrivateUserPayload(ALICE_UID);
  badRadiusLow.preferredDistanceKm = 5;
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).set(badRadiusLow));

  const badRadiusHigh = validPrivateUserPayload(ALICE_UID);
  badRadiusHigh.preferredDistanceKm = 250;
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).set(badRadiusHigh));

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validPrivateUserPayload(ALICE_UID)));

  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredDistanceKm: 150,
      incognitoMode: true,
      hideName: true,
      updatedAt: nowPast(),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredDistanceKm: 300,
      updatedAt: nowPast(),
    })
  );
});

test("Discovery profiles enforce 2-6 photos, filtered active query, and +1 exposureCount", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Reject profile with < 2 photos
  const onePhoto = validProfilePayload(ALICE_UID, "Meera");
  onePhoto.photos = ["avatar_meera"];
  await assertFails(aliceDb.collection("profiles").doc(ALICE_UID).set(onePhoto));

  // Reject profile with > 6 photos
  const sevenPhotos = validProfilePayload(ALICE_UID, "Meera");
  sevenPhotos.photos = ["a", "b", "c", "d", "e", "f", "g"];
  await assertFails(aliceDb.collection("profiles").doc(ALICE_UID).set(sevenPhotos));

  // Valid 2-6 photos succeeds
  await assertSucceeds(aliceDb.collection("profiles").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, "Meera")));

  await assertFails(bobDb.collection("profiles").get());
  await assertSucceeds(bobDb.collection("profiles").where("discoveryStatus", "==", "active").get());

  await assertSucceeds(
    bobDb.collection("profiles").doc(ALICE_UID).update({
      exposureCount: 1,
      updatedAt: nowPast(),
    })
  );
  await assertFails(
    bobDb.collection("profiles").doc(ALICE_UID).update({
      exposureCount: 6,
      updatedAt: nowPast(),
    })
  );
});

test("Incoming likes, mutual matches, and chat messages", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const t = nowPast();
  const likeId = `${ALICE_UID}_${BOB_UID}`;

  await assertSucceeds(
    aliceDb.collection("likes").doc(likeId).set({
      senderId: ALICE_UID,
      receiverId: BOB_UID,
      participantUids: [ALICE_UID, BOB_UID],
      senderName: "Meera",
      senderAge: 26,
      senderCity: "Bengaluru, IN",
      senderBio: "Coffee lover",
      senderPhotoKey: "avatar_meera",
      senderIntention: "Long-term relationship",
      senderInterests: ["Coffee", "Hiking"],
      compatibilityScore: 88,
      compatibilityReasons: ["Shared intentions", "Both enjoy coffee"],
      status: "pending",
      expiresAtEpochMs: Date.now() + 48 * 3600 * 1000,
      createdAt: t,
      updatedAt: t,
    })
  );

  await assertSucceeds(bobDb.collection("likes").where("participantUids", "array-contains", BOB_UID).get());
  await assertSucceeds(bobDb.collection("likes").doc(likeId).update({ status: "accepted", updatedAt: nowPast() }));

  const matchId = `${ALICE_UID}_${BOB_UID}`;
  await assertSucceeds(
    bobDb.collection("matches").doc(matchId).set({
      userOneId: ALICE_UID,
      userOneName: "Meera",
      userOnePhotoKey: "avatar_meera",
      userTwoId: BOB_UID,
      userTwoName: "Arjun",
      userTwoPhotoKey: "avatar_arjun",
      participantUids: [ALICE_UID, BOB_UID],
      compatibilityScore: 88,
      compatibilitySummary: "Shared intentions & coffee",
      status: "active",
      lastMessageText: "",
      lastMessageSenderId: "",
      createdAt: t,
      updatedAt: t,
    })
  );

  await assertSucceeds(
    bobDb.collection("matches").doc(matchId).collection("messages").doc("msg_1").set({
      matchId,
      senderId: BOB_UID,
      participantUids: [ALICE_UID, BOB_UID],
      text: "Hi Meera!",
      createdAt: nowPast(),
    })
  );
  await assertFails(charlieDb.collection("matches").doc(matchId).collection("messages").doc("msg_1").get());
});
