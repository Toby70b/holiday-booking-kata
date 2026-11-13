package com.harbourhill.holidays.web.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ErrorResponse {

    private String error;
    private String message;
    private String bookingReference;
    private LocalDateTime timestamp;

    public ErrorResponse(String error, String message) {
        this(error, message, null, LocalDateTime.now());
    }
}
