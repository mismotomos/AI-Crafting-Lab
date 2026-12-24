package com.watermelon0117.aicraft.crafting;

/**
 * Pure durability math shared by the repair recipe and dependency-free checks.
 * This class intentionally has no Minecraft runtime dependencies.
 */
public final class RepairDurability {
    private RepairDurability() {
    }

    /**
     * Original repair rule: combine both remaining-durability values, then add
     * the 5% bonus and cap the result at full durability.
     */
    public static int calculateResultDamage(int maxDamage, int firstDamage, int secondDamage) {
        if (maxDamage <= 0 || firstDamage < 0 || secondDamage < 0
                || firstDamage > maxDamage || secondDamage > maxDamage) {
            throw new IllegalArgumentException("Invalid tool durability values.");
        }
        int remainingDurability = (maxDamage - firstDamage)
                + (maxDamage - secondDamage)
                + maxDamage * 5 / 100;
        return Math.max(0, maxDamage - remainingDurability);
    }
}
