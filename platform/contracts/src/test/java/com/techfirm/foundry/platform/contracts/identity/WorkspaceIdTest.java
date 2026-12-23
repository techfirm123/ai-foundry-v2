package com.techfirm.foundry.platform.contracts.identity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class WorkspaceIdTest {

  private static final UUID UUID_VALUE = UUID.fromString("d4b2a13e-54ef-4e7d-a9d8-0c8c9bcb9e11");

  @Test
  void shouldCreateWorkspaceIdFromUuid() {
    WorkspaceId workspaceId = WorkspaceId.of(UUID_VALUE);

    assertEquals(UUID_VALUE, workspaceId.value());
  }

  @Test
  void shouldParseCanonicalUuid() {
    WorkspaceId workspaceId = WorkspaceId.parse(UUID_VALUE.toString());

    assertEquals(UUID_VALUE, workspaceId.value());
  }

  @Test
  void shouldRejectNullUuid() {
    assertThrows(IllegalArgumentException.class, () -> WorkspaceId.of(null));
  }

  @Test
  void shouldRejectNullString() {
    assertThrows(IllegalArgumentException.class, () -> WorkspaceId.parse(null));
  }

  @Test
  void shouldRejectInvalidUuid() {
    assertThrows(IllegalArgumentException.class, () -> WorkspaceId.parse("not-a-uuid"));
  }

  @Test
  void shouldRejectNonCanonicalUuid() {
    assertThrows(
        IllegalArgumentException.class, () -> WorkspaceId.parse("d4b2a13e-54ef-4e7d-a9d8-c"));
  }

  @Test
  void shouldRejectUppercaseUuidString() {
    assertThrows(
        IllegalArgumentException.class,
        () -> WorkspaceId.parse(UUID_VALUE.toString().toUpperCase()));
  }
}
