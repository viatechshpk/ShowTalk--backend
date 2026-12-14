package com.viatech.showTalk.realtime.events;

import com.viatech.showTalk.DTO.PollResponse;

public record PollCreatedEvent(Long programId, PollResponse poll) {}
