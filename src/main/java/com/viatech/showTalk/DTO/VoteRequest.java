package com.viatech.showTalk.DTO;

import jakarta.validation.constraints.NotNull;

public record VoteRequest(@NotNull Long optionId) {}