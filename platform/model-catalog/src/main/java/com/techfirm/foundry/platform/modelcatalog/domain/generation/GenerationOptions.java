package com.techfirm.foundry.platform.modelcatalog.domain.generation;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Provider-neutral controls for model generation. */
public record GenerationOptions(
    Optional<Integer> maxOutputTokens,
    Optional<Double> temperature,
    Optional<Double> topP,
    List<String> stopSequences) {

  private static final int MAX_OUTPUT_TOKENS = 1_000_000;
  private static final int MAX_STOP_SEQUENCES = 16;
  private static final int MAX_STOP_SEQUENCE_LENGTH = 128;

  public GenerationOptions {
    Objects.requireNonNull(maxOutputTokens, "Max output tokens option is required.");
    Objects.requireNonNull(temperature, "Temperature option is required.");
    Objects.requireNonNull(topP, "Top-p option is required.");
    Objects.requireNonNull(stopSequences, "Stop sequences are required.");

    maxOutputTokens.ifPresent(
        value -> {
          if (value < 1 || value > MAX_OUTPUT_TOKENS) {
            throw new IllegalArgumentException(
                "Max output tokens must be between 1 and " + MAX_OUTPUT_TOKENS + ".");
          }
        });

    temperature.ifPresent(
        value -> {
          if (!Double.isFinite(value) || value < 0.0 || value > 2.0) {
            throw new IllegalArgumentException("Temperature must be between 0.0 and 2.0.");
          }
        });

    topP.ifPresent(
        value -> {
          if (!Double.isFinite(value) || value <= 0.0 || value > 1.0) {
            throw new IllegalArgumentException("Top-p must be greater than 0.0 and at most 1.0.");
          }
        });

    stopSequences = List.copyOf(stopSequences);

    if (stopSequences.size() > MAX_STOP_SEQUENCES) {
      throw new IllegalArgumentException(
          "At most " + MAX_STOP_SEQUENCES + " stop sequences are allowed.");
    }

    for (String stopSequence : stopSequences) {
      if (stopSequence == null
          || stopSequence.isBlank()
          || stopSequence.length() > MAX_STOP_SEQUENCE_LENGTH) {
        throw new IllegalArgumentException(
            "Stop sequences must contain 1 to "
                + MAX_STOP_SEQUENCE_LENGTH
                + " non-blank characters.");
      }
    }
  }

  public static GenerationOptions defaults() {
    return new GenerationOptions(Optional.empty(), Optional.empty(), Optional.empty(), List.of());
  }
}
