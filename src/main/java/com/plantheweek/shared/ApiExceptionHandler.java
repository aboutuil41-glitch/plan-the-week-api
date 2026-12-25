package com.plantheweek.shared;

import java.util.List;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Turns exceptions into ProblemDetail responses. The parent class covers the
 * usual Spring MVC errors, such as unreadable JSON.
 */
@RestControllerAdvice
class ApiExceptionHandler extends ResponseEntityExceptionHandler {

	record FieldProblem(String field, String message) {
	}

	@ExceptionHandler
	ProblemDetail handleNotFound(NotFoundException exception) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
	}

	/** Anything unexpected. The details go to the log only, never to the client. */
	// TODO PW-53: let Spring Security's AccessDeniedException through, or it becomes a 500.
	@ExceptionHandler
	ProblemDetail handleUnexpected(Exception exception) {
		logger.error("Unexpected error", exception);
		return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "Something went wrong.");
	}

	/** Invalid request body: lists each wrong field. */
	@Override
	protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException exception,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		exception.getBody().setProperty("errors", exception.getFieldErrors().stream()
				.map(error -> new FieldProblem(error.getField(), error.getDefaultMessage()))
				.toList());
		return super.handleMethodArgumentNotValid(exception, headers, status, request);
	}

	/** Invalid request parameters, such as a page size that is too big. */
	@Override
	protected ResponseEntity<Object> handleHandlerMethodValidationException(HandlerMethodValidationException exception,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		List<FieldProblem> errors = exception.getParameterValidationResults().stream()
				.flatMap(result -> result.getResolvableErrors().stream()
						.map(error -> new FieldProblem(result.getMethodParameter().getParameterName(),
								error.getDefaultMessage())))
				.toList();
		exception.getBody().setProperty("errors", errors);
		return super.handleHandlerMethodValidationException(exception, headers, status, request);
	}
}
