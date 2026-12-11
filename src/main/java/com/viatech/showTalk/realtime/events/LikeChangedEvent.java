package com.viatech.showTalk.realtime.events;

public record LikeChangedEvent(Long programId, Long commentId, long likeCount) {}
