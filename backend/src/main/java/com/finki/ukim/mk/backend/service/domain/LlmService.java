package com.finki.ukim.mk.backend.service.domain;

import com.finki.ukim.mk.backend.database.model.ChatNode;
import com.finki.ukim.mk.backend.database.model.ChatSession;

import java.util.List;

public interface LlmService {
  String generateAssistantMessage(ChatSession session, List<ChatNode> transcriptNodes);
}
