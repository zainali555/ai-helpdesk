package com.example.helpdesk.eval;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import com.example.helpdesk.ai.SuggestionGenerator;
import com.example.helpdesk.ai.SuggestionGenerator.Classification;
import com.example.helpdesk.knowledge.KnowledgeIndexer;
import com.example.helpdesk.knowledge.KnowledgeSearch;
import com.example.helpdesk.knowledge.Source;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/** Runs the same search and prompts as the application on labelled tickets, then exits. */
@Component
@Profile("eval")
class EvaluationRunner implements ApplicationRunner {

	private final KnowledgeIndexer indexer;

	private final KnowledgeSearch knowledge;

	private final SuggestionGenerator generator;

	private final JsonMapper json;

	private final ConfigurableApplicationContext context;

	private final Path file;

	private final Path reports;

	private final boolean drafts;

	EvaluationRunner(KnowledgeIndexer indexer, KnowledgeSearch knowledge, SuggestionGenerator generator,
			JsonMapper json, ConfigurableApplicationContext context, @Value("${helpdesk.eval.file}") String file,
			@Value("${helpdesk.eval.reports}") String reports, @Value("${helpdesk.eval.drafts}") boolean drafts) {
		this.indexer = indexer;
		this.knowledge = knowledge;
		this.generator = generator;
		this.json = json;
		this.context = context;
		this.file = Path.of(file);
		this.reports = Path.of(reports);
		this.drafts = drafts;
	}

	@Override
	public void run(ApplicationArguments args) throws Exception {
		List<EvaluationCase> cases = json.readValue(Files.readString(file), new TypeReference<>() {
		});
		System.out.printf("Indexed %d texts%n", indexer.indexPending());

		String model = "unknown";
		List<EvaluationResult> results = new ArrayList<>();
		for (EvaluationCase expected : cases) {
			String title = expected.title();
			String description = expected.description();
			List<Source> sources = List.of();
			Classification classification = null;
			String draft = null;
			String error = null;
			double classifySeconds = 0;
			double draftSeconds = 0;
			try {
				sources = knowledge.search(title, description);
				long start = System.nanoTime();
				classification = generator.classify(title, description);
				classifySeconds = (System.nanoTime() - start) / 1e9;
				model = classification.model();
				if (drafts && !sources.isEmpty()) {
					start = System.nanoTime();
					draft = generator.draft(title, description, sources);
					draftSeconds = (System.nanoTime() - start) / 1e9;
				}
			}
			catch (RuntimeException ex) {
				error = ex.toString();
			}
			List<Source> articles = sources.stream().filter(source -> source.type() == Source.Type.ARTICLE).toList();
			EvaluationResult result = new EvaluationResult(expected,
					classification == null ? null : classification.category(),
					classification == null ? null : classification.priority(),
					articles.stream().map(Source::slug).toList(),
					articles.isEmpty() ? 0 : articles.getFirst().score(), draft, error, classifySeconds, draftSeconds);
			results.add(result);
			System.out.printf("%s done%n", expected.id());
		}

		String name = file.getFileName().toString().replaceFirst("\\.json$", "");
		String markdown = EvaluationReport.markdown(name, model, results);
		Files.createDirectories(reports);
		Files.writeString(reports.resolve(name + ".md"), markdown);
		Files.writeString(reports.resolve(name + ".json"),
				json.writerWithDefaultPrettyPrinter().writeValueAsString(results));
		System.out.println(markdown);
		System.exit(SpringApplication.exit(context));
	}

}
