# AI-assisted helpdesk

A helpdesk where AI suggests a category, a priority and a draft reply, and an agent approves everything before it is sent. Work in progress: login and ticketing work, and the AI part is next. See [the design](docs/design.md).

## Run it for development

You need Java 21, Node 26 and Docker. Only Postgres runs in Docker.

```sh
docker compose up -d
cd backend && ./mvnw spring-boot:run "-Dspring-boot.run.profiles=demo"
cd frontend && npm install && npm run dev
```

Run the last two in separate terminals, then open http://localhost:5173.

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

`node scripts/model-check.mjs` measures the local AI model on your machine. Results so far are in [docs/model-check.md](docs/model-check.md).
