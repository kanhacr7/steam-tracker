package com.steamtracker.backend.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "games")
@CompoundIndex(name = "steam_id_app_id", def = "{'steamId': 1, 'appId': 1}", unique = true)
public class Game {

    @Id
    private String id;

    // Steam account identifier
    private String steamId;

    // Steam app/game identifier
    private Long appId;

    private String name;

    // Total playtime in minutes (as returned by Steam API)
    private Long playtimeForever;

    // Playtime in last 2 weeks, in minutes
    private Long playtimeTwoWeeks;

    // Playtime in hours (derived)
    private Double playtimeHours;

    // Steam CDN cover/header image URL
    private String headerImageUrl;

    // Short description / synopsis from Steam Store
    private String shortDescription;

    // Full description from Steam Store
    private String detailedDescription;

    // Genres (e.g. "Action", "RPG")
    private java.util.List<String> genres;

    // Developer names
    private java.util.List<String> developers;

    // Publisher names
    private java.util.List<String> publishers;

    // Release date string from Steam
    private String releaseDate;

    // Steam store URL
    private String storeUrl;

    // Metacritic score if available
    private Integer metacriticScore;

    // When this record was last synced
    private java.time.Instant lastSyncedAt;

    // HowLongToBeat data
    private Integer hltbId;
    private Double hltbMainStory;        // Main story hours
    private Double hltbMainWithExtras;   // Main + extras hours
    private Double hltbCompletionist;    // 100% completionist hours
    private String hltbImageUrl;
    private java.time.Instant hltbLastUpdatedAt;
}