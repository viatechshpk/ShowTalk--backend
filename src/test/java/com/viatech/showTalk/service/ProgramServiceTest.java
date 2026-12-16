package com.viatech.showTalk.service;

import com.viatech.showTalk.DTO.ProgramRequest;
import com.viatech.showTalk.DTO.ProgramResponse;
import com.viatech.showTalk.entites.Category;
import com.viatech.showTalk.entites.Program;
import com.viatech.showTalk.entites.Role;
import com.viatech.showTalk.entites.Status;
import com.viatech.showTalk.entites.User;
import com.viatech.showTalk.exceptions.ProgramAlreadyExistsException;
import com.viatech.showTalk.exceptions.ProgramNotFoundException;
import com.viatech.showTalk.exceptions.UserNotFoundException;
import com.viatech.showTalk.repositories.ProgramRepository;
import com.viatech.showTalk.repositories.UserRepository;
import com.viatech.showTalk.utils.mapper.ProgramMapper;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ProgramServiceTest {

    @Mock
    private ProgramRepository programRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ProgramMapper mapper;

    @InjectMocks
    private ProgramService programService;

    private ProgramRequest programRequest;
    private ProgramResponse expectedProgram;
    private Program program;
    private User moderator;
    private Instant startTime;
    private Instant endTime;
    private Pageable pageable;

    @BeforeEach
    public void setUp() {
        startTime = Instant.parse("2026-12-10T18:00:00Z");
        endTime = Instant.parse("2026-12-10T20:00:00Z");

        programRequest = new ProgramRequest(
                "Test",
                Category.DEBATE,
                "A discussion about technology",
                "https://example.com/debate.jpg",
                startTime,
                endTime
        );

        moderator = new User();
        moderator.setId(1L);
        moderator.setUsername("moderator");
        moderator.setRole(Role.MODERATOR);

        program = new Program();
        program.setId(10L);
        program.setTitle(programRequest.title());
        program.setCategory(programRequest.category());
        program.setDescription(programRequest.description());
        program.setImageUrl(programRequest.imageUrl());
        program.setStartTime(startTime);
        program.setEndTime(endTime);
        program.setModerator(moderator);

        // This is the mocked mapper's response.
        // These tests do not calculate the program's real status.
        expectedProgram = new ProgramResponse(
                10L,
                programRequest.title(),
                programRequest.category(),
                programRequest.description(),
                startTime,
                endTime,
                Status.UPCOMING,
                programRequest.imageUrl(),
                1L,
                "moderator"
        );

        pageable = PageRequest.of(0, 10);
    }

    // CREATE PROGRAM

    @Test
    public void testCreateProgramSuccess() {
        when(programRepository.existsByTitle(programRequest.title()))
                .thenReturn(false);

        when(userRepository.findByIdAndRoleIn(eq(1L), anyList()))
                .thenReturn(Optional.of(moderator));

        when(mapper.programToResponse(any(Program.class)))
                .thenReturn(expectedProgram);

        ProgramResponse response =
                programService.createProgram(programRequest, 1L);

        assertEquals(expectedProgram, response);

        ArgumentCaptor<Program> captor = ArgumentCaptor.forClass(Program.class);
        verify(programRepository).save(captor.capture());
        Program savedProgram = captor.getValue();

        assertEquals(programRequest.title(), savedProgram.getTitle());
        assertEquals(programRequest.category(), savedProgram.getCategory());
        assertEquals(programRequest.description(), savedProgram.getDescription());
        assertEquals(programRequest.imageUrl(), savedProgram.getImageUrl());
        assertEquals(startTime, savedProgram.getStartTime());
        assertEquals(endTime, savedProgram.getEndTime());
        assertSame(moderator, savedProgram.getModerator());

        verify(mapper).programToResponse(savedProgram);
    }

    @Test
    public void testCreateProgramDuplicateTitle() {
        when(programRepository.existsByTitle(programRequest.title()))
                .thenReturn(true);

        assertThrows(
                ProgramAlreadyExistsException.class,
                () -> programService.createProgram(programRequest, 1L)
        );

        verify(programRepository, never()).save(any(Program.class));
        verifyNoInteractions(userRepository, mapper);
    }

    @Test
    public void testCreateProgramModeratorNotFound() {
        when(programRepository.existsByTitle(programRequest.title()))
                .thenReturn(false);

        when(userRepository.findByIdAndRoleIn(eq(1L), anyList()))
                .thenReturn(Optional.empty());

        assertThrows(
                UserNotFoundException.class,
                () -> programService.createProgram(programRequest, 1L)
        );

        verify(programRepository, never()).save(any(Program.class));
        verifyNoInteractions(mapper);
    }

    @Test
    public void testCreateProgramEndBeforeStart() {
        ProgramRequest invalidRequest = new ProgramRequest(
                "Technology Debate",
                Category.DEBATE,
                "Description",
                null,
                startTime,
                startTime.minusSeconds(60)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> programService.createProgram(invalidRequest, 1L)
        );

        verifyNoInteractions(programRepository, userRepository, mapper);
    }

    @Test
    public void testCreateProgramEndEqualsStart() {
        ProgramRequest invalidRequest = new ProgramRequest(
                "Technology Debate",
                Category.DEBATE,
                "Description",
                null,
                startTime,
                startTime
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> programService.createProgram(invalidRequest, 1L)
        );

        verifyNoInteractions(programRepository, userRepository, mapper);
    }

    // GET ONE PROGRAM

    @Test
    public void testGetProgramSuccess() {
        when(programRepository.findById(10L))
                .thenReturn(Optional.of(program));

        when(mapper.programToResponse(program))
                .thenReturn(expectedProgram);

        ProgramResponse response = programService.getProgram(10L);

        assertEquals(expectedProgram, response);
        verify(mapper).programToResponse(program);
    }

    @Test
    public void testGetProgramNotFound() {
        when(programRepository.findById(10L))
                .thenReturn(Optional.empty());

        assertThrows(
                ProgramNotFoundException.class,
                () -> programService.getProgram(10L)
        );

        verifyNoInteractions(mapper);
    }

    // GET ALL PROGRAMS

    @Test
    public void testGetProgramsSuccess() {
        Page<Program> programs = new PageImpl<>(
                List.of(program),
                pageable,
                21
        );

        when(programRepository.findAll(pageable))
                .thenReturn(programs);

        when(mapper.programToResponse(program))
                .thenReturn(expectedProgram);

        Page<ProgramResponse> response =
                programService.getPrograms(pageable);

        assertEquals(List.of(expectedProgram), response.getContent());
        assertEquals(21L, response.getTotalElements());
        assertEquals(3, response.getTotalPages());
        assertEquals(pageable, response.getPageable());
    }

    @Test
    public void testGetProgramsEmpty() {
        when(programRepository.findAll(pageable))
                .thenReturn(Page.empty(pageable));

        Page<ProgramResponse> response =
                programService.getPrograms(pageable);

        assertTrue(response.isEmpty());
        assertEquals(0L, response.getTotalElements());
        verifyNoInteractions(mapper);
    }

    // SEARCH BY STATUS

    @Test
    public void testSearchProgramsWithoutStatus() {
        Page<Program> programs =
                new PageImpl<>(List.of(program), pageable, 1);

        when(programRepository.findAll(pageable))
                .thenReturn(programs);

        when(mapper.programToResponse(program))
                .thenReturn(expectedProgram);

        Page<ProgramResponse> response =
                programService.searchProgramsByStatus(null, pageable);

        assertEquals(List.of(expectedProgram), response.getContent());
        verify(programRepository).findAll(pageable);
    }

    @Test
    public void testSearchUpcomingPrograms() {
        Page<Program> programs =
                new PageImpl<>(List.of(program), pageable, 1);

        when(programRepository.findByStartTimeAfter(
                any(Instant.class), eq(pageable)
        )).thenReturn(programs);

        when(mapper.programToResponse(program))
                .thenReturn(expectedProgram);

        Page<ProgramResponse> response =
                programService.searchProgramsByStatus(
                        Status.UPCOMING, pageable
                );

        assertEquals(List.of(expectedProgram), response.getContent());

        verify(programRepository).findByStartTimeAfter(
                any(Instant.class), eq(pageable)
        );
    }

    @Test
    public void testSearchLivePrograms() {
        Page<Program> programs =
                new PageImpl<>(List.of(program), pageable, 1);

        when(programRepository
                .findByStartTimeLessThanEqualAndEndTimeGreaterThan(
                        any(Instant.class),
                        any(Instant.class),
                        eq(pageable)
                )).thenReturn(programs);

        when(mapper.programToResponse(program))
                .thenReturn(expectedProgram);

        Page<ProgramResponse> response =
                programService.searchProgramsByStatus(
                        Status.LIVE, pageable
                );

        assertEquals(List.of(expectedProgram), response.getContent());

        ArgumentCaptor<Instant> startCaptor =
                ArgumentCaptor.forClass(Instant.class);

        ArgumentCaptor<Instant> endCaptor =
                ArgumentCaptor.forClass(Instant.class);

        verify(programRepository)
                .findByStartTimeLessThanEqualAndEndTimeGreaterThan(
                        startCaptor.capture(),
                        endCaptor.capture(),
                        eq(pageable)
                );

        // Both query conditions must use the same moment.
        assertEquals(startCaptor.getValue(), endCaptor.getValue());
    }

    @Test
    public void testSearchArchivedPrograms() {
        Page<Program> programs =
                new PageImpl<>(List.of(program), pageable, 1);

        when(programRepository.findByEndTimeLessThanEqual(
                any(Instant.class), eq(pageable)
        )).thenReturn(programs);

        when(mapper.programToResponse(program))
                .thenReturn(expectedProgram);

        Page<ProgramResponse> response =
                programService.searchProgramsByStatus(
                        Status.ARCHIVED, pageable
                );

        assertEquals(List.of(expectedProgram), response.getContent());

        verify(programRepository).findByEndTimeLessThanEqual(
                any(Instant.class), eq(pageable)
        );
    }

    // UPDATE PROGRAM

    @Test
    public void testUpdateProgramSuccess() {
        ProgramRequest updateRequest = new ProgramRequest(
                "Reality Night",
                Category.REALITY,
                "Updated description",
                "https://example.com/reality.jpg",
                startTime.plusSeconds(3600),
                endTime.plusSeconds(3600)
        );

        ProgramResponse updatedResponse = new ProgramResponse(
                10L,
                updateRequest.title(),
                updateRequest.category(),
                updateRequest.description(),
                updateRequest.startTime(),
                updateRequest.endTime(),
                Status.UPCOMING,
                updateRequest.imageUrl(),
                1L,
                "moderator"
        );

        when(programRepository.findById(10L))
                .thenReturn(Optional.of(program));

        when(userRepository.findByIdAndRoleIn(eq(1L), anyList()))
                .thenReturn(Optional.of(moderator));

        when(programRepository.existsByTitleAndIdNot(
                updateRequest.title(), 10L
        )).thenReturn(false);

        when(programRepository.save(program))
                .thenReturn(program);

        when(mapper.programToResponse(program))
                .thenReturn(updatedResponse);

        ProgramResponse response =
                programService.updateProgram(10L, updateRequest, 1L);

        assertEquals(updatedResponse, response);

        assertEquals(updateRequest.title(), program.getTitle());
        assertEquals(updateRequest.category(), program.getCategory());
        assertEquals(updateRequest.description(), program.getDescription());
        assertEquals(updateRequest.imageUrl(), program.getImageUrl());
        assertEquals(updateRequest.startTime(), program.getStartTime());
        assertEquals(updateRequest.endTime(), program.getEndTime());
        assertSame(moderator, program.getModerator());

        verify(programRepository).save(program);
    }

    @Test
    public void testUpdateProgramKeepingSameTitle() {
        when(programRepository.findById(10L))
                .thenReturn(Optional.of(program));

        when(userRepository.findByIdAndRoleIn(eq(1L), anyList()))
                .thenReturn(Optional.of(moderator));

        when(programRepository.existsByTitleAndIdNot(
                programRequest.title(), 10L
        )).thenReturn(false);

        when(programRepository.save(program))
                .thenReturn(program);

        when(mapper.programToResponse(program))
                .thenReturn(expectedProgram);

        ProgramResponse response =
                programService.updateProgram(10L, programRequest, 1L);

        assertEquals(expectedProgram, response);
        verify(programRepository).save(program);

        verify(programRepository).existsByTitleAndIdNot(
                programRequest.title(), 10L
        );
    }

    @Test
    public void testUpdateProgramNotFound() {
        when(programRepository.findById(10L))
                .thenReturn(Optional.empty());

        assertThrows(
                ProgramNotFoundException.class,
                () -> programService.updateProgram(
                        10L, programRequest, 1L
                )
        );

        verify(programRepository, never()).save(any(Program.class));
        verifyNoInteractions(mapper);
    }

    @Test
    public void testUpdateProgramWrongModerator() {
        when(programRepository.findById(10L))
                .thenReturn(Optional.of(program));

        assertThrows(
                AccessDeniedException.class,
                () -> programService.updateProgram(
                        10L, programRequest, 2L
                )
        );

        verify(programRepository, never()).save(any(Program.class));
        verifyNoInteractions(mapper);
    }

    @Test
    public void testUpdateProgramDuplicateTitle() {
        when(programRepository.findById(10L))
                .thenReturn(Optional.of(program));

        when(userRepository.findByIdAndRoleIn(eq(1L), anyList()))
                .thenReturn(Optional.of(moderator));

        when(programRepository.existsByTitleAndIdNot(
                programRequest.title(), 10L
        )).thenReturn(true);

        assertThrows(
                ProgramAlreadyExistsException.class,
                () -> programService.updateProgram(
                        10L, programRequest, 1L
                )
        );

        verify(programRepository, never()).save(any(Program.class));
        verifyNoInteractions(mapper);
    }

    @Test
    public void testUpdateProgramEndBeforeStart() {
        ProgramRequest invalidRequest = new ProgramRequest(
                "Technology Debate",
                Category.DEBATE,
                "Description",
                null,
                startTime,
                startTime.minusSeconds(60)
        );

        when(programRepository.findById(10L))
                .thenReturn(Optional.of(program));

        when(userRepository.findByIdAndRoleIn(eq(1L), anyList()))
                .thenReturn(Optional.of(moderator));

        assertThrows(
                IllegalArgumentException.class,
                () -> programService.updateProgram(
                        10L, invalidRequest, 1L
                )
        );

        verify(programRepository, never()).save(any(Program.class));
        verifyNoInteractions(mapper);
    }

    @Test
    public void testUpdateProgramEndEqualsStart() {
        ProgramRequest invalidRequest = new ProgramRequest(
                "Technology Debate",
                Category.DEBATE,
                "Description",
                null,
                startTime,
                startTime
        );

        when(programRepository.findById(10L))
                .thenReturn(Optional.of(program));

        when(userRepository.findByIdAndRoleIn(eq(1L), anyList()))
                .thenReturn(Optional.of(moderator));

        assertThrows(
                IllegalArgumentException.class,
                () -> programService.updateProgram(
                        10L, invalidRequest, 1L
                )
        );

        verify(programRepository, never()).save(any(Program.class));
        verifyNoInteractions(mapper);
    }

    // DELETE PROGRAM

    @Test
    public void testDeleteProgramSuccess() {
        when(programRepository.findById(10L))
                .thenReturn(Optional.of(program));

        when(userRepository.findByIdAndRoleIn(eq(1L), anyList()))
                .thenReturn(Optional.of(moderator));

        programService.deleteProgram(10L, 1L);

        verify(programRepository).delete(program);
    }

    @Test
    public void testDeleteProgramNotFound() {
        when(programRepository.findById(10L))
                .thenReturn(Optional.empty());

        assertThrows(
                ProgramNotFoundException.class,
                () -> programService.deleteProgram(10L, 1L)
        );

        verify(programRepository, never()).delete(any(Program.class));
    }

    @Test
    public void testDeleteProgramWrongModerator() {
        when(programRepository.findById(10L))
                .thenReturn(Optional.of(program));

        assertThrows(
                AccessDeniedException.class,
                () -> programService.deleteProgram(10L, 2L)
        );

        verify(programRepository, never()).delete(any(Program.class));
    }
}