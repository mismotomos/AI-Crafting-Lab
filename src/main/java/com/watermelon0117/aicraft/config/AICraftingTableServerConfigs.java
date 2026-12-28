package com.watermelon0117.aicraft.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Server-authoritative compatibility limits shared by dedicated and integrated servers.
 * A value of -1 disables a limit; limits are disabled by default.
 */
public final class AICraftingTableServerConfigs {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.IntValue IDEA_REQUESTS_PER_COOLDOWN;
    public static final ModConfigSpec.IntValue CRAFTS_PER_COOLDOWN;
    public static final ModConfigSpec.ConfigValue<String> COOLDOWN;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        IDEA_REQUESTS_PER_COOLDOWN = builder
                .comment("Maximum accepted AI idea-generation requests per player during one cooldown window.",
                        "An accepted request is counted even if the AI service later returns an error.",
                        "Default -1 disables this legacy compatibility limit. Set a positive value to enable it.")
                .defineInRange("ideaRequestsPerCooldown", -1, -1, Integer.MAX_VALUE);

        CRAFTS_PER_COOLDOWN = builder
                .comment("Maximum AI-item crafts per player during one cooldown window.",
                        "Default -1 disables this legacy compatibility limit; AICraft has no daily craft cap.",
                        "Set a positive value only when a server owner explicitly wants a craft quota.")
                .defineInRange("craftsPerCooldown", -1, -1, Integer.MAX_VALUE);

        COOLDOWN = builder
                .comment("Cooldown window used only when a positive legacy limit is configured.",
                        "Use a positive integer followed by s, m, h, or d, for example 30m or 24h.")
                .define("cooldown", "24h", CooldownDuration::isValid);

        SPEC = builder.build();
    }

    private AICraftingTableServerConfigs() {
    }

    public static long cooldownMillis() {
        return CooldownDuration.parseMillis(COOLDOWN.get());
    }
}
