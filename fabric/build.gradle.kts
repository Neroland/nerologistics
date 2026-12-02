import za.co.neroland.gradle.nerolandNode

// A Fabric node (:fabric:<mc>). The shared setup is za.co.neroland.fabric; this adds what NeroLogistics needs.
plugins {
    id("za.co.neroland.fabric")
}

val node = nerolandNode
val nerospaceVersion = rootProject.property("nerospace_version").toString()

// NeroEconomy (optional freight fee): compile-time only, reached behind an isModLoaded("neroeconomy") guard.
node.siblingCompileOnly("neroeconomy", rootProject.property("neroeconomy_version").toString())

// Nerospace (optional rocket-cargo routing): compile-time only. Dev clients load it only with -PwithNerospace.
if (nerospaceVersion.isNotEmpty()) {
    node.siblingCompileOnly("nerospace", nerospaceVersion)
    if (project.hasProperty("withNerospace")) {
        dependencies.add(if (node.obfuscated) "modRuntimeOnly" else "runtimeOnly",
                "za.co.neroland.nerospace:nerospace-fabric-${node.mc}:$nerospaceVersion")
    }
}
