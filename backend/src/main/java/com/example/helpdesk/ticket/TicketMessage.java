package com.example.helpdesk.ticket;

import java.time.Instant;

import com.example.helpdesk.auth.User;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** A reply from an agent. The user who created the ticket can read it. */
@Entity
@Table(name = "ticket_messages")
public class TicketMessage {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY)
	private Ticket ticket;

	@ManyToOne(fetch = FetchType.LAZY)
	private User author;

	private String body;

	private Instant createdAt;

	protected TicketMessage() {
	}

	TicketMessage(Ticket ticket, User author, String body) {
		this.ticket = ticket;
		this.author = author;
		this.body = body;
		this.createdAt = Instant.now();
	}

	public Long getId() {
		return id;
	}

	public User getAuthor() {
		return author;
	}

	public String getBody() {
		return body;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

}
