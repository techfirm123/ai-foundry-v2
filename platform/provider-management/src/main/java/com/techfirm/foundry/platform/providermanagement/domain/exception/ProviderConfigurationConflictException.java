package com.techfirm.foundry.platform.providermanagement.domain.exception;

import com.techfirm.foundry.platform.modelcatalog.domain.model.ProviderId;
import java.util.Objects;

public class ProviderConfigurationConflictException extends RuntimeException {

  public ProviderConfigurationConflictException(ProviderId providerId) {
    super(
        "Provider configuration was modified concurrently: "
            + Objects.requireNonNull(providerId, "Provider ID is required.").value());
  }
}
