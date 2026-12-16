package com.viatech.showTalk.service;


import com.viatech.showTalk.DTO.CommentRequest;
import com.viatech.showTalk.DTO.CommentResponse;
import com.viatech.showTalk.entites.*;
import com.viatech.showTalk.exceptions.CommentNotFoundException;
import com.viatech.showTalk.exceptions.ProgramIsNotLiveException;
import com.viatech.showTalk.exceptions.ProgramNotFoundException;
import com.viatech.showTalk.exceptions.UserNotFoundException;
import com.viatech.showTalk.realtime.events.CommentCreatedEvent;
import com.viatech.showTalk.realtime.events.CommentDeletedEvent;
import com.viatech.showTalk.realtime.events.LikeChangedEvent;
import com.viatech.showTalk.repositories.CommentRepository;
import com.viatech.showTalk.repositories.LikeRepository;
import com.viatech.showTalk.repositories.ProgramRepository;
import com.viatech.showTalk.repositories.UserRepository;
import com.viatech.showTalk.utils.mapper.CommentMapper;
import com.viatech.showTalk.utils.mapper.LikeMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class CommentServiceTest {

    @Mock
    CommentRepository commentRepository;
    @Mock
    ProgramRepository programRepository;
    @Mock
    UserRepository userRepository;
    @Mock
    CommentMapper commentMapper;
    @Mock
    LikeRepository likeRepository;
    @Mock
    LikeMapper likeMapper;
    @Mock
    ApplicationEventPublisher publisher;

    @InjectMocks
    CommentService commentService;

    @InjectMocks
    LikeService likeService;

    private Comment comment;
    private Program program;
    private User author;
    private CommentRequest request;
    private CommentResponse expected;
    private Pageable pageable;
    private Instant startTime;
    private Instant endTime;

    @BeforeEach
    public void setUp() {

        // Keep the program live regardless of the day these tests run.
        Instant now = Instant.now();
        startTime = now.minusSeconds(3600);
        endTime = now.plusSeconds(3600);

        author = new User();
        author.setId(1L);
        author.setUsername("viewer");
        author.setRole(Role.USER);

        program = new Program();
        program.setId(10L);
        program.setTitle("program");

        program.setCategory(Category.REALITY);
        program.setDescription("test");
        program.setImageUrl("/test.jpg");
        program.setStartTime(startTime);
        program.setEndTime(endTime);
        User moderator = new User();
        moderator.setId(2L);
        moderator.setRole(Role.MODERATOR);
        program.setModerator(moderator);

        request= new CommentRequest(
                "test",
                "/test.jpg"
        );
        expected= new CommentResponse(
                25L,
                request.text(),
                request.imageUrl(),
                Instant.now(),
                author.getId(),
                program.getId(),
                author.getUsername(),
                0L,
                false
        );

        comment = new Comment();
        comment.setId(25L);
        comment.setText(request.text());
        comment.setImageUrl(request.imageUrl());
        comment.setAuthor(author);
        comment.setProgram(program);
        comment.setCreatedAt(now);

        pageable= PageRequest.of(0, 10);
    }

    // POST COMMENT

    @Test
    public void testCreateCommentSuccess() {
        when(programRepository.findById(10L)).thenReturn(Optional.of(program));
        when(userRepository.findById(1L)).thenReturn(Optional.of(author));
        when(commentMapper.commentToCommentResponse(
                any(Comment.class),
                eq(0L),
                eq(false)
        )).thenReturn(expected);

        Instant before = Instant.now();
        CommentResponse response = commentService.postComment(request, 1L, 10L);
        Instant after = Instant.now();

        assertEquals(expected, response);
        ArgumentCaptor<Comment> captor = ArgumentCaptor.forClass(Comment.class);
        verify(commentRepository).save(captor.capture());
        Comment saved = captor.getValue();
        assertEquals(request.text(), saved.getText());
        assertEquals(request.imageUrl(), saved.getImageUrl());
        assertSame(author, saved.getAuthor());
        assertSame(program, saved.getProgram());
        assertNotNull(saved.getCreatedAt());
        assertFalse(saved.getCreatedAt().isBefore(before));
        assertFalse(saved.getCreatedAt().isAfter(after));
        verify(commentMapper).commentToCommentResponse(saved, 0L,false);
        verify(publisher).publishEvent(any(CommentCreatedEvent.class));
    }

    @Test
    public void testCreateCommentProgramNotFound() {
        when(programRepository.findById(10L)).thenReturn(Optional.empty());

        assertThrows(ProgramNotFoundException.class,
                () -> commentService.postComment(request, 1L, 10L));

        verifyNoInteractions(userRepository, commentRepository, commentMapper, publisher);
    }

    @Test
    public void testCreateCommentUpcomingProgram() {
        program.setStartTime(Instant.now().plusSeconds(3600));
        program.setEndTime(Instant.now().plusSeconds(7200));
        when(programRepository.findById(10L)).thenReturn(Optional.of(program));

        assertThrows(ProgramIsNotLiveException.class,
                () -> commentService.postComment(request, 1L, 10L));

        verifyNoInteractions(userRepository, commentRepository, commentMapper, publisher);
    }

    @Test
    public void testCreateCommentArchivedProgram() {
        program.setStartTime(Instant.now().minusSeconds(7200));
        program.setEndTime(Instant.now().minusSeconds(3600));
        when(programRepository.findById(10L)).thenReturn(Optional.of(program));

        assertThrows(ProgramIsNotLiveException.class,
                () -> commentService.postComment(request, 1L, 10L));

        verifyNoInteractions(userRepository, commentRepository, commentMapper, publisher);
    }

    @Test
    public void testCreateCommentUserNotFound() {
        when(programRepository.findById(10L)).thenReturn(Optional.of(program));
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class,
                () -> commentService.postComment(request, 1L, 10L));

        verifyNoInteractions(commentRepository, commentMapper, publisher);
    }

    // GET COMMENTS

    @Test
    public void testGetCommentsSuccess() {
        Page<CommentResponse> comments = new PageImpl<>(List.of(expected), pageable, 21);
        when(programRepository.existsById(10L)).thenReturn(true);
        when(commentRepository.findCommentsWithLikeCount(10L, pageable)).thenReturn(comments);

        Page<CommentResponse> response = commentService.getComments(10L, -1L,  pageable);

        assertEquals(List.of(expected), response.getContent());
        assertEquals(21L, response.getTotalElements());
        assertEquals(3, response.getTotalPages());
        assertEquals(pageable, response.getPageable());
    }

    @Test
    public void testGetCommentsEmpty() {
        when(programRepository.existsById(10L)).thenReturn(true);
        when(commentRepository.findCommentsWithLikeCount(10L, pageable))
                .thenReturn(Page.empty(pageable));

        Page<CommentResponse> response = commentService.getComments(10L, -1L, pageable);

        assertTrue(response.isEmpty());
        assertEquals(0L, response.getTotalElements());
    }

    @Test
    public void testGetCommentsProgramNotFound() {
        when(programRepository.existsById(10L)).thenReturn(false);

        assertThrows(ProgramNotFoundException.class,
                () -> commentService.getComments(10L, -1L, pageable));

        verifyNoInteractions(commentRepository);
    }

    // DELETE COMMENT: program 10 and comment 25 have different IDs.

    @Test
    public void testDeleteCommentByAuthor() {
        when(programRepository.existsById(10L)).thenReturn(true);
        when(userRepository.findById(1L)).thenReturn(Optional.of(author));
        when(commentRepository.existsByIdAndProgram_Id(25L, 10L)).thenReturn(true);
        when(commentRepository.existsByIdAndProgram_IdAndAuthor_Id(25L, 10L, 1L))
                .thenReturn(true);

        commentService.deleteComment(25L, 10L, 1L);

        verify(commentRepository).deleteById(25L);
        verify(publisher).publishEvent(any(CommentDeletedEvent.class));
    }

    @Test
    public void testDeleteCommentByProgramModerator() {
        when(programRepository.existsById(10L)).thenReturn(true);
        when(userRepository.findById(2L)).thenReturn(Optional.of(program.getModerator()));
        when(commentRepository.existsByIdAndProgram_Id(25L, 10L)).thenReturn(true);
        when(programRepository.existsByIdAndModerator_Id(10L, 2L)).thenReturn(true);

        commentService.deleteComment(25L, 10L, 2L);

        verify(commentRepository).deleteById(25L);
        verify(programRepository).existsByIdAndModerator_Id(10L, 2L);
        verify(publisher).publishEvent(any(CommentDeletedEvent.class));
    }

    @Test
    public void testDeleteCommentByAnotherUser() {
        User otherUser = new User();
        otherUser.setId(3L);
        otherUser.setRole(Role.USER);
        when(programRepository.existsById(10L)).thenReturn(true);
        when(userRepository.findById(3L)).thenReturn(Optional.of(otherUser));
        when(commentRepository.existsByIdAndProgram_Id(25L, 10L)).thenReturn(true);
        when(commentRepository.existsByIdAndProgram_IdAndAuthor_Id(25L, 10L, 3L))
                .thenReturn(false);

        assertThrows(ProgramNotFoundException.class,
                () -> commentService.deleteComment(25L, 10L, 3L));

        verify(commentRepository, never()).deleteById(anyLong());
        verifyNoInteractions(publisher);
    }

    @Test
    public void testDeleteCommentByAnotherModerator() {
        User otherModerator = new User();
        otherModerator.setId(3L);
        otherModerator.setRole(Role.MODERATOR);
        when(programRepository.existsById(10L)).thenReturn(true);
        when(userRepository.findById(3L)).thenReturn(Optional.of(otherModerator));
        when(commentRepository.existsByIdAndProgram_Id(25L, 10L)).thenReturn(true);
        when(programRepository.existsByIdAndModerator_Id(10L, 3L)).thenReturn(false);

        assertThrows(ProgramNotFoundException.class,
                () -> commentService.deleteComment(25L, 10L, 3L));

        verify(commentRepository, never()).deleteById(anyLong());
        verifyNoInteractions(publisher);
    }

    @Test
    public void testDeleteCommentProgramNotFound() {
        when(programRepository.existsById(10L)).thenReturn(false);

        assertThrows(ProgramNotFoundException.class,
                () -> commentService.deleteComment(25L, 10L, 1L));

        verifyNoInteractions(userRepository, commentRepository, publisher);
    }

    @Test
    public void testDeleteCommentUserNotFound() {
        when(programRepository.existsById(10L)).thenReturn(true);
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class,
                () -> commentService.deleteComment(25L, 10L, 1L));

        verifyNoInteractions(commentRepository, publisher);
    }

    @Test
    public void testDeleteCommentNotInProgram() {
        when(programRepository.existsById(10L)).thenReturn(true);
        when(userRepository.findById(1L)).thenReturn(Optional.of(author));
        when(commentRepository.existsByIdAndProgram_Id(25L, 10L)).thenReturn(false);

        assertThrows(ProgramNotFoundException.class,
                () -> commentService.deleteComment(25L, 10L, 1L));

        verify(commentRepository, never()).deleteById(anyLong());
        verifyNoInteractions(publisher);
    }

    @Test
    public void testLikeCommentSuccess() {
        CommentResponse expectedResponse = new CommentResponse(
                comment.getId(),
                comment.getText(),
                comment.getImageUrl(),
                comment.getCreatedAt(),
                author.getId(),
                program.getId(),
                author.getUsername(),
                1L,
                true
        );

        when(commentRepository.findById(25L)).thenReturn(Optional.of(comment));
        when(userRepository.findById(1L)).thenReturn(Optional.of(author));
        when(likeRepository.findAllByComment_IdAndUser_Id(25L, 1L)).thenReturn(null);
        when(likeRepository.save(any(Like.class))).thenAnswer(invocation -> {
            Like saved = invocation.getArgument(0);
            saved.setId(50L);
            return saved;
        });
        when(likeRepository.countByComment(comment)).thenReturn(1L);
        when(commentMapper.commentToCommentResponse(comment, 1L, true))
                .thenReturn(expectedResponse);

        Instant before = Instant.now();
        CommentResponse response = likeService.likeComment(25L, 1L);
        Instant after = Instant.now();

        assertEquals(expectedResponse, response);

        ArgumentCaptor<Like> captor = ArgumentCaptor.forClass(Like.class);
        verify(likeRepository).save(captor.capture());

        Like saved = captor.getValue();
        assertSame(comment, saved.getComment());
        assertSame(author, saved.getUser());
        assertNotNull(saved.getCreatedAt());
        assertFalse(saved.getCreatedAt().isBefore(before));
        assertFalse(saved.getCreatedAt().isAfter(after));

        verify(commentMapper).commentToCommentResponse(comment, 1L, true);
        verify(publisher).publishEvent(any(LikeChangedEvent.class));
        verify(likeRepository, never()).delete(any(Like.class));
        verifyNoInteractions(likeMapper);
    }

    @Test
    public void testUnlikeComment() {
        Like existingLike = new Like();
        existingLike.setId(50L);
        existingLike.setComment(comment);
        existingLike.setUser(author);

        CommentResponse expectedResponse = new CommentResponse(
                comment.getId(),
                comment.getText(),
                comment.getImageUrl(),
                comment.getCreatedAt(),
                author.getId(),
                program.getId(),
                author.getUsername(),
                0L,
                false
        );

        when(commentRepository.findById(25L)).thenReturn(Optional.of(comment));
        when(userRepository.findById(1L)).thenReturn(Optional.of(author));
        when(likeRepository.findAllByComment_IdAndUser_Id(25L, 1L))
                .thenReturn(existingLike);
        when(likeRepository.countByComment(comment)).thenReturn(0L);
        when(commentMapper.commentToCommentResponse(comment, 0L, false))
                .thenReturn(expectedResponse);

        CommentResponse response = likeService.likeComment(25L, 1L);

        assertEquals(expectedResponse, response);

        verify(likeRepository).delete(existingLike);
        verify(publisher).publishEvent(any(LikeChangedEvent.class));
        verify(likeRepository, never()).save(any(Like.class));
        verify(commentMapper).commentToCommentResponse(comment, 0L, false);
        verifyNoInteractions(likeMapper);
    }

    @Test
    public void testLikeCommentNotFound() {
        when(commentRepository.findById(25L)).thenReturn(Optional.empty());

        assertThrows(CommentNotFoundException.class,
                () -> likeService.likeComment(25L, 1L));

        verifyNoInteractions(userRepository, likeRepository, likeMapper, publisher);
    }

    @Test
    public void testLikeCommentUserNotFound() {
        when(commentRepository.findById(25L)).thenReturn(Optional.of(comment));
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class,
                () -> likeService.likeComment(25L, 1L));

        verifyNoInteractions(likeRepository, likeMapper, publisher);
    }
}
