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
const log = get('log')
get('example').onclick = () => {
  if (!line.value.trim()) line.value = 'whoami'
  if (!line.disabled) line.focus({preventScroll: true})
}
function print(text, kind = '') {
  const row = document.createElement('pre')
  row.className = kind
  row.textContent = text
  log.append(row)
  if (log.children.length > 80) log.firstChild.remove()
  log.scrollTop = log.scrollHeight
}
const help = 'whoami   Show my signed-in name\nclear    Clear this display'
async function run(command) {
  if (command === 'clear') return log.replaceChildren()
  print('› ' + command, 'prompt')
  if (command !== 'whoami') return print(help)
  const response = await fetch('/cli/api/me', {redirect:'error', signal:AbortSignal.timeout(5000)})
  if (response.status === 401) return location.replace('/cli/login')
  if (!response.ok) throw Error('HTTP ' + response.status)
  print(await response.text())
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
