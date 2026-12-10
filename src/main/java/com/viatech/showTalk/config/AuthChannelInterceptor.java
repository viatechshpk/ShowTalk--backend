package com.viatech.showTalk.config;

import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class AuthChannelInterceptor implements ChannelInterceptor {

    private final JwtDecoder jwtDecoder;

    public AuthChannelInterceptor(JwtDecoder jwtDecoder) {
        this.jwtDecoder = jwtDecoder;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null) return message;

        StompCommand command = accessor.getCommand();
        if (command == null) return message;

        switch (command) {
            case CONNECT -> handleConnect(accessor);   //And in our case there is no need to do the authentication of the user but will disccus again
            case SEND -> handleSend();                //As we disscused dont need this as messages will via Rest
            default -> {
                // the rest are allowed for everyone
                // SUBSCRIBE needs no handle for the moment
                // because we have only 1 topic & it can be accessed by everyone
            }
        }
        return message;
    }

    private void handleConnect(StompHeaderAccessor accessor) {
        String authHeader = accessor.getFirstNativeHeader("Authorization");

        // no header means anonymous client, cannot check jwt
        if (authHeader == null) {
            return;
        }

        if (!authHeader.startsWith("Bearer ")) {
            throw new MessageDeliveryException("Invalid Authorization header");
        }

        try {
            // remove "Bearer"
            Jwt jwt = jwtDecoder.decode(authHeader.substring(7));
            String principalName = jwt.getSubject();
            // creates tan object for the authenticated user
            JwtAuthenticationToken authentication = new JwtAuthenticationToken(jwt, List.of(), principalName);
            // connects it with the session
            accessor.setUser(authentication);
        } catch (JwtException e) {
            throw new MessageDeliveryException("Invalid JWT");
        }
    }

    private void handleSend() {
        // clients send only using REST
        throw new MessageDeliveryException("Clients cannot send messages");
    }
}