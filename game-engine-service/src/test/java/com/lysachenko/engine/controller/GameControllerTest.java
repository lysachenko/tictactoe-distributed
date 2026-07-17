package com.lysachenko.engine.controller;

import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lysachenko.common.Symbol;
import com.lysachenko.engine.exception.GameNotFoundException;
import com.lysachenko.engine.model.Game;
import com.lysachenko.engine.service.GameService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

@WebMvcTest(GameController.class)
class GameControllerTest {

  @Autowired
  private MockMvc mockMvc;

  @Autowired
  private ObjectMapper objectMapper;

  @MockitoBean
  private GameService gameService;

  @Test
  void createGame_returns201() throws Exception {
    String gameId = "game-1";
    doNothing().when(gameService).createGame(gameId);

    mockMvc.perform(post("/api/v1/games").param("gameId", gameId))
        .andExpect(status().isCreated());
  }

  @Test
  void getGame_returns404WhenMissing() throws Exception {
    when(gameService.getGame("missing")).thenThrow(new GameNotFoundException("missing"));

    mockMvc.perform(get("/api/v1/games/missing"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.error").value("NOT_FOUND"));
  }

  @Test
  void move_returns200WithUpdatedState() throws Exception {
    Game game = new Game("game-1");
    game.applyBoard("X________".toCharArray());
    when(gameService.applyMove("game-1", Symbol.X, 0)).thenReturn(game);

    String body = objectMapper.writeValueAsString(new com.lysachenko.engine.controller.dto.MoveRequest(Symbol.X, 0));

    mockMvc.perform(post("/api/v1/games/game-1/move")
            .contentType("application/json")
            .content(body))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.board").value("X________"));
  }

  @Test
  void move_returns400ForInvalidPayload() throws Exception {
    String body = "{\"player\":null,\"position\":99}";

    mockMvc.perform(post("/api/v1/games/game-1/move")
            .contentType("application/json")
            .content(body))
        .andExpect(status().isBadRequest());
  }
}
