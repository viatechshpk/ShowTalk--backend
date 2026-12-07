package com.viatech.showTalk.service;

import com.viatech.showTalk.DTO.CommentRequest;
import com.viatech.showTalk.DTO.CommentResponse;
import com.viatech.showTalk.DTO.LikeResponse;
import com.viatech.showTalk.entites.*;
import com.viatech.showTalk.exceptions.*;
import com.viatech.showTalk.repositories.CommentRepository;
import com.viatech.showTalk.repositories.LikeRepository;
import com.viatech.showTalk.repositories.ProgramRepository;
import com.viatech.showTalk.repositories.UserRepository;
import com.viatech.showTalk.utils.mapper.CommentMapper;
import com.viatech.showTalk.utils.mapper.LikeMapper;
import org.springframework.transaction.annotation.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
@Slf4j
public class CommentService {


    private final CommentRepository commentRepository;
    private final ProgramRepository programRepository;
    private final UserRepository userRepository;
    private final CommentMapper commentMapper;
    private final LikeRepository likeRepository;
    private final LikeMapper likeMapper;


    public CommentService(CommentRepository commentRepository, ProgramRepository programRepository, UserRepository userRepository, CommentMapper commentMapper, LikeRepository likeRepository, LikeMapper likeMapper) {
        this.commentRepository = commentRepository;
        this.programRepository = programRepository;
        this.userRepository = userRepository;
        this.commentMapper = commentMapper;
        this.likeRepository = likeRepository;
        this.likeMapper = likeMapper;
    }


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

        return commentMapper.commentToCommentResponse(comment,0L);   // Why do you need to return like count by default will be null?
    }


    @Transactional(readOnly = true)
    public Page<CommentResponse> getComments(Long programId , Pageable pageable ) {

        if (!programRepository.existsById(programId)) {
            throw new ProgramNotFoundException("Program not found");
        }
        return commentRepository.findAllByProgram_Id(programId,pageable);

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
                ? programRepository.existsByIdAndModerator_Id(programId, userId)
                : commentRepository.existsByIdAndProgram_IdAndAuthor_Id(commentId, programId, userId);

           if(!canDeleteComment) {
              throw new ProgramNotFoundException("the comment you want to delete is not part of this program");
           }

           log.info("Comment deleted: {}", commentId);
           commentRepository.deleteById(commentId);   //check this cause it will throw error if you delete a comment that has likes


    }



    //like service


    @Transactional
    public LikeResponse likeComment(Long commentId, Long userId) {
        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() ->
                        new CommentNotFoundException("comment not found"));

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new UserNotFoundException("you need to login first"));

        Like existingLike =
                likeRepository.findAllByComment_IdAndUser_Id(commentId, userId);

        if (existingLike != null) {
            likeRepository.delete(existingLike);
            log.info("User {} unliked comment {}", userId, commentId);
            return null; // Unlike: stop here.
        }

        Like like = new Like();
        like.setComment(comment);
        like.setUser(user);
        like.setCreatedAt(Instant.now());

        Like savedLike = likeRepository.save(like);
        log.info("User {} liked comment {}", userId, commentId);
        return likeMapper.likeToResponse(savedLike);
    }




    @Transactional(readOnly = true)
    public long countLikesPerComment(Long commentId) {

        Comment comment = commentRepository.findById(commentId).orElse(null);

        if(comment == null) {
            throw new CommentNotFoundException("The comment does not exist");
        }

        return likeRepository.countByComment(comment);   //this one returns long not int



    }

}
