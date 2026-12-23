package com.techfirm.foundry.runtime.config;

import com.techfirm.foundry.platform.chatorchestration.application.service.ChatOrchestrationService;
import com.techfirm.foundry.platform.chatorchestration.port.in.ChatOrchestration;
import com.techfirm.foundry.platform.conversations.port.in.ConversationManagement;
import com.techfirm.foundry.platform.modelcatalog.port.out.ModelGenerator;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ChatOrchestrationConfiguration {

  @Bean
  @ConditionalOnBean({ConversationManagement.class, ModelGenerator.class})
  public ChatOrchestration chatOrchestration(
      ConversationManagement conversationManagement, ModelGenerator modelGenerator) {
    return new ChatOrchestrationService(conversationManagement, modelGenerator);
  }
}
