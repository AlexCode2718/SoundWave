package com.soundwave.backend.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record RoleRequest(
        @NotBlank
        @Pattern(regexp = "USER|ADMIN", message = "роль должна быть USER или ADMIN")
        String role
) {
}
