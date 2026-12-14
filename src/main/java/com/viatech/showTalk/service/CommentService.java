package com.viatech.showTalk.service;

import com.viatech.showTalk.DTO.CommentRequest;
import com.viatech.showTalk.DTO.CommentResponse;
import com.viatech.showTalk.entites.*;
import com.viatech.showTalk.exceptions.*;
import com.viatech.showTalk.repositories.CommentRepository;
import com.viatech.showTalk.repositories.ProgramRepository;
import com.viatech.showTalk.repositories.UserRepository;
import com.viatech.showTalk.utils.mapper.CommentMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import com.viatech.showTalk.realtime.events.CommentCreatedEvent;
import com.viatech.showTalk.realtime.events.CommentDeletedEvent;

import java.time.Instant;

@Service
@Slf4j
@RequiredArgsConstructor
public class CommentService {

    private final CommentRepository commentRepository;
    private final ProgramRepository programRepository;
    private final UserRepository userRepository;
    private final CommentMapper commentMapper;
    private final ApplicationEventPublisher publisher;

    @Transactional
    public CommentResponse postComment(CommentRequest request, Long userId, Long programId) {
        Program program = programRepository.findById(programId)
                .orElseThrow(() -> new ProgramNotFoundException("Program not found"));

        if (program.getStatus() != Status.LIVE) {
            throw new ProgramIsNotLiveException("This program is not live");
        }

        User author = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("You need to login first"));

        Comment comment = new Comment();
        comment.setProgram(program);
        comment.setAuthor(author);
        comment.setText(request.text());
        comment.setImageUrl(request.imageUrl());
        comment.setCreatedAt(Instant.now());
        commentRepository.save(comment);

        log.info("Comment posted: {}", comment.getId());

        // return the like count because the entity does not store the like count so the mapper needs it passed
        CommentResponse response = commentMapper.commentToCommentResponse(comment, 0L, false);
        publisher.publishEvent(new CommentCreatedEvent(programId, response));
        return response;
    }

    @Transactional(readOnly = true)
    public Page<CommentResponse> getComments(Long programId,Long userId ,Pageable pageable ) {

        if (!programRepository.existsById(programId)) {
            throw new ProgramNotFoundException("Program not found");
        }

        // Native queries use a fixed SQL ordering; strip request sorting so Hibernate
        // does not append Java property names such as "createdAt" to the SQL.
        Pageable page = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize());
        if(userId == -1L) {
            return commentRepository.findCommentsWithLikeCount(programId,page);
        }

        return commentRepository.findAllByAuthorWithLikeCount(programId,userId,page);
    }

    @Transactional
    public void deleteComment(Long commentId, Long programId , Long userId) {

       if(!programRepository.existsById(programId)) {
           throw new ProgramNotFoundException("Program not found");
       }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("You need to login first"));


        if(!commentRepository.existsByIdAndProgram_Id(commentId, programId)) {
            throw new ProgramNotFoundException("the comment you want to delete is not part of this program");
        }

        boolean isModerator = user.getRole().equals(Role.MODERATOR);
        boolean canDeleteComment = isModerator
                ? (programRepository.existsByIdAndModerator_Id(programId, userId) || commentRepository.existsByIdAndProgram_IdAndAuthor_Id(commentId, programId, userId))
                : commentRepository.existsByIdAndProgram_IdAndAuthor_Id(commentId, programId, userId);

           if(!canDeleteComment) {
              throw new ProgramNotFoundException("the comment you want to delete is not part of this program");
           }

           log.info("Comment deleted: {}", commentId);
           commentRepository.deleteById(commentId);
           publisher.publishEvent(new CommentDeletedEvent(programId, commentId));
    }
}
