package com.viatech.showTalk.DTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CommentRequest(
        @NotBlank @Size(min = 1, max = 300) String text,
        String imageUrl) {}
