package com.viatech.showTalk.DTO;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;


import java.time.Instant;
import java.util.List;

public record PollRequest(
        @NotBlank @Size(max = 255) String question,
        @NotNull @Size(min = 2, max = 4) List<@NotBlank @Size(max = 100) String> options,
        @Future Instant closesAt) {}

