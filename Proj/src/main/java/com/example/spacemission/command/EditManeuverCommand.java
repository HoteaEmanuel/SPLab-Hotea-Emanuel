package com.example.spacemission.command;

import com.example.spacemission.model.Maneuver;

public class EditManeuverCommand implements Command {

    private final CommandContext context;
    private long maneuverId;
    private final String name;
    private String oldName;

    public EditManeuverCommand(CommandContext context, long maneuverId, String name) {
        this.context = context;
        this.maneuverId = maneuverId;
        this.name = name;
    }

    @Override
    public void execute() {
        Maneuver maneuver = context.store().maneuver(maneuverId);
        maneuver.getPhase().checkEditable();
        context.factory().createManeuver(name);
        oldName = maneuver.getName();
        maneuver.rename(name);
    }

    @Override
    public void undo() {
        if (oldName == null) {
            throw new IllegalStateException("Nothing to undo: the maneuver was not edited");
        }
        Maneuver maneuver = context.store().maneuver(maneuverId);
        maneuver.getPhase().checkEditable();
        maneuver.rename(oldName);
        oldName = null;
    }

    @Override
    public void onNodeRecreated(NodeRef old, NodeRef now) {
        if (old.kind() == NodeRef.Kind.MANEUVER && old.id() == maneuverId) {
            maneuverId = now.id();
        }
    }

    @Override
    public String describe() {
        return "Rename maneuver " + maneuverId + " to '" + name + "'";
    }
}
