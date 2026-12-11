package com.viatech.showTalk.realtime.events;

import com.viatech.showTalk.DTO.CommentResponse;

public record CommentCreatedEvent(Long programId, CommentResponse comment) {}
