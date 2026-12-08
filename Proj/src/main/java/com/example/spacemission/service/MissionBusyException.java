package com.example.spacemission.service;

public class MissionBusyException extends RuntimeException {

    public MissionBusyException() {
        super("Reset the mission before editing");
    }
}
