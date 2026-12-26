package com.example.helpdesk.ai;

import java.util.List;
import java.util.Optional;

import com.example.helpdesk.ConditionalOnAi;
import com.example.helpdesk.ai.SuggestionGenerator.Classification;
import com.example.helpdesk.knowledge.KnowledgeSearch;
import com.example.helpdesk.knowledge.Source;
import com.example.helpdesk.ticket.Ticket;
import com.example.helpdesk.ticket.TicketCreated;
import com.example.helpdesk.ticket.TicketRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Works through the pending suggestions. They are rows in the database, so nothing is lost when
 * the application restarts. Assumes a single running instance.
 */
@Component
@ConditionalOnAi
class SuggestionWorker {

	private static final Logger log = LoggerFactory.getLogger(SuggestionWorker.class);

	private final AiSuggestionRepository suggestions;

	private final TicketRepository tickets;

	private final KnowledgeSearch knowledge;

	private final SuggestionGenerator generator;

	SuggestionWorker(AiSuggestionRepository suggestions, TicketRepository tickets, KnowledgeSearch knowledge,
			SuggestionGenerator generator) {
		this.suggestions = suggestions;
		this.tickets = tickets;
		this.knowledge = knowledge;
		this.generator = generator;
	}

	/** Only adds a row in the same transaction. The model is called later, by {@link #processNext}. */
	@EventListener
	void requestFor(TicketCreated event) {
		suggestions.save(new AiSuggestion(event.ticketId()));
	}

	/** Takes up to a minute or more, so no database transaction is open while the model works. */
	boolean processNext() {
		Optional<AiSuggestion> next = suggestions.findFirstByStatusOrderById(AiSuggestion.Status.PENDING);
		next.ifPresent(suggestion -> {
			try {
				generate(suggestion);
			}
			catch (RuntimeException ex) {
				log.warn("No AI suggestion for ticket {}: {}", suggestion.getTicketId(), ex.toString());
				suggestion.fail(ex.toString());
			}
			suggestions.save(suggestion);
		});
		return next.isPresent();
	}

	private void generate(AiSuggestion suggestion) {
		Ticket ticket = tickets.findById(suggestion.getTicketId()).orElseThrow();
		String title = ticket.getTitle();
		String description = ticket.getDescription();
		List<Source> sources = knowledge.search(title, description);
		Classification classification = generator.classify(title, description);
		String draft = sources.isEmpty() ? null : generator.draft(title, description, sources);
		suggestion.complete(classification, draft, sources);
	}

}
