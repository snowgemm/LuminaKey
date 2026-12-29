import { initializeApp, getApps, deleteApp } from "https://www.gstatic.com/firebasejs/11.0.2/firebase-app.js";
import {
  getAuth,
  GoogleAuthProvider,
  signInWithPopup,
  signOut,
  onAuthStateChanged
} from "https://www.gstatic.com/firebasejs/11.0.2/firebase-auth.js";
import {
  getFirestore,
  collection,
  doc,
  getDoc,
  getDocs,
  setDoc,
  updateDoc,
  deleteDoc,
  query,
  orderBy,
  limit,
  serverTimestamp
} from "https://www.gstatic.com/firebasejs/11.0.2/firebase-firestore.js";

// SHA-256 hex digest of the Layer-1 access code (never stored in plaintext)
const ACCESS_CODE_SHA256 = "1a3f635a87eefd399a23dd13dc40da63f54b9446839926972b92fe382814087d";
const GATE_SESSION_KEY = "luminakey_admin_gate_ok_v2";
const FB_CONFIG_STORAGE_KEY = "luminakey_admin_fb_config_v1";
const REPO_SLUG_REGEX = /^[A-Za-z0-9_.-]+\/[A-Za-z0-9_.-]+$/;
const ADMIN_EMAILS = ["drakevnmc1@gmail.com", "sn2429490@gmail.com"];
const MAX_GATE_ATTEMPTS = 5;
const LOCKOUT_MS = 30_000;

let failedAttempts = 0;
let lockedUntil = 0;
let firebaseApp = null;
let firebaseAuth = null;
let firestoreDb = null;
let currentAdminUser = null;
let cachedThemes = [];
let toastTimer = null;

const $ = (id) => document.getElementById(id);

function safeStorageGet(storage, key) {
  try {
    return storage.getItem(key);
  } catch {
    return null;
  }
}

function safeStorageSet(storage, key, value) {
  try {
    storage.setItem(key, value);
  } catch {
    // Ignore restricted private browsing storage errors
  }
}

function safeStorageRemove(storage, key) {
  try {
    storage.removeItem(key);
  } catch {
    // Ignore storage removal errors
  }
}

function showToast(message) {
  const el = $("toast");
  if (!el) return;
  el.textContent = message;
  el.classList.remove("hidden");
  if (toastTimer) clearTimeout(toastTimer);
  toastTimer = setTimeout(() => el.classList.add("hidden"), 3400);
}

function setStatus(id, message, type = "") {
  const el = $(id);
  if (!el) return;
  if (!message) {
    el.classList.add("hidden");
    el.textContent = "";
    return;
  }
  el.textContent = message;
  el.classList.remove("hidden", "is-ok", "is-err");
  if (type === "ok") el.classList.add("is-ok");
  if (type === "err") el.classList.add("is-err");
}

async function sha256Hex(text) {
  const bytes = new TextEncoder().encode(text);
  const digest = await crypto.subtle.digest("SHA-256", bytes);
  return Array.from(new Uint8Array(digest))
    .map((b) => b.toString(16).padStart(2, "0"))
    .join("");
}

function clearElement(el) {
  while (el && el.firstChild) {
    el.removeChild(el.firstChild);
  }
}

function makeEl(tag, className, text) {
  const node = document.createElement(tag);
  if (className) node.className = className;
  if (text !== undefined && text !== null) node.textContent = String(text);
  return node;
}

/* ==========================================================================
   Layer 1: Access Code Gate
   ========================================================================== */
function showView(view) {
  $("gateSection").classList.toggle("hidden", view !== "gate");
  $("authSection").classList.toggle("hidden", view !== "auth");
  $("dashboardSection").classList.toggle("hidden", view !== "dashboard");
  $("lockGateBtn").classList.toggle("hidden", view === "gate");
}

$("gateForm").addEventListener("submit", async (e) => {
  e.preventDefault();
  const now = Date.now();
  if (now < lockedUntil) {
    const secs = Math.ceil((lockedUntil - now) / 1000);
    setStatus("gateStatus", `Bạn đã nhập sai nhiều lần. Vui lòng thử lại sau ${secs} giây.`, "err");
    return;
  }
  const input = $("gateCodeInput").value.trim();
  if (!input) return;

  try {
    const hash = await sha256Hex(input);
    if (hash === ACCESS_CODE_SHA256) {
      failedAttempts = 0;
      $("gateCodeInput").value = "";
      safeStorageSet(sessionStorage, GATE_SESSION_KEY, "1");
      setStatus("gateStatus", "");
      onGateUnlocked();
    } else {
      failedAttempts += 1;
      if (failedAttempts >= MAX_GATE_ATTEMPTS) {
        lockedUntil = Date.now() + LOCKOUT_MS;
        failedAttempts = 0;
        setStatus("gateStatus", "Nhập sai quá 5 lần. Tạm khóa 30 giây.", "err");
      } else {
        setStatus("gateStatus", `Mã truy cập chưa đúng (${failedAttempts}/${MAX_GATE_ATTEMPTS}).`, "err");
      }
    }
  } catch {
    setStatus("gateStatus", "Trình duyệt không hỗ trợ Web Crypto (hãy mở bằng HTTPS hoặc localhost).", "err");
  }
});

$("lockGateBtn").addEventListener("click", async () => {
  safeStorageRemove(sessionStorage, GATE_SESSION_KEY);
  if (firebaseAuth) {
    try {
      await signOut(firebaseAuth);
    } catch {
      // ignore
    }
  }
  currentAdminUser = null;
  $("adminUserLabel").textContent = "";
  $("signOutBtn").classList.add("hidden");
  showView("gate");
  showToast("Đã khóa phiên quản trị.");
});

/* ==========================================================================
   Layer 2: Firebase Web Configuration & Google Admin Auth
   ========================================================================== */
function loadSavedFirebaseConfig() {
  const raw = safeStorageGet(localStorage, FB_CONFIG_STORAGE_KEY);
  if (!raw) return null;
  try {
    const parsed = JSON.parse(raw);
    if (parsed && parsed.apiKey && parsed.authDomain && parsed.projectId && parsed.appId) {
      return parsed;
    }
  } catch {
    // ignore corrupted config
  }
  return null;
}

function populateFirebaseConfigForm(cfg) {
  if (!cfg) return;
  $("fbApiKey").value = cfg.apiKey || "";
  $("fbAuthDomain").value = cfg.authDomain || "";
  $("fbProjectId").value = cfg.projectId || "";
  $("fbAppId").value = cfg.appId || "";
  $("fbDatabaseId").value = cfg.databaseId || "";
}

$("fbConfigJson").addEventListener("input", () => {
  const raw = $("fbConfigJson").value.trim();
  if (!raw.startsWith("{")) return;
  try {
    const parsed = JSON.parse(raw);
    if (parsed.apiKey) $("fbApiKey").value = parsed.apiKey;
    if (parsed.authDomain) $("fbAuthDomain").value = parsed.authDomain;
    if (parsed.projectId) $("fbProjectId").value = parsed.projectId;
    if (parsed.appId) $("fbAppId").value = parsed.appId;
    if (parsed.databaseId) $("fbDatabaseId").value = parsed.databaseId;
  } catch {
    // Wait until user finishes pasting valid JSON
  }
});

async function connectFirebase(cfg) {
  if (!cfg || !cfg.apiKey || !cfg.authDomain || !cfg.projectId || !cfg.appId) {
    setStatus("fbConfigStatus", "Vui lòng nhập đủ apiKey, authDomain, projectId và appId.", "err");
    return false;
  }
  try {
    for (const app of getApps()) {
      await deleteApp(app);
    }
    firebaseApp = initializeApp({
      apiKey: cfg.apiKey.trim(),
      authDomain: cfg.authDomain.trim(),
      projectId: cfg.projectId.trim(),
      appId: cfg.appId.trim()
    });
    firebaseAuth = getAuth(firebaseApp);
    const dbId = (cfg.databaseId || "").trim();
    firestoreDb = dbId && dbId !== "(default)" ? getFirestore(firebaseApp, dbId) : getFirestore(firebaseApp);
    setStatus("fbConfigStatus", `Đã kết nối dự án Firebase: ${cfg.projectId}`, "ok");

    onAuthStateChanged(firebaseAuth, async (user) => {
      await handleAuthChange(user);
    });
    return true;
  } catch (err) {
    setStatus("fbConfigStatus", `Không kết nối được Firebase: ${err?.message || "Lỗi cấu hình"}`, "err");
    return false;
  }
}

async function handleAuthChange(user) {
  const helper = $("uidHelperBox");
  clearElement(helper);
  helper.classList.add("hidden");

  if (!user) {
    currentAdminUser = null;
    $("adminUserLabel").textContent = "";
    $("signOutBtn").classList.add("hidden");
    if (safeStorageGet(sessionStorage, GATE_SESSION_KEY) === "1") {
      showView("auth");
    }
    return;
  }

  $("signOutBtn").classList.remove("hidden");
  $("adminUserLabel").textContent = user.email || user.uid;
  setStatus("authStatus", "Đang kiểm tra quyền trong /admins/{uid}...");

  try {
    const emailLower = (user.email || "").trim().toLowerCase();
    const isAllowlistedAdmin = Boolean(user.emailVerified && ADMIN_EMAILS.includes(emailLower));
    let isAdmin = isAllowlistedAdmin;
    if (!isAdmin) {
      const adminSnap = await getDoc(doc(firestoreDb, "admins", user.uid));
      isAdmin = adminSnap.exists();
    }
    if (!isAdmin) {
      currentAdminUser = null;
      showView("auth");
      setStatus("authStatus", "Tài khoản này chưa có quyền quản trị.", "err");
      helper.classList.remove("hidden");
      helper.appendChild(
        makeEl(
          "div",
          "",
          `Hãy đăng nhập bằng tài khoản quản trị hoặc tạo tài liệu /admins/${user.uid} trong Firebase Console (Firestore Database), sau đó bấm Đăng nhập lại.`
        )
      );
      const copyBtn = makeEl("button", "btn btn-ghost btn-sm", "Chép UID");
      copyBtn.type = "button";
      copyBtn.style.marginTop = "8px";
      copyBtn.addEventListener("click", () => {
        navigator.clipboard?.writeText(user.uid);
        showToast("Đã chép UID.");
      });
      helper.appendChild(copyBtn);
      return;
    }

    currentAdminUser = user;
    setStatus("authStatus", "Xác thực quản trị thành công.", "ok");
    showView("dashboard");
    await loadAllDashboardData();
  } catch (err) {
    currentAdminUser = null;
    showView("auth");
    setStatus("authStatus", `Không kiểm tra được quyền quản trị: ${err?.message || "Lỗi Firestore"}`, "err");
  }
}

$("saveFbConfigBtn").addEventListener("click", async () => {
  const cfg = {
    apiKey: $("fbApiKey").value.trim(),
    authDomain: $("fbAuthDomain").value.trim(),
    projectId: $("fbProjectId").value.trim(),
    appId: $("fbAppId").value.trim(),
    databaseId: $("fbDatabaseId").value.trim()
  };
  safeStorageSet(localStorage, FB_CONFIG_STORAGE_KEY, JSON.stringify(cfg));
  await connectFirebase(cfg);
});

$("clearFbConfigBtn").addEventListener("click", () => {
  safeStorageRemove(localStorage, FB_CONFIG_STORAGE_KEY);
  $("fbConfigJson").value = "";
  $("fbApiKey").value = "";
  $("fbAuthDomain").value = "";
  $("fbProjectId").value = "";
  $("fbAppId").value = "";
  $("fbDatabaseId").value = "";
  setStatus("fbConfigStatus", "Đã xóa cấu hình khỏi trình duyệt.", "ok");
});

$("googleSignInBtn").addEventListener("click", async () => {
  if (!firebaseAuth) {
    setStatus("authStatus", "Hãy lưu cấu hình Firebase ở cột bên trái trước khi đăng nhập.", "err");
    return;
  }
  try {
    const provider = new GoogleAuthProvider();
    await signInWithPopup(firebaseAuth, provider);
  } catch (err) {
    setStatus("authStatus", `Đăng nhập Google thất bại: ${err?.message || "Đã hủy"}`, "err");
  }
});

$("signOutBtn").addEventListener("click", async () => {
  if (firebaseAuth) {
    await signOut(firebaseAuth);
    showToast("Đã đăng xuất Google.");
  }
});

/* ==========================================================================
   Tabs Navigation
   ========================================================================== */
document.querySelectorAll(".tab-btn").forEach((btn) => {
  btn.addEventListener("click", () => {
    const target = btn.dataset.tab;
    document.querySelectorAll(".tab-btn").forEach((b) => b.classList.toggle("is-active", b === btn));
    document.querySelectorAll(".tab-pane").forEach((pane) => {
      pane.classList.toggle("hidden", pane.dataset.pane !== target);
    });
  });
});

/* ==========================================================================
   Module 1: App Launch Announcement (/appConfig/announcement)
   ========================================================================== */
function updateAnnouncementPreview() {
  const type = $("annType").value || "info";
  const badge = $("annPreviewBadge");
  const typeLabels = {
    info: "Thông báo",
    celebration: "Tin vui",
    warning: "Lưu ý",
    error: "Thông báo quan trọng",
    maintenance: "Bảo trì"
  };
  badge.className = `pill pill-${type}`;
  badge.textContent = typeLabels[type] || "Thông báo";
  $("annPreviewTitle").textContent = $("annTitle").value.trim() || "Chưa có tiêu đề";
  $("annPreviewMessage").textContent = $("annMessage").value.trim() || "Nhập nội dung bên trái để xem trước.";

  const url = $("annActionUrl").value.trim();
  const actionEl = $("annPreviewAction");
  if (url.startsWith("https://")) {
    actionEl.textContent = $("annActionLabel").value.trim() || "Mở liên kết";
    actionEl.classList.remove("hidden");
  } else {
    actionEl.classList.add("hidden");
  }
  $("annPreviewDismiss").classList.toggle("hidden", !$("annDismissible").checked && url.startsWith("https://"));
}

["annType", "annTitle", "annMessage", "annActionLabel", "annActionUrl", "annDismissible"].forEach((id) => {
  $(id).addEventListener("input", updateAnnouncementPreview);
  $(id).addEventListener("change", updateAnnouncementPreview);
});

$("newAnnIdBtn").addEventListener("click", () => {
  const now = new Date();
  const stamp = `${now.getFullYear()}${String(now.getMonth() + 1).padStart(2, "0")}${String(now.getDate()).padStart(2, "0")}-${String(now.getHours()).padStart(2, "0")}${String(now.getMinutes()).padStart(2, "0")}`;
  $("annId").value = `notice-${stamp}`;
});

async function loadAnnouncement() {
  if (!firestoreDb) return;
  const snap = await getDoc(doc(firestoreDb, "appConfig", "announcement"));
  if (!snap.exists()) {
    updateAnnouncementPreview();
    return;
  }
  const d = snap.data();
  $("annEnabled").checked = Boolean(d.enabled);
  $("annId").value = d.id || "";
  $("annType").value = d.type || "info";
  $("annTitle").value = d.title || "";
  $("annMessage").value = d.message || "";
  $("annActionLabel").value = d.actionLabel || "";
  $("annActionUrl").value = d.actionUrl || "";
  $("annMinVc").value = Number(d.minVersionCode || 0);
  $("annMaxVc").value = Number(d.maxVersionCode || 0);
  $("annDismissible").checked = d.dismissible !== false;
  updateAnnouncementPreview();
}

$("reloadAnnBtn").addEventListener("click", async () => {
  try {
    await loadAnnouncement();
    showToast("Đã tải lại thông báo.");
  } catch (err) {
    showToast(`Lỗi tải thông báo: ${err.message}`);
  }
});

$("saveAnnBtn").addEventListener("click", async () => {
  if (!firestoreDb || !currentAdminUser) return;
  const actionUrl = $("annActionUrl").value.trim();
  if (actionUrl && !actionUrl.startsWith("https://")) {
    showToast("Liên kết hành động chỉ chấp nhận địa chỉ https://.");
    return;
  }
  const title = $("annTitle").value.trim();
  const message = $("annMessage").value.trim();
  if ($("annEnabled").checked && (!title || !message)) {
    showToast("Khi bật thông báo, cần nhập đủ tiêu đề và nội dung.");
    return;
  }
  try {
    const payload = {
      enabled: $("annEnabled").checked,
      id: ($("annId").value.trim() || `notice-${Date.now()}`).slice(0, 64),
      type: $("annType").value || "info",
      title: title.slice(0, 120),
      message: message.slice(0, 1200),
      actionLabel: $("annActionLabel").value.trim().slice(0, 48),
      actionUrl: actionUrl.slice(0, 400),
      dismissible: $("annDismissible").checked,
      minVersionCode: Math.max(0, Number.parseInt($("annMinVc").value || "0", 10) || 0),
      maxVersionCode: Math.max(0, Number.parseInt($("annMaxVc").value || "0", 10) || 0),
      updatedByUid: currentAdminUser.uid,
      updatedAt: serverTimestamp()
    };
    await setDoc(doc(firestoreDb, "appConfig", "announcement"), payload);
    $("annId").value = payload.id;
    showToast("Đã lưu thông báo lên Firebase.");
  } catch (err) {
    showToast(`Không lưu được thông báo: ${err.message}`);
  }
});

/* ==========================================================================
   Module 2: Shared OpenRouter API (/appConfig/openrouter)
   ========================================================================== */
async function loadOpenRouterConfig() {
  if (!firestoreDb) return;
  const snap = await getDoc(doc(firestoreDb, "appConfig", "openrouter"));
  if (!snap.exists()) return;
  const d = snap.data();
  $("orEnabled").checked = Boolean(d.enabled);
  $("orKey").value = d.openRouterApiKey || "";
  $("orModel").value = d.defaultModel || "google/gemma-3-4b-it:free";
}

$("toggleOrKeyBtn").addEventListener("click", () => {
  const input = $("orKey");
  input.type = input.type === "password" ? "text" : "password";
});

$("saveOrBtn").addEventListener("click", async () => {
  if (!firestoreDb || !currentAdminUser) return;
  try {
    await setDoc(doc(firestoreDb, "appConfig", "openrouter"), {
      openRouterApiKey: $("orKey").value.trim().slice(0, 256),
      defaultModel: ($("orModel").value.trim() || "google/gemma-3-4b-it:free").slice(0, 128),
      enabled: $("orEnabled").checked,
      updatedByUid: currentAdminUser.uid,
      updatedAt: serverTimestamp()
    });
    setStatus("orStatus", "Đã lưu cấu hình OpenRouter lên Firebase.", "ok");
    showToast("Đã lưu cấu hình OpenRouter.");
  } catch (err) {
    setStatus("orStatus", `Không lưu được: ${err.message}`, "err");
  }
});

$("testOrBtn").addEventListener("click", async () => {
  const key = $("orKey").value.trim();
  if (!key) {
    setStatus("orStatus", "Hãy nhập khóa OpenRouter trước khi kiểm tra.", "err");
    return;
  }
  setStatus("orStatus", "Đang kiểm tra khóa với OpenRouter...");
  try {
    const res = await fetch("https://openrouter.ai/api/v1/auth/key", {
      headers: { Authorization: `Bearer ${key}` }
    });
    if (!res.ok) {
      setStatus("orStatus", `OpenRouter từ chối khóa (HTTP ${res.status}).`, "err");
      return;
    }
    const json = await res.json();
    const label = json?.data?.label || "Hợp lệ";
    setStatus("orStatus", `Khóa OpenRouter hoạt động tốt (${label}).`, "ok");
  } catch (err) {
    setStatus("orStatus", `Không kết nối được OpenRouter: ${err.message}`, "err");
  }
});

/* ==========================================================================
   Module 3: Remote App Controls (/appConfig/controls)
   ========================================================================== */
async function loadRemoteControls() {
  if (!firestoreDb) return;
  const snap = await getDoc(doc(firestoreDb, "appConfig", "controls"));
  if (!snap.exists()) return;
  const d = snap.data();
  $("ctrlAiEnabled").checked = d.aiEnabled !== false;
  $("ctrlCommunityEnabled").checked = d.communityEnabled !== false;
  $("ctrlMinVc").value = Number(d.minSupportedVersionCode || 0);
  $("ctrlRepo").value = d.defaultUpdateRepo || "snowgemm/LuminaKey";
  $("ctrlMaintMsg").value = d.maintenanceMessage || "";
}

$("reloadCtrlBtn").addEventListener("click", async () => {
  try {
    await loadRemoteControls();
    showToast("Đã tải lại điều khiển từ xa.");
  } catch (err) {
    showToast(`Lỗi tải điều khiển: ${err.message}`);
  }
});

$("saveCtrlBtn").addEventListener("click", async () => {
  if (!firestoreDb || !currentAdminUser) return;
  const repo = $("ctrlRepo").value.trim();
  if (repo && !REPO_SLUG_REGEX.test(repo)) {
    showToast("Kho GitHub cần đúng dạng tên-chủ/tên-kho.");
    return;
  }
  try {
    await setDoc(doc(firestoreDb, "appConfig", "controls"), {
      aiEnabled: $("ctrlAiEnabled").checked,
      communityEnabled: $("ctrlCommunityEnabled").checked,
      minSupportedVersionCode: Math.max(0, Number.parseInt($("ctrlMinVc").value || "0", 10) || 0),
      defaultUpdateRepo: repo.slice(0, 128),
      maintenanceMessage: $("ctrlMaintMsg").value.trim().slice(0, 500),
      updatedByUid: currentAdminUser.uid,
      updatedAt: serverTimestamp()
    });
    showToast("Đã lưu công tắc điều khiển ứng dụng.");
  } catch (err) {
    showToast(`Không lưu được: ${err.message}`);
  }
});

/* ==========================================================================
   Module 4: Community Users, Bans & Admins
   ========================================================================== */
async function banUser(uid, reason) {
  if (!firestoreDb || !currentAdminUser || !uid) return;
  await setDoc(doc(firestoreDb, "bannedUsers", uid), {
    reason: (reason || "Vi phạm quy định cộng đồng").slice(0, 200),
    bannedByUid: currentAdminUser.uid,
    bannedAt: serverTimestamp()
  });
  showToast(`Đã khóa UID ${uid}.`);
  await loadUsersAndBans();
}

async function unbanUser(uid) {
  if (!firestoreDb || !uid) return;
  await deleteDoc(doc(firestoreDb, "bannedUsers", uid));
  showToast(`Đã gỡ khóa UID ${uid}.`);
  await loadUsersAndBans();
}

async function loadUsersAndBans() {
  if (!firestoreDb) return;
  const [usersSnap, bansSnap, adminsSnap] = await Promise.all([
    getDocs(query(collection(firestoreDb, "communityUsers"), limit(50))),
    getDocs(query(collection(firestoreDb, "bannedUsers"), limit(50))),
    getDocs(query(collection(firestoreDb, "admins"), limit(20)))
  ]);

  const bannedMap = new Map();
  bansSnap.forEach((d) => bannedMap.set(d.id, d.data()));

  const usersList = $("usersList");
  clearElement(usersList);
  if (usersSnap.empty) {
    usersList.appendChild(makeEl("p", "muted", "Chưa có người dùng cộng đồng nào."));
  } else {
    usersSnap.forEach((docSnap) => {
      const data = docSnap.data();
      const uid = docSnap.id;
      const isBanned = bannedMap.has(uid);
      const item = makeEl("div", "list-item");
      const info = makeEl("div");
      info.appendChild(makeEl("strong", "", data.name || "Không tên"));
      info.appendChild(makeEl("div", "muted mono", uid));
      if (isBanned) {
        info.appendChild(makeEl("span", "pill pill-error", "Đang bị khóa"));
      }
      const actions = makeEl("div", "row");
      const btn = makeEl("button", isBanned ? "btn btn-ghost btn-sm" : "btn btn-danger btn-sm", isBanned ? "Gỡ khóa" : "Khóa");
      btn.type = "button";
      btn.addEventListener("click", async () => {
        try {
          if (isBanned) {
            await unbanUser(uid);
          } else {
            await banUser(uid, "Khóa từ bảng quản trị");
          }
        } catch (err) {
          showToast(`Thao tác thất bại: ${err.message}`);
        }
      });
      actions.appendChild(btn);
      item.append(info, actions);
      usersList.appendChild(item);
    });
  }

  const bannedList = $("bannedList");
  clearElement(bannedList);
  if (bansSnap.empty) {
    bannedList.appendChild(makeEl("p", "muted", "Không có tài khoản nào đang bị khóa."));
  } else {
    bansSnap.forEach((docSnap) => {
      const data = docSnap.data();
      const uid = docSnap.id;
      const item = makeEl("div", "list-item");
      const info = makeEl("div");
      info.appendChild(makeEl("div", "mono", uid));
      info.appendChild(makeEl("div", "muted", data.reason || "Không ghi lý do"));
      const unbanBtn = makeEl("button", "btn btn-ghost btn-sm", "Gỡ khóa");
      unbanBtn.type = "button";
      unbanBtn.addEventListener("click", () => unbanUser(uid).catch((e) => showToast(e.message)));
      item.append(info, unbanBtn);
      bannedList.appendChild(item);
    });
  }

  const adminsList = $("adminsList");
  clearElement(adminsList);
  adminsSnap.forEach((docSnap) => {
    const item = makeEl("div", "list-item");
    item.appendChild(makeEl("span", "mono", docSnap.id));
    item.appendChild(makeEl("span", "pill pill-celebration", "Admin"));
    adminsList.appendChild(item);
  });
}

$("reloadUsersBtn").addEventListener("click", () => loadUsersAndBans().catch((e) => showToast(e.message)));

$("manualBanBtn").addEventListener("click", async () => {
  const uid = $("banUidInput").value.trim();
  const reason = $("banReasonInput").value.trim();
  if (!uid) {
    showToast("Vui lòng nhập UID cần khóa.");
    return;
  }
  try {
    await banUser(uid, reason);
    $("banUidInput").value = "";
    $("banReasonInput").value = "";
  } catch (err) {
    showToast(`Không khóa được: ${err.message}`);
  }
});

/* ==========================================================================
   Module 5: Community Themes Moderation (/communityThemes, /communityPhotos)
   ========================================================================== */
function renderThemesList() {
  const list = $("themesList");
  clearElement(list);
  const onlyReported = $("onlyReportedToggle").checked;
  const rows = onlyReported ? cachedThemes.filter((t) => Number(t.reportsCount ?? t.reports ?? 0) > 0) : cachedThemes;

  if (rows.length === 0) {
    list.appendChild(makeEl("p", "muted", onlyReported ? "Không có chủ đề nào bị báo cáo." : "Chưa có chủ đề cộng đồng."));
    return;
  }

  rows.forEach((t) => {
    const reportsCount = Number(t.reportsCount ?? t.reports ?? 0);
    const likesCount = Number(t.likesCount ?? t.likes ?? 0);
    const downloadsCount = Number(t.downloadsCount ?? t.downloads ?? 0);
    const item = makeEl("div", "list-item");
    const info = makeEl("div");
    info.appendChild(makeEl("strong", "", t.name || t.id));
    info.appendChild(
      makeEl(
        "div",
        "muted",
        `Tác giả: ${t.authorName || "Ẩn danh"} | Thích: ${likesCount} | Tải: ${downloadsCount} | Báo cáo: ${reportsCount}`
      )
    );
    info.appendChild(makeEl("div", "muted mono", `id: ${t.id} | uid: ${t.authorUid || "?"}`));

    const actions = makeEl("div", "row");
    if (reportsCount > 0) {
      const clearRepBtn = makeEl("button", "btn btn-ghost btn-sm", "Xóa báo cáo");
      clearRepBtn.type = "button";
      clearRepBtn.addEventListener("click", async () => {
        try {
          await updateDoc(doc(firestoreDb, "communityThemes", t.id), { reportsCount: 0 });
          showToast("Đã đặt lại số báo cáo về 0.");
          await loadCommunityThemes();
        } catch (err) {
          showToast(`Lỗi: ${err.message}`);
        }
      });
      actions.appendChild(clearRepBtn);
    }

    const delBtn = makeEl("button", "btn btn-danger btn-sm", "Xóa chủ đề");
    delBtn.type = "button";
    delBtn.addEventListener("click", async () => {
      try {
        const photoParts = Number(t.photoParts || 0);
        for (let i = 0; i < photoParts; i += 1) {
          await deleteDoc(doc(firestoreDb, "communityPhotos", t.id, "parts", String(i))).catch(() => {});
        }
        await deleteDoc(doc(firestoreDb, "communityThemes", t.id));
        showToast(`Đã xóa chủ đề "${t.name || t.id}".`);
        await loadCommunityThemes();
      } catch (err) {
        showToast(`Không xóa được chủ đề: ${err.message}`);
      }
    });
    actions.appendChild(delBtn);

    if (t.authorUid) {
      const banAuthorBtn = makeEl("button", "btn btn-danger btn-sm", "Khóa tác giả");
      banAuthorBtn.type = "button";
      banAuthorBtn.addEventListener("click", () => {
        banUser(t.authorUid, `Khóa do chủ đề ${t.id}`).catch((e) => showToast(e.message));
      });
      actions.appendChild(banAuthorBtn);
    }

    item.append(info, actions);
    list.appendChild(item);
  });
}

async function loadCommunityThemes() {
  if (!firestoreDb) return;
  const snap = await getDocs(
    query(collection(firestoreDb, "communityThemes"), orderBy("createdAt", "desc"), limit(40))
  );
  cachedThemes = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
  renderThemesList();
}

$("onlyReportedToggle").addEventListener("change", renderThemesList);
$("reloadThemesBtn").addEventListener("click", () => loadCommunityThemes().catch((e) => showToast(e.message)));

/* ==========================================================================
   Module 6: GitHub Releases Viewer
   ========================================================================== */
async function loadGitHubReleases() {
  const list = $("releasesList");
  clearElement(list);
  const slug = $("releaseRepoInput").value.trim();
  if (!REPO_SLUG_REGEX.test(slug)) {
    list.appendChild(makeEl("p", "muted", "Kho GitHub không đúng định dạng tên-chủ/tên-kho."));
    return;
  }
  list.appendChild(makeEl("p", "muted", "Đang tải danh sách bản phát hành..."));
  try {
    const res = await fetch(`https://api.github.com/repos/${slug}/releases?per_page=10`, {
      headers: { Accept: "application/vnd.github+json" }
    });
    clearElement(list);
    if (!res.ok) {
      list.appendChild(makeEl("p", "muted", `GitHub trả về mã lỗi ${res.status}.`));
      return;
    }
    const releases = await res.json();
    if (!Array.isArray(releases) || releases.length === 0) {
      list.appendChild(makeEl("p", "muted", "Chưa có bản phát hành nào."));
      return;
    }
    releases.forEach((rel) => {
      const item = makeEl("div", "list-item");
      const info = makeEl("div");
      const head = makeEl("div", "row");
      head.appendChild(makeEl("strong", "", rel.name || rel.tag_name));
      head.appendChild(makeEl("span", "pill pill-info mono", rel.tag_name || ""));
      if (rel.prerelease) {
        head.appendChild(makeEl("span", "pill pill-warning", "Thử nghiệm"));
      }
      info.appendChild(head);

      const apk = Array.isArray(rel.assets) ? rel.assets.find((a) => String(a.name || "").endsWith(".apk")) : null;
      const metaParts = [String(rel.published_at || "").slice(0, 10)];
      if (apk) {
        metaParts.push(`${(Number(apk.size || 0) / (1024 * 1024)).toFixed(1)} MB`);
        metaParts.push(`${apk.download_count || 0} lượt tải APK`);
      }
      info.appendChild(makeEl("div", "muted", metaParts.filter(Boolean).join(" | ")));

      const bodyPreview = String(rel.body || "").trim().slice(0, 260);
      if (bodyPreview) {
        const pre = makeEl("div", "muted", bodyPreview);
        pre.style.whiteSpace = "pre-wrap";
        pre.style.marginTop = "6px";
        info.appendChild(pre);
      }

      const actions = makeEl("div", "row");
      if (typeof rel.html_url === "string" && rel.html_url.startsWith("https://")) {
        const link = makeEl("a", "btn btn-ghost btn-sm", "Mở trên GitHub");
        link.href = rel.html_url;
        link.target = "_blank";
        link.rel = "noopener noreferrer";
        actions.appendChild(link);
      }
      item.append(info, actions);
      list.appendChild(item);
    });
  } catch (err) {
    clearElement(list);
    list.appendChild(makeEl("p", "muted", `Không tải được từ GitHub: ${err.message}`));
  }
}

$("reloadReleasesBtn").addEventListener("click", loadGitHubReleases);

async function loadAllDashboardData() {
  await Promise.allSettled([
    loadAnnouncement(),
    loadOpenRouterConfig(),
    loadRemoteControls(),
    loadUsersAndBans(),
    loadCommunityThemes(),
    loadGitHubReleases()
  ]);
}

async function onGateUnlocked() {
  showView("auth");
  const saved = loadSavedFirebaseConfig();
  if (saved) {
    populateFirebaseConfigForm(saved);
    await connectFirebase(saved);
  }
}

/* ==========================================================================
   Boot
   ========================================================================== */
if (safeStorageGet(sessionStorage, GATE_SESSION_KEY) === "1") {
  onGateUnlocked();
} else {
  showView("gate");
}
