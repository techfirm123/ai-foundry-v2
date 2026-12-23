package com.techfirm.foundry.platform.providermanagement.port.out;

import com.techfirm.foundry.platform.modelcatalog.domain.model.ProviderId;
import com.techfirm.foundry.platform.providermanagement.domain.model.ProviderConfiguration;
import java.util.List;
import java.util.Optional;

/**
 * Persistence boundary for provider configurations.
 *
 * <p>Implementations must provide atomic create-if-absent and optimistic replacement semantics.
 */
public interface ProviderConfigurationStore {

  Optional<ProviderConfiguration> findById(ProviderId providerId);

  List<ProviderConfiguration> findAll();

  boolean createIfAbsent(ProviderConfiguration configuration);

  boolean replaceIfUnchanged(ProviderConfiguration replacement, long expectedRevision);
}
