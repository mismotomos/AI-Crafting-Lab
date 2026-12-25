# Runtime Mechanic Descriptor API — CORE-02

Target: Minecraft 1.21.1 / NeoForge >= 21.1.244 / Java 21.

This document describes the current implementation on the integration branch.
It is an API handoff, not a claim that every possible mod mechanic has an adapter.

## Immutable registry index

After mod registration, the server startup lifecycle calls:

```java
RuntimeImplementationCatalog.refresh();
```

This builds and atomically publishes an immutable snapshot. Normal reads reuse the same snapshot; they do not scan registries per render or tooltip. Explicit rebuilds increment the snapshot generation:

```java
long generation = RuntimeImplementationCatalog.generation();
List<ImplementationDescriptor> all = RuntimeImplementationCatalog.descriptors();
List<ImplementationDescriptor> items = RuntimeImplementationCatalog.itemDescriptors();
List<ImplementationDescriptor> blocks = RuntimeImplementationCatalog.blockDescriptors();
```

The current snapshot records every registered ITEM and BLOCK and indexes them by complete namespaced registry ID, not path-only IDs.

```java
Optional<ImplementationDescriptor> item =
    RuntimeImplementationCatalog.findItemDescriptor("moda:copper_ingot");
Optional<ImplementationDescriptor> block =
    RuntimeImplementationCatalog.findBlockDescriptor("modb:machine_block");
```

A descriptor includes:
- `registryId`: exact namespace + path;
- `modId`: the registry namespace/mod owner;
- `kind`: ITEM or BLOCK;
- Java class and class/interface hierarchy;
- description key and immutable static properties;
- mechanic evidence with status, scope, source/provenance and observed value;
- generationAllowed policy bit.

Two IDs with the same path but different namespaces remain distinct.

## Evidence model

Each evidence record is:

```java
MechanicEvidenceDescriptor(
    String candidateRegistryId,
    String mechanic,
    ItemMechanicValidator.EvidenceState state,
    Scope scope,
    String source,
    String value
)
```

States:
- `VERIFIED`: the named fact has positive runtime evidence from the stated source.
- `MISSING`: the required implementation/registration/capability is affirmatively absent in the inspected context.
- `UNKNOWN`: the context could not establish presence or absence, or there is no trusted adapter for that fact.

Scopes:
- `IMPLEMENTATION`
- `DEFAULT_ITEM_STACK_PROBE`
- `ACTUAL_ITEM_STACK`
- `BLOCK_DEFAULT_STATE`

A generic use/tick hook is not proof of teleportation, healing, invisibility or any other named ability. Such unclassified hooks remain UNKNOWN. Names, textures and registry IDs are hints, not mechanic evidence.

Static item evidence currently derives from real default ItemStack probes, implementation inspection, components, attributes, and supported action/capability hooks. It must not be interpreted as the dynamic state of the player's current ingredient.

## Stack-bound evidence: charge and state

For mechanics that depend on the exact ingredient (charged/fully charged, battery state, etc.), callers must pass the actual stack from the current recipe:

```java
ItemStack actualRecipeStack = recipe.getItem(slot);
RuntimeImplementationCatalog.CandidateAssessment result =
    RuntimeImplementationCatalog.assessItem(
        "moda:powered_tool",
        "fully charged powered tool",
        actualRecipeStack
    );
```

The method rejects an empty or wrong-implementation stack. It never silently creates a default stack and pretends that its energy is the recipe stack's energy. A missing/unreadable energy capability must remain UNKNOWN; stored=0 may be treated as known empty only when the capability itself was successfully read.

The index deliberately does not return statically verified candidates for `energy_charged`:

```java
RuntimeImplementationCatalog.candidatesWithStaticMechanic(
    ImplementationDescriptor.Kind.ITEM, "energy_charged", 50
); // empty by design; this is stack-bound
```

## Same-candidate AND

All evidence in a candidate assessment is bound to the exact full registry ID. The aggregator refuses a list with blank or mixed candidate IDs and requires every requested mechanic to be VERIFIED:

```java
boolean allowed =
    RuntimeImplementationCatalog.allVerifiedOnOneCandidate(assessment.evidence());
```

This rejects the false positive “flight from wings + energy from a separate battery”. A candidate is one implementation, not a bag of capabilities harvested across unrelated items.

## Trusted mod adapters

Mods may register compiled integrations using `registerItemAdapter(...)` and
`registerBlockAdapter(...)`. Adapter IDs must be namespaced resource IDs and
must be unique. Registration is code-only; the model cannot create, load or
execute adapters. After registration, call `RuntimeImplementationCatalog.refresh()`
so the immutable snapshot includes them.

`TrustedItemMechanicAdapter` receives the exact supplied ItemStack plus the
requested mechanic labels (the same labels used by `ItemMechanicValidator`).
During index construction the requested set is empty and the adapter may
describe static capabilities on the default probe. During a crafting check the
adapter receives the real recipe ingredient; it must not substitute a new stack.

`TrustedBlockMechanicAdapter` receives the exact BlockState being inspected
and the requested block facts. Both return typed `MechanicAdapterEvidence`
with VERIFIED / MISSING / UNKNOWN, a source and an observed value. Exceptions,
null evidence and unreadable values become UNKNOWN. Results are bounded and
attached to the exact candidate registry ID. A default-probe adapter result
about stored/fully charged energy is forced to UNKNOWN; charge can only be
proved from the actual stack.

Example registration:

```java
RuntimeImplementationCatalog.registerItemAdapter(new TrustedItemMechanicAdapter() {
    @Override public String id() { return "examplemod:powered_tool"; }
    @Override public boolean supports(Item item) { return item instanceof ExamplePoweredTool; }
    @Override public List<MechanicAdapterEvidence> inspect(
            ItemStack stack, Set<String> requestedMechanics) {
        // Read this exact stack's capability here; return only facts you prove.
        return List.of(new MechanicAdapterEvidence(
            "Energy storage", readSuccessfully
                ? (capacity > 0 ? VERIFIED : MISSING) : UNKNOWN,
            "examplemod:EnergyStorage capability", "stored=" + stored + "/capacity=" + capacity
        ));
    }
});
RuntimeImplementationCatalog.refresh();
```

The example is illustrative: `ExamplePoweredTool`, `readSuccessfully`, `capacity`
and `stored` must come from the integrating mod's own compiled API, not an LLM.

## Block evidence

```java
RuntimeImplementationCatalog.CandidateAssessment block =
    RuntimeImplementationCatalog.assessBlock(
        "moda:machine_block",
        List.of("placeable", "block_entity", "mineable_pickaxe", "light")
    );
```

Current block facts include placeability, block entity presence, mining tags, fluid, sound, light, destroy speed, render shape and occlusion. Absence of a mining tag is UNKNOWN, not definitive proof that a mod's custom mining logic is absent. Unsupported facts stay UNKNOWN until a trusted adapter can prove them.

## Debug commands

- `/aicraft debug descriptors`: index generation and a bounded descriptor summary.
- `/aicraft debug catalogrefresh`: rebuild the registry snapshot explicitly.
- `/aicraft debug implementation <namespace:id>`: implementation, class hierarchy and evidence.
- `/aicraft debug stackmechanic <concept>`: check the held real ItemStack and print evidence scope/provenance.
- `/aicraft debug selftest`: descriptor coverage, cache reuse, namespace collision, charge boundary and same-candidate AND fixtures.

## Current limitations / evidence status

- Static registry snapshot and API compile status are checked by GitHub Actions only after the current exact SHA finishes its workflow.
- Full coverage of arbitrary mod-specific mechanics requires actual mod authors/integrations to register trusted adapters. The extension API is present, but no real third-party mod adapter has been supplied or runtime-tested in this repository yet. Generic class names and arbitrary hooks are not enough.
- Fake in-game mod fixtures, large-modpack performance measurements, client/dedicated-server GameTests, reconnect/save-reload and real third-party EnergyStorage capability tests remain NOT TESTED until reproducible evidence is attached.
- No arbitrary GPT-generated Java classes, reflection class loading or unsafe combat/explosive implementations are supported.
