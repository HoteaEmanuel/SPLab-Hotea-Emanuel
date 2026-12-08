package com.example.spacemission.api;

import com.example.spacemission.dto.TreeNode;
import com.example.spacemission.model.DeltaV;
import com.example.spacemission.model.Diagram;
import com.example.spacemission.model.Duration;
import com.example.spacemission.model.Fuel;
import com.example.spacemission.model.Maneuver;
import com.example.spacemission.model.Mission;
import com.example.spacemission.model.MissionComponent;
import com.example.spacemission.model.Note;
import com.example.spacemission.model.Phase;
import com.example.spacemission.visitor.MissionSummary;
import com.example.spacemission.visitor.MissionVisitor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class JsonTreeVisitor implements MissionVisitor {

    private final MissionSummary summary;
    private final int maxDepth;
    private List<TreeNode> collected = new ArrayList<>();
    private int level;

    public JsonTreeVisitor(MissionSummary summary, int maxDepth) {
        if (maxDepth < 0) {
            throw new IllegalArgumentException("depth must not be negative");
        }
        this.summary = summary;
        this.maxDepth = maxDepth;
    }

    public TreeNode getResult() {
        return collected.get(0);
    }

    @Override
    public void visit(Mission mission) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("fuelCapacityKg", mission.getFuelCapacityKg());
        data.put("deltaVBudgetMps", mission.getDeltaVBudgetMps());
        composite(mission, TreeNode.Type.MISSION, data);
    }

    @Override
    public void visit(Phase phase) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("from", phase.getFromLocation());
        data.put("to", phase.getToLocation());
        data.put("status", phase.getStatus());
        composite(phase, TreeNode.Type.PHASE, data);
    }

    @Override
    public void visit(Maneuver maneuver) {
        composite(maneuver, TreeNode.Type.MANEUVER, Map.of());
    }

    @Override
    public void visit(Note note) {
        leaf(note, TreeNode.Type.NOTE, Map.of("text", note.getText()));
    }

    @Override
    public void visit(Diagram diagram) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("kind", diagram.getKind());
        data.put("caption", diagram.getCaption());
        leaf(diagram, TreeNode.Type.DIAGRAM, data);
    }

    @Override
    public void visit(Fuel fuel) {
        leaf(fuel, TreeNode.Type.FUEL, Map.of("kg", fuel.getKg()));
    }

    @Override
    public void visit(DeltaV deltaV) {
        leaf(deltaV, TreeNode.Type.DELTA_V, Map.of("mps", deltaV.getMps()));
    }

    @Override
    public void visit(Duration duration) {
        leaf(duration, TreeNode.Type.DURATION, Map.of("hours", duration.getHours()));
    }

    private void composite(MissionComponent node, TreeNode.Type type, Map<String, Object> data) {
        List<TreeNode> siblings = collected;
        collected = new ArrayList<>();
        if (level < maxDepth) {
            level++;
            for (MissionComponent child : node.getChildren()) {
                child.accept(this);
            }
            level--;
        }
        List<TreeNode> children = collected;
        collected = siblings;
        collected.add(new TreeNode(type, node.getId(), node.getName(), data, summary.totalsFor(node),
                node.getChildren().size(), children));
    }

    private void leaf(MissionComponent node, TreeNode.Type type, Map<String, Object> data) {
        collected.add(new TreeNode(type, node.getId(), node.getName(), data, summary.totalsFor(node),
                0, List.of()));
    }
}
