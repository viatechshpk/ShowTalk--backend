package com.viatech.showTalk.controller;

import com.viatech.showTalk.DTO.PollRequest;
import com.viatech.showTalk.DTO.PollResponse;
import com.viatech.showTalk.DTO.VoteRequest;
import com.viatech.showTalk.service.PollService;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@AllArgsConstructor
@RequestMapping("/api")
public class PollController {

    private final PollService pollService;

    @PostMapping("/programs/{programId}/polls")
    @PreAuthorize("hasAnyAuthority('SCOPE_ROLE_MODERATOR', 'SCOPE_ROLE_ADMIN')")
    public ResponseEntity<PollResponse> createPoll(@PathVariable Long programId,
                                                   @Valid @RequestBody PollRequest request,
                                                   @AuthenticationPrincipal Jwt jwt) {
        Long userId = jwt.getClaim("userId");
        PollResponse response = pollService.createPoll(programId, userId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/programs/{programId}/polls")
    public ResponseEntity<List<PollResponse>> getPolls(@PathVariable Long programId,
                                                       @AuthenticationPrincipal Jwt jwt) {
        Long userId;
        if (jwt != null) {
            userId = jwt.getClaim("userId");
        }else{
            userId = null; // anonymous    //return null not -1
        }
        return ResponseEntity.ok(pollService.getPolls(programId, userId));
    }

    @PatchMapping("/polls/{pollId}/close")
    @PreAuthorize("hasAnyAuthority('SCOPE_ROLE_MODERATOR', 'SCOPE_ROLE_ADMIN')")
    public ResponseEntity<PollResponse> closePoll(@PathVariable Long pollId, @AuthenticationPrincipal Jwt jwt) {
        Long userId = jwt.getClaim("userId");
        return ResponseEntity.ok(pollService.closePoll(pollId, userId)); //Do patch mapping as you are modifying part of existing resource
    }

    @PostMapping("/polls/{pollId}/vote")
    public ResponseEntity<PollResponse> closePoll(@PathVariable Long pollId,
                                                  @Valid @RequestBody VoteRequest request,
                                                  @AuthenticationPrincipal Jwt jwt) {
        Long userId = jwt.getClaim("userId");
        PollResponse response = pollService.voteOnPoll(pollId, userId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}