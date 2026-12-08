package com.example.spacemission.simulation;

import com.example.spacemission.visitor.Totals;

public record SimulationStep(int index, long phaseId, long maneuverId, Totals own, Totals cumulative) {
}
