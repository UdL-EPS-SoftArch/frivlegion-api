package com.frivlegion.platform.steps;

import com.frivlegion.platform.domain.Game;
import com.frivlegion.platform.domain.GameState;
import com.frivlegion.platform.domain.Player;
import com.frivlegion.platform.domain.Score;
import com.frivlegion.platform.repository.GameRepository;
import com.frivlegion.platform.repository.GameStateRepository;
import com.frivlegion.platform.repository.PlayerRepository;
import com.frivlegion.platform.repository.ScoreRepository;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Issue #59: executable examples of the documented REST/HAL write contract.
 * The bodies below match {@code docs/rest-write-contract.md} exactly.
 */
public class RestWriteContractStepDefs {

    private static final String BASE = "http://localhost:8080";
    private static final MediaType HAL_JSON = MediaType.valueOf("application/hal+json");
    private static final String PASSWORD = "password123";
    private static final String FORGED_TIMESTAMP = "2000-01-01T00:00:00";

    private final StepDefs stepDefs;
    private final PlayerRepository playerRepository;
    private final GameRepository gameRepository;
    private final ScoreRepository scoreRepository;
    private final GameStateRepository gameStateRepository;

    private Player player;
    private Player otherPlayer;
    private Game game;
    private String alpsBody;
    private Long lastScoreId;
    private String gameStateSelfHref;

    public RestWriteContractStepDefs(StepDefs stepDefs, PlayerRepository playerRepository,
                                     GameRepository gameRepository, ScoreRepository scoreRepository,
                                     GameStateRepository gameStateRepository) {
        this.stepDefs = stepDefs;
        this.playerRepository = playerRepository;
        this.gameRepository = gameRepository;
        this.scoreRepository = scoreRepository;
        this.gameStateRepository = gameStateRepository;
    }

    @Given("a contract player is authenticated")
    public void aContractPlayerIsAuthenticated() {
        player = ensurePlayer("contract-player");
        otherPlayer = ensurePlayer("contract-other");
        loginAs(player.getUsername());
    }

    @Given("the contract catalog contains game {string}")
    public void theContractCatalogContainsGame(String gameId) {
        game = ensureGame(gameId);
        gameStateRepository.findByPlayerIdAndGameId(player.getId(), gameId)
            .ifPresent(gameStateRepository::delete);
        gameStateSelfHref = null;
    }

    @When("the player posts the documented score body for game {string} with value {int}")
    public void postsTheDocumentedScoreBody(String gameId, int value) throws Throwable {
        Map<String, Object> body = new HashMap<>();
        body.put("scoreValue", value);
        body.put("game", absoluteGameUri(gameId));
        performPost("/scores", body);
        captureScoreId();
    }

    @When("the player posts a score body forging player and achievedAt for game {string} with value {int}")
    public void postsAForgedScoreBody(String gameId, int value) throws Throwable {
        Map<String, Object> body = new HashMap<>();
        body.put("scoreValue", value);
        body.put("game", absoluteGameUri(gameId));
        body.put("player", otherPlayer.getUri());
        body.put("achievedAt", FORGED_TIMESTAMP);
        performPost("/scores", body);
        captureScoreId();
    }

    @When("the player posts the documented game state body for game {string} with payload {string}")
    public void postsTheDocumentedGameStateBody(String gameId, String payload) throws Throwable {
        Map<String, Object> body = new HashMap<>();
        body.put("game", absoluteGameUri(gameId));
        body.put("payload", payload);
        performPost("/gameStates", body);
        captureGameState();
    }

    @When("the player patches the documented game state body for game {string} with payload {string}")
    public void patchesTheDocumentedGameStateBody(String gameId, String payload) throws Throwable {
        assertNotNull(gameStateSelfHref, "A previous POST must return the state self link");
        Map<String, Object> body = new HashMap<>();
        body.put("game", absoluteGameUri(gameId));
        body.put("payload", payload);
        stepDefs.result = stepDefs.mockMvc.perform(
                patch(gameStateSelfHref)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(stepDefs.mapper.writeValueAsString(body))
                    .characterEncoding(StandardCharsets.UTF_8)
                    .accept(HAL_JSON)
                    .with(AuthenticationStepDefs.authenticate()))
            .andDo(print());
    }

    @Then("the score creation returns 201")
    public void theScoreCreationReturns201() throws Throwable {
        stepDefs.result.andExpect(status().isCreated());
    }

    @Then("the score HAL representation reports scoreValue {int}")
    public void theScoreHalRepresentationReportsScoreValue(int value) throws Throwable {
        stepDefs.result.andExpect(jsonPath("$.scoreValue").value(value));
    }

    @Then("the score game link is an absolute URI")
    public void theScoreGameLinkIsAbsolute() throws Throwable {
        stepDefs.result.andExpect(jsonPath("$._links.game.href", startsWith("http")));
    }

    @Then("the score player link is an absolute URI")
    public void theScorePlayerLinkIsAbsolute() throws Throwable {
        stepDefs.result.andExpect(jsonPath("$._links.player.href", startsWith("http")));
    }

    @Then("the score was recorded for game {string}")
    public void theScoreWasRecordedForGame(String gameId) {
        Score stored = scoreRepository.findById(requireScoreId()).orElseThrow();
        assertEquals(gameId, stored.getGame().getId());
    }

    @Then("the score is owned by the authenticated player")
    public void theScoreIsOwnedByTheAuthenticatedPlayer() {
        Score stored = scoreRepository.findById(requireScoreId()).orElseThrow();
        assertEquals(player.getId(), stored.getPlayer().getId());
    }

    @Then("the score achievedAt is not the forged timestamp")
    public void theScoreAchievedAtIsNotTheForgedTimestamp() {
        Score stored = scoreRepository.findById(requireScoreId()).orElseThrow();
        assertNotNull(stored.getAchievedAt());
        assertNotEquals(FORGED_TIMESTAMP, stored.getAchievedAt().toString());
    }

    @Then("the game state creation returns 201")
    public void theGameStateCreationReturns201() throws Throwable {
        stepDefs.result.andExpect(status().isCreated());
    }

    @Then("the game state update returns 200")
    public void theGameStateUpdateReturns200() throws Throwable {
        stepDefs.result.andExpect(status().isOk());
    }

    @Then("the game state HAL representation reports payload {string}")
    public void theGameStateHalRepresentationReportsPayload(String payload) throws Throwable {
        stepDefs.result.andExpect(jsonPath("$.payload").value(payload));
    }

    @Then("the game state exposes a server-managed updatedAt")
    public void theGameStateExposesUpdatedAt() throws Throwable {
        stepDefs.result.andExpect(jsonPath("$.updatedAt").exists());
    }

    @Then("the game state player link is an absolute URI")
    public void theGameStatePlayerLinkIsAbsolute() throws Throwable {
        stepDefs.result.andExpect(jsonPath("$._links.player.href", startsWith("http")));
    }

    @Then("the game state was recorded for game {string}")
    public void theGameStateWasRecordedForGame(String gameId) {
        GameState stored = storedGameState(gameId);
        assertEquals(gameId, stored.getGame().getId());
    }

    @Then("the game state is owned by the authenticated player")
    public void theGameStateIsOwnedByTheAuthenticatedPlayer() {
        GameState stored = storedGameState(game.getId());
        assertEquals(player.getId(), stored.getPlayer().getId());
    }

    private GameState storedGameState(String gameId) {
        return gameStateRepository.findByPlayerIdAndGameId(player.getId(), gameId).orElseThrow();
    }

    @When("a client requests the ALPS profile for {string}")
    public void aClientRequestsTheAlpsProfileFor(String resource) throws Throwable {
        MvcResult result = stepDefs.mockMvc.perform(
                get("/profile/{resource}", resource)
                    .accept(MediaType.valueOf("application/alps+json")))
            .andDo(print())
            .andExpect(status().isOk())
            .andReturn();
        alpsBody = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    @Then("the ALPS profile documents field {string}")
    public void theAlpsProfileDocumentsField(String field) {
        assertNotNull(alpsBody, "A previous step must request an ALPS profile");
        assertTrue(alpsBody.contains("\"name\" : \"" + field + "\""),
            "ALPS descriptor is missing the field " + field);
    }

    @Then("the ALPS profile documents the description {string}")
    public void theAlpsProfileDocumentsTheDescription(String description) {
        assertNotNull(alpsBody, "A previous step must request an ALPS profile");
        assertTrue(alpsBody.contains(description),
            "ALPS descriptor is missing the description: " + description);
    }

    @Then("the ALPS profile documents the read-only owner")
    public void theAlpsProfileDocumentsTheReadOnlyOwner() {
        assertNotNull(alpsBody, "A previous step must request an ALPS profile");
        assertTrue(alpsBody.contains("READ_ONLY owner taken from the JWT"),
            "ALPS descriptor must mark the player as READ_ONLY");
    }

    private void performPost(String path, Map<String, Object> body) throws Exception {
        stepDefs.result = stepDefs.mockMvc.perform(
                post(path)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(stepDefs.mapper.writeValueAsString(body))
                    .characterEncoding(StandardCharsets.UTF_8)
                    .accept(HAL_JSON)
                    .with(AuthenticationStepDefs.authenticate()))
            .andDo(print());
    }

    private void captureScoreId() throws Exception {
        JsonNode response = responseBody();
        if (response != null) {
            lastScoreId = idFromResponse(response);
        }
    }

    private void captureGameState() throws Exception {
        JsonNode response = responseBody();
        if (response != null) {
            JsonNode href = response.path("_links").path("self").path("href");
            gameStateSelfHref = href.isMissingNode() || href.isNull() ? null : href.asText();
        }
    }

    /** SDR hides {@code id} on the representation; derive it from {@code uri} or the self link. */
    private Long idFromResponse(JsonNode response) {
        JsonNode uri = response.path("uri");
        String location = !uri.isMissingNode() && !uri.isNull()
            ? uri.asText()
            : response.path("_links").path("self").path("href").asText("");
        int slash = location.lastIndexOf('/');
        return slash >= 0 ? Long.valueOf(location.substring(slash + 1)) : null;
    }

    private JsonNode responseBody() throws Exception {
        MvcResult result = stepDefs.result.andReturn();
        if (result.getResponse().getStatus() / 100 != 2) {
            return null;
        }
        String body = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        return body.isBlank() ? null : stepDefs.mapper.readTree(body);
    }

    private Long requireScoreId() {
        assertNotNull(lastScoreId, "The score response must expose an id");
        return lastScoreId;
    }

    private String absoluteGameUri(String gameId) {
        return BASE + "/games/" + gameId;
    }

    private void loginAs(String username) {
        AuthenticationStepDefs.currentUsername = username;
        AuthenticationStepDefs.currentPassword = PASSWORD;
        AuthenticationStepDefs.currentToken = null;
    }

    private Player ensurePlayer(String username) {
        Player existing = playerRepository.findByUsername(username).orElseGet(Player::new);
        existing.setUsername(username);
        existing.setEmail(username + "@contract.test");
        existing.setRawPassword(PASSWORD);
        existing.encodePassword();
        return playerRepository.save(existing);
    }

    private Game ensureGame(String gameId) {
        Game existing = gameRepository.findById(gameId).orElseGet(Game::new);
        existing.setId(gameId);
        existing.setTitle("Contract Game");
        existing.setDescription("Game used for the documented write contract");
        existing.setThumbnailUrl("https://example.com/" + gameId + ".png");
        existing.setGameUrl("/minigames/" + gameId + "/index.html");
        existing.setCategory("Casual");
        existing.setIsActive(true);
        return stepDefs.asAdmin(() -> gameRepository.save(existing));
    }
}
