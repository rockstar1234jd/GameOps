CREATE TABLE IF NOT EXISTS sessions (
    id UUID PRIMARY KEY,
    owner_id UUID NOT NULL,
    capacity INT NOT NULL CHECK (capacity >= 1),
    member_count INT NOT NULL DEFAULT 0 CHECK (member_count >= 0),
    status VARCHAR(16) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    closed_at TIMESTAMP WITH TIME ZONE
);

CREATE TABLE IF NOT EXISTS session_members (
    session_id UUID NOT NULL REFERENCES sessions (id) ON DELETE CASCADE,
    player_id UUID NOT NULL,
    joined_at TIMESTAMP WITH TIME ZONE NOT NULL,
    PRIMARY KEY (session_id, player_id)
);

CREATE INDEX IF NOT EXISTS idx_sessions_status ON sessions (status);
