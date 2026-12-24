package com.watermelon0117.aicraft.gpt.opanai;

import com.mojang.logging.LogUtils;
import com.watermelon0117.aicraft.common.AICraftingTableCommonConfigs;
import com.watermelon0117.aicraft.common.BlockSheet;
import com.watermelon0117.aicraft.common.CrossTexture;
import com.watermelon0117.aicraft.common.ItemStackArray;
import com.watermelon0117.aicraft.gpt.GeneratedBlock;
import com.watermelon0117.aicraft.gpt.GeneratedResult;
import org.slf4j.Logger;

import java.util.Base64;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/** Selects and draws one registered generic block shape for the AI crafting result. */
public final class GPTBlockGenerator {
    private static final Logger LOGGER = LogUtils.getLogger();
    private final OpenAIChatClient judge = new OpenAIChatClient(
            AICraftingTableCommonConfigs.chatModel("gpt-4.1"), 0.0, 1400, BlockJudge.systemPrompt(), "json_object");
    private final GPTImageGenerator images = new GPTImageGenerator();

    public CompletableFuture<Optional<GeneratedBlock>> generate(
            String name, ItemStackArray recipe, String user) {
        return generate(name, recipe, user, "");
    }

    public CompletableFuture<Optional<GeneratedBlock>> generate(
            String name, ItemStackArray recipe, String user, String liveRecipeKnowledge) {
        return generate(name, recipe, user, liveRecipeKnowledge, "");
    }

    public CompletableFuture<Optional<GeneratedBlock>> generate(
            String name, ItemStackArray recipe, String user,
            String liveRecipeKnowledge, String customPrompt) {
        // BUILTIN uses the same OpenAI-compatible chat client configured for Qwen3.
        // Keep only texture drawing local; the block plan itself must come from the model.
        if (!AICraftingTableCommonConfigs.isOpenAIConfigured()) {
            return CompletableFuture.failedFuture(new IllegalStateException(
                    "Generated block creation requires the bundled neural AI package or a configured remote provider."));
        }
        String[] names = recipe == null ? new String[9] : recipe.getDisplayNames();
        String[] details = recipe == null ? new String[9] : recipe.getPromptDescriptions();
        String prompt = BlockJudge.buildPrompt(name, names, details, liveRecipeKnowledge, customPrompt);

        return judge.chat(prompt, "block", user).thenCompose(raw -> {
            BlockJudge.Plan plan = BlockJudge.parse(raw);
            if (plan == null) {
                return CompletableFuture.completedFuture(Optional.empty());
            }
            LOGGER.info("AI block plan for {}: model={}, kind={}, tool={}, hardness={}",
                    name, plan.model(), plan.kind(), plan.tool(), plan.hardness());
            return draw(name, recipe, plan).thenApply(Optional::of);
        });
    }

    private CompletableFuture<GeneratedBlock> draw(
            String name, ItemStackArray recipe, BlockJudge.Plan plan) {
        if (plan.isCross()) {
            return images.generateBlockCross(name, BlockImagePrompts.cross(name, plan), recipe)
                    .thenApply(encoded -> {
                        byte[] raw = decode(encoded);
                        byte[] texture = CrossTexture.process(raw, "above".equals(plan.attach()), true);
                        return GeneratedBlock.fromResponse(response(plan, Base64.getEncoder().encodeToString(texture),
                                null, null, null));
                    });
        }

        return images.generateBlockSheet(
                        name, BlockImagePrompts.sheet(name, plan), recipe, plan.seeThrough())
                .thenApply(encoded -> {
                    var faces = BlockSheet.process(decode(encoded), plan.seeThrough());
                    if (faces.size() != 3) {
                        throw new IllegalStateException("The block texture pipeline did not produce three faces.");
                    }
                    return GeneratedBlock.fromResponse(response(plan, null,
                            Base64.getEncoder().encodeToString(faces.get(0)),
                            Base64.getEncoder().encodeToString(faces.get(1)),
                            Base64.getEncoder().encodeToString(faces.get(2))));
                });
    }

    private static byte[] decode(String encoded) {
        if (encoded == null || encoded.isBlank()) {
            throw new IllegalArgumentException("The image service returned no block texture.");
        }
        return Base64.getDecoder().decode(encoded);
    }

    private static GeneratedResult.Response response(
            BlockJudge.Plan plan, String crossTexture, String top, String front, String side) {
        return new GeneratedResult.Response(
                "block", null, null,
                plan.model(), plan.kind(), plan.tool(), plan.hardness(),
                plan.light(), plan.sound(), plan.flammable(), plan.count(), plan.shapeless(),
                crossTexture, top, front, side, plan.attach());
    }
}
