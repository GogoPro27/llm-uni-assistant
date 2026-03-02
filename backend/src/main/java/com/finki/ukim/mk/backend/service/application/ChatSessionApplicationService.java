package com.finki.ukim.mk.backend.service.application;

import com.finki.ukim.mk.backend.dto.ChatNodeDto;
import com.finki.ukim.mk.backend.dto.ChatSessionTreeDto;
import com.finki.ukim.mk.backend.dto.ChatSessionWithNodesDto;
import com.finki.ukim.mk.backend.dto.CreateBranchRequestDto;
import com.finki.ukim.mk.backend.dto.ChatMessageRequestDto;
import com.finki.ukim.mk.backend.dto.light.ChatSessionLightDto;

import java.util.List;

public interface ChatSessionApplicationService {
  ChatSessionWithNodesDto openSession(Long subjectId);
  ChatSessionWithNodesDto createBranch(Long sessionId, CreateBranchRequestDto request);
  ChatSessionWithNodesDto getSessionWithNodesById(Long sessionId);
  ChatSessionTreeDto getSessionTree(Long sessionId);
  ChatNodeDto sendMessageInSession(ChatMessageRequestDto message);
  void deleteSession(Long sessionId);
  List<ChatSessionLightDto> getSessionsBySubjectId(Long subjectId);
}
