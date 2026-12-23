package com.techfirm.foundry.platform.chatorchestration.port.in;

/** An event emitted while a chat turn is being generated. */
public sealed interface ChatStreamEvent permits ChatToken, ChatCompleted {}
