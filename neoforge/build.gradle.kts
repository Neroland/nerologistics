import za.co.neroland.gradle.nerolandNode

// A NeoForge node (:neoforge:<mc>). The shared setup is za.co.neroland.neoforge; this adds what NeroLogistics needs.
plugins {
    id("za.co.neroland.neoforge")
}

val node = nerolandNode
val nerospaceVersion = rootProject.property("nerospace_version").toString()

// NeroEconomy (optional freight fee): compile-time only, reached behind an isModLoaded("neroeconomy") guard.
node.siblingCompileOnly("neroeconomy", rootProject.property("neroeconomy_version").toString())

// Nerospace (optional rocket-cargo routing): compile-time only, reached behind NerospaceCompat's isModLoaded guard.
// The denial/state contract tests compare NeroLogistics' mirrors against Nerospace's enums by name. Dev clients
// load Nerospace only with -PwithNerospace.
if (nerospaceVersion.isNotEmpty()) {
    node.siblingCompileOnly("nerospace", nerospaceVersion)
    dependencies {
        testImplementation(node.siblingNotation("nerospace", nerospaceVersion))
        if (project.hasProperty("withNerospace")) {
            runtimeOnly("za.co.neroland.nerospace:nerospace-neoforge-${node.mc}:$nerospaceVersion")
        }
    }
}

if (node.mc == "1.20.2") {
    // Minecraft 1.20.2's registries refuse to initialise without a game bootstrap, which these plain-JVM tests
    // do not run. The suites that build registry keys run on every other cell.
    tasks.named<Test>("test") {
        filter {
            excludeTestsMatching("za.co.neroland.nerologistics.link.LogisticsMapParityTest")
            excludeTestsMatching("za.co.neroland.nerologistics.link.LegacyTrackedHaulTest")
            excludeTestsMatching("za.co.neroland.nerologistics.map.NeroLogisticsMapLayersTest")
            excludeTestsMatching("za.co.neroland.nerologistics.storage.LegacyStorageCellTest")
        }
    }
}
