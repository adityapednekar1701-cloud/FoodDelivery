package com.FoodDelivery.order_service.Exception;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import feign.FeignException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;

@RestControllerAdvice
public class GlobalExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	@ExceptionHandler(ResourceNotFoundException.class)
	public ResponseEntity<Map<String, Object>> handleNotFound(ResourceNotFoundException ex) {
		return build(HttpStatus.NOT_FOUND, ex.getMessage());
	}

	@ExceptionHandler(InvalidStatusTransitionException.class)
	public ResponseEntity<Map<String, Object>> handleConflict(InvalidStatusTransitionException ex) {
		return build(HttpStatus.CONFLICT, ex.getMessage());
	}

	@ExceptionHandler(OrderConflictException.class)
	public ResponseEntity<Map<String, Object>> handleOrderConflict(OrderConflictException ex) {
		return build(HttpStatus.CONFLICT, ex.getMessage());
	}

	@ExceptionHandler(CallNotPermittedException.class)
	public ResponseEntity<Map<String, Object>> handleCircuitOpen(CallNotPermittedException ex) {
		return build(HttpStatus.SERVICE_UNAVAILABLE, "Payment service is temporarily unavailable");
	}

	@ExceptionHandler(FeignException.class)
	public ResponseEntity<Map<String, Object>> handleFeignException(FeignException ex) {
		String url = ex.request() != null ? ex.request().url() : "";
		boolean payment = url.contains("/api/payments");
		int code = ex.status();

		if (code == 400 && payment) {
			return build(HttpStatus.BAD_REQUEST, "Payment could not be verified");
		}

		if (code == 404) {
			return build(HttpStatus.NOT_FOUND, payment ? "Payment not found" : "Restaurant or menu item not found");
		}
		if (code == 409) {
			return build(HttpStatus.CONFLICT,
					payment ? "Payment conflict (the order may already be paid)" : "Restaurant is currently closed");
		}
		if (code >= 400 && code < 500) {
			return build(HttpStatus.BAD_REQUEST,
					"Invalid request to " + (payment ? "payment" : "restaurant") + " service");
		}
		// 5xx, timeouts and connection failures (status -1)
		return build(HttpStatus.SERVICE_UNAVAILABLE,
				(payment ? "Payment" : "Restaurant") + " service is temporarily unavailable");
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<Map<String, Object>> handleValidation(MethodArgumentNotValidException ex) {
		String msg = ex.getBindingResult().getFieldErrors().stream()
				.map(e -> e.getField() + ": " + e.getDefaultMessage()).collect(Collectors.joining(", "));
		return build(HttpStatus.BAD_REQUEST, msg);
	}

	@ExceptionHandler(MissingRequestHeaderException.class)
	public ResponseEntity<Map<String, Object>> handleMissingHeader(MissingRequestHeaderException ex) {
		return build(HttpStatus.BAD_REQUEST, "Missing required header: " + ex.getHeaderName());
	}

	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	public ResponseEntity<Map<String, Object>> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
		return build(HttpStatus.BAD_REQUEST, "Invalid value for parameter: " + ex.getName());
	}

	// concurrent duplicate request with the same Idempotency-Key
	@ExceptionHandler(DataIntegrityViolationException.class)
	public ResponseEntity<Map<String, Object>> handleDuplicate(DataIntegrityViolationException ex) {
		return build(HttpStatus.CONFLICT, "Duplicate or conflicting request, please retry");
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<Map<String, Object>> handleUnreadable(HttpMessageNotReadableException ex) {
		return build(HttpStatus.BAD_REQUEST, "Malformed JSON or invalid value in request body");
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<Map<String, Object>> handleUnexpected(Exception ex) {
		if (ex instanceof ErrorResponse er) { // missing param, 404, 405, 415... raised by Spring MVC
			return build(HttpStatus.valueOf(er.getStatusCode().value()), er.getBody().getDetail());
		}
		log.error("Unexpected error", ex);
		return build(HttpStatus.INTERNAL_SERVER_ERROR, "Something went wrong");
	}

	private ResponseEntity<Map<String, Object>> build(HttpStatus status, String message) {
		Map<String, Object> body = new LinkedHashMap<>();
		body.put("timestamp", LocalDateTime.now().toString());
		body.put("status", status.value());
		body.put("error", status.getReasonPhrase());
		body.put("message", message);
		return ResponseEntity.status(status).body(body);
	}
}
