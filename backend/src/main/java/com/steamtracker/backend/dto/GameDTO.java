package com.steamtracker.backend.dto;

import com.steamtracker.backend.model.TimeToBeatSource;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.List;

@Data
@Builder
public class GameDTO {

    // Identifiers
    private String id;
    private Long appId;
    private String name;

    // Playtime
    private Double playtimeHours;
    private Long playtimeTwoWeeks;          // in minutes — frontend can convert

    // Store info
    private String headerImageUrl;
    private String shortDescription;
    private List<String> genres;
    private List<String> developers;
    private List<String> publishers;
    private String releaseDate;
    private String storeUrl;
    private Integer metacriticScore;

    // Time to beat
    private Double hltbMainStory;
    private Double hltbMainWithExtras;
    private Double hltbCompletionist;
    private String hltbImageUrl;
    private TimeToBeatSource timeToBeatSource;

    // Meta
    private Instant lastSyncedAt;

    // Deliberately excluded from DTO:
    // - steamId       (already scoped by the URL path /{steamId})
    // - playtimeForever (raw minutes, playtimeHours is sufficient)
    // - detailedDescription (large HTML blob, only fetch on game detail if needed)
    // - hltbId        (internal HLTB identifier, not useful to consumers)
    // - hltbLastUpdatedAt (internal sync detail)
}