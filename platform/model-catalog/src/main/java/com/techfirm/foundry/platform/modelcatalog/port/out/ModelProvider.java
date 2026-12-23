package com.techfirm.foundry.platform.modelcatalog.port.out;

import com.techfirm.foundry.platform.modelcatalog.domain.model.ModelDescriptor;
import com.techfirm.foundry.platform.modelcatalog.domain.model.ProviderHealth;
import com.techfirm.foundry.platform.modelcatalog.domain.model.ProviderId;
import java.util.List;

/**
 * Outbound boundary implemented by concrete model providers.
 *
 * <p>Implementations own provider-specific connectivity checks and model discovery.
 */
public interface ModelProvider {

  ProviderId providerId();

  ProviderHealth checkHealth();

  List<ModelDescriptor> listModels();
}
