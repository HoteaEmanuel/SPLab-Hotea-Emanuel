package com.example.spacemission.model;

import jakarta.persistence.Column;
import com.example.spacemission.visitor.MissionVisitor;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "delta_v")
public class DeltaV extends ManeuverItem {

    @Column(name = "mps", nullable = false)
    private double mps;

    protected DeltaV() {
    }

    public DeltaV(double mps) {
        this.mps = mps;
    }

    @Override
    public String getName() {
        return "Delta-v " + mps + " m/s";
    }

    @Override
    public void accept(MissionVisitor visitor) {
        visitor.visit(this);
    }

    public double getMps() {
        return mps;
    }
}
