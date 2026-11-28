package com.socialgraph.backend.common;

import java.net.URI;
import java.util.Comparator;
import java.util.List;

import com.socialgraph.backend.user.DuplicateEmailException;
import com.socialgraph.backend.user.UserNotFoundException;

import jakarta.servlet.http.HttpServletRequest;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Turns exceptions into RFC 9457 "problem details" JSON
 * (Content-Type: application/problem+json).
 *
 * <p>Extending {@link ResponseEntityExceptionHandler} gives ProblemDetail
 * responses for all of Spring MVC's own errors (405, 415, bad path variable
 * types, ...). We customise two of them and add our domain exceptions.
 * Responses never include stack traces or exception class names.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	/** One entry in the "errors" array of a 400 validation response. */
	public record FieldError(String field, String message) {
	}

	/** 400: @Valid failed. Lists every invalid field. */
	@Override
	protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		List<FieldError> errors = ex.getBindingResult().getFieldErrors().stream()
			.map(e -> new FieldError(e.getField(), e.getDefaultMessage()))
			.sorted(Comparator.comparing(FieldError::field)
				.thenComparing(FieldError::message, Comparator.nullsLast(Comparator.naturalOrder())))
			.toList();

		ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, "Request validation failed");
		problem.setTitle("Validation failed");
		problem.setProperty("errors", errors);
		return handleExceptionInternal(ex, problem, headers, status, request);
	}

	/** 400: body is missing, is not valid JSON, or has a value of the wrong type. */
	@Override
	protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		// Jackson's own message can include internal class names, so do not echo it.
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(status,
				"Request body is missing or is not valid JSON");
		problem.setTitle("Malformed request body");
		return handleExceptionInternal(ex, problem, headers, status, request);
	}

	/**
	 * Every response built by the base class passes through here: set
	 * "instance" to the request path (e.g. /api/users/42) if not already set.
	 */
	@Override
	protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers,
			HttpStatusCode statusCode, WebRequest request) {
		// Some built-in handlers (e.g. 405) pass a null body and let the base
		// class use the exception's own ProblemDetail; use it here too.
		if (body == null && ex instanceof ErrorResponse errorResponse) {
			body = errorResponse.getBody();
		}
		if (body instanceof ProblemDetail problem && problem.getInstance() == null
				&& request instanceof ServletWebRequest servletRequest) {
			problem.setInstance(URI.create(servletRequest.getRequest().getRequestURI()));
		}
		return super.handleExceptionInternal(ex, body, headers, statusCode, request);
	}

	@ExceptionHandler(UserNotFoundException.class)
	ProblemDetail handleUserNotFound(UserNotFoundException ex, HttpServletRequest request) {
		return problem(HttpStatus.NOT_FOUND, "User not found", ex.getMessage(), request);
	}

	@ExceptionHandler(DuplicateEmailException.class)
	ProblemDetail handleDuplicateEmail(DuplicateEmailException ex, HttpServletRequest request) {
		return problem(HttpStatus.CONFLICT, "Email already in use", ex.getMessage(), request);
	}

	/** Anything unexpected: log it in full, but tell the client nothing internal. */
	@ExceptionHandler(Exception.class)
	ProblemDetail handleUnexpected(Exception ex, HttpServletRequest request) {
		log.error("Unhandled exception on {} {}", request.getMethod(), request.getRequestURI(), ex);
		return problem(HttpStatus.INTERNAL_SERVER_ERROR, "Internal Server Error",
				"An unexpected error occurred", request);
	}

	private static ProblemDetail problem(HttpStatus status, String title, String detail,
			HttpServletRequest request) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
		problem.setTitle(title);
		problem.setInstance(URI.create(request.getRequestURI()));
		return problem;
	}

}
