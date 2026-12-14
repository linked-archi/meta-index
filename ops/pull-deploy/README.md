# Pull deployment for meta.linked.archi

GitHub publishes the approved site archive. A dedicated account on the nginx host fetches the release and verifies its checksum and GitHub build attestation. The installer checks the archive layout, extracts it into a versioned release directory, switches `current`, and compares the served Core and catalogue RDF with the release. A failed health check restores the previous link.

## Release a tested build

1. With both workflows on `main`, run **Build site artifact** from `main` with exact module commit IDs. Review the successful run and stage its `public/` artifact through preview nginx.
2. Create a protected `meta-vX.Y.Z` tag at the `meta-index` commit used by the build. Configure a `production` environment to admit release tags and require release approval before publishing.
3. Run **Publish Meta site release** from that tag with the successful `build_run_id` and `build_attempt`. The release includes the site's archive, its checksum and its signed provenance. The archive carries `public/`, `site.lock.json` and `module-commits.json`. The publish workflow adds `public/release.json`, which names the release, the `meta-index` commit, the build run and each module's commit.

## See which release is served

`https://meta.linked.archi/release.json` names the release the site serves; releases before `meta-v1.0.1` have none. On the host, `readlink /var/lib/meta-pull/current` gives the installed release, and `/var/lib/meta-pull/status.json` the release a rollback returns to (`previous`) and one a rollback left (`held`), which polling does not install again.

## Set up the host

An administrator installs Python 3.10 or later and a current GitHub CLI with `gh attestation verify`. Run these commands from `ops/pull-deploy/` on the host for the first setup:

```bash
sudo useradd --system --user-group --home-dir /var/lib/meta-pull --no-create-home \
  --shell /usr/sbin/nologin meta-pull
sudo install -d -o meta-pull -g meta-pull -m 755 /var/lib/meta-pull
sudo install -m 755 meta-pull /usr/local/bin/meta-pull
sudo install -m 644 meta-pull.service meta-pull.timer /etc/systemd/system/
sudo install -m 600 meta-pull.conf.example /etc/meta-pull.conf
sudo systemctl daemon-reload
```

Configuration in `/etc/meta-pull.conf` is read by systemd. The defaults above also apply to direct commands. For a rehearsal use `META_PULL_SITE_URL` for the preview nginx origin and `META_PULL_STATE_DIR` for its state directory. Public release downloads use HTTPS and an optional server-side `GH_TOKEN` can authenticate GitHub CLI verification if needed. Scope it to the repository and read permissions required for the release and attestation. The service account needs write access to its own state only.

## Rehearse the first cutover

Download and verify the explicitly chosen stable release before modifying the web root:

```bash
sudo -u meta-pull /usr/local/bin/meta-pull install meta-v1.0.0 --dry-run
```

Use the approved tag in place of `meta-v1.0.0`. In a cutover window, pause the legacy publishing job and copy the served site into `/var/lib/meta-pull/releases/bootstrap/public/`. Preserve the original directory as a separate fallback. Seed `/var/lib/meta-pull/current` with a link to `releases/bootstrap`. Set `/var/www/linked-archi-meta` to a root-owned link to `/var/lib/meta-pull/current/public`. nginx uses that same web-root path for the site and absolute aliases such as the favicon and robots rules. Check nginx serves the baseline through the new link, including the guide, catalogue and negotiated Turtle.

```bash
sudo -u meta-pull /usr/local/bin/meta-pull install meta-v1.0.0
sudo -u meta-pull /usr/local/bin/meta-pull rollback
```

Verify that rollback serves the earlier release before selecting the approved tag again. After installing a stable release and passing the rollback rehearsal, start periodic pulls with `sudo systemctl enable --now meta-pull.timer`. The timer checks for the newest eligible stable release. Review its output with `journalctl -u meta-pull.service`.
