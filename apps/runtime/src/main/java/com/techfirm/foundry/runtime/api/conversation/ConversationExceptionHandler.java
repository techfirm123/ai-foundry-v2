package com.techfirm.foundry.runtime.api.conversation;

import com.techfirm.foundry.platform.conversations.domain.exception.ConversationConflictException;
import com.techfirm.foundry.platform.conversations.domain.exception.ConversationNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = ConversationController.class)
public class ConversationExceptionHandler {

  @ExceptionHandler(ConversationNotFoundException.class)
  public ResponseEntity<ApiError> handleNotFound(ConversationNotFoundException exception) {
    return ResponseEntity.status(HttpStatus.NOT_FOUND)
        .body(new ApiError("CONVERSATION_NOT_FOUND", exception.getMessage()));
  }

  @ExceptionHandler(ConversationConflictException.class)
  public ResponseEntity<ApiError> handleConflict(ConversationConflictException exception) {
    return ResponseEntity.status(HttpStatus.CONFLICT)
        .body(new ApiError("CONVERSATION_CONFLICT", exception.getMessage()));
  }

  @ExceptionHandler(IllegalArgumentException.class)
  public ResponseEntity<ApiError> handleInvalidRequest(IllegalArgumentException exception) {
    return ResponseEntity.badRequest()
        .body(new ApiError("INVALID_CONVERSATION_REQUEST", exception.getMessage()));
  }

  public record ApiError(String code, String message) {}
}
