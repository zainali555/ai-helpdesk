package com.example.helpdesk.knowledge;

import com.example.helpdesk.ticket.Category;
import com.example.helpdesk.ticket.Priority;

/**
 * A help article or resolved ticket that was found for a ticket.
 * @param slug only for articles
 * @param category only for tickets
 * @param priority only for tickets
 * @param score how similar it is, up to 1
 */
public record Source(Type type, Long id, String slug, String title, String content, Category category,
		Priority priority, double score) {

	public enum Type {

		ARTICLE, TICKET

	}

}
