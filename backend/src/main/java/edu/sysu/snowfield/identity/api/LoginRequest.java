package edu.sysu.snowfield.identity.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank @Size(max = 256) String email,
        @NotBlank String password) {
}
