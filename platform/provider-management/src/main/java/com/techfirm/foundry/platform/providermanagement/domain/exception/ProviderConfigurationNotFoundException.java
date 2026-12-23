package com.techfirm.foundry.platform.providermanagement.domain.exception;

import com.techfirm.foundry.platform.modelcatalog.domain.model.ProviderId;
import java.util.Objects;

public class ProviderConfigurationNotFoundException extends RuntimeException {

  public ProviderConfigurationNotFoundException(ProviderId providerId) {
    super(
        "Provider configuration not found: "
            + Objects.requireNonNull(providerId, "Provider ID is required.").value());
  }
}
