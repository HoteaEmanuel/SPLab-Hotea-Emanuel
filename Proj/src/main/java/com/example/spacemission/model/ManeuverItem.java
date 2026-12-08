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

import java.util.List;

@Entity
@Table(name = "maneuver_item")
@Inheritance(strategy = InheritanceType.JOINED)
public abstract class ManeuverItem implements MissionComponent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "maneuver_id", nullable = false)
    private Maneuver maneuver;

    @Override
    public Long getId() {
        return id;
    }

    @Override
    public List<MissionComponent> getChildren() {
        return List.of();
    }

    public abstract ManeuverItem copy();

    public abstract void copyValuesFrom(ManeuverItem other);

    public Maneuver getManeuver() {
        return maneuver;
    }

    void setManeuver(Maneuver maneuver) {
        this.maneuver = maneuver;
    }
}
