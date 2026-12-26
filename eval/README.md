# Evaluation

`development.json` holds 8 made-up tickets for tuning prompts and the search threshold. The final evaluation set of 30 tickets is kept in a separate file and is never used for tuning.

## Run it

Postgres and Ollama must be running. The evaluation has its own database, so tickets from normal use cannot influence it.

```sh
docker compose exec postgres createdb -U helpdesk helpdesk_eval   # once
cd backend
./mvnw package -DskipTests
java -jar target/helpdesk-0.0.1-SNAPSHOT.jar --spring.profiles.active=demo,eval
```

Add `--helpdesk.eval.drafts=true` to write drafts too, or `--helpdesk.eval.file=...` for another set. Reports go to `reports/`.

## How tickets are labelled

| Category | Meaning |
|---|---|
| ACCOUNT | passwords, sign-in codes, locked accounts, permission to use a folder or system |
| HARDWARE | physical devices such as laptops, screens, printers, phones and docking stations |
| SOFTWARE | installing, updating or using a program, error messages, licences |
| NETWORK | wifi, VPN and internet connections |
| OTHER | anything that is not about IT |

| Priority | Meaning |
|---|---|
| URGENT | several people cannot work, or there is a security risk such as theft or a leaked password |
| HIGH | only one person is affected, and they cannot work at all or have a deadline today |
| MEDIUM | something is broken, but the person can still work |
| LOW | nothing is broken, or it can wait: a question, a request, a small annoyance |

The prompt uses the same definitions (`TriageGuide.java`).

## Tuning log

All runs used `llama3.2` on the 8 development tickets. The baseline, always guessing the most common label, gets 2 of 8 for both.

| Change | Category | Priority |
|---|---|---|
| Definitions in the prompt, no reference texts when classifying | 8 of 8 | 5 of 8 |
| Clearer line between URGENT and HIGH, and between MEDIUM and LOW | 8 of 8 | 6 of 8 |
| Ask who is affected first (removed again, no effect) | 8 of 8 | 6 of 8 |

Drafts are judged by reading them, not scored. The draft prompt was rewritten once more with general rules: skip steps the situation rules out, do not ask for known details, most likely fix first, escalate outages. Eight wordings were tried on these tickets. Results changed a lot with small changes: one version made the model invent phone numbers, and longer lists of rules worked worse than short ones. The chosen version improved dev-1, dev-3, dev-6 and dev-7, but the dev-4 draft lost the instruction to call the security team. Agents must compare a draft with its sources.

The search threshold is 0.63: the only off-topic ticket scored 0.58, and the lowest relevant one 0.68.

These numbers are optimistic, because the prompts were tuned on the same tickets.
