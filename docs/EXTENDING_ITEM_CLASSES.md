# Extending AICraft templates and output adapters

**Read first:** [Phase 1 Owner Specification](PHASE1_OWNER_SPEC.md) and [Runtime Mechanic Descriptor API](MECHANIC_DESCRIPTOR_API.md).

Automatic discovery indexes all registered item and block implementations from vanilla and every loaded mod. Ordinary template discovery must not require manual registration or a curated mod-ID list.

## Do not register an external item as a generated output

A registry item is a template, never the ordinary crafting result. This old example pattern is no longer an acceptable generated-item adapter:

```java
// FORBIDDEN for ordinary generated crafts:
result -> new ItemStack(ExampleItems.WINGED_ITEM.get())
```

It returns the external item's identity. Renaming/tagging that stack does not create a new AICraft item and violates the core design.

## Correct extension model

A mod integration may register a **trusted mechanic adapter** for an automatically discovered class. The adapter must configure and verify a NEW AICraft output, not return the source item.

Conceptual contract:

```java
RuntimeImplementationCatalog.registerItemAdapter(new TrustedItemMechanicAdapter() {
    @Override
    public String id() {
        return "examplemod:winged_item_adapter";
    }

    @Override
    public boolean supports(Item item) {
        return item instanceof ExampleWingedItem;
    }

    @Override
    public List<MechanicAdapterEvidence> inspect(
            ItemStack actualSourceStack,
            Set<String> requestedMechanics) {
        // Read only documented properties/capabilities from this exact source stack.
        // Return VERIFIED/MISSING/UNKNOWN with the exact source and observed value.
        // Do not infer flight merely because the class is called WingedItem.
    }
});
```

This example shows inspection only. The complete AICraft output adapter must additionally create/configure the new registered AICraft output, apply supported state, verify behavior on that output, and persist its data. It must not return `new ItemStack(ExampleWingedItem)`.

## Rules

- Normal vanilla/mod registry discovery is automatic. Do not manually enumerate ordinary items or mod IDs.
- Register compiled trusted adapters during mod startup.
- Adapter IDs must be unique namespaced resource IDs.
- Adapter code may inspect only known, safe APIs/components/capabilities.
- The model may select only a candidate ID found in the complete live index and may only request existing trusted adapter IDs.
- A template can be found but remain unsupported/UNKNOWN until an output adapter exists.
- A requested mechanic is GREEN only after the new AICraft output itself passes server-side validation.
- Never load or execute Java source, class names, or bytecode supplied by the AI.
- Preserve the original dynamic AICraft output factories and add focused adapters around them instead of replacing the original item system.

The catalog and adapter registry have different roles: catalog = what exists in the modpack; adapter = which behavior can actually be reproduced on a new AICraft result.
