package com.techfirm.foundry.runtime.config;

import com.techfirm.foundry.platform.modelcatalog.application.service.ModelCatalogService;
import com.techfirm.foundry.platform.modelcatalog.port.in.ModelCatalog;
import com.techfirm.foundry.platform.modelcatalog.port.out.ModelGenerator;
import com.techfirm.foundry.platform.modelcatalog.port.out.ModelProvider;
import com.techfirm.foundry.runtime.adapter.ollama.OllamaModelGenerator;
import com.techfirm.foundry.runtime.adapter.ollama.OllamaModelProvider;
import com.techfirm.foundry.runtime.adapter.ollama.OllamaProviderProperties;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.ObjectMapper;

@Configuration
@EnableConfigurationProperties(OllamaProviderProperties.class)
public class ModelCatalogConfiguration {

  @Bean
  public ModelCatalog modelCatalog(List<ModelProvider> providers) {
    return new ModelCatalogService(providers);
  }

  @Bean
  @ConditionalOnProperty(
      prefix = "foundry.ai.providers.ollama",
      name = "enabled",
      havingValue = "true",
      matchIfMissing = true)
  public RestClient ollamaRestClient(OllamaProviderProperties properties) {
    SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
    requestFactory.setConnectTimeout(properties.getConnectTimeout());
    requestFactory.setReadTimeout(properties.getReadTimeout());

    return RestClient.builder()
        .baseUrl(properties.getBaseUrl().toString())
        .requestFactory(requestFactory)
        .build();
  }

  @Bean
  @ConditionalOnProperty(
      prefix = "foundry.ai.providers.ollama",
      name = "enabled",
      havingValue = "true",
      matchIfMissing = true)
  public ModelProvider ollamaModelProvider(
      RestClient ollamaRestClient, OllamaProviderProperties properties) {
    return new OllamaModelProvider(ollamaRestClient, properties.getBaseUrl().toString());
  }

  @Bean
  @ConditionalOnProperty(
      prefix = "foundry.ai.providers.ollama",
      name = "enabled",
      havingValue = "true",
      matchIfMissing = true)
  public ModelGenerator ollamaModelGenerator(
      RestClient ollamaRestClient, ObjectMapper objectMapper) {
    return new OllamaModelGenerator(ollamaRestClient, objectMapper);
  }
}
