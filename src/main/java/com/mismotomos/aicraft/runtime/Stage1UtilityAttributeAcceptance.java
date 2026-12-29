package com.mismotomos.aicraft.runtime;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;

import java.util.ArrayList;
import java.util.List;

/**
 * Runs only when the server JVM is explicitly started with
 * -Daicraft.stage1UtilityAttributeAcceptance=true. The first process creates
 * and saves a fixture; the next process proves the component and provenance
 * survived a real world reload.
 */
public final class Stage1UtilityAttributeAcceptance {
    public static final String JVM_PROPERTY = "aicraft.stage1UtilityAttributeAcceptance";
    private static final String FIXTURE_MODIFIER_ID = "aicraft:stage1_speed_fixture";
    private static final double FIXTURE_AMOUNT = 0.05D;
    private static final String FIXTURE_OUTPUT_ID = "stage1-utility-speed-fixture";
    private static final String FIXTURE_NAME = "Stage1 Utility Speed Fixture";
    private static final String FINGERPRINT = "stage1-q05-utility-attribute-fixture-v1";

    private Stage1UtilityAttributeAcceptance() {
    }

    public static void run(ServerLevel level) {
        if (!Boolean.getBoolean(JVM_PROPERTY)) return;

        Stage1UtilityAttributeProofData proof = Stage1UtilityAttributeProofData.get(level);
        switch (proof.phase()) {
            case "EMPTY" -> create(level, proof);
            case "CREATED" -> verifyReload(proof);
            case "VERIFIED" -> System.out.println(
                    "[AICRAFT_STAGE1_ATTRIBUTE] ALREADY_VERIFIED persistent Q-05 fixture is intact.");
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

        ItemStack output = Stage1IndependentOutputFactory.create(
                FIXTURE_OUTPUT_ID, FIXTURE_NAME, templateId, FINGERPRINT, slots);
        Stage1UtilityAttributeTransfer.TransferResult transfer =
                Stage1UtilityAttributeTransfer.apply(slots, templateId, output);

        if (transfer.outcome() != Stage1UtilityAttributeTransfer.Outcome.APPLIED
                || transfer.sourceSlot() != 4
                || transfer.appliedCount() != 1
                || !hasFixtureModifier(output)) {
            throw new IllegalStateException(
                    "Q-05 CREATE did not apply exactly one verified movement-speed modifier: "
                            + transfer.explanation());
        }

        proof.created(output);
        System.out.println("[AICRAFT_STAGE1_ATTRIBUTE] CREATE_PASS"
                + " output=" + BuiltInRegistries.ITEM.getKey(output.getItem())
                + " template=" + templateId
                + " sourceSlot=4 applied=1 fingerprint=" + FINGERPRINT);
    }

    private static void verifyReload(Stage1UtilityAttributeProofData proof) {
        ItemStack output = proof.output();
        if (!Stage1IndependentOutputFactory.isFreshOutput(output)
                || !hasFixtureModifier(output)) {
            throw new IllegalStateException(
                    "Q-05 second-process VERIFY did not find the saved fresh output and utility modifier.");
        }

        CompoundTag root = output.getOrDefault(DataComponents.CUSTOM_DATA,
                net.minecraft.world.item.component.CustomData.EMPTY).copyTag();
        CompoundTag stage1 = root.getCompound("stage1");
        CompoundTag transfer = stage1.getCompound("attributeTransfer");
        ListTag ledger = transfer.getList("fields", net.minecraft.nbt.Tag.TAG_COMPOUND);
        boolean exactAppliedField = false;
        for (int i = 0; i < ledger.size(); i++) {
            CompoundTag entry = ledger.getCompound(i);
            if ("minecraft:generic.movement_speed".equals(entry.getString("attributeId"))
                    && FIXTURE_MODIFIER_ID.equals(entry.getString("modifierId"))
                    && "APPLIED".equals(entry.getString("status"))
                    && Double.compare(FIXTURE_AMOUNT, entry.getDouble("amount")) == 0) {
                exactAppliedField = true;
                break;
            }
        }
        if (!FIXTURE_OUTPUT_ID.equals(stage1.getString("id"))
                || !FINGERPRINT.equals(stage1.getString("recipeFingerprint"))
                || !"minecraft:paper".equals(stage1.getString("selectedTemplateId"))
                || stage1.getInt("selectedTemplateSlot") != 4
                || !"APPLIED".equals(transfer.getString("status"))
                || transfer.getInt("sourceSlot") != 4
                || transfer.getInt("appliedCount") != 1
                || !exactAppliedField) {
            throw new IllegalStateException(
                    "Q-05 second-process VERIFY found incomplete identity/provenance/transfer field ledger: " + transfer);
        }

        proof.verified();
        System.out.println("[AICRAFT_STAGE1_ATTRIBUTE] RELOAD_PASS"
                + " id=" + stage1.getString("id")
                + " template=" + stage1.getString("selectedTemplateId")
                + " movementSpeedModifier=" + FIXTURE_MODIFIER_ID
                + " amount=" + FIXTURE_AMOUNT
                + " transfer=APPLIED");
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
