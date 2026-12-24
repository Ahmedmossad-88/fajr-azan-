const { readFileSync } = require("node:fs");
const { before, after, beforeEach, test } = require("node:test");
const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds
} = require("@firebase/rules-unit-testing");

const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const RULES = readFileSync("./firestore.rules", "utf8");
const EMULATOR_HOST = process.env.FIRESTORE_EMULATOR_HOST?.split(":")[0] ?? "127.0.0.1";
const EMULATOR_PORT = Number(process.env.FIRESTORE_EMULATOR_HOST?.split(":")[1] ?? "8085");

let testEnv;

before(async () => {
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules: RULES,
      host: EMULATOR_HOST,
      port: EMULATOR_PORT
    }
  });
});

beforeEach(async () => {
  await testEnv.clearFirestore();
});

after(async () => {
  await testEnv.cleanup();
});

function validAlarm(overrides = {}) {
  const now = new Date(Date.now() - 1000);
  return {
    label: "Fajr Wake-Up",
    mode: "FAJR",
    hour: 5,
    minute: 0,
    offsetMinutes: -10,
    enabled: true,
    repeatDays: [1, 2, 3, 4, 5, 6, 7],
    soundSource: "BUILTIN",
    soundId: "builtin_dawn_chime",
    soundTitle: "Dawn Chime",
    soundUri: "",
    volumeRamp: true,
    volumeLock: true,
    snoozeLimit: 1,
    snoozeMinutes: 5,
    emergencyShutdownMinutes: 5,
    barcodeValue: "QR-FAJR-123",
    missions: ["MATH:EASY:3", "BARCODE:EASY:1"],
    createdAt: now,
    updatedAt: now,
    ...overrides
  };
}

function validProfile(uid, overrides = {}) {
  const now = new Date(Date.now() - 1000);
  return {
    userId: uid,
    displayName: "Tariq",
    themeMode: "SYSTEM",
    languageCode: "AR",
    calcMethod: "EGYPT",
    latitude: 30.0444,
    longitude: 31.2357,
    cityName: "Cairo, Egypt",
    currentStreak: 3,
    bestStreak: 7,
    createdAt: now,
    updatedAt: now,
    ...overrides
  };
}

test("unauthenticated users cannot read or write user data or sound catalog", async () => {
  const anonDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(anonDb.doc("users/alice").get());
  await assertFails(anonDb.doc("users/alice/alarms/a1").set(validAlarm()));
  await assertFails(anonDb.collection("sound_catalog").where("published", "==", true).get());
});

test("cross-user isolation blocks reading or writing another user's alarms", async () => {
  const aliceDb = testEnv.authenticatedContext("alice").firestore();
  const bobDb = testEnv.authenticatedContext("bob").firestore();
  await assertSucceeds(aliceDb.doc("users/alice/alarms/a1").set(validAlarm()));
  await assertFails(bobDb.doc("users/alice/alarms/a1").get());
  await assertFails(bobDb.doc("users/alice/alarms/a1").delete());
  await assertFails(bobDb.doc("users/alice").set(validProfile("alice")));
});

test("owner can create, partially update, and delete alarms with emergencyShutdownMinutes and 7 missions", async () => {
  const aliceDb = testEnv.authenticatedContext("alice").firestore();
  const ref = aliceDb.doc("users/alice/alarms/alarm_1");
  await assertSucceeds(
    ref.set(
      validAlarm({
        emergencyShutdownMinutes: 10,
        missions: [
          "MATH:EASY:3",
          "SHAKE:EASY:15",
          "MEMORY:EASY:2",
          "TYPING:EASY:1",
          "SQUAT:EASY:8",
          "WALK:EASY:15",
          "BARCODE:EASY:1"
        ]
      })
    )
  );
  await assertSucceeds(ref.update({ enabled: false, mode: "MAGHRIB", updatedAt: new Date(Date.now() - 500) }));
  await assertFails(ref.update({ emergencyShutdownMinutes: 30, updatedAt: new Date(Date.now() - 500) }));
  await assertFails(ref.update({ createdAt: new Date(Date.now() - 50000), updatedAt: new Date(Date.now() - 500) }));
  await assertFails(
    ref.update({
      missions: ["M1", "M2", "M3", "M4", "M5", "M6", "M7", "M8", "M9"],
      updatedAt: new Date(Date.now() - 500)
    })
  );
  await assertSucceeds(ref.delete());
});

test("future timestamps are rejected on profile and alarm creation", async () => {
  const aliceDb = testEnv.authenticatedContext("alice").firestore();
  const future = new Date(Date.now() + 60 * 60 * 1000);
  await assertFails(aliceDb.doc("users/alice").set(validProfile("alice", { createdAt: future })));
  await assertFails(aliceDb.doc("users/alice/alarms/a_future").set(validAlarm({ updatedAt: future })));
});

test("authenticated users can read only published sound_catalog items and cannot write", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.doc("sound_catalog/pub_1").set({
      title: "Dawn Chime",
      category: "Chime",
      durationSeconds: 18,
      license: "CC0",
      attribution: "Fajr Archive",
      previewUrl: "https://example.com/a.mp3",
      published: true
    });
    await db.doc("sound_catalog/draft_1").set({
      title: "Draft Tone",
      category: "Bell",
      durationSeconds: 10,
      license: "CC0",
      attribution: "Internal",
      previewUrl: "https://example.com/b.mp3",
      published: false
    });
  });

  const aliceDb = testEnv.authenticatedContext("alice").firestore();
  await assertSucceeds(aliceDb.doc("sound_catalog/pub_1").get());
  await assertFails(aliceDb.doc("sound_catalog/draft_1").get());
  await assertSucceeds(aliceDb.collection("sound_catalog").where("published", "==", true).get());
  await assertFails(aliceDb.doc("sound_catalog/pub_1").delete());
});

test("owner can create profile, wake log, phrase, favorite sound, and wallpaper metadata", async () => {
  const aliceDb = testEnv.authenticatedContext("alice").firestore();
  const now = new Date(Date.now() - 1000);
  await assertSucceeds(aliceDb.doc("users/alice").set(validProfile("alice")));
  await assertSucceeds(
    aliceDb.doc("users/alice/wake_logs/log_1").set({
      alarmLabel: "Fajr",
      scheduledTimeLabel: "04:50 AM",
      dismissDurationSeconds: 42,
      snoozeCount: 0,
      missionsSummary: "Math + Barcode",
      usedEmergencyEscape: false,
      completedAt: now
    })
  );
  await assertFails(
    aliceDb.doc("users/alice/wake_logs/log_1").update({ dismissDurationSeconds: 10 })
  );
  await assertSucceeds(
    aliceDb.doc("users/alice/phrases/p_1").set({
      text: "Wake up with gratitude",
      language: "EN",
      category: "FAJR",
      createdAt: now
    })
  );
  await assertSucceeds(
    aliceDb.doc("users/alice/wallpapers/w_1").set({
      prompt: "Golden sunrise over calm hills",
      aspectRatio: "9:16",
      localFileName: "dawn_abc123.png",
      createdAt: now
    })
  );
  await assertFails(
    aliceDb.doc("users/alice/wallpapers/w_bad").set({
      prompt: "Invalid ratio",
      aspectRatio: "5:4",
      localFileName: "dawn_bad.png",
      createdAt: now
    })
  );
});

function validLeaderboardEntry(overrides = {}) {
  const now = new Date(Date.now() - 1000);
  return {
    displayName: "Tariq",
    cityName: "Cairo, Egypt",
    currentStreak: 5,
    bestStreak: 12,
    totalWakes: 20,
    avgDismissSeconds: 24,
    punctualityScore: 1556,
    circleCode: "FJR4K9",
    lastWakeTimeLabel: "04:48 AM",
    updatedAt: now,
    ...overrides
  };
}

test("fajr_leaderboard: unauthenticated users cannot read or write leaderboard scores", async () => {
  const anonDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(anonDb.collection("fajr_leaderboard").orderBy("punctualityScore", "desc").limit(50).get());
  await assertFails(anonDb.collection("fajr_leaderboard").where("circleCode", "==", "FJR4K9").get());
  await assertFails(anonDb.doc("fajr_leaderboard/alice").set(validLeaderboardEntry()));
});

test("fajr_leaderboard: owner can sync streak & punctuality scores, friends can read/query, cross-user writes blocked", async () => {
  const aliceDb = testEnv.authenticatedContext("alice").firestore();
  const bobDb = testEnv.authenticatedContext("bob").firestore();

  // Owner writes exact Kotlin payload (with circleCode and empty circleCode)
  await assertSucceeds(aliceDb.doc("fajr_leaderboard/alice").set(validLeaderboardEntry()));
  await assertSucceeds(
    bobDb.doc("fajr_leaderboard/bob").set(
      validLeaderboardEntry({ displayName: "Omar", currentStreak: 8, punctualityScore: 2100, circleCode: "FJR4K9" })
    )
  );

  // Authenticated users can run exact Kotlin global & friends-circle queries
  await assertSucceeds(
    aliceDb.collection("fajr_leaderboard").orderBy("punctualityScore", "desc").limit(50).get()
  );
  await assertSucceeds(
    aliceDb.collection("fajr_leaderboard").where("circleCode", "==", "FJR4K9").get()
  );

  // Leaving a circle sets circleCode to empty string
  await assertSucceeds(
    aliceDb.doc("fajr_leaderboard/alice").set(validLeaderboardEntry({ circleCode: "" }))
  );

  // Cross-user write & delete must be denied
  await assertFails(
    bobDb.doc("fajr_leaderboard/alice").set(validLeaderboardEntry({ displayName: "Hijacked" }))
  );
  await assertFails(bobDb.doc("fajr_leaderboard/alice").delete());

  // Invalid bounds, bad circle codes, extra fields (e.g. email PII), and future timestamps rejected
  await assertFails(
    aliceDb.doc("fajr_leaderboard/alice").set(validLeaderboardEntry({ circleCode: "bad!" }))
  );
  await assertFails(
    aliceDb.doc("fajr_leaderboard/alice").set(validLeaderboardEntry({ punctualityScore: 999999 }))
  );
  await assertFails(
    aliceDb.doc("fajr_leaderboard/alice").set(validLeaderboardEntry({ email: "leak@example.com" }))
  );
  await assertFails(
    aliceDb.doc("fajr_leaderboard/alice").set(
      validLeaderboardEntry({ updatedAt: new Date(Date.now() + 60 * 60 * 1000) })
    )
  );

  // Owner opt-out delete succeeds
  await assertSucceeds(aliceDb.doc("fajr_leaderboard/alice").delete());
});

function validPrayerDayLog(overrides = {}) {
  const now = new Date(Date.now() - 1000);
  return {
    fajrStatus: "ON_TIME",
    dhuhrStatus: "ON_TIME",
    asrStatus: "LATE",
    maghribStatus: "PENDING",
    ishaStatus: "PENDING",
    sunnahMask: 5,
    quranWirdDone: true,
    quranPagesRead: 4,
    updatedAt: now,
    ...overrides
  };
}

test("prayer_logs: owner can read/write daily prayer logs, invalid dates/bounds and cross-user access rejected", async () => {
  const anonDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext("alice").firestore();
  const bobDb = testEnv.authenticatedContext("bob").firestore();

  await assertFails(anonDb.doc("users/alice/prayer_logs/2026-12-24").set(validPrayerDayLog()));
  await assertSucceeds(aliceDb.doc("users/alice/prayer_logs/2026-12-24").set(validPrayerDayLog()));
  await assertSucceeds(aliceDb.collection("users/alice/prayer_logs").limit(90).get());

  // Cross-user isolation
  await assertFails(bobDb.doc("users/alice/prayer_logs/2026-12-24").get());
  await assertFails(bobDb.doc("users/alice/prayer_logs/2026-12-24").set(validPrayerDayLog()));

  // Invalid date key, status enum, sunnah mask, quran pages, extra fields rejected
  await assertFails(aliceDb.doc("users/alice/prayer_logs/bad-date").set(validPrayerDayLog()));
  await assertFails(aliceDb.doc("users/alice/prayer_logs/2026-12-24").set(validPrayerDayLog({ fajrStatus: "INVALID" })));
  await assertFails(aliceDb.doc("users/alice/prayer_logs/2026-12-24").set(validPrayerDayLog({ sunnahMask: 99 })));
  await assertFails(aliceDb.doc("users/alice/prayer_logs/2026-12-24").set(validPrayerDayLog({ quranPagesRead: 700 })));
  await assertFails(aliceDb.doc("users/alice/prayer_logs/2026-12-24").set(validPrayerDayLog({ extraField: true })));

  // Expanded 10-language profile sync succeeds
  await assertSucceeds(aliceDb.doc("users/alice").set(validProfile("alice", { languageCode: "TR" })));
  await assertSucceeds(aliceDb.doc("users/alice").update({ languageCode: "UR", updatedAt: new Date(Date.now() - 500) }));
  await assertFails(aliceDb.doc("users/alice").update({ languageCode: "XX", updatedAt: new Date(Date.now() - 500) }));
});


