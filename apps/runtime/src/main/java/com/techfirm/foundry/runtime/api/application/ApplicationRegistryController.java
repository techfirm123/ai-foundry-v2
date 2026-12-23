package com.techfirm.foundry.runtime.api.application;

import com.techfirm.foundry.platform.applicationregistry.port.in.ApplicationRegistry;
import com.techfirm.foundry.platform.contracts.application.ApplicationDescriptor;
import com.techfirm.foundry.platform.contracts.application.ApplicationRegistration;
import com.techfirm.foundry.platform.contracts.identity.ApplicationId;
import com.techfirm.foundry.platform.contracts.version.ApplicationVersion;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/applications")
public class ApplicationRegistryController {

  private final ApplicationRegistry registry;

  public ApplicationRegistryController(ApplicationRegistry registry) {
    this.registry = registry;
  }

  @PostMapping
  public ResponseEntity<ApplicationResponse> register(
      @RequestBody RegisterApplicationRequest request) {

    ApplicationDescriptor descriptor =
        new ApplicationDescriptor(
            ApplicationId.of(request.applicationId()),
            request.displayName(),
            ApplicationVersion.of(request.applicationVersion()),
            ApplicationVersion.of(request.requiredPlatformContractVersion()));

    ApplicationRegistration registration = registry.register(descriptor);

    URI location =
        URI.create("/api/v1/applications/" + registration.descriptor().applicationId().value());

    return ResponseEntity.created(location).body(toResponse(registration));
  }

  @GetMapping
  public List<ApplicationResponse> list() {
    return registry.list().stream().map(ApplicationRegistryController::toResponse).toList();
  }

  @GetMapping("/{applicationId}")
  public ApplicationResponse find(@PathVariable String applicationId) {
    ApplicationRegistration registration =
        registry
            .find(ApplicationId.of(applicationId))
            .orElseThrow(
                () ->
                    new com.techfirm.foundry.platform.applicationregistry.domain.exception
                        .ApplicationRegistrationNotFoundException(applicationId));

    return toResponse(registration);
  }

  @PostMapping("/{applicationId}/enable")
  public ApplicationResponse enable(@PathVariable String applicationId) {
    return toResponse(registry.enable(ApplicationId.of(applicationId)));
  }

  @PostMapping("/{applicationId}/disable")
  public ApplicationResponse disable(@PathVariable String applicationId) {
    return toResponse(registry.disable(ApplicationId.of(applicationId)));
  }

  @PostMapping("/{applicationId}/revoke")
  public ApplicationResponse revoke(@PathVariable String applicationId) {
    return toResponse(registry.revoke(ApplicationId.of(applicationId)));
  }

  private static ApplicationResponse toResponse(ApplicationRegistration registration) {
    ApplicationDescriptor descriptor = registration.descriptor();

    return new ApplicationResponse(
        descriptor.applicationId().value(),
        descriptor.displayName(),
        descriptor.applicationVersion().value(),
        descriptor.requiredPlatformContractVersion().value(),
        registration.status().name());
  }

  public record RegisterApplicationRequest(
      String applicationId,
      String displayName,
      String applicationVersion,
      String requiredPlatformContractVersion) {}

  public record ApplicationResponse(
      String applicationId,
      String displayName,
      String applicationVersion,
      String requiredPlatformContractVersion,
      String status) {}
}
