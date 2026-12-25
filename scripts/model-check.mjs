// Measures how fast a local Ollama chat model is on this machine, and how much memory it leaves.
// Usage: node scripts/model-check.mjs [chat-model]     (default: llama3.2)
// Run it with Postgres, the backend and the frontend already running, as in normal development.
import { execFileSync } from 'node:child_process'
import os from 'node:os'

const OLLAMA = process.env.OLLAMA_URL ?? 'http://127.0.0.1:11434'
const CHAT_MODEL = process.argv[2] ?? 'llama3.2'
const EMBED_MODEL = 'nomic-embed-text'
const LIMITS = { classify: 30, draft: 90 }
const OPTIONS = { temperature: 0, num_ctx: 4096 }

const SOURCES = [
  `Article: Reset your password. If you have forgotten your password, open the sign-in page and choose "Forgot password". Enter your work email address and we will send a link that is valid for 30 minutes. Choose a password of at least 14 characters that you have not used before. After five failed attempts the account locks for 15 minutes, and then unlocks by itself. If you no longer have access to the phone that receives your sign-in codes, an agent has to verify your identity before resetting it. After a password change, sign out and back in on your phone and laptop, because saved passwords in the mail app and the VPN client keep trying the old one and can lock the account again.`,
  `Article: Connect to the VPN. The VPN is needed for the file server and the finance system, but not for email or chat. Open the VPN client, choose the "Office" profile and sign in with your work email address. Approve the prompt on your phone. If the client stays on "Connecting", check that you can open an ordinary website first, then switch from guest or hotel wifi to a phone hotspot, because some public networks block VPN traffic. If the client reports an authentication error, your saved password is probably out of date: remove the saved profile, restart the client and sign in again. Error 809 means that the network is blocking the connection.`,
  `Article: Printer problems. Check that the printer shows "Ready" on its display and that it has paper and toner. On your laptop, open the print queue and cancel any job that is stuck, then print a test page. If the printer is missing from the list, add it again by choosing "Add printer" and searching for the floor and room number. Printers are only visible on the office network, so connect to the office wifi or the VPN first. If pages come out blank or streaked, tell the helpdesk the room number so that the cartridge can be replaced. Do not open the rear cover yourself, because the fuser stays hot for up to an hour.`,
  `Resolved ticket: VPN stopped working after password change. The user changed their password on Monday, and since then the VPN client had rejected their sign-in while email worked. Reply that solved it: Please remove the saved "Office" profile in the VPN client, restart the client and sign in with your new password. The client was still using the old password. If your account is locked, wait 15 minutes before you try again.`,
  `Resolved ticket: Cannot open shared drive from home. The user could browse the web and read email, but the shared drive showed as disconnected. Reply that solved it: The shared drive is only reachable through the VPN. Please connect to the VPN first, and then open the drive again from the file explorer. If it still shows as disconnected, restart your laptop while the VPN is connected.`,
]

const TICKETS = [
  'VPN rejects my login. I changed my password yesterday and now the VPN client says authentication failed. Email works. I have a client call at 3pm and need the finance system for it.',
  'Printer on floor 2 prints blank pages. Everyone in our team has the same problem since this morning. We can use the printer on floor 3 for now, but it is a long walk.',
  'Locked out of my account. I tried my password several times and now it says the account is locked. I also got a new phone last week, so I am not receiving the codes any more.',
  'Shared drive is missing. I am working from home today and the shared drive has a red cross on it. No rush, I can work on something else until tomorrow.',
]

const SCHEMA = {
  type: 'object',
  properties: {
    category: { type: 'string', enum: ['ACCOUNT', 'HARDWARE', 'SOFTWARE', 'NETWORK', 'OTHER'] },
    priority: { type: 'string', enum: ['LOW', 'MEDIUM', 'HIGH', 'URGENT'] },
  },
  required: ['category', 'priority'],
}

const seconds = (ns) => (ns ?? 0) / 1e9
const mb = (bytes) => Math.round(bytes / 1024 ** 2)
const gb = (bytes) => (bytes / 1024 ** 3).toFixed(1)
const median = (values) => {
  const sorted = [...values].sort((a, b) => a - b)
  const mid = Math.floor(sorted.length / 2)
  return sorted.length % 2 ? sorted[mid] : (sorted[mid - 1] + sorted[mid]) / 2
}

async function post(path, body) {
  const response = await fetch(OLLAMA + path, { method: 'POST', body: JSON.stringify(body) })
  if (!response.ok) throw new Error(`${path} returned ${response.status}: ${await response.text()}`)
  return response.json()
}

// The order of the sources changes per ticket. Ollama reuses work for a repeated start of a
// prompt, and identical prompts would make the later runs look faster than real use.
const context = (i) => [...SOURCES.slice(i), ...SOURCES.slice(0, i)].join('\n\n')

async function chat(name, i, system, extra) {
  const started = performance.now()
  const result = await post('/api/chat', {
    model: CHAT_MODEL,
    stream: false,
    messages: [
      { role: 'system', content: system },
      { role: 'user', content: `Reference material:\n${context(i)}\n\nTicket:\n${TICKETS[i]}` },
    ],
    ...extra,
    options: { ...OPTIONS, ...extra.options },
  })
  const run = {
    name,
    total: (performance.now() - started) / 1000,
    load: seconds(result.load_duration),
    promptTokens: result.prompt_eval_count ?? 0,
    readSpeed: (result.prompt_eval_count ?? 0) / seconds(result.prompt_eval_duration),
    outputTokens: result.eval_count,
    writeSpeed: result.eval_count / seconds(result.eval_duration),
    text: result.message.content,
  }
  console.log(
    `${name.padEnd(9)} ticket ${i + 1}: ${run.total.toFixed(1)}s total, ${run.load.toFixed(1)}s loading, ` +
      `${run.promptTokens} tokens read at ${run.readSpeed.toFixed(0)}/s, ` +
      `${run.outputTokens} written at ${run.writeSpeed.toFixed(1)}/s`,
  )
  return run
}

const classify = async (i) => {
  const run = await chat(
    'classify',
    i,
    'Classify the helpdesk ticket. Priority: LOW = no deadline, MEDIUM = one person slowed down, HIGH = one person blocked or a team slowed down, URGENT = many people blocked or a security risk.',
    { format: SCHEMA },
  )
  const { category, priority } = JSON.parse(run.text)
  console.log(`          -> ${category}, ${priority}`)
  return run
}

const draft = (i) =>
  chat(
    'draft',
    i,
    'Write a short, friendly reply to the helpdesk ticket, at most 120 words. Use only the reference material.',
    { options: { num_predict: 250 } },
  )

async function embed() {
  const started = performance.now()
  const result = await post('/api/embed', { model: EMBED_MODEL, input: `search_query: ${TICKETS[0]}` })
  const total = (performance.now() - started) / 1000
  console.log(`embedding: ${total.toFixed(1)}s, ${result.embeddings[0].length} dimensions`)
  return total
}

const windows = process.platform === 'win32'
const powershell = (script) => Number(execFileSync('powershell', ['-NoProfile', '-Command', script]).toString())

const ollamaMemory = () =>
  powershell("(Get-Process | Where-Object { $_.ProcessName -match 'ollama|llama' } | Measure-Object WorkingSet64 -Sum).Sum")

// Total 4 KB pages read back from disk since Windows started. If it climbs quickly while the
// model is running, memory is too short.
const pagesRead = () => powershell('(Get-CimInstance Win32_PerfRawData_PerfOS_Memory).PagesInputPersec')

// Start with nothing loaded, so that the first call shows the real loading time.
for (const model of [CHAT_MODEL, EMBED_MODEL]) await post('/api/generate', { model, keep_alive: 0 }).catch(() => {})
await new Promise((resolve) => setTimeout(resolve, 2000))

const freeBefore = os.freemem()
let lowestFree = freeBefore
const sampler = setInterval(() => (lowestFree = Math.min(lowestFree, os.freemem())), 250)

console.log(`${CHAT_MODEL} on ${os.cpus()[0].model.trim()}, ${gb(os.totalmem())} GB RAM, ${gb(freeBefore)} GB free\n`)

const cold = await classify(0)
// Loading reads the whole model from disk, so memory and paging are measured afresh from here.
const lowestWhileLoading = lowestFree
lowestFree = os.freemem()
const pagesBefore = windows ? pagesRead() : 0
const loadedAt = performance.now()

const firstEmbed = await embed()
const afterSwitch = await classify(1)
const warmEmbed = await embed()
const classifications = [afterSwitch, await classify(2), await classify(3)]
const drafts = [await draft(0), await draft(1)]
const loaded = (await (await fetch(`${OLLAMA}/api/ps`)).json()).models
clearInterval(sampler)
const pagingRate = windows
  ? `${(((pagesRead() - pagesBefore) * 4) / 1024 / ((performance.now() - loadedAt) / 1000)).toFixed(1)} MB/s on average`
  : 'only measured on Windows'
const memory = windows ? `${gb(ollamaMemory())} GB` : 'only measured on Windows'

const classifyTime = median(classifications.map((run) => run.total))
const draftTime = median(drafts.map((run) => run.total))
const verdict = (value, limit) => `${value.toFixed(1)}s (limit ${limit}s) ${value <= limit ? 'PASS' : 'FAIL'}`

console.log(`
First call, including loading: ${cold.total.toFixed(1)}s
Classify, median of ${classifications.length}: ${verdict(classifyTime, LIMITS.classify)}
Draft, median of ${drafts.length}:    ${verdict(draftTime, LIMITS.draft)}
Embedding: ${firstEmbed.toFixed(1)}s first, ${warmEmbed.toFixed(1)}s after
Chat model reload after embedding: ${afterSwitch.load.toFixed(1)}s
Models in memory at the end: ${loaded.map((m) => `${m.name} ${gb(m.size)} GB`).join(', ')}
Ollama working set: ${memory}
Free RAM: ${mb(freeBefore)} MB before, lowest ${mb(lowestWhileLoading)} MB while loading and ${mb(lowestFree)} MB after
Paging after loading: ${pagingRate}

Sample draft:
${drafts[0].text}`)
