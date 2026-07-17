package com.lysachenko.engine.model;

import com.lysachenko.common.Board;
import com.lysachenko.common.GameStatus;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Board is persisted as a 9-character string, index 0..8, row-major: 0 1 2 3 4 5 6 7 8 '_' denotes an empty cell.
 */
@Entity
@Getter
@Setter
@NoArgsConstructor
public class Game {

  @Id
  private String id;

  private String board;

  @Enumerated(EnumType.STRING)
  private GameStatus status;

  /**
   * Optimistic locking - protects against lost updates when concurrent move requests race for the same game.
   */
  @Version
  private Long version;

  public Game(String id) {
    this.id = id;
    this.board = emptyCellRow();
    this.status = GameStatus.IN_PROGRESS;
  }

  public char[] boardAsArray() {
    return board.toCharArray();
  }

  public void applyBoard(char[] cells) {
    this.board = new String(cells);
  }

  private static String emptyCellRow() {
    return String.valueOf(Board.EMPTY_CELL).repeat(Board.SIZE);
  }
}
