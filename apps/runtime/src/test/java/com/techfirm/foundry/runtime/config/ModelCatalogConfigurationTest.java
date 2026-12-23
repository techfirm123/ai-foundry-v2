package com.techfirm.foundry.runtime.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.techfirm.foundry.platform.modelcatalog.port.in.ModelCatalog;
import com.techfirm.foundry.runtime.adapter.ollama.OllamaProviderProperties;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

@SpringJUnitConfig(classes = ModelCatalogConfiguration.class)
@TestPropertySource(
    properties = {
      "foundry.ai.providers.ollama.enabled=true",
      "foundry.ai.providers.ollama.base-url=http://127.0.0.1:11434"
    })
class ModelCatalogConfigurationTest {

  @Autowired private ModelCatalog modelCatalog;

  @Autowired private OllamaProviderProperties properties;

  @Test
  void shouldRegisterOllamaProviderInModelCatalog() {
    assertNotNull(modelCatalog);
    assertEquals(
        List.of("ollama"), modelCatalog.listProviders().stream().map(id -> id.value()).toList());
  }

  @Test
  void shouldBindOllamaProviderProperties() {
    assertEquals("http://127.0.0.1:11434", properties.getBaseUrl().toString());
    assertEquals(true, properties.isEnabled());
  }
}
