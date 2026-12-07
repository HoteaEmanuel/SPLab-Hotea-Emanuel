package com.example.spacemission.command;

import com.example.spacemission.model.Location;
import com.example.spacemission.model.Mission;
import com.example.spacemission.model.Phase;
import com.example.spacemission.validation.ValidationRequest;

import java.util.Optional;

public class AddPhaseCommand implements Command {

    private final CommandContext context;
    private final long missionId;
    private final String name;
    private final Location from;
    private final Location to;
    private Long phaseId;

    public AddPhaseCommand(CommandContext context, long missionId, String name, Location from, Location to) {
        this.context = context;
        this.missionId = missionId;
        this.name = name;
        this.from = from;
        this.to = to;
    }

    @Override
    public void execute() {
        Mission mission = context.store().mission(missionId);
        Phase phase = context.factory().createPhase(name, from, to);
        context.validation().handle(ValidationRequest.addPhase(mission, phase));
        mission.addPhase(phase);
        context.store().flush();
        phaseId = phase.getId();
    }

    @Override
    public void undo() {
        if (phaseId == null) {
            throw new IllegalStateException("Nothing to undo: the phase was not added");
        }
        Phase phase = context.store().phase(phaseId);
        phase.getMission().removePhase(phase);
        phaseId = null;
    }

    @Override
    public Optional<NodeRef> created() {
        return Optional.ofNullable(phaseId).map(id -> new NodeRef(NodeRef.Kind.PHASE, id));
    }

    @Override
    public String describe() {
        return "Add phase '" + name + "' (" + from + " → " + to + ")";
    }
}
