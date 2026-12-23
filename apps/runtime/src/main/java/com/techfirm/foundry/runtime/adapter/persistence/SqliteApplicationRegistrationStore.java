package com.techfirm.foundry.runtime.adapter.persistence;

import com.techfirm.foundry.platform.applicationregistry.port.out.ApplicationRegistrationStore;
import com.techfirm.foundry.platform.contracts.application.ApplicationDescriptor;
import com.techfirm.foundry.platform.contracts.application.ApplicationRegistration;
import com.techfirm.foundry.platform.contracts.application.ApplicationStatus;
import com.techfirm.foundry.platform.contracts.identity.ApplicationId;
import com.techfirm.foundry.platform.contracts.version.ApplicationVersion;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

public class SqliteApplicationRegistrationStore implements ApplicationRegistrationStore {

  private static final String SELECT_COLUMNS =
      """
    application_id,
    display_name,
    application_version,
    required_platform_contract_version,
    status
    """;

  private static final RowMapper<ApplicationRegistration> ROW_MAPPER =
      SqliteApplicationRegistrationStore::mapRegistration;

  private final JdbcTemplate jdbcTemplate;

  public SqliteApplicationRegistrationStore(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = Objects.requireNonNull(jdbcTemplate, "JdbcTemplate is required.");
  }

  @Override
  public Optional<ApplicationRegistration> findById(ApplicationId applicationId) {
    Objects.requireNonNull(applicationId, "Application ID is required.");

    List<ApplicationRegistration> registrations =
        jdbcTemplate.query(
            "SELECT " + SELECT_COLUMNS + " FROM application_registration WHERE application_id = ?",
            ROW_MAPPER,
            applicationId.value());

    return registrations.stream().findFirst();
  }

  @Override
  public List<ApplicationRegistration> findAll() {
    return jdbcTemplate.query(
        "SELECT " + SELECT_COLUMNS + " FROM application_registration ORDER BY application_id ASC",
        ROW_MAPPER);
  }

  @Override
  public boolean registerIfAbsent(ApplicationRegistration registration) {
    Objects.requireNonNull(registration, "Registration is required.");

    ApplicationDescriptor descriptor = registration.descriptor();

    int updated =
        jdbcTemplate.update(
            """
        INSERT INTO application_registration (
            application_id,
            display_name,
            application_version,
            required_platform_contract_version,
            status
        )
        VALUES (?, ?, ?, ?, ?)
        ON CONFLICT(application_id) DO NOTHING
        """,
            descriptor.applicationId().value(),
            descriptor.displayName(),
            descriptor.applicationVersion().value(),
            descriptor.requiredPlatformContractVersion().value(),
            registration.status().name());

    return updated == 1;
  }

  @Override
  public boolean replaceIfUnchanged(
      ApplicationRegistration expected, ApplicationRegistration updated) {

    Objects.requireNonNull(expected, "Expected registration is required.");
    Objects.requireNonNull(updated, "Updated registration is required.");

    ApplicationDescriptor oldDescriptor = expected.descriptor();
    ApplicationDescriptor newDescriptor = updated.descriptor();

    if (!oldDescriptor.applicationId().equals(newDescriptor.applicationId())) {
      throw new IllegalArgumentException(
          "An application registration update cannot change its application ID.");
    }

    int affectedRows =
        jdbcTemplate.update(
            """
        UPDATE application_registration
        SET status = ?
        WHERE application_id = ?
          AND display_name = ?
          AND application_version = ?
          AND required_platform_contract_version = ?
          AND status = ?
        """,
            updated.status().name(),
            oldDescriptor.applicationId().value(),
            oldDescriptor.displayName(),
            oldDescriptor.applicationVersion().value(),
            oldDescriptor.requiredPlatformContractVersion().value(),
            expected.status().name());

    return affectedRows == 1;
  }

  private static ApplicationRegistration mapRegistration(ResultSet resultSet, int rowNumber)
      throws SQLException {

    ApplicationDescriptor descriptor =
        new ApplicationDescriptor(
            ApplicationId.of(resultSet.getString("application_id")),
            resultSet.getString("display_name"),
            ApplicationVersion.of(resultSet.getString("application_version")),
            ApplicationVersion.of(resultSet.getString("required_platform_contract_version")));

    ApplicationStatus status = ApplicationStatus.valueOf(resultSet.getString("status"));

    return new ApplicationRegistration(descriptor, status);
  }
}
