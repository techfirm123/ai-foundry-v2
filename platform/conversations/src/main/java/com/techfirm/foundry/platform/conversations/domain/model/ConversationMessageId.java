package com.techfirm.foundry.platform.conversations.domain.model;

import java.util.Objects;
import java.util.UUID;

/** Stable identity of a message within a conversation. */
public record ConversationMessageId(UUID value) {

  public ConversationMessageId {
    Objects.requireNonNull(value, "Conversation message ID is required.");
  }

  public static ConversationMessageId create() {
    return new ConversationMessageId(UUID.randomUUID());
  }

  public static ConversationMessageId of(UUID value) {
    return new ConversationMessageId(value);
  }

  public static ConversationMessageId parse(String value) {
    Objects.requireNonNull(value, "Conversation message ID is required.");

    try {
      UUID parsed = UUID.fromString(value);
      if (!parsed.toString().equals(value)) {
        throw new IllegalArgumentException("Conversation message ID must be a canonical UUID.");
      }
      return new ConversationMessageId(parsed);
    } catch (IllegalArgumentException exception) {
      throw new IllegalArgumentException(
          "Conversation message ID must be a canonical UUID.", exception);
    }
  }

  @Override
  public String toString() {
    return value.toString();
  }
}
