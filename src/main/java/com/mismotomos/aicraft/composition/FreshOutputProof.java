package com.mismotomos.aicraft.composition;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Immutable, proof-only record for one proposed fresh AICraft output.
 *
 * <p>This type validates the internal consistency of evidence supplied by a
 * trusted server-side creator/inspector. It does not create, register, inspect,
 * persist, or grant behavior to an ItemStack or Block. A PASS means only that
 * every requirement represented by this proof has matching PASS evidence for
 * the same generated output identity.</p>
 *
 * <p>Template/oracle/ingredient identities are retained separately from the
 * generated output identity. Registry IDs identify implementation types;
 * generated IDs and instance tokens identify one specific craft/result.</p>
 */
public final class FreshOutputProof {
    public static final int SCHEMA_VERSION = 1;
    public static final int CRAFTING_SLOT_COUNT = 9;

    private static final int MAX_MECHANIC_EVIDENCE = 16;
    private static final int MAX_STATE_TRANSFER_EVIDENCE = 48;
    private static final int MAX_ID_LENGTH = 193;
    private static final Pattern RESOURCE_LOCATION =
            Pattern.compile("[a-z0-9_.-]{1,64}:[a-z0-9/._-]{1,128}");
    private static final Pattern CANONICAL_UUID =
            Pattern.compile("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");
    private static final Pattern SHA_256 = Pattern.compile("[0-9a-f]{64}");
    private static final Pattern SEMANTIC_VERSION =
            Pattern.compile("[0-9]{1,4}\\.[0-9]{1,4}\\.[0-9]{1,4}(?:-[a-z0-9.-]{1,32})?");

    /** Registry category of the newly generated output implementation. */
    public enum OutputKind {
        ITEM,
        BLOCK
    }

    /**
     * Benign output families represented by this contract. Unsupported is an
     * explicit holding state: it can never produce an overall PASS.
     */
    public enum OutputFamily {
        ORDINARY_ITEM,
        FOOD,
        BRUSH,
        NON_COMBAT_TOOL,
        BUILDING_BLOCK,
        UNSUPPORTED
    }

    /** Evidence outcome. UNKNOWN is never equivalent to PASS or absence. */
    public enum EvidenceStatus {
        PASS,
        FAIL,
        UNKNOWN
    }

    /** Overall proof outcome, derived from the requirements and evidence. */
    public enum ProofStatus {
        PASS,
        FAIL,
        UNKNOWN
    }

    /** Supported non-combat mechanics that may be independently inspected. */
    public enum MechanicKey {
        BASIC_USE,
        DURABILITY,
        ENERGY_STORAGE,
        FOOD_CONSUMPTION,
        BRUSH_ACTION,
        UTILITY_TOOL_ACTION,
        BLOCK_PLACEMENT,
        BLOCK_STATE
    }

    /** State categories are data-transfer facts, not executable behavior. */
    public enum StateKey {
        DAMAGE_STATE,
        ENCHANTMENT_DATA,
        NON_COMBAT_ATTRIBUTE_DATA,
        ENERGY_CHARGE,
        ENERGY_CAPACITY,
        CUSTOM_COMPONENT_DATA
    }

    /**
     * Identity of the actual new output. All three values are distinct fields:
     * a per-craft UUID, a runtime instance token, and the AICraft implementation
     * registry ID.
     */
    public record OutputIdentity(
            String generatedOutputId,
            String instanceToken,
            String implementationRegistryId
    ) {
        public OutputIdentity {
            generatedOutputId = requireUuid(generatedOutputId, "generated output ID");
            instanceToken = requireUuid(instanceToken, "output instance token");
            implementationRegistryId = requireAICraftId(
                    implementationRegistryId, "output implementation registry ID");
            if (generatedOutputId.equals(instanceToken)) {
                throw new IllegalArgumentException(
                        "Generated output ID and runtime instance token must be distinct.");
            }
        }
    }

    /**
     * One ordered input-grid provenance entry. Empty slots have a null source
     * instance token but still require a canonical fingerprint.
     */
    public record SlotFingerprint(
            int slotIndex,
            String sourceStackInstanceToken,
            String fingerprint
    ) {
        public SlotFingerprint {
            if (slotIndex < 0 || slotIndex >= CRAFTING_SLOT_COUNT) {
                throw new IllegalArgumentException("Slot index must be in range 0..8.");
            }
            if (sourceStackInstanceToken != null) {
                sourceStackInstanceToken = requireUuid(
                        sourceStackInstanceToken, "source stack instance token");
            }
            fingerprint = requireSha256(fingerprint, "slot provenance fingerprint");
        }

        public boolean empty() {
            return sourceStackInstanceToken == null;
        }
    }

    /**
     * Independently registered Block/BlockItem relationship for a generated
     * placeable block. Both IDs are AICraft-owned; identical text IDs are valid
     * because BLOCK and ITEM are separate registries.
     */
    public record BlockItemLinkage(
            String blockRegistryId,
            String blockItemRegistryId,
            String linkedGeneratedOutputId,
            String linkedOutputInstanceToken,
            boolean inverseLinkVerified,
            String relationshipFingerprint
    ) {
        public BlockItemLinkage {
            blockRegistryId = requireAICraftId(blockRegistryId, "AICraft block registry ID");
            blockItemRegistryId = requireAICraftId(
                    blockItemRegistryId, "AICraft BlockItem registry ID");
            linkedGeneratedOutputId = requireUuid(
                    linkedGeneratedOutputId, "linked generated output ID");
            linkedOutputInstanceToken = requireUuid(
                    linkedOutputInstanceToken, "linked output instance token");
            if (!inverseLinkVerified) {
                throw new IllegalArgumentException(
                        "The registered BlockItem must map back to the exact AICraft Block.");
            }
            relationshipFingerprint = requireSha256(
                    relationshipFingerprint, "Block/BlockItem relationship fingerprint");
        }
    }

    /** A mechanic inspection result tied to one exact generated output. */
    public record MechanicEvidence(
            MechanicKey mechanic,
            EvidenceStatus status,
            String inspectedGeneratedOutputId,
            String inspectedOutputInstanceToken,
            String evidenceFingerprint
    ) {
        public MechanicEvidence {
            Objects.requireNonNull(mechanic, "mechanic");
            Objects.requireNonNull(status, "status");
            inspectedGeneratedOutputId = requireUuid(
                    inspectedGeneratedOutputId, "inspected generated output ID");
            inspectedOutputInstanceToken = requireUuid(
                    inspectedOutputInstanceToken, "inspected output instance token");
            if (status != EvidenceStatus.UNKNOWN) {
                evidenceFingerprint = requireSha256(
                        evidenceFingerprint, "mechanic evidence fingerprint");
            } else if (evidenceFingerprint != null) {
                evidenceFingerprint = requireSha256(
                        evidenceFingerprint, "optional mechanic evidence fingerprint");
            }
        }
    }

    /** One required transfer, identified by state category and source slot. */
    public record StateTransferRequirement(StateKey state, int sourceSlot) {
        public StateTransferRequirement {
            Objects.requireNonNull(state, "state");
            if (sourceSlot < 0 || sourceSlot >= CRAFTING_SLOT_COUNT) {
                throw new IllegalArgumentException("State-transfer source slot must be in range 0..8.");
            }
        }
    }

    /**
     * Read-back evidence for one input-state contribution. The output identity
     * is mandatory even for UNKNOWN/FAIL so evidence cannot drift to another
     * generated result.
     */
    public record StateTransferEvidence(
            StateKey state,
            int sourceSlot,
            EvidenceStatus status,
            String sourceFingerprint,
            String readBackGeneratedOutputId,
            String readBackOutputInstanceToken,
            String readBackFingerprint
    ) {
        public StateTransferEvidence {
            Objects.requireNonNull(state, "state");
            Objects.requireNonNull(status, "status");
            if (sourceSlot < 0 || sourceSlot >= CRAFTING_SLOT_COUNT) {
                throw new IllegalArgumentException("State-transfer source slot must be in range 0..8.");
            }
            sourceFingerprint = requireSha256(sourceFingerprint, "state-transfer source fingerprint");
            readBackGeneratedOutputId = requireUuid(
                    readBackGeneratedOutputId, "read-back generated output ID");
            readBackOutputInstanceToken = requireUuid(
                    readBackOutputInstanceToken, "read-back output instance token");
            if (status == EvidenceStatus.PASS) {
                readBackFingerprint = requireSha256(
                        readBackFingerprint, "state-transfer read-back fingerprint");
            } else if (readBackFingerprint != null) {
                readBackFingerprint = requireSha256(
                        readBackFingerprint, "optional state-transfer read-back fingerprint");
            }
        }
    }

    private final OutputIdentity outputIdentity;
    private final String sourceRecipeId;
    private final String sourceOracleRegistryId;
    private final String sourceOracleInstanceToken;
    private final String selectedTemplateId;
    private final String selectedTemplateInstanceToken;
    private final String trustedAdapterId;
    private final String trustedAdapterVersion;
    private final OutputKind outputKind;
    private final OutputFamily outputFamily;
    private final BlockItemLinkage blockItemLinkage;
    private final List<SlotFingerprint> slotFingerprints;
    private final List<MechanicKey> requiredMechanics;
    private final List<MechanicEvidence> mechanicEvidence;
    private final List<StateTransferRequirement> requiredStateTransfers;
    private final List<StateTransferEvidence> stateTransferEvidence;
    private final ProofStatus proofStatus;

    /**
     * Creates a validated, immutable proof record. Missing required evidence
     * produces UNKNOWN; contradictory or cross-output evidence is rejected.
     */
    public FreshOutputProof(
            OutputIdentity outputIdentity,
            String sourceRecipeId,
            String sourceOracleRegistryId,
            String sourceOracleInstanceToken,
            String selectedTemplateId,
            String selectedTemplateInstanceToken,
            String trustedAdapterId,
            String trustedAdapterVersion,
            OutputKind outputKind,
            OutputFamily outputFamily,
            BlockItemLinkage blockItemLinkage,
            Collection<SlotFingerprint> slotFingerprints,
            Collection<MechanicKey> requiredMechanics,
            Collection<MechanicEvidence> mechanicEvidence,
            Collection<StateTransferRequirement> requiredStateTransfers,
            Collection<StateTransferEvidence> stateTransferEvidence
    ) {
        this.outputIdentity = Objects.requireNonNull(outputIdentity, "outputIdentity");
        this.sourceRecipeId = requireResourceLocation(sourceRecipeId, "source recipe ID");
        this.sourceOracleRegistryId = requireResourceLocation(
                sourceOracleRegistryId, "source recipe oracle registry ID");
        this.sourceOracleInstanceToken = requireUuid(
                sourceOracleInstanceToken, "source recipe oracle instance token");
        this.selectedTemplateId = requireResourceLocation(
                selectedTemplateId, "selected template ID");
        this.selectedTemplateInstanceToken = requireUuid(
                selectedTemplateInstanceToken, "selected template instance token");
        this.trustedAdapterId = requireAICraftId(trustedAdapterId, "trusted adapter ID");
        this.trustedAdapterVersion = requireVersion(trustedAdapterVersion);
        this.outputKind = Objects.requireNonNull(outputKind, "outputKind");
        this.outputFamily = Objects.requireNonNull(outputFamily, "outputFamily");
        this.blockItemLinkage = blockItemLinkage;

        this.slotFingerprints = immutableSlots(slotFingerprints);
        this.requiredMechanics = immutableEnumList(
                requiredMechanics, MechanicKey.class, MAX_MECHANIC_EVIDENCE, "required mechanics");
        this.mechanicEvidence = immutableMechanicEvidence(mechanicEvidence);
        this.requiredStateTransfers = immutableStateRequirements(requiredStateTransfers);
        this.stateTransferEvidence = immutableStateEvidence(stateTransferEvidence);

        validateFamilyAndKind();
        validateFreshIdentity();
        validateBlockLinkage();
        validateEvidenceBindings();
        this.proofStatus = calculateProofStatus();
    }

    public OutputIdentity outputIdentity() {
        return outputIdentity;
    }

    public String sourceRecipeId() {
        return sourceRecipeId;
    }

    public String sourceOracleRegistryId() {
        return sourceOracleRegistryId;
    }

    public String selectedTemplateId() {
        return selectedTemplateId;
    }

    public String selectedTemplateInstanceToken() {
        return selectedTemplateInstanceToken;
    }

    public String sourceOracleInstanceToken() {
        return sourceOracleInstanceToken;
    }

    public String trustedAdapterId() {
        return trustedAdapterId;
    }

    public String trustedAdapterVersion() {
        return trustedAdapterVersion;
    }

    public OutputKind outputKind() {
        return outputKind;
    }

    public OutputFamily outputFamily() {
        return outputFamily;
    }

    public BlockItemLinkage blockItemLinkage() {
        return blockItemLinkage;
    }

    public List<SlotFingerprint> slotFingerprints() {
        return slotFingerprints;
    }

    public List<MechanicKey> requiredMechanics() {
        return requiredMechanics;
    }

    public List<MechanicEvidence> mechanicEvidence() {
        return mechanicEvidence;
    }

    public List<StateTransferRequirement> requiredStateTransfers() {
        return requiredStateTransfers;
    }

    public List<StateTransferEvidence> stateTransferEvidence() {
        return stateTransferEvidence;
    }

    public ProofStatus status() {
        return proofStatus;
    }

    /** True only when every required fact is complete and PASS for this output. */
    public boolean isVerified() {
        return proofStatus == ProofStatus.PASS;
    }

    private void validateFamilyAndKind() {
        if (outputKind == OutputKind.ITEM && outputFamily == OutputFamily.BUILDING_BLOCK) {
            throw new IllegalArgumentException("A building-block output must have BLOCK kind.");
        }
        if (outputKind == OutputKind.BLOCK && outputFamily != OutputFamily.BUILDING_BLOCK) {
            throw new IllegalArgumentException("A BLOCK output must use the BUILDING_BLOCK family.");
        }
        for (MechanicKey mechanic : requiredMechanics) {
            boolean valid = switch (mechanic) {
                case BLOCK_PLACEMENT, BLOCK_STATE -> outputKind == OutputKind.BLOCK;
                case FOOD_CONSUMPTION -> outputFamily == OutputFamily.FOOD;
                case BRUSH_ACTION -> outputFamily == OutputFamily.BRUSH;
                case UTILITY_TOOL_ACTION -> outputFamily == OutputFamily.NON_COMBAT_TOOL;
                case BASIC_USE, DURABILITY, ENERGY_STORAGE -> true;
            };
            if (!valid) {
                throw new IllegalArgumentException(
                        "Required mechanic " + mechanic + " does not match the output family/kind.");
            }
        }
    }

    private void validateFreshIdentity() {
        Set<String> sourceTokens = new HashSet<>();
        addUniqueSourceToken(sourceTokens, selectedTemplateInstanceToken, "template");
        addUniqueSourceToken(sourceTokens, sourceOracleInstanceToken, "oracle");
        for (SlotFingerprint slot : slotFingerprints) {
            if (!slot.empty()) {
                addUniqueSourceToken(sourceTokens, slot.sourceStackInstanceToken(),
                        "ingredient slot " + slot.slotIndex());
            }
        }

        if (sourceTokens.contains(outputIdentity.generatedOutputId())) {
            throw new IllegalArgumentException("Generated output ID reuses a source/template/oracle identity.");
        }
        if (sourceTokens.contains(outputIdentity.instanceToken())) {
            throw new IllegalArgumentException("Output instance reuses a source/template/oracle identity.");
        }
    }

    private void validateBlockLinkage() {
        if (outputKind == OutputKind.ITEM) {
            if (blockItemLinkage != null) {
                throw new IllegalArgumentException("ITEM output cannot carry BlockItem linkage.");
            }
            return;
        }
        if (blockItemLinkage == null) {
            throw new IllegalArgumentException(
                    "A placeable BLOCK output requires a verified AICraft BlockItem link.");
        }
        if (!outputIdentity.implementationRegistryId().equals(blockItemLinkage.blockRegistryId())) {
            throw new IllegalArgumentException(
                    "BlockItem linkage does not point to this output's registered AICraft Block.");
        }
        if (!outputIdentity.generatedOutputId().equals(
                blockItemLinkage.linkedGeneratedOutputId())
                || !outputIdentity.instanceToken().equals(
                blockItemLinkage.linkedOutputInstanceToken())) {
            throw new IllegalArgumentException(
                    "BlockItem linkage evidence belongs to a different generated output.");
        }
    }

    private void validateEvidenceBindings() {
        for (MechanicEvidence evidence : mechanicEvidence) {
            if (!requiredMechanics.contains(evidence.mechanic())) {
                throw new IllegalArgumentException(
                        "Mechanic evidence was supplied for an unrequested mechanic: " + evidence.mechanic());
            }
            requireSameOutput(
                    evidence.inspectedGeneratedOutputId(),
                    evidence.inspectedOutputInstanceToken(),
                    "mechanic evidence " + evidence.mechanic());
        }

        for (StateTransferEvidence evidence : stateTransferEvidence) {
            StateTransferRequirement requirement = new StateTransferRequirement(
                    evidence.state(), evidence.sourceSlot());
            if (!requiredStateTransfers.contains(requirement)) {
                throw new IllegalArgumentException(
                        "State-transfer evidence was supplied for an unrequested source/state pair.");
            }
            SlotFingerprint source = slotFingerprints.get(evidence.sourceSlot());
            if (source.empty()) {
                throw new IllegalArgumentException("State transfer cannot originate from an empty slot.");
            }
            if (!source.fingerprint().equals(evidence.sourceFingerprint())) {
                throw new IllegalArgumentException(
                        "State-transfer source fingerprint does not match its ordered slot provenance.");
            }
            requireSameOutput(
                    evidence.readBackGeneratedOutputId(),
                    evidence.readBackOutputInstanceToken(),
                    "state-transfer read-back " + evidence.state());
        }
    }

    private void requireSameOutput(String generatedId, String instanceToken, String context) {
        if (!outputIdentity.generatedOutputId().equals(generatedId)
                || !outputIdentity.instanceToken().equals(instanceToken)) {
            throw new IllegalArgumentException(context + " refers to a different generated output identity.");
        }
    }

    private ProofStatus calculateProofStatus() {
        if (outputFamily == OutputFamily.UNSUPPORTED) {
            return ProofStatus.UNKNOWN;
        }
        if (mechanicEvidence.stream().anyMatch(value -> value.status() == EvidenceStatus.FAIL)
                || stateTransferEvidence.stream().anyMatch(value -> value.status() == EvidenceStatus.FAIL)) {
            return ProofStatus.FAIL;
        }

        for (MechanicKey required : requiredMechanics) {
            MechanicEvidence evidence = mechanicEvidence.stream()
                    .filter(value -> value.mechanic() == required)
                    .findFirst().orElse(null);
            if (evidence == null || evidence.status() != EvidenceStatus.PASS) {
                return ProofStatus.UNKNOWN;
            }
        }
        for (StateTransferRequirement required : requiredStateTransfers) {
            StateTransferEvidence evidence = stateTransferEvidence.stream()
                    .filter(value -> value.state() == required.state()
                            && value.sourceSlot() == required.sourceSlot())
                    .findFirst().orElse(null);
            if (evidence == null || evidence.status() != EvidenceStatus.PASS) {
                return ProofStatus.UNKNOWN;
            }
        }
        return ProofStatus.PASS;
    }

    private static List<SlotFingerprint> immutableSlots(Collection<SlotFingerprint> values) {
        Objects.requireNonNull(values, "slot fingerprints");
        if (values.size() != CRAFTING_SLOT_COUNT) {
            throw new IllegalArgumentException("Exactly nine ordered slot provenance fingerprints are required.");
        }
        List<SlotFingerprint> copy = new ArrayList<>(values.size());
        for (SlotFingerprint value : values) {
            copy.add(Objects.requireNonNull(value, "slot fingerprint"));
        }
        for (int i = 0; i < CRAFTING_SLOT_COUNT; i++) {
            if (copy.get(i).slotIndex() != i) {
                throw new IllegalArgumentException(
                        "Slot provenance must be ordered exactly 0..8 with no gaps or duplicates.");
            }
        }
        return List.copyOf(copy);
    }

    private static List<MechanicEvidence> immutableMechanicEvidence(
            Collection<MechanicEvidence> values) {
        Objects.requireNonNull(values, "mechanic evidence");
        if (values.size() > MAX_MECHANIC_EVIDENCE) {
            throw new IllegalArgumentException("Mechanic evidence exceeds the configured bound.");
        }
        List<MechanicEvidence> copy = new ArrayList<>(values.size());
        Set<MechanicKey> seen = new HashSet<>();
        for (MechanicEvidence value : values) {
            MechanicEvidence evidence = Objects.requireNonNull(value, "mechanic evidence entry");
            if (!seen.add(evidence.mechanic())) {
                throw new IllegalArgumentException("Duplicate mechanic evidence: " + evidence.mechanic());
            }
            copy.add(evidence);
        }
        copy.sort(Comparator.comparing(value -> value.mechanic().name()));
        return List.copyOf(copy);
    }

    private static List<StateTransferRequirement> immutableStateRequirements(
            Collection<StateTransferRequirement> values) {
        Objects.requireNonNull(values, "required state transfers");
        if (values.size() > MAX_STATE_TRANSFER_EVIDENCE) {
            throw new IllegalArgumentException("Required state transfers exceed the configured bound.");
        }
        List<StateTransferRequirement> copy = new ArrayList<>(values.size());
        Set<StateTransferRequirement> seen = new HashSet<>();
        for (StateTransferRequirement value : values) {
            StateTransferRequirement requirement =
                    Objects.requireNonNull(value, "state-transfer requirement");
            if (!seen.add(requirement)) {
                throw new IllegalArgumentException("Duplicate state-transfer requirement.");
            }
            copy.add(requirement);
        }
        copy.sort(Comparator.comparing((StateTransferRequirement value) -> value.state().name())
                .thenComparingInt(StateTransferRequirement::sourceSlot));
        return List.copyOf(copy);
    }

    private static List<StateTransferEvidence> immutableStateEvidence(
            Collection<StateTransferEvidence> values) {
        Objects.requireNonNull(values, "state-transfer evidence");
        if (values.size() > MAX_STATE_TRANSFER_EVIDENCE) {
            throw new IllegalArgumentException("State-transfer evidence exceeds the configured bound.");
        }
        List<StateTransferEvidence> copy = new ArrayList<>(values.size());
        Set<StateTransferRequirement> seen = new HashSet<>();
        for (StateTransferEvidence value : values) {
            StateTransferEvidence evidence = Objects.requireNonNull(value, "state-transfer evidence entry");
            StateTransferRequirement key =
                    new StateTransferRequirement(evidence.state(), evidence.sourceSlot());
            if (!seen.add(key)) {
                throw new IllegalArgumentException("Duplicate state-transfer evidence for one source/state pair.");
            }
            copy.add(evidence);
        }
        copy.sort(Comparator.comparing((StateTransferEvidence value) -> value.state().name())
                .thenComparingInt(StateTransferEvidence::sourceSlot));
        return List.copyOf(copy);
    }

    private static <E extends Enum<E>> List<E> immutableEnumList(
            Collection<E> values, Class<E> enumType, int maximum, String name) {
        Objects.requireNonNull(values, name);
        if (values.size() > maximum) {
            throw new IllegalArgumentException(name + " exceed the configured bound.");
        }
        List<E> copy = new ArrayList<>(values.size());
        Set<E> seen = new HashSet<>();
        for (E value : values) {
            E entry = Objects.requireNonNull(value, name + " entry");
            if (!enumType.isInstance(entry)) {
                throw new IllegalArgumentException("Invalid enum value in " + name + ".");
            }
            if (!seen.add(entry)) {
                throw new IllegalArgumentException("Duplicate value in " + name + ": " + entry);
            }
            copy.add(entry);
        }
        copy.sort(Comparator.comparing(value -> value.name()));
        return List.copyOf(copy);
    }

    private static void addUniqueSourceToken(Set<String> seen, String token, String sourceName) {
        if (!seen.add(token)) {
            throw new IllegalArgumentException(
                    "Duplicate source instance identity while recording " + sourceName + ".");
        }
    }

    private static String requireResourceLocation(String value, String field) {
        if (value == null || value.length() > MAX_ID_LENGTH
                || !RESOURCE_LOCATION.matcher(value).matches()) {
            throw new IllegalArgumentException(
                    field + " must be a canonical lowercase namespaced ID.");
        }
        return value;
    }

    private static String requireAICraftId(String value, String field) {
        String id = requireResourceLocation(value, field);
        if (!id.startsWith("aicraft:")) {
            throw new IllegalArgumentException(field + " must be owned by the aicraft namespace.");
        }
        return id;
    }

    private static String requireUuid(String value, String field) {
        if (value == null || !CANONICAL_UUID.matcher(value).matches()) {
            throw new IllegalArgumentException(field + " must be a canonical lowercase UUID.");
        }
        try {
            if (!UUID.fromString(value).toString().equals(value)) {
                throw new IllegalArgumentException(field + " is not a canonical UUID.");
            }
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(field + " is not a valid canonical UUID.", exception);
        }
        return value;
    }

    private static String requireSha256(String value, String field) {
        if (value == null || !SHA_256.matcher(value).matches()) {
            throw new IllegalArgumentException(field + " must be a lowercase SHA-256 fingerprint.");
        }
        return value;
    }

    private static String requireVersion(String value) {
        if (value == null || value.length() > 48 || !SEMANTIC_VERSION.matcher(value).matches()) {
            throw new IllegalArgumentException("Trusted adapter version must be canonical numeric semantic version.");
        }
        return value;
    }

    private static String uuid(int value) {
        return String.format("%08x-0000-4000-8000-%012x", value, value);
    }

    private static String fingerprint(int value) {
        return String.format("%064x", value + 1L);
    }

    private static List<SlotFingerprint> sampleSlots() {
        List<SlotFingerprint> slots = new ArrayList<>(CRAFTING_SLOT_COUNT);
        for (int i = 0; i < CRAFTING_SLOT_COUNT; i++) {
            slots.add(new SlotFingerprint(i, i == 0 ? uuid(5) : null, fingerprint(i)));
        }
        return List.copyOf(slots);
    }

    private static OutputIdentity sampleItemIdentity() {
        return new OutputIdentity(uuid(1), uuid(2), "aicraft:generated_item");
    }

    private static MechanicEvidence mechanicEvidence(
            OutputIdentity identity, MechanicKey mechanic, EvidenceStatus status, String hash) {
        return new MechanicEvidence(mechanic, status, identity.generatedOutputId(),
                identity.instanceToken(), hash);
    }

    private static StateTransferEvidence transferEvidence(
            OutputIdentity identity, StateKey key, int slot,
            String sourceFingerprint, EvidenceStatus status, String readBackFingerprint) {
        return new StateTransferEvidence(key, slot, status, sourceFingerprint,
                identity.generatedOutputId(), identity.instanceToken(), readBackFingerprint);
    }

    private static BlockItemLinkage blockLinkage(OutputIdentity identity) {
        return new BlockItemLinkage("aicraft:generated_block", "aicraft:generated_block",
                identity.generatedOutputId(), identity.instanceToken(), true, fingerprint(70));
    }

    private static FreshOutputProof sampleItemProof(
            OutputIdentity identity,
            String templateToken,
            String oracleToken,
            List<SlotFingerprint> slots,
            OutputFamily family,
            OutputKind kind,
            BlockItemLinkage linkage,
            List<MechanicEvidence> mechanics,
            List<StateTransferRequirement> requiredTransfers,
            List<StateTransferEvidence> transfers
    ) {
        return new FreshOutputProof(
                identity,
                "minecraft:crafting_table",
                "minecraft:paper",
                oracleToken,
                "minecraft:stick",
                templateToken,
                "aicraft:adapter/basic_item",
                "1.0.0",
                kind,
                family,
                linkage,
                slots,
                List.of(MechanicKey.BASIC_USE),
                mechanics,
                requiredTransfers,
                transfers);
    }

    private static boolean rejects(Runnable action) {
        try {
            action.run();
            return false;
        } catch (IllegalArgumentException expected) {
            return true;
        }
    }

    /**
     * Deterministic, dependency-free regression checks for the proof contract.
     * This method intentionally creates only domain records, not Minecraft objects.
     */
    public static boolean selfTest() {
        OutputIdentity item = sampleItemIdentity();
        List<SlotFingerprint> slots = sampleSlots();
        String templateToken = uuid(3);
        String oracleToken = uuid(4);

        FreshOutputProof validItem = sampleItemProof(
                item, templateToken, oracleToken, slots,
                OutputFamily.ORDINARY_ITEM, OutputKind.ITEM, null,
                List.of(mechanicEvidence(item, MechanicKey.BASIC_USE,
                        EvidenceStatus.PASS, fingerprint(80))),
                List.of(), List.of());
        if (validItem.status() != ProofStatus.PASS || !validItem.isVerified()) return false;
        if (validItem.slotFingerprints().size() != CRAFTING_SLOT_COUNT) return false;
        if (!validItem.slotFingerprints().get(0).sourceStackInstanceToken().equals(uuid(5))) return false;

        // Required state transfer is PASS only after read-back on the same output
        // and only when its source fingerprint matches the exact source slot.
        StateTransferRequirement energy = new StateTransferRequirement(StateKey.ENERGY_CHARGE, 0);
        FreshOutputProof statePassed = sampleItemProof(
                item, templateToken, oracleToken, slots,
                OutputFamily.ORDINARY_ITEM, OutputKind.ITEM, null,
                List.of(mechanicEvidence(item, MechanicKey.BASIC_USE,
                        EvidenceStatus.PASS, fingerprint(81))),
                List.of(energy),
                List.of(transferEvidence(item, StateKey.ENERGY_CHARGE, 0,
                        slots.get(0).fingerprint(), EvidenceStatus.PASS, fingerprint(82))));
        if (statePassed.status() != ProofStatus.PASS) return false;

        // A safe placeable block requires its own AICraft Block and BlockItem link.
        OutputIdentity block = new OutputIdentity(uuid(11), uuid(12), "aicraft:generated_block");
        BlockItemLinkage link = blockLinkage(block);
        FreshOutputProof validBlock = new FreshOutputProof(
                block, "minecraft:crafting_table", "minecraft:stone", uuid(14),
                "minecraft:stone", uuid(13), "aicraft:adapter/building_block", "1.0.0",
                OutputKind.BLOCK, OutputFamily.BUILDING_BLOCK, link,
                slots, List.of(MechanicKey.BLOCK_PLACEMENT),
                List.of(mechanicEvidence(block, MechanicKey.BLOCK_PLACEMENT,
                        EvidenceStatus.PASS, fingerprint(83))),
                List.of(), List.of());
        if (validBlock.status() != ProofStatus.PASS || !validBlock.isVerified()) return false;

        // Incomplete, duplicated, misordered and non-empty-less provenance fail closed.
        if (!rejects(() -> sampleItemProof(item, templateToken, oracleToken,
                slots.subList(0, 8), OutputFamily.ORDINARY_ITEM, OutputKind.ITEM,
                null, List.of(mechanicEvidence(item, MechanicKey.BASIC_USE,
                        EvidenceStatus.PASS, fingerprint(84))), List.of(), List.of()))) return false;
        List<SlotFingerprint> duplicateSlots = new ArrayList<>(slots);
        duplicateSlots.set(8, new SlotFingerprint(7, null, fingerprint(8)));
        if (!rejects(() -> sampleItemProof(item, templateToken, oracleToken,
                duplicateSlots, OutputFamily.ORDINARY_ITEM, OutputKind.ITEM,
                null, List.of(mechanicEvidence(item, MechanicKey.BASIC_USE,
                        EvidenceStatus.PASS, fingerprint(85))), List.of(), List.of()))) return false;

        // A generated output cannot reuse an ingredient, template or oracle instance.
        if (!rejects(() -> sampleItemProof(
                new OutputIdentity(uuid(1), uuid(5), "aicraft:generated_item"),
                templateToken, oracleToken, slots, OutputFamily.ORDINARY_ITEM, OutputKind.ITEM,
                null, List.of(mechanicEvidence(item, MechanicKey.BASIC_USE,
                        EvidenceStatus.PASS, fingerprint(86))), List.of(), List.of()))) return false;
        if (!rejects(() -> sampleItemProof(
                new OutputIdentity(uuid(1), templateToken, "aicraft:generated_item"),
                templateToken, oracleToken, slots, OutputFamily.ORDINARY_ITEM, OutputKind.ITEM,
                null, List.of(), List.of(), List.of()))) return false;
        if (!rejects(() -> sampleItemProof(
                new OutputIdentity(uuid(1), oracleToken, "aicraft:generated_item"),
                templateToken, oracleToken, slots, OutputFamily.ORDINARY_ITEM, OutputKind.ITEM,
                null, List.of(), List.of(), List.of()))) return false;
        if (!rejects(() -> sampleItemProof(
                new OutputIdentity(uuid(5), uuid(2), "aicraft:generated_item"),
                templateToken, oracleToken, slots, OutputFamily.ORDINARY_ITEM, OutputKind.ITEM,
                null, List.of(), List.of(), List.of()))) return false;

        // IDs, families, implementation namespaces and fingerprints are canonical.
        if (!rejects(() -> new OutputIdentity("not-a-uuid", uuid(2), "aicraft:generated_item"))) return false;
        if (!rejects(() -> new OutputIdentity(uuid(1), uuid(2), "minecraft:paper"))) return false;
        if (!rejects(() -> new FreshOutputProof(
                item, "Minecraft:Crafting_Table", "minecraft:paper", oracleToken,
                "minecraft:stick", templateToken, "aicraft:adapter/basic_item", "1.0.0",
                OutputKind.ITEM, OutputFamily.ORDINARY_ITEM, null, slots,
                List.of(MechanicKey.BASIC_USE),
                List.of(mechanicEvidence(item, MechanicKey.BASIC_USE,
                        EvidenceStatus.PASS, fingerprint(102))),
                List.of(), List.of()))) return false;
        if (!rejects(() -> new FreshOutputProof(
                item, "minecraft:crafting_table", "minecraft:paper", oracleToken,
                "minecraft:stick", templateToken, "minecraft:adapter/basic_item", "1.0.0",
                OutputKind.ITEM, OutputFamily.ORDINARY_ITEM, null, slots,
                List.of(), List.of(), List.of(), List.of()))) return false;
        if (!rejects(() -> sampleItemProof(item, templateToken, oracleToken, slots,
                OutputFamily.BUILDING_BLOCK, OutputKind.ITEM, null,
                List.of(mechanicEvidence(item, MechanicKey.BASIC_USE,
                        EvidenceStatus.PASS, fingerprint(87))), List.of(), List.of()))) return false;
        if (!rejects(() -> new SlotFingerprint(0, null, "not-a-fingerprint"))) return false;

        // A placeable block cannot omit or misbind its AICraft BlockItem relation.
        if (!rejects(() -> new FreshOutputProof(
                block, "minecraft:crafting_table", "minecraft:stone", uuid(14),
                "minecraft:stone", uuid(13), "aicraft:adapter/building_block", "1.0.0",
                OutputKind.BLOCK, OutputFamily.BUILDING_BLOCK, null,
                slots, List.of(), List.of(), List.of(), List.of()))) return false;
        if (!rejects(() -> new BlockItemLinkage(
                "aicraft:generated_block", "aicraft:generated_block",
                block.generatedOutputId(), block.instanceToken(), false, fingerprint(88)))) return false;
        BlockItemLinkage wrongBlockLink = new BlockItemLinkage(
                "aicraft:other_block", "aicraft:generated_block",
                block.generatedOutputId(), block.instanceToken(), true, fingerprint(89));
        if (!rejects(() -> new FreshOutputProof(
                block, "minecraft:crafting_table", "minecraft:stone", uuid(14),
                "minecraft:stone", uuid(13), "aicraft:adapter/building_block", "1.0.0",
                OutputKind.BLOCK, OutputFamily.BUILDING_BLOCK, wrongBlockLink,
                slots, List.of(), List.of(), List.of(), List.of()))) return false;

        // Evidence tied to another output is rejected; UNKNOWN or missing
        // required evidence remains UNKNOWN and is never represented as verified.
        OutputIdentity otherOutput = new OutputIdentity(uuid(21), uuid(22), "aicraft:generated_item");
        MechanicEvidence mixedEvidence = mechanicEvidence(otherOutput, MechanicKey.BASIC_USE,
                EvidenceStatus.PASS, fingerprint(89));
        if (!rejects(() -> sampleItemProof(item, templateToken, oracleToken, slots,
                OutputFamily.ORDINARY_ITEM, OutputKind.ITEM, null,
                List.of(mixedEvidence), List.of(), List.of()))) return false;
        FreshOutputProof unknownMechanic = sampleItemProof(item, templateToken, oracleToken, slots,
                OutputFamily.ORDINARY_ITEM, OutputKind.ITEM, null,
                List.of(mechanicEvidence(item, MechanicKey.BASIC_USE,
                        EvidenceStatus.UNKNOWN, null)), List.of(), List.of());
        if (unknownMechanic.status() != ProofStatus.UNKNOWN || unknownMechanic.isVerified()) return false;
        FreshOutputProof missingMechanic = sampleItemProof(item, templateToken, oracleToken, slots,
                OutputFamily.ORDINARY_ITEM, OutputKind.ITEM, null,
                List.of(), List.of(), List.of());
        if (missingMechanic.status() != ProofStatus.UNKNOWN || missingMechanic.isVerified()) return false;

        FreshOutputProof unsupportedFamily = sampleItemProof(item, templateToken, oracleToken, slots,
                OutputFamily.UNSUPPORTED, OutputKind.ITEM, null,
                List.of(mechanicEvidence(item, MechanicKey.BASIC_USE,
                        EvidenceStatus.PASS, fingerprint(97))), List.of(), List.of());
        if (unsupportedFamily.status() != ProofStatus.UNKNOWN || unsupportedFamily.isVerified()) return false;

        FreshOutputProof missingTransfer = sampleItemProof(item, templateToken, oracleToken, slots,
                OutputFamily.ORDINARY_ITEM, OutputKind.ITEM, null,
                List.of(mechanicEvidence(item, MechanicKey.BASIC_USE,
                        EvidenceStatus.PASS, fingerprint(98))), List.of(energy), List.of());
        if (missingTransfer.status() != ProofStatus.UNKNOWN || missingTransfer.isVerified()) return false;

        FreshOutputProof unknownTransfer = sampleItemProof(item, templateToken, oracleToken, slots,
                OutputFamily.ORDINARY_ITEM, OutputKind.ITEM, null,
                List.of(mechanicEvidence(item, MechanicKey.BASIC_USE,
                        EvidenceStatus.PASS, fingerprint(99))),
                List.of(energy),
                List.of(transferEvidence(item, StateKey.ENERGY_CHARGE, 0,
                        slots.get(0).fingerprint(), EvidenceStatus.UNKNOWN, null)));
        if (unknownTransfer.status() != ProofStatus.UNKNOWN || unknownTransfer.isVerified()) return false;

        if (!rejects(() -> sampleItemProof(item, templateToken, oracleToken, slots,
                OutputFamily.ORDINARY_ITEM, OutputKind.ITEM, null,
                List.of(mechanicEvidence(item, MechanicKey.BASIC_USE,
                        EvidenceStatus.PASS, fingerprint(100))),
                List.of(energy, energy), List.of()))) return false;

        StateTransferEvidence failedTransfer = transferEvidence(item, StateKey.ENERGY_CHARGE, 0,
                slots.get(0).fingerprint(), EvidenceStatus.FAIL, null);
        FreshOutputProof failedState = sampleItemProof(item, templateToken, oracleToken, slots,
                OutputFamily.ORDINARY_ITEM, OutputKind.ITEM, null,
                List.of(mechanicEvidence(item, MechanicKey.BASIC_USE,
                        EvidenceStatus.PASS, fingerprint(101))),
                List.of(energy), List.of(failedTransfer));
        if (failedState.status() != ProofStatus.FAIL || failedState.isVerified()) return false;

        StateTransferEvidence wrongReadBack = new StateTransferEvidence(
                StateKey.ENERGY_CHARGE, 0, EvidenceStatus.PASS, slots.get(0).fingerprint(),
                otherOutput.generatedOutputId(), otherOutput.instanceToken(), fingerprint(90));
        if (!rejects(() -> sampleItemProof(item, templateToken, oracleToken, slots,
                OutputFamily.ORDINARY_ITEM, OutputKind.ITEM, null,
                List.of(mechanicEvidence(item, MechanicKey.BASIC_USE,
                        EvidenceStatus.PASS, fingerprint(91))),
                List.of(energy), List.of(wrongReadBack)))) return false;
        StateTransferEvidence wrongSource = transferEvidence(item, StateKey.ENERGY_CHARGE, 0,
                fingerprint(92), EvidenceStatus.PASS, fingerprint(93));
        if (!rejects(() -> sampleItemProof(item, templateToken, oracleToken, slots,
                OutputFamily.ORDINARY_ITEM, OutputKind.ITEM, null,
                List.of(mechanicEvidence(item, MechanicKey.BASIC_USE,
                        EvidenceStatus.PASS, fingerprint(94))),
                List.of(energy), List.of(wrongSource)))) return false;

        FreshOutputProof failedMechanic = sampleItemProof(item, templateToken, oracleToken, slots,
                OutputFamily.ORDINARY_ITEM, OutputKind.ITEM, null,
                List.of(mechanicEvidence(item, MechanicKey.BASIC_USE,
                        EvidenceStatus.FAIL, fingerprint(95))), List.of(), List.of());
        if (failedMechanic.status() != ProofStatus.FAIL || failedMechanic.isVerified()) return false;

        // Collection views are immutable and constructor inputs are detached.
        List<SlotFingerprint> mutableInput = new ArrayList<>(slots);
        FreshOutputProof detached = sampleItemProof(item, templateToken, oracleToken, mutableInput,
                OutputFamily.ORDINARY_ITEM, OutputKind.ITEM, null,
                List.of(mechanicEvidence(item, MechanicKey.BASIC_USE,
                        EvidenceStatus.PASS, fingerprint(96))), List.of(), List.of());
        mutableInput.clear();
        if (detached.slotFingerprints().size() != CRAFTING_SLOT_COUNT) return false;
        try {
            detached.slotFingerprints().clear();
            return false;
        } catch (UnsupportedOperationException expected) {
            // Expected: proof collections cannot be mutated by callers.
        }

        return true;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof FreshOutputProof that)) return false;
        return outputIdentity.equals(that.outputIdentity)
                && sourceRecipeId.equals(that.sourceRecipeId)
                && sourceOracleRegistryId.equals(that.sourceOracleRegistryId)
                && sourceOracleInstanceToken.equals(that.sourceOracleInstanceToken)
                && selectedTemplateId.equals(that.selectedTemplateId)
                && selectedTemplateInstanceToken.equals(that.selectedTemplateInstanceToken)
                && trustedAdapterId.equals(that.trustedAdapterId)
                && trustedAdapterVersion.equals(that.trustedAdapterVersion)
                && outputKind == that.outputKind
                && outputFamily == that.outputFamily
                && Objects.equals(blockItemLinkage, that.blockItemLinkage)
                && slotFingerprints.equals(that.slotFingerprints)
                && requiredMechanics.equals(that.requiredMechanics)
                && mechanicEvidence.equals(that.mechanicEvidence)
                && requiredStateTransfers.equals(that.requiredStateTransfers)
                && stateTransferEvidence.equals(that.stateTransferEvidence);
    }

    @Override
    public int hashCode() {
        return Objects.hash(outputIdentity, sourceRecipeId, sourceOracleRegistryId,
                sourceOracleInstanceToken, selectedTemplateId, selectedTemplateInstanceToken,
                trustedAdapterId, trustedAdapterVersion, outputKind, outputFamily,
                blockItemLinkage, slotFingerprints, requiredMechanics, mechanicEvidence,
                requiredStateTransfers, stateTransferEvidence);
    }

    @Override
    public String toString() {
        return "FreshOutputProof{"
                + "generatedOutputId='" + outputIdentity.generatedOutputId() + '\''
                + ", outputKind=" + outputKind
                + ", outputFamily=" + outputFamily
                + ", mechanicEvidence=" + mechanicEvidence.size()
                + ", stateTransferEvidence=" + stateTransferEvidence.size()
                + ", status=" + proofStatus
                + '}';
    }
}
