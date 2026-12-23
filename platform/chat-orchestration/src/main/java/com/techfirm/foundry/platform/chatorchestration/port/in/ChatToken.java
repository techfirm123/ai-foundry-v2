package com.techfirm.foundry.platform.chatorchestration.port.in;

import java.util.Objects;

/** A text delta emitted during chat generation. */
public record ChatToken(String text) implements ChatStreamEvent {

  public ChatToken {
    Objects.requireNonNull(text, "Token text is required.");

    if (text.isEmpty()) {
      throw new IllegalArgumentException("Token text must not be empty.");
    }
  }
}
