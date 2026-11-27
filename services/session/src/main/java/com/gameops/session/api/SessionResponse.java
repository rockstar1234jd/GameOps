package com.gameops.session.api;

import com.gameops.session.domain.SessionEntity;
import com.gameops.session.domain.SessionMemberEntity;
import com.gameops.session.domain.SessionStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record SessionResponse(
        UUID id,
        UUID ownerId,
        int capacity,
        int memberCount,
        SessionStatus status,
        long version,
        Instant createdAt,
        Instant closedAt,
        List<MemberView> members
) {
    public record MemberView(UUID playerId, Instant joinedAt) {
    }

    public static SessionResponse from(SessionEntity session, List<SessionMemberEntity> members) {
        List<MemberView> memberViews = members.stream()
                .map(m -> new MemberView(m.getId().getPlayerId(), m.getJoinedAt()))
                .toList();
        return new SessionResponse(
                session.getId(),
                session.getOwnerId(),
                session.getCapacity(),
                session.getMemberCount(),
                session.getStatus(),
                session.getVersion(),
                session.getCreatedAt(),
                session.getClosedAt(),
                memberViews
        );
    }
}
