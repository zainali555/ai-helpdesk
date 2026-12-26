package com.example.helpdesk.ticket;

import java.time.Instant;
import java.util.List;

record MessageView(Long id, String author, String body, Instant createdAt) {

	static List<MessageView> of(Ticket ticket) {
		return ticket.getMessages()
			.stream()
			.map(message -> new MessageView(message.getId(), message.getAuthor().getDisplayName(), message.getBody(),
					message.getCreatedAt()))
			.toList();
	}

}
