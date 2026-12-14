package com.viatech.showTalk.service;

import com.viatech.showTalk.DTO.PollOptionResponse;
import com.viatech.showTalk.DTO.PollRequest;
import com.viatech.showTalk.DTO.PollResponse;
import com.viatech.showTalk.entites.*;
import com.viatech.showTalk.exceptions.*;
import com.viatech.showTalk.realtime.events.PollClosedEvent;
import com.viatech.showTalk.realtime.events.PollCreatedEvent;
import com.viatech.showTalk.repositories.PollRepository;
import com.viatech.showTalk.repositories.ProgramRepository;
import com.viatech.showTalk.repositories.UserRepository;
import com.viatech.showTalk.repositories.VoteRepository;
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

        User creator = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("You need to login first"));

        if (!programRepository.existsByIdAndModerator_Id(programId, userId)) {
            throw new AccessDeniedException("Only the program's moderator can create polls");
        }

        if (program.getStatus() != Status.LIVE) {
            throw new ProgramIsNotLiveException("This program is not live");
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
        PollResponse response = buildResponse(poll, userId);
        publisher.publishEvent(new PollCreatedEvent(programId, response));
        return response;
    }

    @Transactional
    public PollResponse closePoll(Long pollId, Long userId) {
        Poll poll = pollRepository.findById(pollId)
                .orElseThrow(() -> new PollNotFoundException("Poll not found"));

        userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("You need to login first"));

        Long programId = poll.getProgram().getId();
        if (!programRepository.existsByIdAndModerator_Id(programId, userId)) {
            throw new AccessDeniedException("Only the program's moderator can close polls");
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

        // send the closed poll?
        // or you can show only live polls in front
        return buildResponse(updatedPoll, userId);
    }


    //Can you simplified it or change the logic a bit maybe put like a count for PollOption or or maybe another object Like a PollResponse and you could do
    //polloption.get count or response
    private PollResponse buildResponse(Poll poll, Long userId) {
        // count votes for each option from db votes table with query
        List<Object[]> rows = voteRepository.countByOption(poll.getId());
        Map<Long, Long> countsByOption = new HashMap<>();
        for (int j = 0; j < rows.size(); j++) {
            Object[] row = rows.get(j);
            Long optionId = (Long) row[0];
            Long count = (Long) row[1];
            countsByOption.put(optionId, count);
        }

        // check what option this user has voted from db table with query
        Long myOption = voteRepository.findOptionIdByPollAndUser(poll.getId(), userId);
        boolean votedByMe = myOption != null;   //why is this used?

        List<PollOption> options = poll.getOptions();
        // vote counts for each option
        long[] counts = new long[options.size()];
        // total votes
        long total = 0;

        for (int i = 0; i < options.size(); i++) {
            PollOption option = options.get(i);
            Long count = countsByOption.get(option.getId());
            if (count == null) {
                counts[i] = 0L;      // no votes
            } else {
                counts[i] = count;
            }
            total += counts[i];
        }

        // turn the vote counts into percentages
        int[] pct = new int[options.size()];
        if (total > 0) {
            int sum = 0;
            // percentage rounded
            for (int i = 0; i < counts.length - 1; i++) {
                pct[i] = (int) Math.round(100.0 * counts[i] / total);
                sum += pct[i];
            }
            // last option gets what's left so the sum is always 100%
            // no errors because of rounding
            pct[counts.length - 1] = 100 - sum;
        }

        // build the poll options responses
        List<PollOptionResponse> optionResponses = new ArrayList<>();
        for (int i = 0; i < options.size(); i++) {
            // put true only when the user has voted that option
            PollOption option = options.get(i);
            boolean optionVotedByMe = option.getId().equals(myOption);
            optionResponses.add(pollMapper.optionToOptionResponse(options.get(i), counts[i], pct[i], optionVotedByMe));
        }

        // build the full poll response
        return pollMapper.pollToPollResponse(poll, optionResponses);
    }
}
