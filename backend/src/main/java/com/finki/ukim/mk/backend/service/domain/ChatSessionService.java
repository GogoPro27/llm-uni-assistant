package com.finki.ukim.mk.backend.service.domain;

import com.finki.ukim.mk.backend.database.model.ChatNode;
import com.finki.ukim.mk.backend.database.model.ChatSession;

import java.util.List;

public interface ChatSessionService {
  ChatSession openSession(Long subjectId);
  ChatSession createBranch(Long parentSessionId, Long sourceNodeId);
  ChatSession getSessionById(Long sessionId);
  List<ChatNode> getResolvedTranscriptBySessionId(Long sessionId);
  List<ChatNode> getTreeNodesBySessionId(Long sessionId);
  ChatNode sendMessageInSession(Long sessionId, String userMessage);
  void deleteSession(Long sessionId);
  List<ChatSession> getSessionsBySubjectId(Long subjectId);
  List<ChatSession> getTreeSessionsBySessionId(Long sessionId);
}
