package com.watermelon0117.aicraft.common;

import com.watermelon0117.aicraft.crafting.AIToolRepairRecipe;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

/**
 * Dependency-free regression checks for logic which can be tested without
 * launching a Minecraft client or dedicated server.
 */
public final class VerificationSuite {
    private VerificationSuite() {
    }

    public static void main(String[] args) {
        verifyRepairDurabilityFormula();
        verifyLegacyStackDetection();
        verifyModernHandlerIsNotRewritten();
        System.out.println("[AICraft verification] All focused regression checks passed.");
    }

    private static void verifyRepairDurabilityFormula() {
        assert AIToolRepairRecipe.calculateResultDamage(250, 200, 100) == 38
                : "Repair should combine remaining durability and the 5% bonus.";
        assert AIToolRepairRecipe.calculateResultDamage(250, 0, 0) == 0
                : "Two undamaged tools should not produce negative damage.";
        assert AIToolRepairRecipe.calculateResultDamage(250, 249, 249) == 236
                : "The repair bonus must be included for nearly broken tools.";

        expectIllegalArgument(() -> AIToolRepairRecipe.calculateResultDamage(0, 0, 0));
        expectIllegalArgument(() -> AIToolRepairRecipe.calculateResultDamage(250, -1, 0));
        expectIllegalArgument(() -> AIToolRepairRecipe.calculateResultDamage(250, 0, 251));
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
