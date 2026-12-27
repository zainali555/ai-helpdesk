# AI-assisted helpdesk

A helpdesk where AI suggests a category, a priority and a draft reply, and an agent approves everything before it is sent. Agents see each AI draft next to the full text of its sources, and the app records whether they sent it unchanged or edited it. Work in progress: the final evaluation and the full Docker Compose setup are still missing. See [the design](docs/design.md).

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
- **Unrelated sources can still appear.** The search thresholds rest on a small set of made-up tickets, and the scores of related and unrelated texts overlap. In the development evaluation, 2 of 13 tickets that no article answers still got a source, and both drafts were wrong: a stuck lift (dev-17) got the advice to open the lift's control panel, and a window that does not close (dev-16) got the advice to close the program and restart the laptop. A stricter threshold for earlier tickets had removed three other wrong drafts.
- **Drafts can copy from earlier tickets.** Details and actions that belong to someone else, such as "we have asked facilities to repair yours", can end up in a new draft. The page labels earlier tickets and reminds agents to check, but nothing blocks such a draft.
- **The AI can underrate a theft.** It rated a stolen phone (dev-21) as Other and Low, although the definitions make theft Urgent. Agents must check the priority of every ticket, and should not rely on the suggested one to spot urgent tickets.
