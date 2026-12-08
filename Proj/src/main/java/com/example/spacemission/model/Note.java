package com.example.spacemission.model;

import jakarta.persistence.Column;
import com.example.spacemission.visitor.MissionVisitor;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "note")
public class Note extends ManeuverItem {

    @Column(name = "text", nullable = false, length = 1000)
    private String text;

    protected Note() {
    }

    public Note(String text) {
        this.text = text;
    }

    @Override
    public String getName() {
        return text;
    }

    @Override
    public void accept(MissionVisitor visitor) {
        visitor.visit(this);
    }

    @Override
    public Note copy() {
        return new Note(text);
    }

    @Override
    public void copyValuesFrom(ManeuverItem other) {
        if (!(other instanceof Note note)) {
            throw new IllegalArgumentException(
                    "Cannot change a Note into a " + other.getClass().getSimpleName());
        }
        this.text = note.text;
    }

    public String getText() {
        return text;
    }
}
