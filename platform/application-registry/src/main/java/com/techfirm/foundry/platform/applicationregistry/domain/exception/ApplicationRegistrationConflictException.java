package com.techfirm.foundry.platform.applicationregistry.domain.exception;

/** Raised when a registration changes between being read and being updated. */
public final class ApplicationRegistrationConflictException extends RuntimeException {

  private static final long serialVersionUID = 1L;

  public ApplicationRegistrationConflictException(String applicationId) {
    super("Application registration was modified concurrently: " + applicationId);
  }
}
