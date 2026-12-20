package com.frivlegion.platform.steps;

import com.frivlegion.platform.domain.Game;
import com.frivlegion.platform.domain.Player;
import com.frivlegion.platform.domain.PlayerGameStats;
import com.frivlegion.platform.repository.GameRepository;
import com.frivlegion.platform.repository.PlayerGameStatsRepository;
import com.frivlegion.platform.repository.PlayerRepository;
import com.frivlegion.platform.repository.ScoreRepository;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.http.MediaType;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class PlayerGameStatsStepDefs {

    private static final String PASSWORD = "password";

    private final StepDefs stepDefs;
    private final PlayerRepository playerRepository;
    private final GameRepository gameRepository;
    private final ScoreRepository scoreRepository;
    private final PlayerGameStatsRepository playerGameStatsRepository;

    public PlayerGameStatsStepDefs(StepDefs stepDefs, PlayerRepository playerRepository,
                                   GameRepository gameRepository, ScoreRepository scoreRepository,
                                   PlayerGameStatsRepository playerGameStatsRepository) {
        this.stepDefs = stepDefs;
        this.playerRepository = playerRepository;
        this.gameRepository = gameRepository;
        this.scoreRepository = scoreRepository;
        this.playerGameStatsRepository = playerGameStatsRepository;
    }

    @Given("a clean player {string} with no stats for game {string}")
    public void aCleanPlayerWithNoStatsForGame(String username, String gameId) {
        Player player = playerRepository.findByUsername(username).orElseGet(Player::new);
        player.setUsername(username);
        player.setEmail(username + "@sample.app");
        player.setRawPassword(PASSWORD);
        player.encodePassword();
        player = playerRepository.save(player);

        scoreRepository.deleteAll(scoreRepository.findByPlayerId(player.getId()));
        playerGameStatsRepository.deleteAll(playerGameStatsRepository.findByPlayerId(player.getId()));
        ensureGame(gameId);
    }

    @When("{string} submits score {int} for game {string}")
    public void submitsScoreForGame(String username, int value, String gameId) throws Throwable {
        Game game = ensureGame(gameId);
        AuthenticationStepDefs.currentUsername = username;
        AuthenticationStepDefs.currentPassword = PASSWORD;
        AuthenticationStepDefs.currentToken = null;

        stepDefs.result = stepDefs.mockMvc.perform(
                post("/scores")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(stepDefs.mapper.writeValueAsString(Map.of(
                        "game", game.getUri(),
                        "scoreValue", value)))
                    .accept(MediaType.APPLICATION_JSON)
                    .with(AuthenticationStepDefs.authenticate()))
            .andExpect(status().isCreated());
    }

    @Then("the player game stats for {string} and {string} show plays {int} and best score {int}")
    public void thePlayerGameStatsShow(String username, String gameId, int plays, int bestScore) {
        Player player = playerRepository.findByUsername(username).orElseThrow();
        PlayerGameStats stats = playerGameStatsRepository
            .findByPlayerIdAndGameId(player.getId(), gameId)
            .orElseThrow();
        assertEquals(plays, stats.getPlaysCount());
        assertEquals(bestScore, stats.getBestScore());
        assertTrue(stats.getLastPlayedAt() != null);
    }

    private Game ensureGame(String id) {
        Game game = gameRepository.findById(id).orElseGet(Game::new);
        game.setId(id);
        game.setTitle("Stats " + id);
        game.setDescription("Stats game");
        game.setThumbnailUrl("https://example.com/" + id + ".png");
        game.setCategory("Casual");
        game.setIsActive(true);
        return stepDefs.asAdmin(() -> gameRepository.save(game));
    }
}
