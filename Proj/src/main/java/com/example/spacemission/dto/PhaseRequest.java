package com.example.spacemission.dto;

import jakarta.validation.constraints.NotBlank;

public record PhaseRequest(
        @NotBlank(message = "name must not be blank") String name,
        @NotBlank(message = "from must not be blank") String from,
        @NotBlank(message = "to must not be blank") String to) {
}
