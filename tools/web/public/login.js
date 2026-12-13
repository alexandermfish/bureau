const form = document.querySelector('form')
const button = form.querySelector('button')
const error = form.querySelector('p')
form.onsubmit = async event => {
  event.preventDefault()
  button.disabled = true
  error.textContent = ''
  try {
    const response = await fetch('/cli/session', {
      method: 'POST', body: new URLSearchParams(new FormData(form)), redirect: 'error'
    })
    if (response.status === 204) return location.replace('/cli')
    if (response.status === 403) {
      const command = document.createElement('pre')
      command.style.overflowWrap = 'anywhere'
      command.textContent = "ssh -t ovh 'bash \"$HOME/infrastructure/bureau/tools/web/set-password\"'"
      error.replaceChildren('First sign-in? Set your passphrase in your laptop terminal first.', command,
        'Wait for “Passphrase saved” and try again.')
      return
    }
    error.textContent = response.status === 429 ? 'Three failed attempts. Try again in ' + (response.headers.get('Retry-After') || 60) + ' seconds.'
      : response.status === 401 ? 'Incorrect passphrase.' : 'Sign-in unavailable. Check the server configuration.'
  } catch {
    error.textContent = 'Could not reach Bureau. Try again.'
  } finally {
    form.reset()
    button.disabled = false
    form.elements.password.focus()
  }
}
