package com.example.spacemission.visitor;

import com.example.spacemission.model.DeltaV;
import com.example.spacemission.model.Diagram;
import com.example.spacemission.model.Duration;
import com.example.spacemission.model.Fuel;
import com.example.spacemission.model.Maneuver;
import com.example.spacemission.model.Mission;
import com.example.spacemission.model.MissionComponent;
import com.example.spacemission.model.Note;
import com.example.spacemission.model.Phase;

import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.Map;

public class SummaryVisitor implements MissionVisitor {

    private final Map<MissionComponent, Totals> totals = new IdentityHashMap<>();
    private final Map<Resource, Maneuver> firstExceeded = new EnumMap<>(Resource.class);

    private double fuelBudgetKg = Double.POSITIVE_INFINITY;
    private double deltaVBudgetMps = Double.POSITIVE_INFINITY;
    private Totals runningTotal = Totals.ZERO;

    public MissionSummary getSummary() {
        return new MissionSummary(totals, firstExceeded);
    }

    @Override
    public void visit(Mission mission) {
        fuelBudgetKg = mission.getFuelCapacityKg();
        deltaVBudgetMps = mission.getDeltaVBudgetMps();
        sumChildren(mission);
    }

    @Override
    public void visit(Phase phase) {
        sumChildren(phase);
    }

    @Override
    public void visit(Maneuver maneuver) {
        sumChildren(maneuver);
        runningTotal = runningTotal.plus(totals.get(maneuver));
        if (runningTotal.fuelKg() > fuelBudgetKg) {
            firstExceeded.putIfAbsent(Resource.FUEL, maneuver);
        }
        if (runningTotal.deltaVMps() > deltaVBudgetMps) {
            firstExceeded.putIfAbsent(Resource.DELTA_V, maneuver);
        }
    }

    @Override
    public void visit(Note note) {
        totals.put(note, Totals.ZERO);
    }

    @Override
    public void visit(Diagram diagram) {
        totals.put(diagram, Totals.ZERO);
    }

    @Override
    public void visit(Fuel fuel) {
        totals.put(fuel, new Totals(fuel.getKg(), 0, 0));
    }

    @Override
    public void visit(DeltaV deltaV) {
        totals.put(deltaV, new Totals(0, deltaV.getMps(), 0));
    }

    @Override
    public void visit(Duration duration) {
        totals.put(duration, new Totals(0, 0, duration.getHours()));
    }

    private void sumChildren(MissionComponent node) {
        Totals sum = Totals.ZERO;
        for (MissionComponent child : node.getChildren()) {
            child.accept(this);
            sum = sum.plus(totals.get(child));
        }
        totals.put(node, sum);
    }
}
