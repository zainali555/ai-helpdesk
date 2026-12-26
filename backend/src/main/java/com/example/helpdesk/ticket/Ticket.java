package com.example.helpdesk.ticket;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import com.example.helpdesk.auth.User;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "tickets")
public class Ticket {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private String title;

	private String description;

	@Enumerated(EnumType.STRING)
	private Status status = Status.OPEN;

	@Enumerated(EnumType.STRING)
	private Category category;

	@Enumerated(EnumType.STRING)
	private Priority priority;

	@ManyToOne(fetch = FetchType.LAZY)
	private User createdBy;

	@ManyToOne(fetch = FetchType.LAZY)
	private User assignedTo;

	private Instant createdAt = Instant.now();

	private Instant updatedAt = createdAt;

	private Instant resolvedAt;

	/** Whether the AI may use this ticket and its answer as an example for other tickets. */
	private boolean aiExample;

	/** Lets us reject changes from an agent who was looking at an outdated ticket. */
	@Version
	private int version;

	@OneToMany(mappedBy = "ticket", cascade = CascadeType.PERSIST)
	@OrderBy("id")
	private List<TicketMessage> messages = new ArrayList<>();

	protected Ticket() {
	}

	Ticket(User createdBy, String title, String description) {
		this.createdBy = createdBy;
		this.title = title;
		this.description = description;
	}

	void assignTo(User agent) {
		requireNotResolved();
		assignedTo = agent;
		status = Status.IN_PROGRESS;
		updatedAt = Instant.now();
	}

	void triage(Category category, Priority priority) {
		requireNotResolved();
		this.category = category;
		this.priority = priority;
		updatedAt = Instant.now();
	}

	/** Replying to a ticket that nobody has taken also takes it. */
	void reply(User agent, String body) {
		requireNotResolved();
		if (assignedTo == null) {
			assignTo(agent);
		}
		messages.add(new TicketMessage(this, agent, body));
		updatedAt = Instant.now();
	}

	/** Only the assigned agent may resolve. Another agent has to take the ticket over first. */
	void resolve(User agent, boolean useAsExample) {
		requireNotResolved();
		if (assignedTo == null || !assignedTo.getId().equals(agent.getId())) {
			throw new TicketConflictException("Only the assigned agent can resolve this ticket.");
		}
		if (category == null || priority == null) {
			throw new TicketConflictException("Set a category and a priority before resolving the ticket.");
		}
		if (messages.isEmpty()) {
			throw new TicketConflictException("Reply to the user before resolving the ticket.");
		}
		status = Status.RESOLVED;
		aiExample = useAsExample;
		resolvedAt = Instant.now();
		updatedAt = resolvedAt;
	}

	private void requireNotResolved() {
		if (status == Status.RESOLVED) {
			throw new TicketConflictException("This ticket is already resolved.");
		}
	}

	public Long getId() {
		return id;
	}

	public String getTitle() {
		return title;
	}

	public String getDescription() {
		return description;
	}

	public Status getStatus() {
		return status;
	}

	public Category getCategory() {
		return category;
	}

	public Priority getPriority() {
		return priority;
	}

	public User getCreatedBy() {
		return createdBy;
	}

	public User getAssignedTo() {
		return assignedTo;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}

	public int getVersion() {
		return version;
	}

	public List<TicketMessage> getMessages() {
		return messages;
	}

}
