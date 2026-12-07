package com.viatech.showTalk.DTO;

import io.swagger.v3.oas.annotations.media.Schema;

import com.viatech.showTalk.entites.Category;
import com.viatech.showTalk.entites.Status;

import java.time.Instant;
public record ProgramResponse(
      Long id,
      String title,
      Category category,
      String description,
      Instant startTime,
      Instant endTime,
      Status status,
      String imageUrl,
      Long moderatorId,
      String moderatorUsername
) {}