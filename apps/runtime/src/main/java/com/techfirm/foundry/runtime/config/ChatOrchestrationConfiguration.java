package com.techfirm.foundry.runtime.config;

import com.techfirm.foundry.platform.chatorchestration.application.service.ChatOrchestrationService;
import com.techfirm.foundry.platform.chatorchestration.application.service.ChatStreamingService;
import com.techfirm.foundry.platform.chatorchestration.port.in.ChatOrchestration;
import com.techfirm.foundry.platform.chatorchestration.port.in.ChatStreaming;
import com.techfirm.foundry.platform.conversations.port.in.ConversationManagement;
import com.techfirm.foundry.platform.modelcatalog.port.out.ModelGenerator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ChatOrchestrationConfiguration {

  @Bean
  public ChatOrchestration chatOrchestration(
      ConversationManagement conversationManagement, ModelGenerator modelGenerator) {
    return new ChatOrchestrationService(conversationManagement, modelGenerator);
  }

  @Bean
  public ChatStreaming chatStreaming(
      ConversationManagement conversationManagement, ModelGenerator modelGenerator) {
    return new ChatStreamingService(conversationManagement, modelGenerator);
  }
}
