package com.example.spacemission.api;

import com.example.spacemission.command.NodeNotFoundException;
import com.example.spacemission.dto.CreateMissionRequest;
import com.example.spacemission.dto.MissionResponse;
import com.example.spacemission.model.Mission;
import com.example.spacemission.repository.MissionRepository;
import com.example.spacemission.simulation.SimulationRegistry;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class MissionService {

    private final MissionRepository missions;
    private final SimulationRegistry registry;

    public MissionService(MissionRepository missions, SimulationRegistry registry) {
        this.missions = missions;
        this.registry = registry;
    }

    @Transactional(readOnly = true)
    public List<MissionResponse> list() {
        return missions.findAll(Sort.by("id")).stream().map(MissionResponse::from).toList();
    }

    public MissionResponse create(CreateMissionRequest request) {
        Mission mission = missions.save(
                new Mission(request.name(), request.fuelCapacityKg(), request.deltaVBudgetMps()));
        return MissionResponse.from(mission);
    }

    @Transactional(readOnly = true)
    public MissionResponse get(long id) {
        return MissionResponse.from(find(id));
    }

    public void delete(long id) {
        missions.delete(find(id));
        registry.remove(id);
    }

    private Mission find(long id) {
        return missions.findById(id).orElseThrow(() -> new NodeNotFoundException("Mission", id));
    }
}
