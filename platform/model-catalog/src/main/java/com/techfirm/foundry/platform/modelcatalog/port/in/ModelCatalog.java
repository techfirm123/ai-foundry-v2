package com.techfirm.foundry.platform.modelcatalog.port.in;

import com.techfirm.foundry.platform.modelcatalog.domain.model.ModelDescriptor;
import com.techfirm.foundry.platform.modelcatalog.domain.model.ProviderHealth;
import com.techfirm.foundry.platform.modelcatalog.domain.model.ProviderId;
import java.util.List;

/** Application-facing use cases for model provider discovery. */
public interface ModelCatalog {

  List<ProviderId> listProviders();

  ProviderHealth checkProvider(ProviderId providerId);

  List<ModelDescriptor> listModels(ProviderId providerId);
}
