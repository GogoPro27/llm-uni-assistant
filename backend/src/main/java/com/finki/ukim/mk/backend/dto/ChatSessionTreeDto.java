package com.finki.ukim.mk.backend.dto;

import com.finki.ukim.mk.backend.database.model.ChatNode;
import com.finki.ukim.mk.backend.database.model.ChatSession;
import com.finki.ukim.mk.backend.dto.light.ChatSessionLightDto;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class ChatSessionTreeDto {
  private Long rootSessionId;
  private List<ChatSessionLightDto> sessions;
  private List<ChatNodeDto> nodes;

  public static ChatSessionTreeDto fromSessionsAndNodes(Long rootSessionId, List<ChatSession> sessions, List<ChatNode> nodes) {
    return new ChatSessionTreeDto(
      rootSessionId,
      sessions.stream().map(ChatSessionLightDto::fromChatSession).toList(),
      nodes.stream().map(ChatNodeDto::fromChatNode).toList()
    );
  }
}
