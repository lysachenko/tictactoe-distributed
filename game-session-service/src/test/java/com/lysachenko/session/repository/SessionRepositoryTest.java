package com.lysachenko.session.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.lysachenko.common.Symbol;
import com.lysachenko.session.model.MoveRecord;
import com.lysachenko.session.model.Session;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

@DataJpaTest
class SessionRepositoryTest {

  @Autowired
  private SessionRepository repository;

  @Test
  void findById_returnsEmptyWhenMissing() {
    assertThat(repository.findById("unknown")).isEmpty();
  }

  @Test
  void save_thenFindById_returnsTheSameState() {
    Session session = new Session("session-1");
    session.setBoard("X________");

    repository.save(session);

    Session found = repository.findById("session-1").orElseThrow();
    assertThat(found.getSessionId()).isEqualTo("session-1");
    assertThat(found.getBoard()).isEqualTo("X________");
  }

  @Test
  void save_persistsMoveHistoryInOrder() {
    Session session = new Session("session-1");
    session.recordMove(new MoveRecord(Symbol.X, 0, Instant.now()));
    session.recordMove(new MoveRecord(Symbol.O, 4, Instant.now()));

    repository.save(session);

    Session found = repository.findById("session-1").orElseThrow();
    assertThat(found.getMoveHistory()).extracting(MoveRecord::position).containsExactly(0, 4);
  }

  @Test
  void repeatedSaves_onTheReturnedInstanceDoNotConflict() {
    String id = "session-1";
    Session session = repository.save(new Session(id));

    session.setBoard("X________");
    session = repository.save(session);

    session.setBoard("X___O____");
    repository.save(session);

    assertThat(repository.findById(id).orElseThrow().getBoard()).isEqualTo("X___O____");
  }
}
