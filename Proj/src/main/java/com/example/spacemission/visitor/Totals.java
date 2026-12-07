package com.example.spacemission.visitor;

public record Totals(double fuelKg, double deltaVMps, double durationHours) {

    public static final Totals ZERO = new Totals(0, 0, 0);

    public Totals plus(Totals other) {
        return new Totals(fuelKg + other.fuelKg, deltaVMps + other.deltaVMps,
                durationHours + other.durationHours);
    }
}
