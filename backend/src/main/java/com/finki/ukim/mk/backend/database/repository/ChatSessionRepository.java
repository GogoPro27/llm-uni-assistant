package com.finki.ukim.mk.backend.database.repository;

import com.finki.ukim.mk.backend.database.model.ChatSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ChatSessionRepository extends JpaRepository<ChatSession, Long> {
  Optional<ChatSession> findByIdAndEnrollment_User_Id(Long sessionId, Long userId);
  List<ChatSession> findByEnrollment_User_IdAndEnrollment_GroupSubject_IdOrderByUpdatedAtDesc(Long userId, Long groupSubjectId);
  List<ChatSession> findByRootSessionIdOrderByCreatedAtAsc(Long rootSessionId);
  boolean existsByParentSessionId(Long parentSessionId);
}
