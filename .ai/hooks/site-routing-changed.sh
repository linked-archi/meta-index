#!/usr/bin/env bash
# ─────────────────────────────────────────────────────────────────
# AI hook: an edit to a file that decides what meta.linked.archi serves.
#
# Those files are the nginx server block (site/.scripts/nginx-meta.conf), the
# redirect rules the site check holds it to (site/.site-root/_redirects), the
# script that publishes each namespace's Turtle (site/.scripts/copy-ttl-sources.sh),
# the documentation generator (site/.scripts/docgen/), which writes the pages
# and the catalogue, and the site check itself. After an edit to one of them
# the agent is told how to check the site before it calls the work done; any
# other edit, nothing.
#
# Claude Code runs it after Edit, MultiEdit and Write (.claude/settings.json),
# with the tool call as JSON on stdin; the answer is JSON that adds context for
# the agent. With a file path as its argument instead, it prints the same
# guidance as text.
# ─────────────────────────────────────────────────────────────────
set -euo pipefail

root="$(cd "$(dirname "$0")/../.." && pwd)"
if [ $# -gt 0 ]; then
    file="$1"
else
    file="$(python3 -c 'import json, sys; print((json.load(sys.stdin).get("tool_input") or {}).get("file_path", ""))' 2>/dev/null || true)"
fi
rel="${file#"$root"/}"

case "$rel" in
    site/.scripts/nginx-meta.conf)
        what="the nginx server block of meta.linked.archi"
        extra="The host serves it from its own site file (/etc/nginx/sites-available/linked-archi, which holds the other linked.archi sites too): the same server block and map must go there, so tell the user, and on the host run nginx -t before reloading."
        ;;
    site/.site-root/_redirects)
        what="the redirect rules the site check holds nginx to"
        extra="nginx answers the same paths without per-path rules; the check holds it to each rule's target, and a rule whose target does not exist fails it."
        ;;
    site/.scripts/copy-ttl-sources.sh)
        what="where each namespace's Turtle is published"
        extra=""
        ;;
    site/.scripts/docgen/*)
        what="the documentation generator, which writes the pages, their paths and the catalogue"
        extra=""
        ;;
    site/.scripts/check-site.py)
        what="the site check"
        extra=""
        ;;
    *)
        exit 0
        ;;
esac

guidance="You changed $rel — $what. Before you call this done, check what the site serves: build the site into a new output directory (python3 build.py build, see README.md), then in that output's tree run python3 .scripts/check-site.py --local (nginx-meta.conf over the generated site, in Docker, as the host's nginx 1.24 runs it). After a release, python3 .scripts/check-site.py checks the live site. ${extra:+$extra }See site/.scripts/README.md, \"Checking the site\"."

if [ $# -gt 0 ]; then
    echo "$guidance"
else
    GUIDANCE="$guidance" python3 -c 'import json, os; print(json.dumps({"hookSpecificOutput": {"hookEventName": "PostToolUse", "additionalContext": os.environ["GUIDANCE"]}}))'
fi
