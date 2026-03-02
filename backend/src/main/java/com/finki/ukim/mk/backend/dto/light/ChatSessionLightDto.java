package com.finki.ukim.mk.backend.dto.light;

import com.finki.ukim.mk.backend.database.model.ChatSession;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.OffsetDateTime;

@Data
@AllArgsConstructor
public class ChatSessionLightDto {
  private Long id;
  private Long rootSessionId;
  private Long parentSessionId;
  private Long branchFromNodeId;
  private String title;
  private OffsetDateTime updatedAt;

  public static ChatSessionLightDto fromChatSession(ChatSession chatSession) {
    Long rootSessionId = chatSession.getRootSessionId() != null ? chatSession.getRootSessionId() : chatSession.getId();

    return new ChatSessionLightDto(
      chatSession.getId(),
      rootSessionId,
      chatSession.getParentSessionId(),
      chatSession.getBranchFromNodeId(),
      chatSession.getTitle(),
      chatSession.getUpdatedAt());
  }
}
