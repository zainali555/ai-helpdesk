package com.example.helpdesk.eval;

import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/** Turns results into Markdown. */
final class EvaluationReport {

	private EvaluationReport() {
	}

	static String markdown(String name, String model, List<EvaluationResult> results) {
		EvaluationSummary summary = EvaluationSummary.of(results);
		int total = summary.total();
		StringBuilder text = new StringBuilder();
		text.append("# Evaluation: %s\n\nModel: %s. Tickets: %d. Failed calls, counted as wrong: %d.\n\n".formatted(name,
				model, total, summary.failed()));
		text.append("| | Correct | Most common label |\n|---|---|---|\n");
		text.append("| Category | %s | %s |\n".formatted(share(summary.category(), total),
				share(summary.categoryBaseline(), total)));
		text.append("| Priority | %s | %s |\n".formatted(share(summary.priority(), total),
				share(summary.priorityBaseline(), total)));
		text.append("| Right article first | %s | |\n".formatted(share(summary.articleFirst(), total)));
		text.append("| Right article in the top 3 | %s | |\n\n".formatted(share(summary.articleFound(), total)));
		text.append("For a ticket without a matching article, finding nothing is correct.\n\n");
		text.append(String.format(Locale.ROOT, "Average time: %.1f s to classify", average(results, false)));
		if (results.stream().anyMatch(result -> result.draft() != null)) {
			text.append(String.format(Locale.ROOT, ", %.1f s to draft", average(results, true)));
		}
		text.append(".\n\n| Ticket | Category | Priority | Articles found | Best score |\n|---|---|---|---|---|\n");
		for (EvaluationResult result : results) {
			EvaluationCase expected = result.expected();
			text.append(String.format(Locale.ROOT, "| %s: %s | %s | %s | %s | %.2f |\n", expected.id(), expected.title(),
					mark(result.category(), expected.category()), mark(result.priority(), expected.priority()),
					articles(result), result.bestScore()));
		}
		results.stream()
			.filter(result -> result.error() != null)
			.forEach(result -> text.append("\nFailed: %s: %s\n".formatted(result.expected().id(), result.error())));
		String drafts = results.stream()
			.filter(result -> result.draft() != null)
			.map(result -> "### %s: %s\n\n> %s\n\n%s\n".formatted(result.expected().id(), result.expected().title(),
					result.expected().description(), result.draft()))
			.collect(Collectors.joining("\n"));
		return drafts.isEmpty() ? text.toString() : text + "\n## Drafts\n\n" + drafts;
	}

	static String share(int correct, int total) {
		return "%d of %d (%d%%)".formatted(correct, total, Math.round(100.0 * correct / total));
	}

	private static String mark(Object actual, Object expected) {
		if (expected == actual) {
			return expected.toString();
		}
		return "**%s**, expected %s".formatted(actual == null ? "none" : actual, expected);
	}

	private static String articles(EvaluationResult result) {
		String found = result.articles().isEmpty() ? "none" : String.join(", ", result.articles());
		return result.articleFound() ? found
				: "**%s**, expected %s".formatted(found, result.expected().article() == null ? "none"
						: result.expected().article());
	}

	private static double average(List<EvaluationResult> results, boolean draft) {
		return results.stream()
			.mapToDouble(result -> draft ? result.draftSeconds() : result.classifySeconds())
			.filter(seconds -> seconds > 0)
			.average()
			.orElse(0);
	}

}
