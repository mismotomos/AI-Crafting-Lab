package com.watermelon0117.aicraft.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Server-authoritative rate-limit settings shared by dedicated and integrated servers.
 */
public final class AICraftingTableServerConfigs {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.IntValue IDEA_REQUESTS_PER_COOLDOWN;
    public static final ModConfigSpec.IntValue CRAFTS_PER_COOLDOWN;
    public static final ModConfigSpec.ConfigValue<String> COOLDOWN;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        IDEA_REQUESTS_PER_COOLDOWN = builder
                .comment("Legacy compatibility setting. -1 means unlimited; AI crafting no longer consumes request quotas.")
                .defineInRange("ideaRequestsPerCooldown", -1, -1, Integer.MAX_VALUE);

        CRAFTS_PER_COOLDOWN = builder
                .comment("Legacy compatibility setting. -1 means unlimited; AI crafting no longer consumes craft quotas.")
                .defineInRange("craftsPerCooldown", -1, -1, Integer.MAX_VALUE);

        COOLDOWN = builder
                .comment("Legacy compatibility setting. Cooldowns are disabled and this value is ignored.")
                .define("cooldown", "1s", CooldownDuration::isValid);

        SPEC = builder.build();
    }

    private AICraftingTableServerConfigs() {
    }

    public static long cooldownMillis() {
        return CooldownDuration.parseMillis(COOLDOWN.get());
    }
}
