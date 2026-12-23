// ---------------------------------------------------------------
// Iron Forge — shared authentication helpers
// Used by login.html, register.html, account.html, admin.html, and
// index.html (for showing Login vs Account in the nav).
// Uses API_BASE from config.js.
// ---------------------------------------------------------------

const TOKEN_KEY = "ironforge_token";
const USER_KEY = "ironforge_user"; // cached { name, email, role } for quick display

// Escapes text before it goes into an innerHTML template, so names/messages that
// contain HTML can't run as code.
function esc(value) {
  return String(value ?? "").replace(/[&<>"']/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
}

function saveSession(token, user) {
  localStorage.setItem(TOKEN_KEY, token);
  localStorage.setItem(USER_KEY, JSON.stringify(user));
}

function getToken() {
  return localStorage.getItem(TOKEN_KEY);
}

function getStoredUser() {
  const raw = localStorage.getItem(USER_KEY);
  return raw ? JSON.parse(raw) : null;
}

function logout() {
  localStorage.removeItem(TOKEN_KEY);
  localStorage.removeItem(USER_KEY);
  window.location.href = "index.html";
}

function isLoggedIn() {
  return !!getToken();
}

// Attaches the Authorization header automatically for authenticated requests.
async function authFetch(path, options = {}) {
  const token = getToken();
  const headers = {
    "Content-Type": "application/json",
    ...(options.headers || {}),
    ...(token ? { Authorization: `Bearer ${token}` } : {})
  };
  return fetch(`${API_BASE}${path}`, { ...options, headers });
}

// ---------- session (booking) helpers, shared by the nav badge and notifications.html ----------

// Turns a booking's date ("2026-09-07") and time ("14:30") into a local Date, or null if invalid.
function bookingStart(b) {
  const d = /^(\d{4})-(\d{2})-(\d{2})$/.exec((b && b.preferredDate) || "");
  const t = /^(\d{1,2}):(\d{2})/.exec((b && b.preferredTime) || "");
  if (!d || !t) return null;
  return new Date(Number(d[1]), Number(d[2]) - 1, Number(d[3]), Number(t[1]), Number(t[2]));
}

// "in 3 hours 10 min", "in 2 days 4 h", "Starting now" ...
function describeWhen(ms) {
  const mins = Math.floor(ms / 60000);
  if (mins < 1) return "Starting now";
  if (mins < 60) return "in " + mins + (mins === 1 ? " minute" : " minutes");
  const hours = Math.floor(mins / 60);
  if (hours < 24) {
    const m = mins % 60;
    return "in " + hours + (hours === 1 ? " hour" : " hours") + (m ? " " + m + " min" : "");
  }
  const days = Math.floor(hours / 24);
  const h = hours % 24;
  return "in " + days + (days === 1 ? " day" : " days") + (days < 7 && h ? " " + h + " h" : "");
}

// Builds an .ics calendar file for one booking (assumes a 60-minute session).
function buildIcs(b, start) {
  const pad = (n) => String(n).padStart(2, "0");
  const local = (d) => d.getFullYear() + pad(d.getMonth() + 1) + pad(d.getDate()) + "T" + pad(d.getHours()) + pad(d.getMinutes()) + "00";
  const icsText = (v) => String(v).replace(/\\/g, "\\\\").replace(/[,;]/g, (c) => "\\" + c).replace(/\r?\n/g, "\\n");
  const end = new Date(start.getTime() + 60 * 60000);
  const stamp = new Date().toISOString().replace(/[-:]/g, "").split(".")[0] + "Z";
  return [
    "BEGIN:VCALENDAR",
    "VERSION:2.0",
    "PRODID:-//Iron Forge//Free Trial//EN",
    "BEGIN:VEVENT",
    "UID:ironforge-booking-" + b.id + "@ironforge",
    "DTSTAMP:" + stamp,
    "DTSTART:" + local(start),
    "DTEND:" + local(end),
    "SUMMARY:" + icsText("Iron Forge free trial session"),
    "DESCRIPTION:" + icsText("Goal: " + (b.fitnessGoal || "General session")),
    "LOCATION:" + icsText("Iron Forge Gym, 12 MG Road, Ghaziabad, Uttar Pradesh"),
    "END:VEVENT",
    "END:VCALENDAR"
  ].join("\r\n");
}

// Shows how many upcoming sessions the member has on the nav bell.
async function updateNotifBadge() {
  const badge = document.getElementById("notifBadge");
  const link = document.getElementById("notifLink");
  if (!badge || !link) return;
  try {
    const res = await authFetch("/me/bookings");
    if (!res.ok) return;
    const now = Date.now();
    const upcoming = (await res.json()).filter((b) => {
      const t = bookingStart(b);
      return t && t.getTime() > now;
    }).length;
    if (upcoming > 0) {
      badge.textContent = String(upcoming);
      badge.hidden = false;
      link.title = upcoming + (upcoming === 1 ? " upcoming session" : " upcoming sessions");
    }
  } catch (e) {
    // The bell is a nicety - ignore network errors.
  }
}

// Swaps the nav's auth links between "Login/Register" and "My Account/Logout".
// Call this on every page that includes the shared nav.
function renderAuthNav() {
  const slot = document.getElementById("authNavSlot");
  if (!slot) return;

  if (isLoggedIn()) {
    const user = getStoredUser();
    const adminLink = user && user.role === "ADMIN" ? `<a href="admin.html">Admin</a>` : "";
    slot.innerHTML = `
      ${adminLink}
      <a href="ai-coach.html">AI Coach</a>
      <a href="notifications.html" class="notif-link" id="notifLink" aria-label="Notifications">
        <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M18 8a6 6 0 0 0-12 0c0 7-3 9-3 9h18s-3-2-3-9"/><path d="M13.7 21a2 2 0 0 1-3.4 0"/></svg>
        <span class="notif-text">Notifications</span>
        <span class="notif-badge" id="notifBadge" hidden></span>
      </a>
      <a href="account.html">${esc(user ? user.name.split(" ")[0] : "Account")}</a>
      <a href="#" id="logoutLink" class="nav-cta">Log Out</a>
    `;
    document.getElementById("logoutLink").addEventListener("click", (e) => {
      e.preventDefault();
      logout();
    });
    if (!document.querySelector('link[href$="notifications.css"]')) {
      const css = document.createElement("link");
      css.rel = "stylesheet";
      css.href = "notifications.css";
      document.head.appendChild(css);
    }
    updateNotifBadge();
  } else {
    slot.innerHTML = `
      <a href="login.html">Log In</a>
      <a href="register.html" class="nav-cta">Sign Up</a>
    `;
  }
}

document.addEventListener("DOMContentLoaded", renderAuthNav);
