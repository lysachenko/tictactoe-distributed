package com.lysachenko.engine.repository;

import com.lysachenko.engine.model.Game;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GameRepository extends JpaRepository<Game, String> {

}
