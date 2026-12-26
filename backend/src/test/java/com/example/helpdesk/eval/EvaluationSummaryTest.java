package com.example.helpdesk.eval;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import com.example.helpdesk.ticket.Category;
import com.example.helpdesk.ticket.Priority;
import org.junit.jupiter.api.Test;

class EvaluationSummaryTest {

	@Test
	void countsCorrectAnswersNextToTheBaseline() {
		List<EvaluationResult> results = List.of(
				// all right, article first
				result(Category.NETWORK, Priority.HIGH, "vpn", Category.NETWORK, Priority.HIGH, List.of("vpn", "wifi")),
				// wrong priority, article second
				result(Category.NETWORK, Priority.LOW, "wifi", Category.NETWORK, Priority.HIGH, List.of("vpn", "wifi")),
				// wrong category, article missing
				result(Category.ACCOUNT, Priority.LOW, "vpn", Category.NETWORK, Priority.LOW, List.of("wifi")),
				// failed call; finding no article is right, because there is none
				result(Category.OTHER, Priority.LOW, null, null, null, List.of()));

		assertThat(EvaluationSummary.of(results)).isEqualTo(new EvaluationSummary(4, 2, 2, 2, 3, 2, 3, 1));
	}

	@Test
	void reportShowsWhatWasExpectedForEachMistake() {
		String report = EvaluationReport.markdown("test", "some-model", List
			.of(result(Category.ACCOUNT, Priority.LOW, "vpn", Category.NETWORK, Priority.LOW, List.of("wifi"))));

		assertThat(report).contains("| Category | 0 of 1 (0%) | 1 of 1 (100%) |")
			.contains("**NETWORK**, expected ACCOUNT")
			.contains("**wifi**, expected vpn");
	}

	private EvaluationResult result(Category expectedCategory, Priority expectedPriority, String expectedArticle,
			Category category, Priority priority, List<String> articles) {
		var expected = new EvaluationCase("t", "Title", "Text", expectedCategory, expectedPriority, expectedArticle);
		return new EvaluationResult(expected, category, priority, articles, 0.7, null,
				category == null ? "timeout" : null, 1, 0);
	}

}
