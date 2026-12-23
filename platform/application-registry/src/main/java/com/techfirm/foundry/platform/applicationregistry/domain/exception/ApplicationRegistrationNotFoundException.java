package com.techfirm.foundry.platform.applicationregistry.domain.exception;

/** Raised when an application registration cannot be found. */
public final class ApplicationRegistrationNotFoundException extends RuntimeException {

  private static final long serialVersionUID = 1L;

  public ApplicationRegistrationNotFoundException(String applicationId) {
    super("Application registration was not found: " + applicationId);
  }
}
