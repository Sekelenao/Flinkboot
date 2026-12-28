---
name: maven-api-inspector
description: "Inspect third-party Java library classes, method signatures, and sources directly from the local Maven repository without invoking Maven. Use when verifying external Java dependency APIs or searching dependency JARs for class names."
---

# Maven API Inspector

Verify external dependency contracts directly against the local Maven cache using [inspect_class.py](scripts/inspect_class.py) instead of guessing signatures or invoking `mvn dependency:build-classpath`.

## Inspecting a Known Class

- Run `<skill-dir>/scripts/inspect_class.py <fqcn>` directly (shebang executable).
- Prefers `*-sources.jar` in `~/.m2/repository` (or `$MAVEN_REPO_LOCAL`) to print source and Javadoc, and falls back to `javap` on the binary JAR.
- Reads `*.version` properties from `pom.xml` (walking parent directories for multi-module projects) to prioritize the project's configured dependency version when multiple versions exist locally.
- Pass `--javap` to force `javap` output even when sources are present, or `--private` (`-p`) to include private members.
- Pass `--version <ver>` (`-v`) to target a specific artifact version in the local repository (useful for comparing APIs across versions).
- Pass `--repo <path>` when the Maven repository is outside the default location.

## Searching for a Class Name

- When only part of a class or package name is known, run `<skill-dir>/scripts/inspect_class.py --search <pattern>`.
- Scopes the search to `groupId` directories declared in `pom.xml` first, falling back to the full repository if none match.
- Exits with status `1` if no matching class is found.
