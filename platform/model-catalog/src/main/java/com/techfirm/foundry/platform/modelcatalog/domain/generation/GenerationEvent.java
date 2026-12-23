package com.techfirm.foundry.platform.modelcatalog.domain.generation;

/** An event emitted during streaming model generation. */
public sealed interface GenerationEvent permits GenerationToken, GenerationCompleted {}
