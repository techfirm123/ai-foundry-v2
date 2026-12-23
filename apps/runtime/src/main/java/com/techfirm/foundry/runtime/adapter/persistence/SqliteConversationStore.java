package com.techfirm.foundry.runtime.adapter.persistence;

import com.techfirm.foundry.platform.conversations.domain.model.Conversation;
import com.techfirm.foundry.platform.conversations.domain.model.ConversationId;
import com.techfirm.foundry.platform.conversations.domain.model.ConversationMessage;
import com.techfirm.foundry.platform.conversations.domain.model.ConversationMessageId;
import com.techfirm.foundry.platform.conversations.domain.model.ConversationRole;
import com.techfirm.foundry.platform.conversations.domain.model.ConversationTitle;
import com.techfirm.foundry.platform.conversations.port.out.ConversationStore;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.transaction.support.TransactionTemplate;

public class SqliteConversationStore implements ConversationStore {

  private static final String CONVERSATION_COLUMNS =
      """
    conversation_id,
    title,
    created_at,
    updated_at,
    revision
    """;

  private static final RowMapper<ConversationRow> CONVERSATION_ROW_MAPPER =
      (resultSet, rowNumber) ->
          new ConversationRow(
              ConversationId.parse(resultSet.getString("conversation_id")),
              ConversationTitle.of(resultSet.getString("title")),
              Instant.parse(resultSet.getString("created_at")),
              Instant.parse(resultSet.getString("updated_at")),
              resultSet.getLong("revision"));

  private static final RowMapper<ConversationMessage> MESSAGE_ROW_MAPPER =
      (resultSet, rowNumber) ->
          new ConversationMessage(
              ConversationMessageId.parse(resultSet.getString("message_id")),
              ConversationRole.valueOf(resultSet.getString("role")),
              resultSet.getString("content"),
              Instant.parse(resultSet.getString("created_at")));

  private final JdbcTemplate jdbcTemplate;
  private final TransactionTemplate transactionTemplate;

  public SqliteConversationStore(
      JdbcTemplate jdbcTemplate, TransactionTemplate transactionTemplate) {
    this.jdbcTemplate = Objects.requireNonNull(jdbcTemplate, "JdbcTemplate is required.");
    this.transactionTemplate =
        Objects.requireNonNull(transactionTemplate, "TransactionTemplate is required.");
  }

  @Override
  public Optional<Conversation> findById(ConversationId conversationId) {
    Objects.requireNonNull(conversationId, "Conversation ID is required.");

    List<ConversationRow> rows =
        jdbcTemplate.query(
            "SELECT " + CONVERSATION_COLUMNS + " FROM conversations WHERE conversation_id = ?",
            CONVERSATION_ROW_MAPPER,
            conversationId.toString());

    if (rows.isEmpty()) {
      return Optional.empty();
    }

    return Optional.of(loadConversation(rows.getFirst()));
  }

  @Override
  public List<Conversation> findAll(int limit, int offset) {
    if (limit < 1 || limit > 100) {
      throw new IllegalArgumentException("Conversation page size must be between 1 and 100.");
    }

    if (offset < 0) {
      throw new IllegalArgumentException("Conversation offset cannot be negative.");
    }

    List<ConversationRow> rows =
        jdbcTemplate.query(
            """
        SELECT
            conversation_id,
            title,
            created_at,
            updated_at,
            revision
        FROM conversations
        ORDER BY updated_at DESC, conversation_id ASC
        LIMIT ? OFFSET ?
        """,
            CONVERSATION_ROW_MAPPER,
            limit,
            offset);

    if (rows.isEmpty()) {
      return List.of();
    }

    List<String> conversationIds = rows.stream().map(row -> row.id().toString()).toList();

    Map<String, List<ConversationMessage>> messagesByConversation = loadMessages(conversationIds);

    return rows.stream()
        .map(
            row ->
                toConversation(
                    row, messagesByConversation.getOrDefault(row.id().toString(), List.of())))
        .toList();
  }

  @Override
  public boolean createIfAbsent(Conversation conversation) {
    Objects.requireNonNull(conversation, "Conversation is required.");

    if (conversation.revision() != 0 || !conversation.messages().isEmpty()) {
      throw new IllegalArgumentException(
          "A new conversation must have revision zero and no messages.");
    }

    Integer inserted =
        transactionTemplate.execute(
            transactionStatus ->
                jdbcTemplate.update(
                    """
            INSERT INTO conversations (
                conversation_id,
                title,
                created_at,
                updated_at,
                revision
            )
            VALUES (?, ?, ?, ?, ?)
            ON CONFLICT(conversation_id) DO NOTHING
            """,
                    conversation.id().toString(),
                    conversation.title().value(),
                    format(conversation.createdAt()),
                    format(conversation.updatedAt()),
                    conversation.revision()));

    return inserted != null && inserted == 1;
  }

  @Override
  public boolean replaceIfUnchanged(Conversation expected, Conversation updated) {
    Objects.requireNonNull(expected, "Expected conversation is required.");
    Objects.requireNonNull(updated, "Updated conversation is required.");

    validateReplacement(expected, updated);

    Boolean replaced =
        transactionTemplate.execute(
            transactionStatus -> {
              int affectedRows =
                  jdbcTemplate.update(
                      """
              UPDATE conversations
              SET title = ?,
                  updated_at = ?,
                  revision = ?
              WHERE conversation_id = ?
                AND revision = ?
              """,
                      updated.title().value(),
                      format(updated.updatedAt()),
                      updated.revision(),
                      expected.id().toString(),
                      expected.revision());

              if (affectedRows != 1) {
                return false;
              }

              insertNewMessages(expected, updated);
              return true;
            });

    return Boolean.TRUE.equals(replaced);
  }

  private Conversation loadConversation(ConversationRow row) {
    List<ConversationMessage> messages =
        jdbcTemplate.query(
            """
        SELECT
            message_id,
            conversation_id,
            sequence_number,
            role,
            content,
            created_at
        FROM conversation_messages
        WHERE conversation_id = ?
        ORDER BY sequence_number ASC
        """,
            MESSAGE_ROW_MAPPER,
            row.id().toString());

    return toConversation(row, messages);
  }

  private Map<String, List<ConversationMessage>> loadMessages(List<String> conversationIds) {
    String placeholders =
        String.join(",", java.util.Collections.nCopies(conversationIds.size(), "?"));

    List<MessageRow> rows =
        jdbcTemplate.query(
            """
        SELECT
            message_id,
            conversation_id,
            sequence_number,
            role,
            content,
            created_at
        FROM conversation_messages
        WHERE conversation_id IN (%s)
        ORDER BY conversation_id ASC, sequence_number ASC
        """
                .formatted(placeholders),
            (resultSet, rowNumber) ->
                new MessageRow(
                    resultSet.getString("conversation_id"),
                    MESSAGE_ROW_MAPPER.mapRow(resultSet, rowNumber)),
            conversationIds.toArray());

    Map<String, List<ConversationMessage>> messagesByConversation = new HashMap<>();

    for (MessageRow row : rows) {
      messagesByConversation
          .computeIfAbsent(row.conversationId(), ignored -> new ArrayList<>())
          .add(row.message());
    }

    return messagesByConversation;
  }

  private void insertNewMessages(Conversation expected, Conversation updated) {
    int firstNewMessageIndex = expected.messages().size();

    for (int index = firstNewMessageIndex; index < updated.messages().size(); index++) {
      ConversationMessage message = updated.messages().get(index);

      jdbcTemplate.update(
          """
        INSERT INTO conversation_messages (
            message_id,
            conversation_id,
            sequence_number,
            role,
            content,
            created_at
        )
        VALUES (?, ?, ?, ?, ?, ?)
        """,
          message.id().toString(),
          updated.id().toString(),
          index,
          message.role().name(),
          message.content(),
          format(message.createdAt()));
    }
  }

  private static void validateReplacement(Conversation expected, Conversation updated) {
    if (!expected.id().equals(updated.id())) {
      throw new IllegalArgumentException(
          "A conversation update cannot change its conversation ID.");
    }

    if (!expected.createdAt().equals(updated.createdAt())) {
      throw new IllegalArgumentException("A conversation update cannot change its creation time.");
    }

    if (updated.revision() <= expected.revision()) {
      throw new IllegalArgumentException("An updated conversation must have a higher revision.");
    }

    if (updated.messages().size() < expected.messages().size()) {
      throw new IllegalArgumentException("Conversation updates cannot remove existing messages.");
    }

    for (int index = 0; index < expected.messages().size(); index++) {
      if (!expected.messages().get(index).equals(updated.messages().get(index))) {
        throw new IllegalArgumentException("Conversation updates cannot modify existing messages.");
      }
    }
  }

  private static Conversation toConversation(
      ConversationRow row, List<ConversationMessage> messages) {
    return new Conversation(
        row.id(), row.title(), row.createdAt(), row.updatedAt(), row.revision(), messages);
  }

  private static String format(Instant instant) {
    return DateTimeFormatter.ISO_INSTANT.format(instant);
  }

  private record ConversationRow(
      ConversationId id,
      ConversationTitle title,
      Instant createdAt,
      Instant updatedAt,
      long revision) {}

  private record MessageRow(String conversationId, ConversationMessage message) {}
}
