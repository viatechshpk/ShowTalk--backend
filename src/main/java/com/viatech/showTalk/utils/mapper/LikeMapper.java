package com.viatech.showTalk.utils.mapper;

import com.viatech.showTalk.DTO.LikeResponse;
import com.viatech.showTalk.entites.Like;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface LikeMapper {

    @Mapping(target = "authorId" , source = "user.id")
    @Mapping(target = "commentId" , source = "comment.id")
    LikeResponse likeToResponse(Like like);
}