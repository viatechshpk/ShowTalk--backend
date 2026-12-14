package com.viatech.showTalk.service;

import com.viatech.showTalk.realtime.events.PollClosedEvent;
import com.viatech.showTalk.repositories.PollRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Component
@RequiredArgsConstructor
public class PollCloseJob {

    private final PollRepository pollRepository;
    private final ApplicationEventPublisher publisher;

    // runs every 30s
    @Scheduled(fixedDelay = 30_000)
    @Transactional
    public void closeExpiredPolls() {
        Instant now = Instant.now();
        List<Object[]> rows = pollRepository.findExpiredOpenPolls(now);

        for (int i = 0; i < rows.size(); i++) {
            Object[] row = rows.get(i);
            // select p.id, p.program.id
            Long pollId = (Long) row[0];
            Long programId = (Long) row[1];

            // update the db and send a POLL_CLOSED event
            int updatedRow = pollRepository.closeIfOpen(pollId, now);
            // only if the db table was updated publish teh event
            if (updatedRow == 1) {
                publisher.publishEvent(new PollClosedEvent(programId, pollId, now));
            }
        }
    }
}