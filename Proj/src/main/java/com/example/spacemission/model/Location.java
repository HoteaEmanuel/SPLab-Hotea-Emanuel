package com.example.spacemission.model;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;

public enum Location {

    EARTH("Earth", Kind.BODY, null),
    LEO("Low Earth orbit", Kind.ORBIT, EARTH),
    GEO("Geostationary orbit", Kind.ORBIT, EARTH),
    MOON("Moon", Kind.BODY, null),
    LLO("Low lunar orbit", Kind.ORBIT, MOON),
    MARS("Mars", Kind.BODY, null),
    LMO("Low Mars orbit", Kind.ORBIT, MARS),
    VENUS("Venus", Kind.BODY, null),
    LVO("Low Venus orbit", Kind.ORBIT, VENUS);

    public enum Kind {
        BODY, ORBIT
    }

    private final String label;
    private final Kind kind;
    private final Location parent;

    Location(String label, Kind kind, Location parent) {
        this.label = label;
        this.kind = kind;
        this.parent = parent;
    }

    public String label() {
        return label;
    }

    public Kind kind() {
        return kind;
    }

    public Optional<Location> parent() {
        return Optional.ofNullable(parent);
    }

    public static Location parse(String code) {
        String trimmed = code.trim();
        try {
            return valueOf(trimmed.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            String valid = Arrays.stream(values()).map(Location::name).collect(Collectors.joining(", "));
            throw new IllegalArgumentException("Unknown location: " + trimmed + " (valid: " + valid + ")");
        }
    }
}
