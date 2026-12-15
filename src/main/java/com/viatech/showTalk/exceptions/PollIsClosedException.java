package com.viatech.showTalk.exceptions;

public class PollIsClosedException extends RuntimeException {
    public PollIsClosedException(String message) {
        super(message);
    }
}
