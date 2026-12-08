package com.example.spacemission.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import com.example.spacemission.visitor.MissionVisitor;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Entity
@Table(name = "mission")
public class Mission implements MissionComponent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(name = "fuel_capacity_kg", nullable = false)
    private double fuelCapacityKg;

    @Column(name = "delta_v_budget_mps", nullable = false)
    private double deltaVBudgetMps;

    @OneToMany(mappedBy = "mission", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<Phase> phases = new ArrayList<>();

    protected Mission() {
    }

    public Mission(String name, double fuelCapacityKg, double deltaVBudgetMps) {
        this.name = name;
        this.fuelCapacityKg = fuelCapacityKg;
        this.deltaVBudgetMps = deltaVBudgetMps;
    }

    @Override
    public Long getId() {
        return id;
    }

    @Override
    public String getName() {
        return name;
    }

    public double getFuelCapacityKg() {
        return fuelCapacityKg;
    }

    public double getDeltaVBudgetMps() {
        return deltaVBudgetMps;
    }

    public void update(String name, double fuelCapacityKg, double deltaVBudgetMps) {
        this.name = name;
        this.fuelCapacityKg = fuelCapacityKg;
        this.deltaVBudgetMps = deltaVBudgetMps;
    }

    @Override
    public void accept(MissionVisitor visitor) {
        visitor.visit(this);
    }

    @Override
    public List<Phase> getChildren() {
        return getPhases();
    }

    public List<Phase> getPhases() {
        return Collections.unmodifiableList(phases);
    }

    public void addPhase(Phase phase) {
        phase.setMission(this);
        phases.add(phase);
    }

    public void removePhase(Phase phase) {
        phases.remove(phase);
        phase.setMission(null);
    }
}
