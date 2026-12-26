# AI-assisted helpdesk

A helpdesk where AI suggests a category, a priority and a draft reply, and an agent approves everything before it is sent. Work in progress: ticketing works and the AI creates suggestions, but agents cannot see them on the page yet. See [the design](docs/design.md).

## Run it for development

You need Java 21, Node 26 and Docker. Only Postgres runs in Docker.

```sh
docker compose up -d
cd backend && ./mvnw spring-boot:run "-Dspring-boot.run.profiles=demo"
cd frontend && npm install && npm run dev
```

Run the last two in separate terminals, then open http://localhost:5173.

AI suggestions need [Ollama](https://ollama.com) with two models. Everything else works without it.

```sh
ollama pull llama3.2
ollama pull nomic-embed-text
```

| Profile | Effect |
|---|---|
| `demo` | Adds demo accounts, help articles and example tickets |
| `demo,no-ai` | Switches AI off completely |
| `demo,openai` | Uses an OpenAI-compatible API for suggestions. Set `OPENAI_API_KEY`, `OPENAI_MODEL` and, for other providers, `OPENAI_BASE_URL`. **Ticket text is then sent to that provider.** Search still needs Ollama. |

The `demo` profile adds these accounts, all with the password `helpdesk-demo`. Do not use it on a real deployment.

| Email | Role |
|---|---|
| uma@example.com, leo@example.com | USER |
| amir@example.com, sofia@example.com | AGENT |

## Test it

```sh
cd backend && ./mvnw verify        # needs Docker, for a temporary Postgres
cd frontend && npm test && npm run lint && npm run build
```

`node scripts/model-check.mjs` measures the local AI model on your machine. Results so far are in [docs/model-check.md](docs/model-check.md). To measure how good the suggestions are, see [eval/README.md](eval/README.md).

## Known limitations

- **Drafts can leave out the most important step.** In the development evaluation, `llama3.2` answered a ticket about a stolen laptop (dev-4) without telling the user to call the security team, although its source says to do that first. Drafts can also promise things nobody has done, such as "we are investigating". Agents have to compare every draft with its sources before sending it. See [the tuning log](eval/README.md#tuning-log).
