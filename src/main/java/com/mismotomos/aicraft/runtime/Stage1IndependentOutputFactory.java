package com.mismotomos.aicraft.runtime;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Creates a new independently registered AICraft output and stamps the exact
 * nine-slot recipe evidence onto that output. Templates are evidence only.
 */
public final class Stage1IndependentOutputFactory {
    public static final String ADAPTER_ID = "aicraft:stage1_independent_generic_item";
    private static final int GRID_SIZE = 9;

    private Stage1IndependentOutputFactory() {
    }

    public static String newGeneratedId() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    public static ItemStack create(
            String generatedId,
            String displayName,
            String selectedTemplateId,
            String recipeFingerprint,
            List<ItemStack> recipeSlots
    ) {
        String safeId = requireGeneratedId(generatedId);
        String safeName = safeDisplayName(displayName);
        String templateId = requireRegistryId(selectedTemplateId, "selected template");
        if (recipeFingerprint == null || recipeFingerprint.isBlank()) {
            throw new IllegalArgumentException("Stage 1 output requires a recipe fingerprint.");
        }
        if (recipeSlots == null || recipeSlots.size() != GRID_SIZE) {
            throw new IllegalArgumentException("Stage 1 output requires exactly nine ingredient slots.");
        }

        int matchingSlot = -1;
        int matchingCount = 0;
        List<ItemStack> slots = new ArrayList<>(GRID_SIZE);
        for (int i = 0; i < GRID_SIZE; i++) {
            ItemStack stack = recipeSlots.get(i) == null ? ItemStack.EMPTY : recipeSlots.get(i);
            slots.add(stack);
            if (stack.isEmpty()) continue;
            ResourceLocation actualId = BuiltInRegistries.ITEM.getKey(stack.getItem());
            if (actualId == null) {
                throw new IllegalArgumentException("Ingredient in slot " + i + " is not registered.");
            }
            if (templateId.equals(actualId.toString())) {
                matchingSlot = i;
                matchingCount++;
            }
        }
        if (matchingCount != 1) {
            throw new IllegalArgumentException(
                    "The exact selected template must occur in exactly one real recipe slot; found "
                            + matchingCount + ".");
        }

        ItemStack output = new ItemStack(Stage1UtilityRuntimeBootstrap.UTILITY_OUTPUT.get());
        if (output.isEmpty() || output.getItem() == slots.get(matchingSlot).getItem()) {
            throw new IllegalStateException("Stage 1 output must have an identity distinct from its source template.");
        }

        output.set(DataComponents.CUSTOM_NAME, Component.literal(safeName));

        CompoundTag root = new CompoundTag();
        CompoundTag stage1 = new CompoundTag();
        stage1.putInt("schemaVersion", 1);
        stage1.putString("id", safeId);
        stage1.putString("name", safeName);
        stage1.putString("outputKind", "item");
        stage1.putString("intent", "GENERAL_ITEM");
        stage1.putString("selectedTemplateId", templateId);
        stage1.putInt("selectedTemplateSlot", matchingSlot);
        stage1.putString("adapterId", ADAPTER_ID);
        stage1.putString("recipeFingerprint", recipeFingerprint);
        stage1.putString("mechanicStatus", "ordinary");
        stage1.putBoolean("mechanicRequired", false);
        stage1.putString("visualStatus", "NOT_GENERATED");
        stage1.putString("transferStatus", "pending");

        ListTag ingredients = new ListTag();
        for (int i = 0; i < slots.size(); i++) {
            ItemStack stack = slots.get(i);
            CompoundTag ingredient = new CompoundTag();
            ingredient.putInt("slot", i);
            ingredient.putInt("count", stack.isEmpty() ? 0 : stack.getCount());
            if (!stack.isEmpty()) {
                ingredient.putString("registryId", BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
            } else {
                ingredient.putString("registryId", "");
            }
            ingredients.add(ingredient);
        }
        stage1.put("ingredients", ingredients);
        root.put("stage1", stage1);

        // A separate namespaced block supports compatibility diagnostics, but
        // all clean-room identity and feature logic is stored under "stage1".
        CompoundTag aicraft = new CompoundTag();
        aicraft.putString("id", safeId);
        aicraft.putString("name", safeName);
        aicraft.putString("outputKind", "item");
        aicraft.putString("implementationId", ADAPTER_ID);
        root.put("aicraft", aicraft);

        output.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
        if (!isFreshOutput(output, safeId, templateId, recipeFingerprint)) {
            throw new IllegalStateException("Stage 1 output identity failed immediate read-back.");
        }
        return output;
    }

    public static boolean isFreshOutput(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !(stack.getItem() instanceof Stage1UtilityOutputItem)) {
            return false;
        }
        CompoundTag root = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        CompoundTag stage1 = root.getCompound("stage1");
        return !stage1.getString("id").isBlank()
                && ADAPTER_ID.equals(stage1.getString("adapterId"))
                && stage1.getList("ingredients", net.minecraft.nbt.Tag.TAG_COMPOUND).size() == GRID_SIZE;
    }

    private static boolean isFreshOutput(
            ItemStack stack, String id, String templateId, String fingerprint) {
        if (!isFreshOutput(stack)) return false;
        CompoundTag root = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        CompoundTag stage1 = root.getCompound("stage1");
        return id.equals(stage1.getString("id"))
                && templateId.equals(stage1.getString("selectedTemplateId"))
                && fingerprint.equals(stage1.getString("recipeFingerprint"))
                && id.equals(root.getCompound("aicraft").getString("id"));
    }

    private static String requireGeneratedId(String value) {
        if (value == null || !value.matches("[A-Za-z0-9_-]{8,64}")) {
            throw new IllegalArgumentException("Generated AICraft identity must be 8..64 safe characters.");
        }
        return value;
    }

    private static String requireRegistryId(String value, String label) {
        ResourceLocation parsed = value == null ? null : ResourceLocation.tryParse(value);
        if (parsed == null || !parsed.toString().equals(value)) {
            throw new IllegalArgumentException(label + " must be an exact lowercase namespaced registry ID.");
        }
        return value;
    }

    private static String safeDisplayName(String value) {
        if (value == null) throw new IllegalArgumentException("Generated display name is required.");
        String safe = value.replaceAll("[\\p{Cntrl}]+", " ").trim();
        if (safe.isBlank() || safe.length() > 96) {
            throw new IllegalArgumentException("Generated display name must contain 1..96 printable characters.");
        }
        return safe;
    }
}
