package com.watermelon0117.aicraft.gpt;

import java.util.Objects;

/**
 * One evidence statement about an implementation or a concrete item/block
 * state. Scope makes it explicit whether the fact is static or stack-bound.
 */
public record MechanicEvidenceDescriptor(
        String mechanic,
        ItemMechanicValidator.EvidenceState state,
        Scope scope,
        String source,
        String value
) {
    public MechanicEvidenceDescriptor {
        mechanic = Objects.requireNonNull(mechanic, "mechanic");
        state = Objects.requireNonNull(state, "state");
        scope = Objects.requireNonNull(scope, "scope");
        source = source == null ? "unknown source" : source;
        value = value == null ? "" : value;
    }

    public enum Scope {
        IMPLEMENTATION,
        DEFAULT_ITEM_STACK_PROBE,
        ACTUAL_ITEM_STACK,
        BLOCK_DEFAULT_STATE
    }
}
