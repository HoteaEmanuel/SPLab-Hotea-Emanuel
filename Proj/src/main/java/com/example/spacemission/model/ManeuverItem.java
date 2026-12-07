package com.example.spacemission.model;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "maneuver_item")
@Inheritance(strategy = InheritanceType.JOINED)
public abstract class ManeuverItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "maneuver_id", nullable = false)
    private Maneuver maneuver;

    public Long getId() {
        return id;
    }

    public Maneuver getManeuver() {
        return maneuver;
    }

    void setManeuver(Maneuver maneuver) {
        this.maneuver = maneuver;
    }
}
