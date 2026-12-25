package com.gayathri.backend;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BotRunController {

    private final BotRunRepository botRunRepository;

    public BotRunController(BotRunRepository botRunRepository) {
        this.botRunRepository = botRunRepository;
    }

    @GetMapping("/api/runs")
    public List<BotRun> getRuns() {
        return botRunRepository.findAll();
    }

    @PostMapping("/api/runs")
    @ResponseStatus(HttpStatus.CREATED)
    public BotRun startRun(@RequestBody StartRunRequest request) {
           BotRun run = new BotRun(request.botName());
           return botRunRepository.save(run);
    }
}