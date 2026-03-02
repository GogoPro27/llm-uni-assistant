package com.finki.ukim.mk.backend.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.CONFLICT)
public class ChatSessionHasBranchesException extends RuntimeException {
  public ChatSessionHasBranchesException(Long sessionId) {
    super("Chat session with ID: " + sessionId + " has child branches and cannot be deleted.");
  }
}
