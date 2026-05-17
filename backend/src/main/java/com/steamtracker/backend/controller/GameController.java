package com.steamtracker.backend.controller;

import com.steamtracker.backend.dto.GameDTO;
import com.steamtracker.backend.dto.TimeToBeatUpdateRequest;
import com.steamtracker.backend.mapper.GameMapper;
import com.steamtracker.backend.model.Game;
import com.steamtracker.backend.service.GameService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/steam")
@RequiredArgsConstructor
@CrossOrigin(origins = {"http://localhost:5173", "http://localhost:3000"})
public class GameController {

    private final GameService gameService;
    private final GameMapper gameMapper;

    /**
     * POST /api/steam/{steamId}/sync
     * Fetches all games from Steam API, enriches with store data, saves to MongoDB.
     */
    @PostMapping("/{steamId}/sync")
    public ResponseEntity<Map<String, Object>> syncGames(@PathVariable String steamId) {
        List<Game> games = gameService.syncGamesForAccount(steamId);
        return ResponseEntity.ok(Map.of(
                "message", "Sync complete",
                "steamId", steamId,
                "gamesSynced", games.size()
        ));
    }

    @PostMapping("/{steamId}/sync/playtime")
    public ResponseEntity<Map<String, Object>> syncPlaytime(@PathVariable String steamId) {
        Map<String, Object> result = gameService.syncPlaytimeOnly(steamId);
        return ResponseEntity.ok(result);
    }

    /**
     * GET /api/steam/{steamId}/games
     * Returns all games stored in MongoDB for the given account.
     */
    @GetMapping("/{steamId}/games")
    public ResponseEntity<List<GameDTO>> getGames(@PathVariable String steamId) {
        List<Game> games = gameService.getGamesForAccount(steamId);
        if (games.isEmpty()) return ResponseEntity.noContent().build();
        return ResponseEntity.ok(gameMapper.toDTOList(games));
    }

    /**
     * GET /api/steam/{steamId}/games/{appId}
     * Returns details for a specific game owned by the account.
     */
    @GetMapping("/{steamId}/games/{appId}")
    public ResponseEntity<GameDTO> getGameDetail(
            @PathVariable String steamId,
            @PathVariable Long appId) {
        return gameService.getGameDetails(steamId, appId)
                .map(gameMapper::toDTO)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * GET /api/steam/{steamId}/summary
     * Returns account-level stats: total games, total hours, most played, etc.
     */
    @GetMapping("/{steamId}/summary")
    public ResponseEntity<Map<String, Object>> getAccountSummary(@PathVariable String steamId) {
        Map<String, Object> summary = gameService.getAccountSummary(steamId);
        return ResponseEntity.ok(summary);
    }

    /**
     * DELETE /api/steam/{steamId}/data
     * Wipes all game records for an account from MongoDB.
     */
    @DeleteMapping("/{steamId}/data")
    public ResponseEntity<Map<String, Object>> clearData(@PathVariable String steamId) {
        gameService.clearAccountData(steamId);
        return ResponseEntity.ok(Map.of(
                "message", "Data cleared for steamId: " + steamId
        ));
    }

    /**
     * POST /api/steam/{steamId}/hltb/refresh
     * Forces a re-fetch of HLTB data for all games in the account.
     */
    @PostMapping("/{steamId}/hltb/refresh")
    public ResponseEntity<Map<String, Object>> refreshHltb(@PathVariable String steamId) {
        List<Game> updated = gameService.refreshHltbForAccount(steamId);
        long enriched = updated.stream().filter(g -> g.getHltbMainStory() != null).count();
        return ResponseEntity.ok(Map.of(
                "message", "HLTB refresh complete",
                "steamId", steamId,
                "totalGames", updated.size(),
                "hltbMatchesFound", enriched
        ));
    }

    /**
     * POST /api/steam/{steamId}/igdb
     * Enriches time to beat data via IGDB for games that still have null HLTB data after the API pass.
     */
    @PostMapping("/{steamId}/igdb")
    public ResponseEntity<Map<String, Object>> scrapeHltbMissing(@PathVariable String steamId) {
        Map<String, Object> result = gameService.enrichWithIGDB(steamId);
        return ResponseEntity.ok(result);
    }

    /**
     * PATCH /api/steam/{steamId}/games/{appId}/timetobeat
     * Manually update time-to-beat fields for a specific game.
     * Only provided fields are updated; omitted fields are left unchanged.
     *
     * Example body:
     * {
     *   "hltbMainStory": 12.5,
     *   "hltbMainWithExtras": 18.0,
     *   "hltbCompletionist": 30.0,
     *   "timeToBeatSource": "MANUAL"
     * }
     */
    @PatchMapping("/{steamId}/games/{appId}/timetobeat")
    public ResponseEntity<?> updateTimeToBeat(
            @PathVariable String steamId,
            @PathVariable Long appId,
            @RequestBody TimeToBeatUpdateRequest request) {
        try {
            Game updated = gameService.updateTimeToBeat(steamId, appId, request);
            return ResponseEntity.ok(gameMapper.toDTO(updated));
        } catch (java.util.NoSuchElementException e) {
            return ResponseEntity.notFound().build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/{steamId}/games/{appId}/description")
    public ResponseEntity<Map<String, String>> getGameDescription(
            @PathVariable String steamId,
            @PathVariable Long appId) {
        return gameService.getGameDetails(steamId, appId)
                .map(g -> ResponseEntity.ok(Map.of(
                        "appId", String.valueOf(g.getAppId()),
                        "name", g.getName(),
                        "detailedDescription", g.getDetailedDescription() != null
                                ? g.getDetailedDescription() : ""
                )))
                .orElse(ResponseEntity.notFound().build());
    }
}