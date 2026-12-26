package com.example.helpdesk.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.helpdesk.knowledge.KnowledgeIndexer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;

/** Runs the background work step by step, through the real Ollama client. */
@TestPropertySource(properties = { "helpdesk.ai.enabled=true", "helpdesk.ai.similarity-threshold=0.3",
		"spring.ai.model.chat=ollama", "spring.ai.model.embedding=ollama", "spring.ai.vectorstore.type=pgvector",
		"spring.http.clients.read-timeout=1s" })
class AiSuggestionTest extends AiTestSupport {

	private static final FakeModelServer MODEL = new FakeModelServer();

	@DynamicPropertySource
	static void useFakeModel(DynamicPropertyRegistry registry) {
		registry.add("spring.ai.ollama.base-url", MODEL::url);
	}

	@Autowired
	KnowledgeIndexer indexer;

	@Autowired
	SuggestionWorker worker;

	@BeforeEach
	void setUp() {
		MODEL.reset();
		addArticle("printer-paper", "Printer paper", "Add paper when the printer shows an empty tray.");
		addArticle("vpn", "Connect to the VPN", "Open the client and choose the office profile.");
	}

	@Test
	void aNewTicketGetsASuggestionWithSources() throws Exception {
		indexer.indexPending();
		int id = createTicket("Printer paper", "The printer shows an empty tray.");
		suggestion(id).andExpect(jsonPath("$.suggestion.status").value("PENDING"));

		assertThat(worker.processNext()).isTrue();

		suggestion(id).andExpect(jsonPath("$.enabled").value(true))
			.andExpect(jsonPath("$.suggestion.status").value("READY"))
			.andExpect(jsonPath("$.suggestion.category").value("HARDWARE"))
			.andExpect(jsonPath("$.suggestion.priority").value("HIGH"))
			.andExpect(jsonPath("$.suggestion.draft").value("Please add paper to the printer."))
			.andExpect(jsonPath("$.suggestion.model").value("llama3.2"))
			.andExpect(jsonPath("$.suggestion.sources[*].title", contains("Printer paper")));
		assertThat(worker.processNext()).isFalse();
	}

	@Test
	void aSuggestionChangesNothingOnTheTicketAndSendsNothing() throws Exception {
		indexer.indexPending();
		int id = createTicket("Printer paper", "The printer shows an empty tray.");
		worker.processNext();

		send(AGENT, get("/api/agent/tickets/{id}", id)).andExpect(jsonPath("$.category").value(nullValue()))
			.andExpect(jsonPath("$.priority").value(nullValue()))
			.andExpect(jsonPath("$.status").value("OPEN"));
		send(USER, get("/api/tickets/{id}", id)).andExpect(jsonPath("$.messages", empty()));
		assertThat(jdbc.sql("SELECT count(*) FROM ticket_messages").query(Integer.class).single()).isZero();
	}

	@Test
	void usersCannotSeeOrRequestSuggestions() throws Exception {
		int id = createTicket("Printer paper", "The printer shows an empty tray.");
		send(USER, get("/api/agent/tickets/{id}/suggestion", id)).andExpect(status().isForbidden());
		send(USER, post("/api/agent/tickets/{id}/suggestion", id)).andExpect(status().isForbidden());
	}

	@Test
	void theModelIsForcedToChooseFromOurCategoriesAndPriorities() throws Exception {
		createTicket("Printer paper", "The printer shows an empty tray.");
		worker.processNext();

		String schema = MODEL.chatRequests.getFirst().get("format").toString();
		assertThat(schema).contains("ACCOUNT", "HARDWARE", "SOFTWARE", "NETWORK", "OTHER", "URGENT");
	}

	@Test
	void onlyResolvedTicketsChosenAsExamplesAreUsed() throws Exception {
		int chosen = resolveTicket("Scanner glass dirty", "Stripes on every scanned page", "Clean the glass.", true);
		resolveTicket("Scanner glass scratched", "Stripes on every scanned page", "Manual test.", false);
		resolveTicket("Scanner glass broken", "Stripes on every scanned page", "Not stated.", null);
		jdbc.sql("DELETE FROM ai_suggestions").update();
		assertThat(indexer.indexPending()).isEqualTo(3); // two articles and one ticket

		int id = createTicket("Scanner glass", "Stripes on every scanned page");
		worker.processNext();

		suggestion(id).andExpect(jsonPath("$.suggestion.sources[*].sourceType", contains("TICKET")))
			.andExpect(jsonPath("$.suggestion.sources[*].sourceId", contains(chosen)));
	}

	@Test
	void withoutARelevantSourceThereIsNoDraft() throws Exception {
		indexer.indexPending();
		int id = createTicket("Coffee machine leaking", "Water everywhere beneath kitchen counter");
		worker.processNext();

		suggestion(id).andExpect(jsonPath("$.suggestion.status").value("READY"))
			.andExpect(jsonPath("$.suggestion.category").value("HARDWARE"))
			.andExpect(jsonPath("$.suggestion.draft").value(nullValue()))
			.andExpect(jsonPath("$.suggestion.sources", empty()));
		assertThat(MODEL.chatRequests).hasSize(1);
	}

	@Test
	void aTimeoutFailsTheSuggestionButNotTheTicketAndCanBeRetried() throws Exception {
		indexer.indexPending();
		int id = createTicket("Printer paper", "The printer shows an empty tray.");
		MODEL.requests.set(0);
		MODEL.delayMillis = 1500;
		worker.processNext();
		assertThat(MODEL.requests).as("no hidden retries").hasValue(1);

		suggestion(id).andExpect(jsonPath("$.suggestion.status").value("FAILED"));
		send(USER, get("/api/tickets/{id}", id)).andExpect(status().isOk());

		MODEL.reset();
		requestSuggestion(id).andExpect(status().isOk()).andExpect(jsonPath("$.suggestion.status").value("PENDING"));
		requestSuggestion(id).andExpect(status().isOk());
		assertThat(worker.processNext()).isTrue();
		assertThat(worker.processNext()).as("asking twice makes one suggestion").isFalse();
		suggestion(id).andExpect(jsonPath("$.suggestion.status").value("READY"));
	}

	@Test
	void anAnswerThatDoesNotFitFailsTheSuggestion() throws Exception {
		for (String answer : new String[] { "{\"category\": \"PLUMBING\", \"priority\": \"HIGH\"}", "{}",
				"Sorry, I cannot help with that." }) {
			MODEL.classification = answer;
			int id = createTicket("Printer paper", "The printer shows an empty tray.");
			worker.processNext();
			suggestion(id).andExpect(jsonPath("$.suggestion.status").value("FAILED"));
		}
	}

	@Test
	void anEmptyDraftFailsTheSuggestion() throws Exception {
		indexer.indexPending();
		MODEL.draft = "  ";
		int id = createTicket("Printer paper", "The printer shows an empty tray.");
		worker.processNext();
		suggestion(id).andExpect(jsonPath("$.suggestion.status").value("FAILED"));
	}

	@Test
	void indexingCatchesUpAfterAnOutage() {
		MODEL.down = true;
		assertThatThrownBy(() -> indexer.indexPending()).isInstanceOf(RuntimeException.class);

		MODEL.down = false;
		assertThat(indexer.indexPending()).isEqualTo(2);
		assertThat(indexer.indexPending()).isZero();
	}

	@Test
	void aChangedArticleReplacesItsOldText() {
		indexer.indexPending();
		jdbc.sql("UPDATE help_articles SET body = 'New text', indexed_at = NULL WHERE slug = 'vpn'").update();
		indexer.indexPending();

		assertThat(jdbc.sql("SELECT content FROM vector_store WHERE metadata->>'slug' = 'vpn'")
			.query(String.class)
			.list()).singleElement().asString().contains("New text");
	}

	@Test
	void curlyBracesInATicketAreJustText() throws Exception {
		indexer.indexPending();
		int id = createTicket("Printer paper {error}", "The printer shows an empty tray: {\"code\": {0}} <x>");
		worker.processNext();

		suggestion(id).andExpect(jsonPath("$.suggestion.status").value("READY"));
		assertThat(MODEL.chatRequests.getLast().toString()).contains("{error}");
	}

}
