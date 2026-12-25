package com.watermelon0117.aicraft.items;

import com.watermelon0117.aicraft.gpt.opanai.ItemResult;
import net.minecraft.world.item.ItemStack;

/**
 * Explicit contract for an item class intended to be used as a fresh,
 * generated AICraft result by a trusted template-output adapter.
 *
 * Implementations must keep their generated registry identity and display
 * name in the stack's aicraft CustomData. They may attach item-specific
 * generated components here, but must not erase the existing aicraft
 * CustomData, recipe snapshot or transfer provenance.
 *
 * This contract does not prove gameplay mechanics. Those are checked
 * separately by TrustedItemMechanicAdapter against this exact output stack.
 */
public interface AICraftGeneratedOutput {
    /**
     * Called after the common generator has written generated ID/name,
     * template identity and provenance. Must be idempotent and must not
     * consume ingredients or perform external side effects.
     */
    void initializeAICraftOutput(
            ItemStack output, String generatedId, String displayName, ItemResult design);
}
