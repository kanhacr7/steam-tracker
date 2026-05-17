package com.steamtracker.backend.mapper;

import com.steamtracker.backend.dto.GameDTO;
import com.steamtracker.backend.model.Game;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class GameMapper {

    public GameDTO toDTO(Game game) {
        return GameDTO.builder()
                .id(game.getId())
                .appId(game.getAppId())
                .name(game.getName())
                .playtimeHours(game.getPlaytimeHours())
                .playtimeTwoWeeks(game.getPlaytimeTwoWeeks())
                .headerImageUrl(game.getHeaderImageUrl())
                .shortDescription(game.getShortDescription())
                .genres(nullSafe(game.getGenres()))
                .developers(nullSafe(game.getDevelopers()))
                .publishers(nullSafe(game.getPublishers()))
                .releaseDate(game.getReleaseDate())
                .storeUrl(game.getStoreUrl())
                .metacriticScore(game.getMetacriticScore())
                .hltbMainStory(game.getHltbMainStory())
                .hltbMainWithExtras(game.getHltbMainWithExtras())
                .hltbCompletionist(game.getHltbCompletionist())
                .hltbImageUrl(game.getHltbImageUrl())
                .timeToBeatSource(game.getTimeToBeatSource())
                .lastSyncedAt(game.getLastSyncedAt())
                .build();
    }

    public List<GameDTO> toDTOList(List<Game> games) {
        if (games == null) return Collections.emptyList();
        return games.stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    private <T> List<T> nullSafe(List<T> list) {
        return list != null ? list : Collections.emptyList();
    }
}