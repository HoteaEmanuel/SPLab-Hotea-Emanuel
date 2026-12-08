package com.example.spacemission.service;

public class HistoryEmptyException extends RuntimeException {

    public HistoryEmptyException(String action) {
        super("Nothing to " + action);
    }
}
