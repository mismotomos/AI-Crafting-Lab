package com.watermelon0117.aicraft.common;

import com.watermelon0117.aicraft.crafting.RepairDurability;
import com.watermelon0117.aicraft.gpt.GeneratedItem;
import com.watermelon0117.aicraft.gpt.GeneratedItemClassRegistry;
import com.watermelon0117.aicraft.items.AICraftArmorItem;
import com.watermelon0117.aicraft.items.MainItem;
import com.watermelon0117.aicraft.init.ItemInit;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import com.watermelon0117.aicraft.gpt.opanai.RecipeShapeMatcher;
import com.watermelon0117.aicraft.gpt.opanai.ItemResult;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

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
        verifyRepairDurabilityFormula();
        verifyAdaptiveTextureResolutions();
        verifyVisualArchitectResponseCompatibility();
        verifyRecipeIntentAndPatterns();
        verifyAICraftArmorAdapters();
        verifyLegacyStackDetection();
        verifyModernHandlerIsNotRewritten();
        verifyOriginalBaselineArchive();
        System.out.println("[AICraft verification] All focused regression checks passed.");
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
        assert "Pickaxe".equals(RecipeShapeMatcher.match(mixedPickaxe).shapeName())
                : "Three different head materials should match the pickaxe silhouette.";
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

        String[] helmet = {
                "minecraft:iron_ingot", "minecraft:iron_ingot", "minecraft:iron_ingot",
                "minecraft:iron_ingot", "empty", "minecraft:iron_ingot",
                "empty", "empty", "empty"
        };
        assert "Helmet".equals(RecipeShapeMatcher.match(helmet, "Iron Helmet").shapeName())
                : "A helmet silhouette plus a helmet name should classify as armor.";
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

    private static void verifyAICraftArmorAdapters() {
        verifyArmorAdapter(
                "minecraft:iron_helmet", "Iron Helmet", EquipmentSlot.HEAD,
                new int[]{0, 1, 2, 3, 5}, ItemInit.MAIN_HELMET.get());
        verifyArmorAdapter(
                "minecraft:iron_chestplate", "Iron Chestplate", EquipmentSlot.CHEST,
                new int[]{0, 2, 3, 4, 5, 6, 7, 8}, ItemInit.MAIN_CHESTPLATE.get());
        verifyArmorAdapter(
                "minecraft:iron_leggings", "Iron Leggings", EquipmentSlot.LEGS,
                new int[]{0, 1, 2, 3, 5, 6, 8}, ItemInit.MAIN_LEGGINGS.get());
        verifyArmorAdapter(
                "minecraft:iron_boots", "Iron Boots", EquipmentSlot.FEET,
                new int[]{0, 2, 3, 5}, ItemInit.MAIN_BOOTS.get());

        // The output bases are adapters, not templates. The complete runtime
        // catalogue must not recursively select one of its own output classes.
        if (GeneratedItemClassRegistry.isAllowedItemImplementation(ItemInit.MAIN_HELMET.get())
                || GeneratedItemClassRegistry.isAllowedItemImplementation(ItemInit.MAIN_CHESTPLATE.get())
                || GeneratedItemClassRegistry.isAllowedItemImplementation(ItemInit.MAIN_LEGGINGS.get())
                || GeneratedItemClassRegistry.isAllowedItemImplementation(ItemInit.MAIN_BOOTS.get())) {
            throw new AssertionError("AICraft armor adapters must not appear as external templates.");
        }

        // A boot template cannot satisfy a helmet recipe, even though both
        // outputs are valid ArmorItems and expose real armor attributes.
        ItemStack[] helmetGrid = armorGrid(new int[]{0, 1, 2, 3, 5});
        ItemStack mismatch = GeneratedItem.makeItem(
                armorResult("minecraft:iron_boots"), "fixture_helmet_from_boots",
                "Iron Helmet", new ItemStackArray(helmetGrid));
        if (!(mismatch.getItem() instanceof ArmorItem mismatchArmor)
                || mismatchArmor.getEquipmentSlot() != EquipmentSlot.FEET) {
            throw new AssertionError("The mismatched registered template should retain its real output slot.");
        }
        var mismatchData = MainItem.getAICraftData(mismatch);
        if (!"missing".equals(mismatchData.getString("mechanicStatus"))
                || !"MISSING".equals(mismatchData.getString("equipmentStatus"))
                || !mismatchData.getString("equipmentFailureReason").contains("recipe requests head")) {
            throw new AssertionError("A slot-mismatched armor template must stay RED/MISSING.");
        }

        System.out.println("[AICraft verification] Four functional armor adapters + slot mismatch: PASS");
    }

    private static void verifyArmorAdapter(
            String templateId, String name, EquipmentSlot expectedSlot,
            int[] occupiedSlots, Item expectedAICraftItem) {
        ItemStack[] grid = armorGrid(occupiedSlots);
        ItemStack output = GeneratedItem.makeItem(
                armorResult(templateId), "fixture_" + expectedSlot.getName(), name,
                new ItemStackArray(grid));

        if (!(output.getItem() instanceof AICraftArmorItem)
                || !(output.getItem() instanceof ArmorItem armor)) {
            throw new AssertionError(name + " must use a real fresh AICraft ArmorItem output.");
        }
        Item template = BuiltInRegistries.ITEM.getOptional(
                ResourceLocation.parse(templateId)).orElseThrow();
        if (output.getItem() == template || output.getItem() != expectedAICraftItem) {
            throw new AssertionError(name + " must use its dedicated AICraft output adapter, not its template.");
        }
        if (armor.getEquipmentSlot() != expectedSlot) {
            throw new AssertionError(name + " has the wrong equipment slot: " + armor.getEquipmentSlot());
        }
        if (!MainItem.isMainItem(output)) {
            throw new AssertionError(name + " must be recognized by existing AICraft inventory/persistence paths.");
        }
        if (output.getMaxDamage() <= 0 || output.getDamageValue() != 0) {
            throw new AssertionError(name + " must have real armor durability and a clean new state.");
        }
        if (output.getOrDefault(DataComponents.MAX_STACK_SIZE, 64) != 1) {
            throw new AssertionError(name + " must be a single-stack wearable item.");
        }
        if (output.getAttributeModifiers() == null
                || output.getAttributeModifiers().modifiers().isEmpty()) {
            throw new AssertionError(name + " must expose real effective armor attribute modifiers.");
        }

        var data = MainItem.getAICraftData(output);
        if (!"verified".equals(data.getString("mechanicStatus"))
                || !"APPLIED".equals(data.getString("equipmentStatus"))
                || !expectedSlot.getName().equals(data.getString("equipmentSlot"))
                || !templateId.equals(data.getString("equipmentTemplateRegistryId"))) {
            throw new AssertionError(name + " failed the exact slot/adapter provenance checks: " + data);
        }
    }

    private static ItemResult armorResult(String templateId) {
        ItemResult result = new ItemResult();
        result.implementation_type = "item";
        result.implementation_id = templateId;
        result.texture_resolution = 16;
        result.texture_resolution_reason = "Default Minecraft inventory-scale 16x16 icon.";
        return result;
    }

    private static ItemStack[] armorGrid(int[] occupiedSlots) {
        ItemStack[] grid = new ItemStack[9];
        for (int i = 0; i < grid.length; i++) grid[i] = ItemStack.EMPTY;
        for (int slot : occupiedSlots) grid[slot] = new ItemStack(Items.IRON_INGOT);
        return grid;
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
