# Bureau terminal

## Web terminal on the VPS

Open https://bureau.alexander.fish/cli and enter only your passphrase. Set or rotate it from a trusted local terminal. Use a unique, nonempty passphrase of at most 72 bytes.

```sh
ssh -t ovh 'cd ~/infrastructure/bureau && ./tools/web/set-password'
```

The two prompts hide input. The helper atomically writes a bcrypt hash to `~/infrastructure/bureau/data/login.conf` with mode 600. Bureau checks the file on each session verification. Changing it ends previous sessions without a restart. Use Sign out when finished. The secure HttpOnly session cookie expires after 30 minutes without requests. Activity polling keeps a visible tab signed in. Three consecutive failed sign-ins block new sign-ins across the instance for one minute. Retries do not extend the timeout. A successful login resets the count. The command `clear` clears the visible transcript only.

In the current checkout, use `r` to refresh activity and `p` to inspect the poll. `c hello` requires a provider on the server and `i` inspects the response. The previously deployed version also had a planning demo. Its VPS installation had no chat provider.

The web deployment uses tools/compose.yaml plus tools/web/compose.override.yaml in ~/infrastructure/bureau. The override uses host networking with Java bound to 127.0.0.1 only. Run `sudo docker compose ps` there to inspect the API. The web frontend uses static files in /srv/bureau. Caddy imports /etc/caddy/bureau/site.conf and injects the API credential from /etc/caddy/bureau/api.conf. Treat Caddy's running config and autosave as sensitive. If rotating the internal token, update both the owner-only token file and the root-managed proxy include, then recreate the API and validate and reload Caddy.

Run with Node 24. No npm install is needed. Each action and poll uses built-in `fetch` against 127.0.0.1. The port defaults to 8765 and can be set with BUREAU_PORT.

## Credentials

Use `~/.config/bureau/bureau.token` on the machine running Bureau. It contains just one random bearer token. Anyone with this token has access to Alex's Bureau data. Keep it out of Git, request files and terminal history. The client rejects group or world permissions. No model key is needed for activity.

For a new installation only, generate the token without displaying it. If the file already exists, leave it in place.

```sh
(
  set -euC
  umask 077
  mkdir -p "$HOME/.config/bureau"
  openssl rand -hex 32 | tr -d '\n' > "$HOME/.config/bureau/bureau.token"
  test -s "$HOME/.config/bureau/bureau.token"
)
```

## Local use

From the checkout, start the API in one shell and the terminal in a second.

```sh
export JAVA_HOME=/opt/rustrover/jbr
make build
java --enable-native-access=ALL-UNNAMED -cp "target/classes:$(cat target/classpath)" bureau.Server "--spring.config.import=configtree:$HOME/.config/bureau/"
```

```sh
node tools/cli.ts
```

Press Enter after each command. Use `r` to refresh, `p` to inspect the latest poll, `i` to inspect the last action and `q` to quit. The inspector shows the HTTP method, path, status and response. It omits request headers and bodies. Responses can contain private text. Interactive polling runs every five seconds when idle and every half second during work. Short requests may appear already complete.

- `c hello` sends a message to the current chat. Use `n` to start fresh on the next message. Chat needs a working signed-in Codex CLI on the API machine. It may send conversation history to a provider. The isolated VPS configuration has no provider access.


## Private VPS installation plan

For an approved initial deployment, stage only the runtime and CLI files locally after running make build. Never transfer a checkout, local database, token or provider credentials.

```sh
stage=$(mktemp -d)
mkdir -p "$stage/runtime/lib"
cp -r target/classes "$stage/runtime/"
tr ':' '\n' < target/classpath | xargs -d '\n' cp -t "$stage/runtime/lib"
cp tools/compose.yaml tools/cli.ts "$stage/"
ssh ovh 'umask 077; mkdir "$HOME/infrastructure/bureau"'
# Continue only if the directory was newly created.
scp -r "$stage"/{runtime,compose.yaml,cli.ts} ovh:infrastructure/bureau/
```

On the VPS as ubuntu, generate the token once as above, then run the following in the new directory. The Compose .env contains paths and numeric IDs only.

```sh
cd ~/infrastructure/bureau
umask 077
mkdir data
printf 'BUREAU_UID=%s\nBUREAU_GID=%s\nBUREAU_CONFIG=%s\n' "$(id -u)" "$(id -g)" "$HOME/.config/bureau" > .env
sudo docker compose --profile terminal config --quiet
sudo docker compose --profile terminal pull
sudo docker compose up -d api
sudo docker compose ps
sudo docker compose run --rm --no-deps cli
```

The API has no external network interface. The CLI shares its loopback interface. No host port, reverse proxy or DNS change is needed. Use `r` then `p` to check the activity response. To reopen from the laptop after installation, run

```sh
ssh -t ovh 'cd ~/infrastructure/bureau && sudo -n docker compose run --rm --no-deps cli'
```

To stop the installation, exit the CLI and run `sudo docker compose down` from the deployment directory. This preserves data and the token. Before upgrades, stop the API and back up data, compose.yaml, the runtime and CLI privately. For token rotation, stop the services, replace the token file with a fresh owner-only value, then recreate the API and reopen the CLI.

