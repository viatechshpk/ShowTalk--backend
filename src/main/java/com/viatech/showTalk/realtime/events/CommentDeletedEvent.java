package com.viatech.showTalk.realtime.events;

public record CommentDeletedEvent(Long programId, Long commentId) {}