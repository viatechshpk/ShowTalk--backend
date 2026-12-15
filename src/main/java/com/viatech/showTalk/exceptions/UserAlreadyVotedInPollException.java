package com.viatech.showTalk.exceptions;

public class UserAlreadyVotedInPollException extends RuntimeException {
    public UserAlreadyVotedInPollException(String message) {
        super(message);
    }
}