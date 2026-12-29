package com.mismotomos.aicraft.runtime;

import com.watermelon0117.aicraft.init.ItemInit;
import com.watermelon0117.aicraft.items.MainItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemAttributeModifiers;

import java.util.ArrayList;
import java.util.List;

/**
 * Runs only when the server JVM is explicitly started with
 * -Daicraft.stage1UtilityAttributeAcceptance=true. The first process creates
 * and saves both output forms; the next process proves both survived reload.
 */
public final class Stage1UtilityAttributeAcceptance {
    public static final String JVM_PROPERTY = "aicraft.stage1UtilityAttributeAcceptance";
    private static final String FIXTURE_MODIFIER_ID = "aicraft:stage1_speed_fixture";
    private static final double FIXTURE_AMOUNT = 0.05D;
    private static final String FIXTURE_OUTPUT_ID = "stage1-utility-speed-fixture";
    private static final String FIXTURE_NAME = "Stage1 Utility Speed Fixture";
    private static final String NORMAL_OUTPUT_ID = "stage1-normal-flow-speed-fixture";
    private static final String FINGERPRINT = "stage1-q05-utility-attribute-fixture-v2";

    private Stage1UtilityAttributeAcceptance() {
    }

    public static void run(ServerLevel level) {
        if (!Boolean.getBoolean(JVM_PROPERTY)) return;
        if (!Stage1UtilityAttributeTransfer.selfTest()) {
            throw new IllegalStateException("Q-05 transfer policy regression self-test failed.");
        }

        Stage1UtilityAttributeProofData proof = Stage1UtilityAttributeProofData.get(level);
        switch (proof.phase()) {
            case "EMPTY" -> create(level, proof);
            case "CREATED" -> verifyReload(proof);
            case "VERIFIED" -> System.out.println(
                    "[AICRAFT_STAGE1_ATTRIBUTE] ALREADY_VERIFIED persistent Q-05 fixtures are intact.");
            default -> throw new IllegalStateException(
                    "Q-05 acceptance proof is in an unknown saved-data state: " + proof.phase());
        }
    }

    private static void create(ServerLevel level, Stage1UtilityAttributeProofData proof) {
        String templateId = BuiltInRegistries.ITEM.getKey(Items.PAPER).toString();
        ItemStack templateIngredient = new ItemStack(Items.PAPER);
        ItemAttributeModifiers modifiers = ItemAttributeModifiers.builder()
                .add(Attributes.MOVEMENT_SPEED,
                        new AttributeModifier(
                                ResourceLocation.fromNamespaceAndPath("aicraft", "stage1_speed_fixture"),
                                FIXTURE_AMOUNT,
                                AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .build();
        templateIngredient.set(DataComponents.ATTRIBUTE_MODIFIERS, modifiers);

        List<ItemStack> slots = emptyGrid();
        slots.set(4, templateIngredient);

        ItemStack independentOutput = Stage1IndependentOutputFactory.create(
                FIXTURE_OUTPUT_ID, FIXTURE_NAME, templateId, FINGERPRINT, slots);
        Stage1UtilityAttributeTransfer.TransferResult independentTransfer =
                Stage1UtilityAttributeTransfer.apply(slots, templateId, independentOutput);
        requireApplied(independentTransfer, independentOutput, "independent output");

        ItemStack normalOutput = createNormalAICraftOutput(
                NORMAL_OUTPUT_ID, "Stage1 Normal Result Flow Fixture", templateId);
        if (!MainItem.isMainItem(normalOutput)) {
            throw new IllegalStateException("The normal generated output does not satisfy the existing result-slot identity contract.");
        }
        Stage1UtilityAttributeTransfer.TransferResult normalTransfer =
                Stage1UtilityAttributeTransfer.applyGeneratedOutput(slots, normalOutput);
        requireApplied(normalTransfer, normalOutput, "normal AI Crafting Table output");

        verifyPreexistingUtilityModifier(slots, templateIngredient, templateId);
        verifyFailClosedCases(templateId, templateIngredient);
        proof.created(independentOutput, normalOutput);

        System.out.println("[AICRAFT_STAGE1_ATTRIBUTE] CREATE_PASS"
                + " output=" + BuiltInRegistries.ITEM.getKey(independentOutput.getItem())
                + " template=" + templateId
                + " sourceSlot=4 applied=1 fingerprint=" + FINGERPRINT);
        System.out.println("[AICRAFT_STAGE1_ATTRIBUTE] NORMAL_FLOW_CREATE_PASS"
                + " output=" + BuiltInRegistries.ITEM.getKey(normalOutput.getItem())
                + " aicraftId=" + NORMAL_OUTPUT_ID
                + " template=" + templateId
                + " sourceSlot=4 applied=1");
    }

    private static void verifyReload(Stage1UtilityAttributeProofData proof) {
        ItemStack independentOutput = proof.output();
        if (!Stage1IndependentOutputFactory.isFreshOutput(independentOutput)
                || !hasFixtureModifier(independentOutput)
                || !hasExactAppliedLedger(independentOutput)) {
            throw new IllegalStateException(
                    "Q-05 second-process VERIFY did not find the saved independent output, modifier and ledger.");
        }

        ItemStack normalOutput = proof.normalOutput();
        CompoundTag normalRoot = normalOutput.getOrDefault(
                DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        CompoundTag normalAicraft = normalRoot.getCompound("aicraft");
        if (!MainItem.isMainItem(normalOutput)
                || !NORMAL_OUTPUT_ID.equals(normalAicraft.getString("id"))
                || !"minecraft:paper".equals(normalAicraft.getString("templateRegistryId"))
                || !normalOutput.getItem().getClass().getName()
                        .equals(normalAicraft.getString("implementationJavaClass"))
                || !hasFixtureModifier(normalOutput)
                || !hasExactAppliedLedger(normalOutput)) {
            throw new IllegalStateException(
                    "Q-05 second-process VERIFY did not find the ordinary generated AICraft result and exact transfer ledger.");
        }

        CompoundTag independentRoot = independentOutput.getOrDefault(
                DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        CompoundTag stage1 = independentRoot.getCompound("stage1");
        CompoundTag transfer = stage1.getCompound("attributeTransfer");
        if (!FIXTURE_OUTPUT_ID.equals(stage1.getString("id"))
                || !FINGERPRINT.equals(stage1.getString("recipeFingerprint"))
                || !"minecraft:paper".equals(stage1.getString("selectedTemplateId"))
                || stage1.getInt("selectedTemplateSlot") != 4
                || !"APPLIED".equals(transfer.getString("status"))
                || transfer.getInt("sourceSlot") != 4
                || transfer.getInt("appliedCount") != 1) {
            throw new IllegalStateException(
                    "Q-05 second-process VERIFY found incomplete independent output identity or provenance: " + transfer);
        }

        proof.verified();
        System.out.println("[AICRAFT_STAGE1_ATTRIBUTE] RELOAD_PASS"
                + " id=" + stage1.getString("id")
                + " template=" + stage1.getString("selectedTemplateId")
                + " movementSpeedModifier=" + FIXTURE_MODIFIER_ID
                + " amount=" + FIXTURE_AMOUNT
                + " transfer=APPLIED");
        System.out.println("[AICRAFT_STAGE1_ATTRIBUTE] NORMAL_FLOW_RELOAD_PASS"
                + " aicraftId=" + normalAicraft.getString("id")
                + " template=" + normalAicraft.getString("templateRegistryId")
                + " movementSpeedModifier=" + FIXTURE_MODIFIER_ID
                + " amount=" + FIXTURE_AMOUNT
                + " transfer=APPLIED");
    }

    private static void verifyPreexistingUtilityModifier(
            List<ItemStack> slots, ItemStack templateIngredient, String templateId) {
        ItemStack output = createNormalAICraftOutput(
                "stage1-preexisting-utility-fixture", "Pre-existing Utility Fixture", templateId);
        ItemAttributeModifiers existing = templateIngredient.get(DataComponents.ATTRIBUTE_MODIFIERS);
        if (existing == null || existing.modifiers().isEmpty()) {
            throw new IllegalStateException("Q-05 pre-existing modifier fixture was not configured.");
        }
        output.set(DataComponents.ATTRIBUTE_MODIFIERS, existing);

        Stage1UtilityAttributeTransfer.TransferResult result =
                Stage1UtilityAttributeTransfer.applyGeneratedOutput(slots, output);
        if (result.outcome() != Stage1UtilityAttributeTransfer.Outcome.APPLIED
                || result.appliedCount() != 1
                || !hasFixtureModifier(output)
                || countModifier(output, FIXTURE_MODIFIER_ID) != 1
                || !hasExactAppliedLedger(output)) {
            throw new IllegalStateException(
                    "Q-05 did not verify an already-present exact utility modifier without duplicating it: "
                            + result.explanation());
        }
    }

    private static int countModifier(ItemStack output, String modifierId) {
        if (output == null || output.isEmpty() || !output.has(DataComponents.ATTRIBUTE_MODIFIERS)) return 0;
        ItemAttributeModifiers modifiers = output.get(DataComponents.ATTRIBUTE_MODIFIERS);
        if (modifiers == null) return 0;
        return (int) modifiers.modifiers().stream()
                .filter(entry -> modifierId.equals(entry.modifier().id().toString()))
                .count();
    }

    private static void verifyFailClosedCases(String templateId, ItemStack templateIngredient) {
        List<ItemStack> ambiguousSlots = emptyGrid();
        ambiguousSlots.set(1, templateIngredient.copy());
        ambiguousSlots.set(4, templateIngredient.copy());
        ItemStack ambiguousOutput = createNormalAICraftOutput(
                "stage1-ambiguous-source-fixture", "Ambiguous Source Fixture", templateId);
        Stage1UtilityAttributeTransfer.TransferResult ambiguous =
                Stage1UtilityAttributeTransfer.applyGeneratedOutput(ambiguousSlots, ambiguousOutput);
        if (ambiguous.outcome() != Stage1UtilityAttributeTransfer.Outcome.UNKNOWN
                || ambiguous.appliedCount() != 0 || hasFixtureModifier(ambiguousOutput)) {
            throw new IllegalStateException("Q-05 ambiguous source was not rejected fail-closed.");
        }

        ItemStack absentOutput = createNormalAICraftOutput(
                "stage1-absent-source-fixture", "Absent Source Fixture", templateId);
        Stage1UtilityAttributeTransfer.TransferResult absent =
                Stage1UtilityAttributeTransfer.applyGeneratedOutput(emptyGrid(), absentOutput);
        if (absent.outcome() != Stage1UtilityAttributeTransfer.Outcome.UNKNOWN
                || absent.appliedCount() != 0 || hasFixtureModifier(absentOutput)) {
            throw new IllegalStateException("Q-05 absent source was not rejected fail-closed.");
        }

        ItemStack combatTemplate = new ItemStack(Items.PAPER);
        String combatModifierId = "aicraft:stage1_combat_rejection_fixture";
        combatTemplate.set(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE,
                        new AttributeModifier(
                                ResourceLocation.fromNamespaceAndPath("aicraft", "stage1_combat_rejection_fixture"),
                                1.0D,
                                AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .build());
        List<ItemStack> combatSlots = emptyGrid();
        combatSlots.set(4, combatTemplate);
        ItemStack combatOutput = createNormalAICraftOutput(
                "stage1-combat-rejection-fixture", "Combat Rejection Fixture", templateId);
        Stage1UtilityAttributeTransfer.TransferResult combat =
                Stage1UtilityAttributeTransfer.applyGeneratedOutput(combatSlots, combatOutput);
        if (combat.outcome() != Stage1UtilityAttributeTransfer.Outcome.PRESERVED_NOT_APPLIED
                || combat.appliedCount() != 0
                || hasModifier(combatOutput, combatModifierId)
                || !hasLedgerStatus(combatOutput, "minecraft:generic.attack_damage",
                        combatModifierId, Stage1UtilityAttributeTransfer.FieldStatus.PRESERVED_NOT_APPLIED)) {
            throw new IllegalStateException("Q-05 combat attribute was not preserved outside the transfer allowlist.");
        }
    }

    private static void requireApplied(
            Stage1UtilityAttributeTransfer.TransferResult result, ItemStack output, String label) {
        if (result.outcome() != Stage1UtilityAttributeTransfer.Outcome.APPLIED
                || result.sourceSlot() != 4
                || result.appliedCount() != 1
                || !hasFixtureModifier(output)
                || !hasExactAppliedLedger(output)) {
            throw new IllegalStateException(
                    "Q-05 CREATE did not apply exactly one verified movement-speed modifier to " + label
                            + ": " + result.explanation());
        }
    }

    private static ItemStack createNormalAICraftOutput(String id, String name, String templateId) {
        ItemStack output = new ItemStack(ItemInit.MAIN_ITEM.get());
        output.set(DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal(name));

        CompoundTag root = new CompoundTag();
        CompoundTag aicraft = new CompoundTag();
        aicraft.putString("id", id);
        aicraft.putString("name", name);
        aicraft.putString("itemClass", "standard");
        aicraft.putString("implementationType", "legacy");
        aicraft.putString("implementationId", "standard");
        aicraft.putString("implementationJavaClass", output.getItem().getClass().getName());
        aicraft.putString("templateRegistryId", templateId);
        aicraft.putString("outputAdapterId", "aicraft:standard");
        root.put("aicraft", aicraft);
        output.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
        return output;
    }

    private static boolean hasExactAppliedLedger(ItemStack output) {
        CompoundTag root = output.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        CompoundTag transfer = root.getCompound("stage1").getCompound("attributeTransfer");
        if (!"APPLIED".equals(transfer.getString("status")) || transfer.getInt("appliedCount") != 1) {
            return false;
        }
        ListTag ledger = transfer.getList("fields", net.minecraft.nbt.Tag.TAG_COMPOUND);
        return hasLedgerEntry(ledger, "minecraft:generic.movement_speed",
                FIXTURE_MODIFIER_ID, Stage1UtilityAttributeTransfer.FieldStatus.APPLIED.name());
    }

    private static boolean hasLedgerStatus(
            ItemStack output, String attributeId, String modifierId,
            Stage1UtilityAttributeTransfer.FieldStatus expectedStatus) {
        CompoundTag root = output.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        CompoundTag transfer = root.getCompound("stage1").getCompound("attributeTransfer");
        ListTag ledger = transfer.getList("fields", net.minecraft.nbt.Tag.TAG_COMPOUND);
        return hasLedgerEntry(ledger, attributeId, modifierId, expectedStatus.name());
    }

    private static boolean hasLedgerEntry(ListTag ledger, String attributeId, String modifierId, String status) {
        for (int i = 0; i < ledger.size(); i++) {
            CompoundTag entry = ledger.getCompound(i);
            if (attributeId.equals(entry.getString("attributeId"))
                    && modifierId.equals(entry.getString("modifierId"))
                    && status.equals(entry.getString("status"))) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasModifier(ItemStack output, String modifierId) {
        if (output == null || output.isEmpty() || !output.has(DataComponents.ATTRIBUTE_MODIFIERS)) return false;
        ItemAttributeModifiers modifiers = output.get(DataComponents.ATTRIBUTE_MODIFIERS);
        return modifiers != null && modifiers.modifiers().stream()
                .anyMatch(entry -> modifierId.equals(entry.modifier().id().toString()));
    }

    private static boolean hasFixtureModifier(ItemStack output) {
        if (output == null || output.isEmpty() || !output.has(DataComponents.ATTRIBUTE_MODIFIERS)) {
            return false;
        }
        ItemAttributeModifiers modifiers = output.get(DataComponents.ATTRIBUTE_MODIFIERS);
        if (modifiers == null) return false;
        for (ItemAttributeModifiers.Entry entry : modifiers.modifiers()) {
            ResourceLocation attributeId = BuiltInRegistries.ATTRIBUTE.getKey(entry.attribute().value());
            if (attributeId != null
                    && "minecraft:generic.movement_speed".equals(attributeId.toString())
                    && FIXTURE_MODIFIER_ID.equals(entry.modifier().id().toString())
                    && Double.compare(FIXTURE_AMOUNT, entry.modifier().amount()) == 0
                    && entry.modifier().operation() == AttributeModifier.Operation.ADD_VALUE
                    && entry.slot().equals(EquipmentSlotGroup.MAINHAND)) {
                return true;
            }
        }
        return false;
    }

    private static List<ItemStack> emptyGrid() {
        List<ItemStack> slots = new ArrayList<>(9);
        for (int i = 0; i < 9; i++) slots.add(ItemStack.EMPTY);
        return slots;
    }
}
