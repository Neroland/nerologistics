import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import java.io.File

// Stonecutter controller: the root project's build script (Stonecutter repoints rootProject.buildFileName here).
// The shared node configuration (Java release per line, repositories, common/ processing, resource overlays, 1.20.x
// resource shapes, Eclipse projects, syncModels/genAssets) is za.co.neroland.controller; this file holds what
// NeroLogistics does differently: its own rename list and the legacy recipe rewrite (with the pre-1.21 auto-crafter).
plugins {
    id("za.co.neroland.controller")
}

// The version checked out in the IDE / used by a plain `build`. Switch with the generated
// `stonecutterSwitchTo<v>` tasks (or the IDE button). A string LITERAL: Stonecutter rewrites it in place on switch.
stonecutter active "26.4.1"

val nerospaceVersion = rootProject.property("nerospace_version").toString()

neroland {
    dependsOnCore = true
    siblings("nerospace", "neroeconomy")
    // NeoForge mods.toml uses `mandatory` below 1.20.5.
    legacyDependencyBelow = "1.20.5"
    forgeJarJarMetadataSplit = false
    fabricLegacyAccessWidener = { "legacy.accesswidener" }
    // The recipe rewrite below also swaps the auto-crafter for a dropper before 1.21.
    legacyRecipes { enabled = false }
    // No loot table uses match_tool, so the 1.20.x loot rewrite is off (it would only re-format the files).
    legacyLootMatchTool = false
    // Optional Nerospace floor: an older Nerospace without the route API must not load alongside this build.
    metadataTokens["nerospace_version"] = nerospaceVersion
    metadataTokens["nerospace_version_range"] = "[$nerospaceVersion,3.0)"

    // Mechanical renames for older lines, in this mod's own order (Neroland Core's baseline is interleaved below).
    coreRenames = false
    rename("1.20.5", """\bprotected ([\w.]+ (?:getRenderShape|getShape|rotate|mirror|neighborChanged|isSignalSource|getSignal|getDirectSignal|hasAnalogOutputSignal|getAnalogOutputSignal|onRemove|updateShape|attack|onProjectileHit|tick|entityInside)\()""", "public \$1")
    rename("1.20.5", """\bgetAnalogOutputSignal\(BlockState state, Level level,""", "getAnalogOutputSignal(BlockState state, net.minecraft.world.level.Level level,")
    rename("1.20.5", """\bprotected (\S+ (?:onPlace|canSurvive|getFluidState)\()""", "public \$1")
    rename("1.20.5", """\bprotected InteractionResult useWithoutItem\(BlockState state, Level level, BlockPos pos, Player player,\s*BlockHitResult hit\)""", "public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, net.minecraft.world.InteractionHand hand, BlockHitResult hit)")
    rename("1.20.5", """ItemStack\.OPTIONAL_STREAM_CODEC\.encode\(buf, ([^;]+)\)""", "buf.writeItem(\$1)")
    rename("1.20.5", """ItemStack\.OPTIONAL_STREAM_CODEC\.decode\(buf\)""", "buf.readItem()")
    rename("1.20.2", """mouseScrolled\(double mouseX, double mouseY, double scrollX, double scrollY\)""", "mouseScrolled(double mouseX, double mouseY, double scrollY)")
    rename("1.20.2", """super\.mouseScrolled\(mouseX, mouseY, scrollX, scrollY\)""", "super.mouseScrolled(mouseX, mouseY, scrollY)")
    rename("1.20.5", """Item\.TooltipContext context""", "@org.jetbrains.annotations.Nullable net.minecraft.world.level.Level context")
    rename("1.20.5", """ItemStack\.OPTIONAL_CODEC""", "ItemStack.CODEC")
    rename("1.20.5", """\bItemStack\.isSameItemSameComponents\(""", "ItemStack.isSameItemSameTags(")
    rename("1.20.5", """ItemStack\.hashItemAndComponents\(prototype\)""", "java.util.Objects.hash(prototype.getItem(), prototype.getTag())")
    rename("1.20.5", """(\w+)\.limitSize\(([^;]+)\);""", "\$1.setCount(Math.min(\$1.getCount(), \$2));")
    rename("1.20.5", """(Type<(\w+)> TYPE = new Type<>\(\s*(?:id|Identifier\.fromNamespaceAndPath)\([^;]+?\))\);""", "\$1, \$2.class);")
    rename("1.20.5", """(ValueInput|ValueOutput)\.of\(tag, this\.registryAccess\(\)\)""", "\$1.of(tag, null)")
    rename("1.20.5", """void saveAdditional\(((?:net\.minecraft\.nbt\.)?CompoundTag \w+), (?:net\.minecraft\.core\.)?HolderLookup\.Provider registries\)""", "void saveAdditional(\$1)")
    rename("1.20.5", """protected void loadAdditional\(((?:net\.minecraft\.nbt\.)?CompoundTag \w+), (?:net\.minecraft\.core\.)?HolderLookup\.Provider registries\)""", "public void load(\$1)")
    rename("1.20.5", """super\.saveAdditional\((\w+), registries\)""", "super.saveAdditional(\$1)")
    rename("1.20.5", """super\.loadAdditional\((\w+), registries\)""", "super.load(\$1)")
    rename("1.20.5", """(ValueInput|ValueOutput)\.of\((\w+), registries\)""", "\$1.of(\$2, null)")
    rename("1.20.5", """CompoundTag getUpdateTag\(HolderLookup\.Provider registries\)""", "CompoundTag getUpdateTag()")
    rename("1.20.5", """super\.getUpdateTag\(registries\)""", "super.getUpdateTag()")
    rename("1.20.3", """\breturn super\.playerWillDestroy\(""", "super.playerWillDestroy(")
    rename("1.20.3", """\bBlockState playerWillDestroy\(""", "void playerWillDestroy(")
    rename("1.20.5", """Value(Input|Output)\.of\((tag|nbt), registries\)""", "Value\$1.of(\$2, null)")
    rename("1.20.5", """\b\w+\.createSerializationContext\(NbtOps\.INSTANCE\)""", "NbtOps.INSTANCE")
    rename("1.20.5", """\.getOrThrow\(\)""", ".result().orElseThrow()")
    rename("1.20.5", """import net\.minecraft\.network\.RegistryFriendlyByteBuf;""", "import net.minecraft.network.FriendlyByteBuf;")
    rename("1.20.5", """\bRegistryFriendlyByteBuf\b""", "FriendlyByteBuf")
    rename("1.20.5", """import net\.minecraft\.network\.codec\.StreamCodec;""", "import za.co.neroland.nerolandcore.network.legacy.LegacyStreamCodec;")
    rename("1.20.5", """\bStreamCodec\b""", "LegacyStreamCodec")
    rename("1.20.5", """import net\.minecraft\.network\.protocol\.common\.custom\.CustomPacketPayload;""", "import za.co.neroland.nerolandcore.network.legacy.LegacyPayload;")
    rename("1.20.5", """(?<![.\w])CustomPacketPayload\b""", "LegacyPayload")
    // 1.21.11 renamed ResourceLocation -> Identifier and ResourceKey.location() -> identifier().
    rename("1.21.11", """\bIdentifier\b""", "ResourceLocation")
    rename("1.21.11", """\.identifier\(\)""", ".location()")
    rename("1.21", """\b((?:net\.minecraft\.resources\.)?ResourceLocation)\s*\.(?:fromNamespaceAndPath|parse|withDefaultNamespace)\(""", "new \$1(")
    // 26.1 renamed GuiGraphics -> GuiGraphicsExtractor and its drawString(..) -> text(..). The text()
    // rename is keyed on the receiver names this codebase uses for the graphics object (g / graphics).
    rename("26.1", """\bGuiGraphicsExtractor\b""", "GuiGraphics")
    // 1.21.1-1.21.4 have no SavedDataType and an abstract NBT SavedData.save(..). Core ships look-alikes
    // in data.compat; stores are declared through data.SavedDataCompat, so only these two lines differ.
    rename("1.21.5", """import net\.minecraft\.world\.level\.saveddata\.SavedDataType;""", "import za.co.neroland.nerolandcore.data.compat.SavedDataType;")
    rename("1.21.5", """(\bclass\s+\w+\s+)extends\s+SavedData\b""", "\$1extends za.co.neroland.nerolandcore.data.compat.CodecSavedData")
    rename("26.1", """\b(g|graphics|guiGraphics)\.text\(""", "\$1.drawString(")
    // 1.21.2 renamed Registry.get(ResourceLocation|ResourceKey) -> getValue(..) (same arguments, same result).
    // Keyed on BuiltInRegistries receivers so Map.Entry/BlockState getValue(..) calls are left alone.
    rename("1.21.2", """\b(BuiltInRegistries\.[A-Z_]+)\.getValue\(""", "\$1.get(")
    // 1.21.1-1.21.5 have no ValueInput/ValueOutput (block entities load/save a CompoundTag + registry
    // lookup). Core ships look-alikes in data.compat; the save/load overrides themselves are //? blocks.
    rename("1.21.6", """import net\.minecraft\.world\.level\.storage\.ValueInput;""", "import za.co.neroland.nerolandcore.data.compat.ValueInput;")
    rename("1.21.6", """import net\.minecraft\.world\.level\.storage\.ValueOutput;""", "import za.co.neroland.nerolandcore.data.compat.ValueOutput;")
    // Loader APIs renamed for 26.1: Fabric Transfer's ContainerStorage was InventoryStorage, the payload
    // registries were playS2C/playC2S; Forge's ModList was an instance (ModList.get()).
    rename("26.1", """\bContainerStorage\b""", "InventoryStorage")
    rename("26.1", """PayloadTypeRegistry\.clientboundPlay\(\)""", "PayloadTypeRegistry.playS2C()")
    rename("26.1", """PayloadTypeRegistry\.serverboundPlay\(\)""", "PayloadTypeRegistry.playC2S()")
    rename("26.1", """\bModList\.(getMods|isLoaded|getModContainerById)\(""", "ModList.get().\$1(")
    // --- NeroLogistics additions (pure renames; same rules as above) ---
    // 1.21.2 made blocks/items carry their registry key in their Properties (mandatory .setId(key)), and a
    // block item's description prefix an explicit opt-in; before it neither call exists and both are implied.
    rename("1.21.2", """\.setId\(key\)""", "")
    rename("1.21.2", """\.useBlockDescriptionPrefix\(\)""", "")
    // Entity renderers: 26.1 moved CameraRenderState into state.level; 1.21.11 moved RenderType into
    // rendertype (same class).
    rename("26.1", """import net\.minecraft\.client\.renderer\.state\.level\.CameraRenderState;""", "import net.minecraft.client.renderer.state.CameraRenderState;")
    rename("1.21.11", """import net\.minecraft\.client\.renderer\.rendertype\.RenderType;""", "import net.minecraft.client.renderer.RenderType;")
    // GUI: 26.1 renamed the container-screen label hook and the GuiGraphics draw calls this codebase makes
    // on its `extractor` receiver (same arguments). The other extract* hooks are //? blocks in the screens.
    rename("26.1", """\bextractLabels\(""", "renderLabels(")
    rename("26.1", """\bextractor\.text\(""", "extractor.drawString(")
    rename("26.1", """\bextractor\.centeredText\(""", "extractor.drawCenteredString(")
    rename("26.1", """\bextractor\.item\(""", "extractor.renderItem(")
    rename("26.1", """\bextractor\.itemDecorations\(""", "extractor.renderItemDecorations(")
    // 1.21.6 deferred tooltips to the end of the frame; before it they are drawn on the spot.
    rename("1.21.6", """\bextractor\.setComponentTooltipForNextFrame\(""", "extractor.renderComponentTooltip(")
    // Before 1.21.9 screens get raw click/key input; the screens wrap it in same-shaped records.
    rename("1.21.9", """\bnet\.minecraft\.client\.input\.(MouseButtonEvent|KeyEvent)\b""", "za.co.neroland.nerologistics.client.compat.\$1")
    // 1.21.2 moved the server's recipe manager behind Level.recipeAccess() (same object, same queries).
    rename("1.21.2", """\.recipeAccess\(\)""", ".getRecipeManager()")
    // 26.1 renamed the container click kind ClickType -> ContainerInput (same constants).
    rename("26.1", """\bContainerInput\b""", "ClickType")
    // 1.21.9 renamed BlockBehaviour.Properties.noCollission() -> noCollision().
    rename("1.21.9", """\.noCollision\(\)""", ".noCollission()")
    // 1.21.5 added vanilla's InterpolationHandler; older lines use this mod's look-alike.
    rename("1.21.5", """import net\.minecraft\.world\.entity\.InterpolationHandler;""", "import za.co.neroland.nerologistics.compat.mc.InterpolationHandler;")
    // 1.21.11 renamed FriendlyByteBuf's (read|write)ResourceLocation to (read|write)Identifier.
    rename("1.21.11", """\.writeIdentifier\(""", ".writeResourceLocation(")
    rename("1.21.11", """\.readIdentifier\(\)""", ".readResourceLocation()")
}

subprojects {
    val isNode = parent?.parent != null
    if (!isNode) {
        return@subprojects
    }
    // Before 1.21.2 recipes use the object ingredient form (and before 1.20.5 the old result form).
    afterEvaluate {
        val node = this
        val nodeMc = node.name
        val sc = node.extensions.getByType<dev.kikugie.stonecutter.build.StonecutterBuildExtension>()
        if (!sc.eval(nodeMc, "<1.21.2")) {
            return@afterEvaluate
        }
        val base = rootProject.file("common/src/main/resources").canonicalFile
        val outDir = node.file("build/generated/legacy-recipes")
        val legacyCrafter = sc.eval(nodeMc, "<1.21")
        val legacyResult = sc.eval(nodeMc, "<1.20.5")
        val legacyRecipes = node.tasks.register("legacyRecipes") {
            group = "stonecutter"
            description = "Rewrites short-form recipe ingredients to the pre-1.21.2 object form."
            inputs.dir(base)
            outputs.dir(outDir)
            doLast {
                node.delete(outDir)
                writeLegacyRecipes(base, outDir, legacyCrafter, legacyResult)
            }
        }
        node.the<SourceSetContainer>()["main"].resources.srcDir(node.files(outDir).builtBy(legacyRecipes))
        node.tasks.named<ProcessResources>("processResources") {
            duplicatesStrategy = DuplicatesStrategy.INCLUDE
        }
    }
}

@Suppress("UNCHECKED_CAST")
fun jsonMap(v: Any?): MutableMap<String, Any?> = v as MutableMap<String, Any?>

fun relPath(root: File, f: File): String = root.toPath().relativize(f.toPath()).toString().replace('\\', '/')

fun writePrettyJson(dst: File, value: Any?) {
    dst.parentFile.mkdirs()
    dst.writeText(JsonOutput.prettyPrint(JsonOutput.toJson(value)), Charsets.UTF_8)
}

/** Short-form recipe ingredients -> the pre-1.21.2 object form; pre-1.21 auto-crafter; pre-1.20.5 results. */
fun writeLegacyRecipes(base: File, outDir: File, legacyCrafter: Boolean, legacyResult: Boolean) {
    val slurper = JsonSlurper()
    fun conv(v: Any?): Any? {
        if (v is String) {
            return if (v.startsWith("#")) linkedMapOf("tag" to v.substring(1)) else linkedMapOf("item" to v)
        }
        return if (v is List<*>) v.map { conv(it) } else v
    }
    val recipePath = Regex("""data/[^/]+/recipe/.+\.json""")
    base.walkTopDown().filter { it.isFile }.forEach { f ->
        val rel = relPath(base, f)
        val autoCrafterAdvancement = rel == "data/nerologistics/advancement/recipes/misc/auto_crafter.json"
        if (!recipePath.matches(rel) && !(legacyCrafter && autoCrafterAdvancement)) {
            return@forEach
        }
        val json = jsonMap(slurper.parse(f))
        if (legacyCrafter && rel == "data/nerologistics/recipe/auto_crafter.json") {
            jsonMap(json["key"])["T"] = "minecraft:dropper"
        } else if (legacyCrafter && autoCrafterAdvancement) {
            val conditions = jsonMap(jsonMap(jsonMap(json["criteria"])["has_ingredient"])["conditions"])
            val items = jsonMap((conditions["items"] as List<*>)[0])
            items["items"] = (items["items"] as List<*>).map { if (it == "minecraft:crafter") "minecraft:dropper" else it }
        }
        val convRecipe = { r: MutableMap<String, Any?> ->
            val key = r["key"]
            if (key is Map<*, *>) {
                r["key"] = jsonMap(key).mapValuesTo(LinkedHashMap()) { conv(it.value) }
            }
            val ingredients = r["ingredients"]
            if (ingredients is List<*>) {
                r["ingredients"] = ingredients.map { conv(it) }
            }
            listOf("ingredient", "template", "base", "addition").forEach { k ->
                if (r[k] != null) {
                    r[k] = conv(r[k])
                }
            }
        }
        convRecipe(json)
        val result = json["result"]
        if (legacyResult && result is Map<*, *> && result["id"] != null) {
            if (json["type"] in listOf<Any?>("minecraft:smelting", "minecraft:blasting", "minecraft:smoking", "minecraft:campfire_cooking")) {
                json["result"] = result["id"]
            } else {
                val r = jsonMap(result)
                r["item"] = r.remove("id")
            }
        }
        writePrettyJson(File(outDir, rel), json)
    }
}

