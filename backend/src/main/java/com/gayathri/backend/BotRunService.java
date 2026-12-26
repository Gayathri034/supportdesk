package com.gayathri.backend;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class BotRunService {

    private final BotRunRepository botRunRepository;
    private final TicketRepository ticketRepository;
    private final Duration missedAfter;

    public BotRunService(BotRunRepository botRunRepository, TicketRepository ticketRepository,
                         @Value("${supportdesk.missed-after:30m}") Duration missedAfter) {
        this.botRunRepository = botRunRepository;
        this.ticketRepository = ticketRepository;
        this.missedAfter = missedAfter;
    }

    public List<BotRun> getRuns() {
        return botRunRepository.findAll();
    }

    public BotRun start(String botName) {
        return botRunRepository.save(new BotRun(botName));
    }

    @Transactional
    public BotRun succeed(Long id) {
        BotRun run = findRun(id);
        run.succeed();
        return botRunRepository.save(run);
    }

    @Transactional
    public BotRun fail(Long id, String errorMessage) {
        BotRun run = findRun(id);
        run.fail(errorMessage);
        reportProblem(run.getBotName() + " failed: " + errorMessage);
        return botRunRepository.save(run);
    }

    @Scheduled(fixedDelay = 60_000)
    @Transactional
    public void findSilentRuns() {
        Instant limit = Instant.now().minus(missedAfter);
        for (BotRun run : botRunRepository.findByStatusAndStartedAtBefore(RunStatus.STARTED, limit)) {
            run.miss();
            botRunRepository.save(run);
            reportProblem(run.getBotName() + " went silent: started but never finished");
        }
    }

    private void reportProblem(String title) {
        Ticket ticket = ticketRepository.findFirstByTitleAndStatusNotOrderByIdAsc(title, "CLOSED").orElse(null);
        if (ticket == null) {
            ticketRepository.save(new Ticket(title, "OPEN"));
        } else {
            ticket.addOccurrence();
            ticketRepository.save(ticket);
        }
    }

    private BotRun findRun(Long id) {
        return botRunRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Run not found"));
    }
}
