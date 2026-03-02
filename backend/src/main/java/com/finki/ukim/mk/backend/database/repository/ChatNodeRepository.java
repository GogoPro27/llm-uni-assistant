package com.finki.ukim.mk.backend.database.repository;

import com.finki.ukim.mk.backend.database.model.ChatNode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface ChatNodeRepository extends JpaRepository<ChatNode, Long> {
  List<ChatNode> findBySession_IdOrderByCreatedAtAscIdAsc(Long sessionId);
  List<ChatNode> findBySession_IdInOrderByCreatedAtAscIdAsc(Collection<Long> sessionIds);
  Optional<ChatNode> findByIdAndSession_Id(Long nodeId, Long sessionId);
  Optional<ChatNode> findTopBySession_IdOrderByCreatedAtDescIdDesc(Long sessionId);
  long countBySession_Id(Long sessionId);
}
