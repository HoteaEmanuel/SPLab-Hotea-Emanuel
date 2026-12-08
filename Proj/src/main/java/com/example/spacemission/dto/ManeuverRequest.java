package com.example.spacemission.dto;

import jakarta.validation.constraints.NotBlank;

public record ManeuverRequest(
        @NotBlank(message = "name must not be blank") String name) {
}
