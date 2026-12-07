package com.example.spacemission.command;

public class NodeNotFoundException extends RuntimeException {

    public NodeNotFoundException(String type, long id) {
        super(type + " not found: " + id);
    }
}
