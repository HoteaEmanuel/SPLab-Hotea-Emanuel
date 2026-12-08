package com.example.spacemission.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

public record CreateMissionRequest(
        @NotBlank(message = "name must not be blank") String name,
        @Positive(message = "fuelCapacityKg must be greater than 0") double fuelCapacityKg,
        @Positive(message = "deltaVBudgetMps must be greater than 0") double deltaVBudgetMps) {
}
