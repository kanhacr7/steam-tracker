package com.steamtracker.backend.dto;

import com.steamtracker.backend.model.TimeToBeatSource;
import lombok.Data;

@Data
public class TimeToBeatUpdateRequest {

    // All nullable — only provided fields get updated
    private Double hltbMainStory;
    private Double hltbMainWithExtras;
    private Double hltbCompletionist;

    // Required — must explicitly state where this data came from
    private TimeToBeatSource timeToBeatSource;
}