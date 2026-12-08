package com.example.spacemission.service;

import com.example.spacemission.command.AddItemCommand;
import com.example.spacemission.command.AddManeuverCommand;
import com.example.spacemission.command.AddPhaseCommand;
import com.example.spacemission.command.Command;
import com.example.spacemission.command.CommandContext;
import com.example.spacemission.command.CommandHistory;
import com.example.spacemission.command.EditItemCommand;
import com.example.spacemission.command.EditManeuverCommand;
import com.example.spacemission.command.EditPhaseCommand;
import com.example.spacemission.command.HistoryRegistry;
import com.example.spacemission.command.NodeStore;
import com.example.spacemission.dto.HistoryResponse;
import com.example.spacemission.dto.ItemRequest;
import com.example.spacemission.dto.ManeuverRequest;
import com.example.spacemission.dto.PhaseRequest;
import com.example.spacemission.model.Location;
import com.example.spacemission.simulation.SimulationRegistry;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class EditingService {

    private final NodeStore store;
    private final CommandContext context;
    private final HistoryRegistry histories;
    private final SimulationRegistry registry;

    public EditingService(NodeStore store, CommandContext context, HistoryRegistry histories,
                          SimulationRegistry registry) {
        this.store = store;
        this.context = context;
        this.histories = histories;
        this.registry = registry;
    }

    public long addPhase(long missionId, PhaseRequest request) {
        return add(missionId, new AddPhaseCommand(context, missionId, request.name(),
                Location.parse(request.from()), Location.parse(request.to())));
    }

    public long addManeuver(long phaseId, ManeuverRequest request) {
        return add(missionOfPhase(phaseId), new AddManeuverCommand(context, phaseId, request.name()));
    }

    public long addItem(long maneuverId, ItemRequest request) {
        return add(missionOfManeuver(maneuverId),
                new AddItemCommand(context, maneuverId, request.type(), request.params()));
    }

    public void editPhase(long phaseId, PhaseRequest request) {
        run(missionOfPhase(phaseId), new EditPhaseCommand(context, phaseId, request.name(),
                Location.parse(request.from()), Location.parse(request.to())));
    }

    public void editManeuver(long maneuverId, ManeuverRequest request) {
        run(missionOfManeuver(maneuverId), new EditManeuverCommand(context, maneuverId, request.name()));
    }

    public void editItem(long itemId, ItemRequest request) {
        run(missionOfItem(itemId), new EditItemCommand(context, itemId, request.type(), request.params()));
    }

    public synchronized void undo(long missionId) {
        store.mission(missionId);
        checkNotUnderWay(missionId);
        if (histories.of(missionId).undo().isEmpty()) {
            throw new HistoryEmptyException("undo");
        }
        registry.planChanged(missionId);
    }

    public synchronized void redo(long missionId) {
        store.mission(missionId);
        checkNotUnderWay(missionId);
        if (histories.of(missionId).redo().isEmpty()) {
            throw new HistoryEmptyException("redo");
        }
        registry.planChanged(missionId);
    }

    @Transactional(readOnly = true)
    public synchronized HistoryResponse history(long missionId) {
        store.mission(missionId);
        CommandHistory history = histories.of(missionId);
        return new HistoryResponse(history.undoDescriptions(), history.redoDescriptions());
    }

    private long add(long missionId, Command command) {
        run(missionId, command);
        return command.created().orElseThrow().id();
    }

    private synchronized void run(long missionId, Command command) {
        checkNotUnderWay(missionId);
        histories.of(missionId).run(command);
        registry.planChanged(missionId);
    }

    private void checkNotUnderWay(long missionId) {
        if (registry.isUnderWay(missionId)) {
            throw new MissionBusyException();
        }
    }

    private long missionOfPhase(long phaseId) {
        return store.phase(phaseId).getMission().getId();
    }

    private long missionOfManeuver(long maneuverId) {
        return store.maneuver(maneuverId).getPhase().getMission().getId();
    }

    private long missionOfItem(long itemId) {
        return store.item(itemId).getManeuver().getPhase().getMission().getId();
    }
}
