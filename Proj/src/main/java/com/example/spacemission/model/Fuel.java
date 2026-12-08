package com.example.spacemission.model;

import jakarta.persistence.Column;
import com.example.spacemission.visitor.MissionVisitor;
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

    @Override
    public void accept(MissionVisitor visitor) {
        visitor.visit(this);
    }

    @Override
    public Fuel copy() {
        return new Fuel(kg);
    }

    @Override
    public void copyValuesFrom(ManeuverItem other) {
        if (!(other instanceof Fuel fuel)) {
            throw new IllegalArgumentException(
                    "Cannot change a Fuel into a " + other.getClass().getSimpleName());
        }
        this.kg = fuel.kg;
    }

    public double getKg() {
        return kg;
    }
}
