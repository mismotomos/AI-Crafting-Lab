package com.watermelon0117.aicraft.gpt;

import com.watermelon0117.aicraft.gpt.opanai.ItemResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Trusted compiled bridge from a registered vanilla/mod Item template to a
 * fresh AICraft output implementation.
 *
 * Integrations register ordinary Java code; the AI may select only this
 * adapter's stable ID. It cannot supply bytecode, class names to load, or
 * executable source. The adapter must return a new output stack whose Item
 * identity differs from the selected source template.
 *
 * This adapter creates the output implementation only. Requested gameplay
 * mechanics are verified separately on that exact output stack by a
 * TrustedItemMechanicAdapter. An adapter's description/name is never proof
 * that a requested mechanic exists.
 */
public interface TrustedItemTemplateOutputAdapter {
    /** Stable namespaced ID, for example "examplemod:aicraft_staff_output". */
    String id();

    /** Return true only for source template Item classes this adapter supports. */
    boolean supports(Item template);

    /**
     * Create a fresh AICraft output for the selected source template.
     * Do not return the template or any copy of the source ItemStack. This
     * method may be called more than once while the generator validates its
     * plan and chooses texture routing, so it must be side-effect-free and
     * deterministic for the supplied template/design. Do not persist state
     * or consume ingredients here; common craft finalization handles that.
     *
     * The returned Item must implement AICraftGeneratedOutput. Returning an
     * unrelated new vanilla/mod Item is rejected even when its identity differs
     * from the source template. This ensures the adapter returns a generated
     * AICraft output rather than merely a different item.
     */
    ItemStack createOutput(Item template, ItemResult design);

    /** Human-readable routing hint for the AI catalogue; never mechanic evidence. */
    String description();

    /**
     * True when the fresh output uses the mod's generated Visual Architect
     * texture pipeline. Adapters with a fixed bundled model may return false.
     */
    default boolean usesGeneratedTexture() {
        return true;
    }

    /**
     * Allows a compatibility-only generic fallback when an older response omits
     * output_adapter_id. The fallback must remain mechanic UNKNOWN and must never
     * be treated as this adapter's native output. Defaults to false.
     */
    default boolean allowUnselectedLegacyFallback() {
        return false;
    }
}
