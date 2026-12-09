package com.viatech.showTalk.controller;

import com.viatech.showTalk.DTO.RegisterResponse;
import com.viatech.showTalk.config.SecurityConfig;
import com.viatech.showTalk.exceptions.UserNotFoundException;
import com.viatech.showTalk.repositories.UserRepository;
import com.viatech.showTalk.service.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = AdminController.class, properties = {
        "app.security.jwt.key-dir=./target/test-jwt-keys",
        "app.security.jwt.generate-if-missing=true"
})
@Import(SecurityConfig.class)
class AdminControllerTest {

    @Autowired private MockMvc mvc;
    @MockitoBean private UserService userService;
    @MockitoBean private UserRepository userRepository;
    @MockitoBean private JwtDecoder jwtDecoder;

    @Test
    void shouldListUsersWithoutPasswords() throws Exception {
        RegisterResponse user = new RegisterResponse(3L, "viewer", "viewer@example.com", "USER");
        when(userService.getUsers(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(user), PageRequest.of(0, 20), 1));

        mvc.perform(get("/api/admin/users")
                        .with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_ROLE_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("content[0].id").value(3))
                .andExpect(jsonPath("content[0].role").value("USER"))
                .andExpect(jsonPath("content[0].password").doesNotExist())
                .andExpect(jsonPath("content[0].passwordHash").doesNotExist());

        ArgumentCaptor<Pageable> page = ArgumentCaptor.forClass(Pageable.class);
        verify(userService).getUsers(page.capture());
        assertEquals(20, page.getValue().getPageSize());
        assertEquals("id: ASC", page.getValue().getSort().toString());
    }

    @Test
    void shouldLimitPageSizeTo100() throws Exception {
        mvc.perform(get("/api/admin/users?size=500")
                        .with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_ROLE_ADMIN"))))
                .andExpect(status().isOk());
        ArgumentCaptor<Pageable> page = ArgumentCaptor.forClass(Pageable.class);
        verify(userService).getUsers(page.capture());
        assertEquals(100, page.getValue().getPageSize());
    }

    @Test
    void shouldPromoteUserAsAdmin() throws Exception {
        when(userService.promoteToModerator(3L, 1L))
                .thenReturn(new RegisterResponse(3L, "viewer", "viewer@example.com", "MODERATOR"));

        mvc.perform(put("/api/admin/users/3/moderator")
                        .with(jwt().jwt(token -> token.claim("userId", 1L))
                                .authorities(new SimpleGrantedAuthority("SCOPE_ROLE_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("role").value("MODERATOR"));
        verify(userService).promoteToModerator(3L, 1L);
    }

    @Test
    void shouldRejectRequestsWithoutToken() throws Exception {
        mvc.perform(get("/api/admin/users")).andExpect(status().isUnauthorized());
        mvc.perform(put("/api/admin/users/3/moderator")).andExpect(status().isUnauthorized());
        verifyNoInteractions(userService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"SCOPE_ROLE_USER", "SCOPE_ROLE_MODERATOR"})
    void shouldRejectNonAdmins(String authority) throws Exception {
        mvc.perform(get("/api/admin/users")
                        .with(jwt().authorities(new SimpleGrantedAuthority(authority))))
                .andExpect(status().isForbidden());
        mvc.perform(put("/api/admin/users/3/moderator")
                        .with(jwt().authorities(new SimpleGrantedAuthority(authority))))
                .andExpect(status().isForbidden());
        verifyNoInteractions(userService);
    }

    @Test
    void shouldReturn404ForUnknownUser() throws Exception {
        when(userService.promoteToModerator(99L, 1L)).thenThrow(new UserNotFoundException("User not found"));
        mvc.perform(put("/api/admin/users/99/moderator")
                        .with(jwt().jwt(token -> token.claim("userId", 1L))
                                .authorities(new SimpleGrantedAuthority("SCOPE_ROLE_ADMIN"))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("message").value("User not found"));
    }

    @Test
    void shouldReturn400WhenTargetIsAnAdmin() throws Exception {
        when(userService.promoteToModerator(2L, 1L))
                .thenThrow(new IllegalArgumentException("An admin cannot be changed to a moderator"));
        mvc.perform(put("/api/admin/users/2/moderator")
                        .with(jwt().jwt(token -> token.claim("userId", 1L))
                                .authorities(new SimpleGrantedAuthority("SCOPE_ROLE_ADMIN"))))
                .andExpect(status().isBadRequest());
    }
}
