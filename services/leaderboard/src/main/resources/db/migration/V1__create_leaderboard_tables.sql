CREATE TABLE IF NOT EXISTS score_events (
    event_id VARCHAR(128) PRIMARY KEY,
    player_id UUID NOT NULL,
    game_id VARCHAR(64) NOT NULL,
    season INT NOT NULL,
    score BIGINT NOT NULL CHECK (score >= 0),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE IF NOT EXISTS best_scores (
    player_id UUID NOT NULL,
    game_id VARCHAR(64) NOT NULL,
    season INT NOT NULL,
    score BIGINT NOT NULL CHECK (score >= 0),
    achieved_at TIMESTAMP WITH TIME ZONE NOT NULL,
    PRIMARY KEY (player_id, game_id, season)
);

CREATE INDEX IF NOT EXISTS idx_best_scores_ranking
    ON best_scores (game_id, season, score DESC, achieved_at ASC, player_id ASC);
