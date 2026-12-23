package com.techfirm.foundry.platform.providermanagement.port.in;

import com.techfirm.foundry.platform.modelcatalog.domain.model.ProviderId;
import com.techfirm.foundry.platform.providermanagement.domain.model.ProviderConfiguration;
import java.util.List;

/** Application-facing use cases for managing configured model providers. */
public interface ProviderManagement {

  ProviderConfiguration register(ProviderConfiguration configuration);

  ProviderConfiguration get(ProviderId providerId);

  List<ProviderConfiguration> list();

  ProviderConfiguration update(
      ProviderId providerId, long expectedRevision, ProviderConfiguration replacement);

  ProviderConfiguration setEnabled(ProviderId providerId, long expectedRevision, boolean enabled);
}
