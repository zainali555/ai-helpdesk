package com.example.helpdesk.ticket;

import java.time.Instant;
import java.util.List;

import com.example.helpdesk.auth.LoggedInUser;
import com.example.helpdesk.auth.User;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.Limit;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * What agents can do. Every change names the version of the ticket that the agent was looking
 * at, and returns the ticket as it is after the change.
 */
@RestController
@RequestMapping("/api/agent/tickets")
class AgentTicketController {

	private static final Limit RECENTLY_RESOLVED = Limit.of(50);

	private final TicketService service;

	private final TicketRepository tickets;

	private final TransactionTemplate transaction;

	AgentTicketController(TicketService service, TicketRepository tickets, TransactionTemplate transaction) {
		this.service = service;
		this.tickets = tickets;
		this.transaction = transaction;
	}

	@GetMapping
	List<Summary> list(@RequestParam(defaultValue = "ACTIVE") View view) {
		List<Ticket> found = switch (view) {
			case ACTIVE -> tickets.findActive();
			case RESOLVED -> tickets.findByStatusOrderByResolvedAtDesc(Status.RESOLVED, RECENTLY_RESOLVED);
		};
		return found.stream()
			.map(ticket -> new Summary(ticket.getId(), ticket.getTitle(), ticket.getStatus(), ticket.getCategory(),
					ticket.getPriority(), ticket.getCreatedBy().getDisplayName(), Person.of(ticket.getAssignedTo()),
					ticket.getCreatedAt()))
			.toList();
	}

	@GetMapping("/{id}")
	Detail detail(@PathVariable Long id) {
		return transaction.execute(status -> tickets.findById(id)
			.map(ticket -> new Detail(ticket.getId(), ticket.getVersion(), ticket.getTitle(), ticket.getDescription(),
					ticket.getStatus(), ticket.getCategory(), ticket.getPriority(),
					ticket.getCreatedBy().getDisplayName(), Person.of(ticket.getAssignedTo()), ticket.getCreatedAt(),
					MessageView.of(ticket)))
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND)));
	}

	@PutMapping("/{id}/assignee")
	Detail assign(@PathVariable Long id, @Valid @RequestBody Assignment assignment) {
		service.assign(id, assignment.version(), assignment.agentId());
		return detail(id);
	}

	@PutMapping("/{id}/triage")
	Detail triage(@PathVariable Long id, @Valid @RequestBody Triage triage) {
		service.triage(id, triage.version(), triage.category(), triage.priority());
		return detail(id);
	}

	@PostMapping("/{id}/replies")
	Detail reply(@AuthenticationPrincipal LoggedInUser agent, @PathVariable Long id, @Valid @RequestBody Reply reply) {
		service.reply(id, reply.version(), agent.getId(), reply.body(), reply.suggestionId());
		return detail(id);
	}

	@PostMapping("/{id}/resolve")
	Detail resolve(@AuthenticationPrincipal LoggedInUser agent, @PathVariable Long id,
			@Valid @RequestBody Resolution resolution) {
		service.resolve(id, resolution.version(), agent.getId(), Boolean.TRUE.equals(resolution.useAsExample()));
		return detail(id);
	}

	enum View {

		ACTIVE, RESOLVED

	}

	record Person(Long id, String displayName) {

		static Person of(User user) {
			return user == null ? null : new Person(user.getId(), user.getDisplayName());
		}

	}

	record Summary(Long id, String title, Status status, Category category, Priority priority, String createdBy,
			Person assignedTo, Instant createdAt) {
	}

	record Detail(Long id, int version, String title, String description, Status status, Category category,
			Priority priority, String createdBy, Person assignedTo, Instant createdAt, List<MessageView> messages) {
	}

	record Assignment(@NotNull Integer version, @NotNull Long agentId) {
	}

	/** Either value may be null while the agent has not decided yet. */
	record Triage(@NotNull Integer version, Category category, Priority priority) {
	}

	/** @param suggestionId the AI suggestion whose draft the agent started from, if any */
	record Reply(@NotNull Integer version, @NotBlank @Size(max = 10000) String body, Long suggestionId) {
	}

	/** @param useAsExample whether the AI may use this ticket for others; no if left out */
	record Resolution(@NotNull Integer version, Boolean useAsExample) {
	}

}
