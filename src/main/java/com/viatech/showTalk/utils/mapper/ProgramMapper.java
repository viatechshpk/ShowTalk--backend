package com.viatech.showTalk.utils.mapper;

import com.viatech.showTalk.DTO.ProgramResponse;
import com.viatech.showTalk.entites.Program;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ProgramMapper {

    @Mapping(target = "moderatorId", source = "moderator.id")
    @Mapping(target = "moderatorUsername", source = "moderator.username")
    ProgramResponse programToResponse(Program program);
}
