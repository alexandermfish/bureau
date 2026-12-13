import { readFileSync, statSync } from 'node:fs'
import { homedir } from 'node:os'
import { createInterface } from 'node:readline'

type Activity = {
  requestId: string, action: string, state: string, elapsedMs: number, startedAt: string
}
type Exchange = { summary: string, status: number, body: string }

const file = homedir() + '/.config/bureau/bureau.token'
const port = Number(process.env.BUREAU_PORT ?? 8765)
if (!Number.isInteger(port) || port < 1 || port > 65535) throw Error('Invalid BUREAU_PORT')
const base = 'http://127.0.0.1:' + port + '/api/v1'
if (!statSync(file, { throwIfNoEntry: false })?.isFile()) throw Error('Missing ' + file)
if (statSync(file).mode & 0o077) throw Error('Run chmod 600 ' + file)
const token = readFileSync(file, 'utf8').trim()
if (!/^[\w.~+/-]+=*$/.test(token)) throw Error('Invalid Bureau token file')

async function request(path: string, data?: string): Promise<Exchange> {
  const method = data === undefined ? 'GET' : 'POST'
  const headers = new Headers({ Authorization: 'Bearer ' + token, Accept: 'application/json' })
  if (data !== undefined) headers.set('Content-Type', 'application/json')
  const response = await fetch(base + path, {
    method, headers, body: data, redirect: 'error',
    signal: AbortSignal.timeout(method === 'GET' ? 5000 : 135000)
  })
  return {
    summary: method + ' /api/v1' + path,
    status: response.status,
    body: await response.text()
  }
}

let chat = ''
let last: Exchange | undefined
let poll: Exchange | undefined
let message = ''
let table = ''
let busy = false
let closed = false
let timer: NodeJS.Timeout | undefined
let polling: Promise<void> | undefined
const terminal = !!process.stdin.isTTY && !!process.stdout.isTTY
const lines = createInterface({input: process.stdin, output: process.stdout, terminal, prompt: '> '})

function draw() {
  if (closed) return
  if (terminal) process.stdout.write('\x1b[2J\x1b[H')
  const screen = ['BUREAU   ' + base, table, message,
    'c TEXT  chat | n  new chat',
    'r  refresh | i  inspect last action | p  inspect poll | q  quit'].join('\n')
  console.log(screen.replaceAll(token, '[redacted]').replace(/[\x00-\x09\x0b-\x1f\x7f-\x9f]/g, ''))
  if (terminal && !busy) lines.prompt(true)
}

function refresh(): Promise<void> {
  if (polling) return polling
  clearTimeout(timer)
  polling = (async () => {
    let delay = 5000
    try {
      poll = await request('/activity')
      if (poll.status !== 200) throw Error('Activity HTTP ' + poll.status)
      const rows: Activity[] = JSON.parse(poll.body)
      if (rows.some(row => row.state === 'running')) delay = 500
      table = ['ACTION         STATE          ELAPSED    START UTC  REQUEST',
        ...rows.map(row => row.action.padEnd(15) + row.state.padEnd(15) +
          (row.elapsedMs + 'ms').padEnd(11) + row.startedAt.slice(11,19) + '   ' + row.requestId.slice(0,8))
      ].join('\n')
    } catch (error) { table = String(error) }
    finally {
      polling = undefined
      draw()
      if (!closed && (terminal || busy)) timer = setTimeout(refresh, busy ? 500 : delay)
    }
  })()
  return polling
}

async function post(path: string, body: string) {
  last = await request(path, body)
  if (last.status < 200 || last.status >= 300) throw Error('HTTP ' + last.status + ' (i to inspect)')
  return last.body
}

async function run(line: string) {
  const [key] = line.split(/\s+/)
  const arg = line.slice(key.length).trim()
  if (key === 'r') return refresh()
  if (key === 'i' || key === 'p') {
    const item = key === 'i' ? last : poll
    message = item ? item.summary + '\nHTTP ' + item.status + '\n' + item.body : 'No request yet'
    return draw()
  }
  if (key === 'n') { chat = ''; message = 'Next message starts a new conversation'; return draw() }
  if (key !== 'c' || !arg) { message = 'Enter a command and its argument'; return draw() }
  busy = true
  message = 'Waiting for response…'
  void refresh()
  try {
    if (!chat) chat = await post('/chats', '{}')
    message = await post('/chats/' + encodeURIComponent(chat), JSON.stringify({content: arg}))
  } catch (error) { message = String(error) }
  finally {
    busy = false
    await polling
    await refresh()
  }
}

async function main() {
  const input = lines[Symbol.asyncIterator]()
  try {
    await refresh()
    for (;;) {
      const {value, done} = await input.next()
      if (done || value.trim() === 'q') break
      await run(value.trim())
    }
  } finally {
    closed = true
    clearTimeout(timer)
    lines.close()
  }
}
main().catch(error => { console.error(String(error)); process.exitCode = 1 })
