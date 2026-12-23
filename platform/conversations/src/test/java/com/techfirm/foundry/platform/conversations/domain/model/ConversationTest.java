package com.techfirm.foundry.platform.conversations.domain.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class ConversationTest {

  private static final Instant CREATED_AT = Instant.parse("2026-12-23T10:00:00Z");

  @Test
  void shouldCreateEmptyConversation() {
    Conversation conversation =
        Conversation.create(ConversationTitle.of("Model exploration"), CREATED_AT);

    assertEquals("Model exploration", conversation.title().value());
    assertEquals(CREATED_AT, conversation.createdAt());
    assertEquals(CREATED_AT, conversation.updatedAt());
    assertEquals(0, conversation.revision());
    assertEquals(List.of(), conversation.messages());
  }

  @Test
  void shouldAppendMessageAndIncrementRevision() {
    Conversation conversation =
        Conversation.create(ConversationTitle.of("Model exploration"), CREATED_AT);

    ConversationMessage message =
        ConversationMessage.create(
            ConversationRole.USER, "Explain Java virtual threads.", CREATED_AT.plusSeconds(1));

    Conversation updated = conversation.appendMessage(message);

    assertEquals(1, updated.revision());
    assertEquals(1, updated.messages().size());
    assertEquals(message, updated.messages().getFirst());
    assertEquals(message.createdAt(), updated.updatedAt());

    // The original aggregate remains unchanged.
    assertEquals(0, conversation.revision());
    assertEquals(0, conversation.messages().size());
  }

  @Test
  void shouldRenameConversationAndIncrementRevision() {
    Conversation conversation = Conversation.create(ConversationTitle.of("Untitled"), CREATED_AT);

    Conversation renamed =
        conversation.rename(
            ConversationTitle.of("Java virtual threads"), CREATED_AT.plusSeconds(5));

    assertEquals("Java virtual threads", renamed.title().value());
    assertEquals(1, renamed.revision());
    assertNotEquals(conversation, renamed);
  }

  @Test
  void shouldNotIncrementRevisionWhenTitleDoesNotChange() {
    Conversation conversation = Conversation.create(ConversationTitle.of("Untitled"), CREATED_AT);

    Conversation unchanged =
        conversation.rename(ConversationTitle.of("Untitled"), CREATED_AT.plusSeconds(5));

    assertEquals(conversation, unchanged);
  }

  @Test
  void shouldRejectMessageOlderThanConversationUpdateTime() {
    Conversation conversation =
        Conversation.create(ConversationTitle.of("Model exploration"), CREATED_AT);

    ConversationMessage first =
        ConversationMessage.create(
            ConversationRole.USER, "First message", CREATED_AT.plusSeconds(10));

    Conversation updated = conversation.appendMessage(first);

    ConversationMessage older =
        ConversationMessage.create(
            ConversationRole.ASSISTANT, "Older response", CREATED_AT.plusSeconds(5));

    assertThrows(IllegalArgumentException.class, () -> updated.appendMessage(older));
  }

  @Test
  void shouldRejectDuplicateMessageIds() {
    Conversation conversation =
        Conversation.create(ConversationTitle.of("Model exploration"), CREATED_AT);

    ConversationMessage message =
        ConversationMessage.create(
            ConversationRole.USER, "First message", CREATED_AT.plusSeconds(1));

    Conversation updated = conversation.appendMessage(message);

    assertThrows(IllegalArgumentException.class, () -> updated.appendMessage(message));
  }

  @Test
  void shouldRejectDuplicateMessageIdsWhenConstructingAggregate() {
    ConversationId id = ConversationId.create();

    ConversationMessage message =
        ConversationMessage.create(
            ConversationRole.USER, "First message", CREATED_AT.plusSeconds(1));

    assertThrows(
        IllegalArgumentException.class,
        () ->
            new Conversation(
                id,
                ConversationTitle.of("Model exploration"),
                CREATED_AT,
                CREATED_AT.plusSeconds(1),
                1,
                List.of(message, message)));
  }

  @Test
  void shouldRejectInvalidTitle() {
    assertThrows(IllegalArgumentException.class, () -> ConversationTitle.of(" "));
    assertThrows(
        IllegalArgumentException.class,
        () -> ConversationTitle.of("x".repeat(ConversationTitle.MAX_LENGTH + 1)));
  }

  @Test
  void shouldRejectBlankMessageContent() {
    assertThrows(
        IllegalArgumentException.class,
        () -> ConversationMessage.create(ConversationRole.USER, " ", CREATED_AT));
  }
}
