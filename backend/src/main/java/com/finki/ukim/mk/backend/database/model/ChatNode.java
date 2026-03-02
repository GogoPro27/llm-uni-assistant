package com.finki.ukim.mk.backend.database.model;

import com.finki.ukim.mk.backend.database.model.enums.ChatNodeStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.time.OffsetDateTime;

@Entity
@Table(name = "chat_nodes")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(exclude = {"session"})
@ToString(exclude = {"session"})
public class ChatNode {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "node_id")
  private Long id;

  @ManyToOne
  @JoinColumn(name = "session_id", nullable = false)
  private ChatSession session;

  @Column(name = "parent_node_id")
  private Long parentNodeId;

  @Column(name = "user_message", nullable = false)
  private String userMessage;

  @Column(name = "assistant_message")
  private String assistantMessage;

  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false, columnDefinition = "chat_node_status")
  private ChatNodeStatus status;

  @Column(name = "created_at", updatable = false)
  private OffsetDateTime createdAt;

  @Column(name = "assistant_created_at")
  private OffsetDateTime assistantCreatedAt;

  @PrePersist
  protected void onCreate() {
    if (createdAt == null) {
      createdAt = OffsetDateTime.now();
    }
  }
}
