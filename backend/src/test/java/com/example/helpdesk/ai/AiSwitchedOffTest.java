package com.example.helpdesk.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ActiveProfiles;

@ActiveProfiles("no-ai")
class AiSwitchedOffTest extends AiTestSupport {

	@Autowired
	ObjectProvider<ChatModel> chatModels;

	@Autowired
	ObjectProvider<EmbeddingModel> embeddingModels;

	@Test
	void ticketingWorksAndAgentsAreToldThatAiIsOff() throws Exception {
		assertThat(chatModels.stream()).isEmpty();
		assertThat(embeddingModels.stream()).isEmpty();

		int id = resolveTicket("Printer broken", "It does not work.", "Please add paper.", false);

		suggestion(id).andExpect(jsonPath("$.enabled").value(false))
			.andExpect(jsonPath("$.suggestion").value(nullValue()));
		requestSuggestion(id).andExpect(status().isConflict())
			.andExpect(jsonPath("$.detail").value("AI suggestions are switched off."));
	}

}
