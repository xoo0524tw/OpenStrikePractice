# OpenStrikePractice

A deobfuscated, semantically renamed, and buildable source reconstruction of the **StrikePractice 4.0.0** Minecraft practice plugin (originally by Toppe).

This is an unofficial reverse-engineering project. It is not affiliated with or endorsed by the original author. The reconstruction work in this repository is released under the [Unlicense](LICENSE); the original plugin and its resources remain the property of their respective owners.

[繁體中文說明](README.zh-TW.md)

## What is StrikePractice?

StrikePractice is a PvP practice core for Spigot/Paper servers:

- 1v1 and 2v2 duels (unranked, ranked, premium queues)
- Bot fights with configurable difficulty
- Party fights and party 2v2 queues
- Build fights with arena rollback
- PvP events and FFA
- Kits, Elo ratings, ranks, and leaderboards
- Match replays
- Arena and kit selector menus, scoreboards, and fully configurable messages

## Reconstruction status

The original JAR was decompiled, deobfuscated, and rebuilt into a multi-module Maven project that compiles to Java 8 bytecode:

- **447 Java source files** semantically renamed (classes, methods, fields, and locals), including the final 165 methods, 26 fields, and 8 inner classes completed on 2026-12-09
- Bytecode comparison after name normalization: **674 application classes identical** to the reference build; ABI/enum-order checks pass
- **492 differential behavior outputs** verified identical
- Regression test suite covering config migration, enum contracts, SQL resources, gameplay rules (Elo thresholds, round results, kit types), menu actions, explosion rollback, teleport cleanup, replay/logging, and version compatibility (simulated 1.12.2 / 1.20.4)

These results verify the renaming and cleanup work; they do not claim the reconstruction is fully equivalent to the original JAR in every respect. Names were inferred from implementation where necessary and may not all match the author's original names. See [build-support/VERIFICATION.zh-TW.md](build-support/VERIFICATION.zh-TW.md) for the full verification record and known differences.

## Supported versions

The plugin targets Java 8 and ships per-version NMS adapters:

| Module | Target |
|---|---|
| `core` (`src/`) | Core logic + 1.8.8 implementation |
| `nms/v1_9_R2` … `nms/v1_16_R3` | Spigot 1.9.4 – 1.16.5 adapters |
| `modern` | Paper API 1.21.4 features |
| `plugin` | Shades everything into the deployable JAR |

Server APIs (Spigot, Paper, Netty, Badlion, etc.) are `provided` scope; optional dependency plugins must be installed on the server as with the original.

## Building

Requirements: **JDK 21** and **Maven 3.9**. The first build needs network access to resolve dependencies.

```bash
mvn clean package
```

With dependencies cached, `mvn -o package` works offline. The output is `target/StrikePractice-4.0.0.jar`. Original plugin resources are unchanged; `plugin.yml` still reports the original `4.0.0-SNAPSHOT` version string.

To write the final JAR to a custom location, pass an absolute path:

```bash
mvn -o -Dstrikepractice.buildDirectory=$PWD/target/isolated-build package
```

## Tests

```bash
mvn test
```

Tests run on JDK 21 with JUnit 4 and Mockito; the plugin itself still targets Java 8. They use the Spigot API, mocks, and synthetic data — no live database or Minecraft server is started. `mvn package` runs the tests as well.

## Project layout

- `src/` — core and 1.8.8 sources (compiled by `core/pom.xml`), plus tests
- `modern/` — newer-version features compiled against Paper API 1.21.4
- `nms/` — one submodule per Spigot version, so server versions don't shadow each other
- `plugin/` — shades all modules and runtime libraries (Kotlin, PaperLib, XSeries, HikariCP, Adventure, BoostedYAML) back to their original package prefixes
- `build-support/` — formatting script, package verification, and build/verification notes

Import the root `pom.xml` in your IDE and reload the Maven project.

## Code style

Four-space indentation, line breaks arranged by meaning. The format script only normalizes UTF-8, LF line endings, trailing whitespace, and final newlines by default:

```powershell
./build-support/Format-Java.ps1 -Check
./build-support/Format-Java.ps1
```

`-Check -Reflow` evaluates a full google-java-format (AOSP) reflow without writing; plain `-Reflow` rewrites files and may change manual line breaks.

## License

The reconstruction work in this repository is released into the public domain under the [Unlicense](LICENSE). This does not grant any rights to the original StrikePractice plugin, its name, or its bundled resources, which belong to their respective owners.
