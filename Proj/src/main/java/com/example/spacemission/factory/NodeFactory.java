package com.example.spacemission.factory;

import com.example.spacemission.model.DeltaV;
import com.example.spacemission.model.Diagram;
import com.example.spacemission.model.DiagramKind;
import com.example.spacemission.model.Duration;
import com.example.spacemission.model.Fuel;
import com.example.spacemission.model.Location;
import com.example.spacemission.model.Maneuver;
import com.example.spacemission.model.ManeuverItem;
import com.example.spacemission.model.Mission;
import com.example.spacemission.model.Note;
import com.example.spacemission.model.Phase;
import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.Map;

@Component
public class NodeFactory {

    public Phase createPhase(String name, Location from, Location to) {
        return new Phase(name, from, to);
    }

    public Maneuver createManeuver(String name) {
        return new Maneuver(name);
    }

    public ManeuverItem createItem(String type, Map<String, Object> params) {
        return switch (normalize(type)) {
            case "note" -> new Note(text(params, "text"));
            case "diagram" -> new Diagram(diagramKind(params), optionalText(params, "caption"));
            case "fuel" -> new Fuel(number(params, "kg"));
            case "delta_v" -> new DeltaV(number(params, "mps"));
            case "duration" -> new Duration(number(params, "hours"));
            default -> throw new IllegalArgumentException("Unknown item type: " + type);
        };
    }

    public Phase addPhase(Mission mission, String name, Location from, Location to) {
        Phase phase = createPhase(name, from, to);
        mission.addPhase(phase);
        return phase;
    }

    public Maneuver addManeuver(Phase phase, String name) {
        Maneuver maneuver = createManeuver(name);
        phase.addManeuver(maneuver);
        return maneuver;
    }

    public ManeuverItem addItem(Maneuver maneuver, String type, Map<String, Object> params) {
        ManeuverItem item = createItem(type, params);
        maneuver.addItem(item);
        return item;
    }

    private static String normalize(String type) {
        if (type == null) {
            throw new IllegalArgumentException("Item type is required");
        }
        return type.trim().toLowerCase(Locale.ROOT).replace('-', '_');
    }

    private static Object required(Map<String, Object> params, String key) {
        Object value = params == null ? null : params.get(key);
        if (value == null) {
            throw new IllegalArgumentException("Missing parameter: " + key);
        }
        return value;
    }

    private static double number(Map<String, Object> params, String key) {
        Object value = required(params, key);
        if (value instanceof Number n) {
            return n.doubleValue();
        }
        throw new IllegalArgumentException("Parameter '" + key + "' must be a number");
    }

    private static String text(Map<String, Object> params, String key) {
        return required(params, key).toString();
    }

    private static String optionalText(Map<String, Object> params, String key) {
        Object value = params == null ? null : params.get(key);
        return value == null ? null : value.toString();
    }

    private static DiagramKind diagramKind(Map<String, Object> params) {
        String raw = text(params, "kind");
        try {
            return DiagramKind.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Unknown diagram kind: " + raw);
        }
    }
}
