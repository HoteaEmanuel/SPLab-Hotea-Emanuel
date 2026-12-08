package com.example.spacemission.command;

import com.example.spacemission.model.ManeuverItem;
import com.example.spacemission.model.Mission;
import com.example.spacemission.validation.ValidationRequest;

import java.util.Map;

public class EditItemCommand implements Command {

    private final CommandContext context;
    private long itemId;
    private final String type;
    private final Map<String, Object> params;
    private ManeuverItem before;

    public EditItemCommand(CommandContext context, long itemId, String type, Map<String, Object> params) {
        this.context = context;
        this.itemId = itemId;
        this.type = type;
        this.params = params;
    }

    @Override
    public void execute() {
        ManeuverItem item = context.store().item(itemId);
        item.getManeuver().getPhase().checkEditable();
        Mission mission = item.getManeuver().getPhase().getMission();
        ManeuverItem template = context.factory().createItem(type, params);
        context.validation().handle(ValidationRequest.editItem(mission, item, template));
        ManeuverItem snapshot = item.copy();
        item.copyValuesFrom(template);
        before = snapshot;
    }

    @Override
    public void undo() {
        if (before == null) {
            throw new IllegalStateException("Nothing to undo: the item was not edited");
        }
        ManeuverItem item = context.store().item(itemId);
        item.getManeuver().getPhase().checkEditable();
        item.copyValuesFrom(before);
        before = null;
    }

    @Override
    public void onNodeRecreated(NodeRef old, NodeRef now) {
        if (old.kind() == NodeRef.Kind.ITEM && old.id() == itemId) {
            itemId = now.id();
        }
    }

    @Override
    public String describe() {
        return "Edit " + type + " item " + itemId;
    }
}
