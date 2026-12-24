package com.techfirm.foundry.runtime.adapter.ollama;

import com.techfirm.foundry.platform.modelcatalog.domain.exception.ModelProviderUnavailableException;
import com.techfirm.foundry.platform.modelcatalog.domain.model.ModelDescriptor;
import com.techfirm.foundry.platform.modelcatalog.domain.model.ModelReference;
import com.techfirm.foundry.platform.modelcatalog.domain.model.ProviderHealth;
import com.techfirm.foundry.platform.modelcatalog.domain.model.ProviderId;
import com.techfirm.foundry.platform.modelcatalog.port.out.ModelProvider;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

public class OllamaModelProvider implements ModelProvider {

  private static final ProviderId DEFAULT_PROVIDER_ID = ProviderId.of("ollama");

  private final ProviderId providerId;
  private final RestClient restClient;
  private final String baseUrl;

  public OllamaModelProvider(RestClient restClient, String baseUrl) {
    this(DEFAULT_PROVIDER_ID, restClient, baseUrl);
  }

  public OllamaModelProvider(ProviderId providerId, RestClient restClient, String baseUrl) {
    this.providerId = Objects.requireNonNull(providerId, "Provider ID is required.");
    this.restClient = Objects.requireNonNull(restClient, "Rest client is required.");
    this.baseUrl = Objects.requireNonNull(baseUrl, "Base URL is required.");
  }

  @Override
  public ProviderId providerId() {
    return providerId;
  }

  @Override
  public ProviderHealth checkHealth() {
    try {
      OllamaVersionResponse response =
          restClient.get().uri("/api/version").retrieve().body(OllamaVersionResponse.class);

      if (response == null || response.version() == null || response.version().isBlank()) {
        return ProviderHealth.unavailable(
            providerId, "Ollama returned an invalid version response.");
      }

      return ProviderHealth.available(providerId);
    } catch (RestClientException exception) {
      return ProviderHealth.unavailable(providerId, "Ollama is not reachable at " + baseUrl + ".");
    }
  }

  @Override
  public List<ModelDescriptor> listModels() {
    try {
      OllamaTagsResponse response =
          restClient.get().uri("/api/tags").retrieve().body(OllamaTagsResponse.class);

      if (response == null || response.models() == null) {
        return List.of();
      }

      return response.models().stream().map(this::toModelDescriptor).toList();
    } catch (RestClientException exception) {
      throw new ModelProviderUnavailableException(
          "Unable to retrieve models from Ollama at " + baseUrl + ".", exception);
    }
  }

  private ModelDescriptor toModelDescriptor(OllamaModelResponse model) {
    String modelId = model.name();

    if (modelId == null || modelId.isBlank()) {
      modelId = model.model();
    }

    if (modelId == null || modelId.isBlank()) {
      throw new IllegalStateException("Ollama returned a model without a name.");
    }

    return new ModelDescriptor(ModelReference.of(providerId, modelId), modelId, Optional.empty());
  }

  public record OllamaVersionResponse(String version) {}

  public record OllamaTagsResponse(List<OllamaModelResponse> models) {}

  public record OllamaModelResponse(String name, String model) {}
}
