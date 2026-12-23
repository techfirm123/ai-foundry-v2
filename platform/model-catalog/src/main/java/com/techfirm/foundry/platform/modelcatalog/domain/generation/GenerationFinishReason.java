package com.techfirm.foundry.platform.modelcatalog.domain.generation;

/** Provider-neutral reason why model generation stopped. */
public enum GenerationFinishReason {
  STOP,
  LENGTH,
  CONTENT_FILTER,
  OTHER
}
