package com.techfirm.foundry.platform.modelcatalog.domain.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class ModelDescriptorTest {

  private final ModelReference reference = ModelReference.of(ProviderId.of("ollama"), "qwen3:14b");

  @Test
  void createsModelDescriptor() {
    ModelDescriptor descriptor =
        new ModelDescriptor(reference, "Qwen 3 14B", Optional.of("Local model"));

    assertEquals(reference, descriptor.reference());
    assertEquals("Qwen 3 14B", descriptor.displayName());
    assertEquals(Optional.of("Local model"), descriptor.description());
  }

  @Test
  void trimsDisplayNameAndDescription() {
    ModelDescriptor descriptor =
        new ModelDescriptor(reference, " Qwen 3 14B ", Optional.of(" Local model "));

    assertEquals("Qwen 3 14B", descriptor.displayName());
    assertEquals(Optional.of("Local model"), descriptor.description());
  }

  @Test
  void removesBlankDescription() {
    ModelDescriptor descriptor = new ModelDescriptor(reference, "Qwen 3 14B", Optional.of("  "));

    assertEquals(Optional.empty(), descriptor.description());
  }

  @Test
  void rejectsBlankDisplayName() {
    assertThrows(
        IllegalArgumentException.class,
        () -> new ModelDescriptor(reference, "  ", Optional.empty()));
  }

  @Test
  void rejectsDisplayNameLongerThan120Characters() {
    String displayName = "a".repeat(121);

    assertThrows(
        IllegalArgumentException.class,
        () -> new ModelDescriptor(reference, displayName, Optional.empty()));
  }

  @Test
  void rejectsInvalidModelId() {
    assertThrows(
        IllegalArgumentException.class,
        () -> ModelReference.of(ProviderId.of("ollama"), "invalid model name"));
  }
}
