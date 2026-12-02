package com.joyfe.flashbid.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.BAD_REQUEST)
public class InvalidOperationException extends FlashBidException {

    public InvalidOperationException(String message) {
        super(message);
    }
}
