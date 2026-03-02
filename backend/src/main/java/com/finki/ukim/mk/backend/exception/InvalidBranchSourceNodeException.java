package com.finki.ukim.mk.backend.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.BAD_REQUEST)
public class InvalidBranchSourceNodeException extends RuntimeException {
  public InvalidBranchSourceNodeException(Long nodeId) {
    super("Node with ID: " + nodeId + " cannot be used as a branch source.");
  }
}
