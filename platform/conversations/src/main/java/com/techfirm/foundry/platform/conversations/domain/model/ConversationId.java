package com.techfirm.foundry.platform.conversations.domain.model;

import java.util.Objects;
import java.util.UUID;

/** Stable identity of a conversation. */
public record ConversationId(UUID value) {

  public ConversationId {
    Objects.requireNonNull(value, "Conversation ID is required.");
  }

  public static ConversationId create() {
    return new ConversationId(UUID.randomUUID());
  }

  public static ConversationId of(UUID value) {
    return new ConversationId(value);
  }

  public static ConversationId parse(String value) {
    Objects.requireNonNull(value, "Conversation ID is required.");

    try {
      UUID parsed = UUID.fromString(value);
      if (!parsed.toString().equals(value)) {
        throw new IllegalArgumentException("Conversation ID must be a canonical UUID.");
      }
      return new ConversationId(parsed);
    } catch (IllegalArgumentException exception) {
      throw new IllegalArgumentException("Conversation ID must be a canonical UUID.", exception);
    }
  }

  @Override
  public String toString() {
    return value.toString();
  }
}
