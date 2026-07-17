package com.lysachenko.engine.controller;

import com.lysachenko.engine.controller.dto.GameStateResponse;
import com.lysachenko.engine.controller.dto.MoveRequest;
import com.lysachenko.engine.service.GameService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Core Tic Tac Toe rules API: game creation, move validation/application, and outcome lookup. This is the single source of truth for board
 * state - {@code game-session-service} drives gameplay entirely through these endpoints.
 */
@Tag(name = "Games", description = "Board state, move validation and outcome detection")
@RestController
@RequestMapping("/api/v1/games")
@RequiredArgsConstructor
public class GameController {

  private final GameService gameService;

  @Operation(summary = "Create a new game",
      description = "Registers a fresh, empty board under the given gameId. Fails if that id is already in use.")
  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public void createGame(@Parameter(description = "Caller-assigned identifier for the new game") @RequestParam String gameId) {
    gameService.createGame(gameId);
  }

  @Operation(summary = "Submit a move",
      description = "Places the given player's symbol on the board, validates it (bounds, cell occupancy, game not already finished), "
          + "and returns the resulting state.")
  @PostMapping("/{gameId}/move")
  public GameStateResponse move(
      @Parameter(description = "Game to move in") @PathVariable String gameId,
      @Valid @RequestBody MoveRequest request
  ) {
    var game = gameService.applyMove(gameId, request.player(), request.position());
    return GameStateResponse.from(game);
  }

  @Operation(summary = "Get the current game state", description = "Returns the board, status and metadata for an existing game.")
  @GetMapping("/{gameId}")
  public GameStateResponse getGame(@Parameter(description = "Game to look up") @PathVariable String gameId) {
    var game = gameService.getGame(gameId);
    return GameStateResponse.from(game);
  }
}
