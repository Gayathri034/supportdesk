package com.gayathri.backend;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class BotRunServiceTest {

    private static final String TITLE = "job-watch failed: Site is down";

    private final BotRunRepository runs = mock(BotRunRepository.class);
    private final TicketRepository tickets = mock(TicketRepository.class);
    private final BotRunService service = new BotRunService(runs, tickets, Duration.ofMinutes(30));

    @BeforeEach
    void setUp() {
        when(runs.findById(1L)).thenReturn(Optional.of(new BotRun("job-watch")));
    }

    @Test
    void firstFailureOpensATicket() {
        service.fail(1L, "Site is down");

        ArgumentCaptor<Ticket> saved = ArgumentCaptor.forClass(Ticket.class);
        verify(tickets).save(saved.capture());
        assertEquals(TITLE, saved.getValue().getTitle());
        assertEquals("OPEN", saved.getValue().getStatus());
    }

    @Test
    void repeatFailureRaisesTheCount() {
        Ticket openTicket = new Ticket(TITLE, "OPEN");
        when(tickets.findFirstByTitleAndStatusNotOrderByIdAsc(TITLE, "CLOSED")).thenReturn(Optional.of(openTicket));

        service.fail(1L, "Site is down");

        assertEquals(2, openTicket.getOccurrenceCount());
    }

    @Test
    void silentRunIsMarkedAndOpensATicket() {
        BotRun silentRun = new BotRun("invoice-bot");
        when(runs.findByStatusAndStartedAtBefore(eq(RunStatus.STARTED), any())).thenReturn(List.of(silentRun));

        service.findSilentRuns();

        assertEquals(RunStatus.YOUR_STATUS, silentRun.getStatus());
        verify(tickets).save(any(Ticket.class));
    }
}
