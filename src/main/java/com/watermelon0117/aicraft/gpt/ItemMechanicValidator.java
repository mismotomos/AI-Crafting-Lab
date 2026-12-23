package com.watermelon0117.aicraft.gpt;

import com.watermelon0117.aicraft.items.MainItem;
import com.watermelon0117.aicraft.gpt.TemplateItemRuntime;
import com.watermelon0117.aicraft.gpt.opanai.RecipeShapeMatcher;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BrushItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemAttributeModifiers;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Conservative runtime check for real item behavior. A model-provided string
 * is never considered proof. We look at the actual stack's components,
 * capabilities, ItemAbilities and gameplay hooks on registered implementations.
 */
public final class ItemMechanicValidator {
    private static final int MAX_EVIDENCE_PER_MECHANIC = 3;

    private ItemMechanicValidator() {
    }

    /**
     * Reconciles the model's mechanic description with the user's result
     * concept and actual input state. Explanatory prose must not manufacture
     * unrelated requirements (for example energy storage on an Oak Shovel).
     * Explicit unsupported abilities remain in the concept so they stay UNKNOWN.
     */
    public static String generatedMechanicConcept(
            String itemName, String mechanicDescription, boolean requiresMechanic,
            com.watermelon0117.aicraft.common.ItemStackArray ingredients) {
        String name = itemName == null ? "" : itemName.trim();
        String description = mechanicDescription == null ? "" : mechanicDescription.trim();
        if (description.isBlank()) return name;

        String normalizedName = normalizeConcept(name);
        String normalizedDescription = normalizeConcept(description);
        boolean descriptionClaimsEnergy = containsAny(normalizedDescription,
                "energystorage", "energy", "battery", "batteries", "capacitor",
                "powercell", "powered", "charging", "заряд", "энерг", "аккумулятор", "батар");
        boolean nameRequestsEnergy = containsAny(normalizedName,
                "energy", "battery", "batteries", "capacitor", "powercell",
                "powered", "power", "charger", "заряд", "энерг", "аккумулятор", "батар");
        boolean ingredientProvidesEnergyContext = hasEnergyBearingIngredient(ingredients);

        if (RecipeShapeMatcher.isPatternBoundToolOrArmorName(name)
                && descriptionClaimsEnergy && !nameRequestsEnergy && !ingredientProvidesEnergyContext) {
            description = "";
        }

        boolean unknownDeclaredEffect =
                !detectUnsupportedMechanicIntent(normalizeConcept(description)).isBlank();
        if (!requiresMechanic && !unknownDeclaredEffect) return name;
        return description.isBlank() ? name : name + " " + description;
    }

    private static boolean hasEnergyBearingIngredient(
            com.watermelon0117.aicraft.common.ItemStackArray ingredients) {
        if (ingredients == null || ingredients.items == null) return false;
        for (ItemStack ingredient : ingredients.items) {
            if (ingredient == null || ingredient.isEmpty()) continue;
            try {
                IEnergyStorage energy = ingredient.getCapability(Capabilities.EnergyStorage.ITEM);
                if (energy != null && energy.getMaxEnergyStored() > 0) return true;
            } catch (RuntimeException ignored) {
                // Unreadable state is not positive evidence.
            }
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(ingredient.getItem());
            String path = id == null ? "" : id.getPath().toLowerCase(Locale.ROOT);
            if (containsAny(path, "battery", "capacitor", "power_cell", "energy_cell",
                    "accumulator", "аккумулятор", "батар")) return true;
        }
        return false;
    }

    public static Inspection inspect(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return new Inspection(false, List.of(), "Empty result");
        }

        List<String> features = new ArrayList<>();
        Item item = stack.getItem();

        if (item instanceof BlockItem) {
            features.add("Can be placed as a block");
        }

        try {
            IEnergyStorage energy = stack.getCapability(Capabilities.EnergyStorage.ITEM);
            if (energy != null) {
                int stored = Math.max(0, energy.getEnergyStored());
                int capacity = Math.max(0, energy.getMaxEnergyStored());
                if (capacity > 0) {
                    features.add("Has real energy storage (" + stored + "/" + capacity + ")");
                } else {
                    features.add("Has an energy capability with zero capacity");
                }
                if (stored > 0) {
                    features.add("Has stored energy (>0)");
                }
            }
        } catch (RuntimeException error) {
            features.add("Energy capability is UNKNOWN in this context");
        }

        if (hasComponent(stack, "FOOD") || hasComponent(stack, "CONSUMABLE")) {
            features.add("Has real food/consumption behavior");
        }
        if (hasComponent(stack, "TOOL")) {
            features.add("Has Minecraft tool rules");
        }
        if (Equipable.get(stack) != null || hasComponent(stack, "EQUIPPABLE")) {
            features.add("Can be equipped");
        }
        if (hasComponent(stack, "ATTRIBUTE_MODIFIERS")) {
            features.add("Has gameplay attribute modifiers");
        }
        try {
            ItemAttributeModifiers effectiveAttributes = stack.getAttributeModifiers();
            if (effectiveAttributes != null && !effectiveAttributes.modifiers().isEmpty()) {
                features.add("Has active gameplay attribute modifiers ("
                        + effectiveAttributes.modifiers().size() + " entries): " + effectiveAttributes);
            }
        } catch (RuntimeException error) {
            features.add("Active attribute modifiers are UNKNOWN in this context");
        }
        if (hasComponent(stack, "CONTAINER") || hasComponent(stack, "BUNDLE_CONTENTS")) {
            features.add("Stores item contents");
        }
        try {
            var itemHandler = stack.getCapability(Capabilities.ItemHandler.ITEM);
            if (itemHandler != null && itemHandler.getSlots() > 0
                    && !features.contains("Stores item contents")) {
                features.add("Stores item contents");
            }
        } catch (RuntimeException error) {
            features.add("Item storage capability is UNKNOWN in this context");
        }
        try {
            var fluidHandler = stack.getCapability(Capabilities.FluidHandler.ITEM);
            if (fluidHandler != null && fluidHandler.getTanks() > 0) {
                int amount = 0;
                for (int tank = 0; tank < Math.min(8, fluidHandler.getTanks()); tank++) {
                    var fluid = fluidHandler.getFluidInTank(tank);
                    if (fluid != null) amount += Math.max(0, fluid.getAmount());
                }
                features.add("Has real fluid storage (tanks="
                        + fluidHandler.getTanks() + ", amount=" + amount + ")");
            }
        } catch (RuntimeException error) {
            features.add("Fluid storage capability is UNKNOWN in this context");
        }

        if (MainItem.isMainItem(stack)) {
            CompoundTag data = MainItem.getAICraftData(stack);
            if (data.getBoolean("isPickaxe")) {
                features.add("Can mine with pickaxe rules");
            }
            if (data.getBoolean("isAxe")) {
                features.add("Can mine with axe rules");
                features.add("Can use axe block transformations");
            }
            if (data.getBoolean("isShovel")) {
                features.add("Can mine with shovel rules");
                features.add("Can use shovel block transformations");
            }
            if (data.getBoolean("isHoe")) {
                features.add("Can mine with hoe rules");
                features.add("Can till hoe-compatible blocks");
            }
            if (data.getBoolean("isFood") || data.getBoolean("isDrink")) {
                features.add("Can be consumed as generated food/drink");
            }
        }

        if (stack.canPerformAction(ItemAbilities.PICKAXE_DIG)) {
            features.add("Can mine with pickaxe rules");
        }
        if (stack.canPerformAction(ItemAbilities.AXE_DIG)) {
            features.add("Can mine with axe rules");
        }
        if (stack.canPerformAction(ItemAbilities.SHOVEL_DIG)) {
            features.add("Can mine with shovel rules");
        }
        if (stack.canPerformAction(ItemAbilities.HOE_DIG)) {
            features.add("Can mine with hoe rules");
        }
        if (stack.canPerformAction(ItemAbilities.HOE_TILL)) {
            features.add("Can till hoe-compatible blocks");
        }

        // A generated meta item delegates supported behavior to this exact
        // registered source class; inspect that source rather than MainItem.
        Item behaviorTemplate = TemplateItemRuntime.template(stack);
        if (behaviorTemplate instanceof BrushItem || item instanceof BrushItem) {
            features.add("Implements Minecraft BrushItem interaction semantics");
        }
        if (TemplateItemRuntime.hasUseOnHook(stack)) {
            features.add("Has a custom block-use interaction");
        }
        if (TemplateItemRuntime.hasUseInAirHook(stack)) {
            features.add("Has a custom use interaction");
        }
        Class<?> type = behaviorTemplate == null ? item.getClass() : behaviorTemplate.getClass();
        if (!(item instanceof MainItem) || behaviorTemplate != null) {
            if (overrides(type, "useOn", net.minecraft.world.item.context.UseOnContext.class)) {
                features.add("Has a custom block-use interaction");
            }
            if (overrides(type, "use", net.minecraft.world.level.Level.class,
                    net.minecraft.world.entity.player.Player.class, net.minecraft.world.InteractionHand.class)) {
                features.add("Has a custom use interaction");
            }
            if (overrides(type, "finishUsingItem", ItemStack.class,
                    net.minecraft.world.level.Level.class, net.minecraft.world.entity.LivingEntity.class)) {
                features.add("Has a custom use-finish interaction");
            }
            if (overrides(type, "inventoryTick", ItemStack.class,
                    net.minecraft.world.level.Level.class, net.minecraft.world.entity.Entity.class,
                    int.class, boolean.class)) {
                features.add("Has custom inventory-tick behavior");
            }
            if (overrides(type, "mineBlock", ItemStack.class,
                    net.minecraft.world.level.Level.class, net.minecraft.world.level.block.state.BlockState.class,
                    net.minecraft.core.BlockPos.class, net.minecraft.world.entity.LivingEntity.class)) {
                features.add("Has custom block-mining behavior");
            }
            if (overrides(type, "canElytraFly", ItemStack.class,
                    net.minecraft.world.entity.LivingEntity.class)) {
                features.add("Can activate elytra flight (canElytraFly hook override)");
            } else if (overrides(type, "elytraFlightTick", ItemStack.class,
                    net.minecraft.world.entity.LivingEntity.class, int.class)) {
                features.add("Has an elytra flight tick hook; activation is UNKNOWN");
            }
        }

        boolean functional = !features.isEmpty();
        String description = functional
                ? String.join(" · ", features)
                : "No verifiable gameplay behavior was found";
        return new Inspection(functional, List.copyOf(features), description);
    }

    /**
     * Checks every required mechanic independently against every registered
     * item implementation. Registry names and class names are never evidence.
     * All requested mechanics must be found (logical AND).
     */
    public static IdeaInspection inspectIdea(String concept) {
        return inspectIdea(concept, null);
    }

    /**
     * Finds one registered implementation which proves every requested
     * capability. When charge is required, the real ingredient stack with
     * that exact Item identity must be present in the supplied recipe.
     */
    public static IdeaInspection inspectIdea(String concept, com.watermelon0117.aicraft.common.ItemStackArray recipe) {
        String normalized = normalizeConcept(concept);
        if (normalized.isBlank()) {
            return new IdeaInspection(false, true, "No mechanic requested.");
        }

        Set<Mechanic> requirements = detectRequirements(normalized);
        String unsupportedIntent = detectUnsupportedMechanicIntent(normalized);
        if (!unsupportedIntent.isBlank()) {
            IdeaInspection adapterResult = inspectRegisteredAdapters(concept, recipe, false);
            return adapterResult != null ? adapterResult
                    : unsupportedIntentInspection(unsupportedIntent, requirements);
        }
        if (requirements.isEmpty()) {
            return new IdeaInspection(false, true,
                    "No explicit active mechanic requested; this idea is not marked as missing a mechanic.");
        }

        // Decorative wing concepts are intentionally not treated as a
        // functional flight candidate, even when an unrelated Elytra exists.
        if (requirements.contains(Mechanic.FLIGHT)
                && containsAny(normalized, "decorative", "decoration", "ornamental", "cosmetic",
                "декоратив", "декор", "украш", "орнамент")) {
            return new IdeaInspection(true, false,
                    "MISSING — decorative wings are not a flight implementation; "
                            + "the wing item must expose real canElytraFly behavior.");
        }

        boolean chargeRequired = requirements.contains(Mechanic.ENERGY_CHARGED);
        if (chargeRequired) {
            requirements.add(Mechanic.ENERGY_STORAGE);
        }

        // Placement is supplied by AICraft's own generated BlockItem, not by
        // returning an existing mod BlockItem as an item template. Keep any
        // additional behavior (for example opening/closing a door) separate.
        if (requirements.contains(Mechanic.PLACEABLE)) {
            Set<Mechanic> extra = new LinkedHashSet<>(requirements);
            extra.remove(Mechanic.PLACEABLE);
            if (extra.isEmpty()) {
                return new IdeaInspection(true, true,
                        "VERIFIED — AICraft will create a new placeable block with its own ID and generated faces.",
                        "aicraft:ai_block");
            }
            return new IdeaInspection(true, false,
                    "MISSING — AICraft can create a new placeable block, but this block adapter does not "
                            + "implement: " + String.join(", ", extra.stream().map(m -> m.label).toList())
                            + ". The result must remain red until those behaviors exist.",
                    "aicraft:ai_block");
        }

        Set<Mechanic> staticRequirements = new LinkedHashSet<>(requirements);
        staticRequirements.remove(Mechanic.ENERGY_CHARGED);

        Map<Mechanic, List<String>> partialEvidence = new EnumMap<>(Mechanic.class);
        for (Mechanic mechanic : requirements) {
            partialEvidence.put(mechanic, new ArrayList<>());
        }

        boolean chargeStateUnknown = false;
        int inspectedCandidates = 0;
        // The registry snapshot is built once after mod registration. Static
        // evidence is reused instead of constructing and inspecting every
        // default ItemStack for every generated idea. A real recipe stack is
        // still inspected live whenever it matches the candidate identity.
        for (RuntimeImplementationCatalog.ItemDescriptor descriptor : RuntimeImplementationCatalog.items()) {
            if (!descriptor.generationAllowed()) {
                continue;
            }
            if (!matchesRequestedImplementationFamily(
                    requirements, descriptor.registryId(), descriptor.javaClass())) {
                continue;
            }
            Item candidate = descriptor.item();
            ItemStack ingredientStack = findIngredientStack(recipe, candidate);
            Inspection inspection;
            try {
                inspection = ingredientStack.isEmpty()
                        ? descriptor.inspection()
                        : inspect(ingredientStack);
            } catch (RuntimeException error) {
                continue;
            }
            inspectedCandidates++;

            if (chargeRequired && !ingredientStack.isEmpty()
                    && (isUnknown(Mechanic.ENERGY_STORAGE, inspection)
                    || isUnknown(Mechanic.ENERGY_CHARGED, inspection))) {
                chargeStateUnknown = true;
            }

            boolean candidateSupportsAllStatic = true;
            for (Mechanic mechanic : staticRequirements) {
                if (!supports(mechanic, inspection)) {
                    candidateSupportsAllStatic = false;
                } else {
                    List<String> found = partialEvidence.get(mechanic);
                    if (found.size() < MAX_EVIDENCE_PER_MECHANIC) {
                        String value = String.valueOf(BuiltInRegistries.ITEM.getKey(candidate));
                        if (!found.contains(value)) found.add(value);
                    }
                }
            }

            // A trusted adapter may prove a private mod mechanic that is
            // not visible through generic components or ItemAbilities. Ask it
            // about this exact registry implementation and exact candidate stack.
            if (!candidateSupportsAllStatic) {
                if (!chargeRequired || !ingredientStack.isEmpty()) {
                    ItemStack candidateStack = ingredientStack.isEmpty()
                            ? new ItemStack(candidate) : ingredientStack;
                    RuntimeImplementationCatalog.CandidateAssessment adapted =
                            RuntimeImplementationCatalog.assessItem(
                                    descriptor.registryId(), concept, candidateStack);
                    if (adapted.mechanicRequired() && adapted.allRequiredMechanicsVerified()) {
                        String evidence = adapted.evidence().stream()
                                .map(result -> result.mechanic() + ": " + result.value()
                                        + " [" + result.source() + "]")
                                .collect(java.util.stream.Collectors.joining("; "));
                        return new IdeaInspection(true, true,
                                "One implementation satisfies every required mechanic: "
                                        + descriptor.registryId() + " [" + evidence + "].",
                                descriptor.registryId());
                    }
                }
                // Do not combine evidence from different registry entries:
                // all requested mechanics must be proved by one implementation.
                continue;
            }

            if (chargeRequired) {
                if (ingredientStack.isEmpty()) {
                    chargeStateUnknown = true;
                    continue;
                }
                if (!supports(Mechanic.ENERGY_CHARGED, inspection)) {
                    if (isUnknown(Mechanic.ENERGY_STORAGE, inspection)
                            || isUnknown(Mechanic.ENERGY_CHARGED, inspection)) {
                        chargeStateUnknown = true;
                    }
                    continue;
                }
                String evidence = BuiltInRegistries.ITEM.getKey(candidate)
                        + " [real recipe stack has stored energy]";
                return new IdeaInspection(true, true,
                        "One implementation satisfies every required mechanic: " + evidence + ". "
                                + String.join(", ", requirements.stream().map(m -> m.label).toList()),
                        String.valueOf(BuiltInRegistries.ITEM.getKey(candidate)));
            }

            String evidence = BuiltInRegistries.ITEM.getKey(candidate)
                    + " [" + String.join("; ", staticRequirements.stream()
                    .map(m -> evidenceFor(m, inspection)).toList()) + "]";
            return new IdeaInspection(true, true,
                    "One implementation satisfies every required mechanic: " + evidence + ".",
                    String.valueOf(BuiltInRegistries.ITEM.getKey(candidate)));
        }

        List<String> details = new ArrayList<>();
        for (Mechanic mechanic : requirements) {
            List<String> found = partialEvidence.get(mechanic);
            if (!found.isEmpty()) {
                details.add(mechanic.label + " found on " + String.join(", ", found));
            } else if (mechanic == Mechanic.ENERGY_CHARGED && chargeStateUnknown) {
                details.add(mechanic.label + ": UNKNOWN — the matching real ingredient stack was unavailable "
                        + "or its capability could not be inspected.");
            } else {
                details.add(mechanic.label + ": MISSING — no single implementation proved this requirement.");
            }
        }

        String summary = chargeRequired && chargeStateUnknown
                ? "No single implementation was fully verified; charged state is UNKNOWN. "
                : "No single registered implementation satisfies every required mechanic. ";
        if (partialEvidence.values().stream().anyMatch(values -> !values.isEmpty())) {
            summary += "Partial evidence below is not combined across different items. ";
        }
        return new IdeaInspection(true, false,
                summary + String.join(" | ", details) + " Candidates inspected: " + inspectedCandidates + ".");
    }

    /**
     * Checks requested private mod mechanics against adapters attached to one
     * exact implementation at a time. Charge-dependent ideas still require
     * the matching real recipe ingredient; a default probe is never enough.
     */
    private static IdeaInspection inspectRegisteredAdapters(
            String concept, com.watermelon0117.aicraft.common.ItemStackArray recipe,
            boolean chargeRequired) {
        for (RuntimeImplementationCatalog.ItemDescriptor descriptor : RuntimeImplementationCatalog.items()) {
            if (!descriptor.generationAllowed()) continue;
            ItemStack ingredient = findIngredientStack(recipe, descriptor.item());
            if (chargeRequired && ingredient.isEmpty()) continue;
            ItemStack candidate = ingredient.isEmpty()
                    ? new ItemStack(descriptor.item()) : ingredient;
            RuntimeImplementationCatalog.CandidateAssessment assessment =
                    RuntimeImplementationCatalog.assessItem(
                            descriptor.registryId(), concept, candidate);
            if (assessment.mechanicRequired() && assessment.allRequiredMechanicsVerified()) {
                String details = assessment.evidence().stream()
                        .map(result -> result.mechanic() + ": " + result.value()
                                + " [" + result.source() + "]")
                        .collect(java.util.stream.Collectors.joining("; "));
                return new IdeaInspection(true, true,
                        "One registered mod implementation satisfies the requested capability: "
                                + descriptor.registryId() + " [" + details + "].",
                        descriptor.registryId());
            }
        }
        return null;
    }

    private static boolean matchesRequestedImplementationFamily(
            Set<Mechanic> requirements, String registryId, String javaClass) {
        String identity = normalizeConcept(String.valueOf(registryId) + " " + String.valueOf(javaClass));
        if (requirements.contains(Mechanic.BRUSH_INTERACTION)
                && !containsAny(identity, "brush", "archaeology", "кисть", "щет")) {
            return false;
        }
        return !requirements.contains(Mechanic.STAFF_INTERACTION)
                || containsAny(identity, "staff", "wand", "scepter", "посох", "жезл");
    }

    private static ItemStack findIngredientStack(
            com.watermelon0117.aicraft.common.ItemStackArray recipe, Item item) {
        if (recipe == null) return ItemStack.EMPTY;
        for (ItemStack ingredient : recipe.items) {
            if (ingredient != null && !ingredient.isEmpty() && ingredient.getItem() == item) {
                return ingredient;
            }
        }
        return ItemStack.EMPTY;
    }

    /**
     * Verifies the requested mechanics on the exact output stack selected by
     * the generator. This prevents a different item in the registry from
     * making an unsupported selected output appear valid.
     */
    public static IdeaInspection inspectIdeaOnStack(String concept, ItemStack stack) {
        List<MechanicEvidence> evidence = inspectMechanicsOnStack(concept, stack);
        if (evidence.isEmpty()) {
            return new IdeaInspection(false, true, "No explicit active mechanic requested; this idea is not marked as missing a mechanic.");
        }

        // The selected output is checked against the exact registry entry and
        // exact ItemStack. Trusted adapters can verify private mod mechanics;
        // the catalog still fails closed on identity mismatches and UNKNOWN.
        String templateId = stack == null || stack.isEmpty()
                ? "" : GeneratedItemClassRegistry.getTemplateId(stack);
        ResourceLocation itemId = stack == null || stack.isEmpty()
                ? null : BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (!templateId.isBlank()) {
            RuntimeImplementationCatalog.CandidateAssessment assessment =
                    RuntimeImplementationCatalog.assessGeneratedTemplate(templateId, concept, stack);
            boolean allVerified = assessment.mechanicRequired()
                    && assessment.allRequiredMechanicsVerified();
            String summary = allVerified
                    ? "The generated AICraft item delegates the required mechanics to its exact template."
                    : "The generated AICraft item does not verify every required mechanic on its exact template.";
            String details = assessment.evidence().stream()
                    .map(result -> result.mechanic() + ": " + result.state()
                            + " — " + result.value() + " [" + result.source() + "]")
                    .collect(java.util.stream.Collectors.joining(" | "));
            return new IdeaInspection(assessment.mechanicRequired(), allVerified,
                    summary + " " + details, allVerified ? templateId : "");
        }
        if (itemId != null) {
            RuntimeImplementationCatalog.CandidateAssessment assessment =
                    RuntimeImplementationCatalog.assessItem(itemId.toString(), concept, stack);
            boolean allVerified = assessment.mechanicRequired()
                    && assessment.allRequiredMechanicsVerified();
            String summary = allVerified
                    ? "The selected output satisfies every required mechanic."
                    : "The selected output does not satisfy every required mechanic. UNKNOWN is not verified.";
            String details = assessment.evidence().stream()
                    .map(result -> result.mechanic() + ": " + result.state()
                            + " — " + result.value() + " [" + result.source() + "]")
                    .collect(java.util.stream.Collectors.joining(" | "));
            String supportingId = allVerified ? assessment.registryId() : "";
            return new IdeaInspection(assessment.mechanicRequired(), allVerified,
                    summary + " " + details, supportingId);
        }

        boolean allVerified = evidence.stream().allMatch(
                result -> result.state() == EvidenceState.VERIFIED);
        String summary = allVerified
                ? "The selected output satisfies every required mechanic."
                : "The selected output does not satisfy every required mechanic. UNKNOWN is not verified.";
        String details = evidence.stream()
                .map(result -> result.mechanic() + ": " + result.state() + " — " + result.evidence())
                .collect(java.util.stream.Collectors.joining(" | "));
        return new IdeaInspection(true, allVerified, summary + " " + details, "");
    }

    /**
     * Stable per-mechanic descriptor API for a concrete selected output.
     * Every requested capability is inspected on this exact ItemStack. The
     * method never combines evidence from other registry entries.
     */
    public static List<MechanicEvidence> inspectMechanicsOnStack(String concept, ItemStack stack) {
        String normalized = normalizeConcept(concept);
        if (normalized.isBlank()) {
            return List.of();
        }

        Set<Mechanic> requirements = detectRequirements(normalized);
        String unsupportedIntent = detectUnsupportedMechanicIntent(normalized);
        if (!unsupportedIntent.isBlank()) {
            return List.of(new MechanicEvidence(
                    unsupportedIntent, EvidenceState.UNKNOWN,
                    "No trusted runtime validator or registered adapter currently proves this requested capability."));
        }
        if (requirements.isEmpty()) {
            return List.of();
        }

        if (requirements.contains(Mechanic.FLIGHT)
                && containsAny(normalized, "decorative", "decoration", "ornamental", "cosmetic",
                "декоратив", "декор", "украш", "орнамент")) {
            return List.of(new MechanicEvidence(
                    Mechanic.FLIGHT.label, EvidenceState.MISSING,
                    "The concept explicitly describes decorative wings; no flight behavior is implied."));
        }

        if (requirements.contains(Mechanic.ENERGY_CHARGED)) {
            requirements.add(Mechanic.ENERGY_STORAGE);
        }

        if (stack == null || stack.isEmpty()) {
            return requirements.stream()
                    .map(mechanic -> new MechanicEvidence(
                            mechanic.label, EvidenceState.UNKNOWN,
                            "No selected ItemStack was supplied for exact implementation validation."))
                    .toList();
        }

        String templateId = GeneratedItemClassRegistry.getTemplateId(stack);
        ResourceLocation selectedId = BuiltInRegistries.ITEM.getKey(stack.getItem());
        String familyId = templateId.isBlank()
                ? (selectedId == null ? "" : selectedId.toString()) : templateId;
        String familyClass = TemplateItemRuntime.template(stack) == null
                ? stack.getItem().getClass().getName()
                : TemplateItemRuntime.template(stack).getClass().getName();
        if (!matchesRequestedImplementationFamily(requirements, familyId, familyClass)) {
            return requirements.stream()
                    .map(mechanic -> new MechanicEvidence(
                            mechanic.label, EvidenceState.MISSING,
                            "The selected implementation is not a matching brush/staff item class."))
                    .toList();
        }

        Inspection inspection;
        try {
            inspection = inspect(stack);
        } catch (RuntimeException error) {
            String reason = "The selected output could not be inspected: "
                    + error.getClass().getSimpleName();
            return requirements.stream()
                    .map(mechanic -> new MechanicEvidence(
                            mechanic.label, EvidenceState.UNKNOWN, reason))
                    .toList();
        }

        List<MechanicEvidence> results = new ArrayList<>(requirements.size());
        for (Mechanic mechanic : requirements) {
            if (supports(mechanic, inspection)) {
                results.add(new MechanicEvidence(
                        mechanic.label, EvidenceState.VERIFIED,
                        evidenceFor(mechanic, inspection)));
            } else if (isUnknown(mechanic, inspection)) {
                results.add(new MechanicEvidence(
                        mechanic.label, EvidenceState.UNKNOWN,
                        inspection.features().stream()
                                .filter(feature -> feature.contains("UNKNOWN"))
                                .findFirst()
                                .orElse("The required behavior could not be inspected reliably.")));
            } else {
                results.add(new MechanicEvidence(
                        mechanic.label, EvidenceState.MISSING,
                        "The selected implementation does not expose the required behavior."));
            }
        }
        return List.copyOf(results);
    }

    /**
     * Recognizes common functional intents for which this validator does not
     * yet have a trusted mechanic adapter. They must be UNKNOWN, never silently
     * treated as "no mechanic requested" or accepted from a model description.
     *
     * This list is intentionally capability-only: decorative words and visual
     * descriptions do not create a gameplay requirement.
     */
    private static String detectUnsupportedMechanicIntent(String concept) {
        String[][] intents = {
                {"teleportation", "teleport", "teleportation", "телепорт"},
                {"healing", "healing", "heal", "regeneration", "regenerate", "леч", "регенерац"},
                {"invisibility", "invisibility", "invisible", "невидим"},
                {"magnetism", "magnet", "magnetic", "магнит"},
                {"jump enhancement", "doublejump", "triplejump", "highjump", "leap", "прыж", "двойнойпрыж"},
                {"freezing", "freeze", "freezing", "frostbite", "замораж", "замороз"},
                {"ignition", "ignite", "fireball", "flamethrower", "поджиг", "огненныйшар"},
                {"lightning", "lightning", "electricshock", "электрическ", "молни"},
                {"summoning", "summon", "summoning", "призыв"},
                {"transformation", "transform", "transformation", "morph", "превращ"},
                {"underwater breathing", "waterbreathing", "underwaterbreathing", "дыханиеподводой"},
                {"vacuum or suction", "vacuum", "suction", "сосание", "всасыв"},
                {"pumping", "pump", "pumping", "насос", "перекач"},
                {"plant growth", "plantgrowth", "fertilizer", "fertiliser", "growthaccelerator", "ускорениероста"},
                {"scythe harvesting", "scythe", "reaper", "коса"}
        };
        for (String[] intent : intents) {
            for (int i = 1; i < intent.length; i++) {
                if (concept.contains(intent[i])) {
                    return intent[0];
                }
            }
        }
        return "";
    }

    private static IdeaInspection unsupportedIntentInspection(
            String unsupportedIntent, Set<Mechanic> knownRequirements) {
        String known = knownRequirements.isEmpty()
                ? ""
                : " Known requested properties still require their own checks: "
                        + String.join(", ", knownRequirements.stream().map(m -> m.label).toList()) + ".";
        return new IdeaInspection(true, false,
                "UNKNOWN — " + unsupportedIntent + " was requested, but no trusted runtime validator "
                        + "or registered adapter currently proves this capability. "
                        + "Names, descriptions and images are not evidence." + known);
    }

    private static Set<Mechanic> detectRequirements(String concept) {
        Set<Mechanic> requirements = new LinkedHashSet<>();

        boolean decorative = containsAny(concept,
                "decorative", "decoration", "ornamental", "cosmetic",
                "декоратив", "декор", "украш", "орнамент");
        boolean flightNegated = containsAny(concept,
                "noflight", "withoutflight", "flightless", "nonflying", "notflying", "notfly",
                "безполет", "безполета", "нелетает", "неумеетлетать");
        boolean energyNegated = containsAny(concept,
                "noenergy", "withoutenergy", "unpowered", "nopower", "withoutpower",
                "безэнерг", "беззаряд", "безпитания", "неработаетотэнергии");

        String positiveConcept = removeNegatedMechanicPhrases(concept);
        boolean explicitEnergyFunction = containsAny(positiveConcept,
                "powered", "power", "energy", "charger", "powercell", "storesenergy",
                "charged", "charging", "заряж", "энерг", "питает", "функцион", "работающ");

        // A wings/wing concept always asks for real flight behavior. Words
        // such as "decorative" or "non-flying" describe an unsupported result;
        // they must not silently disable the capability check and turn it green.
        boolean wingsRequested = containsAny(concept, "wing", "wings", "крыл");
        boolean flightRequested = wingsRequested || (!flightNegated && containsAny(concept,
                "elytra", "glider", "flight", "flying", "fly",
                "полет", "летать", "летящ", "летающ", "планер"));
        if (flightRequested) {
            requirements.add(Mechanic.FLIGHT);
        }

        boolean energyRequested = !energyNegated && containsAny(concept,
                "battery", "batteries", "charger", "energy", "powercell", "capacitor",
                "powered", "power", "аккумулятор", "батар", "заряд", "энерг",
                "электрическ", "энергопитан", "источникпитания");
        if (decorative && !explicitEnergyFunction) {
            energyRequested = false;
        }
        if (energyRequested) {
            requirements.add(Mechanic.ENERGY_STORAGE);
        }
        if (!energyNegated && containsAny(positiveConcept,
                "charged", "fullycharged", "заряж", "полностьюзаряж")) {
            requirements.add(Mechanic.ENERGY_STORAGE);
            requirements.add(Mechanic.ENERGY_CHARGED);
        }

        if (containsAny(concept, "pickaxe", "кирк")) {
            requirements.add(Mechanic.PICKAXE_MINING);
        }
        if (containsAny(concept, "shovel", "лопат")) {
            requirements.add(Mechanic.SHOVEL_MINING);
        }
        if (containsAny(concept, "axe", "топор")) {
            requirements.add(Mechanic.AXE_MINING);
        }
        if (containsAny(concept, "hoe", "мотыг")) {
            requirements.add(Mechanic.HOE_TILLING);
        }
        if (containsAny(concept,
                "storage", "container", "inventory", "backpack",
                "хранилищ", "контейнер", "инвентар", "рюкзак")) {
            requirements.add(Mechanic.STORAGE);
        }
        if (containsAny(concept, "fluid", "tank", "canister", "жидк", "резервуар", "бак")) {
            requirements.add(Mechanic.FLUID_STORAGE);
        }
        if (containsAny(concept,
                "food", "edible", "consumable", "eat", "drink",
                "еда", "пищ", "съедоб", "есть", "куш", "пить")) {
            requirements.add(Mechanic.CONSUMABLE);
        }
        if (containsAny(concept,
                "armor", "armour", "equipment", "equip", "wear",
                "helmet", "chestplate", "leggings", "boots",
                "шлем", "нагрудник", "понож", "ботин",
                "брон", "экип", "надет", "снаряж")) {
            requirements.add(Mechanic.EQUIPMENT);
        }
        if (containsAny(concept,
                "attribute", "attributes", "stat", "stats", "health", "maxhealth",
                "movement", "speed", "strength", "attackdamage", "attackspeed",
                "knockback", "armorbonus", "armourbonus",
                "атрибут", "характеристик", "здоров", "скорост", "сил", "урон", "брон")) {
            requirements.add(Mechanic.ATTRIBUTE_MODIFIERS);
        }
        if (containsAny(concept,
                "placeable", "placeblock", "place", "block", "structure",
                "stake", "stakes", "post", "pillar", "pylon", "marker",
                "door", "trapdoor", "gate", "fence", "wall", "slab", "stairs",
                "barrier", "grate", "bars", "sign", "panel", "platform",
                "ставить", "размест", "блок", "кол", "стойк", "столб", "опор",
                "двер", "люк", "ворот", "забор", "стен", "плит", "ступен",
                "барьер", "решет", "решёт", "таблич", "панел", "платформ")) {
            requirements.add(Mechanic.PLACEABLE);
        }
        if (containsAny(concept,
                "door", "trapdoor", "fencegate", "doorhinge", "openabledoor",
                "двер", "дверца", "люк", "ворот")) {
            requirements.add(Mechanic.DOOR_INTERACTION);
        }
        if (containsAny(concept, "brush", "archaeology", "кисть", "щетка", "щётка")) {
            requirements.add(Mechanic.BRUSH_INTERACTION);
        }
        if (containsAny(concept, "staff", "wand", "scepter", "посох", "жезл")) {
            requirements.add(Mechanic.STAFF_INTERACTION);
        }

        return requirements;
    }

    private static String removeNegatedMechanicPhrases(String concept) {
        return concept
                .replace("withoutflight", "")
                .replace("noflight", "")
                .replace("flightless", "")
                .replace("nonflying", "")
                .replace("notflying", "")
                .replace("notfly", "")
                .replace("безполета", "")
                .replace("безполет", "")
                .replace("нелетает", "")
                .replace("неумеетлетать", "")
                .replace("withoutenergy", "")
                .replace("noenergy", "")
                .replace("unpowered", "")
                .replace("nopower", "")
                .replace("withoutpower", "")
                .replace("безэнергии", "")
                .replace("безэнерг", "")
                .replace("беззаряд", "")
                .replace("безпитания", "")
                .replace("неработаетотэнергии", "");
    }

    private static boolean supports(Mechanic mechanic, Inspection inspection) {
        List<String> features = inspection.features();
        return switch (mechanic) {
            case FLIGHT -> features.contains(
                    "Can activate elytra flight (canElytraFly hook override)");
            case ENERGY_STORAGE -> features.stream()
                    .anyMatch(feature -> feature.startsWith("Has real energy storage ("));
            case ENERGY_CHARGED -> features.contains("Has stored energy (>0)");
            case PICKAXE_MINING -> features.contains("Can mine with pickaxe rules");
            case SHOVEL_MINING -> features.contains("Can mine with shovel rules");
            case AXE_MINING -> features.contains("Can mine with axe rules");
            case HOE_TILLING -> features.contains("Can till hoe-compatible blocks");
            case STORAGE -> features.contains("Stores item contents");
            case FLUID_STORAGE -> features.stream().anyMatch(feature -> feature.startsWith("Has real fluid storage ("));
            case CONSUMABLE -> features.stream()
                    .anyMatch(feature -> feature.startsWith("Has real food/consumption behavior")
                            || feature.startsWith("Can be consumed as generated food/drink"));
            case EQUIPMENT -> features.contains("Can be equipped");
            case ATTRIBUTE_MODIFIERS -> features.stream()
                    .anyMatch(feature -> feature.startsWith("Has active gameplay attribute modifiers ("));
            case PLACEABLE -> features.contains("Can be placed as a block");
            case DOOR_INTERACTION -> features.contains("Has working door open/close state");
            // A generic use/useOn override is not proof of archaeology brushing.
            // Non-vanilla brush implementations require a trusted adapter.
            case BRUSH_INTERACTION -> features.contains("Implements Minecraft BrushItem interaction semantics");
            // A generic custom interaction is not proof of a staff's claimed action.
            // Require an explicit trusted adapter for this capability.
            case STAFF_INTERACTION -> features.contains("Has verified staff action");
        };
    }

    private static boolean isUnknown(Mechanic mechanic, Inspection inspection) {
        if (mechanic == Mechanic.FLIGHT) {
            return inspection.features().contains("Has an elytra flight tick hook; activation is UNKNOWN");
        }
        if (mechanic == Mechanic.ENERGY_STORAGE || mechanic == Mechanic.ENERGY_CHARGED) {
            return inspection.features().contains("Energy capability is UNKNOWN in this context");
        }
        if (mechanic == Mechanic.STORAGE) {
            return inspection.features().contains("Item storage capability is UNKNOWN in this context");
        }
        if (mechanic == Mechanic.FLUID_STORAGE) {
            return inspection.features().contains("Fluid storage capability is UNKNOWN in this context");
        }
        return false;
    }

    private static String evidenceFor(Mechanic mechanic, Inspection inspection) {
        return inspection.features().stream()
                .filter(feature -> switch (mechanic) {
                    case FLIGHT -> feature.contains("elytra flight");
                    case ENERGY_STORAGE -> feature.startsWith("Has real energy storage (");
                    case ENERGY_CHARGED -> feature.equals("Has stored energy (>0)");
                    case PICKAXE_MINING -> feature.equals("Can mine with pickaxe rules");
                    case SHOVEL_MINING -> feature.equals("Can mine with shovel rules");
                    case AXE_MINING -> feature.equals("Can mine with axe rules");
                    case HOE_TILLING -> feature.equals("Can till hoe-compatible blocks");
                    case STORAGE -> feature.equals("Stores item contents");
                    case FLUID_STORAGE -> feature.startsWith("Has real fluid storage (");
                    case CONSUMABLE -> feature.startsWith("Has real food/consumption behavior")
                            || feature.startsWith("Can be consumed as generated food/drink");
                    case EQUIPMENT -> feature.equals("Can be equipped");
                    case ATTRIBUTE_MODIFIERS -> feature.startsWith("Has active gameplay attribute modifiers (");
                    case PLACEABLE -> feature.equals("Can be placed as a block");
                    case DOOR_INTERACTION -> feature.equals("Has working door open/close state");
                    case BRUSH_INTERACTION -> feature.contains("custom block-use interaction")
                            || feature.contains("custom use interaction");
                    case STAFF_INTERACTION -> feature.contains("custom use interaction")
                            || feature.contains("custom block-use interaction");
                })
                .findFirst()
                .orElse("runtime behavior");
    }

    private static String normalizeConcept(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }

        String normalized = Normalizer.normalize(value, Normalizer.Form.NFKC)
                .toLowerCase(Locale.ROOT)
                .replace('ё', 'е');

        StringBuilder compact = new StringBuilder(normalized.length());
        for (int i = 0; i < normalized.length(); i++) {
            char character = normalized.charAt(i);
            if (Character.isLetterOrDigit(character)) {
                compact.append(character);
            }
        }
        return compact.toString();
    }

    private static boolean containsAny(String text, String... tokens) {
        for (String token : tokens) {
            if (text.contains(token)) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasComponent(ItemStack stack, String name) {
        try {
            Field field = DataComponents.class.getField(name);
            Object value = field.get(null);
            return value instanceof DataComponentType<?> type && stack.has(type);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            return false;
        }
    }

    private static boolean overrides(Class<?> implementation, String methodName, Class<?>... parameters) {
        for (Class<?> type = implementation; type != null && type != Item.class; type = type.getSuperclass()) {
            try {
                Method ignored = type.getDeclaredMethod(methodName, parameters);
                return true;
            } catch (NoSuchMethodException ignored) {
                // Check the next class in the hierarchy.
            } catch (SecurityException ignored) {
                return false;
            }
        }
        return false;
    }

    private enum Mechanic {
        FLIGHT("Flight"),
        ENERGY_STORAGE("Energy storage"),
        ENERGY_CHARGED("Stored energy"),
        PICKAXE_MINING("Pickaxe mining"),
        SHOVEL_MINING("Shovel mining"),
        AXE_MINING("Axe mining"),
        HOE_TILLING("Hoe tilling"),
        STORAGE("Storage"),
        FLUID_STORAGE("Fluid storage"),
        CONSUMABLE("Consumption"),
        EQUIPMENT("Equipment"),
        ATTRIBUTE_MODIFIERS("Active attribute modifiers"),
        PLACEABLE("Block placement"),
        DOOR_INTERACTION("Door open/close behavior"),
        BRUSH_INTERACTION("Brush interaction"),
        STAFF_INTERACTION("Staff interaction");

        private final String label;

        Mechanic(String label) {
            this.label = label;
        }
    }

    public enum EvidenceState {
        VERIFIED,
        MISSING,
        UNKNOWN
    }

    public record MechanicEvidence(String mechanic, EvidenceState state, String evidence) {
    }

    public record IdeaInspection(
            boolean mechanicRequired,
            boolean mechanicVerified,
            String description,
            String supportingImplementationId
    ) {
        public IdeaInspection(boolean mechanicRequired, boolean mechanicVerified, String description) {
            this(mechanicRequired, mechanicVerified, description, "");
        }
    }

    public record Inspection(boolean hasMechanics, List<String> features, String description) {
    }
}
