package com.techfirm.foundry.runtime.config;

import com.techfirm.foundry.platform.conversations.application.service.ConversationManagementService;
import com.techfirm.foundry.platform.conversations.port.in.ConversationManagement;
import com.techfirm.foundry.platform.conversations.port.out.ConversationStore;
import com.techfirm.foundry.runtime.adapter.persistence.SqliteConversationStore;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Configuration
public class ConversationConfiguration {

  @Bean
  public TransactionTemplate conversationTransactionTemplate(
      PlatformTransactionManager transactionManager) {
    return new TransactionTemplate(transactionManager);
  }

  @Bean
  public ConversationStore conversationStore(
      JdbcTemplate jdbcTemplate, TransactionTemplate conversationTransactionTemplate) {
    return new SqliteConversationStore(jdbcTemplate, conversationTransactionTemplate);
  }

  @Bean
  public ConversationManagement conversationManagement(ConversationStore conversationStore) {
    return new ConversationManagementService(conversationStore, Clock.systemUTC());
  }
}
