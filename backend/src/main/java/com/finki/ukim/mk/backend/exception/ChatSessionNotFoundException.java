package com.finki.ukim.mk.backend.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.NOT_FOUND)
public class ChatSessionNotFoundException extends RuntimeException {
  public ChatSessionNotFoundException(Long id) {
    super("Chat session not found with ID: " + id);
  }
}
