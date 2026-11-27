package com.gameops.session.service;

import com.gameops.common.error.ConflictException;
import com.gameops.common.error.ForbiddenOperationException;
import com.gameops.common.error.ResourceNotFoundException;
import com.gameops.session.api.SessionResponse;
import com.gameops.session.domain.SessionEntity;
import com.gameops.session.domain.SessionMemberEntity;
import com.gameops.session.domain.SessionMemberId;
import com.gameops.session.domain.SessionStatus;
import com.gameops.session.repository.SessionMemberRepository;
import com.gameops.session.repository.SessionRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class SessionService {

    private final SessionRepository sessionRepository;
    private final SessionMemberRepository sessionMemberRepository;
    private final Counter sessionsCreatedCounter;
    private final Counter joinsCounter;

    public SessionService(
            SessionRepository sessionRepository,
            SessionMemberRepository sessionMemberRepository,
            MeterRegistry meterRegistry
    ) {
        this.sessionRepository = sessionRepository;
        this.sessionMemberRepository = sessionMemberRepository;
        this.sessionsCreatedCounter = Counter.builder("gameops.sessions.created").register(meterRegistry);
        this.joinsCounter = Counter.builder("gameops.sessions.joins").register(meterRegistry);
    }

    @Transactional
    public SessionResponse createSession(UUID ownerId, int capacity) {
        SessionEntity saved = sessionRepository.saveAndFlush(
                new SessionEntity(UUID.randomUUID(), ownerId, capacity, Instant.now())
        );
        sessionsCreatedCounter.increment();
        return SessionResponse.from(saved, List.of());
    }

    @Transactional(readOnly = true)
    public SessionResponse getSession(UUID sessionId) {
        SessionEntity session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> notFound(sessionId));
        List<SessionMemberEntity> members = sessionMemberRepository.findByIdSessionIdOrderByJoinedAtAsc(sessionId);
        return SessionResponse.from(session, members);
    }

    @Transactional(readOnly = true)
    public Page<SessionResponse> listSessions(Pageable pageable) {
        return sessionRepository.findAll(pageable)
                .map(s -> SessionResponse.from(
                        s,
                        sessionMemberRepository.findByIdSessionIdOrderByJoinedAtAsc(s.getId())
                ));
    }

    @Transactional
    public SessionResponse joinSession(UUID sessionId, UUID playerId) {
        SessionEntity session = sessionRepository.findByIdForUpdate(sessionId)
                .orElseThrow(() -> notFound(sessionId));

        if (session.getStatus() != SessionStatus.OPEN) {
            throw new ConflictException("SESSION_CLOSED", "Cannot join a closed session");
        }

        SessionMemberId memberId = new SessionMemberId(sessionId, playerId);
        if (sessionMemberRepository.existsById(memberId)) {
            throw new ConflictException("ALREADY_JOINED", "Player has already joined this session");
        }

        if (session.getMemberCount() >= session.getCapacity()) {
            throw new ConflictException("SESSION_FULL", "Session has reached maximum capacity");
        }

        session.incrementMemberCount();
        sessionRepository.saveAndFlush(session);
        sessionMemberRepository.saveAndFlush(new SessionMemberEntity(memberId, Instant.now()));
        joinsCounter.increment();

        List<SessionMemberEntity> members = sessionMemberRepository.findByIdSessionIdOrderByJoinedAtAsc(sessionId);
        return SessionResponse.from(session, members);
    }

    @Transactional
    public SessionResponse closeSession(UUID sessionId, UUID actorId, boolean isAdmin) {
        SessionEntity session = sessionRepository.findByIdForUpdate(sessionId)
                .orElseThrow(() -> notFound(sessionId));

        if (!isAdmin && !session.getOwnerId().equals(actorId)) {
            throw new ForbiddenOperationException(
                    "SESSION_CLOSE_FORBIDDEN",
                    "Only the session owner or an admin can close this session"
            );
        }

        if (session.getStatus() == SessionStatus.CLOSED) {
            throw new ConflictException("SESSION_ALREADY_CLOSED", "Session is already closed");
        }

        session.close(Instant.now());
        SessionEntity saved = sessionRepository.saveAndFlush(session);
        List<SessionMemberEntity> members = sessionMemberRepository.findByIdSessionIdOrderByJoinedAtAsc(sessionId);
        return SessionResponse.from(saved, members);
    }

    @Transactional(readOnly = true)
    public long countByStatus(SessionStatus status) {
        return sessionRepository.countByStatus(status);
    }

    private static ResourceNotFoundException notFound(UUID sessionId) {
        return new ResourceNotFoundException("SESSION_NOT_FOUND", "Session not found: " + sessionId);
    }
}
