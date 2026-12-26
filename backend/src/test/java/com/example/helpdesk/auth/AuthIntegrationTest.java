package com.example.helpdesk.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.helpdesk.TestcontainersConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class AuthIntegrationTest {

	private static final String PASSWORD = "correct horse";

	@Autowired
	MockMvc mvc;

	@Autowired
	JdbcClient jdbc;

	@BeforeEach
	void createUsers() {
		jdbc.sql("TRUNCATE users CASCADE").update();
		insertUser("uma@example.com", "Uma User", "USER");
		insertUser("amir@example.com", "Amir Agent", "AGENT");
	}

	@Test
	void anonymousRequestsAreRejected() throws Exception {
		mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
	}

	@Test
	void loginStartsASessionForThatUser() throws Exception {
		mvc.perform(get("/api/auth/me").session(loginAs("uma@example.com")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.email").value("uma@example.com"))
			.andExpect(jsonPath("$.displayName").value("Uma User"))
			.andExpect(jsonPath("$.role").value("USER"))
			.andExpect(jsonPath("$.passwordHash").doesNotExist());
	}

	@Test
	void emailIsNotCaseSensitive() throws Exception {
		login("UMA@Example.com", PASSWORD).andExpect(status().isNoContent());
	}

	@Test
	void wrongPasswordAndUnknownEmailLookTheSame() throws Exception {
		login("uma@example.com", "wrong").andExpect(status().isUnauthorized());
		login("nobody@example.com", PASSWORD).andExpect(status().isUnauthorized());
	}

	@Test
	void loginWithoutCsrfTokenIsForbidden() throws Exception {
		mvc.perform(post("/api/auth/login").param("email", "uma@example.com").param("password", PASSWORD))
			.andExpect(status().isForbidden());
	}

	@Test
	void logoutEndsTheSession() throws Exception {
		MockHttpSession session = loginAs("uma@example.com");
		mvc.perform(post("/api/auth/logout").session(session).with(csrf())).andExpect(status().isNoContent());
		assertThat(session.isInvalid()).isTrue();
	}

	@Test
	void agentsCanListAgents() throws Exception {
		mvc.perform(get("/api/agents").session(loginAs("amir@example.com")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[*].displayName", contains("Amir Agent")))
			.andExpect(jsonPath("$[0].passwordHash").doesNotExist());
	}

	@Test
	void usersCannotListAgents() throws Exception {
		mvc.perform(get("/api/agents").session(loginAs("uma@example.com"))).andExpect(status().isForbidden());
	}

	@Test
	void anonymousCannotListAgents() throws Exception {
		mvc.perform(get("/api/agents")).andExpect(status().isUnauthorized());
	}

	/** Other test classes share this database. */
	@AfterEach
	void removeUsers() {
		jdbc.sql("TRUNCATE users CASCADE").update();
	}

	private MockHttpSession loginAs(String email) throws Exception {
		return (MockHttpSession) login(email, PASSWORD).andExpect(status().isNoContent())
			.andReturn()
			.getRequest()
			.getSession(false);
	}

	private ResultActions login(String email, String password) throws Exception {
		return mvc
			.perform(post("/api/auth/login").param("email", email).param("password", password).with(csrf()));
	}

	private void insertUser(String email, String name, String role) {
		jdbc.sql("INSERT INTO users (email, display_name, password_hash, role) VALUES (?, ?, ?, ?)")
			.params(email, name, PasswordEncoderFactories.createDelegatingPasswordEncoder().encode(PASSWORD), role)
			.update();
	}

}
