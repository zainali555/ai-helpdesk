package com.example.helpdesk.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.helpdesk.knowledge.KnowledgeIndexer;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.json.JsonMapper;

/** Runs the background work step by step, through the real Ollama client. */
@TestPropertySource(properties = { "helpdesk.ai.enabled=true", "helpdesk.ai.article-threshold=0.3",
		"helpdesk.ai.ticket-threshold=0.6",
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
			.andExpect(jsonPath("$.suggestion.sources[*].title", contains("Printer paper")))
			.andExpect(jsonPath("$.suggestion.sources[*].content",
					contains("Add paper when the printer shows an empty tray.")));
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
	void theServerRecordsWhetherTheDraftWasSentUnchangedOrEdited() throws Exception {
		indexer.indexPending();
		int unchanged = createTicketWithSuggestion();
		reply(unchanged, " Please add paper to the printer.\n", suggestionId(unchanged)).andExpect(status().isOk());
		suggestion(unchanged).andExpect(jsonPath("$.suggestion.draftUse").value("SENT_UNCHANGED"));

		int edited = createTicketWithSuggestion();
		reply(edited, "Please add paper. It is in room 1.05.", suggestionId(edited)).andExpect(status().isOk());
		suggestion(edited).andExpect(jsonPath("$.suggestion.draftUse").value("SENT_EDITED"));
		send(USER, get("/api/tickets/{id}", edited))
			.andExpect(jsonPath("$.messages[*].body", contains("Please add paper. It is in room 1.05.")));

		int ownWords = createTicketWithSuggestion();
		reply(ownWords, "I will come by.", null).andExpect(status().isOk());
		suggestion(ownWords).andExpect(jsonPath("$.suggestion.draftUse").value(nullValue()));
	}

	@Test
	void aReplyCannotNameADraftOfAnotherTicket() throws Exception {
		indexer.indexPending();
		int other = createTicketWithSuggestion();
		int id = createTicketWithSuggestion();

		reply(id, "Please add paper to the printer.", suggestionId(other)).andExpect(status().isBadRequest());

		send(USER, get("/api/tickets/{id}", id)).andExpect(jsonPath("$.messages", empty()));
		suggestion(other).andExpect(jsonPath("$.suggestion.draftUse").value(nullValue()));
	}

	private int createTicketWithSuggestion() throws Exception {
		int id = createTicket("Printer paper", "The printer shows an empty tray.");
		worker.processNext();
		return id;
	}

	private Integer suggestionId(int ticketId) throws Exception {
		return JsonPath.read(suggestion(ticketId).andReturn().getResponse().getContentAsString(), "$.suggestion.id");
	}

	private ResultActions reply(int ticketId, String body, Integer suggestionId) throws Exception {
		return send(AGENT, post("/api/agent/tickets/{id}/replies", ticketId).contentType(MediaType.APPLICATION_JSON)
			.content(new JsonMapper().writeValueAsString(new Reply(0, body, suggestionId))));
	}

	record Reply(int version, String body, Integer suggestionId) {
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
	void anEarlierTicketMustBeMoreSimilarThanAnArticle() throws Exception {
		addArticle("scanner", "Scanner glass", "Stripes mean dirty glass.");
		resolveTicket("Scanner glass dirty", "Stripes on every scanned page", "Clean the glass.", true);
		jdbc.sql("DELETE FROM ai_suggestions").update();
		indexer.indexPending();

		// The earlier ticket is similar enough for an article, but not for a ticket.
		int id = createTicket("Scanner glass", "Stripes after cleaning");
		worker.processNext();
		suggestion(id).andExpect(jsonPath("$.suggestion.sources[*].sourceType", contains("ARTICLE")));

		int similar = createTicket("Scanner glass", "Stripes on every scanned page");
		worker.processNext();
		suggestion(similar).andExpect(jsonPath("$.suggestion.sources[*].sourceType", hasItem("TICKET")));
	}

	@Test
	void aMuchWeakerMatchIsLeftOut() throws Exception {
		addArticle("scanner", "Printer scanner", "The printer shows a blinking lamp while scanning.");
		indexer.indexPending();
		int id = createTicket("Printer paper", "The printer shows an empty tray.");
		worker.processNext();
		suggestion(id).andExpect(jsonPath("$.suggestion.sources[*].title", contains("Printer paper")));

		// Without a better match, the same article is close enough to be used.
		jdbc.sql("DELETE FROM vector_store WHERE metadata->>'slug' = 'printer-paper'").update();
		int second = createTicket("Printer paper", "The printer shows an empty tray.");
		worker.processNext();
		suggestion(second).andExpect(jsonPath("$.suggestion.sources[*].title", contains("Printer scanner")));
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
