package com.mismotomos.aicraft.runtime;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemAttributeModifiers;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Q-05 trusted transfer adapter. It copies only explicitly allow-listed
 * non-combat utility modifiers from the exact selected template when that
 * registered template occurs in exactly one of the nine actual ingredient slots.
 *
 * No combat, damage, armor, attack, CustomData or unknown attribute data is
 * operationally transferred. Every APPLIED row is confirmed by reading the
 * modifier back from the new output stack after setting the component.
 */
public final class Stage1UtilityAttributeTransfer {
    private static final Set<String> ALLOWED_ATTRIBUTES = Set.of(
            "minecraft:generic.movement_speed",
            "minecraft:generic.jump_strength",
            "minecraft:generic.gravity",
            "minecraft:generic.safe_fall_distance",
            "minecraft:generic.fall_damage_multiplier",
            "minecraft:generic.step_height",
            "minecraft:generic.movement_efficiency",
            "minecraft:generic.water_movement_efficiency",
            "minecraft:player.block_interaction_range",
            "minecraft:player.entity_interaction_range",
            "minecraft:player.mining_efficiency",
            "minecraft:player.sneaking_speed",
            "minecraft:player.submerged_mining_speed"
    );

    private Stage1UtilityAttributeTransfer() {
    }

    public enum FieldStatus {
        APPLIED,
        PRESERVED_NOT_APPLIED,
        MISSING,
        UNKNOWN
    }

    public enum Outcome {
        APPLIED,
        PRESERVED_NOT_APPLIED,
        MISSING,
        UNKNOWN
    }

    public record FieldLedger(
            String attributeId,
            String modifierId,
            double amount,
            String operation,
            String equipmentSlot,
            FieldStatus status,
            String reason
    ) {
        public FieldLedger {
            attributeId = attributeId == null ? "" : attributeId;
            modifierId = modifierId == null ? "" : modifierId;
            operation = operation == null ? "" : operation;
            equipmentSlot = equipmentSlot == null ? "" : equipmentSlot;
            reason = reason == null ? "" : reason;
        }
    }

    public record TransferResult(
            Outcome outcome,
            int sourceSlot,
            String sourceTemplateId,
            int appliedCount,
            List<FieldLedger> fields,
            String explanation
    ) {
        public TransferResult {
            fields = List.copyOf(fields == null ? List.of() : fields);
            sourceTemplateId = sourceTemplateId == null ? "" : sourceTemplateId;
            explanation = explanation == null ? "" : explanation;
        }
    }

    /**
     * The ordinary table path calls this only after its server-side generator has
     * produced a fresh AICraft result. The selected template is taken from that
     * result's server-authored metadata, never from a client-supplied ID.
     */
    public static TransferResult applyGeneratedOutput(List<ItemStack> recipeSlots, ItemStack freshOutput) {
        if (!isTrustedFreshAICraftOutput(freshOutput)) {
            return result(Outcome.UNKNOWN, -1, "", 0, List.of(),
                    "Normal result is not a trusted fresh AICraft output.");
        }
        CompoundTag root = freshOutput.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        CompoundTag aicraft = root.getCompound("aicraft");
        String templateId = aicraft.getString("templateRegistryId");
        if (templateId.isBlank()) {
            templateId = root.getCompound("stage1").getString("selectedTemplateId");
        }
        return apply(recipeSlots, templateId, freshOutput);
    }

    /**
     * Block results and identity-preserving book operations deliberately bypass
     * item-template attribute transfer. This predicate is shared by the live
     * server result path and its deterministic policy tests.
     */
    public static boolean shouldApplyToNormalGeneratedResult(
            boolean generatedBlock, boolean identityPreservingBookOperation, boolean armorOutput) {
        return !generatedBlock && !identityPreservingBookOperation && !armorOutput;
    }

    private static boolean isTrustedFreshAICraftOutput(ItemStack stack) {
        if (Stage1IndependentOutputFactory.isFreshOutput(stack)) return true;
        if (stack == null || stack.isEmpty()) return false;

        ResourceLocation outputRegistryId = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (outputRegistryId == null) return false;

        CompoundTag root = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        CompoundTag aicraft = root.getCompound("aicraft");
        String generatedId = aicraft.getString("id");
        String itemClass = aicraft.getString("itemClass");
        String implementationType = aicraft.getString("implementationType");
        String implementationId = aicraft.getString("implementationId");
        String implementationJavaClass = aicraft.getString("implementationJavaClass");

        return generatedId.matches("[A-Za-z0-9_-]{1,128}")
                && !itemClass.isBlank()
                && !implementationType.isBlank()
                && !implementationId.isBlank()
                && implementationJavaClass.equals(stack.getItem().getClass().getName());
    }

    public static TransferResult apply(
            List<ItemStack> recipeSlots,
            String selectedTemplateId,
            ItemStack freshOutput
    ) {
        if (!isTrustedFreshAICraftOutput(freshOutput)) {
            return result(Outcome.UNKNOWN, -1, selectedTemplateId, 0, List.of(),
                    "Output is not a trusted fresh AICraft result stack.");
        }
        if (recipeSlots == null || recipeSlots.size() != 9) {
            return record(freshOutput, result(Outcome.UNKNOWN, -1, selectedTemplateId, 0, List.of(),
                    "The transfer adapter requires exactly nine actual recipe slots."));
        }

        ResourceLocation selectedId = selectedTemplateId == null
                ? null : ResourceLocation.tryParse(selectedTemplateId);
        if (selectedId == null || !selectedId.toString().equals(selectedTemplateId)) {
            return record(freshOutput, result(Outcome.UNKNOWN, -1, selectedTemplateId, 0, List.of(),
                    "Selected template ID is missing or malformed."));
        }

        int sourceSlot = -1;
        int sourceMatches = 0;
        for (int i = 0; i < recipeSlots.size(); i++) {
            ItemStack stack = recipeSlots.get(i) == null ? ItemStack.EMPTY : recipeSlots.get(i);
            if (stack.isEmpty()) continue;
            ResourceLocation actualId = BuiltInRegistries.ITEM.getKey(stack.getItem());
            if (actualId != null && selectedId.equals(actualId)) {
                sourceSlot = i;
                sourceMatches++;
            }
        }
        if (sourceMatches != 1) {
            String reason = sourceMatches == 0
                    ? "The selected template is not present as an actual ingredient; operational transfer is forbidden."
                    : "The selected template occurs in more than one slot; source identity is ambiguous.";
            return record(freshOutput, result(Outcome.UNKNOWN, -1, selectedTemplateId, 0, List.of(),
                    reason));
        }

        ItemStack source = recipeSlots.get(sourceSlot);
        if (source.isEmpty() || source.getItem() == freshOutput.getItem()) {
            return record(freshOutput, result(Outcome.UNKNOWN, sourceSlot, selectedTemplateId, 0, List.of(),
                    "Source and fresh output identities are not distinct."));
        }

        if (!source.has(DataComponents.ATTRIBUTE_MODIFIERS)) {
            FieldLedger missing = field("", "", 0, "", "", FieldStatus.MISSING,
                    "The exact source ItemStack has no explicit attribute_modifiers component.");
            return record(freshOutput, result(Outcome.MISSING, sourceSlot, selectedTemplateId, 0,
                    List.of(missing), "No explicit active attribute component exists on the source stack."));
        }

        ItemAttributeModifiers sourceModifiers = source.get(DataComponents.ATTRIBUTE_MODIFIERS);
        if (sourceModifiers == null || sourceModifiers.modifiers().isEmpty()) {
            FieldLedger missing = field("", "", 0, "", "", FieldStatus.MISSING,
                    "The component exists but contains no active modifiers; an empty component is not active state.");
            return record(freshOutput, result(Outcome.MISSING, sourceSlot, selectedTemplateId, 0,
                    List.of(missing), "The source component contains no active modifier entries."));
        }

        ItemAttributeModifiers existingOutput = freshOutput.get(DataComponents.ATTRIBUTE_MODIFIERS);
        List<ItemAttributeModifiers.Entry> merged = new ArrayList<>();
        if (existingOutput != null) merged.addAll(existingOutput.modifiers());
        boolean showInTooltip = existingOutput == null || existingOutput.showInTooltip();

        List<FieldLedger> ledger = new ArrayList<>();
        List<PendingModifier> pending = new ArrayList<>();
        int alreadyVerified = 0;
        Set<String> sourceKeys = new HashSet<>();

        for (ItemAttributeModifiers.Entry entry : sourceModifiers.modifiers()) {
            String attributeId = attributeId(entry.attribute());
            String modifierId = entry.modifier().id().toString();
            double amount = entry.modifier().amount();
            String operation = entry.modifier().operation().getSerializedName();
            String equipmentSlot = entry.slot().toString();

            if (attributeId.isBlank()) {
                ledger.add(field("", modifierId, amount, operation, equipmentSlot,
                        FieldStatus.UNKNOWN, "Attribute holder is not present in the live ATTRIBUTE registry."));
                continue;
            }
            if (!isAllowedAttribute(attributeId)) {
                ledger.add(field(attributeId, modifierId, amount, operation, equipmentSlot,
                        FieldStatus.PRESERVED_NOT_APPLIED,
                        "Attribute is outside the non-combat utility allowlist."));
                continue;
            }
            if (!isValidModifier(modifierId, amount)) {
                ledger.add(field(attributeId, modifierId, amount, operation, equipmentSlot,
                        FieldStatus.UNKNOWN, "Modifier ID or numeric amount could not be validated."));
                continue;
            }

            String modifierKey = attributeId + "|" + modifierId;
            if (!sourceKeys.add(modifierKey)) {
                ledger.add(field(attributeId, modifierId, amount, operation, equipmentSlot,
                        FieldStatus.PRESERVED_NOT_APPLIED,
                        "The source contains the same attribute/modifier ID more than once; no ambiguous replacement was attempted."));
                continue;
            }
            if (containsModifierKey(merged, attributeId, modifierId)) {
                if (containsExact(merged, entry, attributeId, modifierId)) {
                    alreadyVerified++;
                    ledger.add(field(attributeId, modifierId, amount, operation, equipmentSlot,
                            FieldStatus.APPLIED,
                            "The exact modifier was already present on the fresh output and was verified unchanged by component read-back; no duplicate was appended."));
                } else {
                    ledger.add(field(attributeId, modifierId, amount, operation, equipmentSlot,
                            FieldStatus.PRESERVED_NOT_APPLIED,
                            "The output contains the same attribute/modifier ID with different data; the existing value was not overwritten."));
                }
                continue;
            }
            pending.add(new PendingModifier(entry, attributeId, modifierId, amount, operation, equipmentSlot));
            merged.add(entry);
        }

        if (pending.isEmpty()) {
            Outcome outcome = alreadyVerified > 0 ? Outcome.APPLIED
                    : ledger.stream().anyMatch(value -> value.status() == FieldStatus.UNKNOWN)
                        ? Outcome.UNKNOWN
                        : ledger.stream().anyMatch(value -> value.status() == FieldStatus.PRESERVED_NOT_APPLIED)
                            ? Outcome.PRESERVED_NOT_APPLIED : Outcome.MISSING;
            return record(freshOutput, result(outcome, sourceSlot, selectedTemplateId, alreadyVerified, ledger,
                    alreadyVerified > 0
                            ? alreadyVerified + " utility modifier(s) were already present and verified on the fresh output."
                            : "No eligible utility modifier could be applied."));
        }

        freshOutput.set(DataComponents.ATTRIBUTE_MODIFIERS,
                new ItemAttributeModifiers(List.copyOf(merged), showInTooltip));

        ItemAttributeModifiers readBack = freshOutput.get(DataComponents.ATTRIBUTE_MODIFIERS);
        int applied = alreadyVerified;
        for (PendingModifier candidate : pending) {
            boolean verified = readBack != null && containsExact(readBack.modifiers(), candidate.sourceEntry(),
                    candidate.attributeId(), candidate.modifierId());
            ledger.add(field(candidate.attributeId(), candidate.modifierId(), candidate.amount(),
                    candidate.operation(), candidate.equipmentSlot(),
                    verified ? FieldStatus.APPLIED : FieldStatus.UNKNOWN,
                    verified ? "Modifier was found unchanged in the fresh output component read-back."
                            : "Modifier was not found unchanged in the fresh output component read-back."));
            if (verified) applied++;
        }

        Outcome outcome = applied > 0 ? Outcome.APPLIED
                : ledger.stream().anyMatch(value -> value.status() == FieldStatus.UNKNOWN)
                    ? Outcome.UNKNOWN : Outcome.PRESERVED_NOT_APPLIED;
        return record(freshOutput, result(outcome, sourceSlot, selectedTemplateId, applied, ledger,
                applied + " utility modifier(s) verified on the new Stage 1 output."));
    }

    private static boolean containsExact(
            List<ItemAttributeModifiers.Entry> entries,
            ItemAttributeModifiers.Entry expected,
            String expectedAttributeId,
            String expectedModifierId
    ) {
        for (ItemAttributeModifiers.Entry value : entries) {
            if (!expectedAttributeId.equals(attributeId(value.attribute()))
                    || !expectedModifierId.equals(value.modifier().id().toString())) continue;
            if (Double.compare(expected.modifier().amount(), value.modifier().amount()) == 0
                    && expected.modifier().operation() == value.modifier().operation()
                    && expected.slot().equals(value.slot())) {
                return true;
            }
        }
        return false;
    }

    private static boolean containsModifierKey(
            List<ItemAttributeModifiers.Entry> entries, String attributeId, String modifierId) {
        return entries.stream().anyMatch(entry ->
                attributeId.equals(attributeId(entry.attribute()))
                        && modifierId.equals(entry.modifier().id().toString()));
    }

    private static String attributeId(Holder<Attribute> attribute) {
        if (attribute == null || attribute.value() == null) return "";
        ResourceLocation id = BuiltInRegistries.ATTRIBUTE.getKey(attribute.value());
        return id == null ? "" : id.toString();
    }

    private static FieldLedger field(
            String attributeId, String modifierId, double amount, String operation, String slot,
            FieldStatus status, String reason) {
        return new FieldLedger(attributeId, modifierId, amount, operation, slot, status, reason);
    }

    private static TransferResult result(
            Outcome outcome, int slot, String template, int applied,
            List<FieldLedger> fields, String explanation) {
        return new TransferResult(outcome, slot, template, applied, fields, explanation);
    }

    private static TransferResult record(ItemStack output, TransferResult result) {
        CompoundTag root = output.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        CompoundTag stage1 = root.getCompound("stage1").copy();
        CompoundTag transfer = new CompoundTag();
        transfer.putString("status", result.outcome().name());
        transfer.putInt("sourceSlot", result.sourceSlot());
        transfer.putString("sourceTemplateId", result.sourceTemplateId());
        transfer.putInt("appliedCount", result.appliedCount());
        transfer.putString("explanation", result.explanation());

        ListTag fields = new ListTag();
        for (FieldLedger entry : result.fields()) {
            CompoundTag field = new CompoundTag();
            field.putString("attributeId", entry.attributeId());
            field.putString("modifierId", entry.modifierId());
            field.putDouble("amount", entry.amount());
            field.putString("operation", entry.operation());
            field.putString("equipmentSlot", entry.equipmentSlot());
            field.putString("status", entry.status().name());
            field.putString("reason", entry.reason());
            fields.add(field);
        }
        transfer.put("fields", fields);
        stage1.put("attributeTransfer", transfer);
        stage1.putString("transferStatus", result.outcome().name());
        root.put("stage1", stage1);
        output.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
        return result;
    }

    private static boolean isAllowedAttribute(String id) {
        return ALLOWED_ATTRIBUTES.contains(id);
    }

    private static boolean isValidModifier(String modifierId, double amount) {
        ResourceLocation parsed = modifierId == null ? null : ResourceLocation.tryParse(modifierId);
        return parsed != null && parsed.toString().equals(modifierId) && Double.isFinite(amount);
    }

    private static boolean hasActiveModifiers(boolean componentPresent, int modifierCount) {
        return componentPresent && modifierCount > 0;
    }

    private static int uniqueSourceSlot(List<String> ingredientIds, String selectedTemplateId) {
        if (ingredientIds == null || ingredientIds.size() != 9
                || selectedTemplateId == null || selectedTemplateId.isBlank()) return -1;
        int found = -1;
        for (int i = 0; i < ingredientIds.size(); i++) {
            if (selectedTemplateId.equals(ingredientIds.get(i))) {
                if (found >= 0) return -1;
                found = i;
            }
        }
        return found;
    }

    /** Pure deterministic policy contract; the server CREATE/VERIFY is a separate acceptance gate. */
    public static boolean selfTest() {
        if (!isAllowedAttribute("minecraft:generic.movement_speed")
                || !isAllowedAttribute("minecraft:generic.jump_strength")
                || !isAllowedAttribute("minecraft:generic.safe_fall_distance")
                || !isAllowedAttribute("minecraft:player.block_interaction_range")
                || !isAllowedAttribute("minecraft:player.mining_efficiency")) return false;
        if (isAllowedAttribute("minecraft:generic.attack_damage")
                || isAllowedAttribute("minecraft:generic.attack_speed")
                || isAllowedAttribute("minecraft:generic.armor")
                || isAllowedAttribute("minecraft:generic.armor_toughness")
                || isAllowedAttribute("minecraft:generic.knockback_resistance")
                || isAllowedAttribute("minecraft:player.sweeping_damage_ratio")) return false;
        if (hasActiveModifiers(true, 0) || hasActiveModifiers(false, 1)
                || !hasActiveModifiers(true, 1)) return false;
        if (!isValidModifier("aicraft:stage1_speed_fixture", 0.05)
                || isValidModifier("bad id", 0.05)
                || isValidModifier("aicraft:stage1_speed_fixture", Double.NaN)
                || isValidModifier("aicraft:stage1_speed_fixture", Double.POSITIVE_INFINITY)) return false;

        List<String> unique = List.of("", "minecraft:paper", "", "", "", "", "", "", "");
        List<String> absent = List.of("", "minecraft:feather", "", "", "", "", "", "", "");
        List<String> ambiguous = List.of("minecraft:paper", "", "", "", "minecraft:paper", "", "", "", "");
        return uniqueSourceSlot(unique, "minecraft:paper") == 1
                && uniqueSourceSlot(absent, "minecraft:paper") == -1
                && uniqueSourceSlot(ambiguous, "minecraft:paper") == -1
                && shouldApplyToNormalGeneratedResult(false, false, false)
                && !shouldApplyToNormalGeneratedResult(true, false, false)
                && !shouldApplyToNormalGeneratedResult(false, true, false)
                && !shouldApplyToNormalGeneratedResult(false, false, true)
                && !shouldApplyToNormalGeneratedResult(true, true, true);
    }

    private record PendingModifier(
            ItemAttributeModifiers.Entry sourceEntry,
            String attributeId,
            String modifierId,
            double amount,
            String operation,
            String equipmentSlot
    ) {
    }
}
