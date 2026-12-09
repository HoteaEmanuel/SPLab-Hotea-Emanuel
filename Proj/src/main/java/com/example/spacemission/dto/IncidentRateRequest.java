package com.example.spacemission.dto;

import com.example.spacemission.simulation.IncidentRate;
import jakarta.validation.constraints.NotNull;

public record IncidentRateRequest(@NotNull(message = "rate must not be null") IncidentRate rate) {
}
