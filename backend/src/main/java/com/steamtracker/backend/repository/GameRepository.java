package com.steamtracker.backend.repository;

import com.steamtracker.backend.model.Game;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface GameRepository extends MongoRepository<Game, String> {

    // All games for a given Steam account
    List<Game> findBySteamId(String steamId);

    // Lookup a specific game for a specific account
    Optional<Game> findBySteamIdAndAppId(String steamId, Long appId);

    // Delete all games for an account (useful for re-sync)
    void deleteBySteamId(String steamId);

    // Count total games owned by an account
    long countBySteamId(String steamId);
}