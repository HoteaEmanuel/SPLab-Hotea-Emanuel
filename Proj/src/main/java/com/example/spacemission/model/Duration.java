package com.example.spacemission.model;

import jakarta.persistence.Column;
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

    public double getHours() {
        return hours;
    }
}
