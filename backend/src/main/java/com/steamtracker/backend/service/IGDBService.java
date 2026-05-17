package com.steamtracker.backend.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.steamtracker.backend.model.Game;
import com.steamtracker.backend.model.TimeToBeatSource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.Instant;

@Slf4j
@Service
public class IGDBService {

    private final RestTemplate restTemplate;

    @Value("${igdb.client-id}")
    private String clientId;

    @Value("${igdb.client-secret}")
    private String clientSecret;

    private static final String IGDB_AUTH_URL = "https://id.twitch.tv/oauth2/token";
    private static final String IGDB_GAMES_URL = "https://api.igdb.com/v4/games";
    private static final String IGDB_TIME_TO_BEATS_URL = "https://api.igdb.com/v4/game_time_to_beats";

    private volatile AuthToken cachedToken;

    public IGDBService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    /**
     * Enrich a game with time-to-beat data from IGDB
     */
    public Game enrichTimeToBeat(Game game) {
        if (game.getAppId() == null) {
            log.warn("Cannot enrich game without Steam App ID");
            return game;
        }

        try {
            String token = getAccessToken();

            // Step 1: Find the IGDB game ID using the Steam App ID
            Long igdbGameId = findIGDBGameId(token, game.getName(), game.getAppId());

            if (igdbGameId == null) {
                log.warn("No IGDB game found for Steam App ID: {}", game.getAppId());
                return game;
            }

            // Step 2: Get time-to-beat data for this game
            TimeToBeatData timeData = getTimeToBeat(token, igdbGameId);

            if (timeData != null) {
                // Map IGDB time-to-beat data to HLTB fields in your Game model
                // IGDB "hastily" -> HLTB "Main Story"
                if (game.getHltbMainStory() == null && timeData.getHastily() > 0) {
                    game.setHltbMainStory(timeData.getHastily());
                }

                // IGDB "normally" -> HLTB "Main + Extras"
                if (game.getHltbMainWithExtras() == null && timeData.getNormally() > 0) {
                    game.setHltbMainWithExtras(timeData.getNormally());
                }

                // IGDB "completely" -> HLTB "Completionist"
                if (game.getHltbCompletionist() == null && timeData.getCompletely() > 0) {
                    game.setHltbCompletionist(timeData.getCompletely());
                }

                // Update the HLTB timestamp
                game.setLastSyncedAt(Instant.now());
                game.setTimeToBeatSource(TimeToBeatSource.IGDB);

                log.info("Enriched time-to-beat for '{}': Main={}h, +Extras={}h, 100%={}h (from {} submissions)",
                        game.getName(), timeData.getHastily(), timeData.getNormally(),
                        timeData.getCompletely(), timeData.getCount());
            } else {
                log.info("No time-to-beat data available for '{}'", game.getName());
            }

        } catch (Exception e) {
            log.error("Failed to enrich time-to-beat for '{}': {}", game.getName(), e.getMessage());
        }
        return game;
    }

    private String getAccessToken() {
        if (cachedToken != null && !cachedToken.isExpired()) {
            return cachedToken.value;
        }

        log.info("Authenticating with Twitch for IGDB API...");
        String url = IGDB_AUTH_URL +
                "?client_id=" + clientId +
                "&client_secret=" + clientSecret +
                "&grant_type=client_credentials";

        HttpHeaders headers = new HttpHeaders();
        HttpEntity<String> entity = new HttpEntity<>(headers);

        try {
            ResponseEntity<JsonNode> response = restTemplate.exchange(
                    url, HttpMethod.POST, entity, JsonNode.class
            );

            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                String token = response.getBody().get("access_token").asText();
                long expiresIn = response.getBody().get("expires_in").asLong();
                // Cache with 60-second safety margin
                cachedToken = new AuthToken(token, Instant.now().plusSeconds(expiresIn - 60));
                log.info("Successfully obtained IGDB access token");
                return token;
            }
        } catch (Exception e) {
            log.error("Failed to authenticate with Twitch: {}", e.getMessage());
            throw new RuntimeException("Failed to get IGDB access token", e);
        }
        throw new RuntimeException("Failed to get IGDB access token");
    }

    private Long findIGDBGameId(String token, String gameName, Long steamAppId) {
        // Primary approach: Search by game name (more reliable)
        String query = "fields id,name,external_games.uid,external_games.category; " +
                "search \"" + gameName + "\"; " +
                "where version_parent = null; " + // Exclude DLCs/editions
                "limit 10;";

        HttpHeaders headers = createApiHeaders(token);
        HttpEntity<String> entity = new HttpEntity<>(query, headers);

        try {
            ResponseEntity<JsonNode> response = restTemplate.exchange(
                    IGDB_GAMES_URL, HttpMethod.POST, entity, JsonNode.class
            );

            if (response.getStatusCode() == HttpStatus.OK &&
                    response.getBody() != null &&
                    response.getBody().isArray() &&
                    !response.getBody().isEmpty()) {

                // First, try to find an exact match by Steam App ID
                for (JsonNode game : response.getBody()) {
                    if (game.has("external_games")) {
                        for (JsonNode external : game.get("external_games")) {
                            if (external.has("uid") && external.has("category") &&
                                    external.get("category").asInt() == 1 && // Steam
                                    external.get("uid").asText().equals(String.valueOf(steamAppId))) {
                                long igdbId = game.get("id").asLong();
                                log.info("Found IGDB game {} by Steam ID match: '{}'",
                                        igdbId, game.get("name").asText());
                                return igdbId;
                            }
                        }
                    }
                }

                // Fallback: Return first result if no exact Steam ID match
                JsonNode firstResult = response.getBody().get(0);
                long igdbId = firstResult.get("id").asLong();
                log.info("Using first search result for '{}': IGDB ID {} - '{}'",
                        gameName, igdbId, firstResult.get("name").asText());
                return igdbId;
            }
        } catch (Exception e) {
            log.error("Error searching IGDB for '{}': {}", gameName, e.getMessage());
        }

        return null;
    }

    private TimeToBeatData getTimeToBeat(String token, long igdbGameId) {
        // Query the game_time_to_beats endpoint
        // Filter by game_id and get all relevant time fields
        String query = "fields hastily,normally,completely,count,game_id; " +
                "where game_id = " + igdbGameId + "; " +
                "limit 1;";

        HttpHeaders headers = createApiHeaders(token);
        HttpEntity<String> entity = new HttpEntity<>(query, headers);

        try {
            ResponseEntity<JsonNode> response = restTemplate.exchange(
                    IGDB_TIME_TO_BEATS_URL, HttpMethod.POST, entity, JsonNode.class
            );

            if (response.getStatusCode() == HttpStatus.OK &&
                    response.getBody() != null &&
                    response.getBody().isArray() &&
                    !response.getBody().isEmpty()) {

                JsonNode data = response.getBody().get(0);

                TimeToBeatData timeData = new TimeToBeatData();

                // IGDB stores time in seconds, convert to hours
                if (data.has("hastily")) {
                    timeData.setHastily(secondsToHours(data.get("hastily").asLong()));
                }
                if (data.has("normally")) {
                    timeData.setNormally(secondsToHours(data.get("normally").asLong()));
                }
                if (data.has("completely")) {
                    timeData.setCompletely(secondsToHours(data.get("completely").asLong()));
                }
                if (data.has("count")) {
                    timeData.setCount(data.get("count").asInt());
                }

                return timeData;
            }
        } catch (Exception e) {
            log.error("Error fetching time-to-beat for IGDB game {}: {}", igdbGameId, e.getMessage());
        }
        return null;
    }

    private HttpHeaders createApiHeaders(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.TEXT_PLAIN); // IGDB requires text/plain for queries
        headers.set("Client-ID", clientId);
        headers.set("Authorization", "Bearer " + token);
        return headers;
    }

    private double secondsToHours(long seconds) {
        if (seconds <= 0) return 0;
        // Round to 1 decimal place
        return Math.round((seconds / 3600.0) * 10.0) / 10.0;
    }

    /**
     * Internal class to hold time-to-beat data
     */
    private static class TimeToBeatData {
        private double hastily;      // Main story (rushed)
        private double normally;     // Main + extras
        private double completely;   // 100% completion
        private int count;           // Number of submissions

        // Getters and setters
        public double getHastily() { return hastily; }
        public void setHastily(double hastily) { this.hastily = hastily; }

        public double getNormally() { return normally; }
        public void setNormally(double normally) { this.normally = normally; }

        public double getCompletely() { return completely; }
        public void setCompletely(double completely) { this.completely = completely; }

        public int getCount() { return count; }
        public void setCount(int count) { this.count = count; }
    }

    /**
     * Internal class for token caching
     */
    private static class AuthToken {
        final String value;
        final Instant expiresAt;

        AuthToken(String value, Instant expiresAt) {
            this.value = value;
            this.expiresAt = expiresAt;
        }

        boolean isExpired() {
            return Instant.now().isAfter(expiresAt);
        }
    }
}