package com.techfirm.foundry.runtime.api.provider;

import com.techfirm.foundry.platform.providermanagement.domain.exception.DuplicateProviderConfigurationException;
import com.techfirm.foundry.platform.providermanagement.domain.exception.ProviderConfigurationConflictException;
import com.techfirm.foundry.platform.providermanagement.domain.exception.ProviderConfigurationNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = ProviderController.class)
public class ProviderExceptionHandler {

  @ExceptionHandler(ProviderConfigurationNotFoundException.class)
  public ResponseEntity<ApiError> handleNotFound(ProviderConfigurationNotFoundException exception) {

    return ResponseEntity.status(HttpStatus.NOT_FOUND)
        .body(new ApiError("PROVIDER_NOT_FOUND", exception.getMessage()));
  }

  @ExceptionHandler(DuplicateProviderConfigurationException.class)
  public ResponseEntity<ApiError> handleDuplicate(
      DuplicateProviderConfigurationException exception) {

    return ResponseEntity.status(HttpStatus.CONFLICT)
        .body(new ApiError("PROVIDER_ALREADY_EXISTS", exception.getMessage()));
  }

  @ExceptionHandler(ProviderConfigurationConflictException.class)
  public ResponseEntity<ApiError> handleConflict(ProviderConfigurationConflictException exception) {

    return ResponseEntity.status(HttpStatus.CONFLICT)
        .body(new ApiError("PROVIDER_CONFLICT", exception.getMessage()));
  }

  @ExceptionHandler(HttpMessageNotReadableException.class)
  public ResponseEntity<ApiError> handleUnreadableRequest(
      HttpMessageNotReadableException exception) {

    return ResponseEntity.badRequest()
        .body(new ApiError("INVALID_PROVIDER_REQUEST", "Request body is missing or invalid."));
  }

  @ExceptionHandler(IllegalArgumentException.class)
  public ResponseEntity<ApiError> handleInvalidRequest(IllegalArgumentException exception) {

    return ResponseEntity.badRequest()
        .body(new ApiError("INVALID_PROVIDER_REQUEST", exception.getMessage()));
  }

  public record ApiError(String code, String message) {}
}
