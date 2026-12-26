package com.example.helpdesk.ticket;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import com.example.helpdesk.TestcontainersConfiguration;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class TicketIntegrationTest {

	private static final String UMA = "uma@example.com";

	private static final String LEO = "leo@example.com";

	private static final String AMIR = "amir@example.com";

	private static final String SOFIA = "sofia@example.com";

	@Autowired
	MockMvc mvc;

	@Autowired
	JdbcClient jdbc;

	@Autowired
	UserDetailsService accounts;

	@BeforeEach
	void createUsers() {
		jdbc.sql("TRUNCATE users CASCADE").update();
		insertUser(UMA, "Uma", "USER");
		insertUser(LEO, "Leo", "USER");
		insertUser(AMIR, "Amir", "AGENT");
		insertUser(SOFIA, "Sofia", "AGENT");
	}

	@Test
	void userCreatesATicketAndSeesItsStatus() throws Exception {
		int id = createTicket(UMA, "Printer broken");

		send(UMA, get("/api/tickets")).andExpect(status().isOk())
			.andExpect(jsonPath("$[*].title", contains("Printer broken")))
			.andExpect(jsonPath("$[0].status").value("OPEN"));
		send(UMA, get("/api/tickets/{id}", id)).andExpect(status().isOk())
			.andExpect(jsonPath("$.description").value("It does not work."))
			.andExpect(jsonPath("$.messages", hasSize(0)));
	}

	@Test
	void ticketsNeedATitleAndDescriptionOfReasonableLength() throws Exception {
		for (String body : List.of("{}", ticketJson(" ", "text"), ticketJson("title", ""),
				ticketJson("x".repeat(201), "text"), ticketJson("title", "x".repeat(5001)))) {
			send(UMA, post("/api/tickets"), body).andExpect(status().isBadRequest());
		}
	}

	@Test
	void usersCannotSeeEachOthersTickets() throws Exception {
		int id = createTicket(UMA, "Private matter");

		send(LEO, get("/api/tickets")).andExpect(jsonPath("$", hasSize(0)));
		send(LEO, get("/api/tickets/{id}", id)).andExpect(status().isNotFound());
	}

	@Test
	void usersCannotUseAnyAgentEndpoint() throws Exception {
		int id = createTicket(UMA, "Printer broken");

		send(UMA, get("/api/agent/tickets")).andExpect(status().isForbidden());
		send(UMA, get("/api/agent/tickets/{id}", id)).andExpect(status().isForbidden());
		assign(UMA, id, AMIR, 0).andExpect(status().isForbidden());
		triage(UMA, id, "HARDWARE", "LOW", 0).andExpect(status().isForbidden());
		reply(UMA, id, "Hello", 0).andExpect(status().isForbidden());
		resolve(UMA, id, 0).andExpect(status().isForbidden());
	}

	@Test
	void queueShowsUntriagedTicketsFirstThenByPriority() throws Exception {
		int low = createTicket(UMA, "Low");
		int urgent = createTicket(LEO, "Urgent");
		createTicket(UMA, "Untriaged");
		triage(AMIR, low, "OTHER", "LOW", 0).andExpect(status().isOk());
		triage(AMIR, urgent, "NETWORK", "URGENT", 0).andExpect(status().isOk());

		send(AMIR, get("/api/agent/tickets")).andExpect(status().isOk())
			.andExpect(jsonPath("$[*].title", contains("Untriaged", "Urgent", "Low")))
			.andExpect(jsonPath("$[1].createdBy").value("Leo"));
	}

	@Test
	void assigningStartsProgressAndTheUserSeesWhoIsHelping() throws Exception {
		int id = createTicket(UMA, "Printer broken");

		assign(AMIR, id, SOFIA, 0).andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("IN_PROGRESS"))
			.andExpect(jsonPath("$.assignedTo.displayName").value("Sofia"));
		send(UMA, get("/api/tickets/{id}", id)).andExpect(jsonPath("$.status").value("IN_PROGRESS"))
			.andExpect(jsonPath("$.assignedTo").value("Sofia"));
	}

	@Test
	void ticketsCanOnlyBeAssignedToAgents() throws Exception {
		int id = createTicket(UMA, "Printer broken");
		assign(AMIR, id, LEO, 0).andExpect(status().isBadRequest());
	}

	@Test
	void changesBasedOnAnOldVersionAreRejected() throws Exception {
		int id = createTicket(UMA, "Printer broken");
		assign(AMIR, id, AMIR, 0).andExpect(status().isOk());

		assign(SOFIA, id, SOFIA, 0).andExpect(status().isConflict());
		triage(SOFIA, id, "HARDWARE", "LOW", 0).andExpect(status().isConflict());
		reply(SOFIA, id, "Hello", 0).andExpect(status().isConflict());
		resolve(SOFIA, id, 0).andExpect(status().isConflict());

		send(AMIR, get("/api/agent/tickets/{id}", id)).andExpect(jsonPath("$.assignedTo.displayName").value("Amir"))
			.andExpect(jsonPath("$.messages", hasSize(0)));
	}

	@Test
	void aReplyWrittenBeforeAColleagueChangedThePriorityIsRejected() throws Exception {
		int id = createTicket(UMA, "Printer broken");
		triage(AMIR, id, "HARDWARE", "HIGH", 0).andExpect(status().isOk());
		reply(SOFIA, id, "Written while the priority was not set", 0).andExpect(status().isConflict());
	}

	@Test
	void whenTwoAgentsAssignAtTheSameMomentOnlyOneWins() throws Exception {
		int id = createTicket(UMA, "Printer broken");
		CyclicBarrier start = new CyclicBarrier(2);
		try (var threads = Executors.newFixedThreadPool(2)) {
			Callable<Integer> amir = () -> {
				start.await();
				return assign(AMIR, id, AMIR, 0).andReturn().getResponse().getStatus();
			};
			Callable<Integer> sofia = () -> {
				start.await();
				return assign(SOFIA, id, SOFIA, 0).andReturn().getResponse().getStatus();
			};
			List<Future<Integer>> results = threads.invokeAll(List.of(amir, sofia));
			assertThat(List.of(results.get(0).get(), results.get(1).get())).containsExactlyInAnyOrder(200, 409);
		}
	}

	@Test
	void userSeesTheReplyAndReplyingTakesAnUnassignedTicket() throws Exception {
		int id = createTicket(UMA, "Printer broken");

		reply(AMIR, id, "Please add paper.", 0).andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("IN_PROGRESS"))
			.andExpect(jsonPath("$.assignedTo.displayName").value("Amir"));
		send(UMA, get("/api/tickets/{id}", id)).andExpect(jsonPath("$.messages", hasSize(1)))
			.andExpect(jsonPath("$.messages[0].body").value("Please add paper."))
			.andExpect(jsonPath("$.messages[0].author").value("Amir"));
	}

	@Test
	void replyingToAColleaguesTicketDoesNotReassignIt() throws Exception {
		int id = createTicket(UMA, "Printer broken");
		assign(AMIR, id, SOFIA, 0).andExpect(status().isOk());
		reply(AMIR, id, "Covering for Sofia.", 1).andExpect(status().isOk())
			.andExpect(jsonPath("$.assignedTo.displayName").value("Sofia"));
	}

	@Test
	void repliesCannotBeEmpty() throws Exception {
		int id = createTicket(UMA, "Printer broken");
		reply(AMIR, id, "  ", 0).andExpect(status().isBadRequest());
	}

	@Test
	void resolvingNeedsAReplyFirst() throws Exception {
		int id = createTicket(UMA, "Printer broken");
		assign(AMIR, id, AMIR, 0).andExpect(status().isOk());
		triage(AMIR, id, "HARDWARE", "LOW", 1).andExpect(status().isOk());
		resolve(AMIR, id, 2).andExpect(status().isConflict())
			.andExpect(jsonPath("$.detail").value("Reply to the user before resolving the ticket."));
	}

	@Test
	void resolvingNeedsBothACategoryAndAPriority() throws Exception {
		int id = createTicket(UMA, "Printer broken");
		reply(AMIR, id, "Please add paper.", 0).andExpect(status().isOk());

		String message = "Set a category and a priority before resolving the ticket.";
		resolve(AMIR, id, 1).andExpect(status().isConflict()).andExpect(jsonPath("$.detail").value(message));
		triageJson(AMIR, id, "\"HARDWARE\"", "null", 1).andExpect(status().isOk());
		resolve(AMIR, id, 2).andExpect(status().isConflict()).andExpect(jsonPath("$.detail").value(message));
		triageJson(AMIR, id, "null", "\"LOW\"", 2).andExpect(status().isOk());
		resolve(AMIR, id, 3).andExpect(status().isConflict()).andExpect(jsonPath("$.detail").value(message));
		triage(AMIR, id, "HARDWARE", "LOW", 3).andExpect(status().isOk());
		resolve(AMIR, id, 4).andExpect(status().isOk());
	}

	@Test
	void onlyTheAssignedAgentCanResolveUntilAnotherTakesOver() throws Exception {
		int id = createTicket(UMA, "Printer broken");
		reply(AMIR, id, "Please add paper.", 0).andExpect(status().isOk());
		triage(AMIR, id, "HARDWARE", "LOW", 1).andExpect(status().isOk());

		resolve(SOFIA, id, 2).andExpect(status().isConflict())
			.andExpect(jsonPath("$.detail").value("Only the assigned agent can resolve this ticket."));
		assign(SOFIA, id, SOFIA, 2).andExpect(status().isOk());
		resolve(AMIR, id, 3).andExpect(status().isConflict());
		resolve(SOFIA, id, 3).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("RESOLVED"));
	}

	@Test
	void anUnassignedTicketCannotBeResolved() throws Exception {
		int id = createTicket(UMA, "Printer broken");
		triage(AMIR, id, "HARDWARE", "LOW", 0).andExpect(status().isOk());
		resolve(AMIR, id, 1).andExpect(status().isConflict())
			.andExpect(jsonPath("$.detail").value("Only the assigned agent can resolve this ticket."));
	}

	@Test
	void resolvedTicketsLeaveTheQueueAndCannotChange() throws Exception {
		int id = createTicket(UMA, "Printer broken");
		reply(AMIR, id, "Please add paper.", 0).andExpect(status().isOk());
		triage(AMIR, id, "HARDWARE", "LOW", 1).andExpect(status().isOk());
		resolve(AMIR, id, 2).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("RESOLVED"));

		reply(AMIR, id, "One more thing", 3).andExpect(status().isConflict());
		assign(AMIR, id, SOFIA, 3).andExpect(status().isConflict());
		triage(AMIR, id, "OTHER", "HIGH", 3).andExpect(status().isConflict());
		send(AMIR, get("/api/agent/tickets")).andExpect(jsonPath("$", hasSize(0)));
		send(AMIR, get("/api/agent/tickets?view=RESOLVED")).andExpect(jsonPath("$[*].id", contains(id)));
		send(UMA, get("/api/tickets/{id}", id)).andExpect(jsonPath("$.status").value("RESOLVED"));
	}

	@Test
	void unknownCategoriesAndTicketsAreRejected() throws Exception {
		int id = createTicket(UMA, "Printer broken");
		triage(AMIR, id, "PLUMBING", "LOW", 0).andExpect(status().isBadRequest());
		send(AMIR, get("/api/agent/tickets/{id}", id + 1000)).andExpect(status().isNotFound());
	}

	/** Other test classes share this database. */
	@AfterEach
	void removeUsers() {
		jdbc.sql("TRUNCATE users CASCADE").update();
	}

	private int createTicket(String email, String title) throws Exception {
		String response = send(email, post("/api/tickets"), ticketJson(title, "It does not work."))
			.andExpect(status().isCreated())
			.andReturn()
			.getResponse()
			.getContentAsString();
		return JsonPath.read(response, "$.id");
	}

	private String ticketJson(String title, String description) {
		return "{\"title\": \"%s\", \"description\": \"%s\"}".formatted(title, description);
	}

	private ResultActions assign(String actor, int id, String agent, int version) throws Exception {
		long agentId = jdbc.sql("SELECT id FROM users WHERE email = ?").param(agent).query(Long.class).single();
		return send(actor, put("/api/agent/tickets/{id}/assignee", id),
				"{\"agentId\": %d, \"version\": %d}".formatted(agentId, version));
	}

	private ResultActions triage(String actor, int id, String category, String priority, int version)
			throws Exception {
		return triageJson(actor, id, "\"" + category + "\"", "\"" + priority + "\"", version);
	}

	/** Takes JSON values, so that a test can send null. */
	private ResultActions triageJson(String actor, int id, String category, String priority, int version)
			throws Exception {
		return send(actor, put("/api/agent/tickets/{id}/triage", id),
				"{\"category\": %s, \"priority\": %s, \"version\": %d}".formatted(category, priority, version));
	}

	private ResultActions reply(String actor, int id, String body, int version) throws Exception {
		return send(actor, post("/api/agent/tickets/{id}/replies", id),
				"{\"body\": \"%s\", \"version\": %d}".formatted(body, version));
	}

	private ResultActions resolve(String actor, int id, int version) throws Exception {
		return send(actor, post("/api/agent/tickets/{id}/resolve", id), "{\"version\": %d}".formatted(version));
	}

	private ResultActions send(String actor, MockHttpServletRequestBuilder request, String json) throws Exception {
		return send(actor, request.contentType(MediaType.APPLICATION_JSON).content(json));
	}

	private ResultActions send(String actor, MockHttpServletRequestBuilder request) throws Exception {
		return mvc.perform(request.with(user(accounts.loadUserByUsername(actor))).with(csrf()));
	}

	private void insertUser(String email, String name, String role) {
		jdbc.sql("INSERT INTO users (email, display_name, password_hash, role) VALUES (?, ?, 'unused', ?)")
			.params(email, name, role)
			.update();
	}

}
