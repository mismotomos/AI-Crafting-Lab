package com.mismotomos.aicraft.runtime;

import com.watermelon0117.aicraft.common.ItemStackArray;
import com.watermelon0117.aicraft.gpt.GeneratedItem;
import com.watermelon0117.aicraft.gpt.GeneratedItemClassRegistry;
import com.watermelon0117.aicraft.gpt.opanai.ItemResult;
import com.watermelon0117.aicraft.init.ItemInit;
import com.watermelon0117.aicraft.items.AICraftElytraItem;
import com.watermelon0117.aicraft.items.AICraftGeneratedOutput;
import com.watermelon0117.aicraft.items.MainItem;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ElytraItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

/**
 * Opt-in CREATE/save/second-process-RELOAD acceptance for a native Elytra output.
 * The test exercises Minecraft's real ElytraItem hooks on the fresh generated
 * ItemStack; it never relies on an item name or on static catalogue text.
 */
public final class Stage1ElytraTransferAcceptance {
    private static final String JVM_PROPERTY = Stage1UtilityAttributeAcceptance.JVM_PROPERTY;
    private static final String ADAPTER_ID = "aicraft:elytra_gliding";
    private static final String OUTPUT_ID = "stage1-elytra-gliding";
    private static final String DISPLAY_NAME = "Stage1 Native Elytra Glider";
    private static final int SOURCE_DAMAGE = 37;
    private static final int MAX_DAMAGE = 432;

    private Stage1ElytraTransferAcceptance() {
    }

    public static void run(ServerLevel level) {
        if (!Boolean.getBoolean(JVM_PROPERTY)) return;
        verifyResolverBoundaries();
        Stage1ElytraTransferProofData proof = Stage1ElytraTransferProofData.get(level);
        switch (proof.phase()) {
            case "EMPTY" -> create(level, proof);
            case "CREATED" -> verifyReload(level, proof);
            case "VERIFIED" -> System.out.println(
                    "[AICRAFT_STAGE1_ELYTRA] ALREADY_VERIFIED native gliding output is intact.");
            default -> throw new IllegalStateException(
                    "Native Elytra acceptance proof has an unknown SavedData state: " + proof.phase());
        }
    }

    private static void create(ServerLevel level, Stage1ElytraTransferProofData proof) {
        ItemStack output = createNativeOutput();
        verifyNativeOutput(level, output);
        proof.created(output);
        System.out.println("[AICRAFT_STAGE1_ELYTRA] CREATE_PASS"
                + " output=aicraft:meta_elytra_item"
                + " template=minecraft:elytra"
                + " adapter=" + ADAPTER_ID
                + " durability=" + output.getDamageValue() + "/" + output.getMaxDamage()
                + " chestSlot=PASS canElytraFly=PASS elytraFlightTick=PASS mechanic=VERIFIED");
    }

    private static void verifyReload(ServerLevel level, Stage1ElytraTransferProofData proof) {
        ItemStack output = proof.output();
        verifyNativeOutput(level, output);
        proof.verified();
        System.out.println("[AICRAFT_STAGE1_ELYTRA] RELOAD_PASS"
                + " id=" + MainItem.getID(output)
                + " template=" + MainItem.getAICraftData(output).getString("templateRegistryId")
                + " durability=" + output.getDamageValue() + "/" + output.getMaxDamage()
                + " chestSlot=PASS canElytraFly=PASS elytraFlightTick=PASS mechanic=VERIFIED");
    }

    private static ItemStack createNativeOutput() {
        ItemStack source = new ItemStack(Items.ELYTRA);
        source.setDamageValue(SOURCE_DAMAGE);

        ItemStack[] grid = new ItemStack[9];
        for (int i = 0; i < grid.length; i++) grid[i] = ItemStack.EMPTY;
        grid[0] = new ItemStack(Items.PAPER);
        grid[4] = source;
        grid[8] = new ItemStack(Items.STRING);

        ItemResult design = design("minecraft:elytra", ADAPTER_ID);
        ItemStack output = GeneratedItem.makeItem(
                design, OUTPUT_ID, DISPLAY_NAME, new ItemStackArray(grid));

        if (output.isEmpty()
                || output.getItem() == source.getItem()
                || !(output.getItem() instanceof AICraftElytraItem)
                || !(output.getItem() instanceof ElytraItem)
                || !(output.getItem() instanceof AICraftGeneratedOutput)) {
            throw new IllegalStateException(
                    "Trusted Elytra adapter did not create a fresh AICraft ElytraItem output.");
        }
        return output;
    }

    private static void verifyNativeOutput(ServerLevel level, ItemStack output) {
        if (output == null || output.isEmpty()
                || !(output.getItem() instanceof AICraftElytraItem nativeOutput)
                || !(output.getItem() instanceof ElytraItem)
                || !(output.getItem() instanceof AICraftGeneratedOutput)
                || !MainItem.isMainItem(output)) {
            throw new IllegalStateException("Saved native Elytra output is not a generated AICraftElytraItem.");
        }

        var data = MainItem.getAICraftData(output);
        if (!OUTPUT_ID.equals(data.getString("id"))
                || !"minecraft:elytra".equals(data.getString("templateRegistryId"))
                || !("trusted_output:" + ADAPTER_ID).equals(data.getString("outputAdapterId"))
                || !nativeOutput.getClass().getName().equals(data.getString("implementationJavaClass"))
                || !"verified".equals(data.getString("mechanicStatus"))
                || output.getMaxDamage() != MAX_DAMAGE
                || output.getMaxStackSize() != 1
                || output.getDamageValue() != SOURCE_DAMAGE
                || nativeOutput.getEquipmentSlot() != EquipmentSlot.CHEST) {
            throw new IllegalStateException(
                    "Native Elytra identity/template/adapter/durability/mechanic metadata mismatch: " + data);
        }

        FakePlayer fakePlayer = FakePlayerFactory.getMinecraft(level);
        if (!nativeOutput.canElytraFly(output, fakePlayer)) {
            throw new IllegalStateException("A fresh partially damaged AICraft Elytra cannot activate vanilla gliding.");
        }
        if (!nativeOutput.elytraFlightTick(output, fakePlayer, 1)) {
            throw new IllegalStateException("AICraft Elytra did not continue the native elytraFlightTick path.");
        }

        ItemStack broken = output.copy();
        broken.setDamageValue(broken.getMaxDamage());
        if (nativeOutput.canElytraFly(broken, fakePlayer)) {
            throw new IllegalStateException("A fully damaged AICraft Elytra incorrectly remains glidable.");
        }

        var durabilityOutcome = findOutcome(data, "durability");
        if (durabilityOutcome == null
                || !"APPLIED".equals(durabilityOutcome.getString("status"))
                || durabilityOutcome.getInt("sourceSlot") != 4
                || !"minecraft:elytra".equals(durabilityOutcome.getString("sourceRegistryId"))) {
            throw new IllegalStateException(
                    "Exact template Elytra durability was not transferred from the unique source slot: " + durabilityOutcome);
        }
    }

    private static void verifyResolverBoundaries() {
        if (!GeneratedItemClassRegistry.isAllowedItemImplementation(Items.ELYTRA)
                || GeneratedItemClassRegistry.isAllowedItemImplementation(ItemInit.MAIN_ELYTRA_ITEM.get())) {
            throw new IllegalStateException("Elytra template/output separation is not enforced.");
        }
        GeneratedItemClassRegistry.ResolvedImplementation legacyFallback =
                GeneratedItemClassRegistry.resolve(design("minecraft:elytra", ""));
        if (!(legacyFallback.stack().getItem() instanceof MainItem)
                || legacyFallback.stack().getItem() instanceof ElytraItem
                || legacyFallback.adapterMechanicsVerified()
                || !"aicraft:dynamic_item_unverified_template".equals(legacyFallback.adapterId())) {
            throw new IllegalStateException(
                    "A legacy Elytra response without output_adapter_id must remain a generic UNKNOWN output, never a native Elytra.");
        }
        expectResolverReject(design("minecraft:elytra", "aicraft:not_registered"));
        expectResolverReject(design("minecraft:paper", ADAPTER_ID));
    }

    private static void expectResolverReject(ItemResult design) {
        try {
            GeneratedItemClassRegistry.resolve(design);
        } catch (IllegalArgumentException expected) {
            return;
        }
        throw new IllegalStateException(
                "Trusted Elytra adapter resolver accepted a missing, wrong or mismatched adapter selection.");
    }

    private static ItemResult design(String templateId, String adapterId) {
        ItemResult design = new ItemResult();
        design.implementation_type = "item";
        design.implementation_id = templateId;
        design.item_class = templateId;
        design.output_adapter_id = adapterId;
        design.requires_mechanic = true;
        design.mechanic_description = "Functional Elytra gliding";
        return design;
    }

    private static net.minecraft.nbt.CompoundTag findOutcome(
            net.minecraft.nbt.CompoundTag aicraft, String field) {
        net.minecraft.nbt.ListTag outcomes =
                aicraft.getList("transferOutcomes", net.minecraft.nbt.Tag.TAG_COMPOUND);
        for (int i = 0; i < outcomes.size(); i++) {
            net.minecraft.nbt.CompoundTag entry = outcomes.getCompound(i);
            if (field.equals(entry.getString("field"))) return entry;
        }
        return null;
    }
}
