package com.techfirm.foundry.runtime.api.provider;

import com.techfirm.foundry.platform.modelcatalog.domain.model.ProviderId;
import com.techfirm.foundry.platform.providermanagement.domain.model.CredentialReference;
import com.techfirm.foundry.platform.providermanagement.domain.model.ProviderConfiguration;
import com.techfirm.foundry.platform.providermanagement.domain.model.ProviderType;
import com.techfirm.foundry.platform.providermanagement.port.in.ProviderManagement;
import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/providers")
public class ProviderController {

  private final ProviderManagement providerManagement;

  public ProviderController(ProviderManagement providerManagement) {
    this.providerManagement = providerManagement;
  }

  @PostMapping
  public ResponseEntity<ProviderResponse> register(@RequestBody RegisterProviderRequest request) {
    ProviderConfiguration configuration =
        ProviderConfiguration.create(
            ProviderId.of(request.providerId()),
            ProviderType.of(request.providerType()),
            request.displayName(),
            optionalUri(request.endpoint()),
            optionalCredentialReference(request.credentialReference()),
            request.enabled(),
            Instant.now());

    ProviderConfiguration registered = providerManagement.register(configuration);

    return ResponseEntity.created(
            URI.create("/api/v1/providers/" + registered.providerId().value()))
        .body(toResponse(registered));
  }

  @GetMapping
  public List<ProviderResponse> list() {
    return providerManagement.list().stream().map(ProviderController::toResponse).toList();
  }

  @GetMapping("/{providerId}")
  public ProviderResponse get(@PathVariable String providerId) {
    return toResponse(providerManagement.get(ProviderId.of(providerId)));
  }

  @PutMapping("/{providerId}")
  public ProviderResponse update(
      @PathVariable String providerId, @RequestBody UpdateProviderRequest request) {

    ProviderId id = ProviderId.of(providerId);
    ProviderConfiguration current = providerManagement.get(id);

    ProviderConfiguration replacement =
        current.revise(
            request.displayName(),
            optionalUri(request.endpoint()),
            optionalCredentialReference(request.credentialReference()),
            request.enabled(),
            Instant.now());

    return toResponse(providerManagement.update(id, request.expectedRevision(), replacement));
  }

  @PatchMapping("/{providerId}/enabled")
  public ProviderResponse setEnabled(
      @PathVariable String providerId, @RequestBody SetProviderEnabledRequest request) {

    return toResponse(
        providerManagement.setEnabled(
            ProviderId.of(providerId), request.expectedRevision(), request.enabled()));
  }

  private static Optional<URI> optionalUri(String value) {
    return Optional.ofNullable(value).filter(candidate -> !candidate.isBlank()).map(URI::create);
  }

  private static Optional<CredentialReference> optionalCredentialReference(String value) {
    return Optional.ofNullable(value)
        .filter(candidate -> !candidate.isBlank())
        .map(CredentialReference::parse);
  }

  private static ProviderResponse toResponse(ProviderConfiguration configuration) {
    return new ProviderResponse(
        configuration.providerId().value(),
        configuration.providerType().value(),
        configuration.displayName(),
        configuration.endpoint().map(URI::toString).orElse(null),
        configuration.credentialReference().map(Object::toString).orElse(null),
        configuration.enabled(),
        configuration.createdAt(),
        configuration.updatedAt(),
        configuration.revision());
  }

  public record RegisterProviderRequest(
      String providerId,
      String providerType,
      String displayName,
      String endpoint,
      String credentialReference,
      boolean enabled) {}

  public record UpdateProviderRequest(
      long expectedRevision,
      String displayName,
      String endpoint,
      String credentialReference,
      boolean enabled) {}

  public record SetProviderEnabledRequest(long expectedRevision, boolean enabled) {}

  public record ProviderResponse(
      String providerId,
      String providerType,
      String displayName,
      String endpoint,
      String credentialReference,
      boolean enabled,
      Instant createdAt,
      Instant updatedAt,
      long revision) {}
}
