package com.techfirm.foundry.platform.conversations.port.in;

import com.techfirm.foundry.platform.conversations.domain.model.Conversation;
import com.techfirm.foundry.platform.conversations.domain.model.ConversationId;
import com.techfirm.foundry.platform.conversations.domain.model.ConversationRole;
import com.techfirm.foundry.platform.conversations.domain.model.ConversationTitle;
import java.util.List;

/** Application-facing use cases for managing conversations. */
public interface ConversationManagement {

  Conversation create(ConversationTitle title);

  Conversation get(ConversationId conversationId);

  List<Conversation> list(int limit, int offset);

  Conversation appendMessage(ConversationId conversationId, ConversationRole role, String content);

  Conversation rename(ConversationId conversationId, ConversationTitle title);
}
