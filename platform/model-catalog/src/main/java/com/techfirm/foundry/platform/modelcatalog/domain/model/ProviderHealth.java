package com.techfirm.foundry.platform.modelcatalog.domain.model;

import java.util.Objects;
import java.util.Optional;

public record ProviderHealth(
    ProviderId providerId, ProviderStatus status, Optional<String> detail) {

  public ProviderHealth {
    Objects.requireNonNull(providerId, "Provider ID is required.");
    Objects.requireNonNull(status, "Provider status is required.");
    Objects.requireNonNull(detail, "Provider health detail is required.");

    detail = detail.map(String::trim).filter(value -> !value.isEmpty());
  }

  public static ProviderHealth available(ProviderId providerId) {
    return new ProviderHealth(providerId, ProviderStatus.AVAILABLE, Optional.empty());
  }

  public static ProviderHealth unavailable(ProviderId providerId, String detail) {
    return new ProviderHealth(providerId, ProviderStatus.UNAVAILABLE, Optional.ofNullable(detail));
  }
}
