package com.mismotomos.aicraft.runtime;

import net.minecraft.world.item.Item;

/**
 * First clean-room generated-item output family.
 *
 * The registered Item is only the carrier for per-stack AICraft identity and
 * provenance. A source template is never returned as the crafted result.
 */
public final class Stage1GeneratedItem extends Item {
    public Stage1GeneratedItem() {
        super(new Item.Properties().stacksTo(64));
    }
}
