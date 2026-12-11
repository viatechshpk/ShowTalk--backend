package com.viatech.showTalk.service;

import com.viatech.showTalk.DTO.CommentResponse;
import com.viatech.showTalk.entites.*;
import com.viatech.showTalk.exceptions.CommentNotFoundException;
import com.viatech.showTalk.exceptions.UserNotFoundException;
import com.viatech.showTalk.realtime.events.LikeChangedEvent;
import com.viatech.showTalk.repositories.CommentRepository;
import com.viatech.showTalk.repositories.LikeRepository;
import com.viatech.showTalk.repositories.UserRepository;
import com.viatech.showTalk.utils.mapper.CommentMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@Slf4j
@RequiredArgsConstructor
public class LikeService {

    private final CommentRepository commentRepository;
    private final UserRepository userRepository;
    private final CommentMapper commentMapper;
    private final LikeRepository likeRepository;
    private final ApplicationEventPublisher publisher;


    @Transactional
    public CommentResponse likeComment(Long commentId, Long userId) {
        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() ->
                        new CommentNotFoundException("comment not found"));

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new UserNotFoundException("you need to login first"));

        Like existingLike =
                likeRepository.findAllByComment_IdAndUser_Id(commentId, userId);

        Long programId = comment.getProgram().getId();

        if (existingLike != null) {
            likeRepository.delete(existingLike);
            long count = countLikesPerComment(commentId);
            log.info("User {} unliked comment {}", userId, commentId);
            publisher.publishEvent(new LikeChangedEvent(programId, commentId, count));
            return commentMapper.commentToCommentResponse(comment, countLikesPerComment(commentId),false);
        }

        Like like = new Like();
        like.setComment(comment);
        like.setUser(user);
        like.setCreatedAt(Instant.now());

        likeRepository.save(like);
        long count = countLikesPerComment(commentId);
        log.info("User {} liked comment {}", userId, commentId);
        publisher.publishEvent(new LikeChangedEvent(programId, commentId, count));
        return commentMapper.commentToCommentResponse(comment, countLikesPerComment(commentId),true);
    }

    @Transactional(readOnly = true)
    public long countLikesPerComment(Long commentId) {

        Comment comment = commentRepository.findById(commentId).orElse(null);

        if(comment == null) {
            throw new CommentNotFoundException("The comment does not exist");
        }
        return likeRepository.countByComment(comment);
    }
}
