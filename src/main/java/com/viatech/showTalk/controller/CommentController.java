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


    @Operation(summary = "Post a comment to a live program")    //Delete all of these that have to do with swagger cause we are going to do them with
    @SecurityRequirement(name = "bearerAuth")                   //  open api file
    @ApiResponse(responseCode = "201", description = "Comment created")
    @PostMapping("/{programId}/comments")
    public ResponseEntity<CommentResponse> postComment(@PathVariable Long programId , @Valid  @RequestBody CommentRequest request, @AuthenticationPrincipal Jwt jwt) {

        Long userId= jwt.getClaim("userId");

        CommentResponse response =commentService.postComment(request,userId,programId);

        return  ResponseEntity.status(HttpStatus.CREATED).body(response);
    }


    @Operation(summary = "List comments with author names and like counts")
    @ApiResponse(responseCode = "200", description = "Page of comments")
    @GetMapping("/{programId}/comments")
    public ResponseEntity<Page<CommentResponse>> getComments(@PathVariable Long programId, @ParameterObject Pageable pageable) {

        Page<CommentResponse> comments = commentService.getComments(programId, pageable);
        return ResponseEntity.status(HttpStatus.OK).body(comments);
    }


    @Operation(summary = "Delete a comment as its author or program moderator")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponse(responseCode = "204", description = "Comment deleted; no response body", content = @Content)
    @DeleteMapping("/{programId}/comments/{commentId}")
    public ResponseEntity<Void> deleteComment(@PathVariable Long commentId , @AuthenticationPrincipal Jwt jwt, @PathVariable Long programId) {
        commentService.deleteComment(commentId,programId, jwt.getClaim("userId"));
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }


}
