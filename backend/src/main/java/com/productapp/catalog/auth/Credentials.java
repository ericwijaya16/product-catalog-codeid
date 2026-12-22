package com.productapp.catalog.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Body of both register and login. */
public record Credentials(
        @NotBlank
        @Size(min = 3, max = 50)
        @Pattern(regexp = "[A-Za-z0-9_.-]+", message = "may only contain letters, digits, _ . -")
        String username,

        // BCrypt only reads 72 bytes, so stick to printable ASCII
        @NotBlank
        @Size(min = 8, max = 72)
        @Pattern(regexp = "[\\x20-\\x7E]+", message = "must use printable ASCII characters")
        String password) {
}
