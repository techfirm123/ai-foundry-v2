package com.techfirm.foundry.platform.contracts.identity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class UserIdTest {

  private static final UUID UUID_VALUE = UUID.fromString("7a2c5e91-13e4-4d8b-b6f0-2c9a5e7d1f30");

  @Test
  void shouldCreateUserIdFromUuid() {
    UserId userId = UserId.of(UUID_VALUE);

    assertEquals(UUID_VALUE, userId.value());
  }

  @Test
  void shouldParseCanonicalUuid() {
    UserId userId = UserId.parse(UUID_VALUE.toString());

    assertEquals(UUID_VALUE, userId.value());
  }

  @Test
  void shouldRejectNullUuid() {
    assertThrows(IllegalArgumentException.class, () -> UserId.of(null));
  }

  @Test
  void shouldRejectNullString() {
    assertThrows(IllegalArgumentException.class, () -> UserId.parse(null));
  }

  @Test
  void shouldRejectInvalidUuid() {
    assertThrows(IllegalArgumentException.class, () -> UserId.parse("invalid"));
  }

  @Test
  void shouldRejectNonCanonicalUuid() {
    assertThrows(IllegalArgumentException.class, () -> UserId.parse("7a2c5e91-13e4-4d8b-b6f0-c"));
  }

  @Test
  void shouldRejectUppercaseUuidString() {
    assertThrows(
        IllegalArgumentException.class, () -> UserId.parse(UUID_VALUE.toString().toUpperCase()));
  }
}
