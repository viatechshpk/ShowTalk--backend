package com.viatech.showTalk.DTO;

import java.time.Instant;

public record LikeResponse(
       Long id,
       Long authorId,
       Long commentId,
       Instant createdAt
) {
}
