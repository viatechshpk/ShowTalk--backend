package com.viatech.showTalk.IntegrationTests;

import com.viatech.showTalk.DTO.CommentRequest;
import org.junit.jupiter.api.Test;
import org.springframework.messaging.converter.MappingJackson2MessageConverter;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;

import java.lang.reflect.Type;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.TimeUnit;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class RealTimeIntegrationTest extends BaseIntegrationTest {

    @Test
    void commentInRealTime() throws Exception {
        // messages are stored in a concurrent queue: accessed by two threads (STOMP write and test read)
        Queue<String> messages = new ConcurrentLinkedQueue<>();
        // create a client, authenticated user
        WebSocketStompClient client = new WebSocketStompClient(new StandardWebSocketClient());
        client.setMessageConverter(new MappingJackson2MessageConverter());
        StompHeaders connectHeaders = new StompHeaders();
        connectHeaders.add("Authorization", "Bearer " + userBToken);

        // connect the client
        StompSession session = client.connectAsync(
                "ws://localhost:" + port + "/ws/websocket",
                new WebSocketHttpHeaders(), connectHeaders, new StompSessionHandlerAdapter() {})
                .get(5, TimeUnit.SECONDS); // waits for 5 seconds

        try {
            // subscribe as client in programs topic to send & receive real-time comment updates
            session.subscribe("/topic/programs/" + programAId + "/comments", new StompFrameHandler() {
                @Override
                public Type getPayloadType(StompHeaders headers) { return Map.class; }

                @Override
                public void handleFrame(StompHeaders headers, Object payload) {
                    messages.add(payload.toString());
                }
            });

            Thread.sleep(500);

            String text = "hello test";
            // send REST request from another user
            given()
                    .header("Authorization", "Bearer " + userAToken)
                    .contentType("application/json")
                    .body(new CommentRequest(text, null))
                    .when()
                    .post("/api/programs/" + programAId + "/comments")
                    .then()
                    .statusCode(201);

            // wait for the message
            long deadline = System.currentTimeMillis() + 5000;
            while (messages.isEmpty() && System.currentTimeMillis() < deadline) {
                Thread.sleep(100);
            }

            // check if the stomp client received the update
            String message = messages.poll();
            assertNotNull(message, "No message from STOMP");
            assertTrue(message.contains("COMMENT_CREATED"), message);
            assertTrue(message.contains(text), message);
        } finally {
            // disconnect and stop the client after the test is done
            // despite whether the test failed or passed
            session.disconnect();
            client.stop();
        }
    }
}
