(() => {
  const API = "/api/faculty";
  const LOGIN_URL = "/login.html";

  const $ = (id) => document.getElementById(id);
  const list = $("requestList");
  const empty = $("emptyState");
  const dialog = $("withdrawDialog");

  let status = "";
  let mine = [];
  let withdrawingId = null;

  async function api(path, options = {}) {
    const res = await fetch(API + path, {
      credentials: "same-origin",
      ...options,
      headers: { "Content-Type": "application/json", ...(options.headers || {}) },
    });
    if (res.status === 401 || res.status === 403) {
      window.location.href = LOGIN_URL;
      throw new Error("Please sign in again.");
    }
    if (!res.ok) {
      let msg = "Something went wrong. Try again.";
      try { msg = (await res.json()).message || msg; } catch (_) {}
      throw new Error(msg);
    }
    return res.json();
  }

  const esc = (s) => String(s ?? "").replace(/[&<>"']/g, (c) =>
    ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));

  const fmt = (iso) => iso
    ? new Date(iso).toLocaleDateString(undefined, { year: "numeric", month: "short", day: "numeric" })
    : "";

  // date-only values ("2026-12-20"): add a time so the browser doesn't shift the day
  const fmtDate = (d) => d
    ? new Date(d + "T00:00:00").toLocaleDateString(undefined, { weekday: "short", year: "numeric", month: "short", day: "numeric" })
    : "";

  const todayStr = () => {
    const d = new Date();
    return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}-${String(d.getDate()).padStart(2, "0")}`;
  };

  function toast(message, isError = false) {
    const t = $("toast");
    t.textContent = message;
    t.className = "toast" + (isError ? " error" : "");
    t.hidden = false;
    clearTimeout(toast.timer);
    toast.timer = setTimeout(() => (t.hidden = true), 3500);
  }

  /* ---------- Loading ---------- */
  async function loadProfile() {
    const p = await api("/profile");
    $("welcomeName").textContent = p.fullName;
  }

  async function loadStats() {
    const s = await api("/stats");
    $("statPending").textContent = s.pending;
    $("statApproved").textContent = s.approved;
    $("statRejected").textContent = s.rejected;
  }

  async function loadRequests() {
    try {
      mine = await api("/requests" + (status ? "?status=" + status : ""));
      render();
    } catch (e) { toast(e.message, true); }
  }

  /* ---------- Rendering ---------- */
  function render() {
    list.innerHTML = mine.map(rowHtml).join("");
    empty.hidden = mine.length > 0;
    if (!mine.length) {
      empty.innerHTML = status
        ? `<strong>Nothing here yet</strong>You have no ${status.toLowerCase()} posts.`
        : "<strong>No posts yet</strong>Use the form to share an event or a found item.";
    }
  }

  function rowHtml(r) {
    const label = r.status.charAt(0) + r.status.slice(1).toLowerCase();
    const isEvent = r.requestType === "Upcoming event";
    const reviewed = r.reviewedAt ? ` &middot; ${label} ${fmt(r.reviewedAt)}` : "";
    const note = r.status === "REJECTED" && r.rejectionReason
      ? `<p class="request-note"><strong>Reason:</strong> ${esc(r.rejectionReason)}</p>` : "";
    const action = r.status === "PENDING"
      ? `<button class="btn btn-reject btn-small" data-id="${r.id}">Withdraw</button>` : "";

    return `<li class="request">
      <div>
        <p class="request-title"><span class="badge badge-type">${esc(r.requestType)}</span>${esc(r.title)}
          <span class="badge badge-${r.status}">${label}</span></p>
        <p class="request-meta">${isEvent ? "Event date" : "Found on"} ${fmtDate(r.eventDate)} &middot; ${esc(r.location)}</p>
        <p class="request-meta">Submitted ${fmt(r.submittedAt)}${reviewed}</p>
        <p class="request-details">${esc(r.details)}</p>
        ${note}
      </div>
      ${action}
    </li>`;
  }

  /* ---------- New post form ---------- */
  const form = $("postForm");
  const F = {
    type: { el: $("postType"), err: $("typeError") },
    title: { el: $("title"), err: $("titleError") },
    date: { el: $("postDate"), err: $("dateError") },
    location: { el: $("location"), err: $("locationError") },
    details: { el: $("details"), err: $("detailsError") },
  };

  // Labels and date limits change with the post type
  function applyType() {
    const t = F.type.el.value;
    const date = F.date.el;
    date.removeAttribute("min");
    date.removeAttribute("max");

    if (t === "Upcoming event") {
      $("dateLabel").textContent = "Event date";
      $("locationLabel").textContent = "Venue";
      F.location.el.placeholder = "e.g. Gymnasium, Room 301";
      F.title.el.placeholder = "e.g. Science Fair 2026";
      F.details.el.placeholder = "What is it, who can come, and what time does it start?";
      date.min = todayStr();
    } else if (t === "Found item") {
      $("dateLabel").textContent = "Date found";
      $("locationLabel").textContent = "Where it can be claimed";
      F.location.el.placeholder = "e.g. Security office, Main Building";
      F.title.el.placeholder = "e.g. Black umbrella found in Room 204";
      F.details.el.placeholder = "Describe the item. Leave out one detail so the owner has to identify it.";
      date.max = todayStr();
    } else {
      $("dateLabel").textContent = "Date";
      $("locationLabel").textContent = "Location";
      F.location.el.placeholder = "Choose a post type first";
      F.title.el.placeholder = "Short headline for the board";
      F.details.el.placeholder = "Add the details people need";
    }
  }
  F.type.el.addEventListener("change", applyType);

  function setError(f, msg) {
    f.err.textContent = msg;
    f.el.closest(".form-group").classList.toggle("has-error", !!msg);
  }

  function validate() {
    const type = F.type.el.value;
    const title = F.title.el.value.trim();
    const date = F.date.el.value;
    const location = F.location.el.value.trim();
    const details = F.details.el.value.trim();

    let dateMsg = "";
    if (!date) dateMsg = "Pick a date.";
    else if (type === "Upcoming event" && date < todayStr()) dateMsg = "The event date can't be in the past.";
    else if (type === "Found item" && date > todayStr()) dateMsg = "The date found can't be in the future.";

    setError(F.type, type ? "" : "Choose what you're posting.");
    setError(F.title, title.length >= 3 ? "" : "Enter a title (at least 3 characters).");
    setError(F.date, dateMsg);
    setError(F.location, location.length >= 3 ? "" : "Enter a location (at least 3 characters).");
    setError(F.details, details.length >= 10 ? "" : "Add a few more details (at least 10 characters).");

    const ok = type && title.length >= 3 && !dateMsg && location.length >= 3 && details.length >= 10;
    return ok ? { requestType: type, title, eventDate: date, location, details } : null;
  }

  F.details.el.addEventListener("input", (e) => {
    $("detailsCount").textContent = `${e.target.value.length} / 1000`;
  });

  form.addEventListener("submit", async (e) => {
    e.preventDefault();
    const msg = $("formMessage");
    msg.textContent = "";
    msg.className = "form-message";

    const payload = validate();
    if (!payload) return;

    const btn = $("submitBtn");
    btn.disabled = true;
    btn.textContent = "Submitting...";
    try {
      await api("/requests", { method: "POST", body: JSON.stringify(payload) });
      form.reset();
      applyType();
      $("detailsCount").textContent = "0 / 1000";
      toast("Post submitted. It will appear on the board once an admin approves it.");
      await Promise.all([loadRequests(), loadStats()]);
    } catch (err) {
      msg.textContent = err.message;
      msg.className = "form-message error";
    } finally {
      btn.disabled = false;
      btn.textContent = "Submit for approval";
    }
  });

  /* ---------- Withdraw ---------- */
  list.addEventListener("click", (e) => {
    const btn = e.target.closest("button[data-id]");
    if (!btn) return;
    const r = mine.find((x) => String(x.id) === btn.dataset.id);
    withdrawingId = btn.dataset.id;
    $("withdrawTarget").textContent = r ? r.title : "";
    dialog.showModal();
  });

  $("withdrawCancel").addEventListener("click", () => dialog.close());
  $("withdrawConfirm").addEventListener("click", async () => {
    dialog.close();
    try {
      await api("/requests/" + withdrawingId, { method: "DELETE" });
      toast("Post withdrawn.");
    } catch (err) {
      toast(err.message, true);
    }
    await Promise.all([loadRequests(), loadStats()]);
  });

  /* ---------- Tabs & sign out ---------- */
  document.querySelectorAll(".tab").forEach((tab) =>
    tab.addEventListener("click", () => {
      document.querySelectorAll(".tab").forEach((t) => t.classList.toggle("active", t === tab));
      status = tab.dataset.status;
      loadRequests();
    }));

  $("signOut").addEventListener("click", async () => {
    try { await fetch("/api/auth/logout", { method: "POST", credentials: "same-origin" }); } catch (_) {}
    window.location.href = LOGIN_URL;
  });

  loadProfile().catch((e) => toast(e.message, true));
  loadStats().catch((e) => toast(e.message, true));
  loadRequests();
})();