package com.finki.ukim.mk.backend.dto;

import com.finki.ukim.mk.backend.database.model.ChatNode;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.OffsetDateTime;

@Data
@AllArgsConstructor
public class ChatNodeDto {
  private Long nodeId;
  private Long sessionId;
  private Long parentNodeId;
  private String userMessage;
  private String assistantMessage;
  private String status;
  private OffsetDateTime createdAt;
  private OffsetDateTime assistantCreatedAt;

  public static ChatNodeDto fromChatNode(ChatNode node) {
    return new ChatNodeDto(
      node.getId(),
      node.getSession().getId(),
      node.getParentNodeId(),
      node.getUserMessage(),
      node.getAssistantMessage(),
      node.getStatus().name(),
      node.getCreatedAt(),
      node.getAssistantCreatedAt()
    );
  }
}
