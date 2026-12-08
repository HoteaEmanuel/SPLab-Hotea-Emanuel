package com.example.spacemission.dto;

import jakarta.validation.constraints.NotNull;

public record GotoRequest(@NotNull(message = "maneuverId must not be null") Long maneuverId) {
}
