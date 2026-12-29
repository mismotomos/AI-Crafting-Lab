package com.mismotomos.aicraft.composition;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Single decision bridge from nine-slot recipe intent to the extensible live
 * template catalogue. It keeps output-family policy in one place so ordinary
 * crafting and diagnostic batches can later call the same planner.
 *
 * The result is a design decision only. A runtime service must still create
 * the fresh AICraft object, read back transferred data and validate behavior
 * before it can publish a green result.
 */
public final class Stage1DecisionPlanner {
    private final ExtensibleTemplateCatalog catalogue;
    private final Map<CraftIntentAnalyzer.Intent, IntentPolicy> policies;

    public Stage1DecisionPlanner(ExtensibleTemplateCatalog catalogue) {
        this(catalogue, defaultPolicies());
    }

    public Stage1DecisionPlanner(
            ExtensibleTemplateCatalog catalogue,
            Map<CraftIntentAnalyzer.Intent, IntentPolicy> policies) {
        this.catalogue = Objects.requireNonNull(catalogue, "catalogue");
        this.policies = Map.copyOf(policies == null ? Map.of() : policies);
    }

    public enum Status {
        READY_FOR_OUTPUT_CREATION,
        AMBIGUOUS,
        UNKNOWN,
        MISSING
    }

    public record IntentPolicy(
            String outputKind,
            ExtensibleTemplateCatalog.RegistryKind templateKind,
            Set<String> requiredCapabilities,
            boolean requiresPlaceableOutput
    ) {
        public IntentPolicy {
            if (outputKind == null || outputKind.isBlank()) {
                throw new IllegalArgumentException("Output kind cannot be blank.");
            }
            outputKind = outputKind.trim().toLowerCase(java.util.Locale.ROOT);
            Objects.requireNonNull(templateKind, "templateKind");
            requiredCapabilities = normalize(requiredCapabilities);
            if (templateKind == ExtensibleTemplateCatalog.RegistryKind.BLOCK && !requiresPlaceableOutput) {
                throw new IllegalArgumentException("Every generated block output must have a placeable item route.");
            }
        }
    }

    public record Plan(
            Status status,
            CraftIntentAnalyzer.Decision intent,
            String outputKind,
            Set<String> requiredCapabilities,
            Set<String> requiredStateTransfers,
            Map<Integer, String> ingredientRoles,
            ExtensibleTemplateCatalog.Decision templateDecision,
            String explanation
    ) {
        public Plan {
            Objects.requireNonNull(status, "status");
            Objects.requireNonNull(intent, "intent");
            outputKind = outputKind == null ? "" : outputKind;
            requiredCapabilities = Set.copyOf(requiredCapabilities == null ? Set.of() : requiredCapabilities);
            requiredStateTransfers = Set.copyOf(requiredStateTransfers == null ? Set.of() : requiredStateTransfers);
            ingredientRoles = Map.copyOf(ingredientRoles == null ? Map.of() : ingredientRoles);
            explanation = explanation == null ? "" : explanation;
        }

        public boolean hasSelectedTemplate() {
            return templateDecision != null && templateDecision.selected().isPresent();
        }
    }

    public Plan plan(CraftIntentAnalyzer.Grid grid) {
        Objects.requireNonNull(grid, "grid");
        CraftIntentAnalyzer.Decision intent = CraftIntentAnalyzer.analyze(grid);
        Map<Integer, String> roles = new LinkedHashMap<>();
        intent.ingredientRoles().forEach((slot, role) -> roles.put(slot, role.name().toLowerCase(java.util.Locale.ROOT)));

        if (intent.intent() == CraftIntentAnalyzer.Intent.AMBIGUOUS) {
            return new Plan(Status.AMBIGUOUS, intent, "", Set.of(), intent.requiredStateTransfers(),
                    roles, null, intent.explanation());
        }

        IntentPolicy policy = policies.get(intent.intent());
        if (policy == null) {
            return new Plan(Status.MISSING, intent, "", Set.of(), intent.requiredStateTransfers(),
                    roles, null, "No Stage 1 output-family policy is registered for " + intent.intent() + ".");
        }

        ExtensibleTemplateCatalog.Request request = new ExtensibleTemplateCatalog.Request(
                policy.outputKind(),
                policy.templateKind(),
                policy.requiredCapabilities(),
                intent.requiredStateTransfers(),
                roles.values().stream().collect(java.util.stream.Collectors.toUnmodifiableSet()),
                policy.requiresPlaceableOutput());
        ExtensibleTemplateCatalog.Decision selected = catalogue.choose(request);

        Status status;
        if (selected.selected().isPresent()) {
            status = Status.READY_FOR_OUTPUT_CREATION;
        } else if (selected.evaluations().stream().anyMatch(value ->
                value.status() == ExtensibleTemplateCatalog.Status.UNKNOWN)) {
            status = Status.UNKNOWN;
        } else {
            status = Status.MISSING;
        }

        return new Plan(status, intent, policy.outputKind(), policy.requiredCapabilities(),
                intent.requiredStateTransfers(), roles, selected,
                "Intent " + intent.intent() + " maps to " + policy.outputKind() + ". "
                        + selected.explanation());
    }

    /**
     * The policy table is extensible. New safe output families can be added by
     * an integration without changing how templates are searched or ranked.
     */
    public static Map<CraftIntentAnalyzer.Intent, IntentPolicy> defaultPolicies() {
        Map<CraftIntentAnalyzer.Intent, IntentPolicy> result = new LinkedHashMap<>();
        put(result, CraftIntentAnalyzer.Intent.GENERAL_ITEM, "aicraft:item/standard",
                ExtensibleTemplateCatalog.RegistryKind.ITEM, Set.of(), false);
        put(result, CraftIntentAnalyzer.Intent.BLOCK, "aicraft:block/cube",
                ExtensibleTemplateCatalog.RegistryKind.BLOCK,
                Set.of("minecraft:block/placement"), true);
        put(result, CraftIntentAnalyzer.Intent.BLOCK_SLAB, "aicraft:block/slab",
                ExtensibleTemplateCatalog.RegistryKind.BLOCK,
                Set.of("minecraft:block/placement", "minecraft:block/slab_geometry"), true);
        put(result, CraftIntentAnalyzer.Intent.BLOCK_STAIRS, "aicraft:block/stairs",
                ExtensibleTemplateCatalog.RegistryKind.BLOCK,
                Set.of("minecraft:block/placement", "minecraft:block/stair_geometry"), true);
        put(result, CraftIntentAnalyzer.Intent.BLOCK_FENCE, "aicraft:block/fence",
                ExtensibleTemplateCatalog.RegistryKind.BLOCK,
                Set.of("minecraft:block/placement", "minecraft:block/fence_connections"), true);
        put(result, CraftIntentAnalyzer.Intent.BLOCK_WALL, "aicraft:block/wall",
                ExtensibleTemplateCatalog.RegistryKind.BLOCK,
                Set.of("minecraft:block/placement", "minecraft:block/wall_connections"), true);
        put(result, CraftIntentAnalyzer.Intent.BLOCK_DOOR, "aicraft:block/door",
                ExtensibleTemplateCatalog.RegistryKind.BLOCK,
                Set.of("minecraft:block/placement", "minecraft:block/door_open_close"), true);
        put(result, CraftIntentAnalyzer.Intent.BLOCK_TRAPDOOR, "aicraft:block/trapdoor",
                ExtensibleTemplateCatalog.RegistryKind.BLOCK,
                Set.of("minecraft:block/placement", "minecraft:block/trapdoor_open_close"), true);
        put(result, CraftIntentAnalyzer.Intent.BLOCK_FENCE_GATE, "aicraft:block/fence_gate",
                ExtensibleTemplateCatalog.RegistryKind.BLOCK,
                Set.of("minecraft:block/placement", "minecraft:block/fence_gate_open_close"), true);
        put(result, CraftIntentAnalyzer.Intent.BLOCK_BUTTON, "aicraft:block/button",
                ExtensibleTemplateCatalog.RegistryKind.BLOCK,
                Set.of("minecraft:block/placement", "minecraft:block/redstone_button"), true);
        put(result, CraftIntentAnalyzer.Intent.BLOCK_PRESSURE_PLATE, "aicraft:block/pressure_plate",
                ExtensibleTemplateCatalog.RegistryKind.BLOCK,
                Set.of("minecraft:block/placement", "minecraft:block/redstone_pressure_plate"), true);
        put(result, CraftIntentAnalyzer.Intent.ANVIL_BLOCK, "aicraft:block/anvil",
                ExtensibleTemplateCatalog.RegistryKind.BLOCK,
                Set.of("minecraft:block/placement", "minecraft:block/anvil_operations"), true);
        put(result, CraftIntentAnalyzer.Intent.TOOL_PICKAXE, "aicraft:item/pickaxe",
                ExtensibleTemplateCatalog.RegistryKind.ITEM,
                Set.of("minecraft:tool/pickaxe_mining"), false);
        put(result, CraftIntentAnalyzer.Intent.TOOL_AXE, "aicraft:item/axe",
                ExtensibleTemplateCatalog.RegistryKind.ITEM,
                Set.of("minecraft:tool/axe_chopping"), false);
        put(result, CraftIntentAnalyzer.Intent.TOOL_SHOVEL, "aicraft:item/shovel",
                ExtensibleTemplateCatalog.RegistryKind.ITEM,
                Set.of("minecraft:tool/shovel_mining"), false);
        put(result, CraftIntentAnalyzer.Intent.TOOL_HOE, "aicraft:item/hoe",
                ExtensibleTemplateCatalog.RegistryKind.ITEM,
                Set.of("minecraft:tool/hoe_tilling"), false);
        put(result, CraftIntentAnalyzer.Intent.STAFF, "aicraft:item/staff",
                ExtensibleTemplateCatalog.RegistryKind.ITEM,
                Set.of("minecraft:magic/staff_use"), false);
        put(result, CraftIntentAnalyzer.Intent.WAND, "aicraft:item/wand",
                ExtensibleTemplateCatalog.RegistryKind.ITEM,
                Set.of("minecraft:magic/wand_casting"), false);
        put(result, CraftIntentAnalyzer.Intent.ARMOR_HELMET, "aicraft:item/armor/helmet",
                ExtensibleTemplateCatalog.RegistryKind.ITEM,
                Set.of("minecraft:equipment/wearable", "minecraft:equipment/helmet_slot"), false);
        put(result, CraftIntentAnalyzer.Intent.ARMOR_CHESTPLATE, "aicraft:item/armor/chestplate",
                ExtensibleTemplateCatalog.RegistryKind.ITEM,
                Set.of("minecraft:equipment/wearable", "minecraft:equipment/chest_slot"), false);
        put(result, CraftIntentAnalyzer.Intent.ARMOR_LEGGINGS, "aicraft:item/armor/leggings",
                ExtensibleTemplateCatalog.RegistryKind.ITEM,
                Set.of("minecraft:equipment/wearable", "minecraft:equipment/leggings_slot"), false);
        put(result, CraftIntentAnalyzer.Intent.ARMOR_BOOTS, "aicraft:item/armor/boots",
                ExtensibleTemplateCatalog.RegistryKind.ITEM,
                Set.of("minecraft:equipment/wearable", "minecraft:equipment/boots_slot"), false);
        put(result, CraftIntentAnalyzer.Intent.BRUSH, "aicraft:item/brush",
                ExtensibleTemplateCatalog.RegistryKind.ITEM,
                Set.of("minecraft:utility/archaeology_brushing"), false);
        put(result, CraftIntentAnalyzer.Intent.BOOK, "aicraft:item/book",
                ExtensibleTemplateCatalog.RegistryKind.ITEM, Set.of(), false);
        put(result, CraftIntentAnalyzer.Intent.FOOD, "aicraft:item/food",
                ExtensibleTemplateCatalog.RegistryKind.ITEM,
                Set.of("minecraft:consumable/eat"), false);
        put(result, CraftIntentAnalyzer.Intent.ELYTRA, "aicraft:item/elytra",
                ExtensibleTemplateCatalog.RegistryKind.ITEM,
                Set.of("minecraft:equipment/wearable", "minecraft:movement/elytra_flight"), false);
        return Map.copyOf(result);
    }

    private static void put(
            Map<CraftIntentAnalyzer.Intent, IntentPolicy> target,
            CraftIntentAnalyzer.Intent intent,
            String outputKind,
            ExtensibleTemplateCatalog.RegistryKind templateKind,
            Set<String> capabilities,
            boolean placeable) {
        target.put(intent, new IntentPolicy(outputKind, templateKind, capabilities, placeable));
    }

    private static Set<String> normalize(Set<String> values) {
        if (values == null || values.isEmpty()) return Set.of();
        LinkedHashSet<String> result = new LinkedHashSet<>();
        for (String value : values) {
            if (value != null && !value.isBlank()) result.add(value.trim().toLowerCase(java.util.Locale.ROOT));
        }
        return Set.copyOf(result);
    }

    /** Deterministic bridge tests: shape intent must drive the right fresh-output route. */
    public static boolean selfTest() {
        ExtensibleTemplateCatalog.Template stairsTemplate = new ExtensibleTemplateCatalog.Template(
                "minecraft:stone_stairs", ExtensibleTemplateCatalog.RegistryKind.BLOCK,
                Set.of("net.minecraft.world.level.block.StairBlock"), Set.of(),
                Set.of("minecraft:block/placement", "minecraft:block/stair_geometry"),
                Set.of(), Set.of(), Set.of("block_material"), true);
        ExtensibleTemplateCatalog.Adapter stairsAdapter = new ExtensibleTemplateCatalog.Adapter(
                "aicraft:adapter/stairs", ExtensibleTemplateCatalog.RegistryKind.BLOCK,
                Set.of("minecraft:stone_stairs"), Set.of(), Set.of("aicraft:block/stairs"),
                Set.of("minecraft:block/placement", "minecraft:block/stair_geometry"),
                Set.of(), Set.of(), Set.of(), Set.of(), true, true);
        ExtensibleTemplateCatalog catalog = new ExtensibleTemplateCatalog(
                List.of(stairsTemplate), List.of(stairsAdapter));
        Stage1DecisionPlanner planner = new Stage1DecisionPlanner(catalog);

        CraftIntentAnalyzer.Grid validStairs = blockGrid("Netherite Stairs",
                0, 3, 4, 6, 7, 8);
        Plan stairsPlan = planner.plan(validStairs);
        if (stairsPlan.status() != Status.READY_FOR_OUTPUT_CREATION
                || stairsPlan.intent().intent() != CraftIntentAnalyzer.Intent.BLOCK_STAIRS
                || !"aicraft:block/stairs".equals(stairsPlan.outputKind())
                || stairsPlan.templateDecision() == null
                || stairsPlan.templateDecision().selected().isEmpty()) return false;

        CraftIntentAnalyzer.Grid invalidStairs = blockGrid("Netherite Stairs",
                0, 1, 2, 3, 4, 5);
        Plan invalidPlan = planner.plan(invalidStairs);
        if (invalidPlan.status() != Status.AMBIGUOUS
                || invalidPlan.templateDecision() != null) return false;

        // A missing stairs adapter must not silently downgrade the request to
        // a generic cube or to an arbitrary ordinary item.
        ExtensibleTemplateCatalog empty = new ExtensibleTemplateCatalog(
                List.of(stairsTemplate), List.of());
        Plan noAdapter = new Stage1DecisionPlanner(empty).plan(validStairs);
        if (noAdapter.status() != Status.MISSING
                || !noAdapter.outputKind().equals("aicraft:block/stairs")) return false;

        // New block families are additive policy IDs, not enum changes in the
        // central selection algorithm.
        Map<CraftIntentAnalyzer.Intent, IntentPolicy> extended =
                new LinkedHashMap<>(defaultPolicies());
        extended.put(CraftIntentAnalyzer.Intent.BLOCK_STAIRS,
                new IntentPolicy("examplemod:block/spiral_stairs",
                        ExtensibleTemplateCatalog.RegistryKind.BLOCK,
                        Set.of("examplemod:block/spiral_stairs_geometry"), true));
        if (!"examplemod:block/spiral_stairs".equals(
                new Stage1DecisionPlanner(catalog, extended).plan(validStairs).outputKind())) return false;

        if (!defaultPolicies().containsKey(CraftIntentAnalyzer.Intent.STAFF)
                || !defaultPolicies().containsKey(CraftIntentAnalyzer.Intent.WAND)
                || !defaultPolicies().containsKey(CraftIntentAnalyzer.Intent.TOOL_AXE)) return false;

        CraftIntentAnalyzer.Grid axeGrid = recipeGrid("Mixed Alloy Axe",
                Map.of(
                        0, recipeSlot(0, "example:iron_ingot", "iron", 3, Set.of(), false),
                        1, recipeSlot(1, "example:copper_ingot", "copper", 2, Set.of(), false),
                        3, recipeSlot(3, "minecraft:diamond", "diamond", 4, Set.of(), false),
                        4, recipeSlot(4, "minecraft:stick", "wood", 1, Set.of("forge:tool_handles"), false),
                        7, recipeSlot(7, "minecraft:stick", "wood", 1, Set.of("forge:tool_handles"), false)));
        Plan unsupportedAxe = new Stage1DecisionPlanner(new ExtensibleTemplateCatalog(
                List.of(), List.of())).plan(axeGrid);
        if (unsupportedAxe.status() != Status.MISSING
                || !"aicraft:item/axe".equals(unsupportedAxe.outputKind())) return false;

        CraftIntentAnalyzer.Grid staffGrid = recipeGrid("Arcane Staff",
                Map.of(
                        0, recipeSlot(0, "example:amethyst_crystal", "amethyst", 2, Set.of("forge:gems"), false),
                        4, recipeSlot(4, "minecraft:stick", "wood", 1, Set.of("forge:tool_handles"), false),
                        8, recipeSlot(8, "example:staff_rod", "wood", 1, Set.of("forge:staff_shafts"), false)));
        Plan unsupportedStaff = new Stage1DecisionPlanner(new ExtensibleTemplateCatalog(
                List.of(), List.of())).plan(staffGrid);
        if (unsupportedStaff.status() != Status.MISSING
                || !"aicraft:item/staff".equals(unsupportedStaff.outputKind())) return false;

        // Neither magic family may silently downgrade to a generic item when
        // no trusted AICraft behavior adapter is available.
        CraftIntentAnalyzer.Grid wandGrid = new CraftIntentAnalyzer.Grid(List.of(
                new CraftIntentAnalyzer.SlotFact(0, "", 0, Set.of(), Set.of(), Set.of(),
                        false, false, false, "", 0),
                new CraftIntentAnalyzer.SlotFact(1, "minecraft:amethyst_shard", 1,
                        Set.of("forge:gems"), Set.of(), Set.of(), false, false, false, "amethyst", 2),
                new CraftIntentAnalyzer.SlotFact(2, "", 0, Set.of(), Set.of(), Set.of(),
                        false, false, false, "", 0),
                new CraftIntentAnalyzer.SlotFact(3, "", 0, Set.of(), Set.of(), Set.of(),
                        false, false, false, "", 0),
                new CraftIntentAnalyzer.SlotFact(4, "minecraft:stick", 1,
                        Set.of("forge:wand_handles"), Set.of(), Set.of(), false, false, false, "wood", 1),
                new CraftIntentAnalyzer.SlotFact(5, "", 0, Set.of(), Set.of(), Set.of(),
                        false, false, false, "", 0),
                new CraftIntentAnalyzer.SlotFact(6, "", 0, Set.of(), Set.of(), Set.of(),
                        false, false, false, "", 0),
                new CraftIntentAnalyzer.SlotFact(7, "", 0, Set.of(), Set.of(), Set.of(),
                        false, false, false, "", 0),
                new CraftIntentAnalyzer.SlotFact(8, "", 0, Set.of(), Set.of(), Set.of(),
                        false, false, false, "", 0)), "Amethyst Wand");
        Plan unsupportedWand = new Stage1DecisionPlanner(new ExtensibleTemplateCatalog(
                List.of(), List.of())).plan(wandGrid);
        if (unsupportedWand.status() != Status.MISSING
                || !"aicraft:item/wand".equals(unsupportedWand.outputKind())) return false;

        return true;
    }

    private static CraftIntentAnalyzer.Grid recipeGrid(
            String name, Map<Integer, CraftIntentAnalyzer.SlotFact> occupied) {
        CraftIntentAnalyzer.SlotFact[] slots = new CraftIntentAnalyzer.SlotFact[9];
        for (int i = 0; i < slots.length; i++) {
            slots[i] = new CraftIntentAnalyzer.SlotFact(i, "", 0, Set.of(), Set.of(), Set.of(),
                    false, false, false, "", 0);
        }
        occupied.forEach((index, fact) -> slots[index] = fact);
        return new CraftIntentAnalyzer.Grid(List.of(slots), name);
    }

    private static CraftIntentAnalyzer.SlotFact recipeSlot(
            int index, String id, String material, int tier,
            Set<String> tags, boolean placeable) {
        return new CraftIntentAnalyzer.SlotFact(index, id, 1, tags, Set.of(), Set.of(),
                placeable, false, false, material, tier);
    }

    private static CraftIntentAnalyzer.Grid blockGrid(String name, int... occupied) {
        CraftIntentAnalyzer.SlotFact[] slots = new CraftIntentAnalyzer.SlotFact[9];
        for (int i = 0; i < slots.length; i++) {
            slots[i] = new CraftIntentAnalyzer.SlotFact(i, "", 0, Set.of(), Set.of(), Set.of(),
                    false, false, false, "", 0);
        }
        for (int index : occupied) {
            slots[index] = new CraftIntentAnalyzer.SlotFact(index, "minecraft:stone",
                    1, Set.of(), Set.of(), Set.of(), true, false, false, "stone", 1);
        }
        return new CraftIntentAnalyzer.Grid(List.of(slots), name);
    }
}
