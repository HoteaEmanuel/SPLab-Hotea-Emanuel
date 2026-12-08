package com.example.spacemission.controller;

import com.example.spacemission.dto.LocationResponse;
import com.example.spacemission.model.Location;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/api/locations")
public class LocationController {

    @GetMapping
    public List<LocationResponse> list() {
        return Arrays.stream(Location.values()).map(LocationResponse::from).toList();
    }
}
