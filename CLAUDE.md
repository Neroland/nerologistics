# Project context for AI coding agents — nerologistics

> Modrinth is temporarily being removed from the upload and is no longer being referenced. Avoid making references to modrinth.

> `CLAUDE.md` and `AGENTS.md` are kept identical; update both together.

## The mod

- **NeroLogistics** — part of the Neroland sci-fi Minecraft mod ecosystem, built on **Neroland Core**.
  This repository carries the **implemented Stage 1–13 content** (controller-centric storage +
  logistics network); add shared content under `common/` and wire it through each loader entry point.
- Mod id: **`nerologistics`** (matches the registry namespace + every loader manifest). Package root:
  `za.co.neroland.nerologistics`. Author: **Neroland**.
- Version: **0.7.3-beta.1**.
- Optional **Nerospace** (1.3.0+, `compileOnly`): rocket cargo flies through Nerospace's route API. Only
  `compat/nerospace/` may import `za.co.neroland.nerospace.*`, and only behind `NerospaceCompat`'s
  `isModLoaded` guard. Until the Nerospace tag publishes, run `./gradlew publishToMavenLocal` in
  `../nerospace` first. See `docs/NEROSPACE-ROUTE-INTEGRATION.md`.
- Targets **MC 1.21.1, 1.21.4, 1.21.5, 1.21.8, 1.21.10, 1.21.11, 26.1.2, 26.2 AND 26.3** on **NeoForge,
  MinecraftForge/Forge, and Fabric** → the **"27 cells"** (1.21.8 also runs on 1.21.7, 1.21.10 on 1.21.9).
  **Java 25** for 26.x, **Java 21** for 1.21.x. Mappings = official Mojang names (26.x ships de-obfuscated;
  1.21.x Fabric cells use Mojang mappings + remap). Source is written for 26.x; older lines use `//?`
  blocks and the `legacyRenames` list in `stonecutter.gradle.kts`.

## Working rules

- **Keep responses concise and direct** — minimal verbosity, minimal formatting.
- **POPIA & GDPR**: keep all logging/telemetry/scripts compliant — only public version strings, never
  personal data; minimise data, set retention limits, support export/erasure and opt-out.
- **NEVER commit or push automatically.** Leave changes **staged**; the developer reviews and commits
  with native git (the source of truth).
- **Use relative paths only** — never hard-code machine-specific absolute paths in committed files.
- **Never run commands against production databases.** Treat any DB command as illustrative.

## Repo layout — flattened cross-loader build

- **The build IS the repo root.** `common/` (shared source spliced into every node), `neoforge/`
  (ModDevGradle), `forge/` (ForgeGradle), `fabric/` (Fabric Loom). Root build files: `settings.gradle.kts`,
  `stonecutter.gradle.kts` (the REAL root build script — Stonecutter repoints `buildFileName` here; the
  root `build.gradle.kts` is a comment-only file kept for Dependabot), `gradle.properties`, `gradlew`, `gradle/`. Every build script is **Kotlin DSL**
  (`.gradle.kts`); each loader's `build.gradle.kts` is the central script for all of its nodes.
- **Version/loader axis = Stonecutter.** Each loader×MC is a real node `:<loader>:<mc>`
  (`:fabric:26.1.2 :fabric:26.2 :fabric:26.3 :neoforge:26.1.2 :neoforge:26.2 :neoforge:26.3 :forge:26.1.2 :forge:26.2 :forge:26.3`). `common` is
  NOT a node — its source is spliced via `rootProject.ext.commonJava` / `commonResources`. Dependency pins
  live in `gradle.properties` as `*_version_<mc>` keys; `mc_versions=1.21.1,…,26.3`.
- **Version-specific code in `common/`.** Non-active nodes run `common/` through Stonecutter (`stonecutterProcessCommon`), so shared code uses the same `//? if >=26.3 {` blocks as the loader `src/` trees. Keep the files in the vcsVersion state, and never put a `*/` inside a disabled block. Datapack files whose format differs by version go in `common/src/main/resources-<mc>/`, which is merged over `common/src/main/resources` for every node at or above `<mc>` (`mergeCommonResources`).

- **Shared build conventions.** The scripts apply the `za.co.neroland.*` convention plugins from
  [neroland-gradle](https://github.com/Neroland/neroland-gradle) (`settings`, `controller`, `neoforge`, `forge`,
  `fabric`) and hold only what this mod does differently, through the `neroland { }` extension. Change shared build
  behaviour in neroland-gradle, not here; plugin and loader-tool versions are pinned there.

## Build & verify

- Build the cells with the Gradle wrapper, e.g. `./gradlew :fabric:26.2:build` or all nine:
  `:neoforge:26.1.2:build :neoforge:26.2:build :neoforge:26.3:build :forge:26.1.2:build :forge:26.2:build :forge:26.3:build
  :fabric:26.1.2:build :fabric:26.2:build :fabric:26.3:build`.
- Static analysis: `./gradlew :fabric:26.2:ecjCheck` (the VS Code Problems panel, via `tools/ecj.prefs`).
  The task only FAILS on errors.
- A Cowork agent sandbox cannot decompile Minecraft — run builds natively (or via the local gradle MCP)
  on the developer's machine.
- **Verify the cells build before marking a task done.** Never sign off on an uncompiled change.

## Conventions (cross-loader)

- **Resources are HAND-AUTHORED in `common/src/main/resources`** — the multiloader does not run datagen.
  Validate JSON after edits.
- **Platform seams via ServiceLoader (no Architectury).** Put loader-agnostic code in `common/`; ship one
  impl per loader plus a `META-INF/services` entry. Keep `common/` free of `net.neoforged.*` /
  `net.fabricmc.*` / `net.minecraftforge.*` imports.
- Loader entry points: `NeroLogisticsFabric` (+ `NeroLogisticsFabricClient`), `NeroLogisticsForge`,
  `NeroLogisticsNeoForge` — each calls `NeroLogisticsCommon.init()` during construction.
- NeoForge/Forge debug tasks use `-PnerologisticsDebug`; Fabric Loom honours Gradle `--debug-jvm`.

## IDE (VS Code) run & debug

- Workspace: **`nerologistics.code-workspace`** (single-root `"."`). Import the Stonecutter nodes as **static
  Eclipse projects**: `./gradlew eclipse` (live Buildship/Loom import is disabled —
  `java.import.gradle.enabled=false`). Re-run `./gradlew eclipse` after dependency changes, then reload
  VS Code. Per-node Eclipse project names are `nerologistics-<loader>-<mc>`.
- **Run/Debug** a cell from `tasks.json` / `launch.json`.

## Wiki — keep `wiki/` updated

- This mod has its own **dedicated wiki** in `wiki/` at the repo root: the player- and
  contributor-facing docs for NeroLogistics (features, blocks/items, machines, progression, recipes, FAQ).
- **Whenever you add, change, or remove a feature, update `wiki/` in the same change** — treat the
  wiki as part of "done"; code without a matching wiki update is incomplete.
- One page per topic; keep `wiki/Home.md` as the index that links every page, with relative links
  between pages. Validate Markdown via the gradle MCP `markdown_check` (honours `.markdownlint.json`).
- The wiki is **per-mod** — document only NeroLogistics here; cross-mod / ecosystem concepts belong in the
  relevant other mod's own wiki.

## DO NOT

- Commit or push automatically — leave changes staged for the developer.
- Hard-code absolute machine paths in committed files.
- Add loader-specific code to `common/` — use the platform seams.

## Translation workflow

English is the source language for new and changed text. Community translations are intended to be contributed through Weblate; other-language translations are not required when implementing a feature. Preserve existing translations. This supersedes older instructions that require translating every change.
