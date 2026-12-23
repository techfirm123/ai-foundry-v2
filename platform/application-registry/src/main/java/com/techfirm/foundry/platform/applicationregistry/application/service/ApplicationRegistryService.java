package com.techfirm.foundry.platform.applicationregistry.application.service;

import com.techfirm.foundry.platform.applicationregistry.domain.exception.ApplicationRegistrationConflictException;
import com.techfirm.foundry.platform.applicationregistry.domain.exception.ApplicationRegistrationNotFoundException;
import com.techfirm.foundry.platform.applicationregistry.domain.exception.DuplicateApplicationRegistrationException;
import com.techfirm.foundry.platform.applicationregistry.port.in.ApplicationRegistry;
import com.techfirm.foundry.platform.applicationregistry.port.out.ApplicationRegistrationStore;
import com.techfirm.foundry.platform.contracts.application.ApplicationDescriptor;
import com.techfirm.foundry.platform.contracts.application.ApplicationRegistration;
import com.techfirm.foundry.platform.contracts.identity.ApplicationId;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.UnaryOperator;

/**
 * Default application registry use-case implementation.
 *
 * <p>This service contains no framework or persistence-specific code. Atomicity and durable storage
 * are responsibilities of the configured {@link ApplicationRegistrationStore}.
 */
public final class ApplicationRegistryService implements ApplicationRegistry {

  private final ApplicationRegistrationStore store;

  public ApplicationRegistryService(ApplicationRegistrationStore store) {
    this.store = Objects.requireNonNull(store, "Application registration store is required.");
  }

  @Override
  public ApplicationRegistration register(ApplicationDescriptor descriptor) {
    Objects.requireNonNull(descriptor, "Application descriptor is required.");

    ApplicationRegistration registration = ApplicationRegistration.register(descriptor);

    if (!store.registerIfAbsent(registration)) {
      throw new DuplicateApplicationRegistrationException(descriptor.applicationId().value());
    }

    return registration;
  }

  @Override
  public Optional<ApplicationRegistration> find(ApplicationId applicationId) {
    Objects.requireNonNull(applicationId, "Application ID is required.");
    return store.findById(applicationId);
  }

  @Override
  public List<ApplicationRegistration> list() {
    return store.findAll().stream()
        .sorted(
            Comparator.comparing(registration -> registration.descriptor().applicationId().value()))
        .toList();
  }

  @Override
  public ApplicationRegistration enable(ApplicationId applicationId) {
    return transition(applicationId, ApplicationRegistration::enable);
  }

  @Override
  public ApplicationRegistration disable(ApplicationId applicationId) {
    return transition(applicationId, ApplicationRegistration::disable);
  }

  @Override
  public ApplicationRegistration revoke(ApplicationId applicationId) {
    return transition(applicationId, ApplicationRegistration::revoke);
  }

  private ApplicationRegistration transition(
      ApplicationId applicationId, UnaryOperator<ApplicationRegistration> operation) {

    Objects.requireNonNull(applicationId, "Application ID is required.");

    ApplicationRegistration current =
        store
            .findById(applicationId)
            .orElseThrow(() -> new ApplicationRegistrationNotFoundException(applicationId.value()));

    ApplicationRegistration updated = operation.apply(current);

    if (!store.replaceIfUnchanged(current, updated)) {
      throw new ApplicationRegistrationConflictException(applicationId.value());
    }

    return updated;
  }
}
