package com.steamtracker.backend.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.steamtracker.backend.model.Game;
import com.steamtracker.backend.model.TimeToBeatSource;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import java.time.Instant;

@Slf4j
@Service
@RequiredArgsConstructor
public class HLTBService {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    private static final String HLTB_API_BASE = "https://hltbapi.codepotatoes.de/steam/";

    /**
     * Fetches HLTB data for a given Steam appId and enriches the Game object.
     * Returns the game unchanged if no HLTB data is found.
     * Cached per appId to avoid redundant calls.
     */
    @Cacheable(value = "hltbData", key = "#game.appId")
    public Game enrichWithHltbData(Game game) {
        long appId = game.getAppId();

        // Skip if HLTB data already present and populated
        if (game.getHltbMainStory() != null
                && game.getHltbMainWithExtras() != null
                && game.getHltbCompletionist() != null) {
            log.debug("HLTB data already present for appId={}, skipping fetch", appId);
            return game;
        }

        try {
            String url = HLTB_API_BASE + appId;
            String response = restTemplate.getForObject(url, String.class);

            if (response == null || response.isBlank()) {
                log.warn("Empty HLTB response for appId={}", appId);
                return game;
            }

            JsonNode node = objectMapper.readTree(response);

            game.setHltbId(node.path("hltbId").asInt(0) == 0 ? null : node.path("hltbId").asInt());
            game.setHltbImageUrl(node.path("imageUrl").asText(null));

            // Only set if value is present and non-zero
            double mainStory = node.path("mainStory").asDouble(0);
            double mainExtras = node.path("mainStoryWithExtras").asDouble(0);
            double completionist = node.path("completionist").asDouble(0);

            if (mainStory > 0) game.setHltbMainStory(mainStory);
            if (mainExtras > 0) game.setHltbMainWithExtras(mainExtras);
            if (completionist > 0) game.setHltbCompletionist(completionist);

            String updatedAt = node.path("lastUpdatedAt").asText(null);
            game.setTimeToBeatSource(TimeToBeatSource.HLTB);
            if (updatedAt != null) {
                try {
                    game.setHltbLastUpdatedAt(Instant.parse(updatedAt));
                } catch (Exception e) {
                    log.warn("Could not parse HLTB lastUpdatedAt '{}' for appId={}", updatedAt, appId);
                }
            }

            log.info("HLTB enriched appId={} | Main: {}h | +Extras: {}h | 100%%: {}h",
                    appId, mainStory, mainExtras, completionist);

        } catch (HttpClientErrorException e) {
            if (e.getStatusCode() == HttpStatus.NOT_FOUND) {
                log.debug("No HLTB entry found for appId={}", appId);
            } else {
                log.warn("HLTB API error for appId={}: {} {}", appId, e.getStatusCode(), e.getMessage());
            }
        } catch (Exception e) {
            log.error("Unexpected error fetching HLTB data for appId={}", appId, e);
        }

        return game;
    }
}