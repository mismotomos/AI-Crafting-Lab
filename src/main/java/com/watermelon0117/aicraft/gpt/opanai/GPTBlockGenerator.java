package com.watermelon0117.aicraft.gpt.opanai;

import com.mojang.logging.LogUtils;
import com.watermelon0117.aicraft.common.AICraftingTableCommonConfigs;
import com.watermelon0117.aicraft.common.BlockSheet;
import com.watermelon0117.aicraft.common.CrossTexture;
import com.watermelon0117.aicraft.common.ItemStackArray;
import com.watermelon0117.aicraft.common.CraftVariationHistorySavedData.CraftExampleContext;
import com.watermelon0117.aicraft.gpt.GeneratedBlock;
import com.watermelon0117.aicraft.gpt.GeneratedResult;
import com.watermelon0117.aicraft.gpt.BlockOutputIntent;
import org.slf4j.Logger;

import java.util.Base64;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/** Selects and draws one registered generic block shape for the AI crafting result. */
public final class GPTBlockGenerator {
    private static final Logger LOGGER = LogUtils.getLogger();
    private final OpenAIChatClient judge = new OpenAIChatClient(
            "gpt-4.1", 0.0, 1400, BlockJudge.systemPrompt(), "json_object");
    private final GPTImageGenerator images = new GPTImageGenerator();

    public CompletableFuture<Optional<GeneratedBlock>> generate(
            String name, ItemStackArray recipe, String user) {
        return generate(name, recipe, user, "");
    }

    public CompletableFuture<Optional<GeneratedBlock>> generate(
            String name, ItemStackArray recipe, String user, String templateRegistryId) {
        return generate(name, recipe, user, templateRegistryId, CraftExampleContext.none());
    }

    public CompletableFuture<Optional<GeneratedBlock>> generate(
            String name, ItemStackArray recipe, String user, String templateRegistryId,
            CraftExampleContext examples) {
        if (!AICraftingTableCommonConfigs.isOpenAIConfigured()) {
            return CompletableFuture.failedFuture(new IllegalStateException(
                    "Generated block creation requires a local OpenAI API key in the aicraft common config."));
        }
        String[] names = recipe == null ? new String[9] : recipe.getDisplayNames();
        String[] details = recipe == null ? new String[9] : recipe.getDetailedDescriptions();
        String prompt = BlockJudge.buildPrompt(name, names, details, templateRegistryId, examples);

        return judge.chat(prompt, "block", user).thenCompose(raw -> {
            BlockJudge.Plan plan = BlockJudge.parse(raw);
            if (plan == null) {
                return CompletableFuture.completedFuture(Optional.empty());
            }
            // The exact registered template controls structural shape and
            // supported native properties. The model may design the texture,
            // but it cannot overrule source BlockState evidence.
            plan = BlockOutputIntent.enforceTemplateShape(name, templateRegistryId, plan);
            BlockJudge.Plan selectedPlan = plan;
            LOGGER.info("AI block plan for {}: template={}, model={}, kind={}, tool={}, hardness={}",
                    name, templateRegistryId, selectedPlan.model(), selectedPlan.kind(),
                    selectedPlan.tool(), selectedPlan.hardness());
            return draw(name, selectedPlan).thenApply(block ->
                    Optional.of(BlockOutputIntent.applyTemplateProperties(
                            block.withTemplateRegistryId(templateRegistryId), templateRegistryId)));
        });
    }

    private CompletableFuture<GeneratedBlock> draw(String name, BlockJudge.Plan plan) {
        if (plan.isCross()) {
            return images.generateBlockCross(name, BlockImagePrompts.cross(name, plan))
                    .thenApply(encoded -> {
                        byte[] raw = decode(encoded);
                        byte[] texture = CrossTexture.process(raw, "above".equals(plan.attach()), true);
                        return GeneratedBlock.fromResponse(response(plan, Base64.getEncoder().encodeToString(texture),
                                null, null, null)).withVisualDescription(visualPlanSummary(plan));
                    });
        }

        return images.generateBlockSheet(name, BlockImagePrompts.sheet(name, plan))
                .thenApply(encoded -> {
                    var faces = BlockSheet.process(decode(encoded), plan.seeThrough());
                    if (faces.size() != 3) {
                        throw new IllegalStateException("The block texture pipeline did not produce three faces.");
                    }
                    return GeneratedBlock.fromResponse(response(plan, null,
                            Base64.getEncoder().encodeToString(faces.get(0)),
                            Base64.getEncoder().encodeToString(faces.get(1)),
                            Base64.getEncoder().encodeToString(faces.get(2))))
                            .withVisualDescription(visualPlanSummary(plan));
                });
    }

    private static String visualPlanSummary(BlockJudge.Plan plan) {
        StringBuilder summary = new StringBuilder(256);
        summary.append(plan.description());
        if (!plan.top().isBlank()) summary.append(" Top face: ").append(plan.top());
        if (!plan.front().isBlank()) summary.append(" Front face: ").append(plan.front());
        if (!plan.side().isBlank()) summary.append(" Side face: ").append(plan.side());
        String value = summary.toString().replaceAll("\\s+", " ").trim();
        return value.length() > 384 ? value.substring(0, 384) : value;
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
