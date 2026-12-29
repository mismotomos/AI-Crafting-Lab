package com.mismotomos.aicraft.debug;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mismotomos.aicraft.composition.RecipeBatchSampler;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Random recipe diagnostic command.
 *
 * The sampler is a real server-side implementation. Final PASS/FAIL results
 * are intentionally impossible until the production Stage 1 design service
 * installs a verifier. This prevents a test from claiming success merely
 * because a recipe exists or a non-empty source output was assembled.
 */
@EventBusSubscriber(modid = "aicraft")
public final class DegCraftingCommand {
    private static final int DEFAULT_COUNT = 10;
    private static final int MAX_BATCH_SIZE = 100;
    private static final AtomicBoolean ACTIVE_BATCH = new AtomicBoolean(false);

    private static volatile BatchVerifier verifier;

    private DegCraftingCommand() {
    }

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> command = Commands.literal("degcrafting")
                .requires(source -> source.hasPermission(2))
                .executes(context -> run(context.getSource(), DEFAULT_COUNT))
                .then(Commands.argument("count", IntegerArgumentType.integer(1, MAX_BATCH_SIZE))
                        .executes(context -> run(context.getSource(),
                                IntegerArgumentType.getInteger(context, "count"))));
        event.getDispatcher().register(command);
    }

    /**
     * The independent crafting runtime installs this only after it can create
     * and inspect a fresh output using the same service as player crafting.
     */
    public static void installVerifier(BatchVerifier batchVerifier) {
        verifier = Objects.requireNonNull(batchVerifier, "batchVerifier");
    }

    public static boolean isVerifierInstalled() {
        return verifier != null;
    }

    public static void clearVerifier(BatchVerifier expectedVerifier) {
        if (verifier == expectedVerifier) verifier = null;
    }

    private static int run(CommandSourceStack source, int requestedCount) {
        if (!ACTIVE_BATCH.compareAndSet(false, true)) {
            source.sendFailure(Component.literal(
                    "A /degcrafting batch is already running. Wait for its report before starting another."));
            return 0;
        }

        try {
            ServerLevel level = source.getLevel();
            long seed = System.nanoTime();
            RecipeBatchSampler.Batch batch = RecipeBatchSampler.sample(level, requestedCount, seed);

            source.sendSuccess(() -> Component.literal(
                    "=== AICraft recipe batch ==="), false);
            source.sendSuccess(() -> Component.literal(
                    "Seed: " + batch.seed()
                            + " | requested: " + batch.requestedCount()
                            + " | loaded crafting recipes: " + batch.availableCraftingRecipes()
                            + " | sampleable unique recipes: " + batch.selectedCount()
                            + " | rejected/unresolved: " + batch.rejectedRecipeCount()), false);

            for (int i = 0; i < batch.cases().size(); i++) {
                RecipeBatchSampler.RecipeCase sample = batch.cases().get(i);
                final int displayIndex = i + 1;
                source.sendSuccess(() -> Component.literal(
                        "[" + displayIndex + "/" + batch.selectedCount() + "] "
                                + sample.recipeId()
                                + " | expected=" + sample.expectedFamily()
                                + " | oracle=" + sample.expectedItemRegistryId()
                                + " | name=" + sample.expectedDisplayName()), false);
            }

            if (!batch.complete()) {
                source.sendFailure(Component.literal(
                        "INCOMPLETE: only " + batch.selectedCount() + " unique valid recipes could be sampled. "
                                + "No duplicates were added to reach " + requestedCount + "."));
            }

            BatchVerifier activeVerifier = verifier;
            if (activeVerifier == null) {
                source.sendFailure(Component.literal(
                        "INCONCLUSIVE: recipe sampling works, but the clean-room generation/verifier service "
                                + "is not connected yet. No AICraft outputs were claimed as generated or passed."));
                source.sendSuccess(() -> Component.literal(
                        "The listed source outputs are expectation data only; they were not used as AICraft results."),
                        false);
                return batch.selectedCount() > 0 ? 1 : 0;
            }

            int passed = 0;
            int failed = 0;
            int inconclusive = 0;
            for (RecipeBatchSampler.RecipeCase sample : batch.cases()) {
                VerificationResult result;
                try {
                    result = activeVerifier.verify(level, sample);
                    if (result == null) {
                        result = VerificationResult.inconclusive(
                                "Verifier returned no result; no success can be inferred.");
                    }
                } catch (Exception error) {
                    result = VerificationResult.failed(
                            "Verifier exception: " + error.getClass().getSimpleName()
                                    + ": " + safeMessage(error.getMessage()));
                }

                switch (result.status()) {
                    case PASS -> passed++;
                    case FAIL -> failed++;
                    case INCONCLUSIVE -> inconclusive++;
                }

                String line = sample.recipeId() + " | " + result.status()
                        + " | " + safeMessage(result.summary());
                if (result.status() == Status.PASS) {
                    source.sendSuccess(() -> Component.literal(line), false);
                } else {
                    source.sendFailure(Component.literal(line));
                }
            }

            final int passCount = passed;
            final int failCount = failed;
            final int inconclusiveCount = inconclusive;
            source.sendSuccess(() -> Component.literal(
                    "=== Batch result: PASS " + passCount
                            + " | FAIL " + failCount
                            + " | INCONCLUSIVE " + inconclusiveCount
                            + " | sampled " + batch.selectedCount()
                            + "/" + batch.requestedCount() + " ==="), true);

            return failed == 0 && inconclusive == 0 && batch.complete() ? 1 : 0;
        } catch (RuntimeException error) {
            source.sendFailure(Component.literal(
                    "Batch could not run: " + error.getClass().getSimpleName()
                            + ": " + safeMessage(error.getMessage())));
            return 0;
        } finally {
            ACTIVE_BATCH.set(false);
        }
    }

    private static String safeMessage(String value) {
        if (value == null || value.isBlank()) return "(no details)";
        String normalized = value.replace('\n', ' ').replace('\r', ' ').trim();
        return normalized.length() > 300 ? normalized.substring(0, 297) + "..." : normalized;
    }

    public enum Status {
        PASS,
        FAIL,
        INCONCLUSIVE
    }

    public record VerificationResult(Status status, String summary) {
        public VerificationResult {
            Objects.requireNonNull(status, "status");
            summary = summary == null ? "" : summary;
        }

        public static VerificationResult passed(String summary) {
            return new VerificationResult(Status.PASS, summary);
        }

        public static VerificationResult failed(String summary) {
            return new VerificationResult(Status.FAIL, summary);
        }

        public static VerificationResult inconclusive(String summary) {
            return new VerificationResult(Status.INCONCLUSIVE, summary);
        }
    }

    @FunctionalInterface
    public interface BatchVerifier {
        /**
         * Must invoke the same Stage 1 design/generation/inspection pipeline as
         * a player's craft. The recipe output is an oracle only. This method
         * must not mutate player inventories, world blocks or recipe data.
         */
        VerificationResult verify(ServerLevel level, RecipeBatchSampler.RecipeCase sample);
    }
}
