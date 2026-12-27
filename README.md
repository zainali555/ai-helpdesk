# AI-assisted helpdesk

Users create IT support tickets, and agents answer them. A local AI model suggests a category, a priority and a draft reply based on help articles and earlier tickets. Nothing reaches the user until an agent sends it, and ticketing keeps working when the AI does not.

> **An agent must check every suggestion.** In the evaluation on 30 made-up tickets, **12 of the 22 AI drafts had a real problem**, such as an invented claim or a missing safety step. The suggested priority also **missed two of the three security tickets**: it rated a misused account and a lost work phone as Low instead of Urgent.

![An agent compares the AI draft with the full text of its source](docs/images/agent-review.png)

This screenshot shows why. The article on the right starts with calling the security team, and the AI draft on the left leaves that out.

## How well does the AI work?

One run of `llama3.2` (3B, on a laptop without a GPU) on 30 tickets whose labels were reviewed before the run. Nothing was tuned afterwards.

| | Correct | Always guessing the most common label |
|---|---|---|
| Category | 25 of 30 (83%) | 7 of 30 (23%) |
| Priority | 22 of 30 (73%) | 10 of 30 (33%) |
| Right help article first, or correctly none | 27 of 30 (90%) | |

| Reading the 22 drafts next to their sources | Drafts |
|---|---|
| Missing safety step | 1 |
| Invented or copied claims, or promises nobody has made | 8 |
| Wrong or useless advice | 3 |
| No problem, or only a small one | 10 |

One ticket is worth 3.3 points. The tickets and the help articles have the same author, and some tickets resemble the examples the AI can find, so real users would probably get lower scores. The draft check is one reader's judgement, made by the AI coding assistant that helped build this project. See [the full report](eval/reports/evaluation.md) and [how the evaluation works](eval/README.md).

## Run it

You need Docker, and [Ollama](https://ollama.com) for the AI suggestions. Everything else works without Ollama.

```sh
ollama pull llama3.2
ollama pull nomic-embed-text
docker compose --profile app up -d --build --wait
```

Open http://localhost:3000 and log in with one of the demo accounts. The password is always `helpdesk-demo`.

| Email | Role |
|---|---|
| uma@example.com, leo@example.com | USER |
| amir@example.com, sofia@example.com | AGENT |

Create a ticket as Uma, then open it as Sofia. A suggestion takes about half a minute on a laptop, and the first one longer. `docker compose --profile app down` stops everything and keeps the data. Development uses the same database, so do not run both backends at once: only one may process suggestions.

This setup is for trying the project out: it has public demo passwords and no HTTPS, and it only listens on your own computer.

### Choose the AI provider

Set `HELPDESK_PROFILES` before starting Compose, or use the same profiles with `spring-boot.run.profiles` during development.

| Profiles | Effect |
|---|---|
| `demo` | Local Ollama, demo accounts, help articles and example tickets. The default |
| `demo,no-ai` | Switches AI off completely |
| `demo,openai` | Uses an OpenAI-compatible API for suggestions. Set `OPENAI_API_KEY`, `OPENAI_MODEL` and, for other providers, `OPENAI_BASE_URL`. **Ticket text is then sent to that provider.** Search still needs Ollama. Tested only against Ollama's own compatible API, not with a hosted provider |

## How it works

```mermaid
flowchart LR
    Browser -->|"/api"| App["Spring Boot"]
    App --> DB[("Postgres + pgvector")]
    App -.->|in the background| Ollama
```

1. A new ticket is saved together with a waiting suggestion, and the user gets an answer immediately.
2. A background worker searches the help articles and the example tickets by meaning, using vectors in Postgres.
3. The model chooses a category and a priority from fixed lists, then writes a draft from the texts that were found. If nothing fits, there is no draft.
4. The agent sees the draft next to the full source texts, edits it and sends it. The server records whether it was sent unchanged or edited.

- **The AI cannot send anything.** Its code only writes suggestions, which users cannot see. A message needs a logged-in agent.
- **AI failures stay separate.** A timeout or a bad answer marks the suggestion as failed, and the agent can try again or reply without it.
- **Agents cannot overwrite each other.** Every change names the ticket version the agent was looking at, and the server refuses outdated ones.
- **Resolved tickets are not reused automatically.** An agent has to choose a ticket as an example.

Built with Java 21, Spring Boot 4.2, Spring AI 2.1, PostgreSQL 17 with pgvector, Flyway, React 19 and TypeScript. The reasons behind the main choices are in [the design](docs/design.md).

![The agent queue](docs/images/queue.png)

## Develop and test

You need Java 21, Node 26 and Docker. Only Postgres runs in Docker.

```sh
docker compose up -d
cd backend && ./mvnw spring-boot:run "-Dspring-boot.run.profiles=demo"
cd frontend && npm install && npm run dev
```

Run the last two in separate terminals, then open http://localhost:5173.

```sh
cd backend && ./mvnw verify        # needs Docker, for a temporary Postgres
cd frontend && npm test && npm run lint && npm run build
```

The tests use a small fake model server, so they need no AI model. `node scripts/model-check.mjs` measures speed and memory of the local model; see [the results](docs/model-check.md).

## Known limitations

- **Drafts can leave out the most important step.** The draft for a misused account (eval-6) did not say to tell the security team. During development, a draft for a stolen laptop (dev-4) left out the call to the security team, although its source says to do that first.
- **Drafts can invent things.** Examples are steps the user has supposedly tried (eval-8, eval-9) and promises such as "we will send a technician".
- **Drafts can copy from earlier tickets.** One blamed "the hotel network" for a problem at home (eval-22). The page labels earlier tickets and reminds agents to check, but nothing blocks such a draft.
- **The AI can underrate security problems.** It rated a misused account (eval-6), a lost phone (eval-12) and a stolen phone (dev-21) as Low. Agents must check the priority of every ticket.
- **Unrelated sources can still appear.** The search thresholds rest on a small set of made-up tickets, and the scores of related and unrelated texts overlap. In the development evaluation, 2 of 13 tickets that no article answers still got a source, and both drafts were wrong: a stuck lift (dev-17) got the advice to open the lift's control panel, and a window that does not close (dev-16) got the advice to close the program and restart the laptop. A stricter threshold for earlier tickets had removed three other wrong drafts.
- **Example tickets can contain personal details.** The demo data is fictional. Real use would need redaction.
- **Left out on purpose:** sign-up, email, attachments, follow-up messages from users, reopening tickets and editing articles.

## Future work

None of these ideas has been applied or tested. The 30 evaluation tickets have now been seen, so a fair test of any of them needs new tickets, ideally written by somebody else.

- **Flag security tickets with fixed rules**, for example words such as "stolen", "lost" or "password", in addition to the model's priority.
- **Try a stronger model** through the `openai` profile and compare it on the same tickets.
- **Use fixed texts for outages**, instead of letting the model write promises. The current prompt itself asks it to say that an outage is being escalated.
- **Check drafts automatically**: warn when a phone number or urgent step from the source is missing, or when the draft contains one that is in no source.
- **Give the model only help articles**, and show earlier tickets to the agent alone, so that it cannot copy from them.
- **Improve the search** by combining it with keyword search, or by asking a model whether each source really fits.
- **Require a confirmation** before a draft can be sent unchanged.

## Licence

[MIT](LICENSE)
