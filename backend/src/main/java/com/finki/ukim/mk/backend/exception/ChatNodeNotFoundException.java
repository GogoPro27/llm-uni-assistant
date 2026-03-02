package com.finki.ukim.mk.backend.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.NOT_FOUND)
public class ChatNodeNotFoundException extends RuntimeException {
  public ChatNodeNotFoundException(Long nodeId) {
    super("Chat node not found with ID: " + nodeId);
  }
}
