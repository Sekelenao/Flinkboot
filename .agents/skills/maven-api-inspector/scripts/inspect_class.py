#!/usr/bin/env python3
"""Inspect Java classes, signatures, and sources from the local Maven repository."""

import argparse
import os
import re
import subprocess
import sys
import zipfile
from pathlib import Path

VERSION_RE = re.compile(r"<[a-zA-Z0-9_.-]+\.version>\s*([^<\s]+)\s*</")
GROUP_RE = re.compile(r"<groupId>\s*([^<$\s]+)\s*</groupId>")


def default_repo() -> Path:
    env = os.environ.get("MAVEN_REPO_LOCAL")
    return Path(env) if env else Path.home() / ".m2" / "repository"


def read_pom_metadata(start_dir: Path) -> tuple[set[str], set[str]]:
    versions: set[str] = set()
    groups: set[str] = set()
    for directory in (start_dir, *start_dir.parents):
        pom_path = directory / "pom.xml"
        if not pom_path.is_file():
            break
        text = pom_path.read_text(encoding="utf-8", errors="ignore")
        versions.update(VERSION_RE.findall(text))
        groups.update(GROUP_RE.findall(text))
    return versions, groups


def version_sort_key(jar: Path) -> list[tuple[int, int | str]]:
    version_dir = jar.parent.name
    return [
        (1, int(part)) if part.isdigit() else (0, part)
        for part in re.split(r"(\d+)", version_dir)
        if part
    ]


def collect_jars(roots: list[Path], versions: set[str], required_version: str | None = None) -> list[Path]:
    jars = {
        p
        for root in roots
        if root.is_dir()
        for p in root.rglob("*.jar")
        if p.is_file() and (required_version is None or f"/{required_version}/" in p.as_posix())
    }
    return sorted(
        jars,
        key=lambda p: (any(f"/{v}/" in p.as_posix() for v in versions), version_sort_key(p), p.as_posix()),
        reverse=True,
    )


def candidate_dirs(repo: Path, fqcn: str) -> list[Path]:
    parts = fqcn.split(".")[:-1]
    for length in range(min(3, len(parts)), 0, -1):
        candidate = repo.joinpath(*parts[:length])
        if candidate.is_dir():
            return [candidate]
    return [repo]


def _inspect_from_jars(
    jars: list[Path], base: str, fqcn: str, force_javap: bool, private: bool
) -> int | None:
    if not force_javap:
        for jar in (j for j in jars if j.name.endswith("-sources.jar")):
            try:
                with zipfile.ZipFile(jar) as zf:
                    if f"{base}.java" in zf.namelist():
                        print(f"// Source: {jar}")
                        print(zf.read(f"{base}.java").decode("utf-8", errors="replace"), end="")
                        return 0
            except OSError:
                continue

    for jar in (j for j in jars if not j.name.endswith(("-sources.jar", "-javadoc.jar"))):
        try:
            with zipfile.ZipFile(jar) as zf:
                if f"{base}.class" in zf.namelist():
                    cmd = ["javap", *(["-p"] if private else []), "-cp", str(jar), fqcn]
                    print(f"// Bytecode (javap): {jar}")
                    return subprocess.run(cmd, check=False).returncode
        except OSError:
            continue

    return None


def inspect_class(
    repo: Path, fqcn: str, versions: set[str], force_javap: bool, private: bool, required_version: str | None
) -> int:
    base = fqcn.replace(".", "/")
    roots = candidate_dirs(repo, fqcn)
    candidate_jars = collect_jars(roots, versions, required_version)
    result = _inspect_from_jars(candidate_jars, base, fqcn, force_javap, private)
    if result is not None:
        return result

    if roots != [repo]:
        seen = set(candidate_jars)
        fallback_jars = [j for j in collect_jars([repo], versions, required_version) if j not in seen]
        result = _inspect_from_jars(fallback_jars, base, fqcn, force_javap, private)
        if result is not None:
            return result

    version_hint = f" (version {required_version})" if required_version else ""
    print(f"Class not found in {repo}{version_hint}: {fqcn}", file=sys.stderr)
    return 1


def search_classes(
    repo: Path, pattern: str, versions: set[str], groups: set[str], required_version: str | None
) -> int:
    roots = [repo / g.replace(".", "/") for g in groups if (repo / g.replace(".", "/")).is_dir()] or [repo]
    needle = pattern.lower()
    matches = 0
    for jar in (
        j
        for j in collect_jars(roots, versions, required_version)
        if not j.name.endswith(("-sources.jar", "-javadoc.jar"))
    ):
        try:
            with zipfile.ZipFile(jar) as zf:
                for name in zf.namelist():
                    if not name.endswith(".class") or "$" in name or name.endswith("package-info.class"):
                        continue
                    fqcn = name[:-6].replace("/", ".")
                    if needle in fqcn.lower():
                        print(f"{fqcn}  [{jar.name}]")
                        matches += 1
                        if matches >= 100:
                            print("... (truncated at 100 matches)")
                            return 0
        except OSError:
            continue

    if matches == 0:
        print(f"No classes matching '{pattern}' found", file=sys.stderr)
        return 1
    return 0


def main() -> int:
    parser = argparse.ArgumentParser(description="Inspect Java classes from the local Maven repository.")
    parser.add_argument("target", help="Fully qualified class name or search pattern")
    parser.add_argument("-s", "--search", action="store_true", help="Search matching class names")
    parser.add_argument("--javap", action="store_true", help="Force javap output even if sources exist")
    parser.add_argument("-p", "--private", action="store_true", help="Include private members in javap")
    parser.add_argument("-v", "--version", help="Filter dependency JARs to a specific Maven version")
    parser.add_argument("--repo", type=Path, default=default_repo(), help="Local Maven repository path")
    args = parser.parse_args()

    if not args.repo.is_dir():
        print(f"Maven repository directory not found: {args.repo}", file=sys.stderr)
        return 1

    versions, groups = read_pom_metadata(Path.cwd())
    if args.search:
        return search_classes(args.repo, args.target, versions, groups, args.version)
    return inspect_class(args.repo, args.target, versions, args.javap, args.private, args.version)


if __name__ == "__main__":
    raise SystemExit(main())
