package com.lysachenko.session.model;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class Session {

  @Id
  private String sessionId;
  private String gameId;
  private Instant createdAt;

  @Enumerated(EnumType.STRING)
  private SessionStatus status;

  private String board;

  // EAGER: each save()/findById() runs in its own short transaction (see SessionRepository), so the entity is
  // detached by the time SessionService reads moveHistory - a LAZY collection would throw LazyInitializationException.
  @ElementCollection(fetch = FetchType.EAGER)
  @CollectionTable(name = "session_move_history", joinColumns = @JoinColumn(name = "session_id"))
  @OrderColumn(name = "move_index")
  private final List<MoveRecord> moveHistory = new ArrayList<>();

  private String errorMessage;

  /**
   * Optimistic locking - defense in depth alongside {@link com.lysachenko.session.service.SessionService}'s per-sessionId
   * {@code LockRegistry} lock, in case this service is ever scaled to multiple instances (where an in-JVM lock alone wouldn't help).
   */
  @Version
  private Long version;

  public Session(String sessionId) {
    this.sessionId = sessionId;
    this.gameId = sessionId; // sessionId doubles as gameId, per assignment spec
    this.createdAt = Instant.now();
    this.status = SessionStatus.CREATED;
    this.board = "_________";
  }

  public void recordMove(MoveRecord move) {
    moveHistory.add(move);
  }

  public List<MoveRecord> getMoveHistory() {
    return Collections.unmodifiableList(moveHistory);
  }
}
