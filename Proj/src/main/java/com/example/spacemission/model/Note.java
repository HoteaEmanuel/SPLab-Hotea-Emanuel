package com.example.spacemission.model;

import jakarta.persistence.Column;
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

    public String getText() {
        return text;
    }
}
