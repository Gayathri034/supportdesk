package com.gayathri.backend;

import org.hibernate.annotations.ColumnDefault;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "tickets")
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String title;
    private String status;

    @ColumnDefault("1")
    private int occurrenceCount = 1;

    protected Ticket() {
    }

    public Ticket(String title, String status) {
        this.title = title;
        this.status = status;
    }

    public void addOccurrence() {
        this.occurrenceCount = this.occurrenceCount + 1;
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getStatus() { return status; }
    public int getOccurrenceCount() { return occurrenceCount; }
}
