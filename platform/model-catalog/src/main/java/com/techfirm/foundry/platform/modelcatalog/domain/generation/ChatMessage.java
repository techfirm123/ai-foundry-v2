package com.techfirm.foundry.platform.modelcatalog.domain.generation;

import java.util.Objects;

/** A single message in a model conversation. */
public record ChatMessage(Role role, String content) {

  private static final int MAX_CONTENT_LENGTH = 1_000_000;

  public ChatMessage {
    Objects.requireNonNull(role, "Message role is required.");
    Objects.requireNonNull(content, "Message content is required.");

    if (content.isBlank()) {
      throw new IllegalArgumentException("Message content must not be blank.");
    }

    if (content.length() > MAX_CONTENT_LENGTH) {
      throw new IllegalArgumentException("Message content exceeds the maximum length.");
    }
  }

  public enum Role {
    SYSTEM,
    USER,
    ASSISTANT
  }
}
