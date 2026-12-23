package com.techfirm.foundry.runtime.config;

import com.techfirm.foundry.platform.applicationregistry.application.service.ApplicationRegistryService;
import com.techfirm.foundry.platform.applicationregistry.port.in.ApplicationRegistry;
import com.techfirm.foundry.platform.applicationregistry.port.out.ApplicationRegistrationStore;
import com.techfirm.foundry.runtime.adapter.persistence.SqliteApplicationRegistrationStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

@Configuration
public class ApplicationRegistryConfiguration {

  @Bean
  public ApplicationRegistrationStore applicationRegistrationStore(JdbcTemplate jdbcTemplate) {
    return new SqliteApplicationRegistrationStore(jdbcTemplate);
  }

  @Bean
  public ApplicationRegistry applicationRegistry(ApplicationRegistrationStore store) {
    return new ApplicationRegistryService(store);
  }
}
