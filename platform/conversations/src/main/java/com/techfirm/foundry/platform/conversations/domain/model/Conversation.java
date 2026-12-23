package com.techfirm.foundry.platform.conversations.domain.model;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Conversation aggregate.
 *
 * <p>Messages are immutable and ordered. Every append produces a new aggregate revision so
 * persistence adapters can enforce optimistic concurrency.
 */
public record Conversation(
    ConversationId id,
    ConversationTitle title,
    Instant createdAt,
    Instant updatedAt,
    long revision,
    List<ConversationMessage> messages) {

  public Conversation {
    Objects.requireNonNull(id, "Conversation ID is required.");
    Objects.requireNonNull(title, "Conversation title is required.");
    Objects.requireNonNull(createdAt, "Conversation creation time is required.");
    Objects.requireNonNull(updatedAt, "Conversation update time is required.");
    Objects.requireNonNull(messages, "Conversation messages are required.");

    if (updatedAt.isBefore(createdAt)) {
      throw new IllegalArgumentException(
          "Conversation update time cannot be before its creation time.");
    }

    if (revision < 0) {
      throw new IllegalArgumentException("Conversation revision cannot be negative.");
    }

    messages = List.copyOf(messages);

    Set<ConversationMessageId> messageIds = new HashSet<>();
    Instant previousMessageTime = createdAt;

    for (ConversationMessage message : messages) {
      Objects.requireNonNull(message, "Conversation messages cannot contain null values.");

      if (!messageIds.add(message.id())) {
        throw new IllegalArgumentException("Conversation cannot contain duplicate message IDs.");
      }

      if (message.createdAt().isBefore(previousMessageTime)) {
        throw new IllegalArgumentException(
            "Conversation messages must be ordered by creation time.");
      }

      if (message.createdAt().isAfter(updatedAt)) {
        throw new IllegalArgumentException(
            "Message creation time cannot be after conversation update time.");
      }

      previousMessageTime = message.createdAt();
    }
  }

  public static Conversation create(ConversationTitle title, Instant createdAt) {
    Objects.requireNonNull(title, "Conversation title is required.");
    Objects.requireNonNull(createdAt, "Conversation creation time is required.");

    return new Conversation(ConversationId.create(), title, createdAt, createdAt, 0, List.of());
  }

  public Conversation appendMessage(ConversationMessage message) {
    Objects.requireNonNull(message, "Conversation message is required.");

    if (message.createdAt().isBefore(updatedAt)) {
      throw new IllegalArgumentException(
          "A new message cannot be older than the conversation's current update time.");
    }

    if (messages.stream().anyMatch(existing -> existing.id().equals(message.id()))) {
      throw new IllegalArgumentException(
          "Conversation already contains message ID: " + message.id());
    }

    List<ConversationMessage> updatedMessages = new java.util.ArrayList<>(messages);
    updatedMessages.add(message);

    return new Conversation(
        id, title, createdAt, message.createdAt(), revision + 1, updatedMessages);
  }

  public Conversation rename(ConversationTitle newTitle, Instant changedAt) {
    Objects.requireNonNull(newTitle, "Conversation title is required.");
    Objects.requireNonNull(changedAt, "Change time is required.");

    if (changedAt.isBefore(updatedAt)) {
      throw new IllegalArgumentException(
          "Conversation change time cannot be before its current update time.");
    }

    if (newTitle.equals(title)) {
      return this;
    }

    return new Conversation(id, newTitle, createdAt, changedAt, revision + 1, messages);
  }
}
