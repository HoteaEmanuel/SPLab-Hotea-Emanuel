package com.example.spacemission.exception;

public record ErrorBody(int status, String error, String message, String rule) {
}
