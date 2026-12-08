package com.example.spacemission.command;

import com.example.spacemission.model.Location;
import com.example.spacemission.model.Phase;
import com.example.spacemission.validation.ValidationRequest;

public class EditPhaseCommand implements Command {

    private final CommandContext context;
    private long phaseId;
    private final String name;
    private final Location from;
    private final Location to;
    private String oldName;
    private Location oldFrom;
    private Location oldTo;

    public EditPhaseCommand(CommandContext context, long phaseId, String name, Location from, Location to) {
        this.context = context;
        this.phaseId = phaseId;
        this.name = name;
        this.from = from;
        this.to = to;
    }

    @Override
    public void execute() {
        Phase phase = context.store().phase(phaseId);
        phase.checkEditable();
        Phase template = context.factory().createPhase(name, from, to);
        context.validation().handle(ValidationRequest.editPhase(phase.getMission(), phase, template));
        oldName = phase.getName();
        oldFrom = phase.getFromLocation();
        oldTo = phase.getToLocation();
        phase.edit(name, from, to);
    }

    @Override
    public void undo() {
        if (oldName == null) {
            throw new IllegalStateException("Nothing to undo: the phase was not edited");
        }
        Phase phase = context.store().phase(phaseId);
        phase.checkEditable();
        phase.edit(oldName, oldFrom, oldTo);
        oldName = null;
    }

    @Override
    public void onNodeRecreated(NodeRef old, NodeRef now) {
        if (old.kind() == NodeRef.Kind.PHASE && old.id() == phaseId) {
            phaseId = now.id();
        }
    }

    @Override
    public String describe() {
        return "Edit phase " + phaseId + " to '" + name + "' (" + from + " → " + to + ")";
    }
}
