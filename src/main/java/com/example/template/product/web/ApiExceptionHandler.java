package com.example.template.product.web;

import com.example.template.product.domain.exception.ConcurrentUpdateException;
import com.example.template.product.domain.exception.DuplicateSkuException;
import com.example.template.product.domain.exception.ProductNotFoundException;
import java.util.List;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DatabindException;

/**
 * Converts every error to a {@link ProblemDetail}. When the input is not valid, the {@code errors}
 * property lists the fields to correct.
 *
 * <p>Responses contain only messages written for the caller: what a database reports is logged, never
 * returned.
 */
@Slf4j
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final String INVALID_VALUE = "invalid value";

    /**
     * Field or parameter that is not valid.
     *
     * @param field   name of the field or parameter
     * @param message reason, written for the caller
     */
    public record InvalidField(String field, String message) {
    }

    /**
     * Handles a product that does not exist.
     *
     * @param e error raised by the service
     * @return a 404 problem
     */
    @ExceptionHandler
    public ProblemDetail handleNotFound(ProductNotFoundException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }

    /**
     * Handles a request that conflicts with the stored data.
     *
     * @param e error raised by the service
     * @return a 409 problem
     */
    @ExceptionHandler({DuplicateSkuException.class, ConcurrentUpdateException.class})
    public ProblemDetail handleConflict(RuntimeException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
    }

    /**
     * Handles any error without a more specific handler. The cause is only logged.
     *
     * @param e unexpected error
     * @return a 500 problem without details
     */
    @ExceptionHandler
    public ProblemDetail handleUnexpected(Exception e) {
        log.error("Unexpected error", e);
        return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "Unexpected error");
    }

    /** Lists the invalid fields of a request body. */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException e, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        var errors = e.getFieldErrors().stream()
                .map(error -> new InvalidField(error.getField(), error.getDefaultMessage()))
                .toList();
        return withErrors(super.handleMethodArgumentNotValid(e, headers, status, request), errors);
    }

    /** Lists the invalid request parameters. */
    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(
            HandlerMethodValidationException e, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        var errors = e.getParameterValidationResults().stream()
                .flatMap(result -> result.getResolvableErrors().stream()
                        .map(error -> new InvalidField(
                                result.getMethodParameter().getParameterName(), error.getDefaultMessage())))
                .toList();
        return withErrors(super.handleHandlerMethodValidationException(e, headers, status, request), errors);
    }

    /** Reports the parameter whose value cannot be converted, such as an id that is not a UUID. */
    @Override
    protected ResponseEntity<Object> handleTypeMismatch(
            TypeMismatchException e, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        var name = e instanceof MethodArgumentTypeMismatchException mismatch ? mismatch.getName() : e.getPropertyName();
        return withErrors(super.handleTypeMismatch(e, headers, status, request),
                List.of(new InvalidField(name, INVALID_VALUE)));
    }

    /** Reports the field of the body with the wrong type; there is none if the JSON is malformed. */
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException e, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        var response = super.handleHttpMessageNotReadable(e, headers, status, request);
        if (e.getCause() instanceof DatabindException cause && !cause.getPath().isEmpty()) {
            var field = cause.getPath().stream()
                    .map(JacksonException.Reference::getPropertyName)
                    .collect(Collectors.joining("."));
            return withErrors(response, List.of(new InvalidField(field, INVALID_VALUE)));
        }
        return response;
    }

    private static ResponseEntity<Object> withErrors(ResponseEntity<Object> response, List<InvalidField> errors) {
        if (response != null && response.getBody() instanceof ProblemDetail problem) {
            problem.setProperty("errors", errors);
        }
        return response;
    }
}
