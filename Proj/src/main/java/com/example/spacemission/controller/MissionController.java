package com.example.spacemission.controller;

import com.example.spacemission.dto.MissionRequest;
import com.example.spacemission.dto.MissionResponse;
import com.example.spacemission.dto.SummaryResponse;
import com.example.spacemission.dto.TreeNode;
import com.example.spacemission.service.MissionService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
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
    public ResponseEntity<MissionResponse> create(@Valid @RequestBody MissionRequest request) {
        MissionResponse created = service.create(request);
        return ResponseEntity.created(URI.create("/api/missions/" + created.id())).body(created);
    }

    @GetMapping("/{id}")
    public MissionResponse get(@PathVariable long id) {
        return service.get(id);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Void> update(@PathVariable long id, @Valid @RequestBody MissionRequest request) {
        service.update(id, request);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/tree")
    public TreeNode tree(@PathVariable long id,
                         @RequestParam(defaultValue = "3")
                         @Positive(message = "depth must be greater than 0") int depth) {
        return service.tree(id, depth);
    }

    @GetMapping("/{id}/summary")
    public SummaryResponse summary(@PathVariable long id) {
        return service.summary(id);
    }

    @GetMapping(value = "/{id}/view", produces = MediaType.TEXT_PLAIN_VALUE)
    public String view(@PathVariable long id) {
        return service.view(id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
