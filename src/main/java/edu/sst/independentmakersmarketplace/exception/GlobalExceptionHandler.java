package edu.sst.independentmakersmarketplace.exception;

import edu.sst.independentmakersmarketplace.dto.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingPathVariableException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(SellerProfileNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleSellerProfileNotFound(
            SellerProfileNotFoundException ex,
            HttpServletRequest request
    ) {
        return buildResponse(HttpStatus.NOT_FOUND, ex.getMessage(), request, Map.of());
    }

    @ExceptionHandler(ProductNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleProductNotFound(
            ProductNotFoundException ex,
            HttpServletRequest request
    ) {
        return buildResponse(HttpStatus.NOT_FOUND, ex.getMessage(), request, Map.of());
    }

    @ExceptionHandler(DuplicateSellerProfileEmailException.class)
    public ResponseEntity<ErrorResponse> handleDuplicateSellerProfileEmail(
            DuplicateSellerProfileEmailException ex,
            HttpServletRequest request
    ) {
        return buildResponse(HttpStatus.CONFLICT, ex.getMessage(), request, Map.of());
    }

    @ExceptionHandler(InvalidRequestException.class)
    public ResponseEntity<ErrorResponse> handleInvalidRequest(
            InvalidRequestException ex,
            HttpServletRequest request
    ) {
        return buildResponse(HttpStatus.BAD_REQUEST, ex.getMessage(), request, Map.of());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleBodyValidation(
            MethodArgumentNotValidException ex,
            HttpServletRequest request
    ) {
        Map<String, String> errors = new LinkedHashMap<>();
        for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
            collectResolvableError(errors, fieldError, fieldError.getField());
        }
        for (ObjectError objectError : ex.getBindingResult().getGlobalErrors()) {
            collectResolvableError(errors, objectError, objectError.getObjectName());
        }
        return buildResponse(HttpStatus.BAD_REQUEST, "Validation failed", request, errors);
    }

    @ExceptionHandler({ConstraintViolationException.class, HandlerMethodValidationException.class})
    public ResponseEntity<ErrorResponse> handleParameterValidation(
            Exception ex,
            HttpServletRequest request
    ) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (ex instanceof ConstraintViolationException cve) {
            for (ConstraintViolation<?> violation : cve.getConstraintViolations()) {
                String path = violation.getPropertyPath() != null
                        ? violation.getPropertyPath().toString()
                        : "parameter";
                int lastDot = path.lastIndexOf('.');
                String name = lastDot >= 0 ? path.substring(lastDot + 1) : path;
                errors.putIfAbsent(name, violation.getMessage());
            }
        } else if (ex instanceof HandlerMethodValidationException hmve) {
            for (ParameterValidationResult result : hmve.getParameterValidationResults()) {
                String paramName = result.getMethodParameter().getParameterName();
                String fallbackKey = paramName != null ? paramName : "parameter";
                if (result instanceof ParameterErrors parameterErrors) {
                    for (FieldError fieldError : parameterErrors.getFieldErrors()) {
                        collectResolvableError(errors, fieldError, fieldError.getField());
                    }
                    for (ObjectError objectError : parameterErrors.getGlobalErrors()) {
                        collectResolvableError(errors, objectError, fallbackKey);
                    }
                } else {
                    for (MessageSourceResolvable error : result.getResolvableErrors()) {
                        collectResolvableError(errors, error, fallbackKey);
                    }
                }
            }
        }
        return buildResponse(HttpStatus.BAD_REQUEST, "Validation failed", request, errors);
    }

    @ExceptionHandler({
            HttpMessageNotReadableException.class,
            MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class,
            MissingPathVariableException.class
    })
    public ResponseEntity<ErrorResponse> handleMalformedRequest(
            Exception ex,
            HttpServletRequest request
    ) {
        Map<String, String> errors = new LinkedHashMap<>();
        String message;
        if (ex instanceof HttpMessageNotReadableException) {
            message = "Malformed or unreadable JSON request body";
        } else if (ex instanceof MethodArgumentTypeMismatchException mismatch) {
            String param = mismatch.getName();
            String requiredType = mismatch.getRequiredType() != null
                    ? mismatch.getRequiredType().getSimpleName()
                    : "valid value";
            String detail = param + " must be of type " + requiredType;
            errors.put(param, detail);
            message = detail;
        } else if (ex instanceof MissingServletRequestParameterException missing) {
            String param = missing.getParameterName();
            String detail = "Required query parameter '" + param + "' is missing";
            errors.put(param, detail);
            message = detail;
        } else if (ex instanceof MissingPathVariableException missingPath) {
            String param = missingPath.getVariableName();
            String detail = "Required path variable '" + param + "' is missing";
            errors.put(param, detail);
            message = detail;
        } else {
            message = "Malformed request";
        }
        return buildResponse(HttpStatus.BAD_REQUEST, message, request, errors);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleMethodNotSupported(
            HttpRequestMethodNotSupportedException ex,
            HttpServletRequest request
    ) {
        return buildResponse(HttpStatus.METHOD_NOT_ALLOWED, ex.getMessage(), request, Map.of());
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleMediaTypeNotSupported(
            HttpMediaTypeNotSupportedException ex,
            HttpServletRequest request
    ) {
        return buildResponse(HttpStatus.UNSUPPORTED_MEDIA_TYPE, ex.getMessage(), request, Map.of());
    }

    @ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
    public ResponseEntity<ErrorResponse> handleMediaTypeNotAcceptable(
            HttpMediaTypeNotAcceptableException ex,
            HttpServletRequest request
    ) {
        return buildResponse(HttpStatus.NOT_ACCEPTABLE, ex.getMessage(), request, Map.of());
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> handleNoResourceFound(
            NoResourceFoundException ex,
            HttpServletRequest request
    ) {
        return buildResponse(HttpStatus.NOT_FOUND, "Resource not found", request, Map.of());
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ErrorResponse> handleResponseStatus(
            ResponseStatusException ex,
            HttpServletRequest request
    ) {
        HttpStatus status = HttpStatus.resolve(ex.getStatusCode().value());
        String message = ex.getReason() != null
                ? ex.getReason()
                : (status != null ? status.getReasonPhrase() : "Request failed");
        int code = ex.getStatusCode().value();
        return ResponseEntity.status(code)
                .body(new ErrorResponse(code, message, request.getRequestURI(), Map.of()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> catchAll(
            Exception ex,
            HttpServletRequest request
    ) {
        log.error("Unhandled exception for {} {}", request.getMethod(), request.getRequestURI(), ex);
        return buildResponse(HttpStatus.INTERNAL_SERVER_ERROR, "Internal server error", request, Map.of());
    }

    private void collectResolvableError(
            Map<String, String> errors,
            MessageSourceResolvable resolvable,
            String fallbackKey
    ) {
        String message = resolvable.getDefaultMessage() != null
                ? resolvable.getDefaultMessage()
                : "Invalid value";
        String key = fallbackKey;
        if (resolvable instanceof FieldError fieldError) {
            key = fieldError.getField();
        } else if (resolvable instanceof ObjectError objectError
                && objectError.contains(ConstraintViolation.class)) {
            ConstraintViolation<?> violation = objectError.unwrap(ConstraintViolation.class);
            if (violation.getPropertyPath() != null && !violation.getPropertyPath().toString().isBlank()) {
                key = violation.getPropertyPath().toString();
            }
        }
        errors.putIfAbsent(key, message);
    }

    private ResponseEntity<ErrorResponse> buildResponse(
            HttpStatus status,
            String message,
            HttpServletRequest request,
            Map<String, String> errors
    ) {
        return ResponseEntity.status(status)
                .body(new ErrorResponse(status.value(), message, request.getRequestURI(), errors));
    }
}
