package com.example.spacemission.simulation;

import com.example.spacemission.model.Mission;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;

public final class SimulationPlan {

    private final long missionId;
    private final double fuelCapacityKg;
    private final double deltaVBudgetMps;
    private final List<SimulationStep> steps;

    SimulationPlan(long missionId, double fuelCapacityKg, double deltaVBudgetMps, List<SimulationStep> steps) {
        this.missionId = missionId;
        this.fuelCapacityKg = fuelCapacityKg;
        this.deltaVBudgetMps = deltaVBudgetMps;
        this.steps = List.copyOf(steps);
    }

    public static SimulationPlan of(Mission mission) {
        SimulationPlanVisitor visitor = new SimulationPlanVisitor();
        mission.accept(visitor);
        return visitor.getPlan();
    }

    public long missionId() {
        return missionId;
    }

    public double fuelCapacityKg() {
        return fuelCapacityKg;
    }

    public double deltaVBudgetMps() {
        return deltaVBudgetMps;
    }

    public List<SimulationStep> steps() {
        return steps;
    }

    public int size() {
        return steps.size();
    }

    public SimulationStep step(int index) {
        if (index < 0 || index >= steps.size()) {
            throw new IllegalArgumentException("No step " + index + " in a plan of " + steps.size());
        }
        return steps.get(index);
    }

    public double fuelRemainingAt(int index) {
        return fuelCapacityKg - step(index).cumulative().fuelKg();
    }

    public OptionalInt firstIndexOfPhase(long phaseId) {
        for (SimulationStep step : steps) {
            if (step.phaseId() == phaseId) {
                return OptionalInt.of(step.index());
            }
        }
        return OptionalInt.empty();
    }

    public OptionalInt indexOfManeuver(long maneuverId) {
        for (SimulationStep step : steps) {
            if (step.maneuverId() == maneuverId) {
                return OptionalInt.of(step.index());
            }
        }
        return OptionalInt.empty();
    }

    public List<Long> path(int from, int to) {
        step(from);
        step(to);
        List<Long> path = new ArrayList<>();
        int direction = from <= to ? 1 : -1;
        for (int i = from; i != to; i += direction) {
            path.add(steps.get(i).maneuverId());
        }
        path.add(steps.get(to).maneuverId());
        return path;
    }
}
