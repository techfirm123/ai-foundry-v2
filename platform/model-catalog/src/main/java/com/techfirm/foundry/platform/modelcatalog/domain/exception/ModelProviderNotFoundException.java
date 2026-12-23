package com.techfirm.foundry.platform.modelcatalog.domain.exception;

import com.techfirm.foundry.platform.modelcatalog.domain.model.ProviderId;
import java.util.Objects;

public class ModelProviderNotFoundException extends RuntimeException {

  public ModelProviderNotFoundException(ProviderId providerId) {
    super("Model provider not found: " + Objects.requireNonNull(providerId).value());
  }
}
