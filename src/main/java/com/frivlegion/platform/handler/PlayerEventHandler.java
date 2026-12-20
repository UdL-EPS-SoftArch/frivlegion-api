package com.frivlegion.platform.handler;

import com.frivlegion.platform.domain.Player;
import com.frivlegion.platform.repository.GameStateRepository;
import com.frivlegion.platform.repository.PlayerGameStatsRepository;
import com.frivlegion.platform.repository.RecordRepository;
import com.frivlegion.platform.repository.ScoreRepository;
import com.frivlegion.platform.security.CurrentPlayer;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.rest.core.annotation.HandleAfterSave;
import org.springframework.data.rest.core.annotation.HandleBeforeCreate;
import org.springframework.data.rest.core.annotation.HandleBeforeDelete;
import org.springframework.data.rest.core.annotation.HandleBeforeSave;
import org.springframework.data.rest.core.annotation.RepositoryEventHandler;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.ContentCachingRequestWrapper;
import org.springframework.web.util.WebUtils;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;

@Component
@RepositoryEventHandler
public class PlayerEventHandler {

    private static final int MIN_PASSWORD_LENGTH = 8;
    private static final int MAX_PASSWORD_LENGTH = 256;
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private final ScoreRepository scoreRepository;
    private final GameStateRepository gameStateRepository;
    private final RecordRepository recordRepository;
    private final PlayerGameStatsRepository playerGameStatsRepository;
    private final CurrentPlayer currentPlayer;

    public PlayerEventHandler(ScoreRepository scoreRepository,
                              GameStateRepository gameStateRepository,
                              RecordRepository recordRepository,
                              PlayerGameStatsRepository playerGameStatsRepository,
                              CurrentPlayer currentPlayer) {
        this.scoreRepository = scoreRepository;
        this.gameStateRepository = gameStateRepository;
        this.recordRepository = recordRepository;
        this.playerGameStatsRepository = playerGameStatsRepository;
        this.currentPlayer = currentPlayer;
    }

    /** Registration only goes through POST /auth/register, which validates and issues a JWT (#40). */
    @HandleBeforeCreate
    public void handlePlayerPreCreate(Player player) {
        throw new ResponseStatusException(HttpStatus.METHOD_NOT_ALLOWED,
            "Players are created through POST /auth/register");
    }

    /** Profile self-service (#29): only the player themselves or an admin. */
    @HandleBeforeSave
    public void handlePlayerPreSave(Player player) {
        currentPlayer.requireSelfOrAdmin(player);
        applyPasswordFromRequest(player);
        player.encodePassword();
    }

    /**
     * The password is {@code @Transient}, so Spring Data REST drops it when merging a PATCH
     * (#72). Read it back from the cached raw body and validate it here.
     */
    private void applyPasswordFromRequest(Player player) {
        String rawPassword = rawPasswordFromRequest();
        if (rawPassword == null || rawPassword.isBlank()) {
            return;
        }
        if (rawPassword.length() < MIN_PASSWORD_LENGTH || rawPassword.length() > MAX_PASSWORD_LENGTH) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "password: size must be between " + MIN_PASSWORD_LENGTH + " and " + MAX_PASSWORD_LENGTH);
        }
        player.setRawPassword(rawPassword);
    }

    private String rawPasswordFromRequest() {
        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
        if (!(attributes instanceof ServletRequestAttributes servletAttributes)) {
            return null;
        }
        HttpServletRequest request = servletAttributes.getRequest();
        ContentCachingRequestWrapper wrapper =
            WebUtils.getNativeRequest(request, ContentCachingRequestWrapper.class);
        if (wrapper == null) {
            return null;
        }
        byte[] body = wrapper.getContentAsByteArray();
        if (body.length == 0) {
            return null;
        }
        try {
            JsonNode node = OBJECT_MAPPER.readTree(new String(body, StandardCharsets.UTF_8));
            JsonNode password = node.get("password");
            return password != null && password.isTextual() ? password.asText() : null;
        } catch (RuntimeException exception) {
            return null;
        }
    }

    /** Account deletion (#29): only the player or an admin; their data goes with them. */
    @HandleBeforeDelete
    public void handlePlayerPreDelete(Player player) {
        currentPlayer.requireSelfOrAdmin(player);
        playerGameStatsRepository.deleteAll(playerGameStatsRepository.findByPlayerId(player.getId()));
        scoreRepository.deleteAll(scoreRepository.findByPlayerId(player.getId()));
        gameStateRepository.deleteAll(gameStateRepository.findByPlayerId(player.getId()));
        recordRepository.deleteAll(recordRepository.findByOwnedById(player.getId()));
    }

    @HandleAfterSave
    public void clearRawPassword(Player player) {
        player.setRawPassword(null);
    }
}
