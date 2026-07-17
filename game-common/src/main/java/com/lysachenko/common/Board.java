package com.lysachenko.common;

/**
 * Shared Tic Tac Toe board layout: 9 cells, row-major index 0..8, '_' denotes an empty cell.
 */
public final class Board {

  public static final int SIZE = 9;
  public static final char EMPTY_CELL = '_';

  public static final int[][] WINNING_LINES = {
      {0, 1, 2}, {3, 4, 5}, {6, 7, 8}, // rows
      {0, 3, 6}, {1, 4, 7}, {2, 5, 8}, // columns
      {0, 4, 8}, {2, 4, 6}             // diagonals
  };

  private Board() {
  }
}
