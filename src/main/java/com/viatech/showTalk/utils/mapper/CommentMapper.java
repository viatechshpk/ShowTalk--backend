package com.viatech.showTalk.utils.mapper;

import com.viatech.showTalk.DTO.CommentResponse;
import com.viatech.showTalk.entites.Comment;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.springframework.data.domain.Pageable;

@Mapper(componentModel = "spring")
public interface CommentMapper {

    @Mapping(target = "programId", source = "comment.program.id")
    @Mapping(target = "author", source = "comment.author.id")
    @Mapping(target = "authorUsername", source = "comment.author.username")
    @Mapping(target = "likeCount", source = "likeCount")
    @Mapping(target = "likedByMe", source = "likedByMe")
    CommentResponse commentToCommentResponse(Comment comment, long likeCount, boolean likedByMe);}
