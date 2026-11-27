package com.gameops.session.repository;

import com.gameops.session.domain.SessionMemberEntity;
import com.gameops.session.domain.SessionMemberId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SessionMemberRepository extends JpaRepository<SessionMemberEntity, SessionMemberId> {
    List<SessionMemberEntity> findByIdSessionIdOrderByJoinedAtAsc(UUID sessionId);
}
