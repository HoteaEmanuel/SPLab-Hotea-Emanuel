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

    public double getKg() {
        return kg;
    }
}
