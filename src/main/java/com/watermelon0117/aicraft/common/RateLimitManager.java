package com.watermelon0117.aicraft.common;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;


/** Server-only compatibility facade; mod-local AI quotas are disabled. */
public final class RateLimitManager {
    private RateLimitManager() {
    }

    /**
     * The owner explicitly disabled all mod-local AI request/craft quotas.
     * This no-op facade is retained so old packet paths and integrations remain
     * source-compatible; provider-side throttling and the separate in-flight
     * duplicate-request guard are not controlled here.
     */
    public static RateLimitSavedData.ConsumeResult tryConsumeIdea(ServerPlayer player) {
        return unlimited();
    }

    public static RateLimitSavedData.ConsumeResult checkCraft(ServerPlayer player) {
        return unlimited();
    }

    public static RateLimitSavedData.ConsumeResult tryConsumeCraft(ServerPlayer player) {
        return unlimited();
    }

    private static RateLimitSavedData.ConsumeResult unlimited() {
        return new RateLimitSavedData.ConsumeResult(true, Integer.MAX_VALUE, 0L);
    }

    /** Deterministic check used by /aicraft debug selftest. */
    public static boolean selfTestUnlimited() {
        RateLimitSavedData.ConsumeResult idea = unlimited();
        RateLimitSavedData.ConsumeResult craft = unlimited();
        RateLimitSavedData.ConsumeResult check = unlimited();
        return idea.allowed() && craft.allowed() && check.allowed()
                && idea.remaining() == Integer.MAX_VALUE
                && craft.remaining() == Integer.MAX_VALUE
                && check.remaining() == Integer.MAX_VALUE
                && idea.retryAfterMillis() == 0L
                && craft.retryAfterMillis() == 0L
                && check.retryAfterMillis() == 0L;
    }

    public static Component ideaLimitMessage(long retryAfterMillis) {
        return Component.translatable(
                "message.aicraft.rate_limit.idea", formatDuration(retryAfterMillis))
                .withStyle(ChatFormatting.RED);
    }

    public static Component craftLimitMessage(long retryAfterMillis) {
        return Component.translatable(
                "message.aicraft.rate_limit.craft", formatDuration(retryAfterMillis))
                .withStyle(ChatFormatting.RED);
    }

    public static void sendCraftLimitMessage(ServerPlayer player,
                                             RateLimitSavedData.ConsumeResult result) {
        player.sendSystemMessage(craftLimitMessage(result.retryAfterMillis()));
    }

    private static Component formatDuration(long retryAfterMillis) {
        long millis = Math.max(1L, retryAfterMillis);
        long totalSeconds = millis / 1_000L + (millis % 1_000L == 0L ? 0L : 1L);
        long days = totalSeconds / 86_400L;
        long hours = totalSeconds % 86_400L / 3_600L;
        long minutes = totalSeconds % 3_600L / 60L;
        long seconds = totalSeconds % 60L;

        MutableComponent result = Component.empty();
        appendTimePart(result, "time.aicraft.days_short", days);
        appendTimePart(result, "time.aicraft.hours_short", hours);
        appendTimePart(result, "time.aicraft.minutes_short", minutes);
        appendTimePart(result, "time.aicraft.seconds_short", seconds);
        if (result.getSiblings().isEmpty()) {
            appendTimePart(result, "time.aicraft.seconds_short", 1L);
        }
        return result;
    }

    private static void appendTimePart(MutableComponent target, String translationKey, long value) {
        if (value <= 0L) {
            return;
        }
        if (!target.getSiblings().isEmpty()) {
            target.append(Component.literal(" "));
        }
        target.append(Component.translatable(translationKey, value));
    }
}
