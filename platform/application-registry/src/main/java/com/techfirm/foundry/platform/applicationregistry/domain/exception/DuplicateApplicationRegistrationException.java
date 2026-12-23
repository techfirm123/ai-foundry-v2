package com.techfirm.foundry.platform.applicationregistry.domain.exception;

/** Raised when an application ID is already registered. */
public final class DuplicateApplicationRegistrationException extends RuntimeException {

  private static final long serialVersionUID = 1L;

  public DuplicateApplicationRegistrationException(String applicationId) {
    super("Application is already registered: " + applicationId);
  }
}
