package com.viatech.showTalk.DTO;

import java.time.Instant;
import java.util.List;

public record PollResponse(Long id, Long programId, String question,
                           Instant closesAt, Instant closedAt, boolean closed,
                           List<PollOptionResponse> options) {}