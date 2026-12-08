package com.example.spacemission.simulation;

import com.example.spacemission.model.DeltaV;
import com.example.spacemission.model.Diagram;
import com.example.spacemission.model.Duration;
import com.example.spacemission.model.Fuel;
import com.example.spacemission.model.Maneuver;
import com.example.spacemission.model.Mission;
import com.example.spacemission.model.Note;
import com.example.spacemission.model.Phase;
import com.example.spacemission.visitor.MissionVisitor;
import com.example.spacemission.visitor.SummaryVisitor;
import com.example.spacemission.visitor.Totals;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class SimulationPlanVisitor implements MissionVisitor {

    private final List<SimulationStep> steps = new ArrayList<>();
    private long missionId;
    private double fuelCapacityKg;
    private double deltaVBudgetMps;
    private long currentPhaseId;
    private Totals running = Totals.ZERO;

    public SimulationPlan getPlan() {
        return new SimulationPlan(missionId, fuelCapacityKg, deltaVBudgetMps, steps);
    }

    @Override
    public void visit(Mission mission) {
        missionId = Objects.requireNonNull(mission.getId(), "A simulation plan needs a saved mission");
        fuelCapacityKg = mission.getFuelCapacityKg();
        deltaVBudgetMps = mission.getDeltaVBudgetMps();
        for (Phase phase : mission.getPhases()) {
            phase.accept(this);
        }
    }

    @Override
    public void visit(Phase phase) {
        currentPhaseId = phase.getId();
        for (Maneuver maneuver : phase.getManeuvers()) {
            maneuver.accept(this);
        }
    }

    @Override
    public void visit(Maneuver maneuver) {
        SummaryVisitor summary = new SummaryVisitor();
        maneuver.accept(summary);
        Totals own = summary.getSummary().totalsFor(maneuver);
        running = running.plus(own);
        steps.add(new SimulationStep(steps.size(), currentPhaseId, maneuver.getId(), own, running));
    }

    @Override
    public void visit(Note note) {
    }

    @Override
    public void visit(Diagram diagram) {
    }

    @Override
    public void visit(Fuel fuel) {
    }

    @Override
    public void visit(DeltaV deltaV) {
    }

    @Override
    public void visit(Duration duration) {
    }
}
