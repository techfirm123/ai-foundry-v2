package com.techfirm.foundry.platform.chatorchestration.port.in;

/** Application-facing use case for completing a chat turn. */
public interface ChatOrchestration {

  ChatTurnResult send(ChatTurnRequest request);
}
