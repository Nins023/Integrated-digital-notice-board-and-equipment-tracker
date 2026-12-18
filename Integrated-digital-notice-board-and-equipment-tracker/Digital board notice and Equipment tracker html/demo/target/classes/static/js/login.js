
const loginForm = document.getElementById("loginForm");

const roleInput = document.getElementById("role");
const usernameInput = document.getElementById("username");
const passwordInput = document.getElementById("password");

const loginButton = document.getElementById("loginButton");
const formMessage = document.getElementById("formMessage");

const togglePassword = document.getElementById("togglePassword");

// SHOW / HIDE PASSWORD

togglePassword.addEventListener("click", function () {

    const isHidden = passwordInput.type === "password";

    passwordInput.type = isHidden ? "text" : "password";

    togglePassword.textContent = isHidden ? "Hide" : "Show";

    togglePassword.setAttribute(
        "aria-label",
        isHidden ? "Hide password" : "Show password"
    );
});

// CLEAR INDIVIDUAL ERROR

function clearError(input, errorId) {

    input.classList.remove("invalid");

    document.getElementById(errorId).textContent = "";
}

roleInput.addEventListener("change", () => {
    clearError(roleInput, "roleError");
});

usernameInput.addEventListener("input", () => {
    clearError(usernameInput, "usernameError");
});

passwordInput.addEventListener("input", () => {
    clearError(passwordInput, "passwordError");
});

// VALIDATION

function validateForm() {

    let isValid = true;

    formMessage.textContent = "";
    formMessage.className = "form-message";

    clearError(roleInput, "roleError");
    clearError(usernameInput, "usernameError");
    clearError(passwordInput, "passwordError");

    // ROLE VALIDATION

    if (!roleInput.value) {

        roleInput.classList.add("invalid");

        document.getElementById("roleError").textContent =
            "Please select your account type.";

        isValid = false;
    }

    // USERNAME VALIDATION

    const username = usernameInput.value.trim();

    if (!username) {

        usernameInput.classList.add("invalid");

        document.getElementById("usernameError").textContent =
            "Username or email is required.";

        isValid = false;

    } else if (username.length > 100) {

        usernameInput.classList.add("invalid");

        document.getElementById("usernameError").textContent =
            "Username or email must not exceed 100 characters.";

        isValid = false;

    } else if (
        username.includes("@") &&
        !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(username)
    ) {

        usernameInput.classList.add("invalid");

        document.getElementById("usernameError").textContent =
            "Please enter a valid email address.";

        isValid = false;
    }

    // PASSWORD VALIDATION

    if (!passwordInput.value) {

        passwordInput.classList.add("invalid");

        document.getElementById("passwordError").textContent =
            "Password is required.";

        isValid = false;

    } else if (passwordInput.value.length > 128) {

        passwordInput.classList.add("invalid");

        document.getElementById("passwordError").textContent =
            "Password must not exceed 128 characters.";

        isValid = false;
    }

    return isValid;
}

// LOGIN SUBMISSION

loginForm.addEventListener("submit", async function (event) {

    event.preventDefault();

    if (!validateForm()) {
        return;
    }

    loginButton.disabled = true;
    loginButton.textContent = "Signing in...";

    try {

        const response = await fetch("/api/auth/login", {

            method: "POST",

            headers: {
                "Content-Type": "application/json"
            },

            body: JSON.stringify({
                role: roleInput.value,
                username: usernameInput.value.trim(),
                password: passwordInput.value
            })

        });

        const result = await response.json();

        if (!response.ok) {
            throw new Error(result.message || "Login failed.");
        }

        if (!result.redirectUrl) {
            throw new Error("The server did not provide a dashboard destination.");
        }

        const selectedRole = roleInput.value;
        const destination = selectedRole === "ADMIN"
            ? "/admin-dashboard.html"
            : result.redirectUrl;

        window.location.assign(destination);

    } catch (error) {

        formMessage.textContent =
            error.message === "Failed to fetch"
                ? "Unable to connect to the server. Please try again."
                : error.message;

    } finally {

        loginButton.disabled = false;
        loginButton.textContent = "Sign In";
    }

});
