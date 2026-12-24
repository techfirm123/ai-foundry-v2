package com.techfirm.foundry.runtime.adapter.model;

import com.techfirm.foundry.platform.modelcatalog.domain.model.ProviderId;
import com.techfirm.foundry.platform.providermanagement.domain.model.ProviderConfiguration;
import com.techfirm.foundry.platform.providermanagement.port.in.ProviderManagement;
import java.util.List;
import java.util.Objects;

/**
 * Coordinates persisted provider configuration changes with the active runtime registry.
 *
 * <p>The underlying provider-management service remains responsible for persistence and revision
 * validation. This decorator handles runtime adapter lifecycle.
 */
public class RuntimeAwareProviderManagement implements ProviderManagement {

  private final ProviderManagement delegate;
  private final RuntimeModelProviderRegistry registry;
  private final RuntimeModelProviderFactory adapterFactory;

  public RuntimeAwareProviderManagement(
      ProviderManagement delegate,
      RuntimeModelProviderRegistry registry,
      RuntimeModelProviderFactory adapterFactory) {
    this.delegate = Objects.requireNonNull(delegate, "Provider management delegate is required.");
    this.registry = Objects.requireNonNull(registry, "Runtime provider registry is required.");
    this.adapterFactory =
        Objects.requireNonNull(adapterFactory, "Runtime provider factory is required.");
  }

  @Override
  public synchronized ProviderConfiguration register(ProviderConfiguration configuration) {
    Objects.requireNonNull(configuration, "Provider configuration is required.");

    RuntimeModelProviderFactory.RuntimeProviderAdapter adapter =
        configuration.enabled() ? adapterFactory.create(configuration) : null;

    ProviderConfiguration registered = delegate.register(configuration);

    if (adapter != null) {
      registry.replace(registered.providerId(), adapter.provider(), adapter.generator());
    }

    return registered;
  }

  @Override
  public ProviderConfiguration get(ProviderId providerId) {
    return delegate.get(providerId);
  }

  @Override
  public List<ProviderConfiguration> list() {
    return delegate.list();
  }

  @Override
  public synchronized ProviderConfiguration update(
      ProviderId providerId, long expectedRevision, ProviderConfiguration replacement) {

    Objects.requireNonNull(providerId, "Provider ID is required.");
    Objects.requireNonNull(replacement, "Replacement configuration is required.");

    RuntimeModelProviderFactory.RuntimeProviderAdapter adapter =
        replacement.enabled() ? adapterFactory.create(replacement) : null;

    ProviderConfiguration updated = delegate.update(providerId, expectedRevision, replacement);

    if (updated.enabled()) {
      registry.replace(updated.providerId(), adapter.provider(), adapter.generator());
    } else {
      registry.unregister(updated.providerId());
    }

    return updated;
  }

  @Override
  public synchronized ProviderConfiguration setEnabled(
      ProviderId providerId, long expectedRevision, boolean enabled) {

    Objects.requireNonNull(providerId, "Provider ID is required.");

    ProviderConfiguration current = delegate.get(providerId);

    ProviderConfiguration activationConfiguration =
        enabled && !current.enabled() ? current.withEnabled(true, current.updatedAt()) : current;

    RuntimeModelProviderFactory.RuntimeProviderAdapter adapter =
        enabled ? adapterFactory.create(activationConfiguration) : null;

    ProviderConfiguration updated = delegate.setEnabled(providerId, expectedRevision, enabled);

    if (updated.enabled()) {
      registry.replace(updated.providerId(), adapter.provider(), adapter.generator());
    } else {
      registry.unregister(updated.providerId());
    }

    return updated;
  }
}
