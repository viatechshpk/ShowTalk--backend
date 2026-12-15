package com.viatech.showTalk.realtime.events;

import com.viatech.showTalk.DTO.PollResponse;

public record PollVotedEvent(Long pollId, PollResponse poll) {}

