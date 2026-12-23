package com.techfirm.foundry.platform.applicationregistry.port.out;

import com.techfirm.foundry.platform.contracts.application.ApplicationRegistration;
import com.techfirm.foundry.platform.contracts.identity.ApplicationId;
import java.util.List;
import java.util.Optional;

/**
 * Persistence boundary for application registrations.
 *
 * <p>Implementations must enforce unique application IDs atomically when registering a new
 * application. Updates must atomically replace a registration only when its current value equals
 * the supplied expected value.
 *
 * <p>These guarantees allow the application service to detect duplicate registrations and
 * concurrent modifications without depending on a particular persistence technology.
 */
public interface ApplicationRegistrationStore {

  /**
   * Finds a registration by its application ID.
   *
   * @param applicationId application identifier
   * @return matching registration, if present
   */
  Optional<ApplicationRegistration> findById(ApplicationId applicationId);

  /**
   * Returns all registrations.
   *
   * @return all registrations; never {@code null}
   */
  List<ApplicationRegistration> findAll();

  /**
   * Inserts a registration only when its application ID does not already exist.
   *
   * <p>The operation must be atomic.
   *
   * @param registration initial registration
   * @return {@code true} when inserted; {@code false} when the ID already exists
   */
  boolean registerIfAbsent(ApplicationRegistration registration);

  /**
   * Replaces a registration only when its current value equals the expected value.
   *
   * <p>The comparison and replacement must be atomic. This is the optimistic concurrency boundary
   * for lifecycle changes.
   *
   * @param expected current registration expected by the caller
   * @param updated replacement registration
   * @return {@code true} when replaced; {@code false} when the expected value is no longer current
   */
  boolean replaceIfUnchanged(ApplicationRegistration expected, ApplicationRegistration updated);
}
