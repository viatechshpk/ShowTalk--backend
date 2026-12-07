package com.viatech.showTalk.DTO;

import io.swagger.v3.oas.annotations.media.Schema;

public record RegisterResponse(
      Long id,
      String username,
      String email,
      String role
) {}