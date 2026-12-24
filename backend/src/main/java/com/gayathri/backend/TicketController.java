package com.gayathri.backend;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TicketController {

    @GetMapping("/api/tickets")
    public List<Ticket> getTickets() {
            return List.of(
              new Ticket(1L, "Laptop won't start", "OPEN"),
              new Ticket(2L, "Credentials are not working", "IN_PROGRESS")
        );
        
    }
}