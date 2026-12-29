"""Build the site from local checkouts of checksum-locked Linked.Archi modules."""

import argparse
import json
import os
from pathlib import Path
import shutil
import subprocess
import sys


ROOT = Path(__file__).resolve().parent


def stage_site(tree):
    site = ROOT / "site"
    for source in sorted(site.rglob("*")):
        relative = source.relative_to(site)
        if source.is_symlink():
            raise ValueError(f"Site inputs cannot be symbolic links: {relative}")
        target = tree / relative
        if source.is_dir():
            target.mkdir(parents=True, exist_ok=True)
        elif target.exists():
            raise ValueError(f"Site and module inputs claim the same file: {relative}")
        else:
            target.parent.mkdir(parents=True, exist_ok=True)
            shutil.copy2(source, target)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--modules-root", type=Path, default=ROOT.parent)
    commands = parser.add_subparsers(dest="command", required=True)
    commands.add_parser("lock", help="lock the module inputs").add_argument("lock", type=Path)
    for command, help_text in (
        ("prepare", "assemble a scratch source tree from the lock"),
        ("build", "assemble, validate and build the complete site"),
    ):
        stage = commands.add_parser(command, help=help_text)
        stage.add_argument("lock", type=Path)
        stage.add_argument("output", type=Path)
    args = parser.parse_args()

    layout = json.loads((ROOT / "module-layout.json").read_text())
    assembler = [sys.executable, str(ROOT / "assemble.py")]
    for module, directory in layout.items():
        assembler.extend(("--module", str(args.modules_root / module), directory))

    try:
        if args.command == "lock":
            subprocess.run([*assembler, "lock", str(args.lock)], check=True)
            return

        output = args.output.resolve()
        if not (ROOT / "site" / "mkdocs.yml").is_file():
            raise ValueError("Missing site/mkdocs.yml")
        subprocess.run([*assembler, "assemble", str(args.lock), str(output)], check=True)
        tree = output / "tree"
        stage_site(tree)
        if args.command == "build":
            # validate.sh runs the mapping queries with pyoxigraph, which this Python has
            # (requirements.txt).
            subprocess.run(
                ["bash", ".scripts/validate.sh", "--ci"],
                cwd=tree,
                check=True,
                env={**os.environ, "PYTHON": sys.executable},
            )
            subprocess.run(
                ["bash", str(ROOT / "build-site.sh"), str(output), sys.executable],
                check=True,
            )
            print(f"Built {output / 'public'}")
    except (OSError, ValueError, subprocess.CalledProcessError) as error:
        parser.exit(1, f"error: {error}\n")


if __name__ == "__main__":
    main()
