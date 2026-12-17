(() => {
  const API = "/api/student";
  const LOGIN_URL = "/login.html";

  const $ = (id) => document.getElementById(id);

  const state = { equipment: [], events: [], found: [] };

  // Set when the browser's session belongs to a different account
  let halted = false;

  function showSessionNotice() {
    if (document.getElementById("sessionNotice")) return;
    const n = document.createElement("div");
    n.id = "sessionNotice";
    n.className = "notice";
    n.setAttribute("role", "alert");
    n.innerHTML = "This browser is signed in with a different account, so this page can't load. " +
      "Use a separate browser or a private window for each account, or " +
      '<a href="' + LOGIN_URL + '">sign in again</a>.';
    document.querySelector("main").prepend(n);
  }

  async function api(path) {
    const res = await fetch(API + path, { credentials: "same-origin" });
    if (res.status === 401) {
      window.location.href = LOGIN_URL;
      throw new Error("Please sign in again.");
    }
    if (res.status === 403) {
      // Signed in, but as a different kind of account (the browser shares one session)
      halted = true;
      showSessionNotice();
      throw new Error("This page needs a different account.");
    }
    if (!res.ok) throw new Error("Could not load this section. Try refreshing the page.");
    return res.json();
  }

  const esc = (s) => String(s ?? "").replace(/[&<>"']/g, (c) =>
    ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));

  // Date-only values ("2026-12-20"): add a time so the browser doesn't shift the day
  const toDate = (d) => new Date(d + "T00:00:00");
  const fmtDate = (d) => toDate(d).toLocaleDateString(undefined,
    { weekday: "short", year: "numeric", month: "short", day: "numeric" });

  function daysFromToday(d) {
    const now = new Date();
    const today = new Date(now.getFullYear(), now.getMonth(), now.getDate());
    return Math.round((toDate(d) - today) / 86400000);
  }

  function toast(message) {
    const t = $("toast");
    t.textContent = message;
    t.hidden = false;
    clearTimeout(toast.timer);
    toast.timer = setTimeout(() => (t.hidden = true), 4000);
  }

  const matches = (q, ...fields) =>
    !q || fields.some((f) => (f || "").toLowerCase().includes(q));

  /* ---------- Equipment ---------- */
  function renderEquipment() {
    const q = $("equipmentSearch").value.trim().toLowerCase();
    const cat = $("equipmentCategory").value;
    const onlyAvailable = $("availableOnly").checked;

    const rows = state.equipment.filter((e) =>
      matches(q, e.name, e.category, e.location) &&
      (!cat || e.category === cat) &&
      (!onlyAvailable || e.status === "Available"));

    $("equipmentList").innerHTML = rows.map((e) => {
      const cls = e.status === "Available" ? "ok" : e.status === "Under maintenance" ? "warn" : "bad";
      const lendable = e.status !== "Under maintenance";
      const pct = e.total ? Math.round((e.available / e.total) * 100) : 0;
      const low = e.available > 0 && pct <= 30 ? " low" : "";
      const count = !lendable
        ? "Not lendable right now"
        : `<strong>${e.available}</strong> of ${e.total} available`;

      return `<li class="eq-card">
        <div class="eq-top"><h3>${esc(e.name)}</h3><span class="badge badge-${cls}">${esc(e.status)}</span></div>
        <p class="eq-meta">${esc(e.category)} &middot; ${esc(e.location)}</p>
        <p class="eq-count">${count}</p>
        <div class="meter${low}" aria-hidden="true"><span style="width:${lendable ? pct : 0}%"></span></div>
        ${e.notes ? `<p class="eq-note">${esc(e.notes)}</p>` : ""}
      </li>`;
    }).join("");

    showEmpty("equipmentEmpty", rows.length === 0,
      state.equipment.length === 0
        ? ["No equipment listed", "Check back soon."]
        : ["No matching equipment", "Try a different search or clear the filters."]);
  }

  function fillCategories() {
    const cats = [...new Set(state.equipment.map((e) => e.category).filter(Boolean))].sort();
    $("equipmentCategory").innerHTML =
      `<option value="">All categories</option>` +
      cats.map((c) => `<option value="${esc(c)}">${esc(c)}</option>`).join("");
  }

  /* ---------- Events ---------- */
  function renderEvents() {
    const q = $("eventSearch").value.trim().toLowerCase();
    const rows = state.events.filter((e) => matches(q, e.title, e.details, e.location, e.postedBy));

    $("eventList").innerHTML = rows.map((e) => {
      const d = toDate(e.date);
      const n = daysFromToday(e.date);
      const when = n === 0 ? "Today" : n === 1 ? "Tomorrow" : `In ${n} days`;
      return `<li class="event">
        <div class="date-block" aria-hidden="true">
          <span class="day">${d.getDate()}</span>
          <span class="mon">${d.toLocaleDateString(undefined, { month: "short" })}</span>
        </div>
        <div>
          <p class="item-title">${esc(e.title)}<span class="badge badge-info">${when}</span></p>
          <p class="item-meta">${fmtDate(e.date)} &middot; ${esc(e.location)}</p>
          <p class="item-details">${esc(e.details)}</p>
          <p class="item-meta">Posted by ${esc(e.postedBy)}</p>
        </div>
      </li>`;
    }).join("");

    showEmpty("eventEmpty", rows.length === 0,
      state.events.length === 0
        ? ["No upcoming events", "New events will show up here once they're announced."]
        : ["No matching events", "Try a different search."]);
  }

  /* ---------- Found items ---------- */
  function renderFound() {
    const q = $("foundSearch").value.trim().toLowerCase();
    const rows = state.found.filter((f) => matches(q, f.title, f.details, f.claimAt));

    $("foundList").innerHTML = rows.map((f) => {
      const n = -daysFromToday(f.dateFound);
      const ago = n <= 0 ? "today" : n === 1 ? "yesterday" : `${n} days ago`;
      return `<li class="found">
        <p class="item-title">${esc(f.title)}</p>
        <p class="item-meta">Found ${ago} &middot; ${fmtDate(f.dateFound)}</p>
        <p class="item-details">${esc(f.details)}</p>
        <p class="claim">Claim it at: ${esc(f.claimAt)}</p>
      </li>`;
    }).join("");

    showEmpty("foundEmpty", rows.length === 0,
      state.found.length === 0
        ? ["Nothing has been turned in recently", "Check again later. New found items appear here."]
        : ["No matches", "Try a simpler word, like the type of item or its color."]);
  }

  function showEmpty(id, show, [title, text]) {
    const el = $(id);
    el.hidden = !show;
    if (show) el.innerHTML = `<strong>${title}</strong>${text}`;
  }

  /* ---------- Stats ---------- */
  function renderStats() {
    $("statEquipment").textContent = state.equipment.filter((e) => e.status === "Available").length;
    $("statEvents").textContent = state.events.length;
    $("statFound").textContent = state.found.length;
  }

  /* ---------- Tabs ---------- */
  document.querySelectorAll(".tab").forEach((tab) =>
    tab.addEventListener("click", () => {
      document.querySelectorAll(".tab").forEach((t) => {
        const active = t === tab;
        t.classList.toggle("active", active);
        t.setAttribute("aria-selected", active);
        $("panel-" + t.dataset.tab).hidden = !active;
      });
    }));

  $("equipmentSearch").addEventListener("input", renderEquipment);
  $("equipmentCategory").addEventListener("change", renderEquipment);
  $("availableOnly").addEventListener("change", renderEquipment);
  $("eventSearch").addEventListener("input", renderEvents);
  $("foundSearch").addEventListener("input", renderFound);

  $("signOut").addEventListener("click", async () => {
    try { await fetch("/api/auth/logout", { method: "POST", credentials: "same-origin" }); } catch (_) {}
    window.location.href = LOGIN_URL;
  });

  /* ---------- Load everything ---------- */
  async function load(path, key, render) {
    try {
      state[key] = await api(path);
    } catch (e) {
      toast(e.message);
    }
    render();
  }

  api("/profile").then((p) => ($("welcomeName").textContent = p.username)).catch(() => {});

  Promise.all([
    load("/equipment", "equipment", () => { fillCategories(); renderEquipment(); }),
    load("/events", "events", renderEvents),
    load("/found-items", "found", renderFound),
  ]).then(renderStats);
})();