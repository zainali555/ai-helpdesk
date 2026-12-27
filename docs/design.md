# Design

This document explains how the helpdesk is built and why. The [README](../README.md) covers running it, the evaluation results and the known limitations.

## Goals

The project shows sound engineering around an unreliable AI component: human approval, visible sources, graceful failure and honest measurement. These came before extra features.

- Ticketing works without any AI.
- The AI helps agents and never replies to a user itself.
- Everything runs on an ordinary laptop. The development machine has 7.7 GB of RAM and no dedicated GPU, which shaped several choices below.

**Left out on purpose:** sign-up, email, attachments, follow-up messages from users, reopening tickets, article editing, live updates (the page polls) and cloud deployment.

## Architecture

One Spring Boot app, one React app and one Postgres database that also holds the vectors.

```
React (nginx) --/api--> Spring Boot --> Postgres + pgvector
                             └--background--> Ollama (on the host)
```

| Backend package | Responsibility |
|---|---|
| `auth` | Accounts, login and roles |
| `ticket` | Tickets, replies and the rules for changing them |
| `knowledge` | Indexing and searching help articles and example tickets |
| `ai` | Suggestions: prompts, background worker and draft tracking |
| `eval` | Runs an evaluation on labelled tickets |

`ticket` never depends on `ai`. It publishes events and `ai` listens, so ticketing does not notice whether AI exists.

### Main decisions

| Decision | Choice | Why not the alternative |
|---|---|---|
| Structure | Single app | A separate AI service adds deployment work with no benefit here |
| Login | Session cookie with CSRF protection, demo accounts | JWT adds token storage and revocation problems to a same-origin app |
| When AI runs | In the background after ticket creation, one ticket at a time | Users would have to wait for a slow local model |
| AI calls | One to classify, one to draft | A combined call asks more of a 3B model, and the evaluation can test them separately |
| Vector search | Exact search in Postgres | An approximate index can miss matches and brings nothing with so few texts |
| Ollama | Runs on the host, not in Docker | Docker gets only about half of the laptop's memory |

### Versions

Java 21, Spring Boot 4.2.1, Spring AI 2.1.1 (which requires Boot 4.2), PostgreSQL 17 with pgvector, React 19.3, Vite 8.4 and TypeScript. Boot manages the versions of Flyway, Testcontainers and JUnit 6, whose tests look the same as in JUnit 5.

## Tickets and roles

- **Status:** `OPEN → IN_PROGRESS → RESOLVED`
- **Category:** `ACCOUNT, HARDWARE, SOFTWARE, NETWORK, OTHER`
- **Priority:** `LOW, MEDIUM, HIGH, URGENT`. The prompt and the evaluation labels use the same written definitions.
- **Users** see only their own tickets. Other tickets return 404. They never see drafts or sources.
- **Agents** see the queue, assign tickets, set category and priority, reply and resolve.
- **Resolving** needs a category, a priority and at least one reply, and only the assigned agent can do it. Another agent can take over by reassigning the ticket first.
- **Conflicts:** every change names the ticket version the agent was looking at. The server refuses changes to an outdated version, so agents cannot overwrite each other without noticing.

Flyway owns every table: `users`, `tickets`, `ticket_messages`, `help_articles`, `ai_suggestions`, `ai_suggestion_sources` and `vector_store`.

## AI suggestions

1. A ticket is saved together with a `PENDING` suggestion, and the user gets an immediate response.
2. A background worker finds up to 3 help articles and up to 2 example tickets. They are searched separately, so neither crowds out the other.
3. The model returns a category and a priority as schema-constrained JSON, then writes a draft from the texts that were found.
4. The suggestion becomes `READY` or `FAILED`. No database transaction stays open during model calls.

**Human approval:** the AI code never writes messages. A message reaches the user only when a logged-in agent sends it. The server compares the sent text with the draft and records whether it was edited.

**Sources** come from the search and not from the model, so they cannot be invented. The full text is stored with the suggestion and shown next to the draft, so agents can check it even if an article changes later. If nothing is similar enough, there is no draft.

**Resolved tickets are opt-in:** the AI only uses a resolved ticket if the agent chose it as an example. The default is no.

### When AI is unavailable

- Starting the app makes no model call.
- Spring AI's automatic retries, up to 10 with long waits, are switched off, and calls have a timeout.
- A failed suggestion shows a "Try again" button. Agents can always reply themselves.
- Pending suggestions are rows in the database, so a restart does not lose them.
- A scheduled job indexes whatever is not indexed yet, so it catches up after an outage.
- The `no-ai` profile turns AI off completely.

### Choice of model

Business code uses only Spring AI interfaces. Ollama with `llama3.2` (3B) is the default. The `openai` profile supports any OpenAI-compatible API, for when the local model is too slow or too weak. Its key is read from an environment variable, and ticket text then leaves the computer.

Embeddings always use `nomic-embed-text`. Changing that model means indexing everything again, and a migration if the vector size differs.

`llama3.2` was accepted after a [speed and memory check](model-check.md) on the development laptop. The limits were 30 seconds to classify a ticket and 90 seconds to write a draft.

## Evaluation

30 made-up tickets have an expected category, priority and help article. One command writes a report with the accuracy next to an "always guess the most common label" baseline, every miss and the timings. Failed calls count as wrong.

To keep the result fair:

- Prompts and search thresholds were tuned only on a separate development set.
- The 30 labels were reviewed and committed before the first run.
- Nothing was tuned and no label was changed after that run.

The evaluation runs locally and not in CI, because it needs the model. See [how it works](../eval/README.md) and [the report](../eval/reports/evaluation.md).

## Testing

- **Backend:** integration tests run against a real Postgres with pgvector through Testcontainers. A small fake model server stands in for Ollama and the hosted API, so the tests use the real client code but need no model.
- **Frontend:** component tests cover the pages with a fake API.
- **What matters most:** users cannot read other tickets or any draft, no message exists until an agent sends one, conflicting changes are refused, and creating a ticket works when the AI times out.
- **In a browser:** the full flow was checked with the complete Docker setup from a clean checkout, with Ollama running and with it unreachable.

## References

- [Spring AI setup and supported versions](https://docs.spring.io/spring-ai/reference/get-started/project-setup.html)
- [Ollama chat](https://docs.spring.io/spring-ai/reference/integrations/models/ollama/chat.html)
- [pgvector store](https://docs.spring.io/spring-ai/reference/integrations/vector-stores/pgvector.html)
- [Retry defaults](https://docs.spring.io/spring-ai/reference/resilience/retry.html)
- [Native structured output](https://docs.spring.io/spring-ai/reference/structured-output/native.html)
