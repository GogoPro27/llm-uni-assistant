package com.finki.ukim.mk.backend.controller.application;

import com.finki.ukim.mk.backend.dto.ChatNodeDto;
import com.finki.ukim.mk.backend.dto.ChatMessageRequestDto;
import com.finki.ukim.mk.backend.dto.ChatSessionTreeDto;
import com.finki.ukim.mk.backend.dto.ChatSessionWithNodesDto;
import com.finki.ukim.mk.backend.dto.CreateBranchRequestDto;
import com.finki.ukim.mk.backend.dto.light.ChatSessionLightDto;
import com.finki.ukim.mk.backend.service.application.ChatSessionApplicationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Handles chat session lifecycle and messaging endpoints.
 */
@RestController
@RequestMapping("/api/chat-sessions")
@RequiredArgsConstructor
@Validated
public class ChatSessionController {

  private final ChatSessionApplicationService chatSessionApplicationService;

  /**
   * Opens a new chat session for a subject.
   */
  @PostMapping("/subjects/{subjectId}/open")
  public ResponseEntity<ChatSessionWithNodesDto> openSession(
    @PathVariable("subjectId") @NotNull @Positive Long subjectId) {
    ChatSessionWithNodesDto session = chatSessionApplicationService.openSession(subjectId);
    return ResponseEntity.status(HttpStatus.CREATED).body(session);
  }

  /**
   * Creates a new branch from an existing session.
   */
  @PostMapping("/{sessionId}/branches")
  public ResponseEntity<ChatSessionWithNodesDto> createBranch(
    @PathVariable("sessionId") @NotNull @Positive Long sessionId,
    @RequestBody @Valid CreateBranchRequestDto request) {
    ChatSessionWithNodesDto branch = chatSessionApplicationService.createBranch(sessionId, request);
    return ResponseEntity.status(HttpStatus.CREATED).body(branch);
  }

  /**
   * Returns a chat session with its nodes.
   */
  @GetMapping("/{sessionId}")
  public ResponseEntity<ChatSessionWithNodesDto> getSession(
    @PathVariable("sessionId") @NotNull @Positive Long sessionId) {
    return ResponseEntity.ok(chatSessionApplicationService.getSessionWithNodesById(sessionId));
  }

  /**
   * Returns the tree representation of a chat session.
   */
  @GetMapping("/{sessionId}/tree")
  public ResponseEntity<ChatSessionTreeDto> getSessionTree(
    @PathVariable("sessionId") @NotNull @Positive Long sessionId) {
    return ResponseEntity.ok(chatSessionApplicationService.getSessionTree(sessionId));
  }

  /**
   * Sends a message and creates the next chat node.
   */
  @PostMapping({"/messages", "/nodes"})
  public ResponseEntity<ChatNodeDto> sendMessage(@RequestBody @Valid ChatMessageRequestDto message) {
    ChatNodeDto created = chatSessionApplicationService.sendMessageInSession(message);
    return ResponseEntity.status(HttpStatus.CREATED).body(created);
  }

  /**
   * Deletes a chat session by id.
   */
  @DeleteMapping("/{sessionId}")
  public ResponseEntity<Void> deleteSession(
    @PathVariable("sessionId") @NotNull @Positive Long sessionId) {
    chatSessionApplicationService.deleteSession(sessionId);
    return ResponseEntity.noContent().build();
  }

  /**
   * Lists chat sessions for a subject.
   */
  @GetMapping("/subjects/{subjectId}")
  public ResponseEntity<List<ChatSessionLightDto>> getSessionsBySubjectId(
    @PathVariable("subjectId") @NotNull @Positive Long subjectId) {
    List<ChatSessionLightDto> sessions = chatSessionApplicationService.getSessionsBySubjectId(subjectId);
    return ResponseEntity.ok(sessions);
  }
}
