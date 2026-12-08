package com.example.spacemission.model;

import jakarta.persistence.Column;
import com.example.spacemission.visitor.MissionVisitor;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "duration")
public class Duration extends ManeuverItem {

    @Column(name = "hours", nullable = false)
    private double hours;

    protected Duration() {
    }

    public Duration(double hours) {
        this.hours = hours;
    }

    @Override
    public String getName() {
        return "Duration " + hours + " h";
    }

    @Override
    public void accept(MissionVisitor visitor) {
        visitor.visit(this);
    }

    @Override
    public Duration copy() {
        return new Duration(hours);
    }

    @Override
    public void copyValuesFrom(ManeuverItem other) {
        if (!(other instanceof Duration duration)) {
            throw new IllegalArgumentException(
                    "Cannot change a Duration into a " + other.getClass().getSimpleName());
        }
        this.hours = duration.hours;
    }

    public double getHours() {
        return hours;
    }
}
