# Trusted template and mechanic adapters

This API extends Stage 1 without generating Java code or loading arbitrary class names from AI output.

## Two separate contracts

1. `TrustedItemTemplateOutputAdapter` maps a real registered vanilla/mod `Item` template to a **new** ItemStack whose Item implements `AICraftGeneratedOutput`. The AI can select only the exact namespaced adapter ID listed for that template.
2. `TrustedItemMechanicAdapter` inspects the exact generated output stack and returns evidence for requested mechanics. A template class, a tooltip, a display name, a texture or an output adapter description is not proof that a mechanic works.

The separation matters. A staff template can use a mod's staff class as evidence, but the final generated staff is a different AICraft output. A mechanic such as teleportation is green only when a trusted inspector actually proves teleportation on that exact output. Otherwise it remains UNKNOWN/MISSING and the name is red.

## Registration

Register compiled adapters from the integrating mod's common-setup work, after item registries have been populated. For example:

```java
private static void onCommonSetup(FMLCommonSetupEvent event) {
    event.enqueueWork(() -> {
        RuntimeImplementationCatalog.registerItemAdapter(new MyGeneratedStaffMechanicInspector());
        GeneratedItemClassRegistry.registerTemplateOutputAdapter(new MyStaffOutputAdapter());
    });
}
```

The integration mod must add its common-setup listener on its own mod event bus. `registerItemAdapter` and `registerBlockAdapter` refresh the mechanic catalogue automatically when a previously built snapshot exists. Template-output adapters are listed directly in each matching item's prompt catalogue.

## Output adapter contract

`supports(Item)` must match only the template classes understood by the integration. `createOutput(template, design)` must be deterministic, side-effect-free, and return a fresh output ItemStack; it must not consume recipe inputs. The returned Item must implement `AICraftGeneratedOutput`.

`AICraftGeneratedOutput.initializeAICraftOutput(stack, generatedId, displayName, design)` is called after common recipe, transfer and provenance data are written. Implementations may set output-specific components, but must preserve the nested `aicraft` CustomData (generated ID/name, template identity, recipe snapshot, transfer outcomes). The call must be idempotent.

The example can be represented by this minimal shape:

```java
final class MyStaffOutputAdapter implements TrustedItemTemplateOutputAdapter {
    public String id() { return "mymod:aicraft_staff"; }

    public boolean supports(Item template) {
        return template instanceof MyModStaffItem;
    }

    public ItemStack createOutput(Item template, ItemResult design) {
        return new ItemStack(MyAICraftStaffItem.REGISTERED.get());
    }

    public String description() {
        return "Fresh AICraft staff output retaining the mod's registered staff base behavior";
    }
}
```

`MyAICraftStaffItem` must be a separately registered output Item implementing `AICraftGeneratedOutput`; it is not the source staff Item. It must implement its own real gameplay behavior and its own generated display-name/render path. It must not rely on the source template Item remaining in the output slot.

## Mechanic inspector contract

An inspector's `supports(Item)` must match the generated output implementation, not merely the source staff template. Its `inspect(ItemStack, requestedMechanics)` method receives the exact stack being checked. It returns `MechanicAdapterEvidence` with the exact requested mechanic key and one of VERIFIED, MISSING or UNKNOWN.

- VERIFIED: the inspector has concrete evidence that the output performs that requested mechanic.
- MISSING: the exact output lacks the required mechanic.
- UNKNOWN: inspection cannot safely determine whether it works.
- Conflicting VERIFIED and MISSING evidence fails closed as UNKNOWN.

Example evidence keys for staff and wand integrations are the exact validator labels `staff use` and `wand casting`. When the craft intent asks for a specific ability (for example teleportation), that exact requested label is passed to the inspector instead. A mod must verify its real staff/wand implementation on the supplied generated stack before returning VERIFIED; identifying a source class or matching a staff/wand recipe is not proof of the ability.

## AI selection and diagnostics

The initial and paged item catalogue lists only output adapters whose `supports` method accepts that exact registered template. If at least one is listed, the AI must return the exact `output_adapter_id`; omission or an unknown/incompatible ID is rejected. The server never accepts AI-provided code, Java class names to load, or arbitrary adapter implementations.

Use `/aicraft debug adapters` to inspect registered mechanic adapters, built-in output factories and trusted template-output adapters. Use `/aicraft debug catalogsearch item 0 staff` to browse the current live item registry. The generated output and its mechanic evidence are visible through the ordinary provenance/debug path.

This API is a safe extension point, not a claim that every loaded mod already has an adapter. Until a mod registers and tests its integration, its unique mechanics remain UNKNOWN/MISSING. No million-example training corpus or learned crafting-example retrieval is implied by registry indexing.
