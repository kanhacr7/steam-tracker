package com.steamtracker.backend.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.steamtracker.backend.model.Game;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class SteamService {

    @Value("${steam.api.key}")
    private String apiKey;

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    private static final String OWNED_GAMES_URL =
            "https://api.steampowered.com/IPlayerService/GetOwnedGames/v0001/";
    private static final String APP_DETAILS_URL =
            "https://store.steampowered.com/api/appdetails";
    private static final String HEADER_IMAGE_BASE =
            "https://cdn.akamai.steamstatic.com/steam/apps/%d/header.jpg";

    /**
     * Fetches the list of all owned games for a Steam account.
     * Results are cached by steamId for 24h (configured via Caffeine spec).
     */
    @Cacheable(value = "ownedGames", key = "#steamId")
    public List<Game> fetchOwnedGames(String steamId) {
        log.info("Fetching owned games from Steam API for steamId={}", steamId);

        // Build URL manually — Steam API is sensitive to param encoding
        String url = OWNED_GAMES_URL
                + "?key=" + apiKey
                + "&steamid=" + steamId
                + "&include_appinfo=1"
                + "&include_played_free_games=1"
                + "&format=json";

        log.debug("Steam API URL: {}", url); // Log to verify the URL looks right

        String response = restTemplate.getForObject(url, String.class);
        List<Game> games = new ArrayList<>();

        try {
            JsonNode root = objectMapper.readTree(response);
            JsonNode gameArray = root.path("response").path("games");

            if (gameArray.isMissingNode() || !gameArray.isArray()) {
                log.warn("No games found or private profile for steamId={}", steamId);
                return games;
            }

            for (JsonNode node : gameArray) {
                long appId = node.path("appid").asLong();
                String name = node.path("name").asText("Unknown");
                long playtimeForever = node.path("playtime_forever").asLong(0);
                long playtimeTwoWeeks = node.path("playtime_2weeks").asLong(0);

                Game game = Game.builder()
                        .steamId(steamId)
                        .appId(appId)
                        .name(name)
                        .playtimeForever(playtimeForever)
                        .playtimeTwoWeeks(playtimeTwoWeeks)
                        .playtimeHours(Math.round((playtimeForever / 60.0) * 10.0) / 10.0)
                        .headerImageUrl(String.format(HEADER_IMAGE_BASE, appId))
                        .storeUrl("https://store.steampowered.com/app/" + appId)
                        .lastSyncedAt(Instant.now())
                        .build();

                games.add(game);
            }

        } catch (Exception e) {
            log.error("Error parsing Steam owned games response for steamId={}", steamId, e);
        }

        return games;
    }

    /**
     * Fetches detailed store info (synopsis, genres, developers, etc.) for a single app.
     * Cached per appId.
     */
    @Cacheable(value = "appDetails", key = "#appId")
    public Game enrichWithStoreDetails(Game game) {
        long appId = game.getAppId();
        log.info("Fetching store details for appId={}", appId);

        String url = UriComponentsBuilder.fromHttpUrl(APP_DETAILS_URL)
                .queryParam("appids", appId)
                .queryParam("cc", "us")
                .queryParam("l", "en")
                .toUriString();

        try {
            String response = restTemplate.getForObject(url, String.class);
            JsonNode root = objectMapper.readTree(response);
            JsonNode data = root.path(String.valueOf(appId)).path("data");

            if (data.isMissingNode()) {
                log.warn("No store details found for appId={}", appId);
                return game;
            }

            // Short & detailed descriptions
            game.setShortDescription(data.path("short_description").asText(null));
            game.setDetailedDescription(data.path("detailed_description").asText(null));

            // Header image (override with store version if available)
            String headerImg = data.path("header_image").asText(null);
            if (headerImg != null) game.setHeaderImageUrl(headerImg);

            // Release date
            JsonNode releaseNode = data.path("release_date");
            if (!releaseNode.isMissingNode()) {
                game.setReleaseDate(releaseNode.path("date").asText(null));
            }

            // Metacritic
            JsonNode metacritic = data.path("metacritic");
            if (!metacritic.isMissingNode()) {
                game.setMetacriticScore(metacritic.path("score").asInt(0));
            }

            // Genres
            List<String> genres = new ArrayList<>();
            for (JsonNode g : data.path("genres")) {
                genres.add(g.path("description").asText());
            }
            game.setGenres(genres);

            // Developers
            List<String> developers = new ArrayList<>();
            for (JsonNode d : data.path("developers")) {
                developers.add(d.asText());
            }
            game.setDevelopers(developers);

            // Publishers
            List<String> publishers = new ArrayList<>();
            for (JsonNode p : data.path("publishers")) {
                publishers.add(p.asText());
            }
            game.setPublishers(publishers);

        } catch (Exception e) {
            log.error("Error fetching store details for appId={}", appId, e);
        }

        return game;
    }
}