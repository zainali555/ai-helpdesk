package com.example.helpdesk.ai;

import com.example.helpdesk.ticket.ReplySent;
import org.springframework.context.event.EventListener;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/** Records whether agents send drafts unchanged or edit them first. */
@Component
class DraftUseRecorder {

	private final AiSuggestionRepository suggestions;

	DraftUseRecorder(AiSuggestionRepository suggestions) {
		this.suggestions = suggestions;
	}

	/** Runs in the transaction of the reply, so an invalid suggestion also stops the reply. */
	@EventListener
	void record(ReplySent reply) {
		if (reply.suggestionId() == null) {
			return;
		}
		AiSuggestion suggestion = suggestions.findById(reply.suggestionId())
			.filter(found -> found.getTicketId().equals(reply.ticketId()) && found.getDraft() != null)
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"This draft does not belong to the ticket."));
		suggestion.draftSent(reply.body());
		suggestions.save(suggestion);
	}

}
