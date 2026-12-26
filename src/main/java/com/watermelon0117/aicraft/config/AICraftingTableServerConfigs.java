package com.watermelon0117.aicraft.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Legacy server settings retained for config-file compatibility.
 * AI idea and craft quotas are disabled by RateLimitManager.
 */
public final class AICraftingTableServerConfigs {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.IntValue IDEA_REQUESTS_PER_COOLDOWN;
    public static final ModConfigSpec.IntValue CRAFTS_PER_COOLDOWN;
    public static final ModConfigSpec.ConfigValue<String> COOLDOWN;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        IDEA_REQUESTS_PER_COOLDOWN = builder
                .comment("Legacy compatibility setting; mod-local AI idea request quotas are disabled.")
                .defineInRange("ideaRequestsPerCooldown", -1, -1, Integer.MAX_VALUE);

        CRAFTS_PER_COOLDOWN = builder
                .comment("Legacy compatibility setting; mod-local AI craft quotas are disabled.")
                .defineInRange("craftsPerCooldown", -1, -1, Integer.MAX_VALUE);

        COOLDOWN = builder
                .comment("Legacy compatibility setting; no mod-local AI cooldown is enforced.")
                .define("cooldown", "24h", CooldownDuration::isValid);

        SPEC = builder.build();
    }

    private AICraftingTableServerConfigs() {
    }

    public static long cooldownMillis() {
        return CooldownDuration.parseMillis(COOLDOWN.get());
    }
}
