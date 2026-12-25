package com.gayathri.backend;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TicketController {

    private final List<Ticket> tickets = new CopyOnWriteArrayList<>();
    private final AtomicLong lastId = new AtomicLong();

    @GetMapping("/api/tickets")
    public List<Ticket> getTickets() {
        return tickets;
    }

    @PostMapping("/api/tickets")
    @ResponseStatus(HttpStatus.CREATED)
    public Ticket createTicket(@RequestBody CreateTicketRequest request) {
        Long id = lastId.incrementAndGet();
        Ticket ticket = new Ticket(id, request.title(), "OPEN");
        tickets.add(ticket);
        return ticket;
    }
}