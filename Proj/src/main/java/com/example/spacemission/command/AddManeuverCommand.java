package com.example.spacemission.command;

import com.example.spacemission.model.Maneuver;
import com.example.spacemission.model.Phase;

import java.util.Optional;

public class AddManeuverCommand implements Command {

    private final CommandContext context;
    private final String name;
    private long phaseId;
    private Long maneuverId;

    public AddManeuverCommand(CommandContext context, long phaseId, String name) {
        this.context = context;
        this.phaseId = phaseId;
        this.name = name;
    }

    @Override
    public void execute() {
        Phase phase = context.store().phase(phaseId);
        phase.checkEditable();
        Maneuver maneuver = context.factory().createManeuver(name);
        phase.addManeuver(maneuver);
        context.store().flush();
        maneuverId = maneuver.getId();
    }

    @Override
    public void undo() {
        if (maneuverId == null) {
            throw new IllegalStateException("Nothing to undo: the maneuver was not added");
        }
        Maneuver maneuver = context.store().maneuver(maneuverId);
        maneuver.getPhase().checkEditable();
        maneuver.getPhase().removeManeuver(maneuver);
        maneuverId = null;
    }

    @Override
    public Optional<NodeRef> created() {
        return Optional.ofNullable(maneuverId).map(id -> new NodeRef(NodeRef.Kind.MANEUVER, id));
    }

    @Override
    public void onNodeRecreated(NodeRef old, NodeRef now) {
        if (old.kind() == NodeRef.Kind.PHASE && old.id() == phaseId) {
            phaseId = now.id();
        }
    }

    @Override
    public String describe() {
        return "Add maneuver '" + name + "' to phase " + phaseId;
    }
}
