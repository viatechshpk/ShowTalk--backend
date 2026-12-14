package com.viatech.showTalk.utils.mapper;

import com.viatech.showTalk.DTO.PollOptionResponse;
import com.viatech.showTalk.DTO.PollResponse;
import com.viatech.showTalk.entites.Poll;
import com.viatech.showTalk.entites.PollOption;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface PollMapper {

    @Mapping(target = "programId", source = "poll.program.id")
    @Mapping(target = "options", source = "optionResponses")
    PollResponse pollToPollResponse(Poll poll, List<PollOptionResponse> optionResponses);

    @Mapping(target = "voteCount", source = "voteCount")
    @Mapping(target = "percentage", source = "percentage")
    @Mapping(target = "votedByMe", source = "votedByMe")
    PollOptionResponse optionToOptionResponse(PollOption option, long voteCount, int percentage, boolean votedByMe);
}
