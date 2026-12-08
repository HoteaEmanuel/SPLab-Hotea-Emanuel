package com.example.spacemission.dto;

import com.example.spacemission.model.Location;

public record LocationResponse(String code, String label, Location.Kind kind, String parent) {

    public static LocationResponse from(Location location) {
        return new LocationResponse(location.name(), location.label(), location.kind(),
                location.parent().map(Location::name).orElse(null));
    }
}
