package com.mismotomos.aicraft.runtime;

import net.minecraft.world.item.Item;

/**
 * Independent Stage 1 output carrier.
 *
 * The crafted stack owns its identity and data components. This type does not
 * inherit from AICraftingTable's MainItem or reuse any legacy output lifecycle.
 */
public final class Stage1UtilityOutputItem extends Item {
    public Stage1UtilityOutputItem() {
        super(new Item.Properties().stacksTo(1));
    }
}
