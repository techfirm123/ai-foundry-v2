package com.techfirm.foundry.runtime.adapter.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.techfirm.foundry.platform.modelcatalog.domain.model.ProviderId;
import com.techfirm.foundry.platform.providermanagement.domain.model.CredentialReference;
import com.techfirm.foundry.platform.providermanagement.domain.model.ProviderConfiguration;
import com.techfirm.foundry.platform.providermanagement.domain.model.ProviderType;
import java.net.URI;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.transaction.support.TransactionTemplate;

class SqliteProviderConfigurationStoreTest {

  private static final Instant BASE_TIME = Instant.parse("2026-12-23T10:00:00Z");
  private static final Instant UPDATED_TIME = Instant.parse("2026-12-23T10:05:00Z");

  @TempDir Path temporaryDirectory;

  private SqliteProviderConfigurationStore store;

  @BeforeEach
  void setUp() {
    Path databaseFile = temporaryDirectory.resolve("provider-test.sqlite3");

    DriverManagerDataSource dataSource = new DriverManagerDataSource();
    dataSource.setDriverClassName("org.sqlite.JDBC");
    dataSource.setUrl("jdbc:sqlite:" + databaseFile);

    new ResourceDatabasePopulator(new ClassPathResource("db/schema.sql")).execute(dataSource);

    JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);
    TransactionTemplate transactionTemplate =
        new TransactionTemplate(new DataSourceTransactionManager(dataSource));

    store = new SqliteProviderConfigurationStore(jdbcTemplate, transactionTemplate);
  }

  @Test
  void shouldCreateAndRetrieveProviderConfiguration() {
    ProviderConfiguration configuration = newConfiguration("ollama-local", "Local Ollama");

    assertTrue(store.createIfAbsent(configuration));
    assertEquals(Optional.of(configuration), store.findById(configuration.providerId()));
  }

  @Test
  void shouldRejectDuplicateProviderId() {
    ProviderConfiguration configuration = newConfiguration("ollama-local", "Local Ollama");

    assertTrue(store.createIfAbsent(configuration));
    assertFalse(store.createIfAbsent(configuration));
  }

  @Test
  void shouldPersistOptionalEndpointAndCredentialReference() {
    CredentialReference credentialReference = CredentialReference.create();

    ProviderConfiguration configuration =
        ProviderConfiguration.create(
            ProviderId.of("openai-primary"),
            ProviderType.of("openai"),
            "OpenAI Primary",
            Optional.of(URI.create("https://api.openai.com")),
            Optional.of(credentialReference),
            true,
            BASE_TIME);

    assertTrue(store.createIfAbsent(configuration));

    assertEquals(Optional.of(configuration), store.findById(configuration.providerId()));
  }

  @Test
  void shouldPersistNullOptionalFields() {
    ProviderConfiguration configuration =
        ProviderConfiguration.create(
            ProviderId.of("ollama-local"),
            ProviderType.of("ollama"),
            "Local Ollama",
            Optional.empty(),
            Optional.empty(),
            true,
            BASE_TIME);

    assertTrue(store.createIfAbsent(configuration));

    assertEquals(Optional.of(configuration), store.findById(configuration.providerId()));
  }

  @Test
  void shouldReplaceConfigurationWhenRevisionMatches() {
    ProviderConfiguration initial = newConfiguration("ollama-local", "Local Ollama");
    assertTrue(store.createIfAbsent(initial));

    ProviderConfiguration replacement =
        initial.revise(
            "Development Ollama",
            Optional.of(URI.create("http://localhost:11435")),
            initial.credentialReference(),
            false,
            UPDATED_TIME);

    assertTrue(store.replaceIfUnchanged(replacement, 0));
    assertEquals(Optional.of(replacement), store.findById(initial.providerId()));
  }

  @Test
  void shouldRejectStaleRevision() {
    ProviderConfiguration initial = newConfiguration("ollama-local", "Local Ollama");
    assertTrue(store.createIfAbsent(initial));

    ProviderConfiguration firstUpdate =
        initial.revise(
            "First update", initial.endpoint(), initial.credentialReference(), true, UPDATED_TIME);

    ProviderConfiguration staleUpdate =
        initial.revise(
            "Stale update", initial.endpoint(), initial.credentialReference(), false, UPDATED_TIME);

    assertTrue(store.replaceIfUnchanged(firstUpdate, 0));
    assertFalse(store.replaceIfUnchanged(staleUpdate, 0));

    assertEquals(Optional.of(firstUpdate), store.findById(initial.providerId()));
  }

  @Test
  void shouldListProvidersByProviderId() {
    ProviderConfiguration second = newConfiguration("zeta-provider", "Zeta");
    ProviderConfiguration first = newConfiguration("alpha-provider", "Alpha");

    assertTrue(store.createIfAbsent(second));
    assertTrue(store.createIfAbsent(first));

    List<ProviderConfiguration> providers = store.findAll();

    assertEquals(List.of(first, second), providers);
  }

  @Test
  void shouldReturnEmptyForUnknownProvider() {
    assertTrue(store.findById(ProviderId.of("ollama-local")).isEmpty());
  }

  private static ProviderConfiguration newConfiguration(String providerId, String displayName) {
    return ProviderConfiguration.create(
        ProviderId.of(providerId),
        ProviderType.of("ollama"),
        displayName,
        Optional.of(URI.create("http://localhost:11434")),
        Optional.empty(),
        true,
        BASE_TIME);
  }
}
