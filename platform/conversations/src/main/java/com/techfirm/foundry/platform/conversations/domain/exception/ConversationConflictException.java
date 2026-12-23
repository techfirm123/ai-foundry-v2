package com.techfirm.foundry.platform.conversations.domain.exception;

/** Raised when a conversation changes concurrently with an application operation. */
public final class ConversationConflictException extends RuntimeException {

  public ConversationConflictException(String conversationId) {
    super("Conversation was modified concurrently: " + conversationId);
  }
}
