package com.example.spacemission.dto;

import com.example.spacemission.visitor.Totals;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public record TreeNode(
        Type type,
        long id,
        String name,
        Map<String, Object> data,
        Totals totals,
        int childCount,
        List<TreeNode> children) {

    public enum Type {
        MISSION, PHASE, MANEUVER, FUEL, DELTA_V, DURATION, NOTE, DIAGRAM
    }

    public TreeNode {
        data = Collections.unmodifiableMap(new LinkedHashMap<>(data));
        children = List.copyOf(children);
    }
}
