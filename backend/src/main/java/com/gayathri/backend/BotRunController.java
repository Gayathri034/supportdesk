package com.gayathri.backend;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.server.ResponseStatusException;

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


    @PostMapping("/api/runs/{id}/succeed")
    public BotRun succeedRun(@PathVariable Long id) {
        BotRun run = findRun(id);
        run.succeed();
        return botRunRepository.save(run);
    }

    @PostMapping("/api/runs/{id}/fail")
    public BotRun failRun(@PathVariable Long id, @RequestBody FailRunRequest request) {
        BotRun run = findRun(id);
        run.fail(request.errorMessage());
        return botRunRepository.save(run);
    }

    private BotRun findRun(Long id) {
        return botRunRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Run not found"));
    }
}