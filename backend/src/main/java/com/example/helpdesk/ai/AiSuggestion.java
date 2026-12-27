package com.example.helpdesk.ai;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import com.example.helpdesk.ai.SuggestionGenerator.Classification;
import com.example.helpdesk.knowledge.Source;
import com.example.helpdesk.ticket.Category;
import com.example.helpdesk.ticket.Priority;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

/** What the AI suggests to agents for one ticket. Nothing in here reaches the user by itself. */
@Entity
@Table(name = "ai_suggestions")
class AiSuggestion {

	enum Status {

		PENDING, READY, FAILED

	}

	enum DraftUse {

		SENT_UNCHANGED, SENT_EDITED

	}

	@Embeddable
	record UsedSource(@Enumerated(EnumType.STRING) Source.Type sourceType, Long sourceId, String title, String content,
			double score) {
	}

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private Long ticketId;

	@Enumerated(EnumType.STRING)
	private Status status = Status.PENDING;

	@Enumerated(EnumType.STRING)
	private Category category;

	@Enumerated(EnumType.STRING)
	private Priority priority;

	private String draft;

	@Enumerated(EnumType.STRING)
	private DraftUse draftUse;

	private String model;

	private String error;

	private Instant createdAt = Instant.now();

	private Instant completedAt;

	@ElementCollection(fetch = FetchType.EAGER)
	@CollectionTable(name = "ai_suggestion_sources", joinColumns = @JoinColumn(name = "suggestion_id"))
	@OrderColumn(name = "position")
	private List<UsedSource> sources = new ArrayList<>();

	protected AiSuggestion() {
	}

	AiSuggestion(Long ticketId) {
		this.ticketId = ticketId;
	}

	/** @param draft null if no source was similar enough to base a reply on */
	void complete(Classification classification, String draft, List<Source> used) {
		status = Status.READY;
		category = classification.category();
		priority = classification.priority();
		model = classification.model();
		this.draft = draft;
		used.forEach(source -> sources
			.add(new UsedSource(source.type(), source.id(), source.title(), source.text(), source.score())));
		completedAt = Instant.now();
	}

	/** Only the first reply counts, because later ones cannot be sent from this draft again. */
	void draftSent(String reply) {
		if (draftUse == null) {
			draftUse = reply.equals(draft) ? DraftUse.SENT_UNCHANGED : DraftUse.SENT_EDITED;
		}
	}

	void fail(String error) {
		status = Status.FAILED;
		this.error = error;
		completedAt = Instant.now();
	}

	Long getId() {
		return id;
	}

	Long getTicketId() {
		return ticketId;
	}

	Status getStatus() {
		return status;
	}

	Category getCategory() {
		return category;
	}

	Priority getPriority() {
		return priority;
	}

	String getDraft() {
		return draft;
	}

	DraftUse getDraftUse() {
		return draftUse;
	}

	String getModel() {
		return model;
	}

	Instant getCreatedAt() {
		return createdAt;
	}

	List<UsedSource> getSources() {
		return sources;
	}

}
