
package com.example.website.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class LoginRequest {

    @NotBlank(message = "Account type is required.")
    @Pattern(
        regexp = "STUDENT|FACULTY|ADMIN",
        message = "Invalid account type."
    )
    private String role;

    @NotBlank(message = "Username or email is required.")
    @Size(max = 100, message = "Username is too long.")
    private String username;

    @NotBlank(message = "Password is required.")
    @Size(max = 128, message = "Password is too long.")
    private String password;

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}
