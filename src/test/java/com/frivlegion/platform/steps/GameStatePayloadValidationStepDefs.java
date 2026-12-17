package com.frivlegion.platform.steps;

import com.frivlegion.platform.domain.Game;
import com.frivlegion.platform.domain.GameState;
import com.frivlegion.platform.domain.Player;
import com.frivlegion.platform.repository.GameRepository;
import com.frivlegion.platform.repository.GameStateRepository;
import com.frivlegion.platform.repository.PlayerRepository;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class GameStatePayloadValidationStepDefs {

    private static final String PASSWORD = "password";

    private final StepDefs stepDefs;
    private final GameRepository gameRepository;
    private final PlayerRepository playerRepository;
    private final GameStateRepository gameStateRepository;

    private GameState gameState;
    /** ETag of the state as it was first saved: becomes stale once another tab saves. */
    private String initialETag;

    public GameStatePayloadValidationStepDefs(StepDefs stepDefs, GameRepository gameRepository,
                                              PlayerRepository playerRepository,
                                              GameStateRepository gameStateRepository) {
        this.stepDefs = stepDefs;
        this.gameRepository = gameRepository;
        this.playerRepository = playerRepository;
        this.gameStateRepository = gameStateRepository;
    }

    @Given("{string} has a saved game state for {string}")
    public void hasASavedGameStateFor(String username, String gameId) throws Throwable {
        Player owner = ensurePlayer(username);
        Game game = ensureGame(gameId);
        gameStateRepository.findByPlayerIdAndGameId(owner.getId(), gameId)
            .ifPresent(gameStateRepository::delete);

        GameState state = new GameState();
        state.setPlayer(owner);
        state.setGame(game);
        state.setPayload("{\"level\":1}");
        gameState = gameStateRepository.save(state);

        loginAs(username);
        initialETag = currentETag();
    }

    @And("another tab has already saved payload {string} for that game state")
    public void anotherTabHasAlreadySaved(String payload) throws Throwable {
        perform(patch("/gameStates/{id}", gameState.getId())
            .header(HttpHeaders.IF_MATCH, initialETag)
            .content(body(payload)))
            .andExpect(status().isOk());
    }

    @When("{string} saves a new game state for {string} with payload {string}")
    public void savesANewGameState(String username, String gameId, String payload) throws Throwable {
        Game game = ensureGame(gameId);
        loginAs(username);
        Map<String, Object> body = new HashMap<>();
        body.put("game", game.getUri());
        body.put("payload", payload);
        stepDefs.result = perform(post("/gameStates").content(stepDefs.mapper.writeValueAsString(body)));
    }

    @When("{string} updates that game state with payload {string} using its current ETag")
    public void updatesWithCurrentETag(String username, String payload) throws Throwable {
        loginAs(username);
        stepDefs.result = perform(patch("/gameStates/{id}", gameState.getId())
            .header(HttpHeaders.IF_MATCH, currentETag())
            .content(body(payload)));
    }

    @When("{string} updates that game state with payload {string} using its previous ETag")
    public void updatesWithPreviousETag(String username, String payload) throws Throwable {
        loginAs(username);
        stepDefs.result = perform(patch("/gameStates/{id}", gameState.getId())
            .header(HttpHeaders.IF_MATCH, initialETag)
            .content(body(payload)));
    }

    @When("{string} updates that game state with a JSON payload of {int} characters")
    public void updatesWithAJsonPayloadOfLength(String username, int length) throws Throwable {
        // A JSON string literal: two quotes around (length - 2) characters.
        String payload = "\"" + "a".repeat(length - 2) + "\"";
        assertEquals(length, payload.length());
        loginAs(username);
        stepDefs.result = perform(patch("/gameStates/{id}", gameState.getId()).content(body(payload)));
    }

    @When("{string} reads that game state")
    public void readsThatGameState(String username) throws Throwable {
        loginAs(username);
        stepDefs.result = perform(get("/gameStates/{id}", gameState.getId()));
    }

    @Then("the response has an ETag header")
    public void theResponseHasAnETagHeader() throws Throwable {
        stepDefs.result.andExpect(header().exists(HttpHeaders.ETAG));
    }

    @Then("the saved game state still has payload {string}")
    public void theSavedGameStateStillHasPayload(String payload) {
        GameState stored = gameStateRepository.findByPlayerIdAndGameId(
                gameState.getPlayer().getId(), gameState.getGame().getId())
            .orElseThrow();
        assertEquals(payload, stored.getPayload());
    }

    private String currentETag() throws Exception {
        String eTag = perform(get("/gameStates/{id}", gameState.getId()))
            .andReturn().getResponse().getHeader(HttpHeaders.ETAG);
        assertNotNull(eTag, "GET /gameStates/{id} must expose an ETag");
        return eTag;
    }

    private String body(String payload) throws Exception {
        return stepDefs.mapper.writeValueAsString(Map.of("payload", payload));
    }

    private ResultActions perform(MockHttpServletRequestBuilder request) throws Exception {
        return stepDefs.mockMvc.perform(request
                .contentType(MediaType.APPLICATION_JSON)
                .characterEncoding(StandardCharsets.UTF_8)
                .accept(MediaType.APPLICATION_JSON)
                .with(AuthenticationStepDefs.authenticate()))
            .andDo(print());
    }

    private void loginAs(String username) {
        AuthenticationStepDefs.currentUsername = username;
        AuthenticationStepDefs.currentPassword = PASSWORD;
        AuthenticationStepDefs.currentToken = null;
    }

    private Player ensurePlayer(String username) {
        Player player = playerRepository.findByUsername(username).orElseGet(Player::new);
        player.setUsername(username);
        player.setEmail(username + "@sample.app");
        player.setRawPassword(PASSWORD);
        player.encodePassword();
        return playerRepository.save(player);
    }

    private Game ensureGame(String id) {
        Game game = gameRepository.findById(id).orElseGet(Game::new);
        game.setId(id);
        game.setTitle(id);
        game.setDescription("Payload validation game");
        game.setThumbnailUrl("https://example.com/" + id + ".png");
        game.setCategory("Adventure");
        game.setIsActive(true);
        return stepDefs.asAdmin(() -> gameRepository.save(game));
    }
}
