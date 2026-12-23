package com.techfirm.foundry.platform.contracts.capability;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class CapabilityIdTest {

  @Test
  void shouldCreateModelInvocationCapability() {
    CapabilityId capabilityId = CapabilityId.of("model.invoke");

    assertEquals("model.invoke", capabilityId.value());
  }

  @Test
  void shouldCreateNestedCapabilityIdentifier() {
    CapabilityId capabilityId = CapabilityId.of("memory.semantic.read");

    assertEquals("memory.semantic.read", capabilityId.value());
  }

  @Test
  void shouldAllowHyphenatedNamespaceSegments() {
    CapabilityId capabilityId = CapabilityId.of("agent-definition.publish");

    assertEquals("agent-definition.publish", capabilityId.value());
  }

  @Test
  void shouldRejectNullIdentifier() {
    assertThrows(IllegalArgumentException.class, () -> CapabilityId.of(null));
  }

  @Test
  void shouldRejectBlankIdentifier() {
    assertThrows(IllegalArgumentException.class, () -> CapabilityId.of(""));
  }

  @Test
  void shouldRejectIdentifierWithoutNamespace() {
    assertThrows(IllegalArgumentException.class, () -> CapabilityId.of("invoke"));
  }

  @Test
  void shouldRejectUppercaseCharacters() {
    assertThrows(IllegalArgumentException.class, () -> CapabilityId.of("Model.invoke"));
  }

  @Test
  void shouldRejectWhitespace() {
    assertThrows(IllegalArgumentException.class, () -> CapabilityId.of("model. invoke"));
  }

  @Test
  void shouldRejectEmptyNamespaceSegment() {
    assertThrows(IllegalArgumentException.class, () -> CapabilityId.of("model..invoke"));
  }

  @Test
  void shouldRejectLeadingHyphenInNamespaceSegment() {
    assertThrows(IllegalArgumentException.class, () -> CapabilityId.of("model.-invoke"));
  }

  @Test
  void shouldRejectTrailingHyphenInNamespaceSegment() {
    assertThrows(IllegalArgumentException.class, () -> CapabilityId.of("model.invoke-"));
  }

  @Test
  void shouldRejectIdentifierLongerThanMaximumLength() {
    String identifier = "a".repeat(64) + "." + "b".repeat(64);

    assertThrows(IllegalArgumentException.class, () -> CapabilityId.of(identifier));
  }
}
