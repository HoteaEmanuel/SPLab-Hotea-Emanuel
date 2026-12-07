package com.example.spacemission.command;

public record NodeRef(Kind kind, long id) {

    public enum Kind {
        PHASE, MANEUVER, ITEM
    }
}
