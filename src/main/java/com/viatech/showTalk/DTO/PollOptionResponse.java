package com.viatech.showTalk.DTO;

public record PollOptionResponse(Long id, String text, int position, long voteCount,
                                 int percentage, boolean votedByMe) {}

