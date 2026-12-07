package com.example.spacemission.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "fuel")
public class Fuel extends ManeuverItem {

    @Column(name = "kg", nullable = false)
    private double kg;

    protected Fuel() {
    }

    public Fuel(double kg) {
        this.kg = kg;
    }

    @Override
    public String getName() {
        return "Fuel " + kg + " kg";
    }

    public double getKg() {
        return kg;
    }
}
