(() => {
  const API = "/api/admin";
  const LOGIN_URL = "/login.html"; // change to your login page

  const $ = (id) => document.getElementById(id);
  const postList = $("requestList");
  const postEmpty = $("emptyState");
  const accountList = $("accountList");
  const accountEmpty = $("accountEmpty");
  const dialog = $("rejectDialog");

  let postStatus = "PENDING";
  let accountStatus = "PENDING";
  let posts = [];
  let accounts = [];
  let rejecting = null; // { kind: "post" | "account", id }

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

  const cap = (s) => (s ? s.charAt(0).toUpperCase() + s.slice(1).toLowerCase() : "");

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

  // ---------------------------------------------------------------- Stats

  async function loadStats() {
    const s = await api("/stats");
    $("statAccounts").textContent = s.pendingAccounts;
    $("statPending").textContent = s.pending;
    $("statApproved").textContent = s.approved;
    $("statRejected").textContent = s.rejected;
  }

  // ------------------------------------------------------------- Accounts

  async function loadAccounts() {
    try {
      accounts = await api("/accounts?status=" + accountStatus);
      renderAccounts();
    } catch (e) { toast(e.message, true); }
  }

  function renderAccounts() {
    accountList.innerHTML = accounts.map(accountHtml).join("");
    accountEmpty.hidden = accounts.length > 0;
    if (!accounts.length) {
      accountEmpty.innerHTML = accountStatus === "PENDING"
        ? "<strong>No accounts waiting</strong>New student and faculty sign-ups will show up here."
        : `<strong>Nothing here yet</strong>No ${accountStatus.toLowerCase()} accounts.`;
    }
  }

  function accountHtml(a) {
    const actions = a.status === "PENDING"
      ? `<div class="request-actions">
           <button class="btn btn-approve" data-kind="account" data-action="approve" data-id="${a.id}">Approve</button>
           <button class="btn btn-reject" data-kind="account" data-action="reject" data-id="${a.id}">Reject</button>
         </div>`
      : "";
    const reviewed = a.reviewedAt
      ? ` &middot; ${a.status === "APPROVED" ? "Approved" : "Rejected"} ${fmt(a.reviewedAt)} by ${esc(a.reviewedBy)}`
      : "";
    const note = a.rejectionReason ? `<p class="request-note">${esc(a.rejectionReason)}</p>` : "";

    return `<li class="request">
      <div>
        <p class="request-title"><span class="badge badge-type">${esc(cap(a.role))}</span>${esc(a.username)}
          <span class="badge badge-${a.status}">${cap(a.status)}</span></p>
        <p class="request-meta">${a.createdAt ? "Signed up " + fmt(a.createdAt) : "Sign-up date unknown"}${reviewed}</p>
        ${note}
      </div>
      ${actions}
    </li>`;
  }

  // ---------------------------------------------------------------- Posts

  async function loadPosts() {
    try {
      posts = await api("/requests?status=" + postStatus);
      renderPosts();
    } catch (e) { toast(e.message, true); }
  }

  function renderPosts() {
    const q = $("search").value.trim().toLowerCase();
    const rows = posts.filter((r) =>
      !q || [r.facultyName, r.department, r.title, r.requestType]
        .some((v) => (v || "").toLowerCase().includes(q)));

    postList.innerHTML = rows.map(postHtml).join("");
    postEmpty.hidden = rows.length > 0;
    if (!rows.length) {
      postEmpty.innerHTML = q
        ? "<strong>No matches</strong>Try a different name, department or title."
        : postStatus === "PENDING"
          ? "<strong>No pending requests</strong>New faculty requests will show up here."
          : `<strong>Nothing here yet</strong>No ${postStatus.toLowerCase()} requests.`;
    }
  }

  function postHtml(r) {
    const actions = r.status === "PENDING"
      ? `<div class="request-actions">
           <button class="btn btn-approve" data-kind="post" data-action="approve" data-id="${r.id}">Approve</button>
           <button class="btn btn-reject" data-kind="post" data-action="reject" data-id="${r.id}">Reject</button>
         </div>`
      : "";
    const reviewed = r.reviewedAt
      ? ` &middot; ${r.status === "APPROVED" ? "Approved" : "Rejected"} ${fmt(r.reviewedAt)} by ${esc(r.reviewedBy)}`
      : "";
    const note = r.rejectionReason ? `<p class="request-note">${esc(r.rejectionReason)}</p>` : "";

    return `<li class="request">
      <div>
        <p class="request-title"><span class="badge badge-type">${esc(r.requestType)}</span>${esc(r.title)}
          <span class="badge badge-${r.status}">${cap(r.status)}</span></p>
        <p class="request-meta">${r.requestType === "Upcoming event" ? "Event date" : "Found on"} ${fmtDate(r.eventDate)} &middot; ${esc(r.location)}</p>
        <p class="request-meta">${esc(r.facultyName)} &middot; ${esc(r.department)} &middot; Submitted ${fmt(r.submittedAt)}${reviewed}</p>
        <p class="request-details">${esc(r.details)}</p>
        ${note}
      </div>
      ${actions}
    </li>`;
  }

  // -------------------------------------------------------------- Actions

  async function act(kind, id, action, body, btn) {
    const base = kind === "account" ? "accounts" : "requests";
    const noun = kind === "account" ? "Account" : "Request";
    if (btn) btn.disabled = true;
    try {
      await api(`/${base}/${id}/${action}`, { method: "POST", body: body ? JSON.stringify(body) : undefined });
      toast(`${noun} ${action === "approve" ? "approved" : "rejected"}.`);
      await Promise.all([kind === "account" ? loadAccounts() : loadPosts(), loadStats()]);
    } catch (e) {
      toast(e.message, true);
      if (btn) btn.disabled = false;
      kind === "account" ? loadAccounts() : loadPosts();
    }
  }

  function onActionClick(e) {
    const btn = e.target.closest("button[data-action]");
    if (!btn) return;
    const { kind, id, action } = btn.dataset;
    if (action === "approve") return act(kind, id, "approve", null, btn);

    const isAccount = kind === "account";
    const item = (isAccount ? accounts : posts).find((x) => String(x.id) === id);
    rejecting = { kind, id };
    $("rejectHeading").textContent = isAccount ? "Reject this account?" : "Reject this post?";
    $("rejectSubmit").textContent = isAccount ? "Reject account" : "Reject post";
    $("rejectTarget").textContent = !item ? ""
      : isAccount ? `${item.username} (${cap(item.role)})`
      : `${item.title}, from ${item.facultyName}`;
    $("rejectReason").value = "";
    dialog.showModal();
    $("rejectReason").focus();
  }

  postList.addEventListener("click", onActionClick);
  accountList.addEventListener("click", onActionClick);

  $("rejectCancel").addEventListener("click", () => dialog.close());
  $("rejectForm").addEventListener("submit", (e) => {
    e.preventDefault();
    const reason = $("rejectReason").value.trim();
    const { kind, id } = rejecting;
    dialog.close();
    act(kind, id, "reject", { reason });
  });

  function wireTabs(containerId, onChange) {
    const tabs = document.querySelectorAll(`#${containerId} .tab`);
    tabs.forEach((tab) =>
      tab.addEventListener("click", () => {
        tabs.forEach((t) => t.classList.toggle("active", t === tab));
        onChange(tab.dataset.status);
      }));
  }

  wireTabs("accountTabs", (s) => { accountStatus = s; loadAccounts(); });
  wireTabs("postTabs", (s) => { postStatus = s; loadPosts(); });

  // ------------------------------------------------------------ Equipment

  const equipmentList = $("equipmentList");
  const equipmentEmpty = $("equipmentEmpty");
  const equipmentDialog = $("equipmentDialog");
  let equipment = [];
  let editingEquipmentId = null; // null = adding a new item

  async function loadEquipment() {
    try {
      equipment = await api("/equipment");
      renderEquipment();
    } catch (e) { toast(e.message, true); }
  }

  function renderEquipment() {
    equipmentList.innerHTML = equipment.map(equipmentHtml).join("");
    equipmentEmpty.hidden = equipment.length > 0;
    if (!equipment.length) {
      equipmentEmpty.innerHTML = "<strong>No equipment yet</strong>Use Add equipment to list your first item.";
    }
  }

  function equipmentHtml(e) {
    const status = e.maintenance
      ? '<span class="badge badge-PENDING">Under maintenance</span>'
      : e.availableQuantity === 0
        ? '<span class="badge badge-REJECTED">None available</span>'
        : "";
    const meta = [e.location, `${e.availableQuantity} of ${e.totalQuantity} available`]
      .filter(Boolean).map(esc).join(" &middot; ");
    return `<li class="request">
      <div>
        <p class="request-title">${e.category ? `<span class="badge badge-type">${esc(e.category)}</span>` : ""}${esc(e.name)} ${status}</p>
        <p class="request-meta">${meta}</p>
        ${e.notes ? `<p class="request-details">${esc(e.notes)}</p>` : ""}
      </div>
      <div class="request-actions">
        <button class="btn btn-outline" data-eq="edit" data-id="${e.id}">Edit</button>
        <button class="btn btn-outline" data-eq="maintenance" data-id="${e.id}">${e.maintenance ? "Back in service" : "Mark for maintenance"}</button>
        <button class="btn btn-reject" data-eq="delete" data-id="${e.id}">Delete</button>
      </div>
    </li>`;
  }

  function openEquipmentDialog(item) {
    editingEquipmentId = item ? item.id : null;
    $("equipmentTitle").textContent = item ? "Edit equipment" : "Add equipment";
    $("eqName").value = item ? item.name : "";
    $("eqCategory").value = item ? item.category || "" : "";
    $("eqLocation").value = item ? item.location || "" : "";
    $("eqTotal").value = item ? item.totalQuantity : 1;
    $("eqAvailable").value = item ? item.availableQuantity : 1;
    $("eqNotes").value = item ? item.notes || "" : "";
    $("eqMaintenance").checked = item ? item.maintenance : false;
    $("equipmentError").hidden = true;
    equipmentDialog.showModal();
    $("eqName").focus();
  }

  function equipmentPayload(e, overrides = {}) {
    return {
      name: e.name, category: e.category, location: e.location,
      totalQuantity: e.totalQuantity, availableQuantity: e.availableQuantity,
      notes: e.notes, maintenance: e.maintenance, ...overrides,
    };
  }

  $("addEquipment").addEventListener("click", () => openEquipmentDialog(null));
  $("equipmentCancel").addEventListener("click", () => equipmentDialog.close());

  $("equipmentForm").addEventListener("submit", async (ev) => {
    ev.preventDefault();
    const errorEl = $("equipmentError");
    const btn = $("equipmentSubmit");
    const payload = {
      name: $("eqName").value.trim(),
      category: $("eqCategory").value.trim(),
      location: $("eqLocation").value.trim(),
      totalQuantity: parseInt($("eqTotal").value, 10),
      availableQuantity: parseInt($("eqAvailable").value, 10),
      notes: $("eqNotes").value.trim(),
      maintenance: $("eqMaintenance").checked,
    };
    if (!payload.name) { errorEl.textContent = "Enter a name for the equipment."; errorEl.hidden = false; return; }
    if (Number.isNaN(payload.totalQuantity) || Number.isNaN(payload.availableQuantity)) {
      errorEl.textContent = "Enter the total and available quantities as numbers."; errorEl.hidden = false; return;
    }

    btn.disabled = true;
    try {
      const editing = editingEquipmentId !== null;
      await api(editing ? `/equipment/${editingEquipmentId}` : "/equipment", {
        method: editing ? "PUT" : "POST",
        body: JSON.stringify(payload),
      });
      equipmentDialog.close();
      toast(editing ? "Equipment updated." : "Equipment added.");
      loadEquipment();
    } catch (e) {
      errorEl.textContent = e.message;
      errorEl.hidden = false;
    } finally {
      btn.disabled = false;
    }
  });

  equipmentList.addEventListener("click", async (ev) => {
    const btn = ev.target.closest("button[data-eq]");
    if (!btn) return;
    const item = equipment.find((x) => String(x.id) === btn.dataset.id);
    if (!item) return;

    if (btn.dataset.eq === "edit") return openEquipmentDialog(item);

    btn.disabled = true;
    try {
      if (btn.dataset.eq === "maintenance") {
        await api(`/equipment/${item.id}`, {
          method: "PUT",
          body: JSON.stringify(equipmentPayload(item, { maintenance: !item.maintenance })),
        });
        toast(item.maintenance ? `${item.name} is back in service.` : `${item.name} marked for maintenance.`);
      } else if (btn.dataset.eq === "delete") {
        if (!window.confirm(`Delete "${item.name}"? This can't be undone.`)) { btn.disabled = false; return; }
        await api(`/equipment/${item.id}`, { method: "DELETE" });
        toast("Equipment deleted.");
      }
      loadEquipment();
    } catch (e) {
      toast(e.message, true);
      btn.disabled = false;
    }
  });

  $("search").addEventListener("input", renderPosts);

  $("signOut").addEventListener("click", async () => {
    try { await fetch("/api/auth/logout", { method: "POST", credentials: "same-origin", headers: csrfHeaders() }); } catch (_) {}
    window.location.href = LOGIN_URL;
  });

  loadStats().catch((e) => toast(e.message, true));
  loadAccounts();
  loadPosts();
  loadEquipment();
})();