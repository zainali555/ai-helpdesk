package com.example.helpdesk.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import com.example.helpdesk.knowledge.KnowledgeIndexer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;

/** The openai profile uses the hosted API for text, and still Ollama for searching. */
@ActiveProfiles("openai")
@TestPropertySource(properties = { "helpdesk.ai.enabled=true", "helpdesk.ai.article-threshold=0.3",
		"helpdesk.ai.ticket-threshold=0.3", "spring.ai.model.chat=openai", "spring.ai.model.embedding=ollama", "spring.ai.vectorstore.type=pgvector" })
class OpenAiProfileTest extends AiTestSupport {

	private static final FakeModelServer MODEL = new FakeModelServer();

	@DynamicPropertySource
	static void useFakeModel(DynamicPropertyRegistry registry) {
		registry.add("spring.ai.ollama.base-url", MODEL::url);
		registry.add("OPENAI_BASE_URL", () -> MODEL.url() + "/v1");
		registry.add("OPENAI_API_KEY", () -> "test-key");
		registry.add("OPENAI_MODEL", () -> "hosted-model");
	}

	@Autowired
	KnowledgeIndexer indexer;

	@Autowired
	SuggestionWorker worker;

	@Test
	void suggestionsComeFromTheHostedModel() throws Exception {
		addArticle("printer-paper", "Printer paper", "Add paper when the printer shows an empty tray.");
		indexer.indexPending();
		int id = createTicket("Printer paper", "The printer shows an empty tray.");
		worker.processNext();

		suggestion(id).andExpect(jsonPath("$.suggestion.status").value("READY"))
			.andExpect(jsonPath("$.suggestion.category").value("HARDWARE"))
			.andExpect(jsonPath("$.suggestion.draft").value("Please add paper to the printer."))
			.andExpect(jsonPath("$.suggestion.model").value("hosted-model"));
		assertThat(MODEL.authorizationHeaders).containsOnly("Bearer test-key").hasSize(2);
		assertThat(MODEL.chatRequests.getFirst().get("response_format").toString()).contains("NETWORK", "URGENT");
	}

}
