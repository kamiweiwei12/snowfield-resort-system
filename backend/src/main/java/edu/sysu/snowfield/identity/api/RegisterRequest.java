package edu.sysu.snowfield.identity.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank @Size(max = 256) String email,
        @NotBlank String password,
        @NotBlank @Size(max = 64) String displayName,
        @Size(max = 32) String phone) {
}
