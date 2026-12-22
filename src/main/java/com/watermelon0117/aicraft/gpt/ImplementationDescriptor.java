package com.watermelon0117.aicraft.gpt;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Immutable index entry for one exact registered Item or Block.
 *
 * Registry identity is always the full namespaced ID. Evidence contains its
 * provenance and scope; values observed on a default ItemStack are not
 * represented as values from the player's actual crafting stack.
 */
public record ImplementationDescriptor(
        String registryId,
        String modId,
        Kind kind,
        String javaClass,
        List<String> classHierarchy,
        String descriptionKey,
        boolean generationAllowed,
        Map<String, String> staticProperties,
        List<MechanicEvidenceDescriptor> staticEvidence
) {
    public ImplementationDescriptor {
        registryId = Objects.requireNonNull(registryId, "registryId");
        modId = Objects.requireNonNull(modId, "modId");
        kind = Objects.requireNonNull(kind, "kind");
        javaClass = Objects.requireNonNull(javaClass, "javaClass");
        classHierarchy = List.copyOf(classHierarchy == null ? List.of() : classHierarchy);
        descriptionKey = descriptionKey == null ? "" : descriptionKey;
        staticProperties = Map.copyOf(staticProperties == null ? Map.of() : staticProperties);
        String exactRegistryId = registryId;
        staticEvidence = (staticEvidence == null ? List.<MechanicEvidenceDescriptor>of() : staticEvidence)
                .stream().map(evidence -> evidence.withCandidateRegistryId(exactRegistryId)).toList();
    }

    public enum Kind {
        ITEM,
        BLOCK
    }

    public boolean hasVerifiedStaticEvidence(String mechanic) {
        return staticEvidence.stream().anyMatch(evidence ->
                evidence.mechanic().equals(mechanic)
                        && evidence.state() == ItemMechanicValidator.EvidenceState.VERIFIED);
    }
}
