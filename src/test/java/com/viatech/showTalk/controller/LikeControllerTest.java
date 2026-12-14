package com.viatech.showTalk.controller;

import com.viatech.showTalk.DTO.CommentResponse;
import com.viatech.showTalk.DTO.LikeResponse;
import com.viatech.showTalk.config.SecurityConfig;
import com.viatech.showTalk.config.SecurityErrorHandler;
import com.viatech.showTalk.exceptions.CommentNotFoundException;
import com.viatech.showTalk.repositories.UserRepository;
import com.viatech.showTalk.service.CommentService;
import com.viatech.showTalk.service.LikeService;
import com.viatech.showTalk.service.ProgramService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = {LikeController.class, ProgramController.class}, properties = {
        "app.security.jwt.key-dir=./target/test-jwt-keys",
        "app.security.jwt.generate-if-missing=true"
})
@Import({SecurityConfig.class, SecurityErrorHandler.class})
class LikeControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private LikeService commentService;
    @MockitoBean
    private ProgramService programService;
    @MockitoBean
    private UserRepository userRepository;
    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void shouldReturnCreatedWithLikeBody() throws Exception {
        when(commentService.likeComment(25L, 3L))
                .thenReturn(new CommentResponse(50L,"Hi","https://example.url",Instant.parse("2026-12-04T12:00:00Z"),1L,1L,"test",0L, false));

        mvc.perform(post("/api/comments/25/likes").with(jwt().jwt(token -> token.claim("userId", 3L))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("id").value(50))
                .andExpect(jsonPath("text").value("Hi"))
                .andExpect(jsonPath("imageUrl").value("https://example.url"))
                .andExpect(jsonPath("createdAt").value("2026-12-04T12:00:00Z"))
                .andExpect(jsonPath("author").value(1))
                .andExpect(jsonPath("programId").value(1))
                .andExpect(jsonPath("authorUsername").value("test"))
                .andExpect(jsonPath("likeCount").value(0))
                .andExpect(jsonPath("likedByMe").value(false));

    }

    @Test
    void shouldReturnNoContentWhenUnliking() throws Exception {
        when(commentService.likeComment(25L, 3L)).thenReturn(null);

        mvc.perform(post("/api/comments/25/likes").with(jwt().jwt(token -> token.claim("userId", 3L))))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(commentService).likeComment(25L, 3L);
    }

    @Test
    void shouldReturnNotFoundJson() throws Exception {
        when(commentService.likeComment(25L, 3L)).thenThrow(new CommentNotFoundException("comment not found"));

        mvc.perform(post("/api/comments/25/likes").with(jwt().jwt(token -> token.claim("userId", 3L))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("status").value(404))
                .andExpect(jsonPath("error").value("Not Found"))
                .andExpect(jsonPath("timestamp").exists())
                .andExpect(jsonPath("message").value("comment not found"))
                .andExpect(jsonPath("path").value("/api/comments/25/likes"));
    }

    @Test
    void shouldRejectRequestWhenTokenIsMissing() throws Exception {
        mvc.perform(post("/api/comments/25/likes"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().exists("WWW-Authenticate"))
                .andExpect(content().string(""));

        verifyNoInteractions(commentService);
    }

    @Test
    void shouldRejectRequestWhenTokenIsInvalid() throws Exception {
        when(jwtDecoder.decode("invalid-token"))
                .thenThrow(new BadJwtException("Invalid token"));

        mvc.perform(post("/api/comments/25/likes")
                        .header("Authorization", "Bearer invalid-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().exists("WWW-Authenticate"))
                .andExpect(content().string(""));

        verifyNoInteractions(commentService);
    }

    @Test
    void shouldReturnForbiddenJsonForRegularUserCreatingProgram() throws Exception {
        mvc.perform(post("/api/programs")
                        .with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_ROLE_USER")))
                        .contentType("application/json")
                        .content("""
                                {"title":"Test", "category":"REALITY",
                                 "startTime":"2026-12-04T18:00:00Z", "endTime":"2026-12-04T19:00:00Z"}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(jsonPath("status").value(403))
                .andExpect(jsonPath("error").value("Forbidden"))
                .andExpect(jsonPath("timestamp").exists())
                .andExpect(jsonPath("message").value("Access denied"))
                .andExpect(jsonPath("path").value("/api/programs"));

        verifyNoInteractions(programService);
    }
}
