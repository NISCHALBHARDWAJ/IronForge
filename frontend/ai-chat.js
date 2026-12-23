// ---------------------------------------------------------------
// Iron Forge — floating AI assistant widget
// Add  <script src="ai-chat.js"></script>  before </body> on any page
// (config.js must load first so API_BASE is defined).
// Messages are always rendered with textContent, never innerHTML,
// so model output can never inject markup into the page.
// ---------------------------------------------------------------
(function () {
  if (document.getElementById("aiChatRoot")) return;

  const BASE = typeof API_BASE !== "undefined" ? API_BASE : "http://localhost:8080/api";
  const SUGGESTIONS = ["Which plan suits a beginner?", "Who are your trainers?", "How do I book a free trial?"];
  const history = [];
  let greeted = false;
  let busy = false;

  if (!document.querySelector('link[href$="ai.css"]')) {
    const css = document.createElement("link");
    css.rel = "stylesheet";
    css.href = "ai.css";
    document.head.appendChild(css);
  }

  const root = document.createElement("div");
  root.id = "aiChatRoot";
  root.innerHTML = `
    <button type="button" class="ai-fab" id="aiFab" aria-label="Open Iron Forge assistant" aria-expanded="false" aria-controls="aiPanel">
      <svg width="26" height="26" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M21 12a8 8 0 0 1-11.6 7.1L4 20l1-4.6A8 8 0 1 1 21 12z"/></svg>
    </button>
    <section class="ai-panel" id="aiPanel" role="dialog" aria-label="Iron Forge assistant" hidden>
      <header class="ai-head">
        <div><strong>Forge Assistant</strong><span class="ai-badge" id="aiBadge">…</span></div>
        <button type="button" class="ai-close" id="aiClose" aria-label="Close assistant">&times;</button>
      </header>
      <div class="ai-log" id="aiLog" role="log" aria-live="polite"></div>
      <div class="ai-chips" id="aiChips"></div>
      <form class="ai-form" id="aiForm" autocomplete="off">
        <input type="text" id="aiInput" maxlength="500" placeholder="Ask about plans, trainers, workouts…" aria-label="Your message">
        <button type="submit" class="ai-send" id="aiSend">Send</button>
      </form>
      <p class="ai-foot">General fitness information, not medical advice.</p>
    </section>`;
  document.body.appendChild(root);

  const $ = (id) => document.getElementById(id);
  const fab = $("aiFab");
  const panel = $("aiPanel");
  const logEl = $("aiLog");
  const input = $("aiInput");

  function addMessage(role, text) {
    const div = document.createElement("div");
    div.className = "ai-msg " + (role === "user" ? "ai-user" : "ai-bot");
    div.textContent = text;
    logEl.appendChild(div);
    logEl.scrollTop = logEl.scrollHeight;
    return div;
  }

  function renderChips() {
    const box = $("aiChips");
    SUGGESTIONS.forEach((text) => {
      const b = document.createElement("button");
      b.type = "button";
      b.className = "ai-chip";
      b.textContent = text;
      b.addEventListener("click", () => send(text));
      box.appendChild(b);
    });
  }

  async function loadStatus() {
    const badge = $("aiBadge");
    try {
      const res = await fetch(BASE + "/ai/status");
      const d = await res.json();
      badge.textContent = d.llmAvailable ? "Smart mode" : "Basic mode";
      badge.title = d.llmAvailable
        ? "Answers are written by a local language model (" + d.model + ")"
        : "Answers come from the gym's own data";
    } catch (e) {
      badge.textContent = "Offline";
    }
  }

  function setOpen(open) {
    panel.hidden = !open;
    fab.setAttribute("aria-expanded", String(open));
    if (open) {
      if (!greeted) {
        greeted = true;
        addMessage("bot", "Hi! I'm the Iron Forge assistant. Ask me about membership plans, trainers, programs or booking a free trial.");
        renderChips();
        loadStatus();
      }
      input.focus();
    } else {
      fab.focus();
    }
  }

  async function send(text) {
    text = (text || "").trim();
    if (!text || busy) return;
    busy = true;
    $("aiSend").disabled = true;
    $("aiChips").hidden = true;

    addMessage("user", text);
    history.push({ role: "user", content: text.slice(0, 500) });
    input.value = "";

    const pending = addMessage("bot", "Thinking…");
    pending.classList.add("ai-pending");

    try {
      const res = await fetch(BASE + "/ai/chat", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ messages: history.slice(-8) })
      });
      if (res.status === 429) throw new Error("You're sending messages quickly. Please wait a moment and try again.");
      if (!res.ok) throw new Error("Sorry, I couldn't answer that. Please try again.");

      const data = await res.json();
      pending.textContent = data.reply;
      history.push({ role: "assistant", content: String(data.reply).slice(0, 700) });
      $("aiBadge").textContent = data.mode === "llm" ? "Smart mode" : "Basic mode";
    } catch (err) {
      history.pop(); // drop the unanswered question so the history stays consistent
      pending.textContent = err instanceof TypeError
        ? "I can't reach the server right now. Make sure the backend is running."
        : err.message;
    } finally {
      pending.classList.remove("ai-pending");
      logEl.scrollTop = logEl.scrollHeight;
      busy = false;
      $("aiSend").disabled = false;
      input.focus();
    }
  }

  fab.addEventListener("click", () => setOpen(panel.hidden));
  $("aiClose").addEventListener("click", () => setOpen(false));
  panel.addEventListener("keydown", (e) => { if (e.key === "Escape") setOpen(false); });
  $("aiForm").addEventListener("submit", (e) => { e.preventDefault(); send(input.value); });
})();
