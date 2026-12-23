package com.techfirm.foundry.runtime.adapter.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.techfirm.foundry.platform.conversations.domain.model.Conversation;
import com.techfirm.foundry.platform.conversations.domain.model.ConversationId;
import com.techfirm.foundry.platform.conversations.domain.model.ConversationMessage;
import com.techfirm.foundry.platform.conversations.domain.model.ConversationRole;
import com.techfirm.foundry.platform.conversations.domain.model.ConversationTitle;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.transaction.support.TransactionTemplate;

class SqliteConversationStoreTest {

  private static final Instant BASE_TIME = Instant.parse("2026-12-23T10:00:00Z");

  @TempDir Path temporaryDirectory;

  private SqliteConversationStore store;

  @BeforeEach
  void setUp() {
    Path databaseFile = temporaryDirectory.resolve("conversation-test.sqlite3");

    DriverManagerDataSource dataSource = new DriverManagerDataSource();
    dataSource.setDriverClassName("org.sqlite.JDBC");
    dataSource.setUrl("jdbc:sqlite:" + databaseFile);

    new ResourceDatabasePopulator(new ClassPathResource("db/schema.sql")).execute(dataSource);

    JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);
    TransactionTemplate transactionTemplate =
        new TransactionTemplate(new DataSourceTransactionManager(dataSource));

    store = new SqliteConversationStore(jdbcTemplate, transactionTemplate);
  }

  @Test
  void shouldCreateAndRetrieveConversation() {
    Conversation conversation = newConversation("Java exploration", BASE_TIME);

    assertTrue(store.createIfAbsent(conversation));

    Conversation retrieved = store.findById(conversation.id()).orElseThrow();

    assertEquals(conversation, retrieved);
  }

  @Test
  void shouldRejectDuplicateConversationId() {
    Conversation conversation = newConversation("Java exploration", BASE_TIME);

    assertTrue(store.createIfAbsent(conversation));
    assertFalse(store.createIfAbsent(conversation));
  }

  @Test
  void shouldPersistMessagesInSequenceOrder() {
    Conversation conversation = newConversation("Java exploration", BASE_TIME);
    assertTrue(store.createIfAbsent(conversation));

    ConversationMessage first =
        ConversationMessage.create(
            ConversationRole.USER, "Explain virtual threads.", BASE_TIME.plusSeconds(1));

    ConversationMessage second =
        ConversationMessage.create(
            ConversationRole.ASSISTANT, "They are lightweight threads.", BASE_TIME.plusSeconds(2));

    Conversation updated = conversation.appendMessage(first).appendMessage(second);

    assertTrue(store.replaceIfUnchanged(conversation, updated));

    Conversation retrieved = store.findById(conversation.id()).orElseThrow();

    assertEquals(List.of(first, second), retrieved.messages());
    assertEquals(2, retrieved.revision());
  }

  @Test
  void shouldPersistRenameWithoutChangingMessages() {
    Conversation conversation = newConversation("Untitled", BASE_TIME);
    assertTrue(store.createIfAbsent(conversation));

    ConversationMessage message =
        ConversationMessage.create(ConversationRole.USER, "Hello", BASE_TIME.plusSeconds(1));

    Conversation withMessage = conversation.appendMessage(message);

    assertTrue(store.replaceIfUnchanged(conversation, withMessage));

    Conversation renamed =
        withMessage.rename(ConversationTitle.of("Java questions"), BASE_TIME.plusSeconds(2));

    assertTrue(store.replaceIfUnchanged(withMessage, renamed));

    Conversation retrieved = store.findById(conversation.id()).orElseThrow();

    assertEquals("Java questions", retrieved.title().value());
    assertEquals(List.of(message), retrieved.messages());
    assertEquals(2, retrieved.revision());
  }

  @Test
  void shouldRejectStaleRevision() {
    Conversation conversation = newConversation("Java exploration", BASE_TIME);
    assertTrue(store.createIfAbsent(conversation));

    Conversation firstUpdate =
        conversation.rename(ConversationTitle.of("Updated title"), BASE_TIME.plusSeconds(1));

    Conversation staleUpdate =
        conversation.rename(ConversationTitle.of("Stale title"), BASE_TIME.plusSeconds(2));

    assertTrue(store.replaceIfUnchanged(conversation, firstUpdate));
    assertFalse(store.replaceIfUnchanged(conversation, staleUpdate));

    Conversation retrieved = store.findById(conversation.id()).orElseThrow();

    assertEquals("Updated title", retrieved.title().value());
    assertEquals(1, retrieved.revision());
  }

  @Test
  void shouldRejectModificationOfExistingMessages() {
    Conversation conversation = newConversation("Java exploration", BASE_TIME);
    assertTrue(store.createIfAbsent(conversation));

    ConversationMessage first =
        ConversationMessage.create(
            ConversationRole.USER, "Original message", BASE_TIME.plusSeconds(1));

    Conversation withMessage = conversation.appendMessage(first);
    assertTrue(store.replaceIfUnchanged(conversation, withMessage));

    ConversationMessage changed =
        new ConversationMessage(first.id(), first.role(), "Modified message", first.createdAt());

    Conversation invalid =
        new Conversation(
            withMessage.id(),
            withMessage.title(),
            withMessage.createdAt(),
            BASE_TIME.plusSeconds(2),
            withMessage.revision() + 1,
            List.of(changed));

    assertThrows(
        IllegalArgumentException.class, () -> store.replaceIfUnchanged(withMessage, invalid));
  }

  @Test
  void shouldListConversationsByMostRecentlyUpdatedFirst() {
    Conversation older = newConversation("Older", BASE_TIME);
    Conversation newer = newConversation("Newer", BASE_TIME.plusSeconds(10));

    assertTrue(store.createIfAbsent(older));
    assertTrue(store.createIfAbsent(newer));

    List<Conversation> conversations = store.findAll(10, 0);

    assertEquals(
        List.of(newer.id(), older.id()), conversations.stream().map(Conversation::id).toList());
  }

  @Test
  void shouldSupportPagination() {
    Conversation first = newConversation("First", BASE_TIME);
    Conversation second = newConversation("Second", BASE_TIME.plusSeconds(1));
    Conversation third = newConversation("Third", BASE_TIME.plusSeconds(2));

    assertTrue(store.createIfAbsent(first));
    assertTrue(store.createIfAbsent(second));
    assertTrue(store.createIfAbsent(third));

    List<Conversation> page = store.findAll(2, 1);

    assertEquals(List.of(second.id(), first.id()), page.stream().map(Conversation::id).toList());
  }

  @Test
  void shouldReturnEmptyWhenConversationDoesNotExist() {
    assertTrue(store.findById(ConversationId.create()).isEmpty());
  }

  @Test
  void shouldRejectInvalidPagination() {
    assertThrows(IllegalArgumentException.class, () -> store.findAll(0, 0));
    assertThrows(IllegalArgumentException.class, () -> store.findAll(101, 0));
    assertThrows(IllegalArgumentException.class, () -> store.findAll(10, -1));
  }

  private static Conversation newConversation(String title, Instant createdAt) {
    return Conversation.create(ConversationTitle.of(title), createdAt);
  }
}
