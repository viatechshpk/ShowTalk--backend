package com.viatech.showTalk.DTO;

import java.time.Instant;

public record CommentResponse(
        Long id,
        String text,
        String imageUrl,
        Instant createdAt,
        Long author,
        Long programId,
        String authorUsername,
        long likeCount,
        boolean likedByMe
) {
}
