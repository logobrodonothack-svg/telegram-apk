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

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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

test("Unauthenticated users cannot read or write profiles, chats, or messages", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("chats").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Hacker",
      darkModeEnabled: false,
      notificationsEnabled: true,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Owner can create, read, and partially update their own UserProfile", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);

  const profileRef = aliceDb.collection("users").doc(ALICE_UID);
  await assertSucceeds(
    profileRef.set({
      userId: ALICE_UID,
      displayName: "Alice",
      username: "alice_dev",
      bio: "Hello Telegram!",
      email: "alice@example.com",
      darkModeEnabled: false,
      notificationsEnabled: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(profileRef.get());
  await assertSucceeds(
    profileRef.update({
      displayName: "Alice M.",
      darkModeEnabled: true,
      updatedAt: updated,
    })
  );

  // Reject ghost field
  await assertFails(
    profileRef.update({
      isAdmin: true,
      updatedAt: updated,
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    profileRef.update({
      createdAt: updated,
      updatedAt: updated,
    })
  );

  // Reject future timestamp
  await assertFails(
    profileRef.update({
      bio: "Time traveler",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Cross-user access to profile, chats, and messages is denied", async () => {
  const created = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      email: "bob@example.com",
      darkModeEnabled: false,
      notificationsEnabled: true,
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("users").doc(BOB_UID).collection("chats").doc("chat_bob").set({
      userId: BOB_UID,
      title: "Bob Notes",
      chatType: "SAVED",
      avatarColorHex: 0xFF2AABEE,
      unreadCount: 0,
      pinned: true,
      muted: false,
      verified: false,
      online: true,
      createdAt: created,
      updatedAt: created,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("chats").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("chats").doc("chat_bob").update({
      pinned: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can manage chats and messages with exact Kotlin payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);

  const chatRef = aliceDb.collection("users").doc(ALICE_UID).collection("chats").doc("chat_saved");
  await assertSucceeds(
    chatRef.set({
      userId: ALICE_UID,
      title: "Saved Messages",
      subtitle: "Cloud notes",
      chatType: "SAVED",
      avatarColorHex: 0xFF2AABEE,
      avatarInitials: "SM",
      lastMessageText: "Welcome!",
      lastMessageTime: created,
      lastSenderName: "You",
      unreadCount: 0,
      pinned: true,
      muted: false,
      verified: false,
      online: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // List chats (matches Kotlin query)
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("chats").get());

  // Pin toggle
  await assertSucceeds(chatRef.update({ pinned: false, updatedAt: updated }));
  // Mute toggle
  await assertSucceeds(chatRef.update({ muted: true, updatedAt: updated }));
  // Read mark
  await assertSucceeds(chatRef.update({ unreadCount: 0, updatedAt: updated }));
  // Last message preview update
  await assertSucceeds(
    chatRef.update({
      lastMessageText: "Second message",
      lastMessageTime: updated,
      lastSenderName: "Alice",
      unreadCount: 0,
      updatedAt: updated,
    })
  );

  // Invalid @DocumentId 'id' field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("chats").doc("chat_bad").set({
      id: "chat_bad",
      userId: ALICE_UID,
      title: "Bad Chat",
      chatType: "DIRECT",
      avatarColorHex: 0xFF2AABEE,
      unreadCount: 0,
      pinned: false,
      muted: false,
      verified: false,
      online: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Invalid chatType rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("chats").doc("chat_bad_type").set({
      userId: ALICE_UID,
      title: "Bad Type",
      chatType: "SECRET",
      avatarColorHex: 0xFF2AABEE,
      unreadCount: 0,
      pinned: false,
      muted: false,
      verified: false,
      online: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Message create + reaction + read + delete
  const msgRef = chatRef.collection("messages").doc("msg_1");
  await assertSucceeds(
    msgRef.set({
      userId: ALICE_UID,
      chatId: "chat_saved",
      senderName: "Alice",
      text: "Hello from Telegram!",
      outgoing: true,
      read: true,
      replyToMessageId: "msg_0",
      replyToText: "Previous",
      replyToSender: "Telegram",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(chatRef.collection("messages").orderBy("createdAt").get());
  await assertSucceeds(msgRef.update({ reaction: "❤️", updatedAt: updated }));
  await assertSucceeds(msgRef.update({ text: "Hello from Telegram! (edited)", updatedAt: updated }));

  // Reject mismatched chatId inside message
  await assertFails(
    chatRef.collection("messages").doc("msg_wrong_chat").set({
      userId: ALICE_UID,
      chatId: "other_chat",
      senderName: "Alice",
      text: "Wrong chat",
      outgoing: true,
      read: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject empty text
  await assertFails(
    chatRef.collection("messages").doc("msg_empty").set({
      userId: ALICE_UID,
      chatId: "chat_saved",
      senderName: "Alice",
      text: "",
      outgoing: true,
      read: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Delete message and chat
  await assertSucceeds(msgRef.delete());
  await assertSucceeds(chatRef.delete());
});

test("Owner can send media messages with caption, set chat photoUrl, and manage Profile posts", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);

  // Chat with chosen profile picture
  const channelRef = aliceDb.collection("users").doc(ALICE_UID).collection("chats").doc("ch_media");
  await assertSucceeds(
    channelRef.set({
      userId: ALICE_UID,
      title: "Design Drops",
      subtitle: "Visual inspiration",
      chatType: "CHANNEL",
      avatarColorHex: 0xFF2AABEE,
      avatarInitials: "DD",
      photoUrl: "file:///data/user/0/app/files/media/channel.jpg",
      lastMessageText: "Channel created",
      lastMessageTime: created,
      lastSenderName: "Alice",
      unreadCount: 0,
      pinned: false,
      muted: false,
      verified: true,
      online: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Captioned media message
  await assertSucceeds(
    channelRef.collection("messages").doc("msg_media_1").set({
      userId: ALICE_UID,
      chatId: "ch_media",
      senderName: "Alice",
      text: "Check out this sunset!",
      mediaUrl: "file:///data/user/0/app/files/media/sunset.jpg",
      mediaType: "IMAGE",
      outgoing: true,
      read: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Media-only message (empty caption allowed when mediaUrl present)
  await assertSucceeds(
    channelRef.collection("messages").doc("msg_media_2").set({
      userId: ALICE_UID,
      chatId: "ch_media",
      senderName: "Alice",
      text: "",
      mediaUrl: "file:///data/user/0/app/files/media/photo.jpg",
      mediaType: "IMAGE",
      outgoing: true,
      read: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Profile Post create, list, archive, cross-user denial, delete
  const postRef = aliceDb.collection("users").doc(ALICE_UID).collection("posts").doc("post_1");
  await assertSucceeds(
    postRef.set({
      userId: ALICE_UID,
      title: "Morning Coffee",
      description: "Golden hour light from the studio desk",
      mediaUrl: "file:///data/user/0/app/files/media/coffee.jpg",
      archived: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("posts").get());
  await assertSucceeds(postRef.update({ archived: true, updatedAt: updated }));
  await assertSucceeds(
    postRef.update({ title: "Espresso Sunrise", description: "Updated caption", updatedAt: updated })
  );

  // Cross-user cannot read or alter Alice's posts
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("posts").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("posts").doc("post_1").delete());

  // Missing title rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("posts").doc("post_bad").set({
      userId: ALICE_UID,
      title: "",
      mediaUrl: "file:///x.jpg",
      archived: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(postRef.delete());
});

test("Owner can update copyrightStrikes (0..3), chat details, and upload VIDEO media/posts", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);

  const profileRef = aliceDb.collection("users").doc(ALICE_UID);
  await assertSucceeds(
    profileRef.set({
      userId: ALICE_UID,
      displayName: "Alice",
      copyrightStrikes: 0,
      darkModeEnabled: false,
      notificationsEnabled: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid strike steps 1..3
  await assertSucceeds(profileRef.update({ copyrightStrikes: 1, updatedAt: updated }));
  await assertSucceeds(profileRef.update({ copyrightStrikes: 2, updatedAt: updated }));
  await assertSucceeds(profileRef.update({ copyrightStrikes: 3, updatedAt: updated }));
  await assertSucceeds(profileRef.update({ copyrightStrikes: 0, updatedAt: updated }));

  // Invalid strikes rejected (> 3 or < 0)
  await assertFails(profileRef.update({ copyrightStrikes: 4, updatedAt: updated }));
  await assertFails(profileRef.update({ copyrightStrikes: -1, updatedAt: updated }));

  // Chat with inviteLink, memberCount, adminCount + edit update
  const chatRef = aliceDb.collection("users").doc(ALICE_UID).collection("chats").doc("ch_info");
  await assertSucceeds(
    chatRef.set({
      userId: ALICE_UID,
      title: "Logobro Channel",
      subtitle: "public channel",
      chatType: "CHANNEL",
      avatarColorHex: 0xFF2AABEE,
      avatarInitials: "LC",
      photoUrl: "",
      inviteLink: "t.me/logobro",
      memberCount: 3,
      adminCount: 3,
      lastMessageText: "Channel created",
      lastMessageTime: created,
      lastSenderName: "Alice",
      unreadCount: 0,
      pinned: false,
      muted: false,
      verified: true,
      online: false,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    chatRef.update({
      title: "Logobro Official",
      subtitle: "public channel",
      avatarColorHex: 0xFF2AABEE,
      avatarInitials: "LO",
      photoUrl: "",
      inviteLink: "t.me/logobroofficial",
      memberCount: 15,
      adminCount: 3,
      updatedAt: updated,
    })
  );

  // VIDEO message and VIDEO ProfilePost
  await assertSucceeds(
    chatRef.collection("messages").doc("msg_video_1").set({
      userId: ALICE_UID,
      chatId: "ch_info",
      senderName: "Alice",
      text: "Demo video caption",
      mediaUrl: "file:///data/user/0/app/files/media/video_123.mp4",
      mediaType: "VIDEO",
      outgoing: true,
      read: true,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("posts").doc("post_video_1").set({
      userId: ALICE_UID,
      title: "Launch Clip",
      description: "Captured via Photo/Video picker",
      mediaUrl: "file:///data/user/0/app/files/media/video_123.mp4",
      mediaType: "VIDEO",
      archived: false,
      createdAt: created,
      updatedAt: created,
    })
  );
});

