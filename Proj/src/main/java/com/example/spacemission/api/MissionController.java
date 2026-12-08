package com.example.spacemission.api;

import com.example.spacemission.dto.CreateMissionRequest;
import com.example.spacemission.dto.MissionResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/missions")
public class MissionController {

    private final MissionService service;

    public MissionController(MissionService service) {
        this.service = service;
    }

    @GetMapping
    public List<MissionResponse> list() {
        return service.list();
    }

    @PostMapping
    public ResponseEntity<MissionResponse> create(@Valid @RequestBody CreateMissionRequest request) {
        MissionResponse created = service.create(request);
        return ResponseEntity.created(URI.create("/api/missions/" + created.id())).body(created);
    }

    @GetMapping("/{id}")
    public MissionResponse get(@PathVariable long id) {
        return service.get(id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
