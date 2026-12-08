package com.example.spacemission.validation;

import com.example.spacemission.model.DeltaV;
import com.example.spacemission.model.Fuel;
import com.example.spacemission.model.Mission;
import com.example.spacemission.visitor.SummaryVisitor;
import com.example.spacemission.visitor.Totals;

public class BudgetHandler extends ValidationHandler {

    @Override
    protected void check(ValidationRequest request) {
        request.newItem().ifPresent(item -> {
            Mission mission = request.mission();
            if (item instanceof Fuel fuel) {
                double replaced = request.replacedItem()
                        .filter(Fuel.class::isInstance).map(old -> ((Fuel) old).getKg()).orElse(0.0);
                double after = totalsOf(mission).fuelKg() - replaced + fuel.getKg();
                if (after > mission.getFuelCapacityKg()) {
                    fail("Fuel budget exceeded: " + after + " kg of " + mission.getFuelCapacityKg() + " kg");
                }
            } else if (item instanceof DeltaV deltaV) {
                double replaced = request.replacedItem()
                        .filter(DeltaV.class::isInstance).map(old -> ((DeltaV) old).getMps()).orElse(0.0);
                double after = totalsOf(mission).deltaVMps() - replaced + deltaV.getMps();
                if (after > mission.getDeltaVBudgetMps()) {
                    fail("Delta-v budget exceeded: " + after + " m/s of " + mission.getDeltaVBudgetMps() + " m/s");
                }
            }
        });
    }

    private static Totals totalsOf(Mission mission) {
        SummaryVisitor visitor = new SummaryVisitor();
        mission.accept(visitor);
        return visitor.getSummary().totalsFor(mission);
    }
}
