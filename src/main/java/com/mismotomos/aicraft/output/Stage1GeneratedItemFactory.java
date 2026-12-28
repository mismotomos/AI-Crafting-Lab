package com.mismotomos.aicraft.output;

import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.util.Objects;
import java.util.UUID;

/**
 * Clean-room server-side foundation for a neutral, ordinary AICraft output.
 *
 * The source template and recipe result are provenance only. This factory
 * always constructs a new ItemStack of the AICraft-owned registered item and
 * never copies an ingredient, template, or recipe-oracle stack.
 *
 * This first vertical slice deliberately has no special gameplay mechanic.
 * A selected mechanic must be implemented and verified by a separate trusted
 * adapter before it can ever be represented as supported.
 */
@EventBusSubscriber(modid = "aicraft", bus = EventBusSubscriber.Bus.MOD)
public final class Stage1GeneratedItemFactory {
    public static final ResourceLocation OUTPUT_ID =
            ResourceLocation.fromNamespaceAndPath("aicraft", "stage1_generated_item");

    private static final int SCHEMA_VERSION = 1;
    private static final int MAX_NAME_LENGTH = 80;
    private static final int MAX_ID_LENGTH = 128;
    private static final String OUTPUT_FAMILY = "aicraft:ordinary_item";

    private Stage1GeneratedItemFactory() {
    }

    @SubscribeEvent
    public static void registerItems(RegisterEvent event) {
        event.register(Registries.ITEM, registry -> registry.register(
                OUTPUT_ID, new Item(new Item.Properties().stacksTo(1))));
    }

    /**
     * Constructs a fresh AICraft stack on the logical server thread.
     * Request fields are validated before any stack is created.
     */
    public static GeneratedOutput create(ServerLevel level, Request request) {
        Objects.requireNonNull(level, "level");
        Objects.requireNonNull(request, "request");
        if (!level.getServer().isSameThread()) {
            throw new IllegalStateException("Stage 1 output creation must run on the server thread.");
        }

        Item outputItem = BuiltInRegistries.ITEM.get(OUTPUT_ID);
        if (outputItem == Items.AIR) {
            throw new IllegalStateException("The AICraft Stage 1 output item is not registered.");
        }

        String generatedId = UUID.randomUUID().toString();
        ItemStack output = new ItemStack(outputItem, 1);
        output.set(DataComponents.CUSTOM_NAME, Component.literal(request.displayName()));

        CompoundTag provenance = new CompoundTag();
        provenance.putInt("schema_version", SCHEMA_VERSION);
        provenance.putString("generated_id", generatedId);
        provenance.putString("recipe_id", request.recipeId().toString());
        provenance.putString("template_registry_id", request.templateRegistryId().toString());
        provenance.putLong("variation_seed", request.variationSeed());
        provenance.putString("output_family", OUTPUT_FAMILY);
        output.set(DataComponents.CUSTOM_DATA, CustomData.of(provenance));

        Inspection inspection = inspect(output);
        if (!inspection.valid()) {
            throw new IllegalStateException(
                    "Fresh AICraft output failed its read-back inspection: " + inspection.reason());
        }
        return new GeneratedOutput(output, inspection);
    }

    /**
     * Inspects the exact newly-created stack. A descriptor or request flag
     * cannot make an output valid; identity and provenance are read back.
     */
    public static Inspection inspect(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return Inspection.invalid("Output stack is empty.");
        }
        if (!OUTPUT_ID.equals(BuiltInRegistries.ITEM.getKey(stack.getItem()))) {
            return Inspection.invalid("Stack is not the registered AICraft Stage 1 output.");
        }
        if (stack.getCount() != 1) {
            return Inspection.invalid("Generated output stack count must be exactly one.");
        }
        if (!stack.has(DataComponents.CUSTOM_NAME)) {
            return Inspection.invalid("Generated output name is missing.");
        }

        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        if (customData == null) {
            return Inspection.invalid("Generated output provenance is missing.");
        }

        CompoundTag provenance = customData.copyTag();
        if (provenance.getInt("schema_version") != SCHEMA_VERSION) {
            return Inspection.invalid("Unsupported provenance schema.");
        }

        String generatedId = provenance.getString("generated_id");
        if (!isUuid(generatedId)) {
            return Inspection.invalid("Generated output identity is missing or malformed.");
        }

        ResourceLocation recipeId = ResourceLocation.tryParse(provenance.getString("recipe_id"));
        ResourceLocation templateId = ResourceLocation.tryParse(provenance.getString("template_registry_id"));
        if (recipeId == null || templateId == null) {
            return Inspection.invalid("Recipe or template provenance is not a valid namespaced ID.");
        }
        if (OUTPUT_ID.equals(templateId)) {
            return Inspection.invalid("The generated output cannot cite itself as its source template.");
        }
        if (!OUTPUT_FAMILY.equals(provenance.getString("output_family"))) {
            return Inspection.invalid("Generated output family does not match this factory.");
        }

        String name = stack.getHoverName().getString();
        if (name.isBlank() || name.length() > MAX_NAME_LENGTH) {
            return Inspection.invalid("Generated output name is blank or exceeds its limit.");
        }

        return Inspection.valid(generatedId, recipeId, templateId, name);
    }

    private static boolean isUuid(String value) {
        if (value == null || value.isBlank()) return false;
        try {
            UUID.fromString(value);
            return true;
        } catch (IllegalArgumentException ignored) {
            return false;
        }
    }

    private static String boundedName(String value) {
        String source = Objects.requireNonNull(value, "displayName").trim();
        StringBuilder safe = new StringBuilder(Math.min(source.length(), MAX_NAME_LENGTH));
        for (int i = 0; i < source.length() && safe.length() < MAX_NAME_LENGTH; i++) {
            char current = source.charAt(i);
            if (!Character.isISOControl(current)) safe.append(current);
        }
        String result = safe.toString().trim();
        if (result.isBlank()) {
            throw new IllegalArgumentException("Display name must contain visible text.");
        }
        return result;
    }

    private static ResourceLocation canonicalId(String value, String field) {
        String candidate = Objects.requireNonNull(value, field).trim();
        if (candidate.isBlank() || candidate.length() > MAX_ID_LENGTH
                || candidate.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException(field + " is blank, oversized, or contains control characters.");
        }
        ResourceLocation parsed = ResourceLocation.tryParse(candidate);
        if (parsed == null || !parsed.toString().equals(candidate)) {
            throw new IllegalArgumentException(field + " must be a canonical namespaced ID.");
        }
        return parsed;
    }

    public record Request(
            String displayName,
            ResourceLocation recipeId,
            ResourceLocation templateRegistryId,
            long variationSeed
    ) {
        public Request {
            displayName = boundedName(displayName);
            Objects.requireNonNull(recipeId, "recipeId");
            Objects.requireNonNull(templateRegistryId, "templateRegistryId");
            if (OUTPUT_ID.equals(templateRegistryId)) {
                throw new IllegalArgumentException("AICraft output cannot be used as its own source template.");
            }
        }

        public static Request diagnostic(
                String displayName, String recipeId, String templateRegistryId, long variationSeed) {
            return new Request(displayName,
                    canonicalId(recipeId, "recipeId"),
                    canonicalId(templateRegistryId, "templateRegistryId"),
                    variationSeed);
        }
    }

    public static final class GeneratedOutput {
        private final ItemStack stack;
        private final Inspection inspection;

        private GeneratedOutput(ItemStack stack, Inspection inspection) {
            this.stack = stack.copy();
            this.inspection = Objects.requireNonNull(inspection, "inspection");
        }

        public ItemStack stack() {
            return stack.copy();
        }

        public Inspection inspection() {
            return inspection;
        }
    }

    public record Inspection(
            boolean valid,
            String generatedId,
            ResourceLocation recipeId,
            ResourceLocation templateRegistryId,
            String displayName,
            String reason
    ) {
        public Inspection {
            generatedId = generatedId == null ? "" : generatedId;
            displayName = displayName == null ? "" : displayName;
            reason = reason == null ? "" : reason;
            if (valid && (!isUuid(generatedId) || recipeId == null
                    || templateRegistryId == null || !reason.isEmpty())) {
                throw new IllegalArgumentException("A valid inspection requires identity and provenance.");
            }
            if (!valid && reason.isBlank()) {
                throw new IllegalArgumentException("An invalid inspection requires a reason.");
            }
        }

        private static Inspection valid(
                String generatedId,
                ResourceLocation recipeId,
                ResourceLocation templateRegistryId,
                String displayName) {
            return new Inspection(true, generatedId, recipeId, templateRegistryId, displayName, "");
        }

        private static Inspection invalid(String reason) {
            return new Inspection(false, "", null, null, "", reason);
        }
    }
}
