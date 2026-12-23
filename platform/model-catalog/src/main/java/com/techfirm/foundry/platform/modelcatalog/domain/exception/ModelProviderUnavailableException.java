package com.techfirm.foundry.platform.modelcatalog.domain.exception;

public class ModelProviderUnavailableException extends RuntimeException {

  public ModelProviderUnavailableException(String message) {
    super(message);
  }

  public ModelProviderUnavailableException(String message, Throwable cause) {
    super(message, cause);
  }
}
