package com.techfirm.foundry.platform.chatorchestration.port.in;

import java.util.concurrent.Flow;

/** Application-facing use case for streaming a chat turn. */
public interface ChatStreaming {

  Flow.Publisher<ChatStreamEvent> stream(ChatTurnRequest request);
}
