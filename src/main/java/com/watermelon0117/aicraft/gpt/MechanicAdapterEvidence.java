package com.watermelon0117.aicraft.gpt;

import java.util.Objects;

/**
 * Evidence returned by a trusted, compiled mod integration adapter.
 * Adapters are ordinary Java code registered by mod authors; no generated
 * source or reflection-based class loading is supported.
 */
public record MechanicAdapterEvidence(
        String mechanic,
        ItemMechanicValidator.EvidenceState state,
        String source,
        String value
) {
    public MechanicAdapterEvidence {
        mechanic = Objects.requireNonNull(mechanic, "mechanic").trim();
        if (mechanic.isBlank()) {
            throw new IllegalArgumentException("A mechanic evidence key is required.");
        }
        state = Objects.requireNonNull(state, "state");
        source = source == null || source.isBlank() ? "trusted adapter" : source;
        value = value == null ? "" : value;
    }
}
