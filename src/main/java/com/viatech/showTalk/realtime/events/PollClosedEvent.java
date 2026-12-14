package com.viatech.showTalk.realtime.events;

import java.time.Instant;

public record PollClosedEvent(Long programId, Long pollId, Instant closedAt) {}
