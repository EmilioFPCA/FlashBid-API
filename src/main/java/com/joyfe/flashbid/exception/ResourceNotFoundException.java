package com.joyfe.flashbid.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.NOT_FOUND)
public class ResourceNotFoundException extends FlashBidException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
