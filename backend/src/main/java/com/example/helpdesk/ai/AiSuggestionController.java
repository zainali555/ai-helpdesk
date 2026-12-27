package com.example.helpdesk.ai;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import com.example.helpdesk.ai.AiSuggestion.UsedSource;
import com.example.helpdesk.ticket.Category;
import com.example.helpdesk.ticket.Priority;
import com.example.helpdesk.ticket.Status;
import com.example.helpdesk.ticket.Ticket;
import com.example.helpdesk.ticket.TicketRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** For agents only, like everything under /api/agent. It also answers when AI is switched off. */
@RestController
@RequestMapping("/api/agent/tickets/{ticketId}/suggestion")
class AiSuggestionController {

	private final AiSuggestionRepository suggestions;

	private final TicketRepository tickets;

	private final boolean enabled;

	AiSuggestionController(AiSuggestionRepository suggestions, TicketRepository tickets,
			@Value("${helpdesk.ai.enabled}") boolean enabled) {
		this.suggestions = suggestions;
		this.tickets = tickets;
		this.enabled = enabled;
	}

	@GetMapping
	Response latest(@PathVariable Long ticketId) {
		findTicket(ticketId);
		return new Response(enabled, suggestions.findFirstByTicketIdOrderByIdDesc(ticketId).map(View::of).orElse(null));
	}

	/** Asks for a new suggestion, for example after a failure. */
	@PostMapping
	Response request(@PathVariable Long ticketId) {
		if (!enabled) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "AI suggestions are switched off.");
		}
		if (findTicket(ticketId).getStatus() == Status.RESOLVED) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "This ticket is already resolved.");
		}
		Optional<AiSuggestion> waiting = suggestions.findFirstByTicketIdOrderByIdDesc(ticketId)
			.filter(suggestion -> suggestion.getStatus() == AiSuggestion.Status.PENDING);
		return new Response(true, View.of(waiting.orElseGet(() -> suggestions.save(new AiSuggestion(ticketId)))));
	}

	private Ticket findTicket(Long id) {
		return tickets.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
	}

	/** @param suggestion null if none was ever requested */
	record Response(boolean enabled, View suggestion) {
	}

	record View(Long id, AiSuggestion.Status status, Category category, Priority priority, String draft,
			AiSuggestion.DraftUse draftUse, String model, List<UsedSource> sources, Instant createdAt) {

		static View of(AiSuggestion suggestion) {
			return new View(suggestion.getId(), suggestion.getStatus(), suggestion.getCategory(),
					suggestion.getPriority(), suggestion.getDraft(), suggestion.getDraftUse(),
					suggestion.getModel(), suggestion.getSources(), suggestion.getCreatedAt());
		}

	}

}
