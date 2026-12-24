const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "iu8vRvbhohQzCyTe5026cfLy3no2";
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Admin UID can CRUD app_notices and qari_sources; regular users and guests are read-only", async () => {
  const ts = new Date(Date.now() - 5000);
  const later = new Date(Date.now() - 1000);
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const guestDb = testEnv.unauthenticatedContext().firestore();

  const noticeRef = adminDb.collection("app_notices").doc("notice_1");
  await assertSucceeds(
    noticeRef.set({
      title: "Ramadan Notice",
      message: "Updated audio links available.",
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(aliceDb.collection("app_notices").get());
  await assertSucceeds(guestDb.collection("app_notices").doc("notice_1").get());
  await assertFails(
    aliceDb.collection("app_notices").doc("notice_2").set({
      title: "Hack",
      message: "Unauthorized",
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(aliceDb.collection("app_notices").doc("notice_1").delete());
  await assertFails(guestDb.collection("app_notices").doc("notice_1").delete());
  await assertSucceeds(noticeRef.update({ title: "Updated Notice", updatedAt: later }));
  await assertFails(noticeRef.update({ createdAt: later, updatedAt: later }));
  await assertSucceeds(noticeRef.delete());

  const qariRef = adminDb.collection("qari_sources").doc("qari_1");
  await assertSucceeds(
    qariRef.set({
      name: "Mishary Alafasy",
      audioPattern: "https://api.alquran.cloud/v1/surah/{surah}/ar.alafasy",
      sourceType: "EDITION_API",
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    adminDb.collection("qari_sources").doc("qari_bad").set({
      name: "Insecure",
      audioPattern: "http://example.com/{surah3}.mp3",
      sourceType: "URL_PATTERN",
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(aliceDb.collection("qari_sources").doc("qari_1").update({ name: "Fake", updatedAt: later }));
  await assertSucceeds(aliceDb.collection("qari_sources").get());
  await assertSucceeds(qariRef.delete());
});

test("Admin UID controls app_config/branding; non-admins are read-only and invalid colors/URLs fail", async () => {
  const ts = new Date(Date.now() - 5000);
  const later = new Date(Date.now() - 1000);
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const guestDb = testEnv.unauthenticatedContext().firestore();

  const ref = adminDb.collection("app_config").doc("branding");
  await assertSucceeds(
    ref.set({
      appName: "Alamin এর কোরআন শরীফ",
      logoUrl: "https://example.com/logo.png",
      themePreset: "TEAL_GOLD",
      primaryColorHex: "#00695C",
      accentColorHex: "#D4AF37",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Public get works; list is denied
  await assertSucceeds(guestDb.collection("app_config").doc("branding").get());
  await assertSucceeds(aliceDb.collection("app_config").doc("branding").get());
  await assertFails(aliceDb.collection("app_config").get());

  // Non-admin writes denied
  await assertFails(
    aliceDb.collection("app_config").doc("branding").update({
      appName: "Hijacked",
      updatedAt: later,
    })
  );

  // Admin can update, cannot delete, cannot set bad URL or bad hex
  await assertSucceeds(ref.update({ primaryColorHex: "#1B5E20", themePreset: "CUSTOM", updatedAt: later }));
  await assertFails(ref.update({ logoUrl: "http://insecure.com/a.png", updatedAt: later }));
  await assertFails(ref.update({ primaryColorHex: "green", updatedAt: later }));
  await assertFails(ref.delete());
  await assertFails(
    adminDb.collection("app_config").doc("other").set({
      appName: "Nope",
      logoUrl: "",
      themePreset: "EMERALD_GOLD",
      primaryColorHex: "#0A5C36",
      accentColorHex: "#C89B2B",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Admin UID controls home_cards, app_duas, and app_quizzes; non-admins are read-only", async () => {
  const ts = new Date(Date.now() - 5000);
  const later = new Date(Date.now() - 1000);
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const guestDb = testEnv.unauthenticatedContext().firestore();

  // home_cards
  const cardRef = adminDb.collection("home_cards").doc("card_1");
  await assertSucceeds(
    cardRef.set({
      title: "তথ্য পাতা",
      subtitle: "বিস্তারিত পড়ুন",
      iconKey: "article",
      iconUrl: "",
      sortOrder: 5,
      enabled: true,
      cardType: "TEXT_PAGE",
      actionTarget: "",
      pageContent: "এটি একটি লেখার পাতা।",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  // Reject WEB_LINK without https://
  await assertFails(
    adminDb.collection("home_cards").doc("card_bad_url").set({
      title: "Bad link",
      subtitle: "",
      iconKey: "link",
      iconUrl: "",
      sortOrder: 6,
      enabled: true,
      cardType: "WEB_LINK",
      actionTarget: "http://insecure.example.com",
      pageContent: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    adminDb.collection("home_cards").doc("card_web").set({
      title: "ওয়েব লিংক",
      subtitle: "বাইরের পাতা",
      iconKey: "link",
      iconUrl: "https://example.com/icon.png",
      sortOrder: 6,
      enabled: true,
      cardType: "WEB_LINK",
      actionTarget: "https://example.com",
      pageContent: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(guestDb.collection("home_cards").get());
  await assertFails(aliceDb.collection("home_cards").doc("card_1").update({ enabled: false, updatedAt: later }));
  await assertSucceeds(cardRef.update({ sortOrder: 1, enabled: false, updatedAt: later }));
  await assertSucceeds(cardRef.delete());

  // app_duas
  const duaRef = adminDb.collection("app_duas").doc("dua_1");
  await assertSucceeds(
    duaRef.set({
      category: "সকাল-সন্ধ্যা",
      title: "পরীক্ষামূলক দোয়া",
      arabic: "",
      transliteration: "",
      translationBn: "যাচাইকৃত অনুবাদ",
      reference: "উৎস",
      active: true,
      sortOrder: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(guestDb.collection("app_duas").get());
  await assertFails(aliceDb.collection("app_duas").doc("dua_1").delete());
  await assertSucceeds(duaRef.update({ title: "আপডেট", updatedAt: later }));
  await assertSucceeds(duaRef.delete());

  // app_quizzes
  const quizRef = adminDb.collection("app_quizzes").doc("quiz_1");
  await assertSucceeds(
    quizRef.set({
      category: "সাধারণ জ্ঞান",
      question: "নমুনা প্রশ্ন?",
      options: ["ক", "খ", "গ"],
      correctIndex: 1,
      explanation: "ব্যাখ্যা",
      reference: "উৎস",
      active: true,
      sortOrder: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  // Invalid correctIndex out of range
  await assertFails(
    adminDb.collection("app_quizzes").doc("quiz_bad").set({
      category: "সাধারণ",
      question: "প্রশ্ন?",
      options: ["ক", "খ"],
      correctIndex: 5,
      explanation: "",
      reference: "",
      active: true,
      sortOrder: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(guestDb.collection("app_quizzes").get());
  await assertFails(aliceDb.collection("app_quizzes").doc("quiz_1").update({ active: false, updatedAt: later }));
  await assertSucceeds(quizRef.update({ active: false, updatedAt: later }));
  await assertSucceeds(quizRef.delete());
});

test("Admin CANNOT read or write other users' bookmarks or reading_state", async () => {
  const ts = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.collection("users").doc(BOB_UID).collection("bookmarks").doc("s1_a1").set({
      userId: BOB_UID,
      surahNumber: 1,
      ayahNumber: 1,
      surahNameBn: "Surah 1",
      surahNameAr: "1",
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("users").doc(BOB_UID).collection("reading_state").doc("last_read").set({
      userId: BOB_UID,
      surahNumber: 1,
      ayahNumber: 1,
      surahNameBn: "Surah 1",
      surahNameAr: "1",
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  await assertFails(adminDb.collection("users").doc(BOB_UID).collection("bookmarks").doc("s1_a1").get());
  await assertFails(adminDb.collection("users").doc(BOB_UID).collection("bookmarks").get());
  await assertFails(adminDb.collection("users").doc(BOB_UID).collection("bookmarks").doc("s1_a1").delete());
  await assertFails(adminDb.collection("users").doc(BOB_UID).collection("reading_state").doc("last_read").get());
});

test("Even Admin cannot write to arbitrary Quran text collections", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  await assertFails(
    adminDb.collection("quran_ayahs").doc("1_1").set({
      textAr: "tampered",
      textBn: "tampered",
    })
  );
  await assertFails(
    adminDb.collection("surahs").doc("1").set({
      nameAr: "tampered",
      nameBn: "tampered",
    })
  );
});

test("Admin UID controls app_config/release_info; non-admins are read-only and HTTPS/email validated", async () => {
  const ts = new Date(Date.now() - 5000);
  const later = new Date(Date.now() - 1000);
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const guestDb = testEnv.unauthenticatedContext().firestore();

  const ref = adminDb.collection("app_config").doc("release_info");
  await assertSucceeds(
    ref.set({
      shareUrl: "https://example.com/alamin-quran",
      shareMessage: "দারুণ কুরআন অ্যাপ!",
      updateEnabled: true,
      latestVersionCode: 2,
      latestVersionName: "1.1",
      updateMessage: "নতুন ফিচার যোগ হয়েছে।",
      downloadUrl: "https://example.com/app-release.apk",
      contactEmail: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Public get works; list denied; delete denied
  await assertSucceeds(guestDb.collection("app_config").doc("release_info").get());
  await assertSucceeds(aliceDb.collection("app_config").doc("release_info").get());
  await assertFails(aliceDb.collection("app_config").doc("release_info").update({ shareUrl: "https://evil.example", updatedAt: later }));
  await assertFails(ref.delete());

  // Insecure download URL when updateEnabled = true fails
  await assertFails(ref.update({ downloadUrl: "http://insecure.example/app.apk", updatedAt: later }));
  // Invalid email fails
  await assertFails(ref.update({ contactEmail: "not-an-email", updatedAt: later }));
  // Valid email + shareUrl succeeds
  await assertSucceeds(ref.update({ contactEmail: "contact@example.com", updatedAt: later }));
});

test("Feedback messages enforce auth, length limits, 60s server rate limit, and admin-only read/delete", async () => {
  const { createRequire } = require("node:module");
  const rutRequire = createRequire(require.resolve("@firebase/rules-unit-testing"));
  const { serverTimestamp } = rutRequire("firebase/firestore");
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const guestDb = testEnv.unauthenticatedContext().firestore();

  // Guest cannot create feedback
  await assertFails(
    guestDb.collection("feedback_messages").doc("fb_guest").set({
      userId: "guest",
      category: "BUG",
      subject: "test",
      message: "This is a valid length message from guest.",
      appVersionCode: 1,
      appVersionName: "1.0",
      createdAt: serverTimestamp(),
    })
  );

  // Without cooldown batch, Alice cannot create feedback
  await assertFails(
    aliceDb.collection("feedback_messages").doc("fb_no_rl").set({
      userId: ALICE_UID,
      category: "BUG",
      subject: "No RL",
      message: "This message skips rate limit doc.",
      appVersionCode: 1,
      appVersionName: "1.0",
      createdAt: serverTimestamp(),
    })
  );

  // Too short message fails even with batch
  {
    const batch = aliceDb.batch();
    batch.set(aliceDb.collection("feedback_rate_limits").doc(ALICE_UID), { lastSubmittedAt: serverTimestamp() });
    batch.set(aliceDb.collection("feedback_messages").doc("fb_short"), {
      userId: ALICE_UID,
      category: "BUG",
      subject: "short",
      message: "too short",
      appVersionCode: 1,
      appVersionName: "1.0",
      createdAt: serverTimestamp(),
    });
    await assertFails(batch.commit());
  }

  // Valid batched submission succeeds
  {
    const batch = aliceDb.batch();
    batch.set(aliceDb.collection("feedback_rate_limits").doc(ALICE_UID), { lastSubmittedAt: serverTimestamp() });
    batch.set(aliceDb.collection("feedback_messages").doc("fb_1"), {
      userId: ALICE_UID,
      category: "SUGGESTION",
      subject: "Suggestion",
      message: "Please add even more reciters in the future.",
      appVersionCode: 1,
      appVersionName: "1.0",
      createdAt: serverTimestamp(),
    });
    await assertSucceeds(batch.commit());
  }

  // Immediate second submission within 60s fails due to server-side rate limit
  {
    const batch = aliceDb.batch();
    batch.set(aliceDb.collection("feedback_rate_limits").doc(ALICE_UID), { lastSubmittedAt: serverTimestamp() });
    batch.set(aliceDb.collection("feedback_messages").doc("fb_2"), {
      userId: ALICE_UID,
      category: "BUG",
      subject: "Spam",
      message: "Trying to submit a second message right away.",
      appVersionCode: 1,
      appVersionName: "1.0",
      createdAt: serverTimestamp(),
    });
    await assertFails(batch.commit());
  }

  // Regular users (even Alice herself) and Bob CANNOT read, update, or delete feedback
  await assertFails(aliceDb.collection("feedback_messages").doc("fb_1").get());
  await assertFails(aliceDb.collection("feedback_messages").get());
  await assertFails(aliceDb.collection("feedback_messages").doc("fb_1").delete());
  await assertFails(bobDb.collection("feedback_messages").doc("fb_1").get());
  await assertFails(guestDb.collection("feedback_messages").doc("fb_1").get());

  // Admin CAN read, list, and delete; nobody can update
  await assertSucceeds(adminDb.collection("feedback_messages").doc("fb_1").get());
  await assertSucceeds(adminDb.collection("feedback_messages").get());
  await assertFails(adminDb.collection("feedback_messages").doc("fb_1").update({ message: "tampered message text here" }));
  await assertSucceeds(adminDb.collection("feedback_messages").doc("fb_1").delete());
});

