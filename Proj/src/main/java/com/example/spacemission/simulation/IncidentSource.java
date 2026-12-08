package com.example.spacemission.simulation;

import com.example.spacemission.simulation.SimulationEvent.Incident;

import java.util.Optional;

@FunctionalInterface
public interface IncidentSource {

    IncidentSource NONE = step -> Optional.empty();

    Optional<Incident> roll(SimulationStep step);
}
