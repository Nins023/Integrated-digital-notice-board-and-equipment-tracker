(() => {
  const API = "/api/admin";
  const LOGIN_URL = "/login.html"; // change to your login page

  const $ = (id) => document.getElementById(id);
  const list = $("requestList");
  const empty = $("emptyState");
  const dialog = $("rejectDialog");

  let status = "PENDING";
  let all = [];
  let rejectingId = null;

  // Works with Spring Security CSRF cookies if you have them enabled
  function csrfHeaders() {
    const m = document.cookie.match(/XSRF-TOKEN=([^;]+)/);
    return m ? { "X-XSRF-TOKEN": decodeURIComponent(m[1]) } : {};
  }

  async function api(path, options = {}) {
    const res = await fetch(API + path, {
      credentials: "same-origin",
      ...options,
      headers: { "Content-Type": "application/json", ...csrfHeaders(), ...(options.headers || {}) },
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

  const fmtDate = (d) => d
    ? new Date(d + "T00:00:00").toLocaleDateString(undefined, { weekday: "short", year: "numeric", month: "short", day: "numeric" })
    : "";

  const fmt = (iso) => iso
    ? new Date(iso).toLocaleDateString(undefined, { year: "numeric", month: "short", day: "numeric" })
    : "";

  function toast(message, isError = false) {
    const t = $("toast");
    t.textContent = message;
    t.className = "toast" + (isError ? " error" : "");
    t.hidden = false;
    clearTimeout(toast.timer);
    toast.timer = setTimeout(() => (t.hidden = true), 3500);
  }

  async function loadStats() {
    const s = await api("/stats");
    $("statPending").textContent = s.pending;
    $("statApproved").textContent = s.approved;
    $("statRejected").textContent = s.rejected;
  }

  async function loadRequests() {
    try {
      all = await api("/requests?status=" + status);
      render();
    } catch (e) { toast(e.message, true); }
  }

  function render() {
    const q = $("search").value.trim().toLowerCase();
    const rows = all.filter((r) =>
      !q || [r.facultyName, r.department, r.title, r.requestType]
        .some((v) => (v || "").toLowerCase().includes(q)));

    list.innerHTML = rows.map(rowHtml).join("");
    empty.hidden = rows.length > 0;
    if (!rows.length) {
      empty.innerHTML = q
        ? "<strong>No matches</strong>Try a different name, department or title."
        : status === "PENDING"
          ? "<strong>No pending requests</strong>New faculty requests will show up here."
          : `<strong>Nothing here yet</strong>No ${status.toLowerCase()} requests.`;
    }
  }

  function rowHtml(r) {
    const actions = r.status === "PENDING"
      ? `<div class="request-actions">
           <button class="btn btn-approve" data-action="approve" data-id="${r.id}">Approve</button>
           <button class="btn btn-reject" data-action="reject" data-id="${r.id}">Reject</button>
         </div>`
      : "";
    const reviewed = r.reviewedAt
      ? ` &middot; ${r.status === "APPROVED" ? "Approved" : "Rejected"} ${fmt(r.reviewedAt)} by ${esc(r.reviewedBy)}`
      : "";
    const note = r.rejectionReason ? `<p class="request-note">${esc(r.rejectionReason)}</p>` : "";

    return `<li class="request">
      <div>
        <p class="request-title"><span class="badge badge-type">${esc(r.requestType)}</span>${esc(r.title)}
          <span class="badge badge-${r.status}">${r.status.charAt(0) + r.status.slice(1).toLowerCase()}</span></p>
        <p class="request-meta">${r.requestType === "Upcoming event" ? "Event date" : "Found on"} ${fmtDate(r.eventDate)} &middot; ${esc(r.location)}</p>
        <p class="request-meta">${esc(r.facultyName)} &middot; ${esc(r.department)} &middot; Submitted ${fmt(r.submittedAt)}${reviewed}</p>
        <p class="request-details">${esc(r.details)}</p>
        ${note}
      </div>
      ${actions}
    </li>`;
  }

  async function act(id, action, body, btn) {
    if (btn) btn.disabled = true;
    try {
      await api(`/requests/${id}/${action}`, { method: "POST", body: body ? JSON.stringify(body) : undefined });
      toast(action === "approve" ? "Request approved." : "Request rejected.");
      await Promise.all([loadRequests(), loadStats()]);
    } catch (e) {
      toast(e.message, true);
      if (btn) btn.disabled = false;
      loadRequests();
    }
  }

  // Events
  list.addEventListener("click", (e) => {
    const btn = e.target.closest("button[data-action]");
    if (!btn) return;
    const id = btn.dataset.id;
    if (btn.dataset.action === "approve") return act(id, "approve", null, btn);

    const r = all.find((x) => String(x.id) === id);
    rejectingId = id;
    $("rejectTarget").textContent = r ? `${r.title}, from ${r.facultyName}` : "";
    $("rejectReason").value = "";
    dialog.showModal();
    $("rejectReason").focus();
  });

  $("rejectCancel").addEventListener("click", () => dialog.close());
  $("rejectForm").addEventListener("submit", (e) => {
    e.preventDefault();
    const reason = $("rejectReason").value.trim();
    dialog.close();
    act(rejectingId, "reject", { reason });
  });

  document.querySelectorAll(".tab").forEach((tab) =>
    tab.addEventListener("click", () => {
      document.querySelectorAll(".tab").forEach((t) => t.classList.toggle("active", t === tab));
      status = tab.dataset.status;
      loadRequests();
    }));

  $("search").addEventListener("input", render);

  $("signOut").addEventListener("click", async () => {
    try { await fetch("/api/auth/logout", { method: "POST", credentials: "same-origin", headers: csrfHeaders() }); } catch (_) {}
    window.location.href = LOGIN_URL;
  });

  loadStats().catch((e) => toast(e.message, true));
  loadRequests();
})();