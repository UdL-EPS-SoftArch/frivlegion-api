package com.frivlegion.platform.steps;

import com.frivlegion.platform.domain.Game;
import com.frivlegion.platform.domain.GameState;
import com.frivlegion.platform.domain.Player;
import com.frivlegion.platform.repository.GameRepository;
import com.frivlegion.platform.repository.GameStateRepository;
import com.frivlegion.platform.repository.PlayerRepository;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Issue #60: the iframe bridge must address a player's game state by game slug
 * ({@code findMine?gameId=}) instead of a numeric id, and still enforce ownership.
 */
public class GameStateSlugBridgeStepDefs {

    private static final String PASSWORD = "password123";

    private final StepDefs stepDefs;
    private final PlayerRepository playerRepository;
    private final GameRepository gameRepository;
    private final GameStateRepository gameStateRepository;

    private Game game;
    private GameState persistedState;
    private String selfHref;

    public GameStateSlugBridgeStepDefs(StepDefs stepDefs, PlayerRepository playerRepository,
                                       GameRepository gameRepository,
                                       GameStateRepository gameStateRepository) {
        this.stepDefs = stepDefs;
        this.playerRepository = playerRepository;
        this.gameRepository = gameRepository;
        this.gameStateRepository = gameStateRepository;
    }

    @Given("{string} has saved the game state for {string}")
    public void hasSavedTheGameStateFor(String username, String gameId) {
        Player owner = ensurePlayer(username);
        game = ensureGame(gameId);
        gameStateRepository.findByPlayerIdAndGameId(owner.getId(), gameId)
            .ifPresent(gameStateRepository::delete);

        GameState state = new GameState();
        state.setPlayer(owner);
        state.setGame(game);
        state.setPayload("{\"level\":1}");
        persistedState = gameStateRepository.save(state);
        selfHref = null;
    }

    @When("{string} requests their game state for game {string} by slug")
    public void requestsTheirGameStateBySlug(String username, String gameId) throws Throwable {
        loginAs(username);
        selfHref = null;
        stepDefs.result = stepDefs.mockMvc.perform(
                get("/gameStates/search/findMine")
                    .param("gameId", gameId)
                    .accept(MediaType.APPLICATION_JSON)
                    .with(AuthenticationStepDefs.authenticate()))
            .andDo(print());

        MvcResult result = stepDefs.result.andReturn();
        if (result.getResponse().getStatus() == 200) {
            String body = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
            if (!body.isBlank()) {
                JsonNode response = stepDefs.mapper.readTree(body);
                JsonNode href = response.path("_links").path("self").path("href");
                selfHref = href.isMissingNode() || href.isNull() ? null : href.asText();
            }
        }
    }

    @Then("the game state lookup succeeds with a self link")
    public void theGameStateLookupSucceedsWithASelfLink() throws Throwable {
        stepDefs.result.andExpect(status().isOk())
            .andExpect(jsonPath("$._links.self.href").exists());
    }

    @Then("the game state lookup returns payload {string}")
    public void theGameStateLookupReturnsPayload(String payload) throws Throwable {
        stepDefs.result.andExpect(jsonPath("$.payload").value(payload));
    }

    @Then("the self link addresses the persisted game state")
    public void theSelfLinkAddressesThePersistedGameState() {
        assertNotNull(selfHref, "The lookup must expose _links.self.href");
        assertTrue(selfHref.endsWith("/gameStates/" + persistedState.getId()),
            "Expected self link to address /gameStates/" + persistedState.getId() + " but was " + selfHref);
    }

    @Then("the game state lookup is not found")
    public void theGameStateLookupIsNotFound() throws Throwable {
        stepDefs.result.andExpect(status().isNotFound());
    }

    @When("{string} updates the looked up game state with payload {string} and player {string}")
    public void updatesTheLookedUpGameState(String username, String payload, String forgedPlayer) throws Throwable {
        assertNotNull(selfHref, "A previous lookup step must provide the self link");
        Player requestedOwner = ensurePlayer(forgedPlayer);
        loginAs(username);
        stepDefs.result = stepDefs.mockMvc.perform(
                patch(selfHref)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(body(payload, requestedOwner))
                    .characterEncoding(StandardCharsets.UTF_8)
                    .accept(MediaType.APPLICATION_JSON)
                    .with(AuthenticationStepDefs.authenticate()))
            .andDo(print());
    }

    @When("{string} replaces the looked up game state with payload {string}")
    public void replacesTheLookedUpGameState(String username, String payload) throws Throwable {
        assertNotNull(selfHref, "A previous lookup step must provide the self link");
        loginAs(username);
        stepDefs.result = stepDefs.mockMvc.perform(
                put(selfHref)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(body(payload, ensurePlayer(username)))
                    .characterEncoding(StandardCharsets.UTF_8)
                    .accept(MediaType.APPLICATION_JSON)
                    .with(AuthenticationStepDefs.authenticate()))
            .andDo(print());
    }

    @When("{string} updates the game state of {string} for {string} with payload {string}")
    public void updatesAnotherPlayersGameState(String intruder, String owner, String gameId, String payload)
            throws Throwable {
        Player forgedPlayer = ensurePlayer(intruder);
        ensurePlayer(owner);
        ensureGame(gameId);
        loginAs(intruder);
        stepDefs.result = stepDefs.mockMvc.perform(
                patch("/gameStates/{id}", persistedState.getId())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(body(payload, forgedPlayer))
                    .characterEncoding(StandardCharsets.UTF_8)
                    .accept(MediaType.APPLICATION_JSON)
                    .with(AuthenticationStepDefs.authenticate()))
            .andDo(print());
    }

    @Then("the game state update succeeds")
    public void theGameStateUpdateSucceeds() throws Throwable {
        stepDefs.result.andExpect(status().is2xxSuccessful());
    }

    @Then("the game state update is rejected")
    public void theGameStateUpdateIsRejected() throws Throwable {
        int status = stepDefs.result.andReturn().getResponse().getStatus();
        assertTrue(status == 403 || status == 404,
            "Expected the update to be denied (403) or hidden (404) but got " + status);
    }

    @Then("the game state for {string} and {string} has payload {string}")
    public void theGameStateHasPayload(String username, String gameId, String payload) {
        assertEquals(payload, storedState(username, gameId).getPayload());
    }

    @Then("the game state for {string} and {string} is still owned by {string}")
    public void theGameStateIsStillOwnedBy(String username, String gameId, String owner) {
        GameState stored = storedState(username, gameId);
        assertEquals(owner, stored.getPlayer().getUsername());
        assertEquals(playerRepository.findByUsername(owner).orElseThrow().getId(),
            stored.getPlayer().getId());
    }

    private String body(String payload, Player requestedPlayer) throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("payload", payload);
        body.put("player", requestedPlayer.getUri());
        if (game != null) {
            body.put("game", game.getUri());
        }
        return stepDefs.mapper.writeValueAsString(body);
    }

    private GameState storedState(String username, String gameId) {
        Player player = playerRepository.findByUsername(username).orElseThrow();
        return gameStateRepository.findByPlayerIdAndGameId(player.getId(), gameId).orElseThrow();
    }

    private void loginAs(String username) {
        ensurePlayer(username);
        AuthenticationStepDefs.currentUsername = username;
        AuthenticationStepDefs.currentPassword = PASSWORD;
        AuthenticationStepDefs.currentToken = null;
    }

    private Player ensurePlayer(String username) {
        Player player = playerRepository.findByUsername(username).orElseGet(Player::new);
        player.setUsername(username);
        player.setEmail(username + "@bridge.test");
        player.setRawPassword(PASSWORD);
        player.encodePassword();
        return playerRepository.save(player);
    }

    private Game ensureGame(String gameId) {
        Game existing = gameRepository.findById(gameId).orElseGet(Game::new);
        existing.setId(gameId);
        existing.setTitle("Bridge Game");
        existing.setDescription("Game used for game state slug bridge tests");
        existing.setThumbnailUrl("https://example.com/" + gameId + ".png");
        existing.setCategory("Casual");
        existing.setIsActive(true);
        return stepDefs.asAdmin(() -> gameRepository.save(existing));
    }
}
