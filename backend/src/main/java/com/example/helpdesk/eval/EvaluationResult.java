package com.example.helpdesk.eval;

import java.util.List;

import com.example.helpdesk.ticket.Category;
import com.example.helpdesk.ticket.Priority;

/**
 * @param category null if the call failed
 * @param articles slugs of the articles that were found, best first
 * @param error null if everything worked
 */
record EvaluationResult(EvaluationCase expected, Category category, Priority priority, List<String> articles,
		double bestScore, String draft, String error, double classifySeconds, double draftSeconds) {

	boolean categoryCorrect() {
		return expected.category() == category;
	}

	boolean priorityCorrect() {
		return expected.priority() == priority;
	}

	/** For a ticket without a matching article, the right result is to find nothing. */
	boolean articleFirst() {
		return expected.article() == null ? articles.isEmpty()
				: !articles.isEmpty() && articles.getFirst().equals(expected.article());
	}

	boolean articleFound() {
		return expected.article() == null ? articles.isEmpty() : articles.contains(expected.article());
	}

}
