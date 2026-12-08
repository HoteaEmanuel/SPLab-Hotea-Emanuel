package com.example.spacemission.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import com.example.spacemission.state.IllegalPhaseTransitionException;
import com.example.spacemission.state.PhaseStates;
import com.example.spacemission.visitor.MissionVisitor;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Entity
@Table(name = "phase")
public class Phase implements MissionComponent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PhaseStatus status = PhaseStatus.PLANNED;

    @Enumerated(EnumType.STRING)
    @Column(name = "from_location", nullable = false)
    private Location fromLocation;

    @Enumerated(EnumType.STRING)
    @Column(name = "to_location", nullable = false)
    private Location toLocation;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "mission_id", nullable = false)
    private Mission mission;

    @OneToMany(mappedBy = "phase", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<Maneuver> maneuvers = new ArrayList<>();

    protected Phase() {
    }

    public Phase(String name, Location fromLocation, Location toLocation) {
        this.name = name;
        this.fromLocation = fromLocation;
        this.toLocation = toLocation;
    }

    @Override
    public Long getId() {
        return id;
    }

    @Override
    public String getName() {
        return name;
    }

    public PhaseStatus getStatus() {
        return status;
    }

    public void edit(String name, Location fromLocation, Location toLocation) {
        this.name = name;
        this.fromLocation = fromLocation;
        this.toLocation = toLocation;
    }

    public void start() {
        status = PhaseStates.of(status).start().status();
    }

    public void complete() {
        status = PhaseStates.of(status).complete().status();
    }



    public void reset() {
        status = PhaseStates.of(status).reset().status();
    }

    public void checkEditable() {
        if (!PhaseStates.of(status).canEdit()) {
            throw new IllegalPhaseTransitionException(status, "edit");
        }
    }

    public Location getFromLocation() {
        return fromLocation;
    }

    public Location getToLocation() {
        return toLocation;
    }

    public Mission getMission() {
        return mission;
    }

    void setMission(Mission mission) {
        this.mission = mission;
    }

    @Override
    public void accept(MissionVisitor visitor) {
        visitor.visit(this);
    }

    @Override
    public List<Maneuver> getChildren() {
        return getManeuvers();
    }

    public List<Maneuver> getManeuvers() {
        return Collections.unmodifiableList(maneuvers);
    }

    public void addManeuver(Maneuver maneuver) {
        maneuver.setPhase(this);
        maneuvers.add(maneuver);
    }

    public void removeManeuver(Maneuver maneuver) {
        maneuvers.remove(maneuver);
        maneuver.setPhase(null);
    }
}
