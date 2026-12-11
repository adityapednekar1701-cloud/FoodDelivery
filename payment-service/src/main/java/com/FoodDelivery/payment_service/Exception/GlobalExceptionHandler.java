package com.FoodDelivery.payment_service.Exception;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;

@RestControllerAdvice
public class GlobalExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	@ExceptionHandler(ResourceNotFoundException.class)
	public ResponseEntity<Map<String, Object>> handleNotFound(ResourceNotFoundException ex) {
		return buildResponse(HttpStatus.NOT_FOUND, ex.getMessage());
	}

	@ExceptionHandler(PaymentConflictException.class)
	public ResponseEntity<Map<String, Object>> handleConflict(PaymentConflictException ex) {
		return buildResponse(HttpStatus.CONFLICT, ex.getMessage());
	}

	@ExceptionHandler(DataIntegrityViolationException.class)
	public ResponseEntity<Map<String, Object>> handleDuplicateKey(DataIntegrityViolationException ex) {
		return buildResponse(HttpStatus.CONFLICT, "Duplicate request detected (idempotency key conflict)");
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<Map<String, Object>> handleValidation(MethodArgumentNotValidException ex) {
		String details = ex.getBindingResult().getFieldErrors().stream()
				.map(err -> err.getField() + ": " + err.getDefaultMessage()).collect(Collectors.joining(", "));
		return buildResponse(HttpStatus.BAD_REQUEST, details);
	}

	@ExceptionHandler(MissingRequestHeaderException.class)
	public ResponseEntity<Map<String, Object>> handleMissingHeader(MissingRequestHeaderException ex) {
		return buildResponse(HttpStatus.BAD_REQUEST, "Missing required header: " + ex.getHeaderName());
	}

	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	public ResponseEntity<Map<String, Object>> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
		return buildResponse(HttpStatus.BAD_REQUEST, "Invalid parameter value for: " + ex.getName());
	}

	private ResponseEntity<Map<String, Object>> buildResponse(HttpStatus status, String message) {
		return ResponseEntity.status(status).body(Map.of("timestamp", LocalDateTime.now(), "status", status.value(),
				"error", status.getReasonPhrase(), "message", message));
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<Map<String, Object>> handleUnreadable(HttpMessageNotReadableException ex) {
		return buildResponse(HttpStatus.BAD_REQUEST, "Malformed JSON or invalid value in request body");
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<Map<String, Object>> handleUnexpected(Exception ex) {
		if (ex instanceof ErrorResponse er) { // 404, 405, 415... raised by Spring MVC itself
			return buildResponse(HttpStatus.valueOf(er.getStatusCode().value()), er.getBody().getDetail());
		}
		log.error("Unexpected error", ex);
		return buildResponse(HttpStatus.INTERNAL_SERVER_ERROR, "Something went wrong");
	}

	@ExceptionHandler(PaymentVerificationException.class)
	public ResponseEntity<Map<String, Object>> handleVerification(PaymentVerificationException ex) {
		return buildResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
	}

	@ExceptionHandler(PaymentGatewayException.class)
	public ResponseEntity<Map<String, Object>> handleGateway(PaymentGatewayException ex) {
		log.error("Razorpay error", ex);
		return buildResponse(HttpStatus.BAD_GATEWAY, "Payment provider error, please try again");
	}
}
