package com.techfirm.foundry.runtime.adapter.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.techfirm.foundry.platform.contracts.application.ApplicationDescriptor;
import com.techfirm.foundry.platform.contracts.application.ApplicationRegistration;
import com.techfirm.foundry.platform.contracts.application.ApplicationStatus;
import com.techfirm.foundry.platform.contracts.identity.ApplicationId;
import com.techfirm.foundry.platform.contracts.version.ApplicationVersion;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;

class SqliteApplicationRegistrationStoreTest {

  @TempDir Path temporaryDirectory;

  private SqliteApplicationRegistrationStore store;

  @BeforeEach
  void setUp() {
    Path databaseFile = temporaryDirectory.resolve("registry-test.sqlite3");

    DriverManagerDataSource dataSource = new DriverManagerDataSource();
    dataSource.setDriverClassName("org.sqlite.JDBC");
    dataSource.setUrl("jdbc:sqlite:" + databaseFile);

    new ResourceDatabasePopulator(new ClassPathResource("db/schema.sql")).execute(dataSource);

    store = new SqliteApplicationRegistrationStore(new JdbcTemplate(dataSource));
  }

  @Test
  void shouldPersistAndRetrieveRegistration() {
    ApplicationRegistration registration = registeredApplication("agentverse");

    assertTrue(store.registerIfAbsent(registration));

    assertEquals(registration, store.findById(ApplicationId.of("agentverse")).orElseThrow());
  }

  @Test
  void shouldRejectDuplicateApplicationId() {
    ApplicationRegistration registration = registeredApplication("agentverse");

    assertTrue(store.registerIfAbsent(registration));
    assertFalse(store.registerIfAbsent(registration));
  }

  @Test
  void shouldReturnRegistrationsInApplicationIdOrder() {
    store.registerIfAbsent(registeredApplication("foundry-studio"));
    store.registerIfAbsent(registeredApplication("agentverse"));

    List<ApplicationRegistration> registrations = store.findAll();

    assertEquals(
        List.of("agentverse", "foundry-studio"),
        registrations.stream()
            .map(registration -> registration.descriptor().applicationId().value())
            .toList());
  }

  @Test
  void shouldReplaceRegistrationWhenExpectedValueMatches() {
    ApplicationRegistration registered = registeredApplication("agentverse");
    ApplicationRegistration enabled = registered.enable();

    assertTrue(store.registerIfAbsent(registered));
    assertTrue(store.replaceIfUnchanged(registered, enabled));

    assertEquals(
        ApplicationStatus.ENABLED,
        store.findById(ApplicationId.of("agentverse")).orElseThrow().status());
  }

  @Test
  void shouldRejectReplacementWhenExpectedValueIsStale() {
    ApplicationRegistration registered = registeredApplication("agentverse");
    ApplicationRegistration enabled = registered.enable();
    ApplicationRegistration disabled = enabled.disable();

    assertTrue(store.registerIfAbsent(registered));
    assertTrue(store.replaceIfUnchanged(registered, enabled));

    assertFalse(store.replaceIfUnchanged(registered, disabled));

    assertEquals(
        ApplicationStatus.ENABLED,
        store.findById(ApplicationId.of("agentverse")).orElseThrow().status());
  }

  private static ApplicationRegistration registeredApplication(String applicationId) {
    ApplicationDescriptor descriptor =
        new ApplicationDescriptor(
            ApplicationId.of(applicationId),
            applicationId,
            ApplicationVersion.of("0.1.0"),
            ApplicationVersion.of("1.0.0"));

    return ApplicationRegistration.register(descriptor);
  }
}
