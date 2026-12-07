package com.example.spacemission.command;

import com.example.spacemission.model.Maneuver;
import com.example.spacemission.model.ManeuverItem;
import com.example.spacemission.model.Mission;
import com.example.spacemission.validation.ValidationRequest;

import java.util.Map;
import java.util.Optional;

public class AddItemCommand implements Command {

    private final CommandContext context;
    private long maneuverId;
    private final String type;
    private final Map<String, Object> params;
    private Long itemId;
    private String itemName;

    public AddItemCommand(CommandContext context, long maneuverId, String type, Map<String, Object> params) {
        this.context = context;
        this.maneuverId = maneuverId;
        this.type = type;
        this.params = params;
    }

    @Override
    public void execute() {
        Maneuver maneuver = context.store().maneuver(maneuverId);
        maneuver.getPhase().checkEditable();
        Mission mission = maneuver.getPhase().getMission();
        ManeuverItem item = context.factory().createItem(type, params);
        context.validation().handle(ValidationRequest.addItem(mission, item));
        maneuver.addItem(item);
        context.store().flush();
        itemId = item.getId();
        itemName = item.getName();
    }

    @Override
    public void undo() {
        if (itemId == null) {
            throw new IllegalStateException("Nothing to undo: the item was not added");
        }
        ManeuverItem item = context.store().item(itemId);
        item.getManeuver().getPhase().checkEditable();
        item.getManeuver().removeItem(item);
        itemId = null;
    }

    @Override
    public Optional<NodeRef> created() {
        return Optional.ofNullable(itemId).map(id -> new NodeRef(NodeRef.Kind.ITEM, id));
    }

    @Override
    public void onNodeRecreated(NodeRef old, NodeRef now) {
        if (old.kind() == NodeRef.Kind.MANEUVER && old.id() == maneuverId) {
            maneuverId = now.id();
        }
    }

    @Override
    public String describe() {
        return "Add " + (itemName != null ? itemName : type) + " to maneuver " + maneuverId;
    }
}
