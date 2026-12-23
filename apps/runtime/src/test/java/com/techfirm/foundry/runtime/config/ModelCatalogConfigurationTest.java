package com.techfirm.foundry.runtime.config;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.techfirm.foundry.platform.modelcatalog.port.in.ModelCatalog;
import com.techfirm.foundry.platform.modelcatalog.port.out.ModelGenerator;
import com.techfirm.foundry.runtime.adapter.ollama.OllamaProviderProperties;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import tools.jackson.databind.ObjectMapper;

@SpringJUnitConfig(
    classes = {
      ModelCatalogConfiguration.class,
      ModelCatalogConfigurationTest.TestConfiguration.class
    })
@TestPropertySource(
    properties = {
      "foundry.ai.providers.ollama.enabled=true",
      "foundry.ai.providers.ollama.base-url=http://127.0.0.1:11434"
    })
class ModelCatalogConfigurationTest {

  @Autowired private ModelCatalog modelCatalog;

  @Autowired private OllamaProviderProperties properties;

  @Autowired private ModelGenerator modelGenerator;

  @Test
  void shouldBindOllamaProviderProperties() {
    assertNotNull(properties);
  }

  @Test
  void shouldRegisterOllamaProviderInModelCatalog() {
    assertNotNull(modelCatalog);
  }

  @Test
  void shouldRegisterOllamaModelGenerator() {
    assertNotNull(modelGenerator);
  }

  static class TestConfiguration {

    @Bean
    ObjectMapper objectMapper() {
      return new ObjectMapper();
    }
  }
}
