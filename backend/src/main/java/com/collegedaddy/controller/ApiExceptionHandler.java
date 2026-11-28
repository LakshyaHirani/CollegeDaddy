package com.collegedaddy.controller;

import java.util.*;
import org.springframework.http.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
public class ApiExceptionHandler {

  @ExceptionHandler(ResponseStatusException.class)
  public ResponseEntity<Map<String, Object>> status(ResponseStatusException e) {
    return ResponseEntity.status(e.getStatusCode()).body(
      Map.of(
        "message",
        e.getReason() == null ? "Request failed" : e.getReason()
      )
    );
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<Map<String, Object>> validation(
    MethodArgumentNotValidException e
  ) {
    String message = e
      .getBindingResult()
      .getFieldErrors()
      .stream()
      .findFirst()
      .map(x -> x.getField() + ": " + x.getDefaultMessage())
      .orElse("Invalid request");
    return ResponseEntity.badRequest().body(Map.of("message", message));
  }
}
