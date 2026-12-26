package com.gayathri.backend;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class BotRunService {

    private final BotRunRepository botRunRepository;
    private final TicketRepository ticketRepository;

    public BotRunService(BotRunRepository botRunRepository, TicketRepository ticketRepository) {
        this.botRunRepository = botRunRepository;
        this.ticketRepository = ticketRepository;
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
        String title = run.getBotName() + " failed: " + errorMessage;
        Ticket ticket = ticketRepository.findFirstByTitleAndStatusNotOrderByIdAsc(title, "CLOSED").orElse(null);
        if (ticket == null) {
            ticketRepository.save(new Ticket(title, "OPEN"));
        } else {
            ticket.addOccurrence();
            ticketRepository.save(ticket);
        }
        return botRunRepository.save(run);
    }

    private BotRun findRun(Long id) {
        return botRunRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Run not found"));
    }
}
