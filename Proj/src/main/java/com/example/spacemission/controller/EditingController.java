package com.example.spacemission.controller;

import com.example.spacemission.dto.CreatedResponse;
import com.example.spacemission.dto.HistoryResponse;
import com.example.spacemission.dto.ItemRequest;
import com.example.spacemission.dto.ManeuverRequest;
import com.example.spacemission.dto.PhaseRequest;
import com.example.spacemission.service.EditingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class EditingController {

    private final EditingService service;

    public EditingController(EditingService service) {
        this.service = service;
    }

    @PostMapping("/missions/{missionId}/phases")
    @ResponseStatus(HttpStatus.CREATED)
    public CreatedResponse addPhase(@PathVariable long missionId, @Valid @RequestBody PhaseRequest request) {
        return new CreatedResponse(service.addPhase(missionId, request));
    }

    @PostMapping("/phases/{phaseId}/maneuvers")
    @ResponseStatus(HttpStatus.CREATED)
    public CreatedResponse addManeuver(@PathVariable long phaseId, @Valid @RequestBody ManeuverRequest request) {
        return new CreatedResponse(service.addManeuver(phaseId, request));
    }

    @PostMapping("/maneuvers/{maneuverId}/items")
    @ResponseStatus(HttpStatus.CREATED)
    public CreatedResponse addItem(@PathVariable long maneuverId, @Valid @RequestBody ItemRequest request) {
        return new CreatedResponse(service.addItem(maneuverId, request));
    }

    @PutMapping("/phases/{phaseId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void editPhase(@PathVariable long phaseId, @Valid @RequestBody PhaseRequest request) {
        service.editPhase(phaseId, request);
    }

    @PutMapping("/maneuvers/{maneuverId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void editManeuver(@PathVariable long maneuverId, @Valid @RequestBody ManeuverRequest request) {
        service.editManeuver(maneuverId, request);
    }

    @PutMapping("/items/{itemId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void editItem(@PathVariable long itemId, @Valid @RequestBody ItemRequest request) {
        service.editItem(itemId, request);
    }

    @PostMapping("/missions/{missionId}/undo")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void undo(@PathVariable long missionId) {
        service.undo(missionId);
    }

    @PostMapping("/missions/{missionId}/redo")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void redo(@PathVariable long missionId) {
        service.redo(missionId);
    }

    @GetMapping("/missions/{missionId}/history")
    public HistoryResponse history(@PathVariable long missionId) {
        return service.history(missionId);
    }
}
