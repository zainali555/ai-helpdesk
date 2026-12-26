package com.example.helpdesk.knowledge;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.example.helpdesk.ConditionalOnAi;
import com.example.helpdesk.knowledge.Source.Type;
import com.example.helpdesk.ticket.Category;
import com.example.helpdesk.ticket.Priority;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnAi
public class KnowledgeSearch {

	private static final int ARTICLES = 3;

	private static final int TICKETS = 2;

	private final VectorStore vectors;

	private final double threshold;

	KnowledgeSearch(VectorStore vectors, @Value("${helpdesk.ai.similarity-threshold}") double threshold) {
		this.vectors = vectors;
		this.threshold = threshold;
	}

	/**
	 * Finds the best articles, then the best example tickets. They are searched separately so that
	 * neither can crowd out the other. The list is empty if nothing is similar enough.
	 */
	public List<Source> search(String title, String description) {
		String query = KnowledgeIndexer.QUERY_PREFIX + title + "\n" + description;
		List<Source> sources = new ArrayList<>(search(query, Type.ARTICLE, ARTICLES));
		sources.addAll(search(query, Type.TICKET, TICKETS));
		return sources;
	}

	private List<Source> search(String query, Type type, int limit) {
		return vectors.similaritySearch(SearchRequest.builder()
			.query(query)
			.topK(limit)
			.similarityThreshold(threshold)
			.filterExpression("type == '" + type + "'")
			.build()).stream().map(KnowledgeSearch::toSource).toList();
	}

	private static Source toSource(Document document) {
		Map<String, Object> metadata = document.getMetadata();
		Type type = Type.valueOf((String) metadata.get("type"));
		boolean ticket = type == Type.TICKET;
		return new Source(type, ((Number) metadata.get("sourceId")).longValue(), (String) metadata.get("slug"),
				(String) metadata.get("title"),
				document.getText().substring(KnowledgeIndexer.DOCUMENT_PREFIX.length()),
				ticket ? Category.valueOf((String) metadata.get("category")) : null,
				ticket ? Priority.valueOf((String) metadata.get("priority")) : null, document.getScore());
	}

}
