package com.viatech.showTalk.controller;

import com.viatech.showTalk.DTO.CommentResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;

import com.viatech.showTalk.DTO.LikeResponse;
import com.viatech.showTalk.service.CommentService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("/api/comments")
public class LikeController {

    private final CommentService likeService;

    public LikeController(CommentService likeService) {
        this.likeService = likeService;
    }



    @PostMapping("/{commentId}/likes")
    public ResponseEntity<CommentResponse> likeComment(@AuthenticationPrincipal Jwt jwt, @PathVariable  Long commentId) {

        CommentResponse response = likeService.likeComment(commentId, jwt.getClaim("userId"));
        if (response == null) {
            return ResponseEntity.noContent().build();
        }

        return ResponseEntity.status(HttpStatus.CREATED).body(response);



    }







}
