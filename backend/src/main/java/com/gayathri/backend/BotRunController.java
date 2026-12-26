package com.gayathri.backend;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BotRunController {

    private final BotRunService botRunService;

    public BotRunController(BotRunService botRunService) {
        this.botRunService = botRunService;
    }

    @GetMapping("/api/runs")
    public List<BotRun> getRuns() {
        return botRunService.getRuns();
    }

    @PostMapping("/api/runs")
    @ResponseStatus(HttpStatus.CREATED)
    public BotRun startRun(@RequestBody StartRunRequest request) {
        return botRunService.start(request.botName());
    }

    @PostMapping("/api/runs/{id}/succeed")
    public BotRun succeedRun(@PathVariable Long id) {
        return botRunService.succeed(id);
    }

    @PostMapping("/api/runs/{id}/fail")
    public BotRun failRun(@PathVariable Long id, @RequestBody FailRunRequest request) {
        return botRunService.fail(id, request.errorMessage());
    }
}
