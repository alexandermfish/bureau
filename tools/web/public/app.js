const get = id => document.getElementById(id)
const line = get('line')
const form = document.querySelector('form')
get('logout').onclick = async () => {
  try {
    const response = await fetch('/cli/logout', {method:'POST', redirect:'error'})
    if (response.status === 204) return location.replace('/cli/login')
  } catch {}
  print('Could not sign out. Try again.', 'error')
}
window.onpageshow = event => { if (event.persisted) location.reload() }
const help = [
  'r           Refresh activity',
  'c message   Chat (requires provider)',
  'n           Start a fresh chat',
  'i / p       Inspect last action / poll',
  'clear       Clear this display'
].join('\n')
let chat, last, poll, timer, pending
function print(text, kind = '') {
  const row = document.createElement('pre')
  row.className = kind
  row.textContent = text
  const log = get('log')
  log.append(row)
  if (log.children.length > 80) log.firstChild.remove()
  log.scrollTop = log.scrollHeight
}
async function request(path, body) {
  const method = body ? 'POST' : 'GET'
  const response = await fetch('/cli/api/' + path, {
    method, redirect: 'error', signal: AbortSignal.timeout(body ? 135000 : 10000),
    headers: body ? {'Content-Type':'application/json'} : {},
    body: body && JSON.stringify(body)
  })
  if (response.status === 401) location.replace('/cli/login')
  const text = await response.text()
  const summary = method + ' /cli/api/' + path + ' · HTTP ' + response.status + '\n' + text
  if (body) last = summary
  else poll = summary
  if (!response.ok) throw Error('HTTP ' + response.status + ' · use ' + (body ? 'i' : 'p') + ' to inspect')
  return text
}
function refresh() {
  if (pending) return pending
  clearTimeout(timer)
  let delay = 5000
  pending = request('activity').then(text => {
    const rows = JSON.parse(text)
    const running = rows.filter(row => row.state === 'running').length
    get('status').textContent = running ? running + ' running' : 'Connected'
    if (running) delay = 500
    get('activity').textContent = rows.map(row =>
      row.action.padEnd(14) + row.state.padEnd(11) + (row.elapsedMs + 'ms').padEnd(10) +
      row.startedAt.slice(11,19) + '  ' + row.requestId.slice(0,8)
    ).join('\n') || 'No requests yet'
  }).catch(error => {
    get('status').textContent = 'Offline'
    get('activity').textContent = error.message
  }).finally(() => {
    pending = null
    if (!document.hidden) timer = setTimeout(refresh, delay)
  })
  return pending
}
async function run(command) {
  const key = command.split(/\s/)[0]
  const arg = command.slice(key.length).trim()
  if (key === 'clear') { get('log').replaceChildren(); last = poll = undefined; return }
  print('› ' + command, 'prompt')
  if (key === 'r') return refresh()
  if (key === 'i' || key === 'p') return print((key === 'i' ? last : poll) || 'No request yet')
  if (key === 'n') { chat = undefined; return print('Next message starts a new conversation.') }
  if (key === 'c' && arg) {
    chat ||= await request('chats', {})
    return print(await request('chats/' + encodeURIComponent(chat), {content:arg}))
  }
  print(help)
}
line.onkeydown = event => {
  if (event.key === 'Enter' && !event.shiftKey && !event.isComposing) {
    event.preventDefault()
    form.requestSubmit()
  }
}
form.onsubmit = async event => {
  event.preventDefault()
  if (line.disabled || !line.value.trim()) return
  const command = line.value.trim()
  line.value = ''
  line.disabled = form.querySelector('button').disabled = true
  const check = setTimeout(refresh, 500)
  try { await run(command) }
  catch (error) { print(error.message, 'error') }
  finally {
    clearTimeout(check)
    line.disabled = form.querySelector('button').disabled = false
    line.focus()
    await pending
    refresh()
  }
}
document.onvisibilitychange = () => document.hidden ? clearTimeout(timer) : refresh()
print(help)
line.focus()
refresh()
