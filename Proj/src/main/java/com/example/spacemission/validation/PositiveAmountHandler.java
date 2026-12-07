package com.example.spacemission.validation;

import com.example.spacemission.model.DeltaV;
import com.example.spacemission.model.Duration;
import com.example.spacemission.model.Fuel;

public class PositiveAmountHandler extends ValidationHandler {

    @Override
    protected void check(ValidationRequest request) {
        request.newItem().ifPresent(item -> {
            if (item instanceof Fuel fuel && !(fuel.getKg() > 0)) {
                fail("Fuel must be greater than 0 kg");
            } else if (item instanceof DeltaV deltaV && !(deltaV.getMps() > 0)) {
                fail("Delta-v must be greater than 0 m/s");
            } else if (item instanceof Duration duration && !(duration.getHours() > 0)) {
                fail("Duration must be greater than 0 h");
            }
        });
    }
}
