package com.example.helpdesk.ticket;

import java.util.function.Consumer;

import com.example.helpdesk.auth.Role;
import com.example.helpdesk.auth.User;
import com.example.helpdesk.auth.UserRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Every change to a ticket goes through here. */
@Service
class TicketService {

	private final TicketRepository tickets;

	private final UserRepository users;

	private final ApplicationEventPublisher events;

	TicketService(TicketRepository tickets, UserRepository users, ApplicationEventPublisher events) {
		this.tickets = tickets;
		this.users = users;
		this.events = events;
	}

	@Transactional
	Long create(Long userId, String title, String description) {
		User user = users.findById(userId).orElseThrow();
		Long id = tickets.save(new Ticket(user, title.strip(), description.strip())).getId();
		events.publishEvent(new TicketCreated(id));
		return id;
	}

	@Transactional
	void assign(Long ticketId, int version, Long agentId) {
		User agent = users.findById(agentId)
			.filter(user -> user.getRole() == Role.AGENT)
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose an agent."));
		change(ticketId, version, ticket -> ticket.assignTo(agent));
	}

	@Transactional
	void triage(Long ticketId, int version, Category category, Priority priority) {
		change(ticketId, version, ticket -> ticket.triage(category, priority));
	}

	@Transactional
	void reply(Long ticketId, int version, Long agentId, String body, Long suggestionId) {
		User agent = users.findById(agentId).orElseThrow();
		change(ticketId, version, ticket -> ticket.reply(agent, body.strip()));
		events.publishEvent(new ReplySent(ticketId, suggestionId, body.strip()));
	}

	@Transactional
	void resolve(Long ticketId, int version, Long agentId, boolean useAsExample) {
		User agent = users.findById(agentId).orElseThrow();
		change(ticketId, version, ticket -> ticket.resolve(agent, useAsExample));
	}

	private void change(Long ticketId, int version, Consumer<Ticket> change) {
		Ticket ticket = tickets.findById(ticketId)
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
		if (ticket.getVersion() != version) {
			throw new TicketConflictException(TicketExceptionHandler.CHANGED);
		}
		change.accept(ticket);
	}

}
