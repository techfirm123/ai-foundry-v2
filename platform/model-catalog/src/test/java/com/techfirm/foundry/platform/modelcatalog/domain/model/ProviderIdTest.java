package com.techfirm.foundry.platform.modelcatalog.domain.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class ProviderIdTest {

  @Test
  void createsProviderId() {
    assertEquals("ollama", ProviderId.of("ollama").value());
  }

  @Test
  void rejectsUppercaseProviderId() {
    assertThrows(IllegalArgumentException.class, () -> ProviderId.of("Ollama"));
  }

  @Test
  void rejectsProviderIdWithoutMinimumLength() {
    assertThrows(IllegalArgumentException.class, () -> ProviderId.of("a"));
  }

  @Test
  void rejectsProviderIdContainingSpaces() {
    assertThrows(IllegalArgumentException.class, () -> ProviderId.of("local provider"));
  }

  @Test
  void rejectsNullProviderId() {
    assertThrows(NullPointerException.class, () -> ProviderId.of(null));
  }
}
