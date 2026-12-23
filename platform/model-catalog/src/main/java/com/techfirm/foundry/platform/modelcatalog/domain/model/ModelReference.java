package com.techfirm.foundry.platform.modelcatalog.domain.model;

import java.util.Objects;
import java.util.regex.Pattern;

public record ModelReference(ProviderId providerId, String modelId) {

  private static final Pattern MODEL_ID_FORMAT =
      Pattern.compile("[A-Za-z0-9][A-Za-z0-9._:/-]{0,127}");

  public ModelReference {
    Objects.requireNonNull(providerId, "Provider ID is required.");
    Objects.requireNonNull(modelId, "Model ID is required.");

    if (!MODEL_ID_FORMAT.matcher(modelId).matches()) {
      throw new IllegalArgumentException("Model ID has an invalid format.");
    }
  }

  public static ModelReference of(ProviderId providerId, String modelId) {
    return new ModelReference(providerId, modelId);
  }
}
