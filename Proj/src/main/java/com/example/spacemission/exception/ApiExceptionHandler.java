package com.example.spacemission.exception;

import com.example.spacemission.command.NodeNotFoundException;
import com.example.spacemission.service.HistoryEmptyException;
import com.example.spacemission.service.MissionBusyException;
import com.example.spacemission.simulation.SimulationStateException;
import com.example.spacemission.state.IllegalPhaseTransitionException;
import com.example.spacemission.validation.ValidationException;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.stream.Collectors;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(NodeNotFoundException.class)
    public ResponseEntity<ErrorBody> notFound(NodeNotFoundException e) {
        return respond(HttpStatus.NOT_FOUND, e.getMessage(), null);
    }

    @ExceptionHandler(ValidationException.class)
    public ResponseEntity<ErrorBody> invalid(ValidationException e) {
        return respond(HttpStatus.UNPROCESSABLE_ENTITY, e.getMessage(), e.getRule());
    }

    @ExceptionHandler({IllegalPhaseTransitionException.class, MissionBusyException.class,
            HistoryEmptyException.class, SimulationStateException.class})
    public ResponseEntity<ErrorBody> conflict(RuntimeException e) {
        return respond(HttpStatus.CONFLICT, e.getMessage(), null);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorBody> invalidFields(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getDefaultMessage())
                .sorted()
                .collect(Collectors.joining("; "));
        return respond(HttpStatus.BAD_REQUEST, message, null);
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ErrorBody> invalidParameters(HandlerMethodValidationException e) {
        String message = e.getAllErrors().stream()
                .map(MessageSourceResolvable::getDefaultMessage)
                .sorted()
                .collect(Collectors.joining("; "));
        return respond(HttpStatus.BAD_REQUEST, message, null);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorBody> wrongType(MethodArgumentTypeMismatchException e) {
        Class<?> type = e.getRequiredType();
        boolean wholeNumber = type == int.class || type == long.class
                || type == Integer.class || type == Long.class;
        String message = wholeNumber
                ? e.getName() + " must be a whole number"
                : e.getName() + " has an invalid value: " + e.getValue();
        return respond(HttpStatus.BAD_REQUEST, message, null);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorBody> badRequest(IllegalArgumentException e) {
        return respond(HttpStatus.BAD_REQUEST, e.getMessage(), null);
    }

    private ResponseEntity<ErrorBody> respond(HttpStatus status, String message, String rule) {
        return ResponseEntity.status(status)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new ErrorBody(status.value(), status.getReasonPhrase(), message, rule));
    }
}
