package com.techfirm.foundry.runtime.config;

import com.techfirm.foundry.platform.providermanagement.application.service.ProviderManagementService;
import com.techfirm.foundry.platform.providermanagement.port.in.ProviderManagement;
import com.techfirm.foundry.platform.providermanagement.port.out.ProviderConfigurationStore;
import com.techfirm.foundry.runtime.adapter.model.ProviderRuntimeBootstrap;
import com.techfirm.foundry.runtime.adapter.model.RuntimeAwareProviderManagement;
import com.techfirm.foundry.runtime.adapter.model.RuntimeModelProviderFactory;
import com.techfirm.foundry.runtime.adapter.model.RuntimeModelProviderRegistry;
import com.techfirm.foundry.runtime.adapter.ollama.OllamaProviderProperties;
import com.techfirm.foundry.runtime.adapter.persistence.SqliteProviderConfigurationStore;
import java.time.Clock;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.ObjectMapper;

@Configuration
public class ProviderManagementConfiguration {

  @Bean
  public Clock foundryClock() {
    return Clock.systemUTC();
  }

  @Bean
  public ProviderConfigurationStore providerConfigurationStore(
      JdbcTemplate jdbcTemplate, PlatformTransactionManager transactionManager) {

    return new SqliteProviderConfigurationStore(
        jdbcTemplate, new TransactionTemplate(transactionManager));
  }

  @Bean
  public RuntimeModelProviderFactory runtimeModelProviderFactory(
      ObjectMapper objectMapper, OllamaProviderProperties properties) {

    return new RuntimeModelProviderFactory(
        objectMapper, properties.getConnectTimeout(), properties.getReadTimeout());
  }

  @Bean
  public ProviderManagement providerManagement(
      ProviderConfigurationStore store,
      RuntimeModelProviderRegistry registry,
      RuntimeModelProviderFactory adapterFactory,
      Clock foundryClock) {

    ProviderManagement persistentManagement = new ProviderManagementService(store, foundryClock);

    return new RuntimeAwareProviderManagement(persistentManagement, registry, adapterFactory);
  }

  @Bean
  public ApplicationRunner providerRuntimeBootstrap(
      ProviderConfigurationStore store,
      RuntimeModelProviderRegistry registry,
      RuntimeModelProviderFactory adapterFactory,
      OllamaProviderProperties properties,
      Clock foundryClock) {

    return new ProviderRuntimeBootstrap(store, registry, adapterFactory, properties, foundryClock);
  }
}
