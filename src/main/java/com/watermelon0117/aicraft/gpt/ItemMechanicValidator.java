package com.watermelon0117.aicraft.gpt;

import com.watermelon0117.aicraft.items.MainItem;
import com.watermelon0117.aicraft.common.SpecialBookRegistry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.BrushItem;
import net.minecraft.world.item.FireworkRocketItem;
import net.minecraft.world.item.ItemStack;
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
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Conservative runtime check for real item behavior. A model-provided string
 * is never considered proof. We look at the actual stack's components,
 * capabilities, ItemAbilities and gameplay hooks on registered implementations.
 */
public final class ItemMechanicValidator {
    private static final int MAX_EVIDENCE_PER_MECHANIC = 3;
    private static final Pattern EXPLICIT_BLOCK_WORD = Pattern.compile(
            "(?iu)(?<![\\p{L}\\p{N}])(?:blocks?|блок(?:а|у|и|ов|ом|е|ам|ами|ах)?)(?![\\p{L}\\p{N}])");

    private ItemMechanicValidator() {
    }

    public static Inspection inspect(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return new Inspection(false, List.of(), "Empty result");
        }

        List<String> features = new ArrayList<>();
        Item item = stack.getItem();

        if (item instanceof BrushItem) {
            features.add("Can perform archaeology brushing");
        }
        if (item instanceof FireworkRocketItem) {
            if (stack.has(DataComponents.FIREWORKS)) {
                features.add("Can launch a native firework rocket with saved flight and explosion data");
            } else {
                features.add("FireworkRocketItem native use path exists but FIREWORKS state is missing");
            }
        }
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
        // Minecraft 1.21.1 uses the Equipable interface on ArmorItem;
        // EQUIPPABLE as a DataComponent belongs to a later API version.
        if (item instanceof Equipable || hasComponent(stack, "EQUIPPABLE")) {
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

        if (!(item instanceof MainItem)) {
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

            Class<?> type = item.getClass();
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

        if (requestsSpecialTurquoiseBookModifier(normalized)) {
            ItemStack modifierTarget = recipe == null
                    ? net.minecraft.world.item.ItemStack.EMPTY : recipe.getBookModifierTarget();
            boolean confirmed = recipe != null && recipe.hasSpecialBookModifierWithTarget()
                    && !modifierTarget.isEmpty() && MainItem.isMainItem(modifierTarget);
            return new IdeaInspection(true, confirmed,
                    confirmed
                            ? "The exact registered special-book modifier and its target are present in the crafting grid."
                            : "MISSING — a turquoise/special modifier book requires an exact registered special-book item and a valid target recipe; a colour or name alone does not provide that function.",
                    confirmed ? "aicraft:book_modifier" : "");
        }

        Set<Mechanic> requirements = detectRequirements(normalized, concept);
        String unsupportedIntent = detectUnsupportedMechanicIntent(normalized);
        if (!unsupportedIntent.isBlank()) {
            return unsupportedIntentInspection(unsupportedIntent, requirements);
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

            // Do not combine evidence from different registry entries: all
            // static mechanics must be proven by this exact Item implementation.
            if (!candidateSupportsAllStatic) {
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
        return inspectIdeaOnStack(concept, stack, false);
    }

    /**
     * The explicit true value is supplied only by the existing exact-ID
     * special-book modifier recipe path, after its two-stack target/modifier
     * structure has been validated.
     */
    public static IdeaInspection inspectIdeaOnStack(
            String concept, ItemStack stack, boolean specialBookModifierConfirmed) {
        List<MechanicEvidence> evidence = inspectMechanicsOnStack(
                concept, stack, specialBookModifierConfirmed);
        if (evidence.isEmpty()) {
            return new IdeaInspection(false, true, "No explicit active mechanic requested; this idea is not marked as missing a mechanic.");
        }

        boolean allVerified = evidence.stream().allMatch(
                result -> result.state() == EvidenceState.VERIFIED);
        String summary = allVerified
                ? "The selected output satisfies every required mechanic."
                : "The selected output does not satisfy every required mechanic. UNKNOWN is not verified.";
        String details = evidence.stream()
                .map(result -> result.mechanic() + ": " + result.state() + " — " + result.evidence())
                .collect(java.util.stream.Collectors.joining(" | "));
        String supportingId = allVerified && stack != null && !stack.isEmpty()
                ? String.valueOf(BuiltInRegistries.ITEM.getKey(stack.getItem())) : "";
        return new IdeaInspection(true, allVerified, summary + " " + details, supportingId);
    }

    /**
     * Stable per-mechanic descriptor API for a concrete selected output.
     * Every requested capability is inspected on this exact ItemStack. The
     * method never combines evidence from other registry entries.
     */
    public static List<MechanicEvidence> inspectMechanicsOnStack(String concept, ItemStack stack) {
        return inspectMechanicsOnStack(concept, stack, false);
    }

    public static List<MechanicEvidence> inspectMechanicsOnStack(
            String concept, ItemStack stack, boolean specialBookModifierConfirmed) {
        String normalized = normalizeConcept(concept);
        if (normalized.isBlank()) {
            return List.of();
        }

        if (requestsSpecialTurquoiseBookModifier(normalized)) {
            boolean verified = specialBookModifierConfirmed
                    || (stack != null && !stack.isEmpty() && SpecialBookRegistry.isModifier(stack));
            return List.of(new MechanicEvidence(
                    "Special turquoise book modifier",
                    verified ? EvidenceState.VERIFIED : EvidenceState.MISSING,
                    verified
                            ? "The exact special-book modifier is registered and the validated modifier recipe path is active."
                            : "This result requests a turquoise/special book modifier, but the selected output is not registered by exact item ID as a special-book modifier. It would be an ordinary item without the required function."));
        }

        Set<Mechanic> requirements = detectRequirements(normalized, concept);
        String unsupportedIntent = detectUnsupportedMechanicIntent(normalized);
        if (requirements.isEmpty() && unsupportedIntent.isBlank()) {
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

        Set<String> requestedLabels = new LinkedHashSet<>();
        for (Mechanic mechanic : requirements) requestedLabels.add(mechanic.label);
        if (!unsupportedIntent.isBlank()) requestedLabels.add(unsupportedIntent);

        if (stack == null || stack.isEmpty()) {
            List<MechanicEvidence> unknown = requirements.stream()
                    .map(mechanic -> new MechanicEvidence(
                            mechanic.label, EvidenceState.UNKNOWN,
                            "No selected ItemStack was supplied for exact implementation validation."))
                    .collect(java.util.stream.Collectors.toCollection(ArrayList::new));
            if (!unsupportedIntent.isBlank()) {
                unknown.add(new MechanicEvidence(
                        unsupportedIntent, EvidenceState.UNKNOWN,
                        "No selected ItemStack was supplied to a trusted compiled mechanic adapter."));
            }
            return List.copyOf(unknown);
        }

        Inspection inspection;
        try {
            inspection = inspect(stack);
        } catch (RuntimeException error) {
            String reason = "The selected output could not be inspected: "
                    + error.getClass().getSimpleName();
            List<MechanicEvidence> unknown = requirements.stream()
                    .map(mechanic -> new MechanicEvidence(
                            mechanic.label, EvidenceState.UNKNOWN, reason))
                    .collect(java.util.stream.Collectors.toCollection(ArrayList::new));
            if (!unsupportedIntent.isBlank()) {
                unknown.add(new MechanicEvidence(unsupportedIntent, EvidenceState.UNKNOWN, reason));
            }
            return List.copyOf(unknown);
        }

        // Trusted adapters inspect the exact generated output, not the source
        // template/default probe. Their evidence is independent of class names,
        // textures and the model's mechanic description.
        List<MechanicAdapterEvidence> trustedEvidence;
        try {
            trustedEvidence = RuntimeImplementationCatalog.inspectOutputMechanics(stack, requestedLabels);
        } catch (RuntimeException error) {
            trustedEvidence = List.of(new MechanicAdapterEvidence(
                    "adapter_registry", EvidenceState.UNKNOWN,
                    "aicraft:trusted_mechanic_adapters",
                    "Trusted output adapter inspection failed: " + error.getClass().getSimpleName()));
        }

        List<MechanicEvidence> results = new ArrayList<>(requirements.size() + 1);
        if (!unsupportedIntent.isBlank()) {
            MechanicEvidence adapterResult = trustedAdapterEvidence(trustedEvidence, unsupportedIntent);
            results.add(adapterResult == null
                    ? new MechanicEvidence(
                            unsupportedIntent, EvidenceState.UNKNOWN,
                            "No trusted runtime validator or registered output mechanic adapter proves this requested capability.")
                    : adapterResult);
        }

        for (Mechanic mechanic : requirements) {
            MechanicEvidence adapterResult = trustedAdapterEvidence(trustedEvidence, mechanic.label);
            if (adapterResult != null) {
                results.add(adapterResult);
            } else if (supports(mechanic, inspection)) {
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
     * A trusted adapter may authoritatively prove or reject a requested
     * mechanic on this exact output. Conflicting VERIFIED and MISSING answers
     * fail closed as UNKNOWN; no evidence from another registry item is used.
     */
    private static MechanicEvidence trustedAdapterEvidence(
            List<MechanicAdapterEvidence> evidence, String requestedMechanic) {
        List<MechanicAdapterEvidence> matching = evidence.stream()
                .filter(Objects::nonNull)
                .filter(value -> value.mechanic().equalsIgnoreCase(requestedMechanic)
                        || value.mechanic().equalsIgnoreCase("adapter:" + requestedMechanic))
                .toList();
        if (matching.isEmpty()) return null;

        boolean verified = matching.stream().anyMatch(
                value -> value.state() == EvidenceState.VERIFIED);
        boolean missing = matching.stream().anyMatch(
                value -> value.state() == EvidenceState.MISSING);
        boolean unknown = matching.stream().anyMatch(
                value -> value.state() == EvidenceState.UNKNOWN);

        if (verified && missing) {
            return new MechanicEvidence(requestedMechanic, EvidenceState.UNKNOWN,
                    "Trusted adapters returned conflicting VERIFIED and MISSING evidence for the exact output.");
        }
        EvidenceState state = verified ? EvidenceState.VERIFIED
                : missing ? EvidenceState.MISSING
                : unknown ? EvidenceState.UNKNOWN : EvidenceState.UNKNOWN;
        String detail = matching.stream()
                .map(value -> value.source() + ": " + value.value())
                .filter(value -> !value.endsWith(": "))
                .distinct()
                .limit(4)
                .collect(java.util.stream.Collectors.joining(" | "));
        return new MechanicEvidence(requestedMechanic, state,
                detail.isBlank() ? "Trusted adapter returned " + state + " evidence." : detail);
    }

    /**
     * Recognizes common functional intents for which this validator does not
     * yet have a trusted mechanic adapter. They must be UNKNOWN, never silently
     * treated as "no mechanic requested" or accepted from a model description.
     *
     * This list is intentionally capability-only: decorative words and visual
     * descriptions do not create a gameplay requirement.
     */
    private static boolean requestsSpecialTurquoiseBookModifier(String concept) {
        boolean book = containsAny(concept, "book", "книг");
        boolean turquoise = containsAny(concept, "turquoise", "teal", "cyan", "бирюз");
        boolean explicitModifier = containsAny(concept, "modifier", "модифик", "улучшител");
        return book && (turquoise || explicitModifier);
    }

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
                {"staff use", "staffuse", "stafffunction", "staveuse", "посох"},
                {"wand casting", "wandcasting", "spellcasting", "spell", "wand", "жезл", "волшебнаяпалоч"},
                {"magic use", "magical", "magic", "arcane", "магическ", "волшебн", "заклин", "чар"}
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

    private static Set<Mechanic> detectRequirements(String concept, String originalConcept) {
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

        // Tool names must be matched as independent words. The previous
        // compact-string search treated "pickaxe" as containing "axe", which
        // made every generated pickaxe incorrectly require both mechanics.
        if (containsToolIntentWord(originalConcept, "pickaxe", "кирк")) {
            requirements.add(Mechanic.PICKAXE_MINING);
        }
        if (containsToolIntentWord(originalConcept, "shovel", "spade", "лопат")) {
            requirements.add(Mechanic.SHOVEL_MINING);
        }
        if (containsToolIntentWord(originalConcept, "axe", "hatchet", "топор")) {
            requirements.add(Mechanic.AXE_MINING);
        }
        if (containsToolIntentWord(originalConcept, "hoe", "мотыг")) {
            requirements.add(Mechanic.HOE_TILLING);
        }
        if (containsAny(concept,
                "storage", "container", "inventory", "backpack",
                "хранилищ", "контейнер", "инвентар", "рюкзак")) {
            requirements.add(Mechanic.STORAGE);
        }
        if (containsAny(concept, "brush", "archaeology", "кист", "щетк")) {
            requirements.add(Mechanic.BRUSHING);
        }
        if (containsAny(concept, "firework", "fireworks", "фейерверк", "фейерверк")) {
            requirements.add(Mechanic.FIREWORK_LAUNCH);
        }
        if (containsAny(concept,
                "food", "edible", "consumable", "eat", "drink",
                "еда", "пищ", "съедоб", "есть", "куш", "пить")) {
            requirements.add(Mechanic.CONSUMABLE);
        }
        if (containsAny(concept,
                "armor", "armour", "equipment", "equip", "wear",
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
        boolean explicitPlaceIntent = containsAny(concept,
                "placeable", "placeblock", "place", "structure", "ставить", "размест");
        boolean explicitBlockWord = originalConcept != null
                && EXPLICIT_BLOCK_WORD.matcher(originalConcept).find();
        if (explicitPlaceIntent || explicitBlockWord) {
            requirements.add(Mechanic.PLACEABLE);
        }

        return requirements;
    }

    /** A compound such as "блокнот" is not a request for a placeable block. */
    public static boolean selfTestPlaceableIntentTokenization() {
        return !detectRequirements(normalizeConcept("Блокнот"), "Блокнот")
                .contains(Mechanic.PLACEABLE)
                && detectRequirements(normalizeConcept("Блок высокой травы"), "Блок высокой травы")
                .contains(Mechanic.PLACEABLE)
                && detectRequirements(normalizeConcept("Stone Block"), "Stone Block")
                .contains(Mechanic.PLACEABLE)
                && !detectRequirements(normalizeConcept("обычный предмет"), "обычный предмет")
                .contains(Mechanic.PLACEABLE);
    }

    /**
     * Tool families must be detected as separate words. In particular,
     * "pickaxe" must never imply "axe" merely because one spelling is a
     * substring of the other.
     */
    public static boolean selfTestToolMechanicNameBoundaries() {
        Set<Mechanic> pickaxe = detectRequirements(
                normalizeConcept("Runtime Diamond Pickaxe"), "Runtime Diamond Pickaxe");
        Set<Mechanic> axe = detectRequirements(
                normalizeConcept("Heavy Iron Axe"), "Heavy Iron Axe");
        Set<Mechanic> both = detectRequirements(
                normalizeConcept("Pickaxe and Axe"), "Pickaxe and Axe");
        Set<Mechanic> russianPickaxe = detectRequirements(
                normalizeConcept("Алмазная кирка"), "Алмазная кирка");
        Set<Mechanic> russianAxe = detectRequirements(
                normalizeConcept("Железный топор"), "Железный топор");
        Set<Mechanic> shovel = detectRequirements(
                normalizeConcept("Stone Shovel"), "Stone Shovel");
        Set<Mechanic> hoe = detectRequirements(
                normalizeConcept("Oak Hoe"), "Oak Hoe");

        return pickaxe.contains(Mechanic.PICKAXE_MINING)
                && !pickaxe.contains(Mechanic.AXE_MINING)
                && axe.contains(Mechanic.AXE_MINING)
                && !axe.contains(Mechanic.PICKAXE_MINING)
                && both.contains(Mechanic.PICKAXE_MINING)
                && both.contains(Mechanic.AXE_MINING)
                && russianPickaxe.contains(Mechanic.PICKAXE_MINING)
                && !russianPickaxe.contains(Mechanic.AXE_MINING)
                && russianAxe.contains(Mechanic.AXE_MINING)
                && !russianAxe.contains(Mechanic.PICKAXE_MINING)
                && shovel.contains(Mechanic.SHOVEL_MINING)
                && !shovel.contains(Mechanic.AXE_MINING)
                && hoe.contains(Mechanic.HOE_TILLING)
                && !hoe.contains(Mechanic.AXE_MINING);
    }

    /** Source-level runtime contract for real Minecraft firework outputs. */
    public static boolean selfTestFireworkMechanic() {
        ItemStack nativeRocket = new ItemStack(net.minecraft.world.item.Items.FIREWORK_ROCKET);
        nativeRocket.set(DataComponents.FIREWORKS,
                new net.minecraft.world.item.component.Fireworks(2, List.of()));
        Inspection nativeInspection = inspect(nativeRocket);
        Inspection genericInspection = inspect(new ItemStack(net.minecraft.world.item.Items.PAPER));
        Set<Mechanic> requested = detectRequirements(
                normalizeConcept("Generated Firework Rocket"), "Generated Firework Rocket");
        return requested.contains(Mechanic.FIREWORK_LAUNCH)
                && supports(Mechanic.FIREWORK_LAUNCH, nativeInspection)
                && !supports(Mechanic.FIREWORK_LAUNCH, genericInspection);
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
            case CONSUMABLE -> features.stream()
                    .anyMatch(feature -> feature.startsWith("Has real food/consumption behavior")
                            || feature.startsWith("Can be consumed as generated food/drink"));
            case EQUIPMENT -> features.contains("Can be equipped");
            case ATTRIBUTE_MODIFIERS -> features.stream()
                    .anyMatch(feature -> feature.startsWith("Has active gameplay attribute modifiers ("));
            case PLACEABLE -> features.contains("Can be placed as a block");
            case BRUSHING -> features.contains("Can perform archaeology brushing");
            case FIREWORK_LAUNCH -> features.contains(
                    "Can launch a native firework rocket with saved flight and explosion data");
        };
    }

    private static boolean isUnknown(Mechanic mechanic, Inspection inspection) {
        if (mechanic == Mechanic.FLIGHT) {
            return inspection.features().contains("Has an elytra flight tick hook; activation is UNKNOWN");
        }
        if (mechanic == Mechanic.ENERGY_STORAGE || mechanic == Mechanic.ENERGY_CHARGED) {
            return inspection.features().contains("Energy capability is UNKNOWN in this context");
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
                    case CONSUMABLE -> feature.startsWith("Has real food/consumption behavior")
                            || feature.startsWith("Can be consumed as generated food/drink");
                    case EQUIPMENT -> feature.equals("Can be equipped");
                    case ATTRIBUTE_MODIFIERS -> feature.startsWith("Has active gameplay attribute modifiers (");
                    case PLACEABLE -> feature.equals("Can be placed as a block");
                    case BRUSHING -> feature.equals("Can perform archaeology brushing");
                    case FIREWORK_LAUNCH -> feature.equals(
                            "Can launch a native firework rocket with saved flight and explosion data");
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

    private static boolean containsToolIntentWord(String originalConcept, String... words) {
        if (originalConcept == null || originalConcept.isBlank()) return false;
        String tokenized = Normalizer.normalize(originalConcept, Normalizer.Form.NFKC)
                .toLowerCase(Locale.ROOT)
                .replace('ё', 'е');
        for (String token : tokenized.split("[^\\p{L}\\p{N}]+")) {
            if (token.isBlank()) continue;
            for (String word : words) {
                if (token.startsWith(word)) return true;
            }
        }
        return false;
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
        CONSUMABLE("Consumption"),
        EQUIPMENT("Equipment"),
        ATTRIBUTE_MODIFIERS("Active attribute modifiers"),
        PLACEABLE("Block placement"),
        BRUSHING("Archaeology brushing"),
        FIREWORK_LAUNCH("Native firework launch");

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
