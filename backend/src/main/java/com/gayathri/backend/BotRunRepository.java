package com.gayathri.backend;

import java.time.Instant;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface BotRunRepository extends JpaRepository<BotRun, Long> {

    List<BotRun> findByStatusAndStartedAtBefore(RunStatus status, Instant time);
}
