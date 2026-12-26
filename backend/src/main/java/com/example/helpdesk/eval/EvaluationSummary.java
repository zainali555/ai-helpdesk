package com.example.helpdesk.eval;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/** Counts of correct answers. A failed call counts as a wrong answer. */
record EvaluationSummary(int total, int category, int categoryBaseline, int priority, int priorityBaseline,
		int articleFirst, int articleFound, int failed) {

	static EvaluationSummary of(List<EvaluationResult> results) {
		return new EvaluationSummary(results.size(), count(results, EvaluationResult::categoryCorrect),
				mostCommon(results, result -> result.expected().category()),
				count(results, EvaluationResult::priorityCorrect),
				mostCommon(results, result -> result.expected().priority()),
				count(results, EvaluationResult::articleFirst), count(results, EvaluationResult::articleFound),
				count(results, result -> result.error() != null));
	}

	private static int count(List<EvaluationResult> results, Predicate<EvaluationResult> condition) {
		return (int) results.stream().filter(condition).count();
	}

	/** How many tickets you get right by always answering with the most common label. */
	private static int mostCommon(List<EvaluationResult> results, Function<EvaluationResult, Object> label) {
		Map<Object, Long> counts = results.stream().collect(Collectors.groupingBy(label, Collectors.counting()));
		return counts.values().stream().mapToInt(Long::intValue).max().orElse(0);
	}

}
