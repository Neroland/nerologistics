import dev.kikugie.stonecutter.build.StonecutterBuildExtension

// neoforge: full NeoForge userdev via ModDevGradle. Shares the common module's
// source directly (single copy -> no drift).
//
// 26.2 note: until NeoForge 26.2 is on the public Maven, self-build the 26.2.x
// branch (`./gradlew :neoforge:publishToMavenLocal`) and set neo_version_26.2 to
// the version it prints — mavenLocal() below resolves it.

plugins {
    id("net.neoforged.moddev")
    id("maven-publish")
}

val stonecutter = extensions.getByType<StonecutterBuildExtension>()
fun rootProp(name: String): String = rootProject.property(name).toString()
fun prop(name: String): String? = findProperty(name)?.toString()?.takeIf { it.isNotEmpty() }

// MC version comes from the Stonecutter node (e.g. :neoforge:26.1.2), not a global property.
val mc: String = stonecutter.current.version
val preComponents = stonecutter.eval(mc, "<1.20.5")
val spaceApiMc = (findProperty("nerospace_mc_neoforge_$mc") ?: findProperty("nerospace_mc_$mc")
    ?: (if (mc == "1.20.6") "1.21.1" else mc)).toString()
val economyApiMc = (findProperty("neroeconomy_mc_neoforge_$mc") ?: findProperty("neroeconomy_mc_$mc")
    ?: (if (!preComponents && mc.startsWith("1.20.")) "1.21.1" else mc)).toString()
val neoVersion = prop("neo_version_$mc")
val jeiVersion = prop("jei_version_$mc")
val emiFile = prop("emi_file_neoforge_$mc")
val nerolandcoreVersion = findProperty("nerolandcore_version")?.toString()
val nerospaceVersion = rootProp("nerospace_version")
// Minecraft range: 1.21.x cells are bounded to their API line (gradle.properties); 26.x keep [mc,).
val mcCeiling = prop("mc_ceiling_$mc")
val mcFloor = prop("mc_floor_$mc") ?: mc

// This node's projectDir is <loader>/versions/<v>; the authoritative loader source +
// templates live in the BRANCH root (neoforge/). Resolve branch-root paths via the parent.
val branchDir = project.parent!!.projectDir

// Distinct, descriptive jar name per cell (the node project is named after the MC version, so the
// default jar would be "<mc>-<version>.jar" and COLLIDE with the fabric cell of the same version).
base { archivesName = "nerologistics-neoforge-$mc" }

// Publish this cell's jar as a Maven artifact so other Nero mods can declare NeroLogistics a dependency:
// `za.co.neroland.nerologistics:nerologistics-neoforge-<mc>:<version>`. Mirrors Neroland Core's publishing setup.
// `./gradlew publishToMavenLocal` installs all nine cells locally for dev. Dependency-free POM on purpose.
publishing {
    publications {
        register<MavenPublication>("mod") {
            groupId = rootProp("mod_group_id")
            artifactId = "nerologistics-neoforge-$mc"
            version = rootProp("mod_version")
            artifact(tasks.named("jar"))
        }
    }
    // Remote target so a fresh CI runner / clone (empty ~/.m2) can resolve NeroLogistics — GitHub Packages
    // Maven for the NeroLogistics repo. `publishToMavenLocal` still works for local dev; `publish` (or
    // publishModPublicationToGitHubPackagesRepository) pushes here. Auth: gradle props gpr.user/gpr.key,
    // else env GITHUB_ACTOR/GITHUB_TOKEN (both present in GitHub Actions). Lazy getOrNull() means a
    // build that doesn't touch this repo (e.g. a contributor with no token) won't fail at configuration.
    // Privacy (POPIA/GDPR): publishes only build artifacts + version strings, no personal data.
    repositories {
        maven {
            name = "GitHubPackages"
            url = uri("https://maven.pkg.github.com/Neroland/nerologistics")
            credentials {
                username = providers.gradleProperty("gpr.user").orElse(providers.environmentVariable("GITHUB_ACTOR")).orNull
                password = providers.gradleProperty("gpr.key").orElse(providers.environmentVariable("GITHUB_TOKEN")).orNull
            }
        }
    }
}

repositories {
    mavenLocal() // resolves a self-built NeoForge 26.2 until the official jar drops
}

// Pull in the shared common source + resources.
sourceSets.main.get().java.srcDir(rootProject.extra["commonJava"]!!)
sourceSets.main.get().resources.srcDir(rootProject.extra["commonResources"]!!)

// Shared plain-JVM unit tests (wired like ../nerospace): `common` is source-only and spliced into each
// loader node, so it cannot run tests itself — the NeoForge nodes own execution. Pure model tests (route
// keys, backoff, lane maths, enum contracts); no server or Minecraft bootstrap is started.
sourceSets.test.get().java.srcDir("${rootProject.projectDir}/common/src/test/java")

dependencies {
    testImplementation(platform("org.junit:junit-bom:6.1.3"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    // The denial/state contract tests compare NeroLogistics' mirrors against Nerospace's enums by name.
    if (nerospaceVersion.isNotEmpty()) {
        testImplementation("za.co.neroland.nerospace:nerospace-neoforge-$spaceApiMc:$nerospaceVersion")
    }
}

tasks.named<Test>("test") {
    useJUnitPlatform()
    // Minecraft 1.20.2's registries refuse to initialise without a game bootstrap, which these plain-JVM tests
    // do not run. The suites that build registry keys run on every other cell.
    if (mc == "1.20.2") {
        filter {
            excludeTestsMatching("za.co.neroland.nerologistics.link.LogisticsMapParityTest")
            excludeTestsMatching("za.co.neroland.nerologistics.map.NeroLogisticsMapLayersTest")
            excludeTestsMatching("za.co.neroland.nerologistics.storage.LegacyStorageCellTest")
        }
    }
}

dependencies {
    // Sentry SDK embedded via NeoForge JarJar so players need no extra download (JarJar dedupes if
    // another mod also ships Sentry). Adds it to the compile classpath AND the mod jar.
    "jarJar"(implementation("io.sentry:sentry:8.64.0")!!)

    // Neroland Core — REQUIRED shared foundation; loads BEFORE NeroLogistics (see the mods.toml
    // dependency). Resolved from mavenLocal()/GitHub Packages (nerolandcore-neoforge-<mc>).
    implementation("za.co.neroland.nerolandcore:nerolandcore-neoforge-$mc:$nerolandcoreVersion")

    // JEI (optional recipe-viewer compat; the compat/jei plugin loads only when JEI is present). The API
    // is compile-time; the full NeoForge artifact is runtime-only (dev/test) so it is never published as a
    // hard dependency. Per-MC-version via jei_version_<mc> (BlameJared maven, inherited from the root).
    if (jeiVersion != null) {
        compileOnly("mezz.jei:jei-$mc-common-api:$jeiVersion")
        compileOnly("mezz.jei:jei-$mc-neoforge-api:$jeiVersion")
        runtimeOnly("mezz.jei:jei-$mc-neoforge:$jeiVersion")
    }

    // EMI (optional recipe-viewer compat). EMI ships one jar per loader with its API inside, so compile
    // against the whole jar; it is never published as a dependency. The dev client loads it only with
    // -PwithEmi, so default runs keep the plain JEI setup.
    if (emiFile != null) {
        compileOnly("curse.maven:emi-unofficial-port-unstable-1544558:$emiFile")
        if (project.hasProperty("withEmi")) {
            runtimeOnly("curse.maven:emi-unofficial-port-unstable-1544558:$emiFile")
        }
    }

    // Nerospace — OPTIONAL rocket-cargo routing (za.co.neroland.nerospace.api.route, 1.3.0+). Compile-time
    // only: the shipped jar never requires it, and the only classes that touch it live in
    // compat/nerospace, reached behind NerospaceCompat's isModLoaded guard. Resolved like Core (mavenLocal
    // first, then Nerospace's GitHub Packages feed). Dev clients load Nerospace only with -PwithNerospace,
    // so default runs keep exercising the stub route provider.
    if (nerospaceVersion.isNotEmpty()) {
        compileOnly("za.co.neroland.nerospace:nerospace-neoforge-$spaceApiMc:$nerospaceVersion")
        if (project.hasProperty("withNerospace")) {
            runtimeOnly("za.co.neroland.nerospace:nerospace-neoforge-$mc:$nerospaceVersion")
        }
    }

    // NeroEconomy — OPTIONAL freight fee. Compile-time only: never bundled, never required; the only classes
    // that touch it live in compat/neroeconomy, reached behind an isModLoaded("neroeconomy") guard.
    compileOnly("za.co.neroland.neroeconomy:neroeconomy-neoforge-$economyApiMc:${rootProp("neroeconomy_version")}")
}

// Expand neoforge.mods.toml from src/main/templates into a generated resources dir
// (same pattern as the repo-root build). The template is NOT under src/main/resources,
// so the IDE never copies a RAW (token-laden) mods.toml into bin/main;
// neoForge.ideSyncTask runs this on IDE sync so bin/main gets the EXPANDED manifest
// and Run & Debug works — values stay dynamic (from gradle.properties).
val generateModMetadata = tasks.register<ProcessResources>("generateModMetadata") {
    // NeoForge 26.2 deprecated the `logoFile` property in favour of `bannerFile` (wide banner) and
    // `iconFile` (square icon); 26.2+ shows a dev-only warning screen for any mod still using it, while
    // 26.1.2's FML only understands `logoFile`. Our logo is a square 256x256 PNG, so emit `iconFile` on
    // 26.2+ and keep `logoFile` on 26.1.2 — one template, correct metadata on every cell, no warning.
    val mcParts = mc.split('.').filter { it.isNotEmpty() }.map { it.toInt() }
    val squareIconKey = mcParts[0] > 26 || (mcParts[0] == 26 && (mcParts.size < 2 || mcParts[1] >= 2))
    val modLogoEntry = (if (squareIconKey) "iconFile" else "logoFile") + " = \"nerologistics_logo.png\""

    val props = mapOf(
        "mod_id" to rootProp("mod_id"),
        "mod_version" to rootProp("mod_version"),
        "mod_name" to rootProp("mod_name"),
        "mod_authors" to rootProp("mod_authors"),
        "mod_license" to rootProp("mod_license"),
        "mod_logo_entry" to modLogoEntry,
        "minecraft_version_range" to (if (mcCeiling != null) "[$mcFloor,$mcCeiling)" else "[$mc,)"),
        // Floor the required Core version at what we compile against so Forge refuses to
        // load against a Core too old to have the APIs it references, instead of crashing
        // at registration.
        "nerolandcore_version_range" to "[$nerolandcoreVersion,2.0)",
        // Optional, but a Nerospace older than the route API must not load alongside this build.
        "nerospace_version_range" to "[$nerospaceVersion,3.0)",
    )
    val legacyMixins = stonecutter.eval(mc, "<1.20.4")
    inputs.property("legacyMixins", legacyMixins)
    inputs.properties(props)
    expand(props)
    from("$branchDir/src/main/templates")
    if (stonecutter.eval(mc, "<1.20.5")) {
        filesMatching("META-INF/neoforge.mods.toml") {
            name = "mods.toml"
            filter { line: String ->
                // NeoForge before 20.4 has no [[mixins]] table; the jar manifest declares the config instead.
                if (legacyMixins && line in listOf("[[mixins]]", "config = \"nerologistics-common.mixins.json\"")) ""
                else line.replace("type = \"required\"", "mandatory = true")
                        .replace("type = \"optional\"", "mandatory = false")
            }
        }
    }
    into(layout.buildDirectory.dir("generated/sources/modMetadata"))
}
sourceSets.main.get().resources.srcDir(generateModMetadata)

if (stonecutter.eval(mc, "<1.20.4")) {
    tasks.named<Jar>("jar") {
        manifest.attributes(mapOf("MixinConfigs" to "nerologistics-common.mixins.json"))
    }
}

// These NeoForge POMs (20.2, 20.3, 20.5) predate the ModDevGradle variants. The original userdev jar supplies
// the game patches and the original POM supplies dependencies for the compile and test classpaths.
if (mc in listOf("1.20.2", "1.20.3", "1.20.5")) {
    val legacyNeoVersion = neoVersion!!
    dependencies.components.withModule("net.neoforged:neoforge") {
        val details = this
        if (details.id.version == legacyNeoVersion) {
            details.withVariant("sources") {
                withDependencies { clear() }
            }
            details.addVariant("legacyModDevBundle") {
                withCapabilities { addCapability("net.neoforged", "neoforge-moddev-bundle", legacyNeoVersion) }
                withFiles { addFile("neoforge-$legacyNeoVersion-userdev.jar") }
            }
            listOf("compile", "runtime").forEach { pomVariant ->
                details.addVariant("legacyModDev-$pomVariant", pomVariant) {
                    withCapabilities {
                        removeCapability("net.neoforged", "neoforge")
                        addCapability("net.neoforged", "neoforge-dependencies", legacyNeoVersion)
                    }
                    withFiles { removeAllFiles() }
                }
            }
        }
    }
}

neoForge {
    // setVersion (NOT `version =`, which would set the Gradle project's version in Kotlin).
    setVersion(neoVersion)
    ideSyncTask(generateModMetadata)

    // The tests touch Minecraft-typed classes' signatures, so the test source set gets the same
    // de-obfuscated Minecraft classes the main source set compiles against.
    addModdingDependenciesTo(sourceSets.test.get())

    val at = rootProject.file("common/src/main/resources/META-INF/accesstransformer.cfg")
    if (at.exists()) {
        accessTransformers.from(at.absolutePath)
    }

    runs {
        register("client") {
            client()
            gameDirectory.set(file("runs/client"))
        }
        register("server") {
            server()
            gameDirectory.set(file("runs/server"))
        }

        // Stop ModDevGradle from (re)generating absolute, machine-specific
        // "neoforge - Client/Server" entries into multiloader/.vscode/launch.json
        // on every Gradle/IDE sync. The committed relative configs
        // (${workspaceFolder} + preLaunchTask) are the source of truth.
        // Mirrors the root build's runs.configureEach { disableIdeRun() }.
        configureEach {
            disableIdeRun()
            // ModDevGradle run tasks IGNORE Gradle's `--debug-jvm` (unlike Fabric Loom), so VS Code
            // can't attach. Opt-in JDWP agent instead: the 'ML: Debug NeoForge ...' tasks pass
            // `-PnerologisticsDebug`, which makes the game JVM suspend listening on :5005 so the matching
            // 'Debug: NeoForge ...' attach config can connect. No effect on normal runs/builds.
            if (project.hasProperty("nerologisticsDebug")) {
                jvmArguments.add("-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=*:5005")
            }
        }
    }

    mods {
        register(rootProp("mod_id")) {
            sourceSet(sourceSets.main.get())
        }
    }
}

// ecjCheck: run the Eclipse compiler (the SAME analyzer VS Code's Java extension uses) over the shared
// common + neoforge main sources, with the repo-root tools/ecj.prefs mirroring the IDE's diagnostic
// settings. Surfaces Problems-panel diagnostics (null analysis, unused members, unnecessary
// suppressions, ...) from the command line / gradle MCP. Warnings are reported in the log; the task only
// FAILS on real errors. The NeoForge module is analysed because its compile classpath resolves the full
// vanilla + NeoForge API (common alone is raw vanilla and won't resolve loader-facing references), and
// its main sourceSet already includes the common sources (srcDir above). Mirrors the repo-root ecjCheck.
val ecj by configurations.creating
dependencies {
    ecj("org.eclipse.jdt:ecj:+")
}
tasks.register<JavaExec>("ecjCheck") {
    group = "verification"
    description = "Run the Eclipse (IDE) analyzer over common + neoforge main sources and report its diagnostics."
    notCompatibleWithConfigurationCache("assembles the analysis classpath at execution time")
    dependsOn(tasks.named("compileJava"))
    classpath = ecj
    mainClass = "org.eclipse.jdt.internal.compiler.batch.Main"
    val exec = this
    doFirst {
        val main = sourceSets.main.get()
        val analysisCp = (main.compileClasspath.files + main.output.files)
                .filter { it.exists() }
                .joinToString(File.pathSeparator)
        val srcDirs = main.java.srcDirs.filter { it.exists() }.map { it.absolutePath }
        exec.args = listOf(
                "--release", "${project.extra["javaRelease"]}",
                "-proc:none",
                "-d", "none",
                "-properties", rootProject.file("tools/ecj.prefs").absolutePath,
                // No '-warn:' override — tools/ecj.prefs is the single source of truth for severities.
                // A CLI -warn:+token forces a category ON regardless of the prefs `ignore`, so the
                // framework-interop nullness categories would re-appear. nullanalysis=enabled in the
                // prefs already turns annotation-based analysis on for the genuine categories.
                "-annotationpath", "CLASSPATH",
                "-classpath", analysisCp,
        ) + srcDirs
    }
}
