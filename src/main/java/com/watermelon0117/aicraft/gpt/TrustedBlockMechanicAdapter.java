package com.watermelon0117.aicraft.gpt;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.Set;

/**
 * Extension point for compiled mod integrations whose block mechanics are
 * not represented by generic BlockState properties/tags.
 */
public interface TrustedBlockMechanicAdapter {
    /** Stable mod-qualified adapter ID, for example "examplemod:machine_ports". */
    String id();

    /** Return true only for the Block implementations this adapter understands. */
    boolean supports(Block block);

    /**
     * Inspect the exact supplied state. requestedFacts uses the catalog's
     * fact keys (for example "mineable_pickaxe", "block_entity" or "fluid").
     * Do not infer mechanics from model names or textures.
     */
    List<MechanicAdapterEvidence> inspect(BlockState state, Set<String> requestedFacts);
}
