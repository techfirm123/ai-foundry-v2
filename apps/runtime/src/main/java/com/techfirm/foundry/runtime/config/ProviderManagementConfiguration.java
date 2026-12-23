package com.techfirm.foundry.runtime.config;

import com.techfirm.foundry.platform.providermanagement.application.service.ProviderManagementService;
import com.techfirm.foundry.platform.providermanagement.port.in.ProviderManagement;
import com.techfirm.foundry.platform.providermanagement.port.out.ProviderConfigurationStore;
import com.techfirm.foundry.runtime.adapter.persistence.SqliteProviderConfigurationStore;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Configuration
public class ProviderManagementConfiguration {

  @Bean
  public ProviderConfigurationStore providerConfigurationStore(
      JdbcTemplate jdbcTemplate, PlatformTransactionManager transactionManager) {

    return new SqliteProviderConfigurationStore(
        jdbcTemplate, new TransactionTemplate(transactionManager));
  }

  @Bean
  public ProviderManagement providerManagement(ProviderConfigurationStore store) {
    return new ProviderManagementService(store, Clock.systemUTC());
  }
}
