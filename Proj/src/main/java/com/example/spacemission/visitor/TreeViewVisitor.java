package com.example.spacemission.visitor;

import com.example.spacemission.model.DeltaV;
import com.example.spacemission.model.Diagram;
import com.example.spacemission.model.Duration;
import com.example.spacemission.model.Fuel;
import com.example.spacemission.model.Maneuver;
import com.example.spacemission.model.Mission;
import com.example.spacemission.model.MissionComponent;
import com.example.spacemission.model.Note;
import com.example.spacemission.model.Phase;

public class TreeViewVisitor implements MissionVisitor {

    private static final String INDENT = "  ";

    private final StringBuilder out = new StringBuilder();
    private int depth;

    public String getResult() {
        return out.toString();
    }

    @Override
    public void visit(Mission mission) {
        line("Mission: " + mission.getName() + " (fuel " + number(mission.getFuelCapacityKg())
                + " kg, Δv " + number(mission.getDeltaVBudgetMps()) + " m/s)");
        descend(mission);
    }

    @Override
    public void visit(Phase phase) {
        line("Phase: " + phase.getName() + " [" + phase.getFromLocation() + " → " + phase.getToLocation()
                + ", " + phase.getStatus() + "]");
        descend(phase);
    }

    @Override
    public void visit(Maneuver maneuver) {
        line("Maneuver: " + maneuver.getName());
        descend(maneuver);
    }

    @Override
    public void visit(Note note) {
        line("Note: " + note.getText());
    }

    @Override
    public void visit(Diagram diagram) {
        String caption = diagram.getCaption();
        line("Diagram: " + diagram.getKind() + (caption == null || caption.isBlank() ? "" : " - " + caption));
    }

    @Override
    public void visit(Fuel fuel) {
        line("Fuel " + number(fuel.getKg()) + " kg");
    }

    @Override
    public void visit(DeltaV deltaV) {
        line("Delta-v " + number(deltaV.getMps()) + " m/s");
    }

    @Override
    public void visit(Duration duration) {
        line("Duration " + number(duration.getHours()) + " h");
    }

    private void descend(MissionComponent node) {
        depth++;
        for (MissionComponent child : node.getChildren()) {
            child.accept(this);
        }
        depth--;
    }

    private void line(String text) {
        out.append(INDENT.repeat(depth)).append(text).append('\n');
    }

    private static String number(double value) {
        return value == Math.rint(value) ? Long.toString((long) value) : Double.toString(value);
    }
}
