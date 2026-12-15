"""Lock and assemble local Linked.Archi modules into a scratch build tree."""

import argparse
import hashlib
import json
from pathlib import Path
import re
import shutil
from urllib.parse import urlsplit

from pyoxigraph import Literal, NamedNode, RdfFormat, parse


SITE = "https://meta.linked.archi"
PREFERRED_NAMESPACE = NamedNode("http://purl.org/vocab/vann/preferredNamespaceUri")
OWL_IMPORTS = NamedNode("http://www.w3.org/2002/07/owl#imports")
OWL_VERSION_IRI = NamedNode("http://www.w3.org/2002/07/owl#versionIRI")
OWL_VERSION_INFO = NamedNode("http://www.w3.org/2002/07/owl#versionInfo")
OWL_PRIOR_VERSION = NamedNode("http://www.w3.org/2002/07/owl#priorVersion")
# Previous versions are staged in a hidden folder, which the site scripts and the
# documentation generator do not scan as sources, so no previous version is
# published at its namespace in place of the current one.
VERSIONS_DIRECTORY = Path("tree") / ".versions"
ICON_PREDICATES = frozenset(NamedNode(SITE + term) for term in (
    "/core#prefVisNotation", "/core#altVisNotation",
    "/core-vis#decorSymbol", "/core-vis#iconSymbol",
))
COMPONENT = re.compile(r"[A-Za-z0-9][A-Za-z0-9._-]*")
# This historical ArchiMate import is an offline alias, separate from public routes.
LEGACY_IMPORT_ALIASES = {SITE + "/core.ttl": SITE + "/core#"}


def relative_path(value):
    if not isinstance(value, str) or not all(
        COMPONENT.fullmatch(part) for part in value.split("/")
    ):
        raise ValueError(f"Invalid relative path: {value!r}")
    return Path(value)


def source_path(root, relative):
    path = root
    for part in relative.parts:
        path /= part
        if path.is_symlink():
            raise ValueError(f"Input cannot be a symbolic link: {path}")
    return path


def list_field(manifest, key, *, optional=False):
    value = manifest.get(key, []) if optional else manifest[key]
    if not isinstance(value, list):
        raise ValueError(f"Manifest field {key!r} must be an array")
    return value


def digest(content):
    return hashlib.sha256(content).hexdigest()


def json_bytes(value):
    return (json.dumps(value, indent=2, sort_keys=True) + "\n").encode("utf-8")


def claim(mapping, key, value, label):
    if key in mapping:
        raise ValueError(f"Duplicate {label}: {key}")
    mapping[key] = value


def asset_route(namespace):
    if not isinstance(namespace, str) or not namespace.startswith(SITE + "/"):
        raise ValueError(f"Invalid Linked.Archi namespace: {namespace!r}")
    if not namespace.endswith("#"):
        raise ValueError(f"Namespace must end with #: {namespace}")
    path = namespace[len(SITE) + 1 : -1]
    return "/" + relative_path(path).as_posix()


def turtle(content, base, label):
    try:
        yield from parse(input=content, format=RdfFormat.TURTLE, base_iri=base)
    except SyntaxError as error:
        raise ValueError(f"{label}: {error}") from error


def asset_metadata(content, namespace, label):
    """The imports, icons and version IRIs of an asset, the previous versions it
    names and the versions it states."""
    declaring_subjects = set()
    version_declarations = set()
    prior_declarations = set()
    info_declarations = set()
    imports = set()
    icons = set()

    for subject, predicate, resource, _graph_name in turtle(content, namespace[:-1], label):
        if predicate == PREFERRED_NAMESPACE and isinstance(resource, (Literal, NamedNode)):
            if resource.value == namespace:
                declaring_subjects.add(subject)
        elif predicate == OWL_VERSION_IRI and isinstance(resource, NamedNode):
            version_declarations.add((subject, resource.value))
        elif predicate == OWL_PRIOR_VERSION and isinstance(resource, NamedNode):
            prior_declarations.add((subject, resource.value))
        elif predicate == OWL_VERSION_INFO and isinstance(resource, Literal):
            info_declarations.add((subject, resource.value))
        elif predicate == OWL_IMPORTS:
            if not isinstance(resource, NamedNode):
                raise ValueError(f"{label}: owl:imports must be an IRI")
            imports.add(resource.value)
        elif predicate in ICON_PREDICATES and isinstance(resource, (Literal, NamedNode)):
            if resource.value.startswith(SITE + "/") and resource.value.endswith(".svg"):
                icons.add(resource.value[len(SITE):])

    if not declaring_subjects:
        raise ValueError(f"{label} does not declare {namespace}")
    versions = {
        value.removesuffix("#") for subject, value in version_declarations
        if subject in declaring_subjects and value.startswith(SITE + "/")
    }
    priors = {value for subject, value in prior_declarations if subject in declaring_subjects}
    infos = {value for subject, value in info_declarations if subject in declaring_subjects}
    return imports, icons, versions, priors, infos


def previous_versions(asset, module, relative, namespace, root):
    """Each previous version that the asset keeps: its address, staged file and content.

    The address is the asset's namespace with the version as its last segment, as
    the current file names it in owl:priorVersion. The file must declare that
    namespace, or the one given with it if the version was published under another,
    and state the version in owl:versionInfo.
    """
    for entry in list_field(asset, "previousVersions", optional=True):
        if not isinstance(entry, dict):
            raise ValueError(f"{module}: previousVersions of {relative} must contain objects")
        version = entry.get("version")
        if not isinstance(version, str) or not COMPONENT.fullmatch(version):
            raise ValueError(f"{module}: invalid previous version of {relative}: {version!r}")
        file = relative_path(entry.get("file"))
        if file.suffix != ".ttl":
            raise ValueError(f"{module}: expected a Turtle file for {relative} {version} at {file}")
        declared = entry.get("namespace", namespace)
        asset_route(declared)
        address = namespace[:-1] + "/" + version
        route = asset_route(address + "#")
        content = source_path(root, file).read_bytes()
        *_, infos = asset_metadata(content, declared, f"{module}: {file}")
        if version not in infos:
            raise ValueError(f"{module}: {file} does not state owl:versionInfo {version!r}")
        yield address, route, VERSIONS_DIRECTORY / route[1:] / file.name, content


def collect(inputs):
    modules = {}
    files = {}
    routes = {}
    namespaces = {}
    versions = {}
    previous = {}
    imports = set()
    icons = set()
    priors = set()

    for source, stage_directory in inputs:
        root = Path(source).resolve(strict=True)
        stage = relative_path(stage_directory)
        manifest_bytes = source_path(root, Path("module.json")).read_bytes()
        manifest = json.loads(manifest_bytes)
        module = manifest["id"]
        if not isinstance(module, str) or not COMPONENT.fullmatch(module):
            raise ValueError(f"Invalid module ID: {module!r}")
        requires = list_field(manifest, "requires")
        if any(not isinstance(item, str) for item in requires):
            raise ValueError(f"{module}: requires must contain module IDs")
        if module in requires or len(requires) != len(set(requires)):
            raise ValueError(f"{module}: requires contains a self-reference or duplicates")
        claim(modules, module, {
            "manifestSha256": digest(manifest_bytes),
            "requires": sorted(requires),
            "stageDirectory": stage.as_posix(),
        }, "module ID")

        for asset in list_field(manifest, "assets"):
            relative = relative_path(asset["file"])
            if relative.suffix != ".ttl":
                raise ValueError(f"{module}: expected a Turtle asset at {relative}")
            namespace = asset["namespace"]
            route = asset_route(namespace)
            target = Path("tree") / stage / relative
            claim(routes, route, target.as_posix(), "public route")
            namespaces[namespace[:-1]] = module
            content = source_path(root, relative).read_bytes()
            targets, referenced_icons, version_ids, prior_ids, _infos = asset_metadata(
                content, namespace, f"{module}: {relative}",
            )
            imports.update((module, value) for value in targets)
            icons.update(referenced_icons)
            priors.update((module, relative.as_posix(), value) for value in prior_ids)
            for version in sorted(version_ids - {namespace[:-1]}):
                asset_route(version + "#")
                claim(versions, version, namespace, "version IRI")
            claim(files, target, content, "output file")

            # A previous version's imports and version IRIs are not resolved: they
            # name what was current when it was.
            for address, old_route, old_target, old_content in previous_versions(
                asset, module, relative, namespace, root,
            ):
                claim(routes, old_route, old_target.as_posix(), "public route")
                claim(previous, address, {
                    "file": old_target.as_posix(),
                    "namespace": namespace,
                    "version": address.rsplit("/", 1)[1],
                }, "previous version")
                claim(files, old_target, old_content, "output file")

        for value in list_field(manifest, "files", optional=True):
            relative = relative_path(value)
            content = source_path(root, relative).read_bytes()
            if relative.suffix == ".ttl":
                base = f"{SITE}/{stage.as_posix()}/{relative.as_posix()}"
                list(turtle(content, base, f"{module}: {relative}"))
            claim(files, Path("tree") / stage / relative, content, "output file")

        for entry in list_field(manifest, "staticAssets"):
            relative = relative_path(entry["directory"])
            directory = source_path(root, relative)
            mount = entry["mount"]
            if not isinstance(mount, str) or not mount.startswith("/") or not mount.endswith("/"):
                raise ValueError(f"{module}: static mount must start and end with /: {mount!r}")
            mount_path = relative_path(mount[1:-1])
            svg_files = sorted(directory.rglob("*.svg"))
            if not svg_files:
                raise ValueError(f"{module}: no SVGs found in {relative}")
            for file in svg_files:
                icon = relative_path(file.relative_to(directory).as_posix())
                content = source_path(root, relative / icon).read_bytes()
                static_target = Path("static") / mount_path / icon
                route = "/" + (mount_path / icon).as_posix()
                claim(routes, route, static_target.as_posix(), "public route")
                claim(files, static_target, content, "output file")
                claim(files, Path("tree") / stage / relative / icon, content, "output file")

    for module, metadata in modules.items():
        missing = set(metadata["requires"]) - modules.keys()
        if missing:
            raise ValueError(f"{module} requires missing modules: {', '.join(sorted(missing))}")

    alias_targets = dict(versions)
    for alias, namespace in LEGACY_IMPORT_ALIASES.items():
        if namespace[:-1] in namespaces:
            claim(alias_targets, alias, namespace, "import alias")
    conflicts = alias_targets.keys() & namespaces.keys()
    if conflicts:
        raise ValueError(f"Import aliases overlap canonical namespaces: {', '.join(sorted(conflicts))}")

    resolved_aliases = {}
    for module, target in sorted(imports):
        if urlsplit(target).netloc != "meta.linked.archi":
            continue
        identifier = target.removesuffix("#")
        alias_target = alias_targets.get(identifier)
        owner = namespaces.get(alias_target[:-1] if alias_target else identifier)
        if owner is None:
            raise ValueError(f"{module}: import {target} is missing from this assembly")
        if owner != module and owner not in modules[module]["requires"]:
            raise ValueError(f"{module}: import {target} requires declaring {owner}")
        if alias_target:
            resolved_aliases[target] = alias_target

    current = namespaces.keys() | alias_targets.keys()
    kept_current = sorted(previous.keys() & current)
    if kept_current:
        raise ValueError(f"Previous versions that are current: {', '.join(kept_current)}")
    # The documentation compares an ontology with the version it names as its
    # previous one, read from this assembly; a version that no module keeps would
    # have to be read from the published site, which changes from release to release.
    for module, file, prior in sorted(priors):
        if urlsplit(prior).netloc != "meta.linked.archi":
            continue
        identifier = prior.removesuffix("#")
        if identifier not in current and identifier not in previous:
            raise ValueError(
                f"{module}: {file} names {prior} as its previous version, which no module "
                "keeps; list that version's file under the asset's previousVersions"
            )
    if previous:
        listing = {
            address: {**entry, "file": Path(entry["file"]).relative_to("tree").as_posix()}
            for address, entry in sorted(previous.items())
        }
        claim(files, VERSIONS_DIRECTORY / "versions.json", json_bytes(listing), "output file")

    missing_icons = icons - routes.keys()
    if missing_icons:
        raise ValueError(f"Missing declared SVG routes: {', '.join(sorted(missing_icons))}")

    for path in files:
        parent = next((candidate for candidate in path.parents if candidate in files), None)
        if parent is not None:
            raise ValueError(f"Output needs {parent} as both a file and directory")

    lock = {
        "formatVersion": 1,
        "modules": modules,
        "routes": routes,
        "files": {path.as_posix(): digest(content) for path, content in files.items()},
    }
    if resolved_aliases:
        lock["importAliases"] = resolved_aliases
    if previous:
        lock["previousVersions"] = dict(sorted(previous.items()))
    return lock, files


def write_tree(output, lock, files):
    output.mkdir()
    try:
        for relative, content in sorted(files.items()):
            path = output / relative
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_bytes(content)
        (output / "inventory.json").write_bytes(json_bytes(lock))
    except BaseException:
        shutil.rmtree(output)
        raise


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument(
        "--module", action="append", nargs=2, required=True,
        metavar=("CHECKOUT", "STAGE_DIRECTORY"),
        help="module checkout and its directory under the assembled tree; repeat for each module",
    )
    commands = parser.add_subparsers(dest="command", required=True)
    lock_command = commands.add_parser("lock", help="record modules, routes, and file checksums")
    lock_command.add_argument("lockfile", type=Path)
    assemble = commands.add_parser("assemble", help="verify the lock and build a new directory")
    assemble.add_argument("lockfile", type=Path)
    assemble.add_argument("output", type=Path)
    args = parser.parse_args()

    try:
        lock, files = collect(args.module)
        if args.command == "lock":
            with args.lockfile.open("xb") as stream:
                stream.write(json_bytes(lock))
            print(f"Locked {len(lock['modules'])} modules and {len(files)} staged files")
            return
        pinned = json.loads(args.lockfile.read_bytes())
        if pinned != lock:
            raise ValueError("Inputs differ from the lock. Review them and create a new lock.")
        write_tree(args.output, lock, files)
        print(f"Assembled {len(files)} files with {len(lock['routes'])} public routes in {args.output}")
    except (OSError, ValueError, TypeError, KeyError, SyntaxError) as error:
        parser.exit(1, f"error: {error}\n")


if __name__ == "__main__":
    main()
