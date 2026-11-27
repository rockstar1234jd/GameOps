package com.gameops.session.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "sessions")
public class SessionEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "owner_id", nullable = false, updatable = false)
    private UUID ownerId;

    @Column(name = "capacity", nullable = false, updatable = false)
    private int capacity;

    @Column(name = "member_count", nullable = false)
    private int memberCount;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 16)
    private SessionStatus status;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "closed_at")
    private Instant closedAt;

    protected SessionEntity() {
    }

    public SessionEntity(UUID id, UUID ownerId, int capacity, Instant createdAt) {
        this.id = id;
        this.ownerId = ownerId;
        this.capacity = capacity;
        this.memberCount = 0;
        this.status = SessionStatus.OPEN;
        this.createdAt = createdAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getOwnerId() {
        return ownerId;
    }

    public int getCapacity() {
        return capacity;
    }

    public int getMemberCount() {
        return memberCount;
    }

    public SessionStatus getStatus() {
        return status;
    }

    public long getVersion() {
        return version;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getClosedAt() {
        return closedAt;
    }

    public void incrementMemberCount() {
        this.memberCount += 1;
    }

    public void close(Instant now) {
        this.status = SessionStatus.CLOSED;
        this.closedAt = now;
    }
}
