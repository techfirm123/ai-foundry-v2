package com.techfirm.foundry.runtime.adapter.model;

import com.techfirm.foundry.platform.modelcatalog.domain.exception.ModelGenerationException;
import com.techfirm.foundry.platform.modelcatalog.domain.exception.ModelProviderNotFoundException;
import com.techfirm.foundry.platform.modelcatalog.domain.generation.GenerationEvent;
import com.techfirm.foundry.platform.modelcatalog.domain.generation.GenerationRequest;
import com.techfirm.foundry.platform.modelcatalog.domain.generation.GenerationResult;
import com.techfirm.foundry.platform.modelcatalog.domain.model.ModelDescriptor;
import com.techfirm.foundry.platform.modelcatalog.domain.model.ModelReference;
import com.techfirm.foundry.platform.modelcatalog.domain.model.ProviderHealth;
import com.techfirm.foundry.platform.modelcatalog.domain.model.ProviderId;
import com.techfirm.foundry.platform.modelcatalog.port.in.ModelCatalog;
import com.techfirm.foundry.platform.modelcatalog.port.out.ModelGenerator;
import com.techfirm.foundry.platform.modelcatalog.port.out.ModelProvider;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Flow;

/**
 * Runtime registry for configured model-provider instances.
 *
 * <p>Each registration binds model discovery and generation to the same provider identity. Updates
 * replace the complete registration atomically, so requests never observe a partially updated
 * provider.
 *
 * <p>This is a runtime adapter. Provider-neutral contracts remain in the platform module.
 */
public final class RuntimeModelProviderRegistry implements ModelCatalog, ModelGenerator {

  private volatile Map<ProviderId, Registration> registrations = Map.of();

  public synchronized void register(
      ProviderId providerId, ModelProvider provider, ModelGenerator generator) {

    Registration registration = new Registration(providerId, provider, generator);

    if (registrations.containsKey(providerId)) {
      throw new IllegalArgumentException(
          "Model provider is already registered: " + providerId.value());
    }

    Map<ProviderId, Registration> updated = new HashMap<>(registrations);
    updated.put(providerId, registration);
    registrations = Map.copyOf(updated);
  }

  /**
   * Replaces an existing provider registration, or registers it if the ID is not yet present.
   *
   * <p>The provider ID cannot change as part of replacement. Call {@link #unregister(ProviderId)}
   * followed by {@link #register(ProviderId, ModelProvider, ModelGenerator)} to change identity.
   */
  public synchronized void replace(
      ProviderId providerId, ModelProvider provider, ModelGenerator generator) {

    Registration registration = new Registration(providerId, provider, generator);
    Map<ProviderId, Registration> updated = new HashMap<>(registrations);
    updated.put(providerId, registration);
    registrations = Map.copyOf(updated);
  }

  public synchronized boolean unregister(ProviderId providerId) {
    Objects.requireNonNull(providerId, "Provider ID is required.");

    if (!registrations.containsKey(providerId)) {
      return false;
    }

    Map<ProviderId, Registration> updated = new HashMap<>(registrations);
    updated.remove(providerId);
    registrations = Map.copyOf(updated);
    return true;
  }

  @Override
  public List<ProviderId> listProviders() {
    return registrations.keySet().stream().sorted().toList();
  }

  @Override
  public ProviderHealth checkProvider(ProviderId providerId) {
    Registration registration = getRegistration(providerId);
    ProviderHealth health =
        Objects.requireNonNull(
            registration.provider().checkHealth(), "Provider health cannot be null.");

    if (!providerId.equals(health.providerId())) {
      throw new IllegalStateException(
          "Provider health returned an unexpected provider ID: " + health.providerId().value());
    }

    return health;
  }

  @Override
  public List<ModelDescriptor> listModels(ProviderId providerId) {
    Registration registration = getRegistration(providerId);
    List<ModelDescriptor> models =
        Objects.requireNonNull(
            registration.provider().listModels(), "Provider model list cannot be null.");

    List<ModelDescriptor> validated = new ArrayList<>(models.size());

    for (ModelDescriptor model : models) {
      Objects.requireNonNull(model, "Provider model list cannot contain null values.");

      if (!providerId.equals(model.reference().providerId())) {
        throw new IllegalStateException(
            "Provider returned a model belonging to another provider: "
                + model.reference().providerId().value());
      }

      validated.add(model);
    }

    return validated.stream()
        .sorted(Comparator.comparing(model -> model.reference().modelId()))
        .toList();
  }

  @Override
  public GenerationResult generate(GenerationRequest request) {
    Objects.requireNonNull(request, "Generation request is required.");
    return getGenerator(request.modelReference()).generate(request);
  }

  @Override
  public Flow.Publisher<GenerationEvent> stream(GenerationRequest request) {
    Objects.requireNonNull(request, "Generation request is required.");
    return getGenerator(request.modelReference()).stream(request);
  }

  private Registration getRegistration(ProviderId providerId) {
    Objects.requireNonNull(providerId, "Provider ID is required.");

    Registration registration = registrations.get(providerId);

    if (registration == null) {
      throw new ModelProviderNotFoundException(providerId);
    }

    return registration;
  }

  private ModelGenerator getGenerator(ModelReference modelReference) {
    Objects.requireNonNull(modelReference, "Model reference is required.");

    Registration registration = registrations.get(modelReference.providerId());

    if (registration == null) {
      throw new ModelGenerationException(
          "No model generator is registered for provider: " + modelReference.providerId().value());
    }

    return registration.generator();
  }

  private record Registration(
      ProviderId providerId, ModelProvider provider, ModelGenerator generator) {

    private Registration {
      Objects.requireNonNull(providerId, "Provider ID is required.");
      Objects.requireNonNull(provider, "Model provider is required.");
      Objects.requireNonNull(generator, "Model generator is required.");

      if (!providerId.equals(provider.providerId())) {
        throw new IllegalArgumentException(
            "Registered provider ID does not match the model provider ID.");
      }
    }
  }
}
