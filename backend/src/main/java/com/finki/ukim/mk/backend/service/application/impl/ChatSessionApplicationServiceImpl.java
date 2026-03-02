package com.finki.ukim.mk.backend.service.application.impl;

import com.finki.ukim.mk.backend.database.model.ChatNode;
import com.finki.ukim.mk.backend.database.model.ChatSession;
import com.finki.ukim.mk.backend.dto.ChatNodeDto;
import com.finki.ukim.mk.backend.dto.ChatMessageRequestDto;
import com.finki.ukim.mk.backend.dto.ChatSessionTreeDto;
import com.finki.ukim.mk.backend.dto.ChatSessionWithNodesDto;
import com.finki.ukim.mk.backend.dto.CreateBranchRequestDto;
import com.finki.ukim.mk.backend.dto.light.ChatSessionLightDto;
import com.finki.ukim.mk.backend.service.application.ChatSessionApplicationService;
import com.finki.ukim.mk.backend.service.domain.ChatSessionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ChatSessionApplicationServiceImpl implements ChatSessionApplicationService {
  private final ChatSessionService chatSessionService;

  @Override
  public ChatSessionWithNodesDto openSession(Long subjectId) {
    ChatSession chatSession = chatSessionService.openSession(subjectId);
    return ChatSessionWithNodesDto.fromChatSession(chatSession, List.of());
  }

  @Override
  public ChatSessionWithNodesDto createBranch(Long sessionId, CreateBranchRequestDto request) {
    ChatSession branchSession = chatSessionService.createBranch(sessionId, request.getSourceNodeId());
    List<ChatNode> transcriptNodes = chatSessionService.getResolvedTranscriptBySessionId(branchSession.getId());
    return ChatSessionWithNodesDto.fromChatSession(branchSession, transcriptNodes);
  }

  @Override
  public ChatSessionWithNodesDto getSessionWithNodesById(Long sessionId) {
    ChatSession chatSession = chatSessionService.getSessionById(sessionId);
    List<ChatNode> transcriptNodes = chatSessionService.getResolvedTranscriptBySessionId(sessionId);
    return ChatSessionWithNodesDto.fromChatSession(chatSession, transcriptNodes);
  }

  @Override
  public ChatSessionTreeDto getSessionTree(Long sessionId) {
    ChatSession session = chatSessionService.getSessionById(sessionId);
    List<ChatSession> treeSessions = chatSessionService.getTreeSessionsBySessionId(sessionId);
    List<ChatNode> treeNodes = chatSessionService.getTreeNodesBySessionId(sessionId);

    Long rootSessionId = session.getRootSessionId() != null ? session.getRootSessionId() : session.getId();
    return ChatSessionTreeDto.fromSessionsAndNodes(rootSessionId, treeSessions, treeNodes);
  }

  @Override
  public ChatNodeDto sendMessageInSession(ChatMessageRequestDto message) {
    ChatNode node = chatSessionService.sendMessageInSession(message.getChatSessionId(), message.getMessage());
    return ChatNodeDto.fromChatNode(node);
  }

  @Override
  public void deleteSession(Long sessionId) {
    chatSessionService.deleteSession(sessionId);
  }

  @Override
  public List<ChatSessionLightDto> getSessionsBySubjectId(Long subjectId) {
    return chatSessionService.getSessionsBySubjectId(subjectId).stream()
      .map(ChatSessionLightDto::fromChatSession)
      .toList();
  }
}
