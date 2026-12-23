package com.techfirm.foundry.platform.applicationregistry.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.techfirm.foundry.platform.applicationregistry.domain.exception.ApplicationRegistrationConflictException;
import com.techfirm.foundry.platform.applicationregistry.domain.exception.ApplicationRegistrationNotFoundException;
import com.techfirm.foundry.platform.applicationregistry.domain.exception.DuplicateApplicationRegistrationException;
import com.techfirm.foundry.platform.applicationregistry.port.out.ApplicationRegistrationStore;
import com.techfirm.foundry.platform.contracts.application.ApplicationDescriptor;
import com.techfirm.foundry.platform.contracts.application.ApplicationRegistration;
import com.techfirm.foundry.platform.contracts.application.ApplicationStatus;
import com.techfirm.foundry.platform.contracts.identity.ApplicationId;
import com.techfirm.foundry.platform.contracts.version.ApplicationVersion;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ApplicationRegistryServiceTest {

  private InMemoryApplicationRegistrationStore store;
  private ApplicationRegistryService registry;

  @BeforeEach
  void setUp() {
    store = new InMemoryApplicationRegistrationStore();
    registry = new ApplicationRegistryService(store);
  }

  @Test
  void registerCreatesRegistrationInRegisteredState() {
    ApplicationDescriptor descriptor = descriptor("agentverse");

    ApplicationRegistration result = registry.register(descriptor);

    assertEquals(descriptor, result.descriptor());
    assertEquals(ApplicationStatus.REGISTERED, result.status());
    assertEquals(Optional.of(result), registry.find(descriptor.applicationId()));
  }

  @Test
  void registerRejectsDuplicateApplicationId() {
    ApplicationDescriptor descriptor = descriptor("agentverse");

    registry.register(descriptor);

    assertThrows(
        DuplicateApplicationRegistrationException.class, () -> registry.register(descriptor));
  }

  @Test
  void findReturnsEmptyWhenApplicationDoesNotExist() {
    assertTrue(registry.find(ApplicationId.of("agentverse")).isEmpty());
  }

  @Test
  void listReturnsRegistrationsInApplicationIdOrder() {
    registry.register(descriptor("workforce"));
    registry.register(descriptor("agentverse"));
    registry.register(descriptor("studio"));

    List<String> applicationIds =
        registry.list().stream()
            .map(registration -> registration.descriptor().applicationId().value())
            .toList();

    assertEquals(List.of("agentverse", "studio", "workforce"), applicationIds);
  }

  @Test
  void listReturnsUnmodifiableList() {
    registry.register(descriptor("agentverse"));

    assertThrows(UnsupportedOperationException.class, () -> registry.list().clear());
  }

  @Test
  void enableTransitionsRegisteredApplicationToEnabled() {
    registry.register(descriptor("agentverse"));

    ApplicationRegistration result = registry.enable(ApplicationId.of("agentverse"));

    assertEquals(ApplicationStatus.ENABLED, result.status());
  }

  @Test
  void disableTransitionsEnabledApplicationToDisabled() {
    registry.register(descriptor("agentverse"));
    registry.enable(ApplicationId.of("agentverse"));

    ApplicationRegistration result = registry.disable(ApplicationId.of("agentverse"));

    assertEquals(ApplicationStatus.DISABLED, result.status());
  }

  @Test
  void enableTransitionsDisabledApplicationToEnabled() {
    registry.register(descriptor("agentverse"));
    registry.enable(ApplicationId.of("agentverse"));
    registry.disable(ApplicationId.of("agentverse"));

    ApplicationRegistration result = registry.enable(ApplicationId.of("agentverse"));

    assertEquals(ApplicationStatus.ENABLED, result.status());
  }

  @Test
  void revokeTransitionsRegisteredApplicationToRevoked() {
    registry.register(descriptor("agentverse"));

    ApplicationRegistration result = registry.revoke(ApplicationId.of("agentverse"));

    assertEquals(ApplicationStatus.REVOKED, result.status());
  }

  @Test
  void revokeTransitionsEnabledApplicationToRevoked() {
    registry.register(descriptor("agentverse"));
    registry.enable(ApplicationId.of("agentverse"));

    ApplicationRegistration result = registry.revoke(ApplicationId.of("agentverse"));

    assertEquals(ApplicationStatus.REVOKED, result.status());
  }

  @Test
  void lifecycleOperationRejectsUnknownApplication() {
    assertThrows(
        ApplicationRegistrationNotFoundException.class,
        () -> registry.enable(ApplicationId.of("unknown")));
  }

  @Test
  void revokedApplicationCannotBeEnabledAgain() {
    registry.register(descriptor("agentverse"));
    registry.revoke(ApplicationId.of("agentverse"));

    assertThrows(
        IllegalStateException.class, () -> registry.enable(ApplicationId.of("agentverse")));
  }

  @Test
  void lifecycleOperationReportsConcurrentModification() {
    ApplicationDescriptor descriptor = descriptor("agentverse");
    ApplicationRegistration original = ApplicationRegistration.register(descriptor);
    store.registerIfAbsent(original);
    store.rejectNextReplacement();

    assertThrows(
        ApplicationRegistrationConflictException.class,
        () -> registry.enable(descriptor.applicationId()));
  }

  @Test
  void findReturnsUpdatedRegistrationAfterLifecycleChange() {
    registry.register(descriptor("agentverse"));

    registry.enable(ApplicationId.of("agentverse"));

    assertEquals(
        ApplicationStatus.ENABLED,
        registry.find(ApplicationId.of("agentverse")).orElseThrow().status());
  }

  @Test
  void constructorRejectsNullStore() {
    assertThrows(NullPointerException.class, () -> new ApplicationRegistryService(null));
  }

  @Test
  void registerRejectsNullDescriptor() {
    assertThrows(NullPointerException.class, () -> registry.register(null));
  }

  @Test
  void findRejectsNullApplicationId() {
    assertThrows(NullPointerException.class, () -> registry.find(null));
  }

  private ApplicationDescriptor descriptor(String applicationId) {
    return new ApplicationDescriptor(
        ApplicationId.of(applicationId),
        applicationId,
        ApplicationVersion.of("1.0.0"),
        ApplicationVersion.of("1.0.0"));
  }

  /**
   * Test-only implementation. Production adapters must provide durable storage and atomic
   * uniqueness and replacement guarantees.
   */
  private static final class InMemoryApplicationRegistrationStore
      implements ApplicationRegistrationStore {

    private final Map<ApplicationId, ApplicationRegistration> registrations = new HashMap<>();
    private boolean rejectNextReplacement;

    @Override
    public Optional<ApplicationRegistration> findById(ApplicationId applicationId) {
      return Optional.ofNullable(registrations.get(applicationId));
    }

    @Override
    public List<ApplicationRegistration> findAll() {
      return new ArrayList<>(registrations.values());
    }

    @Override
    public boolean registerIfAbsent(ApplicationRegistration registration) {
      ApplicationId applicationId = registration.descriptor().applicationId();

      if (registrations.containsKey(applicationId)) {
        return false;
      }

      registrations.put(applicationId, registration);
      return true;
    }

    @Override
    public boolean replaceIfUnchanged(
        ApplicationRegistration expected, ApplicationRegistration updated) {

      if (rejectNextReplacement) {
        rejectNextReplacement = false;
        return false;
      }

      ApplicationId applicationId = expected.descriptor().applicationId();

      if (!expected.equals(registrations.get(applicationId))) {
        return false;
      }

      registrations.put(applicationId, updated);
      return true;
    }

    private void rejectNextReplacement() {
      rejectNextReplacement = true;
    }
  }
}
