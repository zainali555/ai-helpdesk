package com.example.helpdesk.ai;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.helpdesk.TestcontainersConfiguration;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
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
import tools.jackson.databind.json.JsonMapper;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
abstract class AiTestSupport {

	static final String USER = "uma@example.com";

	static final String AGENT = "amir@example.com";

	@Autowired
	MockMvc mvc;

	@Autowired
	JdbcClient jdbc;

	@Autowired
	UserDetailsService accounts;

	@BeforeEach
	void resetDatabase() {
		jdbc.sql("TRUNCATE users, help_articles, vector_store CASCADE").update();
		jdbc.sql("""
				INSERT INTO users (email, display_name, password_hash, role)
				VALUES (?, 'Uma', 'unused', 'USER'), (?, 'Amir', 'unused', 'AGENT')
				""").params(USER, AGENT).update();
	}

	/** Other test classes share this database. */
	@AfterEach
	void removeUsers() {
		jdbc.sql("TRUNCATE users CASCADE").update();
	}

	int createTicket(String title, String description) throws Exception {
		String body = new JsonMapper().writeValueAsString(new NewTicket(title, description));
		String response = send(USER, post("/api/tickets").contentType(MediaType.APPLICATION_JSON).content(body))
			.andExpect(status().isCreated())
			.andReturn()
			.getResponse()
			.getContentAsString();
		return JsonPath.read(response, "$.id");
	}

	ResultActions suggestion(int ticketId) throws Exception {
		return send(AGENT, get("/api/agent/tickets/{id}/suggestion", ticketId)).andExpect(status().isOk());
	}

	ResultActions requestSuggestion(int ticketId) throws Exception {
		return send(AGENT, post("/api/agent/tickets/{id}/suggestion", ticketId));
	}

	ResultActions send(String actor, MockHttpServletRequestBuilder request) throws Exception {
		return mvc.perform(request.with(user(accounts.loadUserByUsername(actor))).with(csrf()));
	}

	void addArticle(String slug, String title, String body) {
		jdbc.sql("INSERT INTO help_articles (slug, title, body) VALUES (?, ?, ?)").params(slug, title, body).update();
	}

	/** Goes through the real endpoints, like an agent would. */
	int resolveTicket(String title, String description, String answer, Boolean useAsExample) throws Exception {
		int id = createTicket(title, description);
		String path = "/api/agent/tickets/" + id;
		json(post(path + "/replies"), "{\"version\": 0, \"body\": \"" + answer + "\"}");
		json(put(path + "/triage"),
				"{\"version\": 1, \"category\": \"HARDWARE\", \"priority\": \"LOW\"}");
		json(post(path + "/resolve"), "{\"version\": 2, \"useAsExample\": " + useAsExample + "}");
		return id;
	}

	private void json(MockHttpServletRequestBuilder request, String body) throws Exception {
		send(AGENT, request.contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isOk());
	}

	record NewTicket(String title, String description) {
	}

}
