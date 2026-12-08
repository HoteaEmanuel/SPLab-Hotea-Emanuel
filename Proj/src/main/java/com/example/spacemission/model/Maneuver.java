package com.example.spacemission.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import com.example.spacemission.visitor.MissionVisitor;
import jakarta.persistence.Entity;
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
@Table(name = "maneuver")
public class Maneuver implements MissionComponent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "phase_id", nullable = false)
    private Phase phase;

    @OneToMany(mappedBy = "maneuver", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<ManeuverItem> items = new ArrayList<>();

    protected Maneuver() {
    }

    public Maneuver(String name) {
        this.name = name;
    }

    @Override
    public Long getId() {
        return id;
    }

    @Override
    public String getName() {
        return name;
    }

    public void rename(String name) {
        this.name = name;
    }

    public Phase getPhase() {
        return phase;
    }

    void setPhase(Phase phase) {
        this.phase = phase;
    }

    @Override
    public void accept(MissionVisitor visitor) {
        visitor.visit(this);
    }

    @Override
    public List<ManeuverItem> getChildren() {
        return getItems();
    }

    public List<ManeuverItem> getItems() {
        return Collections.unmodifiableList(items);
    }

    public void addItem(ManeuverItem item) {
        item.setManeuver(this);
        items.add(item);
    }

    public void removeItem(ManeuverItem item) {
        items.remove(item);
        item.setManeuver(null);
    }
}
