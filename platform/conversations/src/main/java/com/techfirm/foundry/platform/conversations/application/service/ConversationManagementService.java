package com.techfirm.foundry.platform.conversations.application.service;

import com.techfirm.foundry.platform.conversations.domain.exception.ConversationConflictException;
import com.techfirm.foundry.platform.conversations.domain.exception.ConversationNotFoundException;
import com.techfirm.foundry.platform.conversations.domain.model.Conversation;
import com.techfirm.foundry.platform.conversations.domain.model.ConversationId;
import com.techfirm.foundry.platform.conversations.domain.model.ConversationMessage;
import com.techfirm.foundry.platform.conversations.domain.model.ConversationRole;
import com.techfirm.foundry.platform.conversations.domain.model.ConversationTitle;
import com.techfirm.foundry.platform.conversations.port.in.ConversationManagement;
import com.techfirm.foundry.platform.conversations.port.out.ConversationStore;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

/** Default implementation of conversation management use cases. */
public final class ConversationManagementService implements ConversationManagement {

  private final ConversationStore store;
  private final Clock clock;

  public ConversationManagementService(ConversationStore store, Clock clock) {
    this.store = Objects.requireNonNull(store, "Conversation store is required.");
    this.clock = Objects.requireNonNull(clock, "Clock is required.");
  }

  @Override
  public Conversation create(ConversationTitle title) {
    Objects.requireNonNull(title, "Conversation title is required.");

    Conversation conversation = Conversation.create(title, clock.instant());

    if (!store.createIfAbsent(conversation)) {
      throw new ConversationConflictException(conversation.id().toString());
    }

    return conversation;
  }

  @Override
  public Conversation get(ConversationId conversationId) {
    Objects.requireNonNull(conversationId, "Conversation ID is required.");

    return store
        .findById(conversationId)
        .orElseThrow(() -> new ConversationNotFoundException(conversationId.toString()));
  }

  @Override
  public List<Conversation> list(int limit, int offset) {
    return store.findAll(limit, offset);
  }

  @Override
  public Conversation appendMessage(
      ConversationId conversationId, ConversationRole role, String content) {
    Objects.requireNonNull(role, "Conversation message role is required.");
    Objects.requireNonNull(content, "Conversation message content is required.");

    Conversation current = get(conversationId);
    Instant messageTime = timestampNotBefore(current.updatedAt());

    ConversationMessage message = ConversationMessage.create(role, content, messageTime);

    Conversation updated = current.appendMessage(message);

    return persist(current, updated);
  }

  @Override
  public Conversation rename(ConversationId conversationId, ConversationTitle title) {
    Objects.requireNonNull(title, "Conversation title is required.");

    Conversation current = get(conversationId);
    Instant changedAt = timestampNotBefore(current.updatedAt());

    Conversation updated = current.rename(title, changedAt);

    if (updated == current) {
      return current;
    }

    return persist(current, updated);
  }

  private Conversation persist(Conversation expected, Conversation updated) {
    if (!store.replaceIfUnchanged(expected, updated)) {
      throw new ConversationConflictException(expected.id().toString());
    }

    return updated;
  }

  private Instant timestampNotBefore(Instant reference) {
    Instant now = clock.instant();
    return now.isBefore(reference) ? reference : now;
  }
}
