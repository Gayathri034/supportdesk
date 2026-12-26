package com.gayathri.backend;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface TicketRepository extends JpaRepository<Ticket, Long> {

    Optional<Ticket> findFirstByTitleAndStatusNotOrderByIdAsc(String title, String status);
}
