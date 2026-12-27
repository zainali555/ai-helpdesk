# Evaluation

`development.json` holds 21 tickets for tuning prompts and the search threshold: 8 original ones (dev-1 to dev-8), 12 that no help article answers (dev-9 to dev-20), and a stolen phone (dev-21) that is a known miss. dev-9, dev-10 and dev-21 come from manual testing. The final evaluation set of 30 tickets is kept in a separate file and is never used for tuning.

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

These runs used `llama3.2` on the 8 original tickets. The baseline, always guessing the most common label, gets 2 of 8 for both.

| Change | Category | Priority |
|---|---|---|
| Definitions in the prompt, no reference texts when classifying | 8 of 8 | 5 of 8 |
| Clearer line between URGENT and HIGH, and between MEDIUM and LOW | 8 of 8 | 6 of 8 |
| Ask who is affected first (removed again, no effect) | 8 of 8 | 6 of 8 |

Drafts are judged by reading them, not scored. The draft prompt was rewritten once more with general rules: skip steps the situation rules out, do not ask for known details, most likely fix first, escalate outages. Eight wordings were tried on these tickets. Results changed a lot with small changes: one version made the model invent phone numbers, and longer lists of rules worked worse than short ones. The chosen version improved dev-1, dev-3, dev-6 and dev-7, but the dev-4 draft lost the instruction to call the security team. Agents must compare a draft with its sources.

The search threshold was 0.63 at first, based on a single off-topic ticket. Manual testing then showed unrelated sources, so 12 unrelated tickets were added and thresholds from 0.60 to 0.72 compared. It is now 0.66 for articles and 0.68 for earlier tickets, and a source is also dropped if it scores more than 0.05 below the best one of its type.

| Rule | Right article kept, of 7 | Unrelated tickets that still get a source, of 13 |
|---|---|---|
| 0.63 | 7 | 7 |
| 0.66 and at most 0.05 below the best | 7 | 5 |
| 0.68 | 6 | 1 |
| **0.66 for articles, 0.68 for earlier tickets, at most 0.05 below the best** | **7** | **2** |

A higher threshold for articles would hide the right article for the stolen phone, which scores only 0.663, while a stuck lift scores 0.681 against the printer article. No threshold separates the two groups, and these rest on a small set.

Results on all 21 tickets: category 19 (baseline 13), priority 14 (baseline 9), right article first 19. The stolen phone was rated Other and Low instead of Hardware and Urgent. Nothing was tuned for it. The stricter threshold for earlier tickets changed none of these scores. It removed the wrong drafts for dev-10, dev-14 and dev-20. Those for dev-16 (window) and dev-17 (lift) remain, because they come from articles.

The report lists only articles. A ticket with no article can still have a draft if an earlier ticket was found.

These numbers are optimistic, because the prompts and the threshold were tuned on the same tickets.
