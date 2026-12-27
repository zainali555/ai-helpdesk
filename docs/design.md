# AI-assisted helpdesk: design and milestones

## Context

This is a portfolio project to build in about 5 days: a helpdesk where AI helps agents but never replies to a user itself. The repo is empty. Ticketing comes first and must work without AI. There is a review stop after every milestone.

I think the main thing to show is sound engineering around an unreliable AI component: human approval, visible sources, graceful failure and honest measurement. I favoured those over extra features.

**Main constraint: this laptop has 7.7 GB RAM (0.7 GB free when checked) and no dedicated GPU.** Docker has 3.9 GB of that. So:
- Ollama runs directly on Windows, not in Docker. It is installed and already has `llama3.2` (3B) and `nomic-embed-text`, so we use those.
- Suggestions are generated in the background, one at a time.
- Milestone 1 measures `llama3.2` on this laptop before anything depends on it (see "Model check").
- During development only Postgres runs in Docker. The backend and frontend run natively. The full Compose setup is built and tested in milestone 5.

## Versions

Checked against Maven Central, npm and the Spring AI docs.

| Part | Version |
|---|---|
| Java / Spring Boot | 21 / 4.2.1 |
| Spring AI | 2.1.1 (2.1.x requires Boot 4.2.x) |
| Flyway, Testcontainers, JUnit | 12.11.0, 2.0.5, 6.1.3, all managed by Boot |
| Database | PostgreSQL 17 with pgvector |
| Frontend | React 19.3, Vite 8.4, TypeScript |
| Build | Maven, through the wrapper |

JUnit 6 replaces JUnit 5 here because Boot 4.2 manages it. The Jupiter API (`@Test` and so on) is the same style.

## Design

**Shape:** one Spring Boot app, one React app, one Postgres database that also holds the vectors.

```
React (nginx) --/api--> Spring Boot --> Postgres + pgvector
                             └--background--> Ollama (on the host)
```

Backend packages: `auth`, `ticket`, `knowledge`, `ai`, `eval`. `ticket` never depends on `ai`: it publishes events and `ai` listens.

**Main choices**

| Decision | Choice | Why not the alternative |
|---|---|---|
| Structure | Single app | A separate AI service adds deployment work with no benefit here |
| Login | Session cookie with CSRF protection, seeded demo accounts | JWT adds token storage and revocation problems to a same-origin app |
| When AI runs | In the background after ticket creation | Running it in the request would make users wait on a slow local model |
| AI calls | One to classify, one to draft | A combined call asks more of a 3B model, and evaluation only needs the first |

**Data:** `users`, `tickets`, `ticket_messages`, `help_articles`, `ai_suggestions`, `ai_suggestion_sources`, `vector_store`. Flyway owns every table, including the vector table.

- Status: `OPEN → IN_PROGRESS → RESOLVED`
- Resolving needs a category, a priority and at least one reply, and only the assigned agent can do it. Another agent can take over by reassigning the ticket first.
- Category: `ACCOUNT, HARDWARE, SOFTWARE, NETWORK, OTHER`
- Priority: `LOW, MEDIUM, HIGH, URGENT`, with written definitions used in both the prompt and the evaluation labels

**Roles:** users see only their own tickets, and other tickets return 404. Agents see the queue, assign tickets, set category and priority, reply and resolve. Drafts and sources are visible to agents only.

**AI flow**
1. A ticket is saved together with a `PENDING` suggestion, and the user gets an immediate response.
2. A background worker retrieves the top 3 help articles and the top 2 example tickets, searched separately so neither crowds out the other.
3. The model returns category and priority as schema-constrained JSON, then writes a draft from the retrieved text.
4. The suggestion becomes `READY` or `FAILED`. No database transaction stays open during model calls.

**Sources** come from the retrieval step, not from the model, so they cannot be invented. The UI labels them "Sources provided to the AI". If nothing relevant is found, there is no draft and the UI says so.

**Approval rule, enforced on the server:** the AI code can only write to `ai_suggestions`. A message reaches the user only when a logged-in agent submits the reply. We record whether the draft was sent unchanged or edited.

**When AI is unavailable**
- Startup makes no model call, so the vector size (768) is set explicitly.
- Spring AI retries up to 10 times with long waits by default. We switch that off and add a timeout.
- Failures show "AI suggestion unavailable" with a Retry button. Manual replies always work.
- Pending suggestions are rows in the database, so a restart does not lose them.
- Articles and example tickets are indexed by a scheduled job that picks up anything not yet indexed, so it catches up after an outage.
- A `no-ai` profile turns AI off completely.

**Configurable provider:** business code uses only Spring AI interfaces. Ollama is the default. The `openai` profile supports any OpenAI-compatible API and is the fallback if the local model is too slow, so it is a required part of milestone 3. I can test the wiring for free against Ollama's own compatible endpoint; testing a real hosted provider needs your API key, supplied as an environment variable and never committed. With a hosted provider, ticket text leaves the laptop, which the README will say. Embeddings stay on `nomic-embed-text`; changing that model means re-indexing, and a migration if the vector size differs.

**Evaluation:** 30 made-up tickets, each with an expected category, priority and article, kept separate from the seeded data. One command writes a Markdown and JSON report with:
- category and priority accuracy, next to an "always guess the most common label" baseline
- how often the right article ranked first, and in the top 3
- every miss, the model used and the timings; failed calls count as wrong

**Keeping the evaluation fair:** prompts and the similarity threshold are tuned only on a separate set of development examples (8 at first, 21 after manual testing), stored in their own file. You review the 30 labels before the first evaluation run. After that run, I don't tune anything against the 30 tickets or change labels to improve the score. If you correct a genuine label mistake later, the README will note it.

It runs locally and not in CI, because it needs the model. With 30 tickets, one ticket is worth 3.3 points, and the README will say so.

**Left out:** sign-up, email, attachments, user follow-up messages, reopening tickets, article editing, live updates (the page polls) and cloud deployment.

**Resolved tickets are opt-in:** the AI only uses a resolved ticket if the agent chose it as an example when resolving. The default is no.

**Known limitation:** a draft based on an example ticket could still repeat another person's details. Choosing examples and reviewing drafts reduce that risk, but real use would need redaction. The README will mention it.

## Model check (milestone 1)

A small script calls Ollama with prompts of realistic size: one classification and one draft with about 5 retrieved texts. It runs with Postgres, the backend and the frontend running, as in normal development. It records:
- first-call time (model loading) and typical time over several later calls
- tokens per second for reading the prompt and for writing
- Ollama's memory use, lowest free RAM, and any failure or heavy swapping
- embedding time, and the cost of switching between the two models

My proposed pass mark is a classification within 30 seconds and a draft within 90 seconds once loaded, with no failures. If it misses, I test `llama3.2:1b` too. You get the numbers and a recommendation at the milestone 1 stop, and you choose between 3B, 1B and the `openai` profile.

**Decision after milestone 1:** keep `llama3.2` for now and decide again in milestone 3. After prompt tuning, milestone 3 reports category and priority accuracy on the development examples, next to the "always guess the most common label" baseline. See [the measurements](model-check.md).

## Milestones

The plan is one milestone a day. Each should take me roughly 10–30 minutes, including builds and tests, so the rest of the day is yours for review. Model speed on this laptop could lengthen 3–5; the model check will show by how much.

| # | What gets built | Done when |
|---|---|---|
| **1. Foundation and login** | Backend and React skeletons, Postgres in Compose, first migration, login and roles, model check, CI workflow, this design saved as `docs/design.md` | Both roles can log in; tests prove role restrictions; you have speed and memory figures and have chosen a model |
| **2. Ticketing** | Create and track tickets, agent queue, assign, reply, resolve; API and UI | The whole helpdesk works with no AI code in the project |
| **3. AI backend** | About 15 help articles and 15 resolved tickets, indexing, retrieval, classification, drafts, failure handling, the `openai` profile, about 8 development examples for prompt tuning | A real ticket gets a suggestion with sources; tests cover timeout, bad output and AI switched off; the `openai` profile works against a compatible endpoint |
| **4. Agent review UI** | Suggestion panel, sources, accept category and priority, approve or edit the draft, retry | Full flow works in a browser, and ticketing still works with Ollama stopped |
| **5. Evaluation and polish** | 30 labelled tickets, **a stop for you to review the labels**, then the first run and report; full Compose setup; README with architecture, screenshots, results and limitations | The report comes from a real run on labels you reviewed, and a clean checkout starts with Compose from the README |

If time runs short, I would cut visual polish first, then the number of seeded articles and resolved tickets. I would not cut the approval rule, outage handling, the `openai` profile or the evaluation.

**At each stop** I run the tests, show the results, explain the changes and wait. After you approve a milestone I commit it locally. I won't push or create a GitHub repo unless you ask, and the CI workflow stays unproven until it is pushed.

## Files

- `backend/`: `pom.xml`, `src/main/java/.../{auth,ticket,knowledge,ai,eval}`, `src/main/resources/db/migration`, `application*.yml`
- `frontend/`: `src/{api,pages,components}`, `nginx.conf`
- `eval/`: development examples, the 30 tickets and reports, in separate files
- `scripts/`: the model check
- Root: `compose.yaml` (Postgres by default, the full app behind a Compose profile), `.github/workflows/ci.yml`, `docs/design.md`, `README.md`

## Verification

- **Automated:** `./mvnw verify` runs unit tests and integration tests against real Postgres with pgvector through Testcontainers. The model is faked, so tests are repeatable. `npm test` and `npm run build` cover the frontend.
- **Tests that matter most:** a user cannot read another user's ticket or any draft; no message exists until an agent submits one; two agents assigning the same ticket at once are handled cleanly; ticket creation succeeds when the AI times out.
- **By hand, in a browser:** create a ticket as a user, review and edit the draft as an agent, and check the user sees only the sent reply. Then stop Ollama and repeat with a manual reply.
- **Final check:** repeat that flow in milestone 5 with the full Compose setup, from a clean checkout.

## References

- [Spring AI setup and supported versions](https://docs.spring.io/spring-ai/reference/get-started/project-setup.html)
- [Ollama chat](https://docs.spring.io/spring-ai/reference/integrations/models/ollama/chat.html)
- [pgvector store](https://docs.spring.io/spring-ai/reference/integrations/vector-stores/pgvector.html)
- [Retry defaults](https://docs.spring.io/spring-ai/reference/resilience/retry.html)
- [Native structured output](https://docs.spring.io/spring-ai/reference/structured-output/native.html)
