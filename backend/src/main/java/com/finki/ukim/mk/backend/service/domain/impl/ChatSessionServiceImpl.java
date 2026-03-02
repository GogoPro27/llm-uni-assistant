package com.finki.ukim.mk.backend.service.domain.impl;

import com.finki.ukim.mk.backend.database.model.ChatNode;
import com.finki.ukim.mk.backend.database.model.ChatSession;
import com.finki.ukim.mk.backend.database.model.Enrollment;
import com.finki.ukim.mk.backend.database.model.User;
import com.finki.ukim.mk.backend.database.model.enums.ChatNodeStatus;
import com.finki.ukim.mk.backend.database.repository.ChatNodeRepository;
import com.finki.ukim.mk.backend.database.repository.ChatSessionRepository;
import com.finki.ukim.mk.backend.database.repository.EnrollmentRepository;
import com.finki.ukim.mk.backend.exception.ChatNodeNotFoundException;
import com.finki.ukim.mk.backend.exception.ChatSessionHasBranchesException;
import com.finki.ukim.mk.backend.exception.ChatSessionNotFoundException;
import com.finki.ukim.mk.backend.exception.InvalidBranchSourceNodeException;
import com.finki.ukim.mk.backend.exception.UnauthorizedUserException;
import com.finki.ukim.mk.backend.exception.UserNotAssociatedWithSubjectException;
import com.finki.ukim.mk.backend.service.domain.AuthenticationService;
import com.finki.ukim.mk.backend.service.domain.ChatSessionService;
import com.finki.ukim.mk.backend.service.domain.LlmService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ChatSessionServiceImpl implements ChatSessionService {

  private final ChatSessionRepository chatSessionRepository;
  private final ChatNodeRepository chatNodeRepository;
  private final AuthenticationService authenticationService;
  private final EnrollmentRepository enrollmentRepository;
  private final LlmService llmService;

  @Override
  public ChatSession openSession(Long subjectId) {
    User user = authenticationService.getCurrentUser();
    Enrollment enrollment = enrollmentRepository
      .findByUserIdAndSubjectId(user.getId(), subjectId)
      .orElseThrow(() -> new UserNotAssociatedWithSubjectException(subjectId));

    ChatSession chatSession = ChatSession
      .builder()
      .title("")
      .enrollment(enrollment)
      .build();

    chatSession = chatSessionRepository.save(chatSession);
    chatSession.setRootSessionId(chatSession.getId());
    return chatSessionRepository.save(chatSession);
  }

  @Override
  public ChatSession createBranch(Long parentSessionId, Long sourceNodeId) {
    ChatSession parentSession = getSessionById(parentSessionId);
    ChatNode sourceNode = getNodeById(sourceNodeId);

    if (!sourceNode.getSession().getId().equals(parentSessionId) || sourceNode.getStatus() != ChatNodeStatus.completed) {
      throw new InvalidBranchSourceNodeException(sourceNodeId);
    }

    ChatSession branchSession = ChatSession.builder()
      .title("") // todo: set branch name to "branch:..."
      .enrollment(parentSession.getEnrollment())
      .parentSessionId(parentSession.getId())
      .rootSessionId(resolveRootSessionId(parentSession))
      .branchFromNodeId(sourceNodeId)
      .build();

    return chatSessionRepository.save(branchSession);
  }

  @Override
  public ChatSession getSessionById(Long sessionId) {
    User user = authenticationService.getCurrentUser();
    ChatSession session = chatSessionRepository.findById(sessionId)
      .orElseThrow(() -> new ChatSessionNotFoundException(sessionId));

    if (!session.getEnrollment().getUser().getId().equals(user.getId())) {
      throw new UnauthorizedUserException("You do not have access to this chat session.");
    }

    return session;
  }

  @Override
  public List<ChatNode> getResolvedTranscriptBySessionId(Long sessionId) {
    ChatSession session = getSessionById(sessionId);
    return resolveTranscript(session);
  }

  @Override
  public List<ChatNode> getTreeNodesBySessionId(Long sessionId) {
    List<ChatSession> treeSessions = getTreeSessionsBySessionId(sessionId);
    if (treeSessions.isEmpty()) {
      return List.of();
    }

    List<Long> sessionIds = treeSessions.stream().map(ChatSession::getId).toList();
    return chatNodeRepository.findBySession_IdInOrderByCreatedAtAscIdAsc(sessionIds);
  }

  @Override
  public ChatNode sendMessageInSession(Long sessionId, String userMessage) {
    ChatSession session = getSessionById(sessionId);
    ChatNode lastLocalNode = chatNodeRepository.findTopBySession_IdOrderByCreatedAtDescIdDesc(sessionId).orElse(null);

    if (lastLocalNode != null && lastLocalNode.getStatus() == ChatNodeStatus.pending) {
      throw new IllegalStateException("The latest node is still pending. Wait for it to complete before sending another message.");
    }

    boolean isFirstLocalNode = lastLocalNode == null;
    Long parentNodeId = lastLocalNode != null ? lastLocalNode.getId() : session.getBranchFromNodeId();

    ChatNode pendingNode = ChatNode.builder()
      .session(session)
      .parentNodeId(parentNodeId)
      .userMessage(userMessage)
      .status(ChatNodeStatus.pending)
      .build();

    pendingNode = chatNodeRepository.save(pendingNode);

    if (isFirstLocalNode) {
      session.setTitle(buildSessionTitle(userMessage));
    }
    session.setUpdatedAt(OffsetDateTime.now());
    chatSessionRepository.save(session);

    try {
      List<ChatNode> transcriptNodes = resolveTranscriptFromNode(pendingNode);
      String assistantMessage = llmService.generateAssistantMessage(session, transcriptNodes);
      pendingNode.setAssistantMessage(assistantMessage);
      pendingNode.setAssistantCreatedAt(OffsetDateTime.now());
      pendingNode.setStatus(ChatNodeStatus.completed);
    } catch (RuntimeException exception) {
      pendingNode.setStatus(ChatNodeStatus.failed);
      pendingNode.setAssistantMessage(null);
      pendingNode.setAssistantCreatedAt(null);
      chatNodeRepository.save(pendingNode);
      session.setUpdatedAt(OffsetDateTime.now());
      chatSessionRepository.save(session);
      throw exception;
    }

    session.setUpdatedAt(OffsetDateTime.now());
    chatSessionRepository.save(session);
    return chatNodeRepository.save(pendingNode);
  }

  @Override
  public void deleteSession(Long sessionId) {
    ChatSession session = getSessionById(sessionId);

    if (chatSessionRepository.existsByParentSessionId(sessionId)) {
      throw new ChatSessionHasBranchesException(sessionId);
    }

    chatSessionRepository.delete(session);
  }

  @Override
  public List<ChatSession> getSessionsBySubjectId(Long subjectId) {
    User user = authenticationService.getCurrentUser();
    Enrollment enrollment = enrollmentRepository.findByUserIdAndSubjectId(user.getId(), subjectId)
      .orElseThrow(() -> new UserNotAssociatedWithSubjectException(subjectId));

    return chatSessionRepository.findByEnrollment_User_IdAndEnrollment_GroupSubject_IdOrderByUpdatedAtDesc(
      user.getId(),
      enrollment.getGroupSubject().getId()
    );
  }

  @Override
  public List<ChatSession> getTreeSessionsBySessionId(Long sessionId) {
    ChatSession session = getSessionById(sessionId);
    Long rootSessionId = resolveRootSessionId(session);

    List<ChatSession> treeSessions = new ArrayList<>(chatSessionRepository.findByRootSessionIdOrderByCreatedAtAsc(rootSessionId));
    if (treeSessions.stream().noneMatch(chatSession -> chatSession.getId().equals(rootSessionId))) {
      treeSessions.add(getSessionById(rootSessionId));
      treeSessions.sort((left, right) -> left.getCreatedAt().compareTo(right.getCreatedAt()));
    }

    return treeSessions;
  }

  private List<ChatNode> resolveTranscript(ChatSession session) {
    ChatNode tailNode = chatNodeRepository.findTopBySession_IdOrderByCreatedAtDescIdDesc(session.getId())
      .orElseGet(() -> session.getBranchFromNodeId() != null ? getNodeById(session.getBranchFromNodeId()) : null);

    if (tailNode == null) {
      return List.of();
    }

    return resolveTranscriptFromNode(tailNode);
  }

  private List<ChatNode> resolveTranscriptFromNode(ChatNode tailNode) {
    List<ChatNode> transcript = new ArrayList<>();
    ChatNode current = tailNode;

    while (current != null) {
      transcript.add(current);
      current = current.getParentNodeId() == null ? null : getNodeById(current.getParentNodeId());
    }

    Collections.reverse(transcript);
    return transcript;
  }

  private ChatNode getNodeById(Long nodeId) {
    return chatNodeRepository.findById(nodeId)
      .orElseThrow(() -> new ChatNodeNotFoundException(nodeId));
  }

  private Long resolveRootSessionId(ChatSession session) {
    return session.getRootSessionId() != null ? session.getRootSessionId() : session.getId();
  }

  private String buildSessionTitle(String userMessage) {
    return userMessage.length() > 20
      ? userMessage.substring(0, 20) + "..."
      : userMessage;
  }
}
