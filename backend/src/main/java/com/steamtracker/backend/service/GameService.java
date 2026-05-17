package com.steamtracker.backend.service;

import com.steamtracker.backend.dto.TimeToBeatUpdateRequest;
import com.steamtracker.backend.model.Game;
import com.steamtracker.backend.repository.GameRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class GameService {

    private final GameRepository gameRepository;
    private final SteamService steamService;
    private final HLTBService hltbService;
    private final IGDBService igdbService;

    public List<Game> syncGamesForAccount(String steamId) {
        log.info("Starting sync for steamId={}", steamId);

        List<Game> fetchedGames = steamService.fetchOwnedGames(steamId);

        List<Game> enrichedGames = fetchedGames.stream()
                .map(game -> {
                    // Check if this game already exists in MongoDB
                    Optional<Game> existing = gameRepository.findBySteamIdAndAppId(steamId, game.getAppId());

                    if (existing.isPresent()) {
                        Game existingGame = existing.get();

                        // Preserve the MongoDB document id for upsert
                        game.setId(existingGame.getId());

                        // Carry over existing HLTB data so we don't lose it on re-sync
                        game.setHltbId(existingGame.getHltbId());
                        game.setHltbMainStory(existingGame.getHltbMainStory());
                        game.setHltbMainWithExtras(existingGame.getHltbMainWithExtras());
                        game.setHltbCompletionist(existingGame.getHltbCompletionist());
                        game.setHltbImageUrl(existingGame.getHltbImageUrl());
                        game.setHltbLastUpdatedAt(existingGame.getHltbLastUpdatedAt());
                    }

                    // Enrich with Steam store details
                    Game enriched = steamService.enrichWithStoreDetails(game);

                    // Enrich with HLTB (skips if data already present)
                    enriched = hltbService.enrichWithHltbData(enriched);

                    return gameRepository.save(enriched);
                })
                .collect(Collectors.toList());

        log.info("Sync complete for steamId={}. Total games saved: {}", steamId, enrichedGames.size());
        return enrichedGames;
    }

    // --- Add this new method for on-demand HLTB refresh ---

    /**
     * Forces a refresh of HLTB data for all games of an account,
     * regardless of whether data is already present.
     */
    public List<Game> refreshHltbForAccount(String steamId) {
        log.info("Refreshing HLTB data for steamId={}", steamId);

        List<Game> games = gameRepository.findBySteamId(steamId);

        return games.stream()
                .map(game -> {
                    // Clear existing HLTB fields to force re-fetch (bypasses cache skip logic)
                    game.setHltbMainStory(null);
                    game.setHltbMainWithExtras(null);
                    game.setHltbCompletionist(null);

                    game = hltbService.enrichWithHltbData(game);
                    return gameRepository.save(game);
                })
                .collect(Collectors.toList());
    }

    /**
     * Enrich time to beat data via IGDB for games with null HLTB data after the API pass.
     */
    public Map<String, Object> enrichWithIGDB(String steamId) {
        List<Game> games = gameRepository.findBySteamId(steamId);

        List<Game> missingHltb = games.stream()
                .filter(g -> g.getHltbMainStory() == null
                        && g.getHltbMainWithExtras() == null
                        && g.getHltbCompletionist() == null)
                .toList();

        log.info("Found {} games with no HLTB data for steamId={}", missingHltb.size(), steamId);

        int enriched = 0;
        int failed   = 0;

        for (Game game : missingHltb) {
            Game updated = igdbService.enrichTimeToBeat(game);

            boolean anyData = updated.getHltbMainStory() != null
                    || updated.getHltbMainWithExtras() != null
                    || updated.getHltbCompletionist() != null;

            if (anyData) enriched++;
            else failed++;

            gameRepository.save(updated);
        }

        log.info("HLTB scrape done for steamId={} | enriched={} | no match={}", steamId, enriched, failed);

        return Map.of(
                "steamId",       steamId,
                "totalMissing",  missingHltb.size(),
                "enriched",      enriched,
                "noMatchFound",  failed
        );
    }

    public List<Game> getGamesForAccount(String steamId) {
        return gameRepository.findBySteamId(steamId);
    }

    public Optional<Game> getGameDetails(String steamId, Long appId) {
        return gameRepository.findBySteamIdAndAppId(steamId, appId);
    }

    public Map<String, Object> getAccountSummary(String steamId) {
        List<Game> games = gameRepository.findBySteamId(steamId);

        long totalGames = games.size();
        double totalHours = games.stream()
                .mapToDouble(g -> g.getPlaytimeHours() != null ? g.getPlaytimeHours() : 0.0)
                .sum();

        Optional<Game> mostPlayed = games.stream()
                .max(Comparator.comparingLong(g -> g.getPlaytimeForever() != null ? g.getPlaytimeForever() : 0L));

        long neverPlayed = games.stream()
                .filter(g -> g.getPlaytimeForever() == null || g.getPlaytimeForever() == 0)
                .count();

        long hltbEnriched = games.stream()
                .filter(g -> g.getHltbMainStory() != null)
                .count();

        return Map.of(
                "steamId", steamId,
                "totalGames", totalGames,
                "totalHoursPlayed", Math.round(totalHours * 10.0) / 10.0,
                "neverPlayedCount", neverPlayed,
                "hltbEnrichedCount", hltbEnriched,
                "mostPlayedGame", mostPlayed.map(g -> Map.of(
                        "name", g.getName(),
                        "appId", g.getAppId(),
                        "hoursPlayed", g.getPlaytimeHours()
                )).orElse(Map.of())
        );
    }

    public Game updateTimeToBeat(String steamId, Long appId, TimeToBeatUpdateRequest request) {
        Game game = gameRepository.findBySteamIdAndAppId(steamId, appId)
                .orElseThrow(() -> new java.util.NoSuchElementException(
                        "Game not found: steamId=" + steamId + ", appId=" + appId));

        if (request.getTimeToBeatSource() == null) {
            throw new IllegalArgumentException("timeToBeatSource must be provided (HLTB, IGDB, or MANUAL)");
        }

        // Only overwrite fields that were explicitly provided in the request
        if (request.getHltbMainStory() != null) {
            game.setHltbMainStory(request.getHltbMainStory());
        }
        if (request.getHltbMainWithExtras() != null) {
            game.setHltbMainWithExtras(request.getHltbMainWithExtras());
        }
        if (request.getHltbCompletionist() != null) {
            game.setHltbCompletionist(request.getHltbCompletionist());
        }

        game.setTimeToBeatSource(request.getTimeToBeatSource());
        game.setLastSyncedAt(Instant.now());

        Game saved = gameRepository.save(game);
        log.info("TTB manually updated for appId={} steamId={} source={}", appId, steamId, request.getTimeToBeatSource());
        return saved;
    }

    public Map<String, Object> syncPlaytimeOnly(String steamId) {
        log.info("Syncing playtime only for steamId={}", steamId);

        List<Game> fetchedGames = steamService.fetchOwnedGames(steamId);
        int updated = 0;

        for (Game fetched : fetchedGames) {
            Optional<Game> existing = gameRepository.findBySteamIdAndAppId(steamId, fetched.getAppId());
            if (existing.isPresent()) {
                Game game = existing.get();
                game.setPlaytimeForever(fetched.getPlaytimeForever());
                game.setPlaytimeTwoWeeks(fetched.getPlaytimeTwoWeeks());
                game.setPlaytimeHours(fetched.getPlaytimeHours());
                game.setLastSyncedAt(Instant.now());
                gameRepository.save(game);
                updated++;
            }
            // Note: games not yet in DB are ignored — run full sync first
        }

        log.info("Playtime sync complete for steamId={} | updated={}", steamId, updated);
        return Map.of(
                "steamId", steamId,
                "message", "Playtime sync complete",
                "gamesUpdated", updated
        );
    }

    public void clearAccountData(String steamId) {
        gameRepository.deleteBySteamId(steamId);
        log.info("Cleared all game data for steamId={}", steamId);
    }
}