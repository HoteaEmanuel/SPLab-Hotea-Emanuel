package com.example.spacemission.dto;

import com.example.spacemission.simulation.IncidentSeverity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record IncidentRequest(
        @NotNull(message = "severity must not be null") IncidentSeverity severity,
        @NotBlank(message = "message must not be blank") String message,
        @PositiveOrZero(message = "fuelLossKg must not be negative") Double fuelLossKg,
        @PositiveOrZero(message = "deltaVLossMps must not be negative") Double deltaVLossMps) {

    public IncidentRequest {
        fuelLossKg = fuelLossKg == null ? 0.0 : fuelLossKg;
        deltaVLossMps = deltaVLossMps == null ? 0.0 : deltaVLossMps;
    }
}
