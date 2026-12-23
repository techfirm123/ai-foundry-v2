package com.techfirm.foundry.platform.modelcatalog.domain.exception;

/** Indicates that a model generation request could not be completed. */
public class ModelGenerationException extends RuntimeException {

  public ModelGenerationException(String message) {
    super(message);
  }

  public ModelGenerationException(String message, Throwable cause) {
    super(message, cause);
  }
}
