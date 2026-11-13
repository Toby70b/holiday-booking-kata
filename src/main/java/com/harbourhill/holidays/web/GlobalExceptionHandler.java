package com.harbourhill.holidays.web;

import com.harbourhill.holidays.loyalty.InsufficientPointsException;
import com.harbourhill.holidays.service.BookingNotFoundException;
import com.harbourhill.holidays.service.BookingStateException;
import com.harbourhill.holidays.service.BookingValidationException;
import com.harbourhill.holidays.service.DiscountCodeException;
import com.harbourhill.holidays.service.NoAvailabilityException;
import com.harbourhill.holidays.service.SupplierException;
import com.harbourhill.holidays.web.dto.ErrorResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BookingNotFoundException.class)
    public ResponseEntity<ErrorResponse> notFound(BookingNotFoundException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ErrorResponse("NOT_FOUND", e.getMessage()));
    }

    @ExceptionHandler(BookingValidationException.class)
    public ResponseEntity<ErrorResponse> validation(BookingValidationException e) {
        return ResponseEntity.badRequest().body(new ErrorResponse("VALIDATION_FAILED", e.getMessage()));
    }

    @ExceptionHandler(DiscountCodeException.class)
    public ResponseEntity<ErrorResponse> discount(DiscountCodeException e) {
        return ResponseEntity.badRequest().body(new ErrorResponse("INVALID_DISCOUNT_CODE", e.getMessage()));
    }

    @ExceptionHandler(InsufficientPointsException.class)
    public ResponseEntity<ErrorResponse> points(InsufficientPointsException e) {
        return ResponseEntity.badRequest().body(new ErrorResponse("INSUFFICIENT_POINTS", e.getMessage()));
    }

    @ExceptionHandler(BookingStateException.class)
    public ResponseEntity<ErrorResponse> state(BookingStateException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new ErrorResponse("CONFLICT", e.getMessage()));
    }

    @ExceptionHandler(NoAvailabilityException.class)
    public ResponseEntity<ErrorResponse> noAvailability(NoAvailabilityException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ErrorResponse("NO_AVAILABILITY", e.getMessage(), e.getBookingReference(), LocalDateTime.now()));
    }

    @ExceptionHandler(SupplierException.class)
    public ResponseEntity<ErrorResponse> supplier(SupplierException e) {
        log.error("Supplier {} error", e.getSupplierCode(), e);
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                .body(new ErrorResponse("SUPPLIER_ERROR", "We could not complete this with " + e.getSupplierCode()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> invalid(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + " " + error.getDefaultMessage())
                .collect(Collectors.joining(", "));
        return ResponseEntity.badRequest().body(new ErrorResponse("VALIDATION_FAILED", message));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> unreadable(HttpMessageNotReadableException e) {
        return ResponseEntity.badRequest().body(new ErrorResponse("VALIDATION_FAILED", "Request body could not be read"));
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ErrorResponse> status(ResponseStatusException e) {
        return ResponseEntity.status(e.getStatusCode()).body(new ErrorResponse(e.getStatusCode().toString(), e.getReason()));
    }
}
