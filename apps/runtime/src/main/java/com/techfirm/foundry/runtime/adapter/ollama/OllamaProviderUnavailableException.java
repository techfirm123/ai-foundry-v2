package com.techfirm.foundry.runtime.adapter.ollama;

public class OllamaProviderUnavailableException extends RuntimeException {

  public OllamaProviderUnavailableException(String message, Throwable cause) {
    super(message, cause);
  }
}
