package com.techfirm.foundry.platform.conversations.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.techfirm.foundry.platform.conversations.domain.exception.ConversationConflictException;
import com.techfirm.foundry.platform.conversations.domain.exception.ConversationNotFoundException;
import com.techfirm.foundry.platform.conversations.domain.model.Conversation;
import com.techfirm.foundry.platform.conversations.domain.model.ConversationId;
import com.techfirm.foundry.platform.conversations.domain.model.ConversationMessage;
import com.techfirm.foundry.platform.conversations.domain.model.ConversationRole;
import com.techfirm.foundry.platform.conversations.domain.model.ConversationTitle;
import com.techfirm.foundry.platform.conversations.port.out.ConversationStore;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ConversationManagementServiceTest {

  private static final Instant BASE_TIME = Instant.parse("2026-12-23T10:00:00Z");

  private InMemoryConversationStore store;
  private ConversationManagementService service;

  @BeforeEach
  void setUp() {
    store = new InMemoryConversationStore();
    Clock clock = Clock.fixed(BASE_TIME, ZoneOffset.UTC);
    service = new ConversationManagementService(store, clock);
  }

  @Test
  void shouldCreateConversation() {
    Conversation conversation = service.create(ConversationTitle.of("Java exploration"));

    assertNotNull(conversation);
    assertEquals("Java exploration", conversation.title().value());
    assertEquals(BASE_TIME, conversation.createdAt());
    assertEquals(BASE_TIME, conversation.updatedAt());
    assertEquals(0, conversation.revision());
    assertTrue(conversation.messages().isEmpty());
    assertEquals(conversation, store.findById(conversation.id()).orElseThrow());
  }

  @Test
  void shouldRetrieveExistingConversation() {
    Conversation created = service.create(ConversationTitle.of("Java exploration"));

    assertEquals(created, service.get(created.id()));
  }

  @Test
  void shouldRejectRetrievalOfMissingConversation() {
    ConversationId missingId = ConversationId.create();

    assertThrows(ConversationNotFoundException.class, () -> service.get(missingId));
  }

  @Test
  void shouldListConversationsUsingStorePagination() {
    Conversation first = service.create(ConversationTitle.of("First"));
    Conversation second = service.create(ConversationTitle.of("Second"));

    List<Conversation> result = service.list(10, 0);

    assertEquals(2, result.size());
    assertTrue(result.stream().anyMatch(item -> item.id().equals(first.id())));
    assertTrue(result.stream().anyMatch(item -> item.id().equals(second.id())));
  }

  @Test
  void shouldAppendMessage() {
    Conversation created = service.create(ConversationTitle.of("Java exploration"));

    Conversation updated =
        service.appendMessage(created.id(), ConversationRole.USER, "Explain virtual threads.");

    assertEquals(1, updated.revision());
    assertEquals(1, updated.messages().size());

    ConversationMessage message = updated.messages().getFirst();
    assertEquals(ConversationRole.USER, message.role());
    assertEquals("Explain virtual threads.", message.content());
    assertEquals(BASE_TIME, message.createdAt());

    assertEquals(updated, service.get(created.id()));
  }

  @Test
  void shouldRenameConversation() {
    Conversation created = service.create(ConversationTitle.of("Untitled"));

    Conversation renamed = service.rename(created.id(), ConversationTitle.of("Java questions"));

    assertEquals("Java questions", renamed.title().value());
    assertEquals(1, renamed.revision());
    assertEquals(BASE_TIME, renamed.updatedAt());
    assertEquals(renamed, service.get(created.id()));
  }

  @Test
  void shouldNotPersistRenameWhenTitleIsUnchanged() {
    Conversation created = service.create(ConversationTitle.of("Java exploration"));

    Conversation unchanged = service.rename(created.id(), ConversationTitle.of("Java exploration"));

    assertEquals(created, unchanged);
    assertEquals(0, unchanged.revision());
  }

  @Test
  void shouldReportConflictWhenConversationChangesConcurrently() {
    Conversation created = service.create(ConversationTitle.of("Java exploration"));

    store.rejectUpdates = true;

    assertThrows(
        ConversationConflictException.class,
        () ->
            service.appendMessage(
                created.id(), ConversationRole.USER, "This update should conflict."));
  }

  private static final class InMemoryConversationStore implements ConversationStore {

    private final Map<ConversationId, Conversation> conversations = new HashMap<>();
    private boolean rejectUpdates;

    @Override
    public Optional<Conversation> findById(ConversationId conversationId) {
      return Optional.ofNullable(conversations.get(conversationId));
    }

    @Override
    public List<Conversation> findAll(int limit, int offset) {
      return conversations.values().stream()
          .sorted(
              Comparator.comparing(Conversation::updatedAt)
                  .reversed()
                  .thenComparing(conversation -> conversation.id().toString()))
          .skip(offset)
          .limit(limit)
          .toList();
    }

    @Override
    public boolean createIfAbsent(Conversation conversation) {
      if (conversations.containsKey(conversation.id())) {
        return false;
      }

      conversations.put(conversation.id(), conversation);
      return true;
    }

    @Override
    public boolean replaceIfUnchanged(Conversation expected, Conversation updated) {
      if (rejectUpdates) {
        return false;
      }

      Conversation current = conversations.get(expected.id());

      if (current == null || current.revision() != expected.revision()) {
        return false;
      }

      conversations.put(updated.id(), updated);
      return true;
    }
  }
}
