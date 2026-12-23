package com.techfirm.foundry.runtime.api.conversation;

import com.techfirm.foundry.platform.conversations.domain.model.Conversation;
import com.techfirm.foundry.platform.conversations.domain.model.ConversationId;
import com.techfirm.foundry.platform.conversations.domain.model.ConversationMessage;
import com.techfirm.foundry.platform.conversations.domain.model.ConversationRole;
import com.techfirm.foundry.platform.conversations.domain.model.ConversationTitle;
import com.techfirm.foundry.platform.conversations.port.in.ConversationManagement;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/conversations")
public class ConversationController {

  private static final int DEFAULT_LIMIT = 50;
  private static final int MAX_LIMIT = 100;

  private final ConversationManagement conversationManagement;

  public ConversationController(ConversationManagement conversationManagement) {
    this.conversationManagement = conversationManagement;
  }

  @PostMapping
  public ResponseEntity<ConversationResponse> create(
      @RequestBody CreateConversationRequest request) {

    Conversation conversation =
        conversationManagement.create(ConversationTitle.of(request.title()));

    URI location = URI.create("/api/v1/conversations/" + conversation.id());

    return ResponseEntity.created(location).body(toResponse(conversation));
  }

  @GetMapping
  public List<ConversationSummaryResponse> list(
      @RequestParam(defaultValue = "50") int limit, @RequestParam(defaultValue = "0") int offset) {

    validatePagination(limit, offset);

    return conversationManagement.list(limit, offset).stream()
        .map(ConversationController::toSummaryResponse)
        .toList();
  }

  @GetMapping("/{conversationId}")
  public ConversationResponse get(@PathVariable String conversationId) {
    return toResponse(conversationManagement.get(ConversationId.parse(conversationId)));
  }

  @PatchMapping("/{conversationId}")
  public ConversationResponse rename(
      @PathVariable String conversationId, @RequestBody RenameConversationRequest request) {

    Conversation conversation =
        conversationManagement.rename(
            ConversationId.parse(conversationId), ConversationTitle.of(request.title()));

    return toResponse(conversation);
  }

  @PostMapping("/{conversationId}/messages")
  public ConversationResponse appendUserMessage(
      @PathVariable String conversationId, @RequestBody AppendMessageRequest request) {

    Conversation conversation =
        conversationManagement.appendMessage(
            ConversationId.parse(conversationId), ConversationRole.USER, request.content());

    return toResponse(conversation);
  }

  private static void validatePagination(int limit, int offset) {
    if (limit < 1 || limit > MAX_LIMIT) {
      throw new IllegalArgumentException(
          "Conversation page limit must be between 1 and " + MAX_LIMIT + ".");
    }

    if (offset < 0) {
      throw new IllegalArgumentException("Conversation page offset cannot be negative.");
    }
  }

  private static ConversationSummaryResponse toSummaryResponse(Conversation conversation) {
    return new ConversationSummaryResponse(
        conversation.id().toString(),
        conversation.title().value(),
        conversation.createdAt(),
        conversation.updatedAt(),
        conversation.revision(),
        conversation.messages().size());
  }

  private static ConversationResponse toResponse(Conversation conversation) {
    List<ConversationMessageResponse> messages =
        conversation.messages().stream().map(ConversationController::toMessageResponse).toList();

    return new ConversationResponse(
        conversation.id().toString(),
        conversation.title().value(),
        conversation.createdAt(),
        conversation.updatedAt(),
        conversation.revision(),
        messages);
  }

  private static ConversationMessageResponse toMessageResponse(ConversationMessage message) {
    return new ConversationMessageResponse(
        message.id().toString(), message.role().name(), message.content(), message.createdAt());
  }

  public record CreateConversationRequest(String title) {}

  public record RenameConversationRequest(String title) {}

  public record AppendMessageRequest(String content) {}

  public record ConversationSummaryResponse(
      String id,
      String title,
      java.time.Instant createdAt,
      java.time.Instant updatedAt,
      long revision,
      int messageCount) {}

  public record ConversationResponse(
      String id,
      String title,
      java.time.Instant createdAt,
      java.time.Instant updatedAt,
      long revision,
      List<ConversationMessageResponse> messages) {}

  public record ConversationMessageResponse(
      String id, String role, String content, java.time.Instant createdAt) {}
}
