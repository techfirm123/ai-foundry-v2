package com.techfirm.foundry.platform.conversations.domain.exception;

/** Raised when a requested conversation does not exist. */
public final class ConversationNotFoundException extends RuntimeException {

  public ConversationNotFoundException(String conversationId) {
    super("Conversation not found: " + conversationId);
  }
}
