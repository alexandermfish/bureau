const get = id => document.getElementById(id)
const line = get('line')
const form = document.querySelector('form')
const toggle = get('guide-toggle')
if (toggle) {
  toggle.onclick = () => {
    const guide = get('guide')
    guide.hidden = !guide.hidden
    toggle.setAttribute('aria-expanded', String(!guide.hidden))
    toggle.textContent = guide.hidden ? 'Show guide' : 'Hide guide'
  }
  if (matchMedia('(max-width: 940px)').matches) toggle.click()
}
get('logout').onclick = async () => {
  try {
    const response = await fetch('/cli/logout', {method:'POST', redirect:'error'})
    if (response.status === 204) return location.replace('/cli/login')
  } catch {}
  print('Could not sign out. Try again.', 'error')
}
window.onpageshow = event => { if (event.persisted) location.reload() }
const help = [
  'c message   Chat (requires provider)',
  'n           Start a fresh chat',
  'i           Inspect last request',
  'clear       Clear this display'
].join('\n')
let chat, last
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
  last = summary
  if (!response.ok) throw Error('HTTP ' + response.status + ' · use i to inspect')
  return text
}
async function run(command) {
  const key = command.split(/\s/)[0]
  const arg = command.slice(key.length).trim()
  if (key === 'clear') { get('log').replaceChildren(); last = undefined; return }
  print('› ' + command, 'prompt')
  if (key === 'i') return print(last || 'No request yet')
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
  try { await run(command) }
  catch (error) { print(error.message, 'error') }
  finally {
    line.disabled = form.querySelector('button').disabled = false
    line.focus()
  }
}
print(help)
line.focus()
