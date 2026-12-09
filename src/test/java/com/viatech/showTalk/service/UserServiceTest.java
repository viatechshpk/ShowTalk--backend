package com.viatech.showTalk.service;



import com.viatech.showTalk.DTO.LoginRequest;
import com.viatech.showTalk.DTO.LoginResponse;
import com.viatech.showTalk.DTO.RegisterRequest;
import com.viatech.showTalk.DTO.RegisterResponse;

import com.viatech.showTalk.entites.Role;
import com.viatech.showTalk.entites.User;
import com.viatech.showTalk.exceptions.DuplicateUserException;
import com.viatech.showTalk.exceptions.UserNotFoundException;

import com.viatech.showTalk.repositories.UserRepository;
import com.viatech.showTalk.utils.JwtUtil;

import com.viatech.showTalk.utils.mapper.UserMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class UserServiceTest {


    @Mock
    //mock is used to make a copy of the class so we can use the copy for running test
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtUtil jwtUtil;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private UserMapper mapper;

    @InjectMocks
    private UserService userService;



    private RegisterRequest registerRequest;
    private LoginRequest loginRequest;
    private User user;

    @BeforeEach
    //runs before any test.
    //this method is used to make some test objects  that we will use in the test cases
    public void setUp() {
        registerRequest = new RegisterRequest(

                "test",
                "test@test.com",
                "test123"

        );

        loginRequest = new LoginRequest(

                "test@test.com",
                "test123"
        );

        user = new User();
        user.setId(1L);
        user.setUsername("test");
        user.setEmail("test@test.com");
        user.setPassword("encodedPass");
        user.setRole(Role.USER);

    }


    @Test
    public void testRegisterSuccess() {
        RegisterResponse expectedUser = new  RegisterResponse(
                1L, "test", "test@test.com", "USER"
        );

        when(userRepository.findByEmail("test@test.com"))
                .thenReturn(Optional.empty());
        when(userRepository.findByUsername("test"))
                .thenReturn(Optional.empty());
        when(passwordEncoder.encode("test123"))
                .thenReturn("encodedPass");
        when(userRepository.save(any(User.class)))
                .thenReturn(user);
        when(jwtUtil.generateToken(user))
                .thenReturn("mockToken");
        when(mapper.userToResponse(user))
                .thenReturn(expectedUser);

        LoginResponse response = userService.registerUser(registerRequest);

        assertEquals("mockToken", response.accessToken());
        assertEquals(expectedUser, response.user());

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());

        User savedUser = captor.getValue();
        assertEquals(registerRequest.username(), savedUser.getUsername());
        assertEquals(registerRequest.email(), savedUser.getEmail());
        assertEquals("encodedPass", savedUser.getPassword());
        assertNotEquals(registerRequest.password(), savedUser.getPassword());
        assertEquals(Role.USER, savedUser.getRole());
        verify(passwordEncoder).encode(registerRequest.password());
    }



    @Test
    public void testRegisterDuplicateEmail() {
        when(userRepository.findByEmail("test@test.com")).thenReturn(Optional.of(user));
        assertThrows(DuplicateUserException.class, () -> userService.registerUser(registerRequest));
        verify(userRepository, never()).save(any(User.class));
        verifyNoInteractions(passwordEncoder, jwtUtil, mapper);
    }

    @Test
    public void testRegisterDuplicateUsername() {
        when(userRepository.findByUsername("test")).thenReturn(Optional.of(user));
        assertThrows(DuplicateUserException.class, () -> userService.registerUser(registerRequest));
        verify(userRepository, never()).save(any(User.class));
        verifyNoInteractions(passwordEncoder, jwtUtil, mapper);
    }


    @Test
    public void testLoginSuccess(){
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(new UsernamePasswordAuthenticationToken( user, null, user.getAuthorities()));

        RegisterResponse expectedUser = new   RegisterResponse(
                1L, "test", "test@test.com", "USER"
        );

        when(mapper.userToResponse(user)).thenReturn(expectedUser);
        when(jwtUtil.generateToken(this.user)).thenReturn("mockToken");

        LoginResponse response = userService.login(loginRequest);

        assertNotNull(response);
        assertEquals(expectedUser, response.user());
        assertEquals("mockToken", response.accessToken());



    }

    //this here tests for both invalid email and password, but i shall test those in different parts.
    @Test
    public void testLoginWithInvalidCredentials() {

        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        assertThrows(BadCredentialsException.class, () -> userService.login(loginRequest));
        verifyNoInteractions(jwtUtil);

    }

    @Test
    public void testGetCurrentUserSuccess() {
        RegisterResponse expectedUser = new RegisterResponse(
                1L, "test", "test@test.com", "USER"
        );

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(mapper.userToResponse(user)).thenReturn(expectedUser);

        RegisterResponse response = userService.getCurrentUser(1L);

        assertEquals(expectedUser, response);
        verify(mapper).userToResponse(user);
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    public void testGetCurrentUserNotFound() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class,
                () -> userService.getCurrentUser(99L));

        verifyNoInteractions(mapper);
        verify(userRepository, never()).save(any(User.class));
    }








    @Test
    void shouldListUsersAsResponseDtos() {
        PageRequest pageable = PageRequest.of(0, 20);
        RegisterResponse response = new RegisterResponse(1L, "test", "test@test.com", "USER");
        when(userRepository.findAll(pageable)).thenReturn(new PageImpl<>(List.of(user), pageable, 1));
        when(mapper.userToResponse(user)).thenReturn(response);

        Page<RegisterResponse> result = userService.getUsers(pageable);

        assertEquals(List.of(response), result.getContent());
        assertEquals(1, result.getTotalElements());
    }

    @Test
    void shouldPromoteUserToModerator() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userRepository.save(user)).thenReturn(user);
        RegisterResponse response = new RegisterResponse(1L, "test", "test@test.com", "MODERATOR");
        when(mapper.userToResponse(user)).thenReturn(response);

        assertEquals(response, userService.promoteToModerator(1L, 9L));
        assertEquals(Role.MODERATOR, user.getRole());
        verify(userRepository).save(user);
    }

    @Test
    void shouldLeaveExistingModeratorUnchanged() {
        user.setRole(Role.MODERATOR);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        RegisterResponse response = new RegisterResponse(1L, "test", "test@test.com", "MODERATOR");
        when(mapper.userToResponse(user)).thenReturn(response);

        assertEquals(response, userService.promoteToModerator(1L, 9L));
        verify(userRepository, never()).save(any());
    }

    @Test
    void shouldKeepAdminRole() {
        user.setRole(Role.ADMIN);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        assertThrows(IllegalArgumentException.class, () -> userService.promoteToModerator(1L, 9L));
        assertEquals(Role.ADMIN, user.getRole());
        verify(userRepository, never()).save(any());
    }

    @Test
    void shouldRejectPromotionOfMissingUser() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class, () -> userService.promoteToModerator(99L, 9L));
        verify(userRepository, never()).save(any());
    }
}
