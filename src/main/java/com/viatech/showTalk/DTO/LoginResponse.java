package com.viatech.showTalk.DTO;

import io.swagger.v3.oas.annotations.media.Schema;

public record LoginResponse(
        String accessToken,
        RegisterResponse user
) {}
