package com.techfirm.foundry.runtime.api.modellab;

import com.techfirm.foundry.platform.modelcatalog.domain.exception.ModelProviderNotFoundException;
import com.techfirm.foundry.platform.modelcatalog.domain.exception.ModelProviderUnavailableException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = ModelLabController.class)
public class ModelLabExceptionHandler {

  @ExceptionHandler(ModelProviderNotFoundException.class)
  public ResponseEntity<ApiError> handleProviderNotFound(ModelProviderNotFoundException exception) {
    return ResponseEntity.status(HttpStatus.NOT_FOUND)
        .body(new ApiError("MODEL_PROVIDER_NOT_FOUND", exception.getMessage()));
  }

  @ExceptionHandler(ModelProviderUnavailableException.class)
  public ResponseEntity<ApiError> handleProviderUnavailable(
      ModelProviderUnavailableException exception) {
    return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
        .body(new ApiError("MODEL_PROVIDER_UNAVAILABLE", exception.getMessage()));
  }

  @ExceptionHandler(IllegalArgumentException.class)
  public ResponseEntity<ApiError> handleInvalidRequest(IllegalArgumentException exception) {
    return ResponseEntity.badRequest()
        .body(new ApiError("INVALID_MODEL_LAB_REQUEST", exception.getMessage()));
  }

  public record ApiError(String code, String message) {}
}
