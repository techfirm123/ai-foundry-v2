package com.techfirm.foundry.runtime.api.application;

import com.techfirm.foundry.platform.applicationregistry.domain.exception.ApplicationRegistrationConflictException;
import com.techfirm.foundry.platform.applicationregistry.domain.exception.ApplicationRegistrationNotFoundException;
import com.techfirm.foundry.platform.applicationregistry.domain.exception.DuplicateApplicationRegistrationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = ApplicationRegistryController.class)
public class ApplicationRegistryExceptionHandler {

  @ExceptionHandler(ApplicationRegistrationNotFoundException.class)
  public ResponseEntity<ApiError> handleNotFound(RuntimeException exception) {
    return ResponseEntity.status(HttpStatus.NOT_FOUND)
        .body(new ApiError("APPLICATION_NOT_FOUND", exception.getMessage()));
  }

  @ExceptionHandler({
    DuplicateApplicationRegistrationException.class,
    ApplicationRegistrationConflictException.class,
    IllegalStateException.class
  })
  public ResponseEntity<ApiError> handleConflict(RuntimeException exception) {
    return ResponseEntity.status(HttpStatus.CONFLICT)
        .body(new ApiError("APPLICATION_CONFLICT", exception.getMessage()));
  }

  @ExceptionHandler(IllegalArgumentException.class)
  public ResponseEntity<ApiError> handleBadRequest(IllegalArgumentException exception) {
    return ResponseEntity.badRequest()
        .body(new ApiError("INVALID_APPLICATION_REQUEST", exception.getMessage()));
  }

  public record ApiError(String code, String message) {}
}
