package com.example.spacemission.controller;

import com.example.spacemission.dto.IncidentTypeResponse;
import com.example.spacemission.simulation.IncidentType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/api/incident-types")
public class IncidentTypeController {

    // Static catalog, like the locations: the UI offers these as one-click presets.
    @GetMapping
    public List<IncidentTypeResponse> list() {
        return Arrays.stream(IncidentType.values()).map(IncidentTypeResponse::from).toList();
    }
}
