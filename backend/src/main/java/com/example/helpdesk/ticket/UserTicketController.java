package com.example.helpdesk.ticket;

import java.time.Instant;
import java.util.List;

import com.example.helpdesk.auth.LoggedInUser;
import com.example.helpdesk.auth.User;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** What users can do: create tickets and follow their own. */
@RestController
@RequestMapping("/api/tickets")
class UserTicketController {

	private final TicketService service;

	private final TicketRepository tickets;

	UserTicketController(TicketService service, TicketRepository tickets) {
		this.service = service;
		this.tickets = tickets;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	Created create(@AuthenticationPrincipal LoggedInUser user, @Valid @RequestBody NewTicket ticket) {
		return new Created(service.create(user.getId(), ticket.title(), ticket.description()));
	}

	@GetMapping
	List<Summary> list(@AuthenticationPrincipal LoggedInUser user) {
		return tickets.findByCreatedByIdOrderByIdDesc(user.getId())
			.stream()
			.map(ticket -> new Summary(ticket.getId(), ticket.getTitle(), ticket.getStatus(), ticket.getUpdatedAt()))
			.toList();
	}

	@GetMapping("/{id}")
	@Transactional(readOnly = true)
	Detail detail(@AuthenticationPrincipal LoggedInUser user, @PathVariable Long id) {
		Ticket ticket = tickets.findByIdAndCreatedById(id, user.getId())
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
		User agent = ticket.getAssignedTo();
		return new Detail(ticket.getId(), ticket.getTitle(), ticket.getDescription(), ticket.getStatus(),
				agent == null ? null : agent.getDisplayName(), ticket.getCreatedAt(), MessageView.of(ticket));
	}

	record NewTicket(@NotBlank @Size(max = 200) String title, @NotBlank @Size(max = 5000) String description) {
	}

	record Created(Long id) {
	}

	record Summary(Long id, String title, Status status, Instant updatedAt) {
	}

	record Detail(Long id, String title, String description, Status status, String assignedTo, Instant createdAt,
			List<MessageView> messages) {
	}

}
