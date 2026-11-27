package com.gameops.session.domain;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import org.springframework.data.domain.Persistable;

import java.time.Instant;

@Entity
@Table(name = "session_members")
public class SessionMemberEntity implements Persistable<SessionMemberId> {

    @EmbeddedId
    private SessionMemberId id;

    @Column(name = "joined_at", nullable = false, updatable = false)
    private Instant joinedAt;

    @Transient
    private boolean isNew = true;

    protected SessionMemberEntity() {
    }

    public SessionMemberEntity(SessionMemberId id, Instant joinedAt) {
        this.id = id;
        this.joinedAt = joinedAt;
        this.isNew = true;
    }

    @Override
    public SessionMemberId getId() {
        return id;
    }

    @Override
    public boolean isNew() {
        return isNew;
    }

    @PostLoad
    @PostPersist
    void markNotNew() {
        this.isNew = false;
    }

    public Instant getJoinedAt() {
        return joinedAt;
    }
}
