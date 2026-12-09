package com.example.spacemission.controller;

import com.example.spacemission.dto.GotoRequest;
import com.example.spacemission.dto.IncidentRateRequest;
import com.example.spacemission.dto.IncidentRateResponse;
import com.example.spacemission.dto.IncidentRequest;
import com.example.spacemission.service.SimulationService;
import com.example.spacemission.simulation.SimulationState;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/missions/{missionId}/simulation")
public class SimulationController {

    private final SimulationService service;

    public SimulationController(SimulationService service) {
        this.service = service;
    }

    @GetMapping
    public SimulationState state(@PathVariable long missionId) {
        return service.state(missionId);
    }

    @GetMapping(value = "/events", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter events(@PathVariable long missionId) {
        return service.events(missionId);
    }

    @PostMapping("/step")
    public SimulationState step(@PathVariable long missionId) {
        return service.step(missionId);
    }

    @PostMapping("/back")
    public SimulationState back(@PathVariable long missionId) {
        return service.back(missionId);
    }

    @PostMapping("/goto")
    public SimulationState goTo(@PathVariable long missionId, @Valid @RequestBody GotoRequest request) {
        return service.goTo(missionId, request.maneuverId());
    }

    @PostMapping("/play")
    public SimulationState play(@PathVariable long missionId) {
        return service.play(missionId);
    }

    @PostMapping("/pause")
    public SimulationState pause(@PathVariable long missionId) {
        return service.pause(missionId);
    }

    @PostMapping("/incidents")
    public SimulationState inject(@PathVariable long missionId, @Valid @RequestBody IncidentRequest request) {
        return service.inject(missionId, request);
    }

    @GetMapping("/incident-rate")
    public IncidentRateResponse incidentRate(@PathVariable long missionId) {
        return new IncidentRateResponse(service.incidentRate(missionId));
    }

    @PutMapping("/incident-rate")
    public IncidentRateResponse setIncidentRate(@PathVariable long missionId,
                                                @Valid @RequestBody IncidentRateRequest request) {
        return new IncidentRateResponse(service.setIncidentRate(missionId, request.rate()));
    }

    @PostMapping("/stop")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void stop(@PathVariable long missionId) {
        service.stop(missionId);
    }
}
