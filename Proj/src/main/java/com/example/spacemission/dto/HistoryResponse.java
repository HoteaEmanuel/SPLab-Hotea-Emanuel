package com.example.spacemission.dto;

import java.util.List;

public record HistoryResponse(List<String> undo, List<String> redo) {
}
