package com.example.spacemission.dto;

import jakarta.validation.constraints.NotBlank;

import java.util.Map;

public record ItemRequest(
        @NotBlank(message = "type must not be blank") String type,
        Map<String, Object> params) {
}
