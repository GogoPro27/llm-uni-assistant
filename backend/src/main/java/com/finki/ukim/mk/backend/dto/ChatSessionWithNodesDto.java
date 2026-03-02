package com.finki.ukim.mk.backend.dto;

import com.finki.ukim.mk.backend.database.model.ChatNode;
import com.finki.ukim.mk.backend.database.model.ChatSession;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.OffsetDateTime;
import java.util.List;

@Data
@AllArgsConstructor
public class ChatSessionWithNodesDto {
  private Long sessionId;
  private Long rootSessionId;
  private Long parentSessionId;
  private Long branchFromNodeId;
  private String title;
  private List<ChatNodeDto> nodes;
  private OffsetDateTime updatedAt;

  public static ChatSessionWithNodesDto fromChatSession(ChatSession session, List<ChatNode> nodes) {
    Long rootSessionId = session.getRootSessionId() != null ? session.getRootSessionId() : session.getId();

    return new ChatSessionWithNodesDto(
      session.getId(),
      rootSessionId,
      session.getParentSessionId(),
      session.getBranchFromNodeId(),
      session.getTitle(),
      nodes.stream().map(ChatNodeDto::fromChatNode).toList(),
      session.getUpdatedAt()
    );
  }
}
