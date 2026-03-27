package com.example.backend.dto;

import java.time.LocalDateTime;
import java.util.Map;

public record ErrorResponseDTO(
    LocalDateTime timestamp,
    int status,
    String error,
    Map<String, String> fieldErrors
) {
    public static ErrorResponseDTO of(int status, String error) {
        return new ErrorResponseDTO(LocalDateTime.now(), status, error, null);
    }

    public static ErrorResponseDTO ofValidation(int status, Map<String, String> fieldErrors) {
        return new ErrorResponseDTO(LocalDateTime.now(), status, "Erro de validacao", fieldErrors);
    }
}
