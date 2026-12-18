(() => {
  const $ = (id) => document.getElementById(id);
  const form = $("registerForm");
  const errorEl = $("error");

  function showError(message) {
    errorEl.textContent = message;
    errorEl.hidden = false;
  }

  form.addEventListener("submit", async (e) => {
    e.preventDefault();
    errorEl.hidden = true;

    const username = $("username").value.trim();
    const password = $("password").value;
    const role = form.elements["role"].value;

    if (!username) return showError("Enter a username.");
    if (password.length < 8) return showError("Use a password with at least 8 characters.");
    if (password !== $("confirm").value) return showError("The two passwords don't match.");

    const btn = $("submit");
    btn.disabled = true;
    btn.textContent = "Sending request";
    try {
      const res = await fetch("/api/auth/register", {
        method: "POST",
        credentials: "same-origin",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ username, password, role }),
      });
      if (!res.ok) {
        let msg = res.status === 409
          ? "That username is already taken."
          : "We couldn't create your account. Try again.";
        try { msg = (await res.json()).message || msg; } catch (_) {}
        throw new Error(msg);
      }
      const label = role === "FACULTY" ? "faculty" : "student";
      $("doneText").textContent = `Your ${label} account "${username}" was submitted.`;
      $("formCard").hidden = true;
      $("doneCard").hidden = false;
    } catch (err) {
      showError(err.message);
      btn.disabled = false;
      btn.textContent = "Request account";
    }
  });
})();