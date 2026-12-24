package com.techfirm.foundry.runtime.config;

import com.techfirm.foundry.platform.modelcatalog.domain.model.ProviderId;
import com.techfirm.foundry.runtime.adapter.model.RuntimeModelProviderRegistry;
import com.techfirm.foundry.runtime.adapter.ollama.OllamaModelGenerator;
import com.techfirm.foundry.runtime.adapter.ollama.OllamaModelProvider;
import com.techfirm.foundry.runtime.adapter.ollama.OllamaProviderProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.ObjectMapper;

@Configuration
@EnableConfigurationProperties(OllamaProviderProperties.class)
public class ModelCatalogConfiguration {

  private static final ProviderId OLLAMA_PROVIDER_ID = ProviderId.of("ollama");

  @Bean
  public RuntimeModelProviderRegistry runtimeModelProviderRegistry(
      OllamaProviderProperties properties, ObjectMapper objectMapper) {

    RuntimeModelProviderRegistry registry = new RuntimeModelProviderRegistry();

    if (!properties.isEnabled()) {
      return registry;
    }

    SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
    requestFactory.setConnectTimeout(properties.getConnectTimeout());
    requestFactory.setReadTimeout(properties.getReadTimeout());

    RestClient restClient =
        RestClient.builder()
            .baseUrl(properties.getBaseUrl().toString())
            .requestFactory(requestFactory)
            .build();

    OllamaModelProvider provider =
        new OllamaModelProvider(OLLAMA_PROVIDER_ID, restClient, properties.getBaseUrl().toString());

    OllamaModelGenerator generator =
        new OllamaModelGenerator(OLLAMA_PROVIDER_ID, restClient, objectMapper);

    registry.register(OLLAMA_PROVIDER_ID, provider, generator);

    return registry;
  }
}
