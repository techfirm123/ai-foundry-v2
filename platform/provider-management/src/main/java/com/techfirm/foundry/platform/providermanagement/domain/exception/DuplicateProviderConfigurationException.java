package com.techfirm.foundry.platform.providermanagement.domain.exception;

import com.techfirm.foundry.platform.modelcatalog.domain.model.ProviderId;
import java.util.Objects;

public class DuplicateProviderConfigurationException extends RuntimeException {

  public DuplicateProviderConfigurationException(ProviderId providerId) {
    super(
        "Provider configuration already exists: "
            + Objects.requireNonNull(providerId, "Provider ID is required.").value());
  }
}
