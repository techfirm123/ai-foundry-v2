package com.techfirm.foundry.platform.modelcatalog.domain.generation;

/** Token usage reported by a model provider. */
public record GenerationUsage(int inputTokens, int outputTokens, int totalTokens) {

  public GenerationUsage {
    if (inputTokens < 0 || outputTokens < 0 || totalTokens < 0) {
      throw new IllegalArgumentException("Token usage values cannot be negative.");
    }

    if ((long) totalTokens < (long) inputTokens + outputTokens) {
      throw new IllegalArgumentException(
          "Total tokens cannot be less than input and output tokens combined.");
    }
  }
}
