package com.mismotomos.aicraft.runtime;

import com.watermelon0117.aicraft.common.AICraftEnergyStorage;
import com.watermelon0117.aicraft.common.ItemStackArray;
import com.watermelon0117.aicraft.gpt.GeneratedItem;
import com.watermelon0117.aicraft.gpt.opanai.ItemResult;
import com.watermelon0117.aicraft.init.ItemInit;
import com.watermelon0117.aicraft.items.MainItem;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;

/** Opt-in CREATE/save/second-process-RELOAD acceptance for real Item EnergyStorage transfer. */
public final class Stage1EnergyTransferAcceptance {
    private static final String JVM_PROPERTY = Stage1UtilityAttributeAcceptance.JVM_PROPERTY;
    private static final String CHARGED_ID = "stage1-energy-charged";
    private static final String EMPTY_ID = "stage1-energy-empty";
    private static final String NO_CAPABILITY_ID = "stage1-energy-no-capability";
    private static final int CAPACITY = 1_200;
    private static final int CHARGE = 735;

    private Stage1EnergyTransferAcceptance() {
    }

    public static void run(ServerLevel level) {
        if (!Boolean.getBoolean(JVM_PROPERTY)) return;
        if (!Stage1EnergySnapshot.selfTest() || !AICraftEnergyStorage.selfTest()) {
            throw new IllegalStateException("Stage 1 EnergyStorage state-policy or output-capability self-test failed.");
        }
        Stage1EnergyTransferProofData proof = Stage1EnergyTransferProofData.get(level);
        switch (proof.phase()) {
            case "EMPTY" -> create(proof);
            case "CREATED" -> verifyReload(proof);
            case "VERIFIED" -> System.out.println(
                    "[AICRAFT_STAGE1_ENERGY] ALREADY_VERIFIED charged/empty/no-capability proof is intact.");
            default -> throw new IllegalStateException(
                    "Stage 1 energy proof has an unknown SavedData state: " + proof.phase());
        }
    }

    private static void create(Stage1EnergyTransferProofData proof) {
        ItemStack chargedOutput = generate(CHARGED_ID, "Stage1 Charged Energy Output", energySource(CHARGE));
        ItemStack emptyOutput = generate(EMPTY_ID, "Stage1 Empty Energy Output", energySource(0));
        ItemStack noCapabilityOutput = generate(NO_CAPABILITY_ID,
                "Stage1 No Capability Output", new ItemStack(Items.PAPER));

        verifyGenerated(chargedOutput, CHARGED_ID,
                Stage1EnergySnapshot.State.CHARGED, CHARGE, CAPACITY, "APPLIED", 4);
        verifyGenerated(emptyOutput, EMPTY_ID,
                Stage1EnergySnapshot.State.EMPTY, 0, CAPACITY, "APPLIED", 4);
        verifyGenerated(noCapabilityOutput, NO_CAPABILITY_ID,
                Stage1EnergySnapshot.State.NO_CAPABILITY, 0, 0, "MISSING", 4);

        proof.created(chargedOutput, emptyOutput, noCapabilityOutput);
        System.out.println("[AICRAFT_STAGE1_ENERGY] CREATE_PASS"
                + " charged=" + CHARGE + "/" + CAPACITY
                + " empty=0/" + CAPACITY
                + " noCapability=NO_CAPABILITY source=aicraft:meta_item");
    }

    private static void verifyReload(Stage1EnergyTransferProofData proof) {
        verifyGenerated(proof.chargedOutput(), CHARGED_ID,
                Stage1EnergySnapshot.State.CHARGED, CHARGE, CAPACITY, "APPLIED", 4);
        verifyGenerated(proof.emptyOutput(), EMPTY_ID,
                Stage1EnergySnapshot.State.EMPTY, 0, CAPACITY, "APPLIED", 4);
        verifyGenerated(proof.noCapabilityOutput(), NO_CAPABILITY_ID,
                Stage1EnergySnapshot.State.NO_CAPABILITY, 0, 0, "MISSING", 4);
        proof.verified();
        System.out.println("[AICRAFT_STAGE1_ENERGY] RELOAD_PASS"
                + " charged=" + CHARGE + "/" + CAPACITY
                + " empty=0/" + CAPACITY
                + " noCapability=NO_CAPABILITY sourceValuesAndOutputCapabilities=PRESERVED");
    }

    private static ItemStack energySource(int stored) {
        ItemStack source = new ItemStack(ItemInit.MAIN_ITEM.get());
        AICraftEnergyStorage.configure(source, CAPACITY, stored, true, true);
        IEnergyStorage storage = source.getCapability(Capabilities.EnergyStorage.ITEM);
        if (storage == null || storage.getEnergyStored() != stored
                || storage.getMaxEnergyStored() != CAPACITY) {
            throw new IllegalStateException("Could not construct a readable test energy ingredient.");
        }
        return source;
    }

    private static ItemStack generate(String id, String displayName, ItemStack source) {
        ItemStack[] grid = new ItemStack[9];
        for (int i = 0; i < grid.length; i++) grid[i] = ItemStack.EMPTY;
        grid[0] = new ItemStack(Items.REDSTONE);
        grid[4] = source;
        grid[8] = new ItemStack(Items.COPPER_INGOT);
        ItemResult design = new ItemResult();
        design.implementation_type = "item";
        design.implementation_id = "minecraft:paper";
        design.item_class = "minecraft:paper";
        ItemStack output = GeneratedItem.makeItem(design, id, displayName, new ItemStackArray(grid));
        if (output.isEmpty() || output == source || !MainItem.isMainItem(output)
                || !id.equals(MainItem.getID(output))) {
            throw new IllegalStateException("Energy transfer did not create a fresh AICraft output: " + id);
        }
        return output;
    }

    private static void verifyGenerated(
            ItemStack output, String expectedId, Stage1EnergySnapshot.State expectedCondition,
            int expectedStored, int expectedCapacity, String expectedChargeLedger, int expectedSourceSlot) {
        if (output == null || output.isEmpty() || !MainItem.isMainItem(output)) {
            throw new IllegalStateException("Saved energy result is not a generated AICraft item: " + expectedId);
        }
        CompoundTag aicraft = MainItem.getAICraftData(output);
        IEnergyStorage storage = output.getCapability(Capabilities.EnergyStorage.ITEM);
        Stage1EnergySnapshot.Snapshot resultSnapshot = Stage1EnergySnapshot.inspect(storage);
        CompoundTag capacityOutcome = findOutcome(aicraft, "energy_capacity");
        CompoundTag chargeOutcome = findOutcome(aicraft, "energy_charge");

        boolean shouldHaveCapability = expectedCapacity > 0;
        boolean capabilityMatches = shouldHaveCapability
                ? resultSnapshot.hasReadableCapacity()
                    && resultSnapshot.stored() == expectedStored
                    && resultSnapshot.capacity() == expectedCapacity
                    && resultSnapshot.canReceive() && resultSnapshot.canExtract()
                : resultSnapshot.state() == Stage1EnergySnapshot.State.NO_CAPABILITY;

        if (!expectedId.equals(aicraft.getString("id"))
                || !expectedCondition.name().equals(aicraft.getString("sourceEnergyCondition"))
                || aicraft.getInt("sourceEnergyStored") != expectedStored
                || aicraft.getInt("sourceEnergyCapacity") != expectedCapacity
                || aicraft.getInt("sourceEnergySlot") != expectedSourceSlot
                || !capabilityMatches
                || chargeOutcome == null
                || !expectedChargeLedger.equals(chargeOutcome.getString("status"))
                || chargeOutcome.getInt("sourceSlot") != expectedSourceSlot
                || (expectedCapacity > 0 && (capacityOutcome == null
                    || !"APPLIED".equals(capacityOutcome.getString("status"))))
                || (expectedCapacity == 0 && (capacityOutcome == null
                    || !"MISSING".equals(capacityOutcome.getString("status"))))
                || !"PASS".equals(aicraft.getString("resultEnergyVerification"))
                || aicraft.getInt("resultEnergyStored") != expectedStored
                || aicraft.getInt("resultEnergyCapacity") != expectedCapacity) {
            throw new IllegalStateException(
                    "Energy source condition/output capability/ledger mismatch for " + expectedId + ": " + aicraft);
        }
    }

    private static CompoundTag findOutcome(CompoundTag aicraft, String field) {
        ListTag outcomes = aicraft.getList("transferOutcomes", net.minecraft.nbt.Tag.TAG_COMPOUND);
        for (int i = 0; i < outcomes.size(); i++) {
            CompoundTag entry = outcomes.getCompound(i);
            if (field.equals(entry.getString("field"))) return entry;
        }
        return null;
    }
}
