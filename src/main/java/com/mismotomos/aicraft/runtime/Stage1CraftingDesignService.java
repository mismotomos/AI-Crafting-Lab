package com.mismotomos.aicraft.runtime;

import com.mismotomos.aicraft.composition.CraftIntentAnalyzer;
import com.mismotomos.aicraft.composition.ExtensibleTemplateCatalog;
import com.mismotomos.aicraft.composition.RecipeBatchSampler;
import com.mismotomos.aicraft.composition.Stage1DecisionPlanner;
import com.mismotomos.aicraft.debug.DegCraftingCommand;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * First connected Stage 1 vertical slice:
 * real nine-slot snapshot -> deterministic intent -> live template decision
 * -> fresh AICraft-owned output -> read-back provenance/mechanic checks.
 *
 * This first slice intentionally supports only ordinary generic items backed
 * by an exact vanilla base Item template with no detected specialized facts or
 * required state transfers. Other families fail closed until their own
 * first-party output adapter and behavior tests are implemented.
 */
public final class Stage1CraftingDesignService {
    private static final String BASIC_OUTPUT_KIND = "aicraft:item/standard";
    private static final String BASIC_ADAPTER_ID = "aicraft:adapter/basic_item";

    private Stage1CraftingDesignService() {
    }

    public enum Status {
        READY,
        AMBIGUOUS,
        UNKNOWN,
        MISSING,
        FAILED
    }

    public record DesignResult(
            Status status,
            Stage1DecisionPlanner.Plan plan,
            ItemStack output,
            String generatedId,
            String explanation
    ) {
        public DesignResult {
            Objects.requireNonNull(status, "status");
            output = output == null ? ItemStack.EMPTY : output.copy();
            generatedId = generatedId == null ? "" : generatedId;
            explanation = explanation == null ? "" : explanation;
        }

        @Override
        public ItemStack output() {
            return output.copy();
        }
    }

    public static DesignResult design(LiveRecipeSnapshot snapshot) {
        Objects.requireNonNull(snapshot, "snapshot");
        return design(snapshot, snapshot.requestedName());
    }

    public static DesignResult design(LiveRecipeSnapshot snapshot, String requestedDisplayName) {
        Objects.requireNonNull(snapshot, "snapshot");
        LiveTemplateCatalogBridge.Snapshot registry = LiveTemplateCatalogBridge.current();
        Stage1DecisionPlanner planner = new Stage1DecisionPlanner(registry.catalogue());
        Stage1DecisionPlanner.Plan plan = planner.plan(snapshot.intentGrid());

        if (!snapshot.unknownFacts().isEmpty()) {
            return new DesignResult(Status.UNKNOWN, plan, ItemStack.EMPTY, "",
                    "Required recipe facts could not be read: " + String.join("; ", snapshot.unknownFacts()));
        }
        if (plan.status() == Stage1DecisionPlanner.Status.AMBIGUOUS) {
            return new DesignResult(Status.AMBIGUOUS, plan, ItemStack.EMPTY, "", plan.explanation());
        }
        if (plan.status() == Stage1DecisionPlanner.Status.UNKNOWN) {
            return new DesignResult(Status.UNKNOWN, plan, ItemStack.EMPTY, "", plan.explanation());
        }
        if (plan.status() != Stage1DecisionPlanner.Status.READY_FOR_OUTPUT_CREATION) {
            return new DesignResult(Status.MISSING, plan, ItemStack.EMPTY, "", plan.explanation());
        }

        // Do not downgrade any specialized family to a generic item. This
        // vertical slice is intentionally narrow and honest.
        if (plan.intent().intent() != CraftIntentAnalyzer.Intent.GENERAL_ITEM
                || !BASIC_OUTPUT_KIND.equals(plan.outputKind())) {
            return new DesignResult(Status.MISSING, plan, ItemStack.EMPTY, "",
                    "No connected fresh-output adapter exists yet for intent "
                            + plan.intent().intent() + " / " + plan.outputKind() + ".");
        }
        if (!plan.requiredStateTransfers().isEmpty()) {
            return new DesignResult(Status.MISSING, plan, ItemStack.EMPTY, "",
                    "The selected base-item adapter cannot yet preserve required state transfers: "
                            + plan.requiredStateTransfers());
        }

        ExtensibleTemplateCatalog.Decision decision = plan.templateDecision();
        if (decision == null || decision.selected().isEmpty() || decision.selectedAdapter().isEmpty()) {
            return new DesignResult(Status.MISSING, plan, ItemStack.EMPTY, "",
                    "The planner did not select one exact template and fresh-output adapter.");
        }
        ExtensibleTemplateCatalog.Template selected = decision.selected().orElseThrow();
        ExtensibleTemplateCatalog.Adapter adapter = decision.selectedAdapter().orElseThrow();
        if (!BASIC_ADAPTER_ID.equals(adapter.id())
                || adapter.sourceKind() != ExtensibleTemplateCatalog.RegistryKind.ITEM
                || !adapter.createsFreshAICraftOutput()) {
            return new DesignResult(Status.MISSING, plan, ItemStack.EMPTY, "",
                    "The selected route is not the reviewed basic AICraft output adapter.");
        }

        ResourceLocation templateId = ResourceLocation.tryParse(selected.registryId());
        Item template = templateId == null
                ? null : BuiltInRegistries.ITEM.getOptional(templateId).orElse(null);
        if (template == null || !registry.genericItemTemplateIds().contains(selected.registryId())
                || !LiveTemplateCatalogBridge.supportsGenericItemAdapter(template)) {
            return new DesignResult(Status.MISSING, plan, ItemStack.EMPTY, "",
                    "The selected template does not pass live generic-item callback/component safety checks.");
        }

        String displayName = safeDisplayName(requestedDisplayName);
        if (displayName.isBlank()) {
            return new DesignResult(Status.FAILED, plan, ItemStack.EMPTY, "",
                    "A generated item requires a non-empty display name.");
        }

        String generatedId = UUID.randomUUID().toString().replace("-", "");
        ItemStack output = new ItemStack(Stage1RuntimeBootstrap.GENERATED_OUTPUT.get());
        if (output.isEmpty() || output.getItem() == template
                || snapshot.slots().stream().anyMatch(slot ->
                        !slot.stack().isEmpty() && slot.stack().getItem() == output.getItem())) {
            return new DesignResult(Status.FAILED, plan, ItemStack.EMPTY, "",
                    "The selected adapter did not produce an output distinct from every source item/template.");
        }

        writeProvenance(output, generatedId, displayName, snapshot, plan, selected, adapter);
        output.set(DataComponents.CUSTOM_NAME, Component.literal(displayName));
        output.set(DataComponents.LORE, ItemLore.EMPTY.withLineAdded(
                Component.literal("AICraft Stage 1 · ordinary base item; no special mechanic requested")
                        .withStyle(ChatFormatting.GRAY)));

        if (!verifyFreshOutput(output, generatedId, selected.registryId(), adapter.id(),
                snapshot.fingerprint(), displayName)) {
            return new DesignResult(Status.FAILED, plan, ItemStack.EMPTY, "",
                    "Fresh-output read-back did not match the selected template, adapter or recipe provenance.");
        }
        return new DesignResult(Status.READY, plan, output, generatedId,
                "Created a new AICraft-owned ordinary item from " + selected.registryId()
                        + " using " + adapter.id() + ".");
    }

    private static void writeProvenance(
            ItemStack output, String generatedId, String displayName,
            LiveRecipeSnapshot snapshot, Stage1DecisionPlanner.Plan plan,
            ExtensibleTemplateCatalog.Template template,
            ExtensibleTemplateCatalog.Adapter adapter) {
        CompoundTag root = new CompoundTag();
        CompoundTag data = new CompoundTag();
        data.putInt("schemaVersion", LiveRecipeSnapshot.CURRENT_SCHEMA);
        data.putString("id", generatedId);
        data.putString("name", displayName);
        data.putString("outputKind", plan.outputKind());
        data.putString("intent", plan.intent().intent().name());
        data.putString("templateRegistryId", template.registryId());
        data.putString("templateJavaClass", String.join(";", template.classLineage().stream().sorted().toList()));
        data.putString("adapterId", adapter.id());
        data.putString("recipeFingerprint", snapshot.fingerprint());
        data.putString("mechanicStatus", "ordinary");
        data.putBoolean("mechanicRequired", false);
        data.putString("transferStatus", "not_required");
        data.putLong("createdAtMillis", System.currentTimeMillis());

        ListTag roles = new ListTag();
        plan.ingredientRoles().entrySet().stream()
                .sorted(java.util.Map.Entry.comparingByKey())
                .forEach(entry -> {
                    CompoundTag role = new CompoundTag();
                    role.putInt("slot", entry.getKey());
                    role.putString("role", entry.getValue());
                    roles.add(role);
                });
        data.put("ingredientRoles", roles);

        ListTag ingredients = new ListTag();
        for (LiveRecipeSnapshot.SlotSnapshot slot : snapshot.slots()) {
            CraftIntentAnalyzer.SlotFact fact = slot.intentFact();
            CompoundTag ingredient = new CompoundTag();
            ingredient.putInt("slot", slot.slot());
            ingredient.putString("registryId", fact.registryId());
            ingredient.putInt("count", fact.count());
            ingredient.putString("materialKey", fact.materialKey());
            ingredient.putInt("materialTier", fact.materialTier());
            ingredient.putBoolean("placeableBlockItem", fact.placeableBlockItem());
            ingredient.putBoolean("hasEnchantments", fact.hasEnchantments());
            ingredient.putString("energyState", slot.energyState().name());
            ingredient.putInt("energyStored", slot.energyStored());
            ingredient.putInt("energyCapacity", slot.energyCapacity());
            ingredient.putString("componentSummary", bounded(slot.componentSummary(), 1_000));
            ingredient.put("tags", stringList(fact.tags()));
            ingredient.put("classLineage", stringList(fact.classNames()));
            ingredient.put("componentKeys", stringList(fact.componentKeys()));
            ingredients.add(ingredient);
        }
        data.put("ingredients", ingredients);
        root.put("stage1", data);

        // AICraft's existing result slot, SpecialItemManager, RecipeManager,
        // creative tab and save/reload logic identify generated outputs from
        // this stable public per-stack identity block.
        CompoundTag aicraft = new CompoundTag();
        aicraft.putString("id", generatedId);
        aicraft.putString("name", displayName);
        aicraft.putString("itemClass", "stage1:generic_item");
        aicraft.putString("implementationType", "stage1");
        aicraft.putString("implementationId", adapter.id());
        aicraft.putString("implementationJavaClass", output.getItem().getClass().getName());
        aicraft.putString("templateRegistryId", template.registryId());
        aicraft.putString("templateJavaClass", String.join(";",
                template.classLineage().stream().sorted().toList()));
        aicraft.putString("outputAdapterId", adapter.id());
        aicraft.putString("outputKind", "item");
        aicraft.putBoolean("mechanicRequired", false);
        aicraft.putBoolean("mechanicVerified", true);
        aicraft.putString("mechanicStatus", "ordinary");
        aicraft.putString("visualStatus", "PLACEHOLDER_PENDING_VISUAL_ARCHITECT");
        aicraft.putInt("textureResolution", 16);
        aicraft.putString("textureResolutionStatus", "NOT_GENERATED");
        root.put("aicraft", aicraft);
        output.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
    }

    public record StampResult(boolean accepted, String explanation) {
        public StampResult {
            explanation = explanation == null ? "" : explanation;
        }
    }

    /**
     * Adds the Stage 1 recipe/template proof to a MainItem created by the
     * existing Visual Architect pipeline. The existing AICraft metadata,
     * generated ID, PNG route, texture status and transfer ledger are preserved.
     */
    public static StampResult stampVisualArchitectOutput(
            LiveRecipeSnapshot snapshot, Stage1DecisionPlanner.Plan plan,
            String requiredTemplateId, ItemStack generatedOutput) {
        if (snapshot == null || plan == null || generatedOutput == null || generatedOutput.isEmpty()) {
            return new StampResult(false, "Missing snapshot, accepted plan or generated output.");
        }
        if (plan.status() != Stage1DecisionPlanner.Status.READY_FOR_OUTPUT_CREATION
                || plan.intent().intent() != CraftIntentAnalyzer.Intent.GENERAL_ITEM
                || !BASIC_OUTPUT_KIND.equals(plan.outputKind())
                || !plan.requiredStateTransfers().isEmpty()) {
            return new StampResult(false,
                    "The recipe requires an output family or state transfer not covered by the Stage 1 generic adapter.");
        }
        if (plan.templateDecision() == null
                || plan.templateDecision().selected().isEmpty()
                || plan.templateDecision().selectedAdapter().isEmpty()) {
            return new StampResult(false, "The Stage 1 planner did not select one exact template/adapter.");
        }
        ExtensibleTemplateCatalog.Template template =
                plan.templateDecision().selected().orElseThrow();
        ExtensibleTemplateCatalog.Adapter adapter =
                plan.templateDecision().selectedAdapter().orElseThrow();
        if (!template.registryId().equals(requiredTemplateId)
                || !BASIC_ADAPTER_ID.equals(adapter.id())
                || adapter.sourceKind() != ExtensibleTemplateCatalog.RegistryKind.ITEM
                || !adapter.createsFreshAICraftOutput()) {
            return new StampResult(false,
                    "The generated item does not match the exact Stage 1-selected template and adapter.");
        }
        if (!(generatedOutput.getItem() instanceof com.watermelon0117.aicraft.items.MainItem)
                || !com.watermelon0117.aicraft.items.MainItem.isMainItem(generatedOutput)) {
            return new StampResult(false,
                    "The existing Visual Architect route did not create an AICraft MainItem.");
        }

        CompoundTag root = generatedOutput.getOrDefault(
                DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        CompoundTag aicraft = root.getCompound("aicraft").copy();
        String generatedId = aicraft.getString("id");
        String generatedName = aicraft.getString("name");
        String actualTemplate = aicraft.getString("templateRegistryId");
        String actualOutputAdapter = aicraft.getString("outputAdapterId");
        String expectedOutputAdapter = "trusted_output:aicraft:stage1_generic_item";
        if (generatedId.isBlank() || generatedName.isBlank()
                || !generatedId.equals(com.watermelon0117.aicraft.items.MainItem.getID(generatedOutput))
                || !template.registryId().equals(actualTemplate)
                || !expectedOutputAdapter.equals(actualOutputAdapter)
                || !"item".equals(aicraft.getString("outputKind"))) {
            return new StampResult(false,
                    "Visual Architect output failed exact template/adapter/identity validation. "
                            + "template=" + actualTemplate + ", adapter=" + actualOutputAdapter);
        }
        if (aicraft.getBoolean("mechanicRequired") && !aicraft.getBoolean("mechanicVerified")) {
            return new StampResult(false,
                    "The selected output declares a mechanic that its AICraft adapter did not verify.");
        }

        CompoundTag data = new CompoundTag();
        data.putInt("schemaVersion", LiveRecipeSnapshot.CURRENT_SCHEMA);
        data.putString("id", generatedId);
        data.putString("name", generatedName);
        data.putString("outputKind", plan.outputKind());
        data.putString("intent", plan.intent().intent().name());
        data.putString("templateRegistryId", template.registryId());
        data.putString("templateJavaClass", String.join(";",
                template.classLineage().stream().sorted().toList()));
        data.putString("adapterId", adapter.id());
        data.putString("visualOutputAdapterId", actualOutputAdapter);
        data.putString("recipeFingerprint", snapshot.fingerprint());
        data.putString("mechanicStatus", "ordinary");
        data.putBoolean("mechanicRequired", false);
        data.putString("transferStatus", "not_required");
        data.putLong("createdAtMillis", System.currentTimeMillis());

        ListTag roles = new ListTag();
        plan.ingredientRoles().entrySet().stream()
                .sorted(java.util.Map.Entry.comparingByKey())
                .forEach(entry -> {
                    CompoundTag role = new CompoundTag();
                    role.putInt("slot", entry.getKey());
                    role.putString("role", entry.getValue());
                    roles.add(role);
                });
        data.put("ingredientRoles", roles);

        ListTag ingredients = new ListTag();
        for (LiveRecipeSnapshot.SlotSnapshot slot : snapshot.slots()) {
            CraftIntentAnalyzer.SlotFact fact = slot.intentFact();
            CompoundTag ingredient = new CompoundTag();
            ingredient.putInt("slot", slot.slot());
            ingredient.putString("registryId", fact.registryId());
            ingredient.putInt("count", fact.count());
            ingredient.putString("materialKey", fact.materialKey());
            ingredient.putInt("materialTier", fact.materialTier());
            ingredient.putBoolean("placeableBlockItem", fact.placeableBlockItem());
            ingredient.putBoolean("hasEnchantments", fact.hasEnchantments());
            ingredient.putString("energyState", slot.energyState().name());
            ingredient.putInt("energyStored", slot.energyStored());
            ingredient.putInt("energyCapacity", slot.energyCapacity());
            ingredient.putString("componentSummary", bounded(slot.componentSummary(), 1_000));
            ingredient.put("tags", stringList(fact.tags()));
            ingredient.put("classLineage", stringList(fact.classNames()));
            ingredient.put("componentKeys", stringList(fact.componentKeys()));
            ingredients.add(ingredient);
        }
        data.put("ingredients", ingredients);
        root.put("stage1", data);

        aicraft.putString("stage1RecipeFingerprint", snapshot.fingerprint());
        aicraft.putString("stage1TemplateRegistryId", template.registryId());
        aicraft.putString("stage1AdapterId", adapter.id());
        aicraft.putString("stage1VisualOutputAdapterId", actualOutputAdapter);
        aicraft.putString("stage1Intent", plan.intent().intent().name());
        aicraft.putString("stage1VisualStatus", "PNG_RECEIVED_PENDING_TEXTURE_INSTALL");
        root.put("aicraft", aicraft);
        generatedOutput.set(DataComponents.CUSTOM_DATA, CustomData.of(root));

        CompoundTag readBackRoot = generatedOutput.getOrDefault(
                DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        CompoundTag readBackStage1 = readBackRoot.getCompound("stage1");
        CompoundTag readBackAicraft = readBackRoot.getCompound("aicraft");
        boolean verified = snapshot.fingerprint().equals(readBackStage1.getString("recipeFingerprint"))
                && generatedId.equals(readBackStage1.getString("id"))
                && generatedId.equals(readBackAicraft.getString("id"))
                && template.registryId().equals(readBackAicraft.getString("stage1TemplateRegistryId"))
                && expectedOutputAdapter.equals(readBackAicraft.getString("stage1VisualOutputAdapterId"));
        return new StampResult(verified, verified
                ? "Stage 1 provenance stamped onto the real Visual Architect AICraft output."
                : "Stage 1 provenance read-back did not match the actual Visual Architect output.");
    }

    private static ListTag stringList(Iterable<String> values) {
        ListTag result = new ListTag();
        List<String> sorted = new ArrayList<>();
        values.forEach(sorted::add);
        sorted.sort(Comparator.naturalOrder());
        for (String value : sorted) result.add(StringTag.valueOf(value));
        return result;
    }

    private static boolean verifyFreshOutput(
            ItemStack output, String generatedId, String templateId, String adapterId,
            String fingerprint, String displayName) {
        if (output == null || output.isEmpty()
                || !(output.getItem() instanceof Stage1GeneratedItem)
                || !com.watermelon0117.aicraft.items.MainItem.isMainItem(output)
                || !generatedId.equals(com.watermelon0117.aicraft.items.MainItem.getID(output))
                || !displayName.equals(output.getHoverName().getString())) return false;
        CompoundTag data = output.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
                .copyTag().getCompound("stage1");
        return generatedId.equals(data.getString("id"))
                && generatedId.equals(com.watermelon0117.aicraft.items.MainItem.getID(output))
                && templateId.equals(data.getString("templateRegistryId"))
                && adapterId.equals(data.getString("adapterId"))
                && fingerprint.equals(data.getString("recipeFingerprint"))
                && "ordinary".equals(data.getString("mechanicStatus"))
                && data.getList("ingredients", net.minecraft.nbt.Tag.TAG_COMPOUND).size() == 9;
    }

    private static String safeDisplayName(String value) {
        if (value == null) return "";
        String clean = value.replaceAll("[\\p{Cntrl}]+", " ").trim();
        return clean.length() <= 96 ? clean : clean.substring(0, 96).trim();
    }

    private static String bounded(String value, int maximum) {
        if (value == null) return "";
        return value.length() <= maximum ? value : value.substring(0, maximum);
    }

    /**
     * Verifier used by /degcrafting. The recipe result is only the expected
     * oracle; the returned object is always a separate new AICraft stack.
     */
    public static DegCraftingCommand.VerificationResult verifySample(
            ServerLevel level, RecipeBatchSampler.RecipeCase sample) {
        if (sample.expectedFamily() != RecipeBatchSampler.ExpectedFamily.ITEM) {
            return DegCraftingCommand.VerificationResult.failed(
                    "The connected clean-room adapter currently supports ordinary items only; expected "
                            + sample.expectedFamily() + ".");
        }
        ResourceLocation expectedId = ResourceLocation.tryParse(sample.expectedItemRegistryId());
        Item expectedItem = expectedId == null
                ? null : BuiltInRegistries.ITEM.getOptional(expectedId).orElse(null);
        ItemStack expectedOracle = sample.expectedVanillaOrModOutput();
        LiveTemplateCatalogBridge.Snapshot registry = LiveTemplateCatalogBridge.current();
        if (expectedItem == null
                || !registry.genericItemTemplateIds().contains(sample.expectedItemRegistryId())
                || !LiveTemplateCatalogBridge.supportsGenericItemAdapter(expectedItem)
                || expectedOracle.has(DataComponents.FOOD)
                || expectedOracle.has(DataComponents.ENCHANTMENTS)
                || expectedOracle.has(DataComponents.STORED_ENCHANTMENTS)
                || expectedOracle.has(DataComponents.CONTAINER)
                || expectedOracle.has(DataComponents.CUSTOM_DATA)) {
            return DegCraftingCommand.VerificationResult.failed(
                    "The recipe oracle uses a specialized class/component set not covered by the generic Item adapter.");
        }

        LiveRecipeSnapshot snapshot = LiveRecipeSnapshot.capture(
                level, sample.input().toArray(ItemStack[]::new), sample.expectedDisplayName());
        DesignResult result = design(snapshot, sample.expectedDisplayName());
        if (result.status() == Status.UNKNOWN) {
            return DegCraftingCommand.VerificationResult.inconclusive(result.explanation());
        }
        if (result.status() == Status.AMBIGUOUS) {
            return DegCraftingCommand.VerificationResult.failed(
                    "Intent is ambiguous: " + result.explanation());
        }
        if (result.status() != Status.READY) {
            return DegCraftingCommand.VerificationResult.failed(
                    "No fresh output route: " + result.explanation());
        }

        ItemStack output = result.output();
        CompoundTag data = output.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
                .copyTag().getCompound("stage1");
        boolean inputReused = sample.input().stream().anyMatch(stack ->
                !stack.isEmpty() && stack.getItem() == output.getItem());
        if (inputReused || output.getItem() == expectedOracle.getItem()
                || !verifyFreshOutput(output, result.generatedId(),
                        data.getString("templateRegistryId"), data.getString("adapterId"),
                        snapshot.fingerprint(), sample.expectedDisplayName())) {
            return DegCraftingCommand.VerificationResult.failed(
                    "The result failed fresh-identity or provenance read-back checks.");
        }
        return DegCraftingCommand.VerificationResult.passed(
                "Fresh AICraft ordinary item; template=" + data.getString("templateRegistryId")
                        + "; adapter=" + data.getString("adapterId")
                        + "; recipeFingerprint=" + snapshot.fingerprint());
    }
}
