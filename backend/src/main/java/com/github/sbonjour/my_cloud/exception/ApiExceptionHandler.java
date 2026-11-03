package com.github.sbonjour.my_cloud.exception;

import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, String>> handleUnreadable(HttpMessageNotReadableException ex) {
        String msg = String.valueOf(ex.getMessage());
        if (msg.contains("Invalid mime type")) {
            return ResponseEntity.badRequest().body(Map.of("message", "Invalid media type"));
        }
        return ResponseEntity.badRequest().body(Map.of("message", "Malformed request"));
    }
}
