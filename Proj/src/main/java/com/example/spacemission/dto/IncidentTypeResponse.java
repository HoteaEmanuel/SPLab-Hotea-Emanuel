package com.example.spacemission.dto;

import com.example.spacemission.simulation.IncidentSeverity;
import com.example.spacemission.simulation.IncidentType;

public record IncidentTypeResponse(String code, IncidentSeverity severity, String message,
                                   double fuelLossKg, double deltaVLossMps) {

    public static IncidentTypeResponse from(IncidentType type) {
        return new IncidentTypeResponse(type.name(), type.severity(), type.message(),
                type.fuelLossKg(), type.deltaVLossMps());
    }
}
