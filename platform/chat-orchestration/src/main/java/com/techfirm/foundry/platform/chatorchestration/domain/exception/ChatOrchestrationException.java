package com.techfirm.foundry.platform.chatorchestration.domain.exception;

/** Raised when a model response cannot be safely committed as an assistant message. */
public final class ChatOrchestrationException extends RuntimeException {

  public ChatOrchestrationException(String message) {
    super(message);
  }
}
