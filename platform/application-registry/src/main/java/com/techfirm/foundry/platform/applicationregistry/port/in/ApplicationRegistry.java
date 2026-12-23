package com.techfirm.foundry.platform.applicationregistry.port.in;

import com.techfirm.foundry.platform.contracts.application.ApplicationDescriptor;
import com.techfirm.foundry.platform.contracts.application.ApplicationRegistration;
import com.techfirm.foundry.platform.contracts.identity.ApplicationId;
import java.util.List;
import java.util.Optional;

/** Public use-case boundary for managing platform application registrations. */
public interface ApplicationRegistry {

  /**
   * Registers an application in the REGISTERED state.
   *
   * @param descriptor application metadata
   * @return created registration
   * @throws com.techfirm.foundry.platform.applicationregistry.domain.exception
   *     .DuplicateApplicationRegistrationException when the ID is already registered
   */
  ApplicationRegistration register(ApplicationDescriptor descriptor);

  /**
   * Finds an application registration.
   *
   * @param applicationId application identifier
   * @return matching registration, if present
   */
  Optional<ApplicationRegistration> find(ApplicationId applicationId);

  /**
   * Lists registrations in deterministic application-ID order.
   *
   * @return immutable, sorted registration list
   */
  List<ApplicationRegistration> list();

  /**
   * Enables a registered or disabled application.
   *
   * @param applicationId application identifier
   * @return updated registration
   */
  ApplicationRegistration enable(ApplicationId applicationId);

  /**
   * Disables an enabled application.
   *
   * @param applicationId application identifier
   * @return updated registration
   */
  ApplicationRegistration disable(ApplicationId applicationId);

  /**
   * Permanently revokes an application registration.
   *
   * @param applicationId application identifier
   * @return updated registration
   */
  ApplicationRegistration revoke(ApplicationId applicationId);
}
