package com.gameops.player.repository;

import com.gameops.player.domain.PlayerEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface PlayerRepository extends JpaRepository<PlayerEntity, UUID> {
    boolean existsByUsernameIgnoreCase(String username);
}
