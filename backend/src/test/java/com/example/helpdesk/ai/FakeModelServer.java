package com.example.helpdesk.ai;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Speaks just enough of the Ollama and OpenAI protocols to test the real client code, including
 * timeouts and broken answers, without loading a model.
 */
class FakeModelServer {

	private static final JsonMapper JSON = new JsonMapper();

	private final HttpServer server;

	final List<JsonNode> chatRequests = new CopyOnWriteArrayList<>();

	final AtomicInteger requests = new AtomicInteger();

	final List<String> authorizationHeaders = new CopyOnWriteArrayList<>();

	volatile String classification;

	volatile String draft;

	volatile boolean down;

	volatile long delayMillis;

	FakeModelServer() {
		try {
			server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
		}
		catch (IOException ex) {
			throw new UncheckedIOException(ex);
		}
		server.setExecutor(Executors.newCachedThreadPool(task -> {
			Thread thread = new Thread(task);
			thread.setDaemon(true);
			return thread;
		}));
		server.createContext("/api/embed", exchange -> respond(exchange, this::embed));
		server.createContext("/api/chat", exchange -> respond(exchange, this::ollamaChat));
		server.createContext("/v1/chat/completions", exchange -> respond(exchange, this::openAiChat));
		server.start();
		reset();
	}

	void reset() {
		chatRequests.clear();
		requests.set(0);
		authorizationHeaders.clear();
		classification = "{\"category\": \"HARDWARE\", \"priority\": \"HIGH\"}";
		draft = "Please add paper to the printer.";
		down = false;
		delayMillis = 0;
	}

	String url() {
		return "http://localhost:" + server.getAddress().getPort();
	}

	private Object embed(JsonNode request) {
		List<float[]> vectors = new ArrayList<>();
		JsonNode input = request.get("input");
		if (input.isArray()) {
			input.forEach(text -> vectors.add(vector(text.asString())));
		}
		else {
			vectors.add(vector(input.asString()));
		}
		return Map.of("model", "nomic-embed-text", "embeddings", vectors);
	}

	/** Texts that share words get similar vectors, which is enough to test searching. */
	private static float[] vector(String text) {
		float[] vector = new float[768];
		for (String word : text.replaceFirst("^search_(query|document): ", "").toLowerCase(Locale.ROOT).split("\\W+")) {
			if (word.length() > 3) {
				vector[Math.floorMod(word.hashCode(), 768)] += 1;
			}
		}
		vector[0] += 0.01f;
		return vector;
	}

	private Object ollamaChat(JsonNode request) {
		return Map.of("model", "llama3.2", "created_at", "2026-01-01T00:00:00Z", "done", true, "done_reason", "stop",
				"message", Map.of("role", "assistant", "content", answer(request, "format")));
	}

	private Object openAiChat(JsonNode request) {
		return Map.of("id", "1", "object", "chat.completion", "created", 1, "model", "hosted-model", "choices",
				List.of(Map.of("index", 0, "finish_reason", "stop", "message",
						Map.of("role", "assistant", "content", answer(request, "response_format")))));
	}

	/** Only classification asks for structured output. */
	private String answer(JsonNode request, String formatField) {
		chatRequests.add(request);
		return request.hasNonNull(formatField) ? classification : draft;
	}

	private void respond(HttpExchange exchange, Handler handler) throws IOException {
		requests.incrementAndGet();
		try (exchange) {
			JsonNode request = JSON.readTree(exchange.getRequestBody());
			String authorization = exchange.getRequestHeaders().getFirst("Authorization");
			if (authorization != null) {
				authorizationHeaders.add(authorization);
			}
			Object response = handler.handle(request);
			Thread.sleep(delayMillis);
			byte[] body = down ? "{\"error\": \"unavailable\"}".getBytes() : JSON.writeValueAsBytes(response);
			exchange.getResponseHeaders().set("Content-Type", "application/json");
			exchange.sendResponseHeaders(down ? 503 : 200, body.length);
			exchange.getResponseBody().write(body);
		}
		catch (InterruptedException ex) {
			Thread.currentThread().interrupt();
		}
	}

	private interface Handler {

		Object handle(JsonNode request);

	}

}
