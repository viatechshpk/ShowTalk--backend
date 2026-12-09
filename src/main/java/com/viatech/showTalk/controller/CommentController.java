package com.viatech.showTalk.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;

import com.viatech.showTalk.DTO.CommentRequest;
import com.viatech.showTalk.DTO.CommentResponse;
import com.viatech.showTalk.service.CommentService;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/programs")
public class CommentController {

    private final CommentService commentService;


    public CommentController(CommentService commentService) {
        this.commentService = commentService;
    }


    @PostMapping("/{programId}/comments")
    public ResponseEntity<CommentResponse> postComment(@PathVariable Long programId , @Valid  @RequestBody CommentRequest request, @AuthenticationPrincipal Jwt jwt) {

        Long userId= jwt.getClaim("userId");

        CommentResponse response =commentService.postComment(request,userId,programId);

        return  ResponseEntity.status(HttpStatus.CREATED).body(response);
    }



    @GetMapping("/{programId}/comments")
    public ResponseEntity<Page<CommentResponse>> getComments(@PathVariable Long programId,@AuthenticationPrincipal Jwt jwt , @ParameterObject Pageable pageable) {

        Long userId = -1L;                      // anonymous: matches no real user
        if (jwt != null) {
            userId = jwt.getClaim("userId");
        }

        return ResponseEntity.ok(commentService.getComments(programId, userId, pageable));

    }


    @DeleteMapping("/{programId}/comments/{commentId}")
    public ResponseEntity<Void> deleteComment(@PathVariable Long commentId , @AuthenticationPrincipal Jwt jwt, @PathVariable Long programId) {
        commentService.deleteComment(commentId,programId, jwt.getClaim("userId"));
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }


}
