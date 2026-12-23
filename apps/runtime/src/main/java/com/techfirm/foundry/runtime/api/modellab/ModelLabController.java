package com.techfirm.foundry.runtime.api.modellab;

import com.techfirm.foundry.platform.modelcatalog.domain.model.ModelDescriptor;
import com.techfirm.foundry.platform.modelcatalog.domain.model.ProviderHealth;
import com.techfirm.foundry.platform.modelcatalog.domain.model.ProviderId;
import com.techfirm.foundry.platform.modelcatalog.port.in.ModelCatalog;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/model-lab")
public class ModelLabController {

  private final ModelCatalog modelCatalog;

  public ModelLabController(ModelCatalog modelCatalog) {
    this.modelCatalog = modelCatalog;
  }

  @GetMapping("/providers")
  public List<ProviderResponse> listProviders() {
    return modelCatalog.listProviders().stream()
        .map(providerId -> new ProviderResponse(providerId.value()))
        .toList();
  }

  @GetMapping("/providers/{providerId}/health")
  public ProviderHealthResponse checkProvider(@PathVariable String providerId) {
    ProviderHealth health = modelCatalog.checkProvider(ProviderId.of(providerId));

    return new ProviderHealthResponse(
        health.providerId().value(), health.status().name(), health.detail().orElse(null));
  }

  @GetMapping("/providers/{providerId}/models")
  public List<ModelResponse> listModels(@PathVariable String providerId) {
    return modelCatalog.listModels(ProviderId.of(providerId)).stream()
        .map(ModelLabController::toResponse)
        .toList();
  }

  private static ModelResponse toResponse(ModelDescriptor model) {
    return new ModelResponse(
        model.reference().providerId().value(),
        model.reference().modelId(),
        model.displayName(),
        model.description().orElse(null));
  }

  public record ProviderResponse(String providerId) {}

  public record ProviderHealthResponse(String providerId, String status, String detail) {}

  public record ModelResponse(
      String providerId, String modelId, String displayName, String description) {}
}
