# Model check: llama3.2 (3B) on the development laptop

Measured on 2026-12-25 with `node scripts/model-check.mjs llama3.2`, on an Intel i5-1235U with 7.7 GB RAM and no dedicated GPU. Postgres, the backend, the frontend and VS Code were running. Prompts were about 690 tokens, including five retrieved texts. The script ran three times.

| | Run 1 | Run 2 | Run 3 | Limit |
|---|---|---|---|---|
| Classify, median | 23.5 s | 23.8 s | 22.2 s | 30 s |
| Draft, median | 36.4 s | 41.9 s | 39.9 s | 90 s |
| First call, including loading | 29.1 s | 38.2 s | 32.6 s | |
| Lowest free RAM | under 50 MB | 1 MB | 296 MB | |

- A ticket needs about one minute for classification and a draft together.
- Both models fit in memory together, so switching between them costs almost nothing.
- Paging after loading averaged 22 MB/s (run 3 only; the first two runs did not measure it). No call failed, but memory is tight.

## Quality warning

These prompts were first attempts, not tuned, and four tickets prove little. Still:

- All four tickets were classified as `NETWORK`, including a broken printer and a locked account.
- The sample draft was written as if by the customer, not the agent.
