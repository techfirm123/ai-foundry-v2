package com.techfirm.foundry.platform.conversations.domain.model;

import java.util.Objects;

/** User-visible conversation title. */
public record ConversationTitle(String value) {

  public static final int MAX_LENGTH = 120;

  public ConversationTitle {
    Objects.requireNonNull(value, "Conversation title is required.");
    value = value.trim();

    if (value.isBlank()) {
      throw new IllegalArgumentException("Conversation title must not be blank.");
    }

    if (value.length() > MAX_LENGTH) {
      throw new IllegalArgumentException(
          "Conversation title cannot exceed " + MAX_LENGTH + " characters.");
    }
  }

  public static ConversationTitle of(String value) {
    return new ConversationTitle(value);
  }
}
