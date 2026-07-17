package com.lysachenko.session.client;

import com.lysachenko.common.Symbol;
import com.lysachenko.session.client.dto.EngineGameStateResponse;
import com.lysachenko.session.client.dto.EngineMoveRequest;
import com.lysachenko.session.exception.GameEngineCommunicationException;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

@Component
@RequiredArgsConstructor
public class GameEngineClient {

  private static final String CREATE_GAME_PATH = "/api/v1/games";
  private static final String SUBMIT_MOVE_PATH = CREATE_GAME_PATH + "/{gameId}/move";
  private static final String GET_GAME_PATH = CREATE_GAME_PATH + "/{gameId}";

  private static final String GAME_ID_PARAM = "gameId";

  private final RestClient restClient;

  public void createGame(String gameId) {
    execute("create game", gameId,
        () -> restClient.post()
            .uri(uriBuilder -> uriBuilder.path(CREATE_GAME_PATH).queryParam(GAME_ID_PARAM, gameId).build())
            .retrieve()
            .body(EngineGameStateResponse.class)
    );
  }

  public EngineGameStateResponse submitMove(String gameId, Symbol player, int position) {
    return execute("submit move", gameId,
        () -> restClient.post()
            .uri(SUBMIT_MOVE_PATH, gameId)
            .body(new EngineMoveRequest(player, position))
            .retrieve()
            .body(EngineGameStateResponse.class)
    );
  }

  public EngineGameStateResponse getGame(String gameId) {
    return execute("fetch game state", gameId,
        () -> restClient.get()
            .uri(GET_GAME_PATH, gameId)
            .retrieve()
            .body(EngineGameStateResponse.class)
    );
  }

  private <T> T execute(String action, String gameId, Supplier<T> call) {
    try {
      return call.get();
    } catch (RestClientException e) {
      throw translate(action, gameId, e);
    }
  }

  private GameEngineCommunicationException translate(String action, String gameId, RestClientException e) {
    String detail = e instanceof RestClientResponseException responseException
        ? "HTTP " + responseException.getStatusCode()
        : e.getClass().getSimpleName();
    return new GameEngineCommunicationException("Failed to " + action + " for game " + gameId + ": " + detail, e);
  }
}
