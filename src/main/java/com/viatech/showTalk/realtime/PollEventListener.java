package com.viatech.showTalk.realtime;

import com.viatech.showTalk.realtime.events.PollVotedEvent;
import com.viatech.showTalk.realtime.events.RealtimeEvent;
import com.viatech.showTalk.realtime.events.PollClosedEvent;
import com.viatech.showTalk.realtime.events.PollCreatedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.Instant;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class PollEventListener {

    private final SimpMessagingTemplate messaging;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handlePollCreated(PollCreatedEvent e) {
        send("POLL_CREATED", e.programId(), e.poll());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handlePollClosed(PollClosedEvent e) {
        send("POLL_CLOSED", e.programId(), Map.of("pollId", e.pollId(), "closedAt", e.closedAt()));
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handlePollVoted(PollVotedEvent e) {
        send("POLL_VOTED", e.programId(), e.poll());
    }

    private void send(String type, Long programId, Object payload) {
        messaging.convertAndSend("/topic/programs/" + programId + "/polls",
                new RealtimeEvent<>(type, programId, payload, Instant.now()));
    }
}