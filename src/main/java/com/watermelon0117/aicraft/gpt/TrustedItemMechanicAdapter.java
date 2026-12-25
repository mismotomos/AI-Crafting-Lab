package com.watermelon0117.aicraft.gpt;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Set;

/**
 * Extension point for compiled mod integrations whose mechanics cannot be
 * inferred from generic NeoForge ItemStack APIs.
 *
 * The adapter must inspect the supplied stack and report only facts it can
 * prove. It must not infer mechanics from display names or textures.
 */
public interface TrustedItemMechanicAdapter {
    /** Stable mod-qualified adapter ID, for example "examplemod:energy_tool". */
    String id();

    /** Return true only for the Item implementations this adapter understands. */
    boolean supports(Item item);

    /**
     * Inspect this exact stack. During index construction it is a default
     * probe stack and requestedMechanics is empty. During craft validation it
     * is either the actual source ingredient or the exact fresh generated
     * output stack; requestedMechanics contains the exact mechanic labels
     * returned by ItemMechanicValidator. The caller—not the adapter—owns the
     * stack's role and candidate identity.
     *
     * Return only relevant, evidence-backed facts about this supplied stack.
     * Never create or substitute another ItemStack, and never claim that
     * inspecting a source template proves behavior on a distinct output.
     */
    List<MechanicAdapterEvidence> inspect(ItemStack stack, Set<String> requestedMechanics);
}
