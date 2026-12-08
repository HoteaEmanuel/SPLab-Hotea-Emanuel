package com.example.spacemission.simulation;

import com.example.spacemission.model.PhaseStatus;
import com.example.spacemission.simulation.SimulationEvent.Incident;
import com.example.spacemission.visitor.Resource;

import java.util.List;
import java.util.Map;

public record SimulationState(
        RunMode mode,
        int cursor,
        int previousCursor,
        Long phaseId,
        Long maneuverId,
        List<Long> path,
        double fuelRemainingKg,
        double deltaVUsedMps,
        double elapsedHours,
        List<Resource> exceeded,
        List<Incident> incidents,
        Map<Long, PhaseStatus> phaseStatus) {

    public SimulationState {
        path = List.copyOf(path);
        exceeded = List.copyOf(exceeded);
        incidents = List.copyOf(incidents);
        phaseStatus = Map.copyOf(phaseStatus);
    }
}
