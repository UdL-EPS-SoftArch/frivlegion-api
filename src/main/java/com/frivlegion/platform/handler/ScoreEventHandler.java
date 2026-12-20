package com.frivlegion.platform.handler;

import com.frivlegion.platform.domain.Player;
import com.frivlegion.platform.domain.PlayerGameStats;
import com.frivlegion.platform.domain.Score;
import com.frivlegion.platform.repository.PlayerGameStatsRepository;
import com.frivlegion.platform.repository.ScoreRepository;
import com.frivlegion.platform.security.CurrentPlayer;
import org.springframework.data.rest.core.annotation.HandleAfterCreate;
import org.springframework.data.rest.core.annotation.HandleBeforeCreate;
import org.springframework.data.rest.core.annotation.HandleBeforeDelete;
import org.springframework.data.rest.core.annotation.HandleBeforeSave;
import org.springframework.data.rest.core.annotation.RepositoryEventHandler;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;

@Component
@RepositoryEventHandler
public class ScoreEventHandler {

    private final ScoreRepository scoreRepository;
    private final PlayerGameStatsRepository playerGameStatsRepository;
    private final CurrentPlayer currentPlayer;

    public ScoreEventHandler(ScoreRepository scoreRepository,
                             PlayerGameStatsRepository playerGameStatsRepository,
                             CurrentPlayer currentPlayer) {
        this.scoreRepository = scoreRepository;
        this.playerGameStatsRepository = playerGameStatsRepository;
        this.currentPlayer = currentPlayer;
    }

    @HandleBeforeCreate
    public void handleScorePreCreate(Score score) {
        Player player = currentPlayer.require();
        score.setPlayer(player);
        if (score.getEventId() != null && !score.getEventId().isBlank()) {
            scoreRepository.findByEventId(score.getEventId()).ifPresent(existing -> {
                if (existing.getPlayer() != null && existing.getPlayer().getId() != null
                    && existing.getPlayer().getId().equals(player.getId())) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "A score with this eventId already exists");
                }
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A score with this eventId already exists");
            });
        }
    }

    @HandleAfterCreate
    public void handleScoreAfterCreate(Score score) {
        if (score.getPlayer() == null || score.getGame() == null) {
            return;
        }
        PlayerGameStats stats = playerGameStatsRepository
            .findByPlayerIdAndGameId(score.getPlayer().getId(), score.getGame().getId())
            .orElseGet(PlayerGameStats::new);
        if (stats.getId() == null) {
            stats.setPlayer(score.getPlayer());
            stats.setGame(score.getGame());
            stats.setPlaysCount(0);
            stats.setBestScore(0);
        }
        stats.setPlaysCount(stats.getPlaysCount() + 1);
        int value = score.getScoreValue() != null ? score.getScoreValue() : 0;
        if (value > stats.getBestScore()) {
            stats.setBestScore(value);
        }
        LocalDateTime achievedAt = score.getAchievedAt() != null ? score.getAchievedAt() : LocalDateTime.now();
        if (stats.getLastPlayedAt() == null || achievedAt.isAfter(stats.getLastPlayedAt())) {
            stats.setLastPlayedAt(achievedAt);
        }
        playerGameStatsRepository.save(stats);
    }

    @HandleBeforeSave
    public void handleScorePreSave(Score score) {
        Player owner = persistedOwner(score);
        currentPlayer.requireOwner(owner);
        score.setPlayer(owner);
    }

    @HandleBeforeDelete
    public void handleScorePreDelete(Score score) {
        currentPlayer.requireOwner(persistedOwner(score));
    }

    private Player persistedOwner(Score score) {
        if (score.getId() == null) {
            return score.getPlayer();
        }
        return scoreRepository.findById(score.getId())
            .map(Score::getPlayer)
            .orElse(null);
    }
}
