package com.ilgarscode.edurank.dto.error;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDateTime;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponseDto(
        LocalDateTime timestamp,
        int status,
        String error,
        String message,
        String path,
        Map<String, String> fieldErrors
) {

    public static ErrorResponseDto of(
            int status,
            String error,
            String message,
            String path
    ) {
        return new ErrorResponseDto(
                LocalDateTime.now(), status, error, message, path, null
        );
    }
}
