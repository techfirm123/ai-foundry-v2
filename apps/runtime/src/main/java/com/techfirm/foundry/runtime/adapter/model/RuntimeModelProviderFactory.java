package com.techfirm.foundry.runtime.adapter.model;

import com.techfirm.foundry.platform.modelcatalog.port.out.ModelGenerator;
import com.techfirm.foundry.platform.modelcatalog.port.out.ModelProvider;
import com.techfirm.foundry.platform.providermanagement.domain.model.ProviderConfiguration;
import com.techfirm.foundry.runtime.adapter.ollama.OllamaModelGenerator;
import com.techfirm.foundry.runtime.adapter.ollama.OllamaModelProvider;
import java.net.URI;
import java.time.Duration;
import java.util.Objects;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.ObjectMapper;

/**
 * Creates runtime adapters for configured provider instances.
 *
 * <p>Provider-specific construction belongs here rather than in the lifecycle service.
 */
public class RuntimeModelProviderFactory {

  private final ObjectMapper objectMapper;
  private final Duration connectTimeout;
  private final Duration readTimeout;

  public RuntimeModelProviderFactory(
      ObjectMapper objectMapper, Duration connectTimeout, Duration readTimeout) {
    this.objectMapper = Objects.requireNonNull(objectMapper, "Object mapper is required.");
    this.connectTimeout = Objects.requireNonNull(connectTimeout, "Connect timeout is required.");
    this.readTimeout = Objects.requireNonNull(readTimeout, "Read timeout is required.");

    if (connectTimeout.isNegative() || connectTimeout.isZero()) {
      throw new IllegalArgumentException("Connect timeout must be positive.");
    }

    if (readTimeout.isNegative() || readTimeout.isZero()) {
      throw new IllegalArgumentException("Read timeout must be positive.");
    }
  }

  public RuntimeProviderAdapter create(ProviderConfiguration configuration) {
    Objects.requireNonNull(configuration, "Provider configuration is required.");

    if (!configuration.enabled()) {
      throw new IllegalArgumentException("Cannot create runtime adapters for a disabled provider.");
    }

    return switch (configuration.providerType().value()) {
      case "ollama" -> createOllama(configuration);
      default ->
          throw new UnsupportedOperationException(
              "Provider type is not supported by this runtime: "
                  + configuration.providerType().value());
    };
  }

  private RuntimeProviderAdapter createOllama(ProviderConfiguration configuration) {
    URI endpoint =
        configuration
            .endpoint()
            .orElseThrow(
                () ->
                    new IllegalArgumentException(
                        "An endpoint is required for Ollama provider "
                            + configuration.providerId().value()
                            + "."));

    SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
    requestFactory.setConnectTimeout(connectTimeout);
    requestFactory.setReadTimeout(readTimeout);

    RestClient restClient =
        RestClient.builder().baseUrl(endpoint.toString()).requestFactory(requestFactory).build();

    ModelProvider provider =
        new OllamaModelProvider(configuration.providerId(), restClient, endpoint.toString());

    ModelGenerator generator =
        new OllamaModelGenerator(configuration.providerId(), restClient, objectMapper);

    return new RuntimeProviderAdapter(provider, generator);
  }

  public record RuntimeProviderAdapter(ModelProvider provider, ModelGenerator generator) {

    public RuntimeProviderAdapter {
      Objects.requireNonNull(provider, "Model provider is required.");
      Objects.requireNonNull(generator, "Model generator is required.");
    }
  }
}
