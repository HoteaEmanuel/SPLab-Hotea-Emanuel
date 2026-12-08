package com.example.spacemission.model;

import jakarta.persistence.Column;
import com.example.spacemission.visitor.MissionVisitor;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

@Entity
@Table(name = "diagram")
public class Diagram extends ManeuverItem {

    @Enumerated(EnumType.STRING)
    @Column(name = "kind", nullable = false)
    private DiagramKind kind;

    @Column(name = "caption")
    private String caption;

    protected Diagram() {
    }

    public Diagram(DiagramKind kind, String caption) {
        this.kind = kind;
        this.caption = caption;
    }

    @Override
    public String getName() {
        return "Diagram " + kind;
    }

    @Override
    public void accept(MissionVisitor visitor) {
        visitor.visit(this);
    }

    @Override
    public Diagram copy() {
        return new Diagram(kind, caption);
    }

    @Override
    public void copyValuesFrom(ManeuverItem other) {
        if (!(other instanceof Diagram diagram)) {
            throw new IllegalArgumentException(
                    "Cannot change a Diagram into a " + other.getClass().getSimpleName());
        }
        this.kind = diagram.kind;
        this.caption = diagram.caption;
    }

    public DiagramKind getKind() {
        return kind;
    }

    public String getCaption() {
        return caption;
    }
}
