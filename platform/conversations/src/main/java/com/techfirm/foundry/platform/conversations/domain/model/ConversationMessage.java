package com.techfirm.foundry.platform.conversations.domain.model;

import java.time.Instant;
import java.util.Objects;

/** An immutable message belonging to a conversation. */
public record ConversationMessage(
    ConversationMessageId id, ConversationRole role, String content, Instant createdAt) {

  public static final int MAX_CONTENT_LENGTH = 1_000_000;

  public ConversationMessage {
    Objects.requireNonNull(id, "Message ID is required.");
    Objects.requireNonNull(role, "Message role is required.");
    Objects.requireNonNull(content, "Message content is required.");
    Objects.requireNonNull(createdAt, "Message creation time is required.");

    if (content.isBlank()) {
      throw new IllegalArgumentException("Message content must not be blank.");
    }

    if (content.length() > MAX_CONTENT_LENGTH) {
      throw new IllegalArgumentException("Message content exceeds the maximum length.");
    }
  }

  public static ConversationMessage create(
      ConversationRole role, String content, Instant createdAt) {
    return new ConversationMessage(ConversationMessageId.create(), role, content, createdAt);
  }
}
