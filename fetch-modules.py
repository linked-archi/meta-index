"""Fetch the module commits selected for a GitHub Actions site build."""

import argparse
import base64
import json
import os
from pathlib import Path
import re
import subprocess
from urllib.request import Request, urlopen


LAYOUT = Path(__file__).with_name("module-layout.json")
GITHUB_OWNER = re.compile(r"[A-Za-z0-9]+(?:-[A-Za-z0-9]+)*")
MODULE_ID = re.compile(r"meta-[a-z0-9]+(?:-[a-z0-9]+)*")
FULL_SHA = re.compile(r"[0-9a-fA-F]{40}")


def unique_keys(pairs):
    result = {}
    for key, value in pairs:
        if key in result:
            raise ValueError("The module revisions contain a duplicate key")
        result[key] = value
    return result


def selected_revisions(layout, revisions_json):
    if not isinstance(layout, dict) or not layout or any(not MODULE_ID.fullmatch(module) for module in layout):
        raise ValueError("The module layout contains invalid repository names")
    revisions = json.loads(revisions_json, object_pairs_hook=unique_keys)
    if not isinstance(revisions, dict) or set(revisions) != set(layout):
        raise ValueError("Supply exactly the module IDs listed in module-layout.json")
    for module, revision in revisions.items():
        if not isinstance(revision, str) or not FULL_SHA.fullmatch(revision):
            raise ValueError(f"{module} needs a full 40-character commit SHA")
    return {module: revisions[module].lower() for module in sorted(layout)}


def verify_public_modules(owner, modules, token):
    for module in modules:
        repository = f"{owner}/{module}"
        request = Request(f"https://api.github.com/repos/{repository}")
        request.add_header("Accept", "application/vnd.github+json")
        if token:
            request.add_unredirected_header("Authorization", f"Bearer {token}")
        with urlopen(request, timeout=15) as response:
            metadata = json.load(response)
        if metadata.get("full_name", "").casefold() != repository.casefold():
            raise ValueError(f"GitHub reported a different repository for {repository}")
        if metadata.get("private") is not False or metadata.get("visibility") != "public":
            raise ValueError(f"{repository} must be public for this workflow run")


def fetch_environment(allow_private):
    environment = os.environ.copy()
    token = environment.pop("MODULE_READ_TOKEN", "")
    environment.pop("MODULE_METADATA_TOKEN", None)
    environment.pop("GIT_CONFIG_PARAMETERS", None)
    environment.update(
        GIT_TERMINAL_PROMPT="0", GIT_ASKPASS="/usr/bin/false",
        GIT_CONFIG_NOSYSTEM="1", GIT_CONFIG_GLOBAL=os.devnull,
        GIT_TRACE="0", GIT_TRACE_CURL="0", GIT_CURL_VERBOSE="0",
    )
    settings = [("http.followRedirects", "false"), ("credential.helper", "")]
    if allow_private and token:
        credentials = base64.b64encode(f"x-access-token:{token}".encode()).decode("ascii")
        settings.append(("http.https://github.com/.extraHeader", f"Authorization: Basic {credentials}"))
    environment["GIT_CONFIG_COUNT"] = str(len(settings))
    for index, (key, value) in enumerate(settings):
        environment[f"GIT_CONFIG_KEY_{index}"] = key
        environment[f"GIT_CONFIG_VALUE_{index}"] = value
    return environment


def fetch_modules(owner, revisions, directory, *, allow_private):
    directory.mkdir()
    environment = fetch_environment(allow_private)
    for module, revision in revisions.items():
        print(f"Fetching {module} at {revision}", flush=True)
        checkout = directory / module
        address = f"https://github.com/{owner}/{module}.git"
        subprocess.run(["git", "init", "--quiet", "--template=", str(checkout)], check=True, env=environment)
        subprocess.run([
            "git", "fetch", "--quiet", "--depth", "1", "--no-tags", "--no-recurse-submodules", address, revision,
        ], check=True, cwd=checkout, env=environment)
        subprocess.run([
            "git", "checkout", "--quiet", "--detach", "FETCH_HEAD",
        ], check=True, cwd=checkout, env=environment)
        resolved = subprocess.check_output([
            "git", "rev-parse", "HEAD",
        ], cwd=checkout, env=environment, text=True).strip()
        if resolved != revision:
            raise ValueError(f"{module} resolved to a different commit")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("directory", type=Path, help="new directory for the module checkouts")
    parser.add_argument("commit_list", type=Path, help="new JSON file recording the selected commits")
    args = parser.parse_args()
    try:
        owner = os.environ["MODULE_OWNER"]
        if not GITHUB_OWNER.fullmatch(owner):
            raise ValueError("Invalid GitHub owner")
        layout = json.loads(LAYOUT.read_text(encoding="utf-8"))
        revisions = selected_revisions(layout, os.environ["MODULE_REVISIONS"])
        if args.commit_list.exists():
            raise ValueError("The commit list file already exists")
        allow_private = os.environ.get("MODULE_ALLOW_PRIVATE") == "true"
        if not allow_private:
            verify_public_modules(owner, revisions, os.environ.get("MODULE_METADATA_TOKEN"))
        fetch_modules(owner, revisions, args.directory, allow_private=allow_private)
        with args.commit_list.open("x", encoding="utf-8") as stream:
            json.dump({"owner": owner, "modules": revisions}, stream, indent=2)
            stream.write("\n")
    except (OSError, ValueError, KeyError, subprocess.CalledProcessError) as error:
        parser.exit(1, f"error: {error}\n")


if __name__ == "__main__":
    main()
