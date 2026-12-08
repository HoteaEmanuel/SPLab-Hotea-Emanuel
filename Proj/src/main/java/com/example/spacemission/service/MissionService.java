package com.example.spacemission.service;

import com.example.spacemission.command.HistoryRegistry;
import com.example.spacemission.command.NodeNotFoundException;
import com.example.spacemission.dto.MissionRequest;
import com.example.spacemission.dto.MissionResponse;
import com.example.spacemission.dto.SummaryResponse;
import com.example.spacemission.dto.TreeNode;
import com.example.spacemission.model.Mission;
import com.example.spacemission.repository.MissionRepository;
import com.example.spacemission.simulation.SimulationRegistry;
import com.example.spacemission.visitor.JsonTreeVisitor;
import com.example.spacemission.visitor.MissionSummary;
import com.example.spacemission.visitor.SummaryVisitor;
import com.example.spacemission.visitor.TreeViewVisitor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class MissionService {

    private final MissionRepository missions;
    private final SimulationRegistry registry;
    private final HistoryRegistry histories;

    public MissionService(MissionRepository missions, SimulationRegistry registry, HistoryRegistry histories) {
        this.missions = missions;
        this.registry = registry;
        this.histories = histories;
    }

    @Transactional(readOnly = true)
    public List<MissionResponse> list() {
        return missions.findAll(Sort.by("id")).stream().map(MissionResponse::from).toList();
    }

    public MissionResponse create(MissionRequest request) {
        Mission mission = missions.save(
                new Mission(request.name(), request.fuelCapacityKg(), request.deltaVBudgetMps()));
        return MissionResponse.from(mission);
    }

    @Transactional(readOnly = true)
    public MissionResponse get(long id) {
        return MissionResponse.from(find(id));
    }

    public void update(long id, MissionRequest request) {
        Mission mission = find(id);
        if (registry.isUnderWay(id)) {
            throw new MissionBusyException();
        }
        mission.update(request.name(), request.fuelCapacityKg(), request.deltaVBudgetMps());
        registry.planChanged(id);
    }

    public void delete(long id) {
        missions.delete(find(id));
        registry.remove(id);
        histories.remove(id);
    }

    @Transactional(readOnly = true)
    public TreeNode tree(long id, int depth) {
        Mission mission = find(id);
        JsonTreeVisitor visitor = new JsonTreeVisitor(summaryOf(mission), depth);
        mission.accept(visitor);
        return visitor.getResult();
    }

    @Transactional(readOnly = true)
    public SummaryResponse summary(long id) {
        Mission mission = find(id);
        return SummaryResponse.from(mission, summaryOf(mission));
    }

    @Transactional(readOnly = true)
    public String view(long id) {
        TreeViewVisitor visitor = new TreeViewVisitor();
        find(id).accept(visitor);
        return visitor.getResult();
    }

    private MissionSummary summaryOf(Mission mission) {
        SummaryVisitor visitor = new SummaryVisitor();
        mission.accept(visitor);
        return visitor.getSummary();
    }

    private Mission find(long id) {
        return missions.findById(id).orElseThrow(() -> new NodeNotFoundException("Mission", id));
    }
}
