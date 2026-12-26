package com.gayathri.backend;

import java.time.Instant;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "bot_runs")
public class BotRun {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String botName;

    @Enumerated(EnumType.STRING)
    private RunStatus status;

    private Instant startedAt;
    private Instant finishedAt;
    private String errorMessage;

    protected BotRun() {
    }

    public BotRun(String botName) {
        this.botName = botName;
        this.status = RunStatus.STARTED;
        this.startedAt = Instant.now();
    }

    public void succeed() {
        this.status = RunStatus.SUCCEEDED;
        this.finishedAt = Instant.now();
    }

    public void fail(String errorMessage) {
        this.status = RunStatus.FAILED;
        this.finishedAt = Instant.now();
        this.errorMessage = errorMessage;
    }

    public void miss() {
        // this.status = RunStatus.MISSED;
    }

    public Long getId() { return id; }
    public String getBotName() { return botName; }
    public RunStatus getStatus() { return status; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getFinishedAt() { return finishedAt; }
    public String getErrorMessage() { return errorMessage; }
}
