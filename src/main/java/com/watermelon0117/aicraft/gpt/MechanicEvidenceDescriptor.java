package com.watermelon0117.aicraft.gpt;

import java.util.Objects;

/**
 * One evidence statement about an implementation or a concrete item/block
 * state. Scope makes it explicit whether the fact is static or stack-bound.
 */
public record MechanicEvidenceDescriptor(
        String candidateRegistryId,
        String mechanic,
        ItemMechanicValidator.EvidenceState state,
        Scope scope,
        String source,
        String value
) {
    public MechanicEvidenceDescriptor {
        candidateRegistryId = candidateRegistryId == null ? "" : candidateRegistryId;
        mechanic = Objects.requireNonNull(mechanic, "mechanic");
        state = Objects.requireNonNull(state, "state");
        scope = Objects.requireNonNull(scope, "scope");
        source = source == null ? "unknown source" : source;
        value = value == null ? "" : value;
    }

    public MechanicEvidenceDescriptor(String mechanic,
                                      ItemMechanicValidator.EvidenceState state,
                                      Scope scope, String source, String value) {
        this("", mechanic, state, scope, source, value);
    }

    public MechanicEvidenceDescriptor withCandidateRegistryId(String registryId) {
        if (candidateRegistryId.equals(registryId)) return this;
        if (!candidateRegistryId.isBlank() && !candidateRegistryId.equals(registryId)) {
            throw new IllegalArgumentException("Evidence already belongs to " + candidateRegistryId);
        }
        return new MechanicEvidenceDescriptor(registryId, mechanic, state, scope, source, value);
    }

    public enum Scope {
        IMPLEMENTATION,
        DEFAULT_ITEM_STACK_PROBE,
        ACTUAL_ITEM_STACK,
        BLOCK_DEFAULT_STATE
    }
}
