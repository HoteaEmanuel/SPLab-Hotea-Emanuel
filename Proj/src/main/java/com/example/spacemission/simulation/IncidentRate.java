package com.example.spacemission.simulation;

// How often random incidents hit, as a multiple of the configured base probability (so 0 stays 0 in tests).
public enum IncidentRate {

    OFF(0),
    RARE(0.5),
    NORMAL(1),
    FREQUENT(2);

    private final double multiplier;

    IncidentRate(double multiplier) {
        this.multiplier = multiplier;
    }

    public double probability(double base) {
        return Math.min(1.0, base * multiplier);
    }
}
