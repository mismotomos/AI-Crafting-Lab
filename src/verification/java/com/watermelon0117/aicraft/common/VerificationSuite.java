package com.watermelon0117.aicraft.common;

import com.watermelon0117.aicraft.crafting.RepairDurability;
import com.watermelon0117.aicraft.gpt.opanai.RecipeShapeMatcher;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        verifyRepairDurabilityFormula();
        verifyMixedMaterialPickaxeMatching();
        verifyLegacyStackDetection();
        verifyModernHandlerIsNotRewritten();
        verifyOriginalBaselineArchive();
        System.out.println("[AICraft verification] All focused regression checks passed.");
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

    private static void verifyMixedMaterialPickaxeMatching() {
        ItemStack[] grid = emptyGrid();
        Item materialA = new Item(new Item.Properties());
        Item materialB = new Item(new Item.Properties());
        Item materialC = new Item(new Item.Properties());
        grid[0] = new ItemStack(materialA);
        grid[1] = new ItemStack(materialB);
        grid[2] = new ItemStack(materialC);
        // The two handles deliberately use different unregistered mod-like
        // implementation classes. Their display names and registry IDs are
        // not needed for this exact stack-based shape check.
        grid[4] = new ItemStack(new TestRodItem());
        grid[7] = new ItemStack(new TestShaftItem());

        RecipeShapeMatcher.Match mixed = RecipeShapeMatcher.match(grid);
        assert mixed != null && "Pickaxe".equals(mixed.shapeName())
                : "Three distinct untagged Item identities and two different handle implementations must match.";

        // Existing same-material vanilla pickaxes must remain supported.
        grid[0] = new ItemStack(Items.IRON_INGOT);
        grid[1] = new ItemStack(Items.IRON_INGOT);
        grid[2] = new ItemStack(Items.IRON_INGOT);
        grid[4] = new ItemStack(Items.STICK);
        grid[7] = new ItemStack(Items.STICK);
        RecipeShapeMatcher.Match vanilla = RecipeShapeMatcher.match(grid);
        assert vanilla != null && "Pickaxe".equals(vanilla.shapeName())
                : "The original same-material pickaxe recipe must remain valid.";

        // An existing tool or wearable must not be reclassified as a material.
        grid[0] = new ItemStack(Items.WOODEN_PICKAXE);
        grid[1] = new ItemStack(materialB);
        grid[2] = new ItemStack(materialC);
        assert RecipeShapeMatcher.match(grid) == null
                : "A damageable/tool item must not be accepted as a pickaxe-head material.";

        grid[0] = new ItemStack(Items.LEATHER_HELMET);
        assert RecipeShapeMatcher.match(grid) == null
                : "A wearable item must not be accepted as a pickaxe-head material.";
    }

    private static ItemStack[] emptyGrid() {
        ItemStack[] grid = new ItemStack[9];
        java.util.Arrays.fill(grid, ItemStack.EMPTY);
        return grid;
    }

    private static final class TestRodItem extends Item {
        private TestRodItem() {
            super(new Item.Properties());
        }
    }

    private static final class TestShaftItem extends Item {
        private TestShaftItem() {
            super(new Item.Properties());
        }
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
