package com.example.spacemission.simulation;

import com.example.spacemission.simulation.SimulationEvent.Effect;
import com.example.spacemission.simulation.SimulationEvent.Incident;

public enum IncidentType {

    SENSOR_FAULT(IncidentSeverity.INFO, "Sensor fault, readings ignored", 0, 0, 4),
    COMMUNICATION_DROPOUT(IncidentSeverity.INFO, "Communication dropout with ground control", 0, 0, 3),
    MICROMETEOROID(IncidentSeverity.WARNING, "Micrometeoroid hit on the fuel tank", 40, 0, 3),
    FUEL_LEAK(IncidentSeverity.WARNING, "Slow fuel leak in the main tank", 80, 0, 2),
    GUIDANCE_DRIFT(IncidentSeverity.WARNING, "Guidance drift, extra correction burn", 0, 50, 3),
    ENGINE_FAILURE(IncidentSeverity.CRITICAL, "Main engine failure", 0, 0, 1);

    private final IncidentSeverity severity;
    private final String message;
    private final double fuelLossKg;
    private final double deltaVLossMps;
    private final int weight;

    IncidentType(IncidentSeverity severity, String message, double fuelLossKg, double deltaVLossMps, int weight) {
        this.severity = severity;
        this.message = message;
        this.fuelLossKg = fuelLossKg;
        this.deltaVLossMps = deltaVLossMps;
        this.weight = weight;
    }

    public int weight() {
        return weight;
    }

    public IncidentSeverity severity() {
        return severity;
    }

    public String message() {
        return message;
    }

    public double fuelLossKg() {
        return fuelLossKg;
    }

    public double deltaVLossMps() {
        return deltaVLossMps;
    }

    public Incident toIncident(String id, long maneuverId) {
        return new Incident(id, severity, message, maneuverId, new Effect(fuelLossKg, deltaVLossMps));
    }
}
