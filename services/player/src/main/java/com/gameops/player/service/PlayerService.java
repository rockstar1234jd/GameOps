package com.gameops.player.service;

import com.gameops.common.error.ConflictException;
import com.gameops.common.error.ResourceNotFoundException;
import com.gameops.player.api.PlayerResponse;
import com.gameops.player.domain.PlayerEntity;
import com.gameops.player.repository.PlayerRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class PlayerService {

    private final PlayerRepository playerRepository;

    public PlayerService(PlayerRepository playerRepository) {
        this.playerRepository = playerRepository;
    }

    @Transactional
    public PlayerResponse createPlayer(UUID playerId, String rawUsername) {
        String username = rawUsername.trim();
        if (playerRepository.existsById(playerId)) {
            throw new ConflictException("PLAYER_ALREADY_EXISTS", "Player profile already exists for this identity");
        }
        if (playerRepository.existsByUsernameIgnoreCase(username)) {
            throw new ConflictException("USERNAME_ALREADY_EXISTS", "Username is already taken");
        }
        try {
            PlayerEntity saved = playerRepository.saveAndFlush(
                    new PlayerEntity(playerId, username, Instant.now())
            );
            return PlayerResponse.from(saved);
        } catch (DataIntegrityViolationException ex) {
            throw new ConflictException("PLAYER_CONFLICT", "Player ID or username already exists");
        }
    }

    @Transactional(readOnly = true)
    public PlayerResponse getPlayer(UUID playerId) {
        return playerRepository.findById(playerId)
                .map(PlayerResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "PLAYER_NOT_FOUND",
                        "Player not found: " + playerId
                ));
    }

    @Transactional(readOnly = true)
    public Page<PlayerResponse> listPlayers(Pageable pageable) {
        return playerRepository.findAll(pageable).map(PlayerResponse::from);
    }

    @Transactional(readOnly = true)
    public long countPlayers() {
        return playerRepository.count();
    }
}
