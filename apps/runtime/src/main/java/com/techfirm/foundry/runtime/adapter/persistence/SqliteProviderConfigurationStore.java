package com.techfirm.foundry.runtime.adapter.persistence;

import com.techfirm.foundry.platform.modelcatalog.domain.model.ProviderId;
import com.techfirm.foundry.platform.providermanagement.domain.model.CredentialReference;
import com.techfirm.foundry.platform.providermanagement.domain.model.ProviderConfiguration;
import com.techfirm.foundry.platform.providermanagement.domain.model.ProviderType;
import com.techfirm.foundry.platform.providermanagement.port.out.ProviderConfigurationStore;
import java.net.URI;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.transaction.support.TransactionTemplate;

public class SqliteProviderConfigurationStore implements ProviderConfigurationStore {

  private static final String SELECT_COLUMNS =
      """
    provider_id,
    provider_type,
    display_name,
    endpoint,
    credential_reference,
    enabled,
    created_at,
    updated_at,
    revision
    """;

  private static final RowMapper<ProviderConfiguration> ROW_MAPPER =
      SqliteProviderConfigurationStore::mapConfiguration;

  private final JdbcTemplate jdbcTemplate;
  private final TransactionTemplate transactionTemplate;

  public SqliteProviderConfigurationStore(
      JdbcTemplate jdbcTemplate, TransactionTemplate transactionTemplate) {
    this.jdbcTemplate = Objects.requireNonNull(jdbcTemplate, "JdbcTemplate is required.");
    this.transactionTemplate =
        Objects.requireNonNull(transactionTemplate, "TransactionTemplate is required.");
  }

  @Override
  public Optional<ProviderConfiguration> findById(ProviderId providerId) {
    Objects.requireNonNull(providerId, "Provider ID is required.");

    List<ProviderConfiguration> configurations =
        jdbcTemplate.query(
            "SELECT " + SELECT_COLUMNS + " FROM provider_configuration WHERE provider_id = ?",
            ROW_MAPPER,
            providerId.value());

    return configurations.stream().findFirst();
  }

  @Override
  public List<ProviderConfiguration> findAll() {
    return jdbcTemplate.query(
        "SELECT " + SELECT_COLUMNS + " FROM provider_configuration ORDER BY provider_id ASC",
        ROW_MAPPER);
  }

  @Override
  public boolean createIfAbsent(ProviderConfiguration configuration) {
    Objects.requireNonNull(configuration, "Provider configuration is required.");

    if (configuration.revision() != 0
        || !configuration.createdAt().equals(configuration.updatedAt())) {
      throw new IllegalArgumentException(
          "A new provider configuration must have revision zero and matching timestamps.");
    }

    int inserted =
        jdbcTemplate.update(
            """
        INSERT INTO provider_configuration (
            provider_id,
            provider_type,
            display_name,
            endpoint,
            credential_reference,
            enabled,
            created_at,
            updated_at,
            revision
        )
        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
        ON CONFLICT(provider_id) DO NOTHING
        """,
            configuration.providerId().value(),
            configuration.providerType().value(),
            configuration.displayName(),
            configuration.endpoint().map(URI::toString).orElse(null),
            configuration.credentialReference().map(Object::toString).orElse(null),
            configuration.enabled() ? 1 : 0,
            configuration.createdAt().toString(),
            configuration.updatedAt().toString(),
            configuration.revision());

    return inserted == 1;
  }

  @Override
  public boolean replaceIfUnchanged(ProviderConfiguration replacement, long expectedRevision) {

    Objects.requireNonNull(replacement, "Replacement configuration is required.");

    if (expectedRevision < 0) {
      throw new IllegalArgumentException("Expected revision cannot be negative.");
    }

    if (replacement.revision() != expectedRevision + 1) {
      throw new IllegalArgumentException(
          "Replacement revision must be exactly one greater than the expected revision.");
    }

    Boolean replaced =
        transactionTemplate.execute(
            transactionStatus -> {
              int affectedRows =
                  jdbcTemplate.update(
                      """
              UPDATE provider_configuration
              SET display_name = ?,
                  endpoint = ?,
                  credential_reference = ?,
                  enabled = ?,
                  updated_at = ?,
                  revision = ?
              WHERE provider_id = ?
                AND provider_type = ?
                AND revision = ?
                AND created_at = ?
              """,
                      replacement.displayName(),
                      replacement.endpoint().map(URI::toString).orElse(null),
                      replacement.credentialReference().map(Object::toString).orElse(null),
                      replacement.enabled() ? 1 : 0,
                      replacement.updatedAt().toString(),
                      replacement.revision(),
                      replacement.providerId().value(),
                      replacement.providerType().value(),
                      expectedRevision,
                      replacement.createdAt().toString());

              return affectedRows == 1;
            });

    return Boolean.TRUE.equals(replaced);
  }

  private static ProviderConfiguration mapConfiguration(ResultSet resultSet, int rowNumber)
      throws SQLException {

    String endpoint = resultSet.getString("endpoint");
    String credentialReference = resultSet.getString("credential_reference");

    return new ProviderConfiguration(
        ProviderId.of(resultSet.getString("provider_id")),
        ProviderType.of(resultSet.getString("provider_type")),
        resultSet.getString("display_name"),
        Optional.ofNullable(endpoint).map(URI::create),
        Optional.ofNullable(credentialReference).map(CredentialReference::parse),
        resultSet.getInt("enabled") == 1,
        Instant.parse(resultSet.getString("created_at")),
        Instant.parse(resultSet.getString("updated_at")),
        resultSet.getLong("revision"));
  }
}
