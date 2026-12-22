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
     * probe stack and requestedMechanics is empty. During crafting validation
     * it is the real ingredient stack and contains the requested mechanic
     * labels (the exact display labels returned by ItemMechanicValidator).
     * Return only relevant, evidence-backed facts. Never create or substitute
     * another ItemStack.
     */
    List<MechanicAdapterEvidence> inspect(ItemStack stack, Set<String> requestedMechanics);
}
