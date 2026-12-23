package com.techfirm.foundry.platform.conversations.port.out;

import com.techfirm.foundry.platform.conversations.domain.model.Conversation;
import com.techfirm.foundry.platform.conversations.domain.model.ConversationId;
import java.util.List;
import java.util.Optional;

/**
 * Persistence boundary for conversations.
 *
 * <p>Implementations must provide atomic creation and optimistic concurrency for updates.
 */
public interface ConversationStore {

  /**
   * Finds a conversation by ID.
   *
   * @param conversationId conversation identifier
   * @return conversation when found
   */
  Optional<Conversation> findById(ConversationId conversationId);

  /**
   * Lists conversations ordered by most recently updated first.
   *
   * @param limit maximum number of conversations to return; must be between 1 and 100
   * @param offset number of conversations to skip; must not be negative
   * @return matching conversations; never null
   */
  List<Conversation> findAll(int limit, int offset);

  /**
   * Inserts a conversation only if its ID does not already exist.
   *
   * @param conversation conversation to insert
   * @return true when inserted, false when the ID already exists
   */
  boolean createIfAbsent(Conversation conversation);

  /**
   * Replaces a conversation only when the persisted revision matches the expected revision.
   *
   * <p>The comparison and replacement must be atomic. Implementations must persist the complete
   * updated aggregate, including its ordered messages, as one transaction.
   *
   * @param expected previously loaded conversation
   * @param updated replacement conversation
   * @return true when replaced, false when the expected revision is stale or the conversation no
   *     longer exists
   */
  boolean replaceIfUnchanged(Conversation expected, Conversation updated);
}
