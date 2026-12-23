package com.techfirm.foundry.runtime.api.conversation;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.techfirm.foundry.platform.conversations.domain.exception.ConversationConflictException;
import com.techfirm.foundry.platform.conversations.domain.exception.ConversationNotFoundException;
import com.techfirm.foundry.platform.conversations.domain.model.Conversation;
import com.techfirm.foundry.platform.conversations.domain.model.ConversationId;
import com.techfirm.foundry.platform.conversations.domain.model.ConversationMessage;
import com.techfirm.foundry.platform.conversations.domain.model.ConversationRole;
import com.techfirm.foundry.platform.conversations.domain.model.ConversationTitle;
import com.techfirm.foundry.platform.conversations.port.in.ConversationManagement;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class ConversationControllerTest {

  private static final Instant CREATED_AT = Instant.parse("2026-12-23T10:00:00Z");

  private static final ConversationId CONVERSATION_ID =
      ConversationId.parse("123e4567-e89b-12d3-a456-426614174000");

  private ConversationManagement conversationManagement;

  private MockMvc mockMvc;

  @BeforeEach
  void setUp() {
    conversationManagement = org.mockito.Mockito.mock(ConversationManagement.class);

    mockMvc =
        MockMvcBuilders.standaloneSetup(new ConversationController(conversationManagement))
            .setControllerAdvice(new ConversationExceptionHandler())
            .build();
  }

  @Test
  void shouldCreateConversation() throws Exception {
    Conversation conversation =
        Conversation.create(ConversationTitle.of("Architecture discussion"), CREATED_AT);

    when(conversationManagement.create(ConversationTitle.of("Architecture discussion")))
        .thenReturn(conversation);

    mockMvc
        .perform(
            post("/api/v1/conversations")
                .contentType("application/json")
                .content(
                    """
                    {"title":"Architecture discussion"}
                    """))
        .andExpect(status().isCreated())
        .andExpect(header().string("Location", "/api/v1/conversations/" + conversation.id()))
        .andExpect(jsonPath("$.title").value("Architecture discussion"))
        .andExpect(jsonPath("$.revision").value(0))
        .andExpect(jsonPath("$.messages").isArray())
        .andExpect(jsonPath("$.messages").isEmpty());
  }

  @Test
  void shouldListConversationSummaries() throws Exception {
    Conversation conversation =
        Conversation.create(ConversationTitle.of("My conversation"), CREATED_AT);

    when(conversationManagement.list(50, 0)).thenReturn(List.of(conversation));

    mockMvc
        .perform(get("/api/v1/conversations"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].id").value(conversation.id().toString()))
        .andExpect(jsonPath("$[0].title").value("My conversation"))
        .andExpect(jsonPath("$[0].messageCount").value(0));

    verify(conversationManagement).list(50, 0);
  }

  @Test
  void shouldRejectInvalidPagination() throws Exception {
    mockMvc
        .perform(get("/api/v1/conversations").param("limit", "101"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_CONVERSATION_REQUEST"));
  }

  @Test
  void shouldGetConversationWithMessages() throws Exception {
    Conversation conversation =
        Conversation.create(ConversationTitle.of("My conversation"), CREATED_AT)
            .appendMessage(
                ConversationMessage.create(ConversationRole.USER, "Hello Foundry", CREATED_AT));

    when(conversationManagement.get(CONVERSATION_ID)).thenReturn(conversation);

    mockMvc
        .perform(get("/api/v1/conversations/" + CONVERSATION_ID))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(conversation.id().toString()))
        .andExpect(jsonPath("$.messages[0].role").value("USER"))
        .andExpect(jsonPath("$.messages[0].content").value("Hello Foundry"))
        .andExpect(jsonPath("$.revision").value(1));
  }

  @Test
  void shouldRenameConversation() throws Exception {
    Conversation conversation = Conversation.create(ConversationTitle.of("Old title"), CREATED_AT);

    Conversation renamed = conversation.rename(ConversationTitle.of("New title"), CREATED_AT);

    when(conversationManagement.rename(CONVERSATION_ID, ConversationTitle.of("New title")))
        .thenReturn(renamed);

    mockMvc
        .perform(
            patch("/api/v1/conversations/" + CONVERSATION_ID)
                .contentType("application/json")
                .content(
                    """
                    {"title":"New title"}
                    """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.title").value("New title"));
  }

  @Test
  void shouldAppendUserMessage() throws Exception {
    Conversation conversation =
        Conversation.create(ConversationTitle.of("My conversation"), CREATED_AT);

    Conversation updated =
        conversation.appendMessage(
            ConversationMessage.create(
                ConversationRole.USER, "Explain hexagonal architecture", CREATED_AT));

    when(conversationManagement.appendMessage(
            CONVERSATION_ID, ConversationRole.USER, "Explain hexagonal architecture"))
        .thenReturn(updated);

    mockMvc
        .perform(
            post("/api/v1/conversations/" + CONVERSATION_ID + "/messages")
                .contentType("application/json")
                .content(
                    """
                    {"content":"Explain hexagonal architecture"}
                    """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.messages[0].role").value("USER"))
        .andExpect(jsonPath("$.messages[0].content").value("Explain hexagonal architecture"));

    verify(conversationManagement)
        .appendMessage(CONVERSATION_ID, ConversationRole.USER, "Explain hexagonal architecture");
  }

  @Test
  void shouldReturnNotFoundForUnknownConversation() throws Exception {
    when(conversationManagement.get(CONVERSATION_ID))
        .thenThrow(new ConversationNotFoundException(CONVERSATION_ID.toString()));

    mockMvc
        .perform(get("/api/v1/conversations/" + CONVERSATION_ID))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("CONVERSATION_NOT_FOUND"));
  }

  @Test
  void shouldReturnConflictWhenConversationWasModifiedConcurrently() throws Exception {
    when(conversationManagement.rename(CONVERSATION_ID, ConversationTitle.of("New title")))
        .thenThrow(new ConversationConflictException(CONVERSATION_ID.toString()));

    mockMvc
        .perform(
            patch("/api/v1/conversations/" + CONVERSATION_ID)
                .contentType("application/json")
                .content(
                    """
                    {"title":"New title"}
                    """))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("CONVERSATION_CONFLICT"));
  }

  @Test
  void shouldRejectInvalidConversationId() throws Exception {
    mockMvc
        .perform(get("/api/v1/conversations/not-a-uuid"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_CONVERSATION_REQUEST"));
  }
}
