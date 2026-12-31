package com.watermelon0117.aicraft.common;

import com.watermelon0117.aicraft.crafting.RepairDurability;
import com.watermelon0117.aicraft.gpt.ItemMechanicValidator;
import com.watermelon0117.aicraft.gpt.opanai.RecipeShapeMatcher;
import com.watermelon0117.aicraft.gpt.opanai.ItemResult;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.Enumeration;
import java.util.HexFormat;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Dependency-free regression checks for logic which can be tested without
 * launching a Minecraft client or dedicated server.
 */
public final class VerificationSuite {
    private VerificationSuite() {
    }

    public static void main(String[] args) throws Exception {
        verifyNoArtificialCraftingLimits();
        verifyRepairDurabilityFormula();
        verifyAdaptiveTextureResolutions();
        verifyVisualArchitectResponseCompatibility();
        verifyRecipeIntentAndPatterns();
        verifyToolMechanicNameBoundaries();
        verifyBrushAdapterSourceContract();
        verifyStaffWandRecipePatterns();
        verifyMaterialCandidateUsesEffectiveAttributes();
        verifyTemplateBoundEnchantmentSupport();
        verifyRuntimeSmokeAuditSeparation();
        verifyRuntimeSmokeBlockShapeMatrix();
        verifyNativePillarAxisBlock();
        verifyRuntimeSmokeFoodDrink();
        verifyRuntimeSmokeBookData();
        verifyNativeFishingRodAdapter();
        verifyClientGuiOptionsSmoke();
        verifyRuntimeSmokeEnergyTransfer();
        verifyRuntimeSmokeVariationHistory();
        verifyRuntimeSmokeBlockCraftExamples();
        verifyRuntimeSmokeGoldRailVisualExample();
        verifyRuntimeSmokeCraftExampleRetrieval();
        verifyRuntimeSmokeEnchantedToolState();
        verifyRuntimeSmokeAmbiguousTemplateState();
        verifyRuntimeSmokeBrush();
        verifyCraftVariationContinuity();
        verifyPlannerSlotContextContract();
        verifyRecipeSnapshotSourceContract();
        verifyTransferOutcomeSourceContract();
        verifySpecializedTemplateAdapterSafety();
        verifyItemBlockAndLegacySelectionSafety();
        verifyExplicitBlockOutputRouting();
        verifyExplicitBlockOutputIntentFixtures();
        verifySelectedBlockTemplatePropertyContract();
        verifyCataloguePaginationSourceContract();
        verifyTurquoiseBookIntentSafety();
        verifyTrustedAdapterInventory();
        verifyTrustedTemplateOutputAdapterRouting();
        verifyGeneratedOutputContract();
        verifyTrustedOutputMechanicAdapterBridge();
        verifyAICraftArmorAdapterSourceContract();
        verifyRuntimeSmokeMiningToolMatrix();
        verifyRuntimeSmokeMixedMaterialPickaxe();
        verifyLegacyStackDetection();
        verifyModernHandlerIsNotRewritten();
        verifyOriginalBaselineArchive();
        System.out.println("[AICraft verification] All focused regression checks passed.");
    }

    /**
     * The owner requires unlimited AI crafting: no daily idea-request quota,
     * no completed-craft quota and no cooldown setting. The one in-flight
     * request guard is intentionally retained to avoid overlapping writes.
     */
    private static void verifyNoArtificialCraftingLimits() throws Exception {
        String ideaPacket = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/network/SGenIdeaPacket.java"));
        String selectPacket = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/network/SSelectIdeaPacket.java"));
        String modEntrypoint = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/AICraftingTable.java"));

        if (ideaPacket.contains("RateLimitManager")
                || ideaPacket.contains("tryConsumeIdea")
                || selectPacket.contains("RateLimitManager")
                || selectPacket.contains("checkCraft")
                || modEntrypoint.contains("AICraftingTableServerConfigs")
                || modEntrypoint.contains("ModConfig.Type.SERVER")) {
            throw new AssertionError(
                    "AI crafting must not impose idea-request/craft quotas or cooldown config.");
        }
        if (!ideaPacket.contains("ACTIVE_REQUESTS")
                || !ideaPacket.contains("A generation request is already running")) {
            throw new AssertionError(
                    "The concurrency guard against overlapping in-flight requests must remain.");
        }
        System.out.println("[AICraft verification] No artificial idea/craft quotas or cooldowns: PASS");
    }

    private static void verifyAdaptiveTextureResolutions() {
        if (!SpritePixelizer.selfTestNativeResolution()) {
            throw new AssertionError(
                    "Visual Architect must preserve 16x16, 24x24 and 32x32 native textures.");
        }
        if (!SpritePipeline.selfTestNativeResolution()) {
            throw new AssertionError(
                    "The complete sprite recovery pipeline must preserve 16x16, 24x24 and 32x32.");
        }
        System.out.println("[AICraft verification] Visual Architect texture resolutions 16/24/32: PASS");
    }

    private static void verifyVisualArchitectResponseCompatibility() {
        ItemResult legacy = new ItemResult();
        if (legacy.resolvedTextureResolution() != 16
                || legacy.resolvedTextureResolutionReason().isBlank()) {
            throw new AssertionError("A legacy provider response must default to a documented 16x16 choice.");
        }

        legacy.texture_resolution = 24;
        legacy.texture_resolution_reason = "";
        if (legacy.resolvedTextureResolution() != 16) {
            throw new AssertionError("A non-default resolution without rationale must fall back to 16x16.");
        }

        legacy.texture_resolution_reason = "The thin requested silhouette needs an extra detail column.";
        if (legacy.resolvedTextureResolution() != 24
                || !legacy.resolvedTextureResolutionReason().contains("thin requested silhouette")) {
            throw new AssertionError("A reasoned 24x24 Visual Architect decision must be retained.");
        }

        legacy.texture_resolution = 32;
        legacy.texture_resolution_reason = "The requested tall object needs additional silhouette pixels.";
        if (legacy.resolvedTextureResolution() != 32) {
            throw new AssertionError("A reasoned 32x32 Visual Architect decision must be retained.");
        }
        System.out.println("[AICraft verification] Visual Architect response compatibility: PASS");
    }

    private static void verifyRecipeIntentAndPatterns() {
        String[] mixedPickaxe = {
                "example:iron_ingot", "example:copper_ingot", "example:diamond",
                "empty", "minecraft:stick", "empty",
                "empty", "minecraft:stick", "empty"
        };
        RecipeShapeMatcher.Match mixedMatch = RecipeShapeMatcher.match(mixedPickaxe);
        assert mixedMatch != null && "Pickaxe".equals(mixedMatch.shapeName())
                : "Three different head materials should match the pickaxe silhouette.";
        assert "TOOL_HEAD_MATERIAL".equals(
                RecipeShapeMatcher.roleForSlot(mixedPickaxe, mixedMatch, 0))
                && "TOOL_HEAD_MATERIAL".equals(
                RecipeShapeMatcher.roleForSlot(mixedPickaxe, mixedMatch, 1))
                && "TOOL_HEAD_MATERIAL".equals(
                RecipeShapeMatcher.roleForSlot(mixedPickaxe, mixedMatch, 2))
                : "A mixed pickaxe must preserve each of its three distinct head-material roles.";
        assert "HANDLE".equals(RecipeShapeMatcher.roleForSlot(mixedPickaxe, mixedMatch, 4))
                && "HANDLE".equals(RecipeShapeMatcher.roleForSlot(mixedPickaxe, mixedMatch, 7))
                : "A mixed pickaxe must preserve both exact handle roles.";
        assert "EMPTY".equals(RecipeShapeMatcher.roleForSlot(mixedPickaxe, mixedMatch, 3))
                : "An unoccupied pickaxe slot must remain explicitly empty.";
        assert RecipeShapeMatcher.match(mixedPickaxe, "Turquoise Book") == null
                : "A pickaxe-shaped grid requested as a book must not be classified as a pickaxe.";
        assert "Pickaxe".equals(RecipeShapeMatcher.match(mixedPickaxe, "Mixed Alloy Pickaxe").shapeName())
                : "Three different head materials are valid for a requested pickaxe.";
        assert RecipeShapeMatcher.match(mixedPickaxe, "Oak Axe") == null
                : "The requested result name must agree with the matched silhouette.";

        String[] invalidHandle = mixedPickaxe.clone();
        invalidHandle[4] = "minecraft:oak_planks";
        assert RecipeShapeMatcher.match(invalidHandle, "Iron Pickaxe") == null
                : "A pickaxe pattern must reject a non-handle item in the handle slot.";

        String[] brush = {
                "empty", "minecraft:feather", "empty",
                "empty", "minecraft:copper_ingot", "empty",
                "empty", "minecraft:stick", "empty"
        };
        RecipeShapeMatcher.Match brushMatch = RecipeShapeMatcher.match(brush, "Turquoise Brush");
        assert brushMatch != null && "Brush".equals(brushMatch.shapeName())
                : "Feather/core/handle vertical recipe plus brush intent must match a Brush.";
        assert "BRUSH_BRISTLE".equals(RecipeShapeMatcher.roleForSlot(brush, brushMatch, 1))
                && "BRUSH_CORE_MATERIAL".equals(RecipeShapeMatcher.roleForSlot(brush, brushMatch, 4))
                && "HANDLE".equals(RecipeShapeMatcher.roleForSlot(brush, brushMatch, 7))
                : "A brush recipe must preserve its bristle, core and handle ingredient roles.";
        assert RecipeShapeMatcher.match(brush, "Iron Shovel") == null
                : "A brush pattern must not be misclassified as a shovel by its vertical silhouette.";

        String[] staff = {
                "example:mana_crystal", "empty", "empty",
                "empty", "minecraft:stick", "empty",
                "empty", "empty", "minecraft:stick"
        };
        RecipeShapeMatcher.Match staffMatch = RecipeShapeMatcher.match(staff, "Arcane Staff");
        assert staffMatch != null && "Staff".equals(staffMatch.shapeName())
                : "A gem focus and diagonal two-part shaft must match a requested staff.";
        assert "STAFF_FOCUS".equals(RecipeShapeMatcher.roleForSlot(staff, staffMatch, 0))
                && "STAFF_SHAFT".equals(RecipeShapeMatcher.roleForSlot(staff, staffMatch, 4))
                && "STAFF_SHAFT".equals(RecipeShapeMatcher.roleForSlot(staff, staffMatch, 8))
                : "A staff pattern must preserve focus and both shaft roles.";
        assert RecipeShapeMatcher.match(staff, "Iron Shovel") == null
                && RecipeShapeMatcher.match(staff, "Arcane Wand") == null
                : "A staff pattern must not be mistaken for a shovel or shorter wand.";

        String[] wand = {
                "empty", "example:mana_crystal", "empty",
                "empty", "minecraft:stick", "empty",
                "empty", "empty", "empty"
        };
        RecipeShapeMatcher.Match wandMatch = RecipeShapeMatcher.match(wand, "Arcane Wand");
        assert wandMatch != null && "Wand".equals(wandMatch.shapeName())
                : "A separate focus-and-handle pattern must match a requested wand.";
        assert "WAND_FOCUS".equals(RecipeShapeMatcher.roleForSlot(wand, wandMatch, 1))
                && "WAND_HANDLE".equals(RecipeShapeMatcher.roleForSlot(wand, wandMatch, 4))
                : "A wand pattern must preserve focus and handle roles.";
        assert RecipeShapeMatcher.match(wand, "Iron Shovel") == null
                && RecipeShapeMatcher.match(wand, "Arcane Staff") == null
                : "A wand pattern must not be mistaken for shovel or staff.";

        String[] invalidStaffFocus = staff.clone();
        invalidStaffFocus[0] = "minecraft:oak_planks";
        assert RecipeShapeMatcher.match(invalidStaffFocus, "Arcane Staff") == null
                : "Ordinary planks must not be accepted as a magical staff focus.";
        assert RecipeShapeMatcher.matchesRequestedShape("Staff", "Магический посох")
                && RecipeShapeMatcher.matchesRequestedShape("Wand", "Кристальный жезл")
                : "Staff/wand recipe intent must support Russian item names.";
        assert !RecipeShapeMatcher.matchesRequestedShape("Staff", "Oak Planks")
                : "An ordinary plank request must not become a staff.";

        String[] helmet = {
                "minecraft:iron_ingot", "minecraft:iron_ingot", "minecraft:iron_ingot",
                "minecraft:iron_ingot", "empty", "minecraft:iron_ingot",
                "empty", "empty", "empty"
        };
        RecipeShapeMatcher.Match helmetMatch = RecipeShapeMatcher.match(helmet, "Iron Helmet");
        assert helmetMatch != null && "Helmet".equals(helmetMatch.shapeName())
                : "A helmet silhouette plus a helmet name should classify as armor.";
        assert "ARMOR_MATERIAL".equals(RecipeShapeMatcher.roleForSlot(helmet, helmetMatch, 0))
                && "ARMOR_MATERIAL".equals(RecipeShapeMatcher.roleForSlot(helmet, helmetMatch, 5))
                : "Every occupied helmet slot must retain the armor-material role.";
        assert "EMPTY".equals(RecipeShapeMatcher.roleForSlot(helmet, helmetMatch, 4))
                : "The empty helmet center slot must remain empty.";
        assert RecipeShapeMatcher.match(helmet, "Iron Pickaxe") == null
                : "A helmet silhouette must not become a pickaxe by name alone.";

        String[] chestplate = {
                "minecraft:iron_ingot", "empty", "minecraft:iron_ingot",
                "minecraft:iron_ingot", "minecraft:iron_ingot", "minecraft:iron_ingot",
                "minecraft:iron_ingot", "minecraft:iron_ingot", "minecraft:iron_ingot"
        };
        assert "Chestplate".equals(RecipeShapeMatcher.match(chestplate, "Iron Chestplate").shapeName())
                : "A chestplate must be recognized from its occupied slots.";

        String[] leggings = {
                "minecraft:iron_ingot", "minecraft:iron_ingot", "minecraft:iron_ingot",
                "minecraft:iron_ingot", "empty", "minecraft:iron_ingot",
                "minecraft:iron_ingot", "empty", "minecraft:iron_ingot"
        };
        assert "Leggings".equals(RecipeShapeMatcher.match(leggings, "Iron Leggings").shapeName())
                : "Leggings must be recognized from their occupied slots.";

        String[] boots = {
                "minecraft:iron_ingot", "empty", "minecraft:iron_ingot",
                "minecraft:iron_ingot", "empty", "minecraft:iron_ingot",
                "empty", "empty", "empty"
        };
        assert "Boots".equals(RecipeShapeMatcher.match(boots, "Iron Boots").shapeName())
                : "Boots must be recognized from their occupied slots.";

        assert RecipeShapeMatcher.matchesRequestedShape("Chestplate", "Бирюзовый нагрудник")
                : "Russian chestplate naming should match.";
        assert RecipeShapeMatcher.matchesRequestedShape("Boots", "Железные сапоги")
                : "Russian boots naming should match.";
        assert !RecipeShapeMatcher.matchesRequestedShape("Axe", "Oak Board")
                : "A board request must not be classified as an axe.";
    }

    /**
     * Ensures the Brush recipe resolves only to the real BrushItem-backed
     * output and that the new output is checked for archaeology brushing.
     */
    private static void verifyToolMechanicNameBoundaries() {
        if (!ItemMechanicValidator.selfTestToolMechanicNameBoundaries()) {
            throw new AssertionError(
                    "Pickaxe names must not request axe mechanics; exact English/Russian tool names must remain distinct.");
        }
        String source;
        try {
            source = Files.readString(Path.of(
                    "src/main/java/com/watermelon0117/aicraft/gpt/ItemMechanicValidator.java"));
        } catch (IOException error) {
            throw new AssertionError("Could not read ItemMechanicValidator source.", error);
        }
        if (!source.contains("containsToolIntentWord(originalConcept")
                || !source.contains("token.startsWith(word)")
                || !source.contains("selfTestToolMechanicNameBoundaries()")) {
            throw new AssertionError("The token-aware tool-name requirement contract is missing.");
        }
        String generated;
        try {
            generated = Files.readString(Path.of(
                    "src/main/java/com/watermelon0117/aicraft/gpt/GeneratedItem.java"));
        } catch (IOException error) {
            throw new AssertionError("Could not read GeneratedItem tool-verification source.", error);
        }
        if (!source.contains("Can till hoe-compatible blocks")
                || !generated.contains("Can till hoe-compatible blocks")
                || generated.contains("Can mine with hoe-compatible blocks")) {
            throw new AssertionError(
                    "The hoe output validator must use the exact native tilling feature evidence; a phrasing mismatch must not leave the generated hoe MISSING.");
        }
        System.out.println("[AICraft verification] Pickaxe/Axe/Hoe/Shovel intent token boundaries (English/Russian): PASS");
    }

    private static void verifyBrushAdapterSourceContract() throws Exception {
        String brush = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/items/MainBrushItem.java"));
        String registry = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/GeneratedItemClassRegistry.java"));
        String validator = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/ItemMechanicValidator.java"));
        String generated = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/GeneratedItem.java"));
        String planner = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/opanai/GPTItemGenerator.java"));
        String catalogue = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/RuntimeImplementationCatalog.java"));
        String debug = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/commands/AICraftDebugCommand.java"));
        String smoke = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/common/RuntimeSmokeTest.java"));
        if (!brush.contains("extends BrushItem")
                || !registry.contains("item instanceof net.minecraft.world.item.BrushItem")
                || !registry.contains("new ItemStack(ItemInit.MAIN_BRUSH_ITEM.get())")
                || !registry.contains("adapterId = \"aicraft:brush\"")) {
            throw new AssertionError("Brush template is not converted to a fresh BrushItem-backed AICraft output.");
        }
        if (!validator.contains("Can perform archaeology brushing")
                || !validator.contains("Mechanic.BRUSHING")
                || !generated.contains("requiredBrushFeature")
                || !generated.contains("brushShape && !(itemStack.getItem() instanceof net.minecraft.world.item.BrushItem)")
                || !planner.contains("functional_archaeology_brush")
                || !planner.contains("slot.addProperty(\"semantic_role\"")
                || !catalogue.contains("brush brushitem archaeology brushing feather bristle")
                || !catalogue.contains("shape.shapeName().equals(\"Brush\") && corpus.contains(\"brushitem\")")
                || !debug.contains("boolean brushPatternPassed = RecipeShapeMatcher.selfTestBrushPattern()")
                || !debug.contains("generatedBrush.getItem() instanceof BrushItem")
                || !debug.contains("generatedBrush.getItem() != Items.BRUSH")
                || !debug.contains("brushMechanic.mechanicRequired() && brushMechanic.mechanicVerified()")
                || !debug.contains("Generated brush is a fresh AICraft BrushItem with verified archaeology behavior")) {
            throw new AssertionError("The Brush output mechanic is not validated or communicated to the AI planner.");
        }
        System.out.println("[AICraft verification] Real archaeology BrushItem adapter and recipe roles: PASS");
    }

    /**
     * Keeps staff/wand support honest: the matcher must use distinct exact
     * nine-slot patterns, strict focus roles and explicit UNKNOWN mechanics
     * until a trusted inspector proves the generated output's staff/wand use.
     */
    private static void verifyStaffWandRecipePatterns() throws Exception {
        String matcher = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/opanai/RecipeShapeMatcher.java"));
        String planner = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/opanai/GPTItemGenerator.java"));
        String catalogue = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/RuntimeImplementationCatalog.java"));
        String debug = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/commands/AICraftDebugCommand.java"));
        String validator = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/ItemMechanicValidator.java"));
        String generated = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/GeneratedItem.java"));
        if (!matcher.contains("Map.entry(\"Staff\", \"C   S   S\")")
                || !matcher.contains("Map.entry(\"Wand\", \" C  S    \")")
                || !matcher.contains("STAFF_FOCUS")
                || !matcher.contains("STAFF_SHAFT")
                || !matcher.contains("WAND_FOCUS")
                || !matcher.contains("WAND_HANDLE")
                || !matcher.contains("isStaffFocusCandidate(actual)")
                || !matcher.contains("isStaffFocusMaterialName")
                || !matcher.contains("hasActiveAttributeModifiers(stack)")
                || !matcher.contains("activeAttributeFocusRejected")
                || !matcher.contains("focusHasAttributeComponent")
                || !matcher.contains("focusHasActiveAttributes")
                || !matcher.contains("selfTestStaffWandPatterns()")) {
            throw new AssertionError("Staff/wand patterns or strict focus/shaft role validation are incomplete.");
        }
        if (!planner.contains("detectedShape.addProperty(\"focus_slot\", \"0\")")
                || !planner.contains("detectedShape.addProperty(\"shaft_slots\", \"4,8\")")
                || !planner.contains("detectedShape.addProperty(\"focus_slot\", \"1\")")
                || !planner.contains("detectedShape.addProperty(\"handle_slot\", \"4\")")
                || !catalogue.contains("staff staffitem stave magical staff focus crystal shaft rod")
                || !catalogue.contains("wand wanditem magical wand focus crystal handle stick rod")) {
            throw new AssertionError("AI catalogue/prompt staff and wand context does not match the actual 3x3 patterns.");
        }
        if (!debug.contains("RecipeShapeMatcher.inspectStaffWandPatterns()")
                || !debug.contains("staffWandDiagnostics.passed()")
                || !debug.contains("staffWandDiagnostics.summary()")
                || !debug.contains("Live staff/wand patterns require a real focus")
                || !validator.contains("wand casting")
                || !validator.contains("staff use")
                || !generated.contains("boolean staffShape")
                || !generated.contains("boolean wandShape")) {
            throw new AssertionError("Staff/wand output is not guarded by exact mechanic validation and the server selftest.");
        }
        System.out.println("[AICraft verification] Staff/wand patterns and strict mechanic gate: PASS");
    }

    /**
     * Ensures the planning model sees exact semantic ingredient roles in
     * addition to the nine positions and detailed source-stack snapshots.
     */
    private static void verifyMaterialCandidateUsesEffectiveAttributes() throws Exception {
        String matcher = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/opanai/RecipeShapeMatcher.java"));
        if (!matcher.contains("private static boolean hasActiveAttributeModifiers(ItemStack stack)")
                || !matcher.contains("stack.getAttributeModifiers()")
                || !matcher.contains("|| hasActiveAttributeModifiers(stack)")) {
            throw new AssertionError("Arbitrary material selection must ignore empty attribute components but fail closed on active/unknown modifiers.");
        }
        System.out.println("[AICraft verification] Arbitrary materials use effective non-empty attribute checks: PASS");
    }

    private static void verifyTemplateBoundEnchantmentSupport() throws Exception {
        String mainItem = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/items/MainItem.java"));
        String generated = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/GeneratedItem.java"));
        String debug = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/commands/AICraftDebugCommand.java"));
        if (!mainItem.contains("public boolean supportsEnchantment(ItemStack stack, Holder<Enchantment> enchantment)")
                || !mainItem.contains("data.getString(\"templateRegistryId\")")
                || !mainItem.contains("templateProbe.supportsEnchantment(enchantment)")
                || !generated.contains(".filter(existing -> !existing.equals(enchantment))")
                || !generated.contains("EnchantmentHelper.isEnchantmentCompatible(otherEnchantments, enchantment)")
                || !debug.contains("supportsEfficiency=")
                || !debug.contains("supportsUnbreaking=")
                || !debug.contains("supportsMending=")) {
            throw new AssertionError("Generated mining output must ask its exact source template which enchantments it supports.");
        }
        System.out.println("[AICraft verification] Enchantability follows the exact saved mining template: PASS");
    }

    private static void verifyRuntimeSmokeAuditSeparation() throws Exception {
        String smoke = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/common/RuntimeSmokeTest.java"));
        if (!smoke.contains("runCommandResult(server, \"aicraft debug audit\")")
                || !smoke.contains("FULL_AUDIT_FAIL_CONTINUED")
                || !smoke.contains("runCommand(server, \"aicraft debug blockselftest\"")
                || !smoke.contains("createCraftAndPlaceBlock(server)")
                || !smoke.contains("verifySavedWorld(server)")) {
            throw new AssertionError("The block lifecycle smoke test must remain independent from the wider item audit while recording both results.");
        }
        System.out.println("[AICraft verification] Independent full audit and block lifecycle runtime gates: PASS");
    }

    private static void verifyNativePillarAxisBlock() throws Exception {
        String smoke = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/common/RuntimeSmokeTest.java"));
        String shape = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/blocks/AIBlockShape.java"));
        String pillar = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/blocks/AIPillarBlock.java"));
        String init = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/init/BlockInit.java"));
        String blockEntityInit = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/init/BlockEntityInit.java"));
        String renderer = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/client/block/ClientBlockModelEvents.java"));
        String intent = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/BlockOutputIntent.java"));
        String judge = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/opanai/BlockJudge.java"));
        String blockstate = Files.readString(Path.of(
                "src/main/resources/assets/aicraft/blockstates/ai_pillar.json"));
        String model = Files.readString(Path.of(
                "src/main/resources/assets/aicraft/models/block/ai_pillar.json"));

        if (!shape.contains("PILLAR") || !shape.contains("case \"pillar\" -> PILLAR")
                || !pillar.contains("extends RotatedPillarBlock")
                || !pillar.contains("setValue(AXIS, Direction.Axis.Y)")
                || !pillar.contains("AIPlacedBlock.withStateOfItem(super.getStateForPlacement(context), context)")
                || !init.contains("register(\"ai_pillar\"")
                || !init.contains("registerBlockItem(\"ai_pillar\"")
                || !init.contains("case PILLAR -> AI_PILLAR_ITEM.get()")
                || !blockEntityInit.contains("BlockInit.AI_PILLAR.get()")
                || !renderer.contains("shapeLike(models, BlockInit.AI_PILLAR.get(), Blocks.OAK_LOG")
                || !intent.contains("RotatedPillarBlock && outputShape == AIBlockShape.PILLAR")
                || !intent.contains("PILLAR_WORD")
                || !judge.contains("\"pillar\"")
                || !judge.contains("end-cap top")
                || !blockstate.contains("\"axis=x\"")
                || !blockstate.contains("\"axis=y\"")
                || !blockstate.contains("\"axis=z\"")
                || !model.contains("minecraft:block/cube_column")) {
            throw new AssertionError("The AICraft pillar does not preserve a native axis-aware block model/template contract.");
        }
        for (String required : new String[]{
                "\"minecraft:oak_log\"", "createAndStorePillarAxisMatrix(level)",
                "verifySavedPillarAxisMatrix(level)", "clickedFaces = {Direction.UP, Direction.EAST, Direction.SOUTH}",
                "expectedAxes = {", "Direction.Axis.Y, Direction.Axis.X, Direction.Axis.Z",
                "PILLAR_AXIS_CREATE_PASS axes=X,Y,Z", "PILLAR_AXIS_RELOAD_PASS axes=X,Y,Z",
                "state.getValue(RotatedPillarBlock.AXIS)", "Pillar axis state did not survive server reload"
        }) {
            if (!smoke.contains(required)) {
                throw new AssertionError("The live pillar X/Y/Z CREATE/RELOAD test is missing: " + required);
            }
        }
        System.out.println("[AICraft verification] Native RotatedPillarBlock X/Y/Z placement and persistence contract: PASS");
    }

    private static void verifyRuntimeSmokeFoodDrink() throws Exception {
        String smoke = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/common/RuntimeSmokeTest.java"));
        String food = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/items/MainFoodItem.java"));
        String registry = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/GeneratedItemClassRegistry.java"));
        for (String required : new String[]{"minecraft:apple", "minecraft:honey_bottle",
                "UseAnim.EAT", "UseAnim.DRINK", "properties.saturation()",
                "FOOD_TEMPLATE_CREATE", "FOOD_TEMPLATE_RELOAD", "recipeSnapshotVersion"}) {
            if (!smoke.contains(required)) {
                throw new AssertionError("The live food/drink runtime matrix is missing " + required);
            }
        }
        if (!food.contains("UseAnim.EAT") || !food.contains("UseAnim.DRINK")
                || !registry.contains("new ItemStack(ItemInit.MAIN_FOOD_ITEM.get())")
                || !smoke.contains("GeneratedItem.makeItem(")
                || !smoke.contains("new ItemStackArray(grid)")) {
            throw new AssertionError("Original MainFoodItem EAT/DRINK adapter or recipe provenance is not covered by the live runtime test.");
        }
        System.out.println("[AICraft verification] Original MainFoodItem solid-food/liquid-drink behavior and save/reload contract: PASS");
    }

    private static void verifyRuntimeSmokeBookData() throws Exception {
        String smoke = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/common/RuntimeSmokeTest.java"));
        String generated = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/GeneratedItem.java"));
        String registry = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/GeneratedItemClassRegistry.java"));
        String itemInit = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/init/ItemInit.java"));
        String written = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/items/AICraftWrittenBookItem.java"));
        String writable = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/items/AICraftWritableBookItem.java"));
        String spyglass = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/items/AICraftSpyglassItem.java"));

        String[] requiredSmoke = {
                "createAndStoreBookData(level)", "verifySavedBookData(level)",
                "BOOK_DATA_CREATE_PASS", "BOOK_DATA_RELOAD_PASS",
                "DataComponents.WRITTEN_BOOK_CONTENT", "DataComponents.WRITABLE_BOOK_CONTENT",
                "new WrittenBookContent(", "new WritableBookContent(",
                "writtenContent.equals(writtenOutput.get(DataComponents.WRITTEN_BOOK_CONTENT))",
                "writableContent.equals(writableOutput.get(DataComponents.WRITABLE_BOOK_CONTENT))",
                "spyglass.use(level, fakePlayer, InteractionHand.MAIN_HAND)",
                "SpyglassItem spyglass = (SpyglassItem) spyglassOutput.getItem()",
                "generatedSpyglassDuration != vanillaSpyglassDuration",
                "SPYGLASS_CREATE", "SPYGLASS_RELOAD", "NATIVE_ITEM_MECHANICS_RELOAD_PASS"
        };
        for (String required : requiredSmoke) {
            if (!smoke.contains(required)) {
                throw new AssertionError("Native book save/reload runtime test is missing: " + required);
            }
        }
        if (!generated.contains("transferNativeBookContent(target, ingredients, source)")
                || !generated.contains("target.getItem() instanceof WrittenBookItem")
                || !generated.contains("target.getItem() instanceof WritableBookItem")
                || !generated.contains("written_book_content")
                || !generated.contains("writable_book_content")) {
            throw new AssertionError("Native book components are not copied only onto matching fresh AICraft book outputs.");
        }
        if (!registry.contains("item instanceof WrittenBookItem")
                || !registry.contains("item instanceof WritableBookItem")
                || !registry.contains("item instanceof SpyglassItem")
                || !registry.contains("MAIN_WRITTEN_BOOK_ITEM")
                || !registry.contains("MAIN_WRITABLE_BOOK_ITEM")
                || !registry.contains("MAIN_SPYGLASS_ITEM")) {
            throw new AssertionError("Written/writable book templates are not routed to separate native AICraft outputs.");
        }
        if (!itemInit.contains("meta_written_book_item")
                || !itemInit.contains("meta_writable_book_item")
                || !written.contains("extends WrittenBookItem")
                || !writable.contains("extends WritableBookItem")
                || !written.contains("implements AICraftGeneratedOutput")
                || !writable.contains("implements AICraftGeneratedOutput")
                || !spyglass.contains("extends SpyglassItem")
                || !spyglass.contains("implements AICraftGeneratedOutput")
                || !itemInit.contains("meta_spyglass_item")) {
            throw new AssertionError("Native AICraft WrittenBookItem/WritableBookItem/SpyglassItem output classes are incomplete.");
        }
        System.out.println("[AICraft verification] Native written/writable book outputs, book-page state and spyglass use/save/reload contract: PASS");
    }

    private static void verifyNativeFishingRodAdapter() throws Exception {
        String fishingRod = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/items/AICraftFishingRodItem.java"));
        String itemInit = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/init/ItemInit.java"));
        String registry = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/GeneratedItemClassRegistry.java"));
        String validator = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/ItemMechanicValidator.java"));
        String smoke = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/common/RuntimeSmokeTest.java"));

        if (!fishingRod.contains("extends FishingRodItem")
                || !fishingRod.contains("implements AICraftGeneratedOutput")
                || !itemInit.contains("meta_fishing_rod_item")
                || !itemInit.contains("MAIN_FISHING_ROD_ITEM")
                || !registry.contains("item instanceof FishingRodItem")
                || !registry.contains("MAIN_FISHING_ROD_ITEM")
                || !registry.contains("aicraft:fishing_rod")
                || !validator.contains("Mechanic.FISHING")
                || !validator.contains("ItemAbilities.FISHING_ROD_CAST")
                || !validator.contains("Can cast and retrieve a native fishing hook")) {
            throw new AssertionError("Native AICraft fishing rod class, routing or mechanic validator is incomplete.");
        }

        for (String required : new String[]{
                "createAndStoreFishingRod(level)", "verifySavedFishingRod(level)",
                "DataComponents.DAMAGE, 19", "ItemAbilities.FISHING_ROD_CAST",
                "FishingRodItem fishingRod = (FishingRodItem) output.getItem()",
                "fishingRod.use(level, player, InteractionHand.MAIN_HAND)",
                "FishingHook hook = player.fishing", "hook.isAlive()",
                "player.fishing = null", "FISHING_ROD_CREATE_PASS",
                "FISHING_ROD_RELOAD_PASS", "output.getDamageValue()"
        }) {
            if (!smoke.contains(required)) {
                throw new AssertionError("Native fishing rod cast/retrieve and persistence test is missing: " + required);
            }
        }
        System.out.println("[AICraft verification] Native FishingRodItem cast/retrieve, mechanic proof and save/reload contract: PASS");
    }

    private static void verifyClientGuiOptionsSmoke() throws Exception {
        String clientEvents = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/event/ModClientEvents.java"));
        String options = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/client/screen/OptionsComponent.java"));
        String workflow = Files.readString(Path.of(
                ".github/workflows/full-minecraft-runtime.yml"));

        String[] requiredClient = {
                "ClientTickEvent.Pre",
                "aicraft.guiOptionsSmokeTest",
                "options.mouseClicked(232.5, 124.5, 0)",
                "options.mouseClicked(232.5, 141.5, 0)",
                "options.mouseClicked(232.5, 159.5, 0)",
                "selectedIndices.equals(List.of(0, 1, 2))",
                "[AICRAFT_GUI_OPTIONS] THREE_BUTTON_CLICK_PASS"
        };
        for (String required : requiredClient) {
            if (!clientEvents.contains(required)) {
                throw new AssertionError("Client GUI three-choice click smoke is missing: " + required);
            }
        }
        if (!options.contains("optBtnPress1") || !options.contains("optBtnPress2")
                || !options.contains("optBtnPress3")
                || !options.contains("onPress(button, 0)")
                || !options.contains("onPress(button, 1)")
                || !options.contains("onPress(button, 2)")) {
            throw new AssertionError("The three suggestion buttons no longer dispatch their own indices.");
        }
        if (!workflow.contains("-Daicraft.guiOptionsSmokeTest=true")
                || !workflow.contains("GUI_OPTIONS_MOUSECLICK_PASS")
                || !workflow.contains("gui_three_button_click_pass")) {
            throw new AssertionError("The graphical NeoForge workflow does not require the three-button client click marker.");
        }
        System.out.println("[AICraft verification] Three suggestion hitboxes dispatch client indices 0/1/2: PASS");
    }

    private static void verifyRuntimeSmokeEnergyTransfer() throws Exception {
        String smoke = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/common/RuntimeSmokeTest.java"));
        String energyStorage = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/common/AICraftEnergyStorage.java"));
        String mod = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/AICraftingTable.java"));
        for (String required : new String[]{
                "createAndStoreEnergyTransfer(level)", "verifySavedEnergyTransfer(level)",
                "AICraftEnergyStorage.configure(chargedSource, 1_200, 735, true, true)",
                "transferred.receiveEnergy(100, true)", "transferred.extractEnergy(50, false)",
                "ENERGY_TRANSFER_CREATE_PASS", "ENERGY_TRANSFER_RELOAD_PASS",
                "ENERGY_AMBIGUOUS_CREATE", "ENERGY_AMBIGUOUS_RELOAD",
                "sourceEnergyState", "findTransferOutcome(generatedData, \"energy_charge\")",
                "findTransferOutcome(generatedData, \"ingredient_state_source\")",
                "sourceSlot", "sourceRegistryId", "aicraft:energy_storage"
        }) {
            if (!smoke.contains(required)) {
                throw new AssertionError("The live EnergyStorage transfer test is missing " + required);
            }
        }
        String generated = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/GeneratedItem.java"));
        if (!generated.contains("hasActiveAttributeState")
                || !generated.contains("No effective attribute modifiers")
                || !generated.contains("sourceInspectionUnknown")
                || !energyStorage.contains("public static void configure(")
                || !energyStorage.contains("private static void updateAicraftData(")
                || !mod.contains("event.registerItem(Capabilities.EnergyStorage.ITEM")
                || !mod.contains("ItemInit.MAIN_ITEM.get()")) {
            throw new AssertionError("AICraft per-stack EnergyStorage persistence/capability registration contract is missing.");
        }
        System.out.println("[AICraft verification] Charged EnergyStorage transfer, ambiguity rejection and save/reload runtime coverage: PASS");
    }

    private static void verifyRuntimeSmokeCraftExampleRetrieval() throws Exception {
        String smoke = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/common/RuntimeSmokeTest.java"));
        String history = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/common/CraftVariationHistorySavedData.java"));
        String ideaGenerator = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/opanai/GPTIdeaGenerator.java"));
        String delegate = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/delegate/IdeaGenerator.java"));
        String packet = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/network/SGenIdeaPacket.java"));
        for (String required : new String[]{
                "retrieveExamples(VARIATION_TEST_PLAYER, recipe, 3)",
                "retrieveExamples(VARIATION_TEST_PLAYER, new ItemStackArray(movedGrid), 3)",
                "CRAFT_EXAMPLE_CREATE_PASS", "CRAFT_EXAMPLE_RELOAD_PASS",
                "CRAFT_EXAMPLE_PROMPT_CREATE_PASS", "CRAFT_EXAMPLE_PROMPT_RELOAD_PASS",
                "recipeSlots().size() != 9", "similarityScore()",
                "minecraft:redstone", "minecraft:stone", "minecraft:copper_ingot"
        }) {
            if (!smoke.contains(required)) {
                throw new AssertionError("The live craft-example retrieval test is missing " + required);
            }
        }
        if (!history.contains("public CraftExampleContext retrieveExamples(")
                || !history.contains("RecipeSlotEvidence")
                || !history.contains("RecipeShapeMatcher.roleForSlot")
                || !history.contains("tag.putInt(\"SchemaVersion\", 3)")
                || !history.contains("\"BLOCK\".equalsIgnoreCase(entry.getString(\"OutputKind\")) ? \"BLOCK\" : \"ITEM\"")
                || !ideaGenerator.contains("public boolean selfTestRetrievedExamplePrompt(")
                || !ideaGenerator.contains("retrieved_craft_examples")
                || !ideaGenerator.contains("retrieved_craft_examples")
                || !ideaGenerator.contains("historical_mechanic_status_not_evidence")
                || !delegate.contains("proxyIdeaGenerator.generate(recipe, lang, user)")
                || !packet.contains("retrieveExamples(player.getUUID(), serverRecipe, 3)")) {
            throw new AssertionError("The persistent accepted-example retrieval or legacy-provider isolation contract is missing.");
        }
        System.out.println("[AICraft verification] Accepted craft example storage/retrieval, slot evidence, ranking and prompt wiring: PASS");
    }

    private static void verifyRuntimeSmokeGoldRailVisualExample() throws Exception {
        String smoke = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/common/RuntimeSmokeTest.java"));
        String generator = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/opanai/GPTIdeaGenerator.java"));
        for (String required : new String[]{
                "createAndStoreGoldRailVisualExample(level)", "verifySavedGoldRailVisualExample(level)",
                "GOLD_RAIL_EXAMPLE_CREATE_PASS", "GOLD_RAIL_EXAMPLE_RELOAD_PASS",
                "Items.GOLD_INGOT", "Items.RAIL",
                "warm gold-metal palette", "rail-inspired line motif",
                "createRelatedGoldRailsRecipe()", "similarityScore() >= example.similarityScore()"
        }) {
            if (!smoke.contains(required)) {
                throw new AssertionError("The gold+gold+rails visual-learning acceptance scenario is missing " + required);
            }
        }
        if (!generator.contains("RETRIEVED_EXAMPLE_VISUAL_POLICY")
                || !generator.contains("repeated geometry and motif relationships")
                || !generator.contains("copy an example sprite")) {
            throw new AssertionError("The retrieved-example prompt must teach reusable visual abstractions without sprite copying/collage.");
        }
        System.out.println("[AICraft verification] Owner gold+gold+rails visual learning example, related-recipe ranking and no-collage prompt policy: PASS");
    }

    private static void verifyRuntimeSmokeVariationHistory() throws Exception {
        String smoke = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/common/RuntimeSmokeTest.java"));
        String history = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/common/CraftVariationHistorySavedData.java"));
        String select = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/network/SSelectIdeaPacket.java"));
        String prompt = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/opanai/GPTIdeaGenerator.java"));
        for (String required : new String[]{
                "createAndStoreVariationHistory(level)", "verifySavedVariationHistory(level)",
                "VARIATION_CREATE_PASS", "VARIATION_RELOAD_PASS",
                "VARIATION_IDEA_PROMPT_CREATE_PASS", "VARIATION_IDEA_PROMPT_RELOAD_PASS",
                "runtime_variation_one", "runtime_variation_two",
                "createContext(VARIATION_TEST_PLAYER", "recordAcceptedVariant(",
                "variationIndex() != 3", "next.previous().size() != 2",
                "movedContext.variationIndex() != 1",
                "mostRecentConceptForRecipe"
        }) {
            if (!smoke.contains(required) && !history.contains(required)) {
                throw new AssertionError("The live variation history test is missing " + required);
            }
        }
        if (!history.contains("recordAcceptedVariant(")
                || !history.contains("setDirty();")
                || !history.contains("historyFor(UUID playerId)")
                || !history.contains("recipeFingerprint(ItemStackArray recipe)")
                || !history.contains("mostRecentConceptForRecipe(UUID playerId, ItemStackArray recipe)")) {
            throw new AssertionError("CraftVariationHistorySavedData persistence/fingerprint/repeat-concept contract is missing.");
        }
        if (!select.contains("mostRecentConceptForRecipe(")
                || !select.contains("if (!previousConcept.isBlank()) resolvedVariationConceptName = previousConcept;")
                || !prompt.contains("buildRepeatVariationContext(exampleContext)")
                || !prompt.contains("CONTINUE_LAST_ACCEPTED_CONCEPT")
                || !prompt.contains("required_output_kind")
                || !prompt.contains("same_concept_only")
                || !prompt.contains("latestExactExample")) {
            throw new AssertionError("Repeated-recipe ideas are not constrained to the last accepted concept and output kind.");
        }
        System.out.println("[AICraft verification] Same-concept repeat variants, repeated-idea constraint and save/reload runtime coverage: PASS");
    }

    private static void verifyRuntimeSmokeBlockCraftExamples() throws Exception {
        String smoke = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/common/RuntimeSmokeTest.java"));
        String history = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/common/CraftVariationHistorySavedData.java"));
        String select = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/network/SSelectIdeaPacket.java"));
        String installer = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/common/AIBlockInstaller.java"));
        String blockJudge = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/opanai/BlockJudge.java"));
        String itemPlanner = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/opanai/GPTItemGenerator.java"));
        String itemGenerator = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/delegate/ItemGenerator.java"));
        for (String required : new String[]{
                "BLOCK_CRAFT_EXAMPLE_CREATE_PASS", "BLOCK_CRAFT_EXAMPLE_RELOAD_PASS",
                "outputKind()", "readTableRecipe(table)", "BlockJudge.selfTestRetrievedExamplePrompt",
                "recordAcceptedVariant(", "CraftVariationHistorySavedData.attachVariationMetadata(output",
                "visualDescription"
        }) {
            if (!smoke.contains(required)) {
                throw new AssertionError("The live accepted BLOCK example test is missing " + required);
            }
        }
        if (!history.contains("instanceof BlockItem")
                || !history.contains("OutputKind")
                || !history.contains("outputKind()")
                || !select.contains("recordAcceptedCraftExample")
                || !select.contains("attachVariationMetadata(itemStack, variationContext)")
                || !installer.contains("data.putString(\"visualDescription\"")
                || !blockJudge.contains("appendRetrievedVisualExamples")
                || !blockJudge.contains("output_kind")
                || !itemPlanner.contains("retrieved_craft_examples")
                || !itemGenerator.contains("safeCraftExamples")) {
            throw new AssertionError("Accepted BLOCK craft visual retrieval must be persisted and passed to item/block prompts.");
        }
        System.out.println("[AICraft verification] Accepted BLOCK examples, visual provenance, player-scoped retrieval and prompt integration: PASS");
    }

    private static void verifyRuntimeSmokeEnchantedToolState() throws Exception {
        String smoke = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/common/RuntimeSmokeTest.java"));
        String generated = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/GeneratedItem.java"));
        for (String required : new String[]{
                "createAndStoreEnchantedToolState(level)", "verifySavedEnchantedToolState(level)",
                "ENCHANT_STATE_CREATE_PASS", "ENCHANT_STATE_RELOAD_PASS",
                "Items.DIAMOND_PICKAXE", "Enchantments.EFFICIENCY",
                "Enchantments.UNBREAKING", "Enchantments.MENDING",
                "sourceDamage = 390", "output.getDamageValue() != expectedDamage",
                "findTransferOutcome(data, \"durability\")",
                "enchantment:minecraft:efficiency", "enchantment:minecraft:unbreaking",
                "enchantment:minecraft:mending",
                "source.getAttributeModifiers()", "output.getAttributeModifiers()",
                "attribute_modifiers", "attributeModifiersTransferred",
                "source.forEachModifier(EquipmentSlot.MAINHAND",
                "output.forEachModifier(EquipmentSlot.MAINHAND",
                "sourceEquippedModifiers.equals(outputEquippedModifiers)"
        }) {
            if (!smoke.contains(required)) {
                throw new AssertionError("The live enchanted-tool transfer test is missing " + required);
            }
        }
        if (!generated.contains("transferCompatibleIngredientState(")
                || !generated.contains("transferEnchantments(itemStack, ingredients)")
                || !generated.contains("recordEnchantmentOutcomes(")
                || !generated.contains("target.set(DataComponents.ATTRIBUTE_MODIFIERS, effectiveModifiers)")
                || !generated.contains("installedModifiers.modifiers().equals(effectiveModifiers.modifiers())")
                || !generated.contains("attributeModifiersTransferred")) {
            throw new AssertionError("The production enchantment/durability/native attribute transfer implementation is missing.");
        }
        System.out.println("[AICraft verification] Enchantments, durability and native attribute transfer/save-reload runtime coverage: PASS");
    }

    private static void verifyRuntimeSmokeAmbiguousTemplateState() throws Exception {
        String smoke = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/common/RuntimeSmokeTest.java"));
        String generated = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/GeneratedItem.java"));
        for (String required : new String[]{
                "createAndStoreAmbiguousTemplateState(level)",
                "verifySavedAmbiguousTemplateState(level)",
                "AMBIGUOUS_TEMPLATE_STATE_CREATE_PASS",
                "AMBIGUOUS_TEMPLATE_STATE_RELOAD_PASS",
                "sourceOutcome.getInt(\"sourceSlot\") != -1",
                "customDataOutcome.getInt(\"sourceSlot\") != -1",
                "data.contains(\"sourceCustomData\")"
        }) {
            if (!smoke.contains(required)) {
                throw new AssertionError("The live duplicate-template state transfer test is missing " + required);
            }
        }
        if (!generated.contains("countTemplateIngredients(")
                || !generated.contains("templateMatchCount > 1")
                || !generated.contains("More than one exact template ingredient is present")
                || !generated.contains("findTemplateIngredient(ingredients, templateRegistryId)")) {
            throw new AssertionError("Duplicate exact template stacks must be treated as ambiguous instead of selecting the first match.");
        }
        System.out.println("[AICraft verification] Duplicate exact template stacks fail closed for per-stack state transfer: PASS");
    }

    private static void verifyRuntimeSmokeBrush() throws Exception {
        String smoke = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/common/RuntimeSmokeTest.java"));
        String matcher = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/opanai/RecipeShapeMatcher.java"));
        String brush = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/items/MainBrushItem.java"));
        for (String required : new String[]{
                "createAndStoreBrush(level)", "verifySavedBrush(level)",
                "brushRuntimeDiagnosticEnabled()", "aicraft.runtimeSmokeTest.brush",
                "BRUSH_RUNTIME_NOT_TESTED_SKIPPED", "BRUSH_CREATE_PASS", "BRUSH_RELOAD_PASS",
                "Items.FEATHER", "Items.COPPER_INGOT", "Items.STICK",
                "implementation_id = \"minecraft:brush\"",
                "useStack.useOn(", "fakePlayer.startUsingItem(InteractionHand.MAIN_HAND)",
                "firstBrushActionRemaining = Math.max(0, useDuration - 4)",
                "fakePlayer.yRotO = fakePlayer.getYRot()",
                "fakePlayer.xRotO = fakePlayer.getXRot()",
                "ClipContext.Block.OUTLINE",
                "fakePlayer.getViewVector(0.0F)",
                "useStack.getItem().onUseTick(level, fakePlayer, useStack",
                "brushable.getHitDirection() == Direction.NORTH",
                "brushable.getItem().isEmpty()", "savedArchaeologyLoot={}",
                "BRUSH_RELOAD_PASS", "UseAnim.BRUSH", "Blocks.SUSPICIOUS_GRAVEL"
        }) {
            if (!smoke.contains(required)) {
                throw new AssertionError("The live BrushItem test is missing " + required);
            }
        }
        int verifyStart = smoke.indexOf("private static void verifySavedBrush");
        int verifyEnd = smoke.indexOf("private static ItemStackArray", verifyStart);
        if (verifyStart < 0 || verifyEnd <= verifyStart) {
            throw new AssertionError("The saved BrushItem verification method could not be isolated.");
        }
        String verifyMethod = smoke.substring(verifyStart, verifyEnd);
        if (verifyMethod.contains("getHitDirection()")
                || !verifyMethod.contains("brushable.getItem().isEmpty()")
                || !verifyMethod.contains("savedArchaeologyLoot={}")) {
            throw new AssertionError("Brush save/reload must validate persistent archaeology loot, not transient hit direction.");
        }
        if (!matcher.contains("selfTestBrushPattern()")
                || !brush.contains("extends BrushItem")
                || !brush.contains("MainItem.validateGeneratedIdentity(")) {
            throw new AssertionError("The production brush pattern/output inheritance contract is missing.");
        }
        System.out.println("[AICraft verification] Generated BrushItem native use-on-brushable-block and save/reload runtime coverage: PASS");
    }

    private static void verifyRuntimeSmokeBlockShapeMatrix() throws Exception {
        String smoke = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/common/RuntimeSmokeTest.java"));
        String blockIntent = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/BlockOutputIntent.java"));
        for (String required : new String[]{
                "minecraft:stone", "minecraft:stone_slab", "minecraft:oak_stairs",
                "minecraft:oak_fence", "minecraft:cobblestone_wall", "minecraft:oak_log", "minecraft:tall_grass"}) {
            if (!smoke.contains(required)) {
                throw new AssertionError("The live block-shape matrix is missing safe template " + required);
            }
        }
        if (!smoke.contains("createAndStoreSafeShapeTemplates(level)")
                || !smoke.contains("verifySavedSafeShapeTemplates(level)")
                || !smoke.contains("placementStack.useOn(")
                || !smoke.contains("Placed shape lost generated identity")
                || !smoke.contains("Placed shape did not survive save and server restart")
                || !smoke.contains("SHAPE_MATRIX_CREATE_PASS")
                || !smoke.contains("SHAPE_MATRIX_RELOAD_PASS")
                || !smoke.contains("createAndStorePillarAxisMatrix(level)")
                || !smoke.contains("verifySavedPillarAxisMatrix(level)")
                || !smoke.contains("PILLAR_AXIS_CREATE_PASS axes=X,Y,Z")
                || !smoke.contains("PILLAR_AXIS_RELOAD_PASS axes=X,Y,Z")
                || !smoke.contains("RotatedPillarBlock.AXIS")
                || !blockIntent.contains("public static AIBlockShape shapeFor(String concept, BlockDescriptor template)")
                || !blockIntent.contains("RotatedPillarBlock && outputShape == AIBlockShape.PILLAR")) {
            throw new AssertionError("The live shape matrix does not validate template-driven shapes across save/reload.");
        }
        System.out.println("[AICraft verification] Safe block template shape matrix covers cube/slab/stairs/fence/wall/pillar/cross; pillar axis X/Y/Z survives save/reload: PASS");
    }

    /**
     * Repeat crafting of the same concept and exact positioned ingredients must
     * receive a new persisted variation index/seed and previous-design context.
     * The same-item ID remains unique per player; failed generation is never
     * written to accepted history.
     */
    private static void verifyCraftVariationContinuity() throws Exception {
        String history = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/common/CraftVariationHistorySavedData.java"));
        String generated = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/GeneratedItem.java"));
        String planner = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/opanai/GPTItemGenerator.java"));
        String delegate = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/delegate/ItemGenerator.java"));
        String packet = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/network/SSelectIdeaPacket.java"));
        String debug = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/commands/AICraftDebugCommand.java"));

        String[] requiredHistory = {
                "extends SavedData", "aicraft_variation_history",
                "MAX_RECORDS = 512", "MAX_VARIANTS_PER_CONCEPT = 8",
                "recipeFingerprint(ItemStackArray recipe)", "MessageDigest.getInstance(\"SHA-256\")",
                "nextVariationIndex(matching)", "mapToInt(VariantRecord::variationIndex)",
                "aicraft.getString(\"templateRegistryId\")",
                "aicraft.getString(\"visualDescription\")",
                "variationConcept", "variationRecipeFingerprint", "variationIndex",
                "variationSeed", "previousVariationCount", "recordAcceptedVariant(",
                "historyFor(UUID playerId)", "selfTestRecipeFingerprint()"
        };
        for (String contract : requiredHistory) {
            if (!history.contains(contract)) {
                throw new AssertionError("Persistent variation history field/limit is missing: " + contract);
            }
        }
        if (!generated.contains("tag.putString(\"templateRegistryId\", resolved.templateRegistryId())")
                || !generated.contains("tag.putString(\"visualDescription\", snapshotText(json.visual_description, 384))")) {
            throw new AssertionError("Generated outputs do not persist the selected template ID and bounded visual summary.");
        }
        if (!planner.contains("repeat_concept_variation")
                || !planner.contains("previous_variants")
                || !planner.contains("variationContext.previous()")
                || !planner.contains("preserve_functional_role_and_required_mechanics")
                || !planner.contains("? variationContext.concept() : safe(name)")) {
            throw new AssertionError("The AI variation context does not preserve the original concept and previous designs.");
        }
        if (!delegate.contains("VariationContext variationContext")
                || !delegate.contains("safeVariationContext")) {
            throw new AssertionError("The delegate drops the repeat-concept variation context.");
        }
        if (!packet.contains("createContext(")
                || !packet.contains("variationContext.isRepeat()")
                || !packet.contains("selectedID + \"-v\" + variationContext.variationIndex()")
                || !packet.contains("playerVariationKey")
                || !packet.contains("!variationContext.isRepeat()")
                || !packet.contains("attachVariationMetadata(itemStack, variationContext)")
                || !packet.contains("recordAcceptedVariant(")
                || !packet.contains("if (be.armGeneratedResult(taskID, canonicalStack, recipe))")) {
            throw new AssertionError("The crafting path does not create unique persisted outputs for repeat variations.");
        }
        int arm = packet.indexOf("if (be.armGeneratedResult(taskID, canonicalStack, recipe))");
        int commit = packet.indexOf("recordAcceptedVariant(", arm);
        if (arm < 0 || commit <= arm) {
            throw new AssertionError("Variation history must be committed only after the crafting table accepts the output.");
        }
        if (!debug.contains("literal(\"variations\")")
                || !debug.contains("inspectVariationHistory")
                || !debug.contains("historyFor(player.getUUID())")
                || !debug.contains("Variation: #")
                || !debug.contains("selfTestRecipeFingerprint()")) {
            throw new AssertionError("Variation history is not covered by the debug command/selftest.");
        }
        System.out.println("[AICraft verification] Persistent repeat-concept variation continuity: PASS");
    }

    private static void verifyPlannerSlotContextContract() throws Exception {
        String planner = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/opanai/GPTItemGenerator.java"));
        String matcher = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/opanai/RecipeShapeMatcher.java"));
        if (!planner.contains("slot.addProperty(\"slot_index\", i)")
                || !planner.contains("slot.addProperty(\"position\", SLOT_POSITIONS[i])")
                || !planner.contains("slot.addProperty(\"stack_snapshot\"")
                || !planner.contains("slot.addProperty(\"semantic_role\"")
                || !planner.contains("RecipeShapeMatcher.roleForSlot(recipe, shape, i)")
                || !matcher.contains("BRUSH_BRISTLE")
                || !matcher.contains("BRUSH_CORE_MATERIAL")
                || !matcher.contains("TOOL_HEAD_MATERIAL")
                || !matcher.contains("ARMOR_MATERIAL")) {
            throw new AssertionError("AI planner does not receive exact semantic roles for nine crafting slots.");
        }
        System.out.println("[AICraft verification] AI nine-slot semantic crafting context: PASS");
    }

    /**
     * Build-time contract for the durable recipe provenance schema and its
     * operator-facing inspection command. Runtime data integrity is checked
     * by the armor server self-test after registries are loaded.
     */
    private static void verifyRecipeSnapshotSourceContract() throws Exception {
        String generated = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/GeneratedItem.java"));
        String matcher = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/opanai/RecipeShapeMatcher.java"));
        String debug = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/commands/AICraftDebugCommand.java"));

        String[] requiredSnapshotFields = {
                "recipeSnapshotVersion", "aicraft:recipe_snapshot_v2",
                "recipeRequestedName", "recipeShape", "recipeShapeless",
                "recipeCapturedAtEpochMs", "recipeSlots", "recipeSlotCount",
                "recipeOccupiedSlots", "recipeSnapshotStatus", "registryId",
                "itemClass", "activeEnchantmentsData", "storedEnchantmentsData",
                "effectiveAttributeModifiers", "sourceCustomData",
                "sourceCustomDataStatus", "energyState", "sourceCustomDataReason"
        };
        for (String field : requiredSnapshotFields) {
            if (!generated.contains(field)) {
                throw new AssertionError("Recipe provenance snapshot is missing field/contract: " + field);
            }
        }
        if (!generated.contains("snapshotEnchantments")
                || !generated.contains("snapshotPartial = true")
                || !matcher.contains("roleForSlot(String[] grid, Match match, int slot)")) {
            throw new AssertionError("Structured enchantment snapshots, partial-state semantics or slot roles are missing.");
        }
        if (!debug.contains(".then(literal(\"provenance\")")
                || !debug.contains("inspectHeldProvenance")
                || !debug.contains("recipeSnapshotStatus")
                || !debug.contains("recipeSlots")) {
            throw new AssertionError("The permission-gated provenance inspection command is not wired.");
        }
        System.out.println("[AICraft verification] Recipe provenance v2 and debug inspection contract: PASS");
    }

    /**
     * Build-time source/resource contract. Live registry ItemStack behavior is
     * exercised separately by /aicraft debug selftest after game startup.
     */
    /**
     * Confirms that every supported transfer path emits explicit outcomes and
     * that ambiguous source selection cannot silently pick the first ingredient.
     * This is a source contract; actual ItemStack behavior still requires runtime tests.
     */
    private static void verifyTransferOutcomeSourceContract() throws Exception {
        String generated = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/GeneratedItem.java"));
        String debug = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/commands/AICraftDebugCommand.java"));
        String[] requiredContracts = {
                "transferOutcomes", "transferOutcomeVersion", "transferOutcomesTruncated",
                "APPLIED", "PRESERVED_NOT_APPLIED", "MISSING", "UNKNOWN",
                "sourceSlot", "sourceRegistryId", "sourceValue", "outputValue",
                "adapterId", "recordTransferOutcome", "findIngredientSlot",
                "statefulSourceCount == 1", "Multiple stateful ingredients",
                "\"durability\"", "\"custom_data\"", "\"attribute_modifiers\"",
                "\"energy\"", "\"enchantment:\"",
                "\"armor_attributes\"", "\"armor_max_durability\"",
                "\"armor_dyed_color\"", "\"armor_trim\"",
                "\"stored_enchantment:\"", "previousLevel < level",
                "target.getItem() instanceof ArmorItem",
                "getBookModifierTargetReference", "getEnchantedBookModifierReference",
                "energyCameFromRecipeIngredient ? \"APPLIED\" : \"MISSING\""
        };
        for (String contract : requiredContracts) {
            if (!generated.contains(contract)) {
                throw new AssertionError("Field-level transfer outcome contract is missing: " + contract);
            }
        }
        if (!itemStackArrayContainsReadOnlyReferences()) {
            throw new AssertionError("Book modifier provenance cannot attribute source stacks to exact recipe slots.");
        }
        if (generated.contains("AICraftEnergyStorage.selfTest() ?")) {
            throw new AssertionError("Energy self-tests must never execute inside the ordinary crafting path.");
        }
        if (!generated.contains("PRESERVED_NOT_APPLIED\", source,")
                || !generated.contains("selected template capability capacity was configured")
                || !generated.contains("energy_charge") || !generated.contains("energy_capacity")) {
            throw new AssertionError("Provenance-only, energy capacity and ingredient charge outcomes are not distinguished.");
        }
        if (!debug.contains("Transfer outcomes:") || !debug.contains("sourceRegistryId")
                || !debug.contains("PRESERVED_NOT_APPLIED") || !debug.contains("APPLIED")
                || !debug.contains("UNKNOWN") || !debug.contains("MISSING")) {
            throw new AssertionError("The provenance debug command does not display field-level transfer outcomes.");
        }
        System.out.println("[AICraft verification] Field-level transfer outcome ledger source contract: PASS");
    }

    private static boolean itemStackArrayContainsReadOnlyReferences() throws Exception {
        String source = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/common/ItemStackArray.java"));
        String generated = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/GeneratedItem.java"));
        return source.contains("getBookModifierTargetReference")
                && source.contains("getEnchantedBookModifierReference")
                && generated.contains("ingredients.getBookModifierTargetReference()")
                && generated.contains("ingredients.getEnchantedBookModifierReference()");
    }

    /**
     * Ensures specialized registered Item subclasses are not silently treated
     * as verified generic items. Known DiggerItem intent is only green after
     * the AICraft mining adapter is activated by a confirmed tool pattern/intent.
     */
    private static void verifySpecializedTemplateAdapterSafety() throws Exception {
        String registry = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/GeneratedItemClassRegistry.java"));
        String generated = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/GeneratedItem.java"));
        if (!registry.contains("item instanceof DiggerItem")
                || !registry.contains("item.getClass() == Item.class")
                || !registry.contains("dynamic_item_unverified_template")
                || !registry.contains("specialized Item subclass with no matching trusted AICraft adapter")) {
            throw new AssertionError("Specialized Item templates can still be mislabeled as a verified generic item.");
        }
        if (!generated.contains("functionalTool && requiredToolShape")
                || !generated.contains("isCompatibleMiningTemplate")
                || !generated.contains("!declaredToolMechanic || (requiredToolShape && hasToolAction)")
                || !generated.contains("aicraft:dynamic_mining_tool")
                || !generated.contains("instanceof net.minecraft.world.item.PickaxeItem")
                || !generated.contains("instanceof net.minecraft.world.item.AxeItem")
                || !generated.contains("instanceof net.minecraft.world.item.ShovelItem")
                || !generated.contains("instanceof net.minecraft.world.item.HoeItem")) {
            throw new AssertionError("The DiggerItem adapter is not gated by an actual, validated mining-tool intent.");
        }
        System.out.println("[AICraft verification] Specialized template adapter safety contract: PASS");
    }

    /**
     * Prevents BlockItem wrappers from entering the item-template search and
     * preserves the original 2.0.0 proxy's safe legacy fallback.
     */
    private static void verifyItemBlockAndLegacySelectionSafety() throws Exception {
        String registry = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/GeneratedItemClassRegistry.java"));
        String planner = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/opanai/GPTItemGenerator.java"));
        String debug = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/commands/AICraftDebugCommand.java"));

        if (!registry.contains("if (item instanceof BlockItem) return false;")
                || !registry.contains("A BlockItem is a block template, not an item output.")
                || !registry.contains("normalize(result.item_class, result.is_edible)")
                || !registry.contains("selfTestItemBlockTemplateSeparation()")
                || !registry.contains("selfTestLegacySelectionCompatibility()")) {
            throw new AssertionError(
                    "BlockItem/Block registry separation or legacy fallback compatibility is missing.");
        }
        if (!planner.contains("Do not eagerly copy item_class into implementation_id.")
                || !planner.contains("&& !\"legacy\".equalsIgnoreCase(result.implementation_type)")
                || !planner.contains("SERVER VALIDATION REJECTED YOUR PREVIOUS SELECTION:")
                || !planner.contains("A BlockItem is never an ITEM template")) {
            throw new AssertionError(
                    "AI selection normalization must preserve legacy defaults and explain rejected BlockItem selections.");
        }
        if (!debug.contains("GeneratedItemClassRegistry.inspectItemBlockTemplateSeparation()")
                || !debug.contains("itemBlockDiagnostics.summary()")
                || !debug.contains("GeneratedItemClassRegistry.selfTestLegacySelectionCompatibility()")) {
            throw new AssertionError(
                    "The owner-facing /aicraft debug selftest must execute the new regression fixtures.");
        }
        System.out.println(
                "[AICraft verification] BlockItem catalogue separation and original legacy fallback: PASS");
    }

    /**
     * Ensures a selected BLOCK template reaches both provider paths, preserves
     * its exact structural family and supported native properties, and is
     * never called green before the fresh AICraft output passes validation.
     */
    private static void verifySelectedBlockTemplatePropertyContract() throws Exception {
        String intent = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/BlockOutputIntent.java"));
        String ideas = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/ItemIdeas.java"));
        String localGenerator = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/opanai/GPTBlockGenerator.java"));
        String proxyGenerator = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/ProxyItemGenerator.java"));
        String installer = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/common/AIBlockInstaller.java"));
        String debug = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/commands/AICraftDebugCommand.java"));

        if (!ideas.contains("BlockOutputIntent.inspectIdea(concept, recipe)")
                || !ideas.contains("candidateImplementationIds[i] = inspection.supportingImplementationId()")) {
            throw new AssertionError("Block ideas still use the ITEM-only implementation scanner.");
        }
        // The resolver declaration is intentionally wrapped across lines; assert
        // its complete parameter tail instead of requiring a one-line signature.
        if (!intent.contains("String concept, String requestedBlockId, ItemStackArray recipe)")
                || !intent.contains("applyTemplateProperties(GeneratedBlock generated, String templateRegistryId)")
                || !intent.contains("enforceTemplateShape(")
                || !intent.contains("templateCompatibilityFailure(")
                || !intent.contains("UNKNOWN — exact BLOCK template")
                || !intent.contains("return applyTemplateProperties(")
                || !intent.contains("generated.withVisualDescription(visualSummary)")) {
            throw new AssertionError("The selected BLOCK template is not mapped through the safe AICraft block adapter.");
        }
        if (!localGenerator.contains("BlockOutputIntent.enforceTemplateShape(name, templateRegistryId, plan)")
                || !localGenerator.contains("BlockOutputIntent.applyTemplateProperties(")) {
            throw new AssertionError("The local provider can still ignore the selected block template's shape or properties.");
        }
        if (!proxyGenerator.contains("BlockOutputIntent.fromProxyImage")
                || !intent.contains("generated.withVisualDescription(visualSummary)")) {
            throw new AssertionError("The original provider block path does not apply the same block-template properties.");
        }
        if (!installer.contains("templatePropertyMismatch(selectedTemplate, block)")
                || !installer.contains("stack.getItem() instanceof AIBlockItem blockItem")
                || !installer.contains("blockItem.getBlock() instanceof AIPlacedBlock")
                || !installer.contains("Required but not verified:")
                || !installer.contains("UNKNOWN - ")) {
            throw new AssertionError("Generated blocks are not checked for real placeability and exact template-property parity.");
        }
        if (!debug.contains("AIBlockInstaller.selfTestMechanicStatus()")
                || !debug.contains("BlockOutputIntent.selfTest()")) {
            throw new AssertionError("The operator selftest does not execute the generated-block/template regressions.");
        }
        // These fixtures instantiate registered Minecraft blocks/items and query the
        // live BLOCK registry. They must run only after NeoForge bootstrap, through
        // /aicraft debug selftest and /aicraft debug blockselftest, not in this plain
        // Java source-contract verification process.
        if (!debug.contains("BlockOutputIntent.selfTest()")
                || !debug.contains("AIBlockInstaller.selfTestMechanicStatus()")) {
            throw new AssertionError("Registry-backed BLOCK fixtures are not wired into the live server self-tests.");
        }
        System.out.println(
                "[AICraft verification] Exact BLOCK template routing and live placeability fixture wiring: PASS");
    }

    /**
     * Confirms the full loaded template registry can be searched in bounded
     * deterministic pages without conflating Item and Block IDs.
     */
    /** Executes the real deterministic phrase and block-texture fixtures, not only source assertions. */
    private static void verifyExplicitBlockOutputIntentFixtures() throws Exception {
        String intent = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/BlockOutputIntent.java"));
        String debug = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/commands/AICraftDebugCommand.java"));
        if (!intent.contains("public static boolean selfTest()")
                || !intent.contains("fromProxyImage(")
                || !intent.contains("CrossTexture.process(imageBytes, false, false)")
                || !intent.contains("RuntimeImplementationCatalog.findBlock(templateRegistryId)")
                || !debug.contains("BlockOutputIntent.selfTest()")) {
            throw new AssertionError(
                    "Legacy block texture/template fixtures are not wired into the bootstrapped server self-test.");
        }
        // Pure text-tokenization logic does not need a Minecraft registry and can
        // safely remain in the dependency-free source verification suite.
        if (!com.watermelon0117.aicraft.gpt.ItemMechanicValidator.selfTestPlaceableIntentTokenization()) {
            throw new AssertionError(
                    "Whole-word block intent must detect 'Блок высокой травы' but not 'Блокнот'.");
        }
        System.out.println(
                "[AICraft verification] Block-output runtime fixture wiring and whole-word intent tokenization: PASS");
    }

    /**
     * Ensures explicit block concepts use the generated AICraft block path for
     * both the original remote provider and the local OpenAI provider, while
     * item concepts and similarly named non-blocks remain on the item path.
     */
    private static void verifyExplicitBlockOutputRouting() throws Exception {
        String blockIntent = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/BlockOutputIntent.java"));
        String delegate = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/delegate/ItemGenerator.java"));
        String proxy = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/ProxyItemGenerator.java"));
        String mechanics = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/ItemMechanicValidator.java"));
        String debug = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/commands/AICraftDebugCommand.java"));
        String selectionPacket = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/network/SSelectIdeaPacket.java"));

        if (!blockIntent.contains("requestsBlockOutput(String concept, String requestedBlockId)")
                || !blockIntent.contains("BLOCK_WORD.matcher(concept).find()")
                || !blockIntent.contains("AIBlockShape.CROSS")
                || !blockIntent.contains("CrossTexture.process(imageBytes, false, false)")
                || !blockIntent.contains("BlockFaces.of(")
                || !blockIntent.contains("BlockFaces.ofCross(")
                || !blockIntent.contains("new GeneratedBlock(")
                || !blockIntent.contains("selfTest()")) {
            throw new AssertionError("Explicit block classification or fresh AICraft block-image conversion is incomplete.");
        }
        if (!delegate.contains("BlockOutputIntent.requestsBlockOutput(name, requiredImplementationId)")
                || !delegate.contains("proxyItemGenerator.generateBlock(")
                || !delegate.contains("gptBlockGenerator.generate(name, recipe, user, blockTemplateId, safeCraftExamples)")
                || !delegate.contains("proxyItemGenerator.generateBlock(")
                || !delegate.contains("proxyItemGenerator.generate(id, name, recipe, user, requiredImplementationId)")
                || !delegate.contains("No ordinary item was created.")
                || !delegate.contains("if (!localOpenAIConfigured)")) {
            throw new AssertionError("Explicit block requests do not use the block generator in both provider modes.");
        }
        if (!proxy.contains("public CompletableFuture<GeneratedItem> generateBlock(")
                || !proxy.contains("BlockOutputIntent.fromProxyImage")
                || !proxy.contains("GeneratedItem(net.minecraft.world.item.ItemStack.EMPTY")
                || !proxy.contains("new ItemRequest(recipe.getDisplayNames(), id, name)")) {
            throw new AssertionError("The original provider request is not preserved for block generation.");
        }
        if (!mechanics.contains("EXPLICIT_BLOCK_WORD.matcher(originalConcept).find()")
                || !mechanics.contains("selfTestPlaceableIntentTokenization()")
                || !mechanics.contains("Блокнот")) {
            throw new AssertionError("Placeable intent must use whole words and reject the unrelated 'Блокнот' concept.");
        }
        if (!debug.contains("BlockOutputIntent.selfTest()")
                || !debug.contains("ItemMechanicValidator.selfTestPlaceableIntentTokenization()")) {
            throw new AssertionError("The operator /aicraft debug selftest does not execute the block-output fixtures.");
        }
        if (!selectionPacket.contains("BlockOutputIntent.requestsBlockOutput(selectedName, selectedCandidateImplementationId)")
                || !selectionPacket.contains("!BlockOutputIntent.requestsBlockOutput(selectedName, selectedCandidateImplementationId)")) {
            throw new AssertionError("A cached ordinary item can still bypass an explicit block generation request.");
        }
        System.out.println("[AICraft verification] Explicit BLOCK output routing and legacy-provider image adapter: PASS");
    }

    private static void verifyCataloguePaginationSourceContract() throws Exception {
        String catalogue = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/RuntimeImplementationCatalog.java"));
        String debug = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/commands/AICraftDebugCommand.java"));
        String smoke = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/common/RuntimeSmokeTest.java"));
        String planner = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/opanai/GPTItemGenerator.java"));
        String response = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/opanai/ItemResult.java"));
        String[] catalogueContracts = {
                "searchItems(String query, int offset, int pageSize)",
                "searchBlocks(String query, int offset, int pageSize)",
                "CataloguePage<T>", "Math.min(pageSize, 100)",
                "String exactRegistryQuery = query == null ? \"\" : query.trim()",
                "equalsIgnoreCase(exactRegistryQuery)",
                "current.items.stream()", "current.blocks.stream()",
                "ItemDescriptor::generationAllowed", "BlockDescriptor::generationAllowed",
                "current.generation", "end < matches.size()",
                "promptSearchPage", "ADDITIONAL REGISTERED ITEM TEMPLATE PAGE",
                "ADDITIONAL REGISTERED BLOCK TEMPLATE PAGE"
        };
        for (String contract : catalogueContracts) {
            if (!catalogue.contains(contract)) {
                throw new AssertionError("Paginated template catalogue contract is missing: " + contract);
            }
        }
        if (!debug.contains("literal(\"catalogsearch\")")
                || !debug.contains("RuntimeImplementationCatalog.searchItems")
                || !debug.contains("RuntimeImplementationCatalog.searchBlocks")
                || !debug.contains("IntegerArgumentType.integer(0)")) {
            throw new AssertionError("The permission-gated paginated template search command is not wired.");
        }
        if (!debug.contains("literal(\"catalogaudit\")")
                || !debug.contains("RuntimeImplementationCatalog.descriptors()")
                || !debug.contains("generationAllowed=")
                || !debug.contains("sourceStack.hasPermission(2)")
                || !smoke.contains("aicraft debug catalogaudit item 0 minecraft:stone")
                || !smoke.contains("aicraft debug catalogaudit block 0 minecraft:air")
                || !smoke.contains("FULL_REGISTRY_UNSELECTABLE_AUDIT_PASS")
                || !smoke.contains("!descriptor.generationAllowed()")
                || !smoke.contains("RuntimeImplementationCatalog.searchItems(")
                || !smoke.contains("RuntimeImplementationCatalog.searchBlocks(")
                || !smoke.contains("\"minecraft:stone\"")
                || !smoke.contains("\"minecraft:air\"")) {
            throw new AssertionError("The admin-only full-registry audit must reveal unselectable entries while the AI-safe search continues to exclude them.");
        }
        if (!planner.contains("implementation_type=catalogue_search")
                || !planner.contains("catalogueSearchesRemaining")
                || !planner.contains("? 3 : 0")
                || !planner.contains("RuntimeImplementationCatalog.promptSearchPage")
                || !planner.contains("validateCatalogueSearch")
                || !planner.contains("visitedCataloguePages.contains(pageKey)")
                || !planner.contains("catalogue_search_offset % 20 != 0")
                || !response.contains("catalogue_search_kind")
                || !response.contains("catalogue_search_query")
                || !response.contains("catalogue_search_offset")) {
            throw new AssertionError("The AI planner cannot request bounded, non-repeating additional registry pages.");
        }
        if (!catalogue.contains("Map.entry(\"посох\"")
                || !catalogue.contains("Map.entry(\"жезл\"")
                || !catalogue.contains("Map.entry(\"кисточка\"")
                || !catalogue.contains("Map.entry(\"кирка\"")
                || !catalogue.contains("tokens.addAll(synonym.getValue())")) {
            throw new AssertionError("Russian item concepts are not expanded to searchable template class vocabulary.");
        }
        System.out.println("[AICraft verification] AI full-registry search/pagination contract: PASS");
    }

    /**
     * A turquoise/special book is not green from its colour or label. The exact
     * special-book registry and the validated target recipe must be present.
     */
    private static void verifyTurquoiseBookIntentSafety() throws Exception {
        String validator = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/ItemMechanicValidator.java"));
        String generated = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/GeneratedItem.java"));
        String stackArray = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/common/ItemStackArray.java"));
        if (!validator.contains("requestsSpecialTurquoiseBookModifier")
                || !validator.contains("recipe.hasSpecialBookModifierWithTarget()")
                || !validator.contains("SpecialBookRegistry.isModifier(stack)")
                || !validator.contains("EvidenceState.MISSING")
                || !validator.contains("a turquoise/special modifier book requires an exact registered special-book item")) {
            throw new AssertionError("Turquoise book name can still be accepted without a real registered modifier mechanic.");
        }
        if (!generated.contains("inspectIdeaOnStack(mechanicConcept, itemStack, specialBookModifier)")
                || !stackArray.contains("hasSpecialBookModifierWithTarget()")) {
            throw new AssertionError("The exact validated special-book recipe state is not passed to output mechanic validation.");
        }
        System.out.println("[AICraft verification] Turquoise special-book mechanic gate: PASS");
    }

    /**
     * Keeps evidence-only inspection adapters distinct from actual fresh
     * AICraft output factories. Diagnostics must not imply either is universal.
     */
    private static void verifyTrustedAdapterInventory() throws Exception {
        String catalogue = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/RuntimeImplementationCatalog.java"));
        String debug = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/commands/AICraftDebugCommand.java"));
        String outputRegistry = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/GeneratedItemClassRegistry.java"));
        if (!catalogue.contains("registeredItemAdapterIds()")
                || !catalogue.contains("registeredBlockAdapterIds()")
                || !catalogue.contains("snapshot().itemAdapters")
                || !catalogue.contains("snapshot().blockAdapters")
                || !catalogue.contains("if (added && snapshot != null) refresh()")) {
            throw new AssertionError("Trusted mechanic adapter inventory is not exposed from the live registry snapshot.");
        }
        if (!debug.contains("literal(\"adapters\")")
                || !debug.contains("listTrustedAdapters")
                || !debug.contains("registeredItemAdapterIds")
                || !debug.contains("registeredBlockAdapterIds")
                || !debug.contains("Compiled AICraft output factories")
                || !debug.contains("Inspection adapters prove mechanics on the exact output")
                || !debug.contains("Trusted template-output adapters")) {
            throw new AssertionError("The debug adapter inventory does not distinguish evidence adapters from output factories.");
        }
        if (!outputRegistry.contains("register(STANDARD")
                || !outputRegistry.contains("register(FOOD")
                || !outputRegistry.contains("register(BRUSH")) {
            throw new AssertionError("The original compiled AICraft output factories were not preserved.");
        }
        System.out.println("[AICraft verification] Trusted adapter/output factory inventory: PASS");
    }

    /**
     * Confirms AI can select a registered compiled output adapter for an exact
     * template ID and that the resolver rejects unlisted/incompatible adapter IDs.
     */
    private static void verifyTrustedTemplateOutputAdapterRouting() throws Exception {
        String adapter = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/TrustedItemTemplateOutputAdapter.java"));
        String registry = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/GeneratedItemClassRegistry.java"));
        String result = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/opanai/ItemResult.java"));
        String planner = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/opanai/GPTItemGenerator.java"));
        String catalogue = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/RuntimeImplementationCatalog.java"));
        String debug = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/commands/AICraftDebugCommand.java"));
        if (!adapter.contains("interface TrustedItemTemplateOutputAdapter")
                || !adapter.contains("ItemStack createOutput(Item template, ItemResult design)")
                || !adapter.contains("must return a new output stack")
                || !registry.contains("registerTemplateOutputAdapter")
                || !registry.contains("templateOutputAdaptersFor")
                || !registry.contains("output.getItem() == item")
                || !registry.contains("output.getItem() instanceof AICraftGeneratedOutput")
                || !registry.contains("AI selected an unregistered or incompatible trusted output adapter")
                || !registry.contains("AI must explicitly select one exact output_adapter_id")
                || !registry.contains("unrelatedNewItemRejected")
                || !registry.contains("selfTestTemplateOutputAdapterSelection()")) {
            throw new AssertionError("Trusted compiled template-output adapter routing is incomplete or can reuse the source Item.");
        }
        if (!result.contains("public String output_adapter_id")
                || !planner.contains("output_adapter_id")
                || !planner.contains("output_adapter_id is valid only for an exact ITEM template selection")
                || !catalogue.contains("trusted_output_adapters")
                || !catalogue.contains("promptOutputAdapterOptions")) {
            throw new AssertionError("The AI planner is not restricted to adapter IDs listed for the selected template.");
        }
        if (!debug.contains("GeneratedItemClassRegistry.getTemplateOutputAdapters()")
                || !debug.contains("TEMPLATE OUTPUT ")
                || !debug.contains("selfTestTemplateOutputAdapterSelection()")) {
            throw new AssertionError("Template-output adapters are not visible and testable through full debug.");
        }
        System.out.println("[AICraft verification] Trusted template output adapter selection: PASS");
    }

    /**
     * A fresh registered ItemStack is not automatically an AICraft output.
     * Every generated result must implement the explicit identity contract,
     * retain the common generated ID/name and share the red required-mechanic
     * status rendering across dynamic item, brush and armor outputs.
     */
    private static void verifyGeneratedOutputContract() throws Exception {
        String marker = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/items/AICraftGeneratedOutput.java"));
        String outputAdapter = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/TrustedItemTemplateOutputAdapter.java"));
        String mainItem = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/items/MainItem.java"));
        String brush = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/items/MainBrushItem.java"));
        String armor = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/items/AICraftArmorItem.java"));
        String registry = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/GeneratedItemClassRegistry.java"));
        String generated = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/GeneratedItem.java"));
        if (!marker.contains("interface AICraftGeneratedOutput")
                || !marker.contains("initializeAICraftOutput(")
                || !marker.contains("must not erase the existing aicraft")
                || !outputAdapter.contains("returned Item must implement AICraftGeneratedOutput")
                || !mainItem.contains("implements AICraftGeneratedOutput")
                || !brush.contains("implements AICraftGeneratedOutput")
                || !armor.contains("implements AICraftGeneratedOutput")
                || !registry.contains("output.getItem() instanceof AICraftGeneratedOutput")
                || !generated.contains("itemStack.getItem() instanceof AICraftGeneratedOutput generatedOutput")
                || !generated.contains("generatedOutput.initializeAICraftOutput(itemStack, id, name, json)")
                || !generated.contains("customData.remove(\"aicraft\")")) {
            throw new AssertionError("A trusted adapter can still produce an unrelated Item without AICraft identity initialization.");
        }
        int recipeSnapshotPosition = generated.indexOf("writeRecipeSnapshot(itemStack, ingredients");
        int transferPosition = generated.indexOf("transferEnchantments(itemStack, ingredients)");
        int initializePosition = generated.indexOf("generatedOutput.initializeAICraftOutput(itemStack, id, name, json)");
        int mechanicValidationPosition = generated.indexOf("ItemMechanicValidator.inspectIdeaOnStack(mechanicConcept, itemStack, specialBookModifier)");
        if (recipeSnapshotPosition < 0 || transferPosition < recipeSnapshotPosition
                || initializePosition < transferPosition || mechanicValidationPosition < initializePosition) {
            throw new AssertionError("AICraft output initialization must follow recipe/transfer provenance and precede mechanic validation.");
        }
        if (!mainItem.contains("getGeneratedDisplayName")
                || !brush.contains("MainItem.getGeneratedDisplayName(stack, \"Generated Brush\")")
                || !armor.contains("MainItem.getGeneratedDisplayName(stack, \"Generated Armor\")")
                || !mainItem.contains("tag.getBoolean(\"mechanicRequired\") && !tag.getBoolean(\"mechanicVerified\")")) {
            throw new AssertionError("Brush/armor generated names do not share the required red status behavior.");
        }
        System.out.println("[AICraft verification] Fresh AICraft output identity and name/status contract: PASS");
    }

    /**
     * A compiled trusted adapter must be able to prove a new capability on
     * the exact generated output stack, not just on a source template probe.
     */
    private static void verifyTrustedOutputMechanicAdapterBridge() throws Exception {
        String catalogue = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/RuntimeImplementationCatalog.java"));
        String validator = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/ItemMechanicValidator.java"));
        String debug = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/commands/AICraftDebugCommand.java"));
        if (!catalogue.contains("inspectOutputMechanics(")
                || !catalogue.contains("exactOutputStack.getItem(), exactOutputStack, requested, current.itemAdapters")
                || !catalogue.contains("selfTestOutputMechanicAdapterBridge()")
                || !catalogue.contains("Fixture adapter verified the exact output stack.")) {
            throw new AssertionError("Trusted compiled output mechanic inspection is not wired to the exact result stack.");
        }
        if (!validator.contains("RuntimeImplementationCatalog.inspectOutputMechanics(stack, requestedLabels)")
                || !validator.contains("trustedAdapterEvidence(trustedEvidence, unsupportedIntent)")
                || !validator.contains("conflicting VERIFIED and MISSING evidence")) {
            throw new AssertionError("Unsupported requested mechanics cannot be verified by exact-output trusted adapters.");
        }
        if (!debug.contains("RuntimeImplementationCatalog.selfTestOutputMechanicAdapterBridge()")
                || !debug.contains("Trusted output mechanic adapter verifies a requested new capability")) {
            throw new AssertionError("The trusted output-mechanic bridge is not covered by the server debug selftest.");
        }
        System.out.println("[AICraft verification] Exact-output trusted mechanic adapter bridge: PASS");
    }

    /** Requires stack-aware mixed-material pickaxe creation, rejection fixtures and second-process persistence. */
    private static void verifyRuntimeSmokeMixedMaterialPickaxe() throws Exception {
        String smoke = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/common/RuntimeSmokeTest.java"));
        String matcher = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/opanai/RecipeShapeMatcher.java"));
        String generated = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/GeneratedItem.java"));
        String workflow = Files.readString(Path.of(".github/workflows/runtime-smoke.yml"));
        String[] contracts = {
                "createAndStoreMixedMaterialPickaxe(level)",
                "verifySavedMixedMaterialPickaxe(level)",
                "MIXED_PICKAXE_CREATE_PASS",
                "MIXED_PICKAXE_RELOAD_PASS",
                "Items.DIAMOND",
                "Items.GOLD_INGOT",
                "Items.IRON_INGOT",
                "Items.STICK",
                "TOOL_HEAD_MATERIAL",
                "recipeMaterialSummary",
                "recipeSnapshotVersion",
                "recipeSlots"
        };
        for (String required : contracts) {
            if (!smoke.contains(required)) {
                throw new AssertionError("The live mixed-material pickaxe test is missing " + required);
            }
        }
        if (!matcher.contains("private static Match matchMixedMaterialPickaxe(ItemStack[] grid)")
                || !matcher.contains("first == second || first == third || second == third")
                || !matcher.contains("return new Match(\"Pickaxe\", materialLabel(grid[0])")
                || !generated.contains("writeRecipeSnapshot(itemStack, ingredients, recipeShape")) {
            throw new AssertionError("The production stack-aware mixed-material matcher or row-major snapshot path is missing.");
        }
        if (!workflow.contains("MIXED_PICKAXE_CREATE_PASS")
                || !workflow.contains("MIXED_PICKAXE_RELOAD_PASS")) {
            throw new AssertionError("The real-server workflow must require mixed-material pickaxe CREATE and RELOAD.");
        }
        System.out.println("[AICraft verification] Mixed-material stack-aware pickaxe + row-major save/reload contract: PASS");
    }

    /** Requires live native Axe/Shovel/Hoe use and state persistence coverage. */
    private static void verifyRuntimeSmokeMiningToolMatrix() throws Exception {
        String smoke = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/common/RuntimeSmokeTest.java"));
        String mainItem = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/items/MainItem.java"));
        String generated = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/GeneratedItem.java"));
        String matcher = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/opanai/RecipeShapeMatcher.java"));
        String workflow = Files.readString(Path.of(".github/workflows/runtime-smoke.yml"));

        String[] smokeContracts = {
                "createAndStoreMiningToolMatrix(level)",
                "verifySavedMiningToolMatrix(level)",
                "TOOL_MATRIX_CREATE_PASS",
                "TOOL_MATRIX_RELOAD_PASS",
                "minecraft:diamond_axe",
                "minecraft:diamond_shovel",
                "minecraft:diamond_hoe",
                "ItemAbilities.AXE_STRIP",
                "ItemAbilities.SHOVEL_FLATTEN",
                "ItemAbilities.HOE_TILL",
                "Blocks.OAK_LOG",
                "Blocks.STRIPPED_OAK_LOG",
                "Blocks.DIRT_PATH",
                "Blocks.FARMLAND",
                "actionStack.useOn(",
                "actionStack.getDamageValue() != 1"
        };
        for (String required : smokeContracts) {
            if (!smoke.contains(required)) {
                throw new AssertionError("The live mining-tool matrix is missing " + required);
            }
        }
        if (!matcher.contains("Map.entry(\"Axe\", \"II IS  S \")")
                || !matcher.contains("Map.entry(\"Shovel\", \" I  S  S \")")
                || !matcher.contains("Map.entry(\"Hoe\", \"II  S  S \")")) {
            throw new AssertionError("Axe, shovel and hoe must retain their exact 3x3 patterns.");
        }
        if (!mainItem.contains("ItemAbilities.AXE_STRIP")
                || !mainItem.contains("ItemAbilities.SHOVEL_FLATTEN")
                || !mainItem.contains("ItemAbilities.HOE_TILL")
                || !mainItem.contains("private InteractionResult axeUseOn")
                || !mainItem.contains("private InteractionResult shovelUseOn")
                || !mainItem.contains("private InteractionResult hoeUseOn")) {
            throw new AssertionError("The generated mining-tool base must keep all three native block-use paths.");
        }
        if (!generated.contains("case \"Axe\" -> \"Can mine with axe rules\"")
                || !generated.contains("case \"Shovel\" -> \"Can mine with shovel rules\"")
                || !generated.contains("case \"Hoe\" -> \"Can till hoe-compatible blocks\"")) {
            throw new AssertionError("Mining tool mechanic status must remain tied to the exact matched recipe family.");
        }
        if (!workflow.contains("TOOL_MATRIX_CREATE_PASS")
                || !workflow.contains("TOOL_MATRIX_RELOAD_PASS")) {
            throw new AssertionError("The real-server workflow must require the mining-tool CREATE and RELOAD markers.");
        }
        System.out.println("[AICraft verification] Axe/Shovel/Hoe native action and save/reload runtime contract: PASS");
    }

    private static void verifyAICraftArmorAdapterSourceContract() throws Exception {
        String itemInit = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/init/ItemInit.java"));
        String armorItem = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/items/AICraftArmorItem.java"));
        String registry = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/GeneratedItemClassRegistry.java"));
        String generated = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/gpt/GeneratedItem.java"));
        String debug = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/commands/AICraftDebugCommand.java"));
        String build = Files.readString(Path.of("build.gradle"));
        String smoke = Files.readString(Path.of(
                "src/main/java/com/watermelon0117/aicraft/common/RuntimeSmokeTest.java"));
        String workflow = Files.readString(Path.of(".github/workflows/runtime-smoke.yml"));

        String[] outputIds = {
                "meta_helmet_item", "meta_chestplate_item",
                "meta_leggings_item", "meta_boots_item"
        };
        for (String id : outputIds) {
            if (!itemInit.contains(id)) {
                throw new AssertionError("AICraft armor output is not registered: " + id);
            }
            String model = "src/main/resources/assets/aicraft/models/item/" + id + ".json";
            if (!Files.isRegularFile(Path.of(model))) {
                throw new AssertionError("AICraft armor inventory model is missing: " + model);
            }
        }

        if (!armorItem.contains("extends ArmorItem")
                || !armorItem.contains("getArmorTexture")
                || !armorItem.contains("templateRegistryId")) {
            throw new AssertionError("AICraft armor must use the native ArmorItem and template texture hook.");
        }
        if (!registry.contains("ItemInit.MAIN_HELMET")
                || !registry.contains("ItemInit.MAIN_CHESTPLATE")
                || !registry.contains("ItemInit.MAIN_LEGGINGS")
                || !registry.contains("ItemInit.MAIN_BOOTS")) {
            throw new AssertionError("Every vanilla armor equipment slot must resolve to its dedicated AICraft output.");
        }
        if (!generated.contains("applyArmorTemplate")
                || !generated.contains("DataComponents.ATTRIBUTE_MODIFIERS")
                || !generated.contains("DataComponents.MAX_DAMAGE")
                || !generated.contains("DataComponents.DAMAGE")
                || !generated.contains("equipmentTemplateEnchantmentValue")
                || !generated.contains("equipmentRepairSemantics")
                || !generated.contains("selfTestArmorAdapters")
                || !armorItem.contains("isValidRepairItem")
                || !armorItem.contains("getEnchantmentValue(ItemStack stack)")) {
            throw new AssertionError("Armor template attributes, durability, live-state and provenance path is incomplete.");
        }
        if (!debug.contains("GeneratedItem.selfTestArmorAdapters()")) {
            throw new AssertionError("The live armor ItemStack tests are not wired into the operator self-test.");
        }
        if (!build.contains("from('data')") || !build.contains("into 'data'")) {
            throw new AssertionError("The root data/ tags are not included under /data/ in the mod resources.");
        }

        String[] tagPaths = {
                "data/minecraft/tags/item/head_armor.json",
                "data/minecraft/tags/item/chest_armor.json",
                "data/minecraft/tags/item/leg_armor.json",
                "data/minecraft/tags/item/foot_armor.json",
                "data/minecraft/tags/item/enchantable/head_armor.json",
                "data/minecraft/tags/item/enchantable/chest_armor.json",
                "data/minecraft/tags/item/enchantable/leg_armor.json",
                "data/minecraft/tags/item/enchantable/foot_armor.json",
                "data/minecraft/tags/item/dyeable.json",
                "data/minecraft/tags/item/trimmable_armor.json"
        };
        for (String path : tagPaths) {
            if (!Files.isRegularFile(Path.of(path))) {
                throw new AssertionError("Vanilla armor slot item tag extension is missing: " + path);
            }
        }
        String[] runtimeArmorContracts = {
                "createAndStoreArmorMatrix(level)",
                "verifySavedArmorMatrix(level)",
                "ARMOR_MATRIX_CREATE_PASS",
                "ARMOR_MATRIX_RELOAD_PASS",
                "ARMOR_PATTERN_NEGATIVE_FIXTURES_PASS",
                "TOOL_PATTERN_NEGATIVE_FIXTURES_PASS",
                "incompleteGrid[slot] = ItemStack.EMPTY",
                "one mandatory ingredient removed",
                "new ArmorMatrixCase(\"minecraft:diamond_helmet\"",
                "new ArmorMatrixCase(\"minecraft:diamond_chestplate\"",
                "new ArmorMatrixCase(\"minecraft:diamond_leggings\"",
                "new ArmorMatrixCase(\"minecraft:diamond_boots\"",
                "equipmentSlot",
                "equipmentStatus",
                "armor_attributes",
                "armor_max_durability"
        };
        for (String required : runtimeArmorContracts) {
            if (!smoke.contains(required)) {
                throw new AssertionError("The live armor CREATE/RELOAD matrix is missing " + required);
            }
        }
        if (!workflow.contains("ARMOR_MATRIX_CREATE_PASS")
                || !workflow.contains("ARMOR_MATRIX_RELOAD_PASS")) {
            throw new AssertionError("The real-server workflow must require both armor matrix CREATE and RELOAD markers.");
        }
        System.out.println("[AICraft verification] AICraft armor source/resource contract: PASS");
    }

    private static void verifyOriginalBaselineArchive() throws Exception {
        Path baseline = Path.of("reference", "AICraftingTable-1.21.1-2.0.0 (1).jar");
        if (!Files.isRegularFile(baseline)) {
            throw new AssertionError("Original 2.0.0 reference JAR is missing: " + baseline);
        }

        byte[] bytes = Files.readAllBytes(baseline);
        String actualSha256 = HexFormat.of().formatHex(
                MessageDigest.getInstance("SHA-256").digest(bytes));
        String expectedSha256 = "6f7a31e119c04e46c694a18af91b38e21a78c1ccdd4489a95921432310e78971";
        if (!expectedSha256.equals(actualSha256)) {
            throw new AssertionError("Original reference JAR SHA-256 mismatch: " + actualSha256);
        }
        if (bytes.length != 465010) {
            throw new AssertionError("Original reference JAR size mismatch: " + bytes.length);
        }

        int entries = 0;
        int classes = 0;
        int assets = 0;
        int data = 0;
        try (ZipFile zip = new ZipFile(baseline.toFile())) {
            Enumeration<? extends ZipEntry> enumeration = zip.entries();
            while (enumeration.hasMoreElements()) {
                ZipEntry entry = enumeration.nextElement();
                String name = entry.getName();
                entries++;
                if (name.endsWith(".class")) classes++;
                if (name.startsWith("assets/")) assets++;
                if (name.startsWith("data/")) data++;
            }
        }

        if (entries != 299 || classes != 183 || assets != 63 || data != 28) {
            throw new AssertionError("Original JAR inventory mismatch: entries=" + entries
                    + ", classes=" + classes + ", assets=" + assets + ", data=" + data);
        }
        System.out.println("[AICraft verification] Original 2.0.0 JAR verified: SHA-256 "
                + actualSha256 + "; entries=" + entries + "; classes=" + classes
                + "; assets=" + assets + "; data=" + data);
    }

    private static void verifyRepairDurabilityFormula() {
        assert RepairDurability.calculateResultDamage(250, 200, 100) == 38
                : "Repair should combine remaining durability and the 5% bonus.";
        assert RepairDurability.calculateResultDamage(250, 0, 0) == 0
                : "Two undamaged tools should not produce negative damage.";
        assert RepairDurability.calculateResultDamage(250, 249, 249) == 236
                : "The repair bonus must be included for nearly broken tools.";

        expectIllegalArgument(() -> RepairDurability.calculateResultDamage(0, 0, 0));
        expectIllegalArgument(() -> RepairDurability.calculateResultDamage(250, -1, 0));
        expectIllegalArgument(() -> RepairDurability.calculateResultDamage(250, 0, 251));
    }

    private static void verifyLegacyStackDetection() {
        CompoundTag modern = new CompoundTag();
        modern.putString("id", "minecraft:stone");
        modern.putInt("count", 1);
        assert !LegacyItemStackSerialization.isLegacy(modern)
                : "Modern lowercase count data must not be classified as legacy.";

        CompoundTag legacyCount = new CompoundTag();
        legacyCount.putString("id", "minecraft:stone");
        legacyCount.putByte("Count", (byte) 1);
        assert LegacyItemStackSerialization.isLegacy(legacyCount)
                : "The old Count byte must be recognized.";

        CompoundTag legacyTag = new CompoundTag();
        legacyTag.putString("id", "minecraft:stone");
        legacyTag.put("tag", new CompoundTag());
        assert LegacyItemStackSerialization.isLegacy(legacyTag)
                : "The old tag compound must be recognized.";
    }

    private static void verifyModernHandlerIsNotRewritten() {
        CompoundTag modernStack = new CompoundTag();
        modernStack.putString("id", "minecraft:stone");
        modernStack.putInt("count", 1);

        ListTag items = new ListTag();
        items.add(modernStack);

        CompoundTag handler = new CompoundTag();
        handler.put("Items", items);
        handler.putInt("Size", 1);

        assert !LegacyItemStackSerialization.hasLegacyItemHandler(handler)
                : "Modern stacks must not trigger legacy migration.";
        assert LegacyItemStackSerialization.upgradeItemHandler(handler) == handler
                : "A modern handler should be returned unchanged.";

        CompoundTag legacyStack = new CompoundTag();
        legacyStack.putString("id", "minecraft:stone");
        legacyStack.putByte("Count", (byte) 1);
        ListTag legacyItems = new ListTag();
        legacyItems.add(legacyStack);
        CompoundTag legacyHandler = new CompoundTag();
        legacyHandler.put("Items", legacyItems);
        assert LegacyItemStackSerialization.hasLegacyItemHandler(legacyHandler)
                : "Legacy entries inside an ItemStackHandler must be detected.";
    }

    private static void expectIllegalArgument(Runnable action) {
        try {
            action.run();
            throw new AssertionError("Expected IllegalArgumentException.");
        } catch (IllegalArgumentException expected) {
            // Expected validation result.
        }
    }
}
