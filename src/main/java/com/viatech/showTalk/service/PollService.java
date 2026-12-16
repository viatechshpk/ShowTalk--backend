package com.viatech.showTalk.service;

import com.viatech.showTalk.DTO.PollOptionResponse;
import com.viatech.showTalk.DTO.PollRequest;
import com.viatech.showTalk.DTO.PollResponse;
import com.viatech.showTalk.DTO.VoteRequest;
import com.viatech.showTalk.entites.*;
import com.viatech.showTalk.exceptions.*;
import com.viatech.showTalk.realtime.events.PollClosedEvent;
import com.viatech.showTalk.realtime.events.PollCreatedEvent;
import com.viatech.showTalk.realtime.events.PollVotedEvent;
import com.viatech.showTalk.repositories.*;
import com.viatech.showTalk.utils.mapper.PollMapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class PollService {

    private final ProgramRepository programRepository;
    private final PollRepository pollRepository;
    private final ApplicationEventPublisher publisher;
    private final UserRepository userRepository;
    private final PollMapper pollMapper;
    private final VoteRepository voteRepository;
    private final PollOptionRepository pollOptionRepository;
        
    @Transactional(readOnly = true)
    public List<PollResponse> getPolls(Long programId, Long userId) {
        if (!programRepository.existsById(programId)) {
            throw new ProgramNotFoundException("Program not found");
        }

        // order asc so that frontend prints oldest-newest without having to reverse
        List<Poll> polls = pollRepository.findByProgram_IdOrderByIdAsc(programId);
        List<PollResponse> responses = new ArrayList<>();
        // build responses for each poll: calculating vote counts, percentages and votedByMe for user
        for (int i = 0; i < polls.size(); i++) {
            responses.add(buildResponse(polls.get(i), userId));
        }
        return responses;
    }

    @Transactional
    public PollResponse createPoll(Long programId, Long userId, @Valid PollRequest request) {
        Program program = programRepository.findById(programId)
                .orElseThrow(() -> new ProgramNotFoundException("Program not found"));

        if (program.getStatus() != Status.LIVE) {
            throw new ProgramIsNotLiveException("This program is not live");
        }

        User creator = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("You need to login first"));

        if (creator.getRole() != Role.ADMIN) {
            if (!programRepository.existsByIdAndModerator_Id(programId, userId)) {
                throw new AccessDeniedException("Only the program's moderator can create polls");
            }
        }

        // create this poll in poll table
        Poll poll = new Poll();
        poll.setProgram(program);
        poll.setQuestion(request.question());
        poll.setClosesAt(request.closesAt());
        poll.setCreatedBy(creator);

        // create these poll options in poll_option table
        List<String> options = request.options();
        for (int i = 0; i < options.size(); i++) {
            PollOption option = new PollOption();
            option.setText(options.get(i));
            option.setPosition(i);
            option.setPoll(poll);
            // set options in poll
            poll.getOptions().add(option);
        }
        pollRepository.save(poll);

        // send a response with 0 votes
        List<PollOptionResponse> optionResponses = new ArrayList<>();
        for (PollOption option : poll.getOptions()) {
            optionResponses.add(pollMapper.optionToOptionResponse(option, 0L, 0, false));
        }
        PollResponse response = pollMapper.pollToPollResponse(poll, optionResponses);
        publisher.publishEvent(new PollCreatedEvent(programId, response));
        return response;
    }

    @Transactional
    public PollResponse closePoll(Long pollId, Long userId) {
        Poll poll = pollRepository.findById(pollId)
                .orElseThrow(() -> new PollNotFoundException("Poll not found"));

        User creator = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("You need to login first"));

        Long programId = poll.getProgram().getId();
        if (creator.getRole() != Role.ADMIN) {
            if (!programRepository.existsByIdAndModerator_Id(programId, userId)) {
                throw new AccessDeniedException("Only the program's moderator can close polls");
            }
        }

        // update closedAt row in db table
        Instant now = Instant.now();
        int updatedRow = pollRepository.closeIfOpen(pollId, now);

        if (updatedRow == 1) {
            publisher.publishEvent(new PollClosedEvent(programId, pollId, now));
        }

        // get the updated poll from the db
        Poll updatedPoll = pollRepository.findById(pollId)
                .orElseThrow(() -> new PollNotFoundException("Poll not found"));

        // send the closed poll
        return buildResponse(updatedPoll, userId);
    }

    @Transactional
    public PollResponse voteOnPoll(Long pollId, Long userId, @Valid VoteRequest request) {
        Poll poll = pollRepository.findById(pollId)
                .orElseThrow(() -> new PollNotFoundException("Poll not found"));

        User creator = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("You need to login first"));

        if (poll.getClosedAt() != null) {
            throw new PollIsClosedException("This poll is closed");
        }

        PollOption option = pollOptionRepository
                .findByIdAndPollId(request.optionId(), pollId)
                .orElseThrow(() -> new OptionNotFoundInPollException("Option not found in this poll"));

        if (voteRepository.existsByPollIdAndUserId(pollId, userId)) {
            throw new UserAlreadyVotedInPollException("You have already voted in this poll");
        }

        // create this vote in vote table
        Vote vote = new Vote();
        vote.setPoll(poll);
        vote.setOption(option);
        vote.setUser(creator);
        vote.setCreatedAt(Instant.now());
        voteRepository.save(vote);

        Long programId = poll.getProgram().getId();

        PollResponse response = buildResponse(poll, userId);
        publisher.publishEvent(new PollVotedEvent(programId, response));
        return response;
    }

    // Counts come from one aggregate query, not one query per option. -> is a requirement, that's why i didn't put like count in PollOption entity
    // as for PollResponse, i am building it here and populating with like count and other data (pct, votedByMe)

    // i simplified the loops, used stream
    private PollResponse buildResponse(Poll poll, Long userId) {
        // count votes for each option from db votes table with query
        Map<Long, Long> countsByOption = new HashMap<>();

        for (Object[] row : voteRepository.countByOption(poll.getId())) {
            // select v.option.id, count(v)
            countsByOption.put((Long) row[0], (Long) row[1]);
        }

        // check what option this user has voted from db table with query
        Long myOption = voteRepository.findOptionIdByPollAndUser(poll.getId(), userId);

        // vote counts for poll
        long total = countsByOption.values().stream().mapToLong(Long::longValue).sum();

        List<PollOption> options = poll.getOptions();
        List<PollOptionResponse> optionResponses = new ArrayList<>();
        int sum = 0;

        for (int i = 0; i < options.size(); i++) {
            PollOption option = options.get(i);
            long count = countsByOption.getOrDefault(option.getId(), 0L);

            // turn the vote counts into percentages
            int pct;
            if (total == 0) {
                pct = 0;
            } else if (i == options.size() - 1) {
                pct = 100 - sum;
            } else {
                // percentage rounded
                pct = (int) Math.round(100.0 * count / total);
            }
            // last option gets what's left so the sum is always 100%
            // no errors because of rounding
            sum += pct;

            // put true only when the user has voted that option
            boolean votedByMe = option.getId().equals(myOption);
            // build the poll options responses
            optionResponses.add(pollMapper.optionToOptionResponse(option, count, pct, votedByMe));
        }
        // build the full poll response
        return pollMapper.pollToPollResponse(poll, optionResponses);
    }
}
