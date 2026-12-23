package com.techfirm.foundry.platform.modelcatalog.port.out;

import com.techfirm.foundry.platform.modelcatalog.domain.generation.GenerationEvent;
import com.techfirm.foundry.platform.modelcatalog.domain.generation.GenerationRequest;
import com.techfirm.foundry.platform.modelcatalog.domain.generation.GenerationResult;
import java.util.concurrent.Flow;

/**
 * Outbound boundary for model text generation.
 *
 * <p>Implementations translate provider-neutral requests into provider-specific generation calls.
 *
 * <p>Streaming implementations must honour reactive-streams demand and cancellation. Errors are
 * delivered through the publisher's onError signal.
 */
public interface ModelGenerator {

  GenerationResult generate(GenerationRequest request);

  Flow.Publisher<GenerationEvent> stream(GenerationRequest request);
}
