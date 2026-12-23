package com.techfirm.foundry.platform.modelcatalog.application.service;

import com.techfirm.foundry.platform.modelcatalog.domain.exception.ModelProviderNotFoundException;
import com.techfirm.foundry.platform.modelcatalog.domain.model.ModelDescriptor;
import com.techfirm.foundry.platform.modelcatalog.domain.model.ProviderHealth;
import com.techfirm.foundry.platform.modelcatalog.domain.model.ProviderId;
import com.techfirm.foundry.platform.modelcatalog.port.in.ModelCatalog;
import com.techfirm.foundry.platform.modelcatalog.port.out.ModelProvider;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

public class ModelCatalogService implements ModelCatalog {

  private final Map<ProviderId, ModelProvider> providers;

  public ModelCatalogService(List<ModelProvider> providers) {
    Objects.requireNonNull(providers, "Model providers are required.");

    Map<ProviderId, ModelProvider> indexedProviders = new TreeMap<>();

    for (ModelProvider provider : providers) {
      Objects.requireNonNull(provider, "Model provider cannot be null.");

      ProviderId providerId =
          Objects.requireNonNull(provider.providerId(), "Provider ID cannot be null.");

      if (indexedProviders.putIfAbsent(providerId, provider) != null) {
        throw new IllegalArgumentException(
            "Duplicate model provider registration: " + providerId.value());
      }
    }

    this.providers = Map.copyOf(indexedProviders);
  }

  @Override
  public List<ProviderId> listProviders() {
    return providers.keySet().stream().sorted().toList();
  }

  @Override
  public ProviderHealth checkProvider(ProviderId providerId) {
    ModelProvider provider = getProvider(providerId);

    ProviderHealth health =
        Objects.requireNonNull(provider.checkHealth(), "Provider health cannot be null.");

    if (!providerId.equals(health.providerId())) {
      throw new IllegalStateException(
          "Provider health returned an unexpected provider ID: " + health.providerId().value());
    }

    return health;
  }

  @Override
  public List<ModelDescriptor> listModels(ProviderId providerId) {
    ModelProvider provider = getProvider(providerId);

    List<ModelDescriptor> models =
        Objects.requireNonNull(provider.listModels(), "Provider model list cannot be null.");

    for (ModelDescriptor model : models) {
      Objects.requireNonNull(model, "Provider model list cannot contain null values.");

      if (!providerId.equals(model.reference().providerId())) {
        throw new IllegalStateException(
            "Provider returned a model belonging to another provider: "
                + model.reference().providerId().value());
      }
    }

    return models.stream()
        .sorted(Comparator.comparing(model -> model.reference().modelId()))
        .toList();
  }

  private ModelProvider getProvider(ProviderId providerId) {
    Objects.requireNonNull(providerId, "Provider ID is required.");

    ModelProvider provider = providers.get(providerId);

    if (provider == null) {
      throw new ModelProviderNotFoundException(providerId);
    }

    return provider;
  }
}
