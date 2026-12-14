package com.viatech.showTalk.realtime;

import com.viatech.showTalk.realtime.events.CommentCreatedEvent;
import com.viatech.showTalk.realtime.events.CommentDeletedEvent;
import com.viatech.showTalk.realtime.events.LikeChangedEvent;
import com.viatech.showTalk.realtime.events.RealtimeEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.Instant;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class CommentEventListener {
                                                //Why you need this class when you can do convertAndSend directly in the service layer?
    // this class is used because convertAndSend need to be @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    // the events are published only after commit in db and rollback is possible
    private final SimpMessagingTemplate messaging;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleCommentCreated(CommentCreatedEvent e) {
        send("COMMENT_CREATED", e.programId(), e.comment());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleCommentDeleted(CommentDeletedEvent e) {
        send("COMMENT_DELETED", e.programId(), Map.of("id", e.commentId()));
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleLikeChanged(LikeChangedEvent e) {
        send("LIKE_CHANGED", e.programId(), Map.of("commentId", e.commentId(), "likeCount", e.likeCount()));
    }

    private void send(String type, Long programId, Object payload) {
        messaging.convertAndSend("/topic/programs/" + programId + "/comments",
                new RealtimeEvent<>(type, programId, payload, Instant.now()));
    }
}
