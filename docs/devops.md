# Bureau DevOps ledger

Use this when you want to understand an operation before running it. [Status](../STATUS.md) records the last known state. The [changelog](../CHANGELOG.md) records individual changes, checks and rollback details. This ledger explains how those operations work and why we chose them.

Start with [one request](#follow-one-request), [why Docker](#why-we-use-docker), [read-only checks](#read-only-checks), [changes and rollback](#changes-and-rollback) or the [decision history](#decision-history).

## Follow one request

The map reflects the deployment recorded on 13 December 2026. Check it again before changing anything.

```text
Laptop browser
  └─ DNS resolves bureau.alexander.fish to the VPS
     └─ HTTPS 443 → Caddy on Ubuntu
        ├─ /cli/login → sign-in files in /srv/bureau
        ├─ /cli/session and /cli/logout → Java on 127.0.0.1:8765
        └─ /cli and /cli/api/* → Java checks the session via /cli/verify
           ├─ terminal files → /srv/bureau
           └─ permitted requests → Caddy adds the API token → /api/v1/*
              └─ Java in Docker → SQLite /data/bureau.db
                                   ↳ ~/infrastructure/bureau/data/bureau.db on the VPS
```

**Recorded deployment.** The deployed terminal used a synthetic allocation to check the authenticated request path without a provider. The local CLI cleanup retired that demo. For the current checkout, use `r` then `p` to verify the activity poll through Caddy. A successful poll verifies read access only. The local change has not been deployed.

**Two credentials have different jobs.** The SSH [password helper](../tools/web/set-password) writes a bcrypt hash to `data/login.conf`. [Java](../src/bureau/BrowserSession.java) verifies it and gives the browser a session cookie. The API token lives in `~/.config/bureau/bureau.token` and a protected Caddy include at `/etc/caddy/bureau/api.conf`. Rotating the passphrase leaves the API token alone. Keep both credentials, cookies, hashes, full config dumps and private request bodies out of this ledger.

## Why we use Docker

The VPS already ran Docker for Ollama and Open WebUI. Bureau needed Java 25, which was absent from the host PATH. Reusing Docker let us bring in a specific Java runtime without changing Ubuntu's Java installation. Compose records how to run it. Caddy already ran successfully as a host service, so we kept it there.

| Decision | What we gain | What we still own |
|---|---|---|
| Pin the Temurin runtime by digest | The same Java image can be selected again even when a tag moves. | Review and test security updates, then change the digest deliberately. |
| Mount `runtime/` read-only at `/app` | We can replace compiled classes and libraries separately from Java. | The digest identifies Java only. Record the application revision or artifact checksums too. A partial upload can mix versions. |
| Mount host `data/` at `/data` | Recreating the container retains SQLite and the login hash. | Host deletion or disk loss can still destroy them. A [bind mount](https://docs.docker.com/engine/storage/bind-mounts/) provides persistence. Backups and restore tests are separate work. |
| Run as the deployment user's UID and GID, drop capabilities, use a read-only root | Limits what the process can change. A temporary filesystem provides scratch space. | The process can still write the database directory. The Docker daemon is highly privileged. Keep its socket out of the application. |
| Limit memory to 768 MiB and restart unless stopped | Bounds memory on a shared VPS and recovers from process exits. | A bad release can restart repeatedly. Check request results as well as process state. The last recorded sample was about 160 MiB, not a capacity test. |
| Use host networking for the web deployment | Host Caddy can reach Java directly on loopback. | The container shares the host network. Check the listening address after each change. A wildcard bind could expose the API. |

The [base Compose file](../tools/compose.yaml) says `network_mode: none`. The deployed [override](../tools/web/compose.override.yaml) changes it to `host`. Both files sit together in the VPS project directory. With [host networking](https://docs.docker.com/engine/network/drivers/host/), the [Spring loopback setting](../db/application.properties) matters even when Docker lists no published ports.

**When to reconsider.** A single Java service can run under systemd with a managed JRE, a dedicated account, resource limits and a restart policy. If maintaining the image, mounts and host networking costs more than managing Java directly, compare the two on upgrade effort, recovery time and isolation. For frequent releases, first consider packaging the application and runtime together so one digest identifies the complete release. Neither option requires moving Caddy.

## Read-only checks

### Laptop

```sh
ssh -o BatchMode=yes -o ConnectTimeout=10 ovh 'hostname; whoami; uptime; free -h; df -h /'
ssh -o BatchMode=yes -o ConnectTimeout=10 ovh 'sudo -n true'
dig +short bureau.alexander.fish
dig +short @dns1.registrar-servers.com bureau.alexander.fish
curl -sS -o /dev/null -w '%{http_code} %{redirect_url}\n' https://bureau.alexander.fish/cli
curl -sS -o /dev/null -w '%{http_code}\n' https://bureau.alexander.fish/cli/api/activity
```

- Confirm the recorded target `ubuntu@vps-153f5185`, uptime, available RAM and free disk. Batch mode prevents an unexpected interactive SSH prompt. The separate sudo check tests noninteractive elevation. Stop if identity or privileges differ.
- Compare your resolver with the authoritative server. If only your resolver fails, test the last verified IP with `curl --resolve bureau.alexander.fish:443:51.161.179.46 -sS -o /dev/null -w '%{http_code}\n' https://bureau.alexander.fish/cli`. This bypasses DNS for one request while preserving the hostname and certificate check.
- Expect **303** to the login page and **401** for anonymous activity. A direct public request to `/api/v1/activity` should return **404**. These are three different checks. A public **200** on anonymous activity warrants immediate investigation.

### VPS after connecting with `ssh ovh`

```sh
cd ~/infrastructure/bureau
sudo -n docker compose config --quiet
sudo -n docker compose ps
sudo -n docker stats --no-stream bureau-api-1
ss -ltn | grep 8765
curl -sS -o /dev/null -w '%{http_code}\n' http://127.0.0.1:8765/api/v1/activity
systemctl is-active caddy
sudo -n -u caddy caddy validate --config /etc/caddy/Caddyfile
stat -c '%a %U %G %n' data/login.conf
```

| Observation | Interpretation and next check |
|---|---|
| Compose validates but the API is down | Validation checks configuration. Inspect container state and a small, privately reviewed log sample for startup errors. |
| Container is up but Caddy returns 502 | Check the Java listener and loopback curl. Expect `127.0.0.1` or its IPv4-mapped equivalent, and HTTP 401 without the token. Check the Caddy upstream if Java responds. |
| Memory is rising | Compare several samples with `free -h` on the host. Check what else is loaded before raising limits. |
| Sign-in fails | Check file existence and mode 600. A missing hash requires [private setup](../tools/README.md#web-terminal-on-the-vps). For sign-in POSTs, 403 can also indicate an origin problem, 401 a mismatch, and 429 a temporary lockout. |
| Browser shows old code | Compare `sha256sum` on the local asset and its installed copy under `/srv/bureau`. Updating a staged file alone leaves the served copy unchanged. |

## Changes and rollback

These are choices for an approved operation. Identify the affected service, record the baseline, back up the affected files privately and check the restore path first. Keep an independent SSH session for access changes.

| Change | Operation and reason | Verification and undo |
|---|---|---|
| Java classes or application properties | Build and test locally on Java 25. Transfer only reviewed artifacts over SSH. Compare checksums. On the VPS use `sudo -n docker compose restart api` to make the JVM reread the mounted files. | Check the listener, anonymous denial and a signed-in action. Restore the previous compatible classes and properties together and restart. Restart clears sessions and in-memory activity. |
| Image, mounts, environment, limits or networking | Validate Compose quietly, then `sudo -n docker compose up -d --no-deps api` in the VPS project directory. Compose can recreate the service when its definition changes. | Verify the effective bind, limits and API. Restore the previous Compose files and image digest, then run the same operation. See Docker's [restart](https://docs.docker.com/reference/cli/docker/compose/restart/) and [up](https://docs.docker.com/reference/cli/docker/compose/up/) references. |
| Static HTML, JS or CSS | Back up the served files, then use `install` with the existing owner, group and mode in `/srv/bureau`. Caddy reads files directly. | Fetch the public asset and compare it to the release. Restore its previous copy if needed. No Java restart required. |
| HTTPS routing | Back up `/etc/caddy/bureau/site.conf` and any changed imports. Validate the main file as the Caddy user, then `sudo -n systemctl reload caddy`. | Check login, denied requests, a permitted operation, portfolio and redirect. Restore only affected files, validate and reload again. |
| Personal passphrase | From the laptop run `ssh -t ovh '~/infrastructure/bureau/tools/web/set-password'`. The helper prompts privately and atomically replaces the hash. | Check the success message, sign in and sign out. Set a fresh passphrase if recovery is needed. No service restart required. |
| Stop Bureau temporarily | `sudo -n docker compose stop api` stops the process and leaves its container in place. Expect interrupted service. | `sudo -n docker compose start api` resumes the existing container. Recheck the request path. Avoid volume removal and broad cleanup commands. |

For database changes, plan a consistent SQLite backup and test restoration separately. A live database can have pending writes in companion files. Restoring yesterday's code against today's schema may break startup. Record schema compatibility and acceptable data loss before proceeding. An independent, tested application backup remains unverified.

## Decision history

These entries summarize prior work from the [change record](../CHANGELOG.md). They are dated evidence, not a fresh inventory.

| Date | Operation and lesson | Evidence or remaining gap |
|---|---|---|
| 11 Dec 2026 | Audited SSH, firewall, listeners and container exposure before making changes. | Docker publishing and host firewall rules both needed checking. Application recovery remained unverified. |
| 11 Dec 2026 | Recreated Ollama with a 4096-token context to reduce memory pressure. Kept its model volume. | The 2B test used about 3.23 GiB loaded. The larger Hermes prompt remained unresolved. |
| 11 Dec 2026 | Put Open WebUI behind host Caddy and retained data in a named volume. | Health and anonymous denial passed. Later DNS observations differ. See [historical VPS work](../STATUS.md#historical-vps-work). |
| 13 Dec 2026 | Added Bureau on a separate hostname and isolated browser origin. Used Docker for Java and reused host Caddy for HTTPS. | Authoritative DNS changed before a local resolver's negative cache expired. A direct HTTPS check separated DNS trouble from service failure. |
| 13 Dec 2026 | Replaced Caddy Basic Auth with a Bureau form and server-side sessions to remove the browser password dialog. | A temporary login verified the path. Removing it left first-time setup outstanding. A working form alone could not prove personal access. |
| 13 Dec 2026 | Removed the 16-character minimum and added a one-minute lockout after three failed attempts. | 27 local tests passed. Verified a short disposable input on the VPS. No personal credential was set by the deployment. |

## Keeping the ledger current

At handoff, add a dated row for each new operational decision or incident and update the relevant procedure above. Repeated routine checks can share one entry in the changelog. Preserve earlier decisions and identify what superseded them.

Record the following in the [changelog](../CHANGELOG.md) and link to that entry from the ledger.

- **Date, objective and scope** — machine, service, files, approval and reason for the choice.
- **Before and after** — observed baseline, redacted commands, artifact identifiers, downtime and resource impact.
- **Proof** — expected and actual checks, including a denied request where relevant.
- **Recovery** — backup location, rollback steps, whether restoration was tested, remaining uncertainty and next decision.
