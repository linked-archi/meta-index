"""Package the exact validated site from an approved GitHub Actions run."""

import argparse
import hashlib
import io
import json
import os
from pathlib import Path, PurePosixPath
import re
import shutil
import stat
import tarfile
import tempfile
from urllib.parse import urlencode
from urllib.request import Request, urlopen
import zipfile


REPO = "linked-archi/meta-index"
BUILD_WORKFLOW = ".github/workflows/build-site.yml"
STABLE_TAG = re.compile(r"meta-v(?:0|[1-9][0-9]*)\.(?:0|[1-9][0-9]*)\.(?:0|[1-9][0-9]*)")
COMMIT = re.compile(r"[0-9a-f]{40}")
RELEASE_METADATA = {"site.lock.json", "module-commits.json"}
# Written by this script, never by the build: the site serves it at /release.json.
RELEASE_RECORD = "public/release.json"
REQUIRED_SITE_FILES = {
    "public/index.html", "public/docs/index.html", "public/catalog.ttl",
    "public/catalog.jsonld", "public/core/ontology.ttl",
}


def request(path, token):
    headers = {"Accept": "application/vnd.github+json", "X-GitHub-Api-Version": "2022-11-28"}
    req = Request(f"https://api.github.com/repos/{REPO}/{path}", headers=headers)
    # Artifact downloads redirect to a temporary URL. Authenticate only the GitHub API request.
    req.add_unredirected_header("Authorization", f"Bearer {token}")
    return urlopen(req, timeout=60)


def read_api(path, token):
    with request(path, token) as response:
        return json.load(response)


def verify_build(run, workflow, run_id, attempt, commit):
    if workflow.get("path") != BUILD_WORKFLOW or not isinstance(workflow.get("id"), int):
        raise ValueError("Build workflow identity does not match")
    expected = {
        "id": run_id, "run_attempt": attempt, "workflow_id": workflow["id"],
        "event": "workflow_dispatch", "head_branch": "main", "head_sha": commit,
        "status": "completed", "conclusion": "success",
    }
    if any(run.get(key) != value for key, value in expected.items()):
        raise ValueError("Approved build attempt must be a successful main build of the tagged commit")
    for key in ("repository", "head_repository"):
        repo_info = run.get(key) or {}
        if repo_info.get("full_name") != REPO or repo_info.get("private") is not False:
            raise ValueError("Approved build must use the public Meta Index repository")


def select_artifact(data, name, run_id, commit):
    entries = data.get("artifacts", [])
    if data.get("total_count") != 1 or len(entries) != 1:
        raise ValueError(f"Expected exactly one artifact named {name}")
    asset = entries[0]
    origin = asset.get("workflow_run") or {}
    if (asset.get("name") != name or asset.get("expired") is not False
            or origin.get("id") != run_id or origin.get("head_sha") != commit):
        raise ValueError("Site artifact does not belong to the approved build or has expired")
    asset_id = asset.get("id")
    digest = asset.get("digest", "")
    if type(asset_id) is not int or asset_id < 1 or not re.fullmatch(r"sha256:[0-9a-f]{64}", digest):
        raise ValueError("Site artifact needs an ID and a SHA-256 digest")
    return asset_id, digest.removeprefix("sha256:")


def verify_members(source):
    files = {}
    names = set()
    for entry in source.infolist():
        name = entry.filename.rstrip("/")
        path = PurePosixPath(name)
        if (not name or entry.orig_filename != entry.filename or path.is_absolute() or path.as_posix() != name
                or ".." in path.parts or "\\" in name or name in names):
            raise ValueError(f"Unexpected or duplicate archive path: {entry.filename!r}")
        names.add(name)
        if path.parts[0] != "public" and name not in RELEASE_METADATA:
            raise ValueError(f"Unexpected artifact entry: {name}")
        file_type = stat.S_IFMT(entry.external_attr >> 16)
        expected = stat.S_IFDIR if entry.is_dir() else stat.S_IFREG
        if file_type not in (0, expected):
            raise ValueError(f"Unexpected artifact file type: {name}")
        if entry.is_dir():
            if name in RELEASE_METADATA:
                raise ValueError(f"Expected a regular file: {name}")
        elif name == "public":
            raise ValueError("Expected public to be a directory")
        else:
            files[name] = entry
    if any(name not in files or files[name].file_size == 0 for name in REQUIRED_SITE_FILES | RELEASE_METADATA):
        raise ValueError("Site artifact lacks required non-empty public or provenance files")
    for name in files:
        for parent in PurePosixPath(name).parents:
            if parent.as_posix() in files:
                raise ValueError(f"Artifact file conflicts with a directory: {parent}")
    return files


def verify_provenance(source, files, modules):
    lock = json.loads(source.read(files["site.lock.json"]))
    provenance = json.loads(source.read(files["module-commits.json"]))
    if not isinstance(lock, dict) or not isinstance(provenance, dict):
        raise ValueError("Invalid site lock or module commit list")
    commits = provenance.get("modules")
    locked_modules = lock.get("modules")
    if (provenance.get("owner") != REPO.split("/")[0] or not isinstance(commits, dict)
            or not isinstance(locked_modules, dict) or commits.keys() != modules
            or locked_modules.keys() != modules
            or any(not isinstance(sha, str) or not COMMIT.fullmatch(sha) for sha in commits.values())):
        raise ValueError("Site lock and commit list must cover the expected modules")
    return provenance


def release_record(tag, commit, run_id, attempt, provenance):
    """The release, the Meta Index commit, the build and the module commits, as JSON bytes."""
    owner = provenance["owner"]
    record = {
        "release": tag,
        "url": f"https://github.com/{REPO}/releases/tag/{tag}",
        "commit": commit,
        "build": {
            "run": run_id,
            "attempt": attempt,
            "url": f"https://github.com/{REPO}/actions/runs/{run_id}/attempts/{attempt}",
        },
        "modules": {
            module: {"commit": sha, "url": f"https://github.com/{owner}/{module}/commit/{sha}"}
            for module, sha in sorted(provenance["modules"].items())
        },
    }
    return (json.dumps(record, indent=2) + "\n").encode("utf-8")


def package_site(source_path, target_path, modules, release):
    """Repackage the artifact as a tar.gz and add the release record. release: tag, commit, run_id, attempt."""
    with zipfile.ZipFile(source_path) as source:
        files = verify_members(source)
        provenance = verify_provenance(source, files, modules)
        names = {name.rstrip("/") for name in source.namelist()}
        if any(name == RELEASE_RECORD or name.startswith(RELEASE_RECORD + "/") for name in names):
            raise ValueError(f"The build must not write {RELEASE_RECORD}")
        record = release_record(provenance=provenance, **release)
        with tarfile.open(target_path, "w:gz") as target:
            root = tarfile.TarInfo("public")
            root.type = tarfile.DIRTYPE
            root.mode = 0o755
            target.addfile(root)
            for name in sorted([*files, RELEASE_RECORD]):
                member = tarfile.TarInfo(name)
                member.mode = 0o644
                if name == RELEASE_RECORD:
                    member.size = len(record)
                    target.addfile(member, io.BytesIO(record))
                    continue
                member.size = files[name].file_size
                with source.open(files[name]) as content:
                    target.addfile(member, content)


def sha256(path):
    with path.open("rb") as stream:
        return hashlib.file_digest(stream, "sha256").hexdigest()


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("output", type=Path, help="new directory for the release archive and checksum")
    args = parser.parse_args()
    try:
        tag = os.environ["GITHUB_REF_NAME"]
        commit = os.environ["GITHUB_SHA"]
        if (os.environ["GITHUB_REPOSITORY"] != REPO or not STABLE_TAG.fullmatch(tag)
                or os.environ["GITHUB_REF"] != f"refs/tags/{tag}" or not COMMIT.fullmatch(commit)):
            raise ValueError("Run this workflow from a stable Meta release tag")
        token = os.environ["GH_TOKEN"]
        run_input, attempt_input = os.environ["BUILD_RUN_ID"], os.environ["BUILD_ATTEMPT"]
        if any(not re.fullmatch(r"[1-9][0-9]*", value) for value in (run_input, attempt_input)):
            raise ValueError("Build run and attempt IDs must be positive integers")
        run_id, attempt = int(run_input), int(attempt_input)
        workflow = read_api("actions/workflows/build-site.yml", token)
        run = read_api(f"actions/runs/{run_id}/attempts/{attempt}", token)
        verify_build(run, workflow, run_id, attempt, commit)
        name = f"meta-site-{run_id}-{attempt}"
        query = urlencode({"name": name})
        assets = read_api(f"actions/runs/{run_id}/artifacts?{query}", token)
        asset_id, digest = select_artifact(assets, name, run_id, commit)

        layout = Path(__file__).resolve().parents[1] / "module-layout.json"
        modules = set(json.loads(layout.read_text(encoding="utf-8")))
        with tempfile.TemporaryDirectory() as work:
            source = Path(work) / "site.zip"
            with request(f"actions/artifacts/{asset_id}/zip", token) as response, source.open("wb") as stream:
                shutil.copyfileobj(response, stream)
            if sha256(source) != digest:
                raise ValueError("Downloaded site artifact does not match the GitHub digest")
            archive = Path(work) / f"meta-site-{tag}.tar.gz"
            package_site(source, archive, modules,
                         {"tag": tag, "commit": commit, "run_id": run_id, "attempt": attempt})
            args.output.mkdir()
            shutil.copyfile(archive, args.output / archive.name)
            (args.output / "SHA256SUMS.txt").write_text(f"{sha256(archive)}  {archive.name}\n", encoding="utf-8")
        print(f"Packaged {name} as {archive.name}")
    except (OSError, ValueError, KeyError, TypeError, zipfile.BadZipFile) as error:
        parser.exit(1, f"error: {error}\n")


if __name__ == "__main__":
    main()
