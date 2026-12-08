package com.example.spacemission.simulation;

import com.example.spacemission.simulation.SimulationEvent.Incident;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Random;

public class RandomIncidents implements IncidentSource {

    private static final List<IncidentType> TICKETS = Arrays.stream(IncidentType.values())
            .flatMap(type -> Collections.nCopies(type.weight(), type).stream())
            .toList();

    private final Random random;
    private final double probability;
    private final int maxIncidents;
    private int count;

    public RandomIncidents(long seed, double probability, int maxIncidents) {
        this.random = new Random(seed);
        this.probability = probability;
        this.maxIncidents = maxIncidents;
    }

    @Override
    public Optional<Incident> roll(SimulationStep step) {
        if (count >= maxIncidents || random.nextDouble() >= probability) {
            return Optional.empty();
        }
        count++;
        IncidentType type = TICKETS.get(random.nextInt(TICKETS.size()));
        return Optional.of(type.toIncident("inc-" + count, step.maneuverId()));
    }
}
