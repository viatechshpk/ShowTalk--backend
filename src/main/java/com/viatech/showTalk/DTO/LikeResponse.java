package com.viatech.showTalk.DTO;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

public record LikeResponse(
       Long id,
       Long authorId,
       Long commentId,
       Instant createdAt
) {
}
