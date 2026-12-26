package com.example.helpdesk.ai;

import com.example.helpdesk.ConditionalOnAi;
import com.example.helpdesk.knowledge.KnowledgeIndexer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

/** Both jobs share Spring's single scheduler thread, so the model only ever does one thing at a time. */
@Configuration
@EnableScheduling
@ConditionalOnAi
@ConditionalOnBooleanProperty("helpdesk.ai.schedule")
class AiSchedule {

	private static final Logger log = LoggerFactory.getLogger(AiSchedule.class);

	private final KnowledgeIndexer indexer;

	private final SuggestionWorker worker;

	AiSchedule(KnowledgeIndexer indexer, SuggestionWorker worker) {
		this.indexer = indexer;
		this.worker = worker;
	}

	@Scheduled(fixedDelayString = "30s")
	void index() {
		try {
			int count = indexer.indexPending();
			if (count > 0) {
				log.info("Indexed {} articles and example tickets", count);
			}
		}
		catch (RuntimeException ex) {
			log.warn("Indexing will be tried again, because the model is unavailable: {}", ex.toString());
		}
	}

	@Scheduled(fixedDelayString = "2s")
	void suggest() {
		worker.processNext();
	}

}
