package com.example.helpdesk.eval;

import com.example.helpdesk.ticket.Category;
import com.example.helpdesk.ticket.Priority;

/** @param article slug of the help article that answers the ticket, or null if there is none */
record EvaluationCase(String id, String title, String description, Category category, Priority priority,
		String article) {
}
