package com.mismotomos.aicraft.runtime;

import net.minecraft.world.item.Item;

/**
 * Neutral Stage 1 source template. It deliberately adds no use/useOn/tick,
 * combat, equipment, food, storage or capability behavior. Generated results
 * are separate Stage1GeneratedItem stacks and never reuse this source Item.
 */
public final class Stage1GenericBaseItem extends Item {
    public Stage1GenericBaseItem() {
        super(new Item.Properties().stacksTo(64));
    }
}
