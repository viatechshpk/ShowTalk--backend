package com.viatech.showTalk.service;

import com.viatech.showTalk.DTO.*;
import com.viatech.showTalk.entites.*;
import com.viatech.showTalk.exceptions.*;
import com.viatech.showTalk.realtime.events.PollClosedEvent;
import com.viatech.showTalk.realtime.events.PollCreatedEvent;
import com.viatech.showTalk.realtime.events.PollVotedEvent;
import com.viatech.showTalk.repositories.*;
import com.viatech.showTalk.utils.mapper.PollMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class PollServiceTest {

    @Mock
    PollRepository pollRepository;
    @Mock
    ProgramRepository programRepository;
    @Mock
    UserRepository userRepository;
    @Mock
    PollMapper pollMapper;
    @Mock
    VoteRepository voteRepository;
    @Mock
    PollOptionRepository pollOptionRepository;
    @Mock
    ApplicationEventPublisher publisher;

    @InjectMocks
    PollService pollService;

    private Poll poll;
    private Program program;
    private User author;
    private PollRequest request;
    private PollResponse expected;
    private Instant startTime;
    private Instant endTime;
    private Instant closesAt;
    private PollOption optionA;
    private PollOption optionB;
    private PollOptionResponse optionResponseA;
    private PollOptionResponse optionResponseB;
    private VoteRequest voteRequest;

    @BeforeEach
    public void setUp() {
        // Keep the program live regardless of the day these tests run.
        Instant now = Instant.now();
        startTime = now.minusSeconds(3600);
        endTime = now.plusSeconds(3600);

        // keep the poll opened
        closesAt = now.plusSeconds(3600);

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

        poll = new Poll();
        poll.setId(100L);
        poll.setProgram(program);
        poll.setQuestion("Who will win tonight?");
        poll.setClosesAt(closesAt);
        poll.setCreatedBy(moderator);

        optionA = new PollOption();
        optionA.setId(1000L);
        optionA.setText("Option A");
        optionA.setPosition(0);
        optionA.setPoll(poll);

        optionB = new PollOption();
        optionB.setId(1001L);
        optionB.setText("Option B");
        optionB.setPosition(1);
        optionB.setPoll(poll);

        poll.getOptions().add(optionA);
        poll.getOptions().add(optionB);

        optionResponseA = new PollOptionResponse(1000L, "Option A", 0, 3L, 75, true);
        optionResponseB = new PollOptionResponse(1001L, "Option B", 1, 1L, 25, false);

        request = new PollRequest("Who will win tonight?",
                List.of("Option A", "Option B"), closesAt);

        expected = new PollResponse(100L, 10L, "Who will win tonight?", closesAt, null,
                List.of(optionResponseA, optionResponseB));

        voteRequest = new VoteRequest(1000L);
    }

    // CREATE POLL
    @Test
    public void tc01_CreatePoll_Success() {
        when(programRepository.findById(10L)).thenReturn(Optional.of(program));
        when(userRepository.findById(1L)).thenReturn(Optional.of(author));
        when(programRepository.existsByIdAndModerator_Id(10L, 1L)).thenReturn(true);
        when(pollMapper.optionToOptionResponse(any(PollOption.class), eq(0L), eq(0), eq(false)))
                .thenReturn(optionResponseA, optionResponseB);
        when(pollMapper.pollToPollResponse(any(Poll.class), anyList())).thenReturn(expected);

        PollResponse response = pollService.createPoll(10L, 1L, request);

        assertEquals(expected, response);

        ArgumentCaptor<Poll> captor = ArgumentCaptor.forClass(Poll.class);
        verify(pollRepository).save(captor.capture());
        Poll saved = captor.getValue();

        assertEquals(request.question(), saved.getQuestion());
        assertEquals(request.closesAt(), saved.getClosesAt());
        assertNull(saved.getClosedAt());
        assertSame(author, saved.getCreatedBy());
        assertSame(program, saved.getProgram());
        assertEquals(2, saved.getOptions().size());
        assertEquals("Option A", saved.getOptions().get(0).getText());
        assertEquals("Option B", saved.getOptions().get(1).getText());

        verify(pollMapper).pollToPollResponse(eq(saved), anyList());
        verify(publisher).publishEvent(any(PollCreatedEvent.class));
    }

    @Test
    public void tc02_CreatePoll_ProgramNotFound() {
        when(programRepository.findById(10L)).thenReturn(Optional.empty());

        assertThrows(ProgramNotFoundException.class,
                () -> pollService.createPoll(10L, 1L, request));

        verifyNoInteractions(userRepository, pollRepository, pollMapper, publisher);
    }

    @Test
    public void tc03_CreatePoll_UpcomingProgram() {
        program.setStartTime(Instant.now().plusSeconds(3600));
        program.setEndTime(Instant.now().plusSeconds(7200));
        when(programRepository.findById(10L)).thenReturn(Optional.of(program));

        assertThrows(ProgramIsNotLiveException.class,
                () -> pollService.createPoll(10L, 1L, request));

        verifyNoInteractions(userRepository, pollRepository, pollMapper, publisher);
    }

    @Test
    public void tc04_CreatePoll_ArchivedProgram() {
        program.setStartTime(Instant.now().minusSeconds(7200));
        program.setEndTime(Instant.now().minusSeconds(3600));
        when(programRepository.findById(10L)).thenReturn(Optional.of(program));

        assertThrows(ProgramIsNotLiveException.class,
                () -> pollService.createPoll(10L, 1L, request));

        verifyNoInteractions(userRepository, pollRepository, pollMapper, publisher);
    }

    @Test
    public void tc05_CreatePoll_UserNotFound() {
        when(programRepository.findById(10L)).thenReturn(Optional.of(program));
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class,
                () -> pollService.createPoll(10L, 1L, request));

        verifyNoInteractions(pollRepository, pollMapper, publisher);
    }

    @Test
    public void tc06_CreatePoll_UserIsNotModerator() {
        when(programRepository.findById(10L)).thenReturn(Optional.of(program));
        when(userRepository.findById(1L)).thenReturn(Optional.of(author));
        when(programRepository.existsByIdAndModerator_Id(10L, 1L)).thenReturn(false);

        assertThrows(AccessDeniedException.class,
                () -> pollService.createPoll(10L, 1L, request));

        verifyNoInteractions(pollRepository, pollMapper, publisher);
    }

    @Test
    public void tc07_CreatePoll_ModeratorOfAnotherProgram() {
        author.setRole(Role.MODERATOR);
        when(programRepository.findById(10L)).thenReturn(Optional.of(program));
        when(userRepository.findById(1L)).thenReturn(Optional.of(author));
        when(programRepository.existsByIdAndModerator_Id(10L, 1L)).thenReturn(false);

        assertThrows(AccessDeniedException.class,
                () -> pollService.createPoll(10L, 1L, request));

        verify(programRepository).existsByIdAndModerator_Id(10L, 1L);
        verifyNoInteractions(pollRepository, pollMapper, publisher);
    }

    // GET POLLS
    @Test
    public void tc08_GetPolls_Success() {
        when(programRepository.existsById(10L)).thenReturn(true);
        when(pollRepository.findByProgram_IdOrderByIdAsc(10L)).thenReturn(List.of(poll));
        when(voteRepository.countByOption(100L))
                .thenReturn(List.<Object[]>of(new Object[]{1000L, 3L}, new Object[]{1001L, 1L}));
        when(voteRepository.findOptionIdByPollAndUser(100L, 1L)).thenReturn(1000L);
        when(pollMapper.optionToOptionResponse(optionA, 3L, 75, true)).thenReturn(optionResponseA);
        when(pollMapper.optionToOptionResponse(optionB, 1L, 25, false)).thenReturn(optionResponseB);
        when(pollMapper.pollToPollResponse(poll, List.of(optionResponseA, optionResponseB))).thenReturn(expected);

        List<PollResponse> response = pollService.getPolls(10L, 1L);
        assertEquals(List.of(expected), response);
    }

    @Test
    public void tc09_GetPolls_NoVotes() {
        PollOptionResponse zeroA = new PollOptionResponse(1000L, "Option A", 0, 0L, 0, false);
        PollOptionResponse zeroB = new PollOptionResponse(1001L, "Option B", 1, 0L, 0, false);
        PollResponse expectedNoVotes = new PollResponse(100L, 10L, "Who will win tonight?",
                closesAt, null, List.of(zeroA, zeroB));

        when(programRepository.existsById(10L)).thenReturn(true);
        when(pollRepository.findByProgram_IdOrderByIdAsc(10L)).thenReturn(List.of(poll));
        when(voteRepository.countByOption(100L)).thenReturn(List.of());
        when(voteRepository.findOptionIdByPollAndUser(100L, 1L)).thenReturn(null);
        when(pollMapper.optionToOptionResponse(optionA, 0L, 0, false)).thenReturn(zeroA);
        when(pollMapper.optionToOptionResponse(optionB, 0L, 0, false)).thenReturn(zeroB);
        when(pollMapper.pollToPollResponse(poll, List.of(zeroA, zeroB))).thenReturn(expectedNoVotes);

        List<PollResponse> response = pollService.getPolls(10L, 1L);
        assertEquals(List.of(expectedNoVotes), response);
    }

    @Test
    public void tc10_GetPolls_Percentage() {
        PollOptionResponse a = new PollOptionResponse(1000L, "Option A", 0, 1L, 33, false);
        PollOptionResponse b = new PollOptionResponse(1001L, "Option B", 1, 2L, 67, false);

        when(programRepository.existsById(10L)).thenReturn(true);
        when(pollRepository.findByProgram_IdOrderByIdAsc(10L)).thenReturn(List.of(poll));
        when(voteRepository.countByOption(100L))
                .thenReturn(List.<Object[]>of(new Object[]{1000L, 1L}, new Object[]{1001L, 2L}));
        when(voteRepository.findOptionIdByPollAndUser(100L, 1L)).thenReturn(null);
        when(pollMapper.optionToOptionResponse(optionA, 1L, 33, false)).thenReturn(a);
        when(pollMapper.optionToOptionResponse(optionB, 2L, 67, false)).thenReturn(b);
        when(pollMapper.pollToPollResponse(poll, List.of(a, b))).thenReturn(expected);

        List<PollResponse> response = pollService.getPolls(10L, 1L);

        assertEquals(List.of(expected), response);
    }

    @Test
    public void tc11_GetPolls_Empty() {
        when(programRepository.existsById(10L)).thenReturn(true);
        when(pollRepository.findByProgram_IdOrderByIdAsc(10L)).thenReturn(List.of());

        List<PollResponse> response = pollService.getPolls(10L, 1L);

        assertTrue(response.isEmpty());
        verifyNoInteractions(voteRepository, pollMapper);
    }

    @Test
    public void tc12_GetPolls_ProgramNotFound() {
        when(programRepository.existsById(10L)).thenReturn(false);

        assertThrows(ProgramNotFoundException.class,
                () -> pollService.getPolls(10L, 1L));

        verifyNoInteractions(pollRepository, voteRepository, pollMapper);
    }

    // CLOSE POLL
    @Test
    public void tc13_ClosePoll_Success() {
        when(pollRepository.findById(100L)).thenReturn(Optional.of(poll));
        when(userRepository.findById(1L)).thenReturn(Optional.of(author));
        when(programRepository.existsByIdAndModerator_Id(10L, 1L)).thenReturn(true);
        when(pollRepository.closeIfOpen(eq(100L), any(Instant.class))).thenReturn(1);
        when(voteRepository.countByOption(100L))
                .thenReturn(List.<Object[]>of(new Object[]{1000L, 3L}, new Object[]{1001L, 1L}));
        when(voteRepository.findOptionIdByPollAndUser(100L, 1L)).thenReturn(1000L);
        when(pollMapper.optionToOptionResponse(optionA, 3L, 75, true)).thenReturn(optionResponseA);
        when(pollMapper.optionToOptionResponse(optionB, 1L, 25, false)).thenReturn(optionResponseB);
        when(pollMapper.pollToPollResponse(poll, List.of(optionResponseA, optionResponseB))).thenReturn(expected);

        PollResponse response = pollService.closePoll(100L, 1L);

        assertEquals(expected, response);
        verify(pollRepository).closeIfOpen(eq(100L), any(Instant.class));
        verify(publisher).publishEvent(any(PollClosedEvent.class));
    }

    @Test
    public void tc14_ClosePoll_AlreadyClosed() {
        when(pollRepository.findById(100L)).thenReturn(Optional.of(poll));
        when(userRepository.findById(1L)).thenReturn(Optional.of(author));
        when(programRepository.existsByIdAndModerator_Id(10L, 1L)).thenReturn(true);
        when(pollRepository.closeIfOpen(eq(100L), any(Instant.class))).thenReturn(0);
        when(voteRepository.countByOption(100L))
                .thenReturn(List.<Object[]>of(new Object[]{1000L, 3L}, new Object[]{1001L, 1L}));
        when(voteRepository.findOptionIdByPollAndUser(100L, 1L)).thenReturn(1000L);
        when(pollMapper.optionToOptionResponse(optionA, 3L, 75, true)).thenReturn(optionResponseA);
        when(pollMapper.optionToOptionResponse(optionB, 1L, 25, false)).thenReturn(optionResponseB);
        when(pollMapper.pollToPollResponse(poll, List.of(optionResponseA, optionResponseB))).thenReturn(expected);

        PollResponse response = pollService.closePoll(100L, 1L);

        assertEquals(expected, response);
        verifyNoInteractions(publisher);
    }

    @Test
    public void tc15_ClosePoll_NotFound() {
        when(pollRepository.findById(100L)).thenReturn(Optional.empty());

        assertThrows(PollNotFoundException.class,
                () -> pollService.closePoll(100L, 1L));

        verifyNoInteractions(userRepository, voteRepository, pollMapper, publisher);
    }

    @Test
    public void tc16_ClosePoll_UserNotFound() {
        when(pollRepository.findById(100L)).thenReturn(Optional.of(poll));
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class,
                () -> pollService.closePoll(100L, 1L));

        verify(pollRepository, never()).closeIfOpen(anyLong(), any());
        verifyNoInteractions(pollMapper, publisher);
    }

    @Test
    public void tc17_ClosePoll_UserIsNotModerator() {
        when(pollRepository.findById(100L)).thenReturn(Optional.of(poll));
        when(userRepository.findById(1L)).thenReturn(Optional.of(author));
        when(programRepository.existsByIdAndModerator_Id(10L, 1L)).thenReturn(false);

        assertThrows(AccessDeniedException.class,
                () -> pollService.closePoll(100L, 1L));

        verify(pollRepository, never()).closeIfOpen(anyLong(), any(Instant.class));
        verifyNoInteractions(pollMapper, publisher);
    }

    @Test
    public void tc18_ClosePoll_ModeratorOfAnotherProgram() {
        author.setRole(Role.MODERATOR);
        when(pollRepository.findById(100L)).thenReturn(Optional.of(poll));
        when(userRepository.findById(1L)).thenReturn(Optional.of(author));
        when(programRepository.existsByIdAndModerator_Id(10L, 1L)).thenReturn(false);

        assertThrows(AccessDeniedException.class,
                () -> pollService.closePoll(100L, 1L));

        verify(programRepository).existsByIdAndModerator_Id(10L, 1L);
        verify(pollRepository, never()).closeIfOpen(anyLong(), any(Instant.class));
        verifyNoInteractions(pollMapper, publisher);
    }

    // VOTE ON POLL
    @Test
    public void tc19_VoteOnPoll_Success() {
        when(pollRepository.findById(100L)).thenReturn(Optional.of(poll));
        when(userRepository.findById(1L)).thenReturn(Optional.of(author));
        when(pollOptionRepository.findByIdAndPollId(1000L, 100L)).thenReturn(Optional.of(optionA));
        when(voteRepository.existsByPollIdAndUserId(100L, 1L)).thenReturn(false);
        when(voteRepository.countByOption(100L))
                .thenReturn(List.<Object[]>of(new Object[]{1000L, 3L}, new Object[]{1001L, 1L}));
        when(voteRepository.findOptionIdByPollAndUser(100L, 1L)).thenReturn(1000L);
        when(pollMapper.optionToOptionResponse(optionA, 3L, 75, true)).thenReturn(optionResponseA);
        when(pollMapper.optionToOptionResponse(optionB, 1L, 25, false)).thenReturn(optionResponseB);
        when(pollMapper.pollToPollResponse(poll, List.of(optionResponseA, optionResponseB))).thenReturn(expected);

        Instant before = Instant.now();
        PollResponse response = pollService.voteOnPoll(100L, 1L, voteRequest);
        Instant after = Instant.now();

        assertEquals(expected, response);

        ArgumentCaptor<Vote> captor = ArgumentCaptor.forClass(Vote.class);
        verify(voteRepository).save(captor.capture());
        Vote saved = captor.getValue();

        assertSame(poll, saved.getPoll());
        assertSame(optionA, saved.getOption());
        assertSame(author, saved.getUser());
        assertNotNull(saved.getCreatedAt());
        assertFalse(saved.getCreatedAt().isBefore(before));
        assertFalse(saved.getCreatedAt().isAfter(after));

        verify(publisher).publishEvent(any(PollVotedEvent.class));
    }

    @Test
    public void tc20_VoteOnPoll_NotFound() {
        when(pollRepository.findById(100L)).thenReturn(Optional.empty());

        assertThrows(PollNotFoundException.class,
                () -> pollService.voteOnPoll(100L, 1L, voteRequest));

        verifyNoInteractions(userRepository, pollOptionRepository, voteRepository, publisher);
    }

    @Test
    public void tc21_VoteOnPoll_UserNotFound() {
        when(pollRepository.findById(100L)).thenReturn(Optional.of(poll));
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class,
                () -> pollService.voteOnPoll(100L, 1L, voteRequest));

        verifyNoInteractions(pollOptionRepository, voteRepository, publisher);
    }

    @Test
    public void tc22_VoteOnPoll_Closed() {
        poll.setClosedAt(Instant.now().minusSeconds(60));
        when(pollRepository.findById(100L)).thenReturn(Optional.of(poll));
        when(userRepository.findById(1L)).thenReturn(Optional.of(author));

        assertThrows(PollIsClosedException.class,
                () -> pollService.voteOnPoll(100L, 1L, voteRequest));

        verifyNoInteractions(pollOptionRepository, voteRepository, publisher);
    }

    @Test
    public void tc23_VoteOnPoll_OptionNotInPoll() {
        when(pollRepository.findById(100L)).thenReturn(Optional.of(poll));
        when(userRepository.findById(1L)).thenReturn(Optional.of(author));
        when(pollOptionRepository.findByIdAndPollId(1000L, 100L)).thenReturn(Optional.empty());

        assertThrows(OptionNotFoundInPollException.class,
                () -> pollService.voteOnPoll(100L, 1L, voteRequest));

        verifyNoInteractions(voteRepository, publisher);
    }

    @Test
    public void tc24_VoteOnPoll_AlreadyVoted() {
        when(pollRepository.findById(100L)).thenReturn(Optional.of(poll));
        when(userRepository.findById(1L)).thenReturn(Optional.of(author));
        when(pollOptionRepository.findByIdAndPollId(1000L, 100L)).thenReturn(Optional.of(optionA));
        when(voteRepository.existsByPollIdAndUserId(100L, 1L)).thenReturn(true);

        assertThrows(UserAlreadyVotedInPollException.class,
                () -> pollService.voteOnPoll(100L, 1L, voteRequest));

        verify(voteRepository, never()).save(any());
        verifyNoInteractions(pollMapper, publisher);
    }
}
