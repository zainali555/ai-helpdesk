package com.example.helpdesk.knowledge;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.example.helpdesk.ConditionalOnAi;
import com.example.helpdesk.knowledge.Source.Type;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * Makes help articles and example tickets searchable. It picks up whatever is not indexed yet, so
 * it catches up by itself after the model was unavailable.
 */
@Component
@ConditionalOnAi
public class KnowledgeIndexer {

	/** nomic-embed-text was trained with these prefixes. It needs them on both sides of a search. */
	static final String DOCUMENT_PREFIX = "search_document: ";

	static final String QUERY_PREFIX = "search_query: ";

	private final JdbcClient jdbc;

	private final VectorStore vectors;

	KnowledgeIndexer(JdbcClient jdbc, VectorStore vectors) {
		this.jdbc = jdbc;
		this.vectors = vectors;
	}

	/** Fails if the model is unavailable. Rows that were not indexed are picked up next time. */
	public int indexPending() {
		List<Entry> entries = jdbc.sql("""
				SELECT 'ARTICLE' AS type, id, slug, title, body AS content, NULL AS category, NULL AS priority
				FROM help_articles WHERE indexed_at IS NULL
				UNION ALL
				SELECT 'TICKET', t.id, NULL, t.title,
				       'Problem: ' || t.description || E'\\nAnswer: ' ||
				       (SELECT string_agg(m.body, E'\\n' ORDER BY m.id) FROM ticket_messages m WHERE m.ticket_id = t.id),
				       t.category, t.priority
				FROM tickets t WHERE t.ai_example AND t.status = 'RESOLVED' AND t.indexed_at IS NULL
				""").query(Entry.class).list();
		for (Entry entry : entries) {
			vectors.add(List.of(entry.toDocument()));
			String table = entry.type() == Type.ARTICLE ? "help_articles" : "tickets";
			jdbc.sql("UPDATE " + table + " SET indexed_at = now() WHERE id = ?").param(entry.id()).update();
		}
		return entries.size();
	}

	record Entry(Type type, Long id, String slug, String title, String content, String category, String priority) {

		Document toDocument() {
			// The same row always gets the same id, so indexing it again replaces the old text.
			UUID documentId = UUID.nameUUIDFromBytes((type + ":" + id).getBytes(StandardCharsets.UTF_8));
			Map<String, Object> metadata = type == Type.ARTICLE
					? Map.of("type", type.name(), "sourceId", id, "title", title, "slug", slug)
					: Map.of("type", type.name(), "sourceId", id, "title", title, "category", category, "priority",
							priority);
			return new Document(documentId.toString(), DOCUMENT_PREFIX + title + "\n" + content, metadata);
		}

	}

}
