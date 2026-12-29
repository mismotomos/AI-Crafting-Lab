package com.mismotomos.aicraft.runtime;

import com.watermelon0117.aicraft.items.MainItem;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

import java.util.function.Consumer;

/**
 * Fresh Stage 1 output carrier.
 *
 * It reuses AICraft's established dynamic-item identity and inventory
 * lifecycle, while this class provides a distinct registered Item identity.
 * Its initial static icon is deliberately neutral until Visual Architect
 * texture generation is connected to this clean-room path.
 */
public final class Stage1GeneratedItem extends MainItem {
    public Stage1GeneratedItem() {
        super(new Properties().stacksTo(64));
    }

    /** Keep the bundled item model for the neutral placeholder icon. */
    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        // Stage 1 texture integration is a separate open work package.
    }
}
