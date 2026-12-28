package com.watermelon0117.aicraft.common;

import com.watermelon0117.aicraft.config.AICraftingTableServerConfigs;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.Objects;

/**
 * Server-only facade for optional, explicitly configured legacy AI request limits.
 * Negative values disable a limit and avoid creating or reading SavedData.
 */
public final class RateLimitManager {
    private static final RateLimitSavedData.ConsumeResult UNLIMITED =
            new RateLimitSavedData.ConsumeResult(true, Integer.MAX_VALUE, 0L);

    private RateLimitManager() {
    }

    public static RateLimitSavedData.ConsumeResult tryConsumeIdea(ServerPlayer player) {
        int limit = AICraftingTableServerConfigs.IDEA_REQUESTS_PER_COOLDOWN.get();
        if (limit < 0) {
            return UNLIMITED;
        }
        return RateLimitSavedData.tryConsumeIdea(
                server(player), player.getUUID(), limit,
                AICraftingTableServerConfigs.cooldownMillis());
    }

    public static RateLimitSavedData.ConsumeResult checkCraft(ServerPlayer player) {
        int limit = AICraftingTableServerConfigs.CRAFTS_PER_COOLDOWN.get();
        if (limit < 0) {
            return UNLIMITED;
        }
        return RateLimitSavedData.checkCraft(
                server(player), player.getUUID(), limit,
                AICraftingTableServerConfigs.cooldownMillis());
    }

    public static RateLimitSavedData.ConsumeResult tryConsumeCraft(ServerPlayer player) {
        int limit = AICraftingTableServerConfigs.CRAFTS_PER_COOLDOWN.get();
        if (limit < 0) {
            return UNLIMITED;
        }
        return RateLimitSavedData.tryConsumeCraft(
                server(player), player.getUUID(), limit,
                AICraftingTableServerConfigs.cooldownMillis());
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

    private static MinecraftServer server(ServerPlayer player) {
        return Objects.requireNonNull(player.getServer(), "Server player is not attached to a server");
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
