package com.mismotomos.aicraft.composition;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Independent recipe-intent analysis for the first AICraft design stage.
 *
 * It reads only immutable facts extracted from the real nine ItemStacks.
 * It does not create items, execute behavior, inspect artwork, or infer a
 * mechanic from a display name. Pattern matches are evidence for choosing a
 * template; a live registry adapter must still prove that the selected fresh
 * AICraft output implements the requested behavior.
 */
public final class CraftIntentAnalyzer {
    private CraftIntentAnalyzer() {
    }

    public enum Intent {
        GENERAL_ITEM,
        BLOCK,
        BLOCK_SLAB,
        BLOCK_STAIRS,
        BLOCK_FENCE,
        BLOCK_WALL,
        BLOCK_DOOR,
        BLOCK_TRAPDOOR,
        BLOCK_FENCE_GATE,
        BLOCK_BUTTON,
        BLOCK_PRESSURE_PLATE,
        BLOCK_CUSTOM,
        ANVIL_BLOCK,
        TOOL_PICKAXE,
        TOOL_AXE,
        TOOL_SHOVEL,
        TOOL_HOE,
        STAFF,
        WAND,
        ARMOR_HELMET,
        ARMOR_CHESTPLATE,
        ARMOR_LEGGINGS,
        ARMOR_BOOTS,
        BRUSH,
        BOOK,
        FOOD,
        ELYTRA,
        AMBIGUOUS
    }

    public enum Confidence {
        HIGH,
        MEDIUM,
        LOW,
        AMBIGUOUS
    }

    public enum Role {
        TOOL_HEAD_MATERIAL,
        HANDLE,
        MAGIC_FOCUS,
        STAFF_SHAFT,
        WAND_HANDLE,
        ARMOR_MATERIAL,
        BLOCK_MATERIAL,
        ANVIL_BASE_BLOCK,
        ANVIL_METAL_INGOT,
        BLOCK_CONNECTOR,
        BRUSH_BRISTLE,
        BRUSH_CORE,
        BOOK_BASE,
        ENCHANTMENT_SOURCE,
        ENERGY_SOURCE,
        GENERAL_MATERIAL
    }

    /**
     * Normalized, server-extracted facts for one slot. Empty slots are explicit
     * facts with count=0. classNames must contain the actual superclass and
     * interface names discovered from the loaded registry object; tags and
     * componentKeys are exact namespaced IDs/keys where available.
     */
    public record SlotFact(
            int slot,
            String registryId,
            int count,
            Set<String> tags,
            Set<String> classNames,
            Set<String> componentKeys,
            boolean placeableBlockItem,
            boolean hasEnergyStorage,
            boolean hasEnchantments,
            String materialKey,
            int materialTier
    ) {
        public SlotFact {
            if (slot < 0 || slot > 8) throw new IllegalArgumentException("Slot index must be 0..8.");
            if (count < 0) throw new IllegalArgumentException("Stack count cannot be negative.");
            registryId = normalize(registryId);
            tags = normalized(tags);
            classNames = normalized(classNames);
            componentKeys = normalized(componentKeys);
            materialKey = normalize(materialKey);
            if (materialTier < 0) throw new IllegalArgumentException("Material tier cannot be negative.");
            if (count == 0) {
                registryId = "";
                placeableBlockItem = false;
                hasEnergyStorage = false;
                hasEnchantments = false;
                materialKey = "";
                materialTier = 0;
            } else if (registryId.isBlank()) {
                throw new IllegalArgumentException("A non-empty slot requires an exact registry ID.");
            }
        }

        public boolean empty() {
            return count == 0;
        }

        public boolean hasToken(String token) {
            String wanted = normalize(token);
            return registryId.contains(wanted)
                    || tags.stream().anyMatch(value -> value.contains(wanted))
                    || classNames.stream().anyMatch(value -> value.contains(wanted))
                    || componentKeys.stream().anyMatch(value -> value.contains(wanted));
        }

        public boolean hasAnyToken(String... tokens) {
            for (String token : tokens) if (hasToken(token)) return true;
            return false;
        }
    }

    public record Grid(List<SlotFact> slots, String requestedName) {
        public Grid {
            if (slots == null || slots.size() != 9) {
                throw new IllegalArgumentException("A crafting grid must contain exactly nine slot facts.");
            }
            SlotFact[] byIndex = new SlotFact[9];
            for (SlotFact fact : slots) {
                Objects.requireNonNull(fact, "slot fact");
                if (byIndex[fact.slot()] != null) {
                    throw new IllegalArgumentException("Duplicate crafting slot " + fact.slot());
                }
                byIndex[fact.slot()] = fact;
            }
            for (int i = 0; i < 9; i++) {
                if (byIndex[i] == null) throw new IllegalArgumentException("Missing crafting slot " + i);
            }
            slots = List.of(byIndex);
            requestedName = requestedName == null ? "" : requestedName.trim();
        }

        public SlotFact at(int index) {
            return slots.get(index);
        }

        public Set<Integer> occupiedSlots() {
            LinkedHashSet<Integer> result = new LinkedHashSet<>();
            for (SlotFact fact : slots) if (!fact.empty()) result.add(fact.slot());
            return Set.copyOf(result);
        }

        public boolean containsEnergySource() {
            return slots.stream().anyMatch(value -> !value.empty() && value.hasEnergyStorage());
        }

        public boolean containsEnchantedSource() {
            return slots.stream().anyMatch(value -> !value.empty() && value.hasEnchantments());
        }
    }

    public record Decision(
            Intent intent,
            Confidence confidence,
            String matchedPattern,
            Map<Integer, Role> ingredientRoles,
            Set<String> requiredStateTransfers,
            String explanation
    ) {
        public Decision {
            Objects.requireNonNull(intent, "intent");
            Objects.requireNonNull(confidence, "confidence");
            matchedPattern = matchedPattern == null ? "" : matchedPattern;
            ingredientRoles = Map.copyOf(ingredientRoles == null ? Map.of() : ingredientRoles);
            requiredStateTransfers = normalized(requiredStateTransfers);
            explanation = explanation == null ? "" : explanation;
        }

        public boolean isSpecificIntent() {
            return intent != Intent.GENERAL_ITEM && intent != Intent.AMBIGUOUS;
        }
    }

    private record PatternMatch(Intent intent, String name, Map<Integer, Role> roles, int evidence) {
    }

    private static final Set<Integer> PICKAXE = Set.of(0, 1, 2, 4, 7);
    private static final Set<Integer> AXE_LEFT = Set.of(0, 1, 3, 4, 7);
    private static final Set<Integer> AXE_RIGHT = Set.of(1, 2, 4, 5, 7);
    private static final Set<Integer> SHOVEL = Set.of(1, 4, 7);
    private static final Set<Integer> STAFF = Set.of(0, 4, 8);
    private static final Set<Integer> WAND = Set.of(1, 4);
    private static final Set<Integer> HOE_LEFT = Set.of(0, 1, 4, 7);
    private static final Set<Integer> HOE_RIGHT = Set.of(1, 2, 4, 7);
    private static final Set<Integer> HELMET = Set.of(0, 1, 2, 3, 5);
    private static final Set<Integer> CHESTPLATE = Set.of(0, 2, 3, 4, 5, 6, 7, 8);
    private static final Set<Integer> LEGGINGS = Set.of(0, 1, 2, 3, 5, 6, 8);
    private static final Set<Integer> BOOTS = Set.of(0, 2, 3, 5);
    private static final Set<Integer> ANVIL = Set.of(0, 1, 2, 4, 6, 7, 8);
    private static final Set<Integer> SLAB_TOP = Set.of(0, 1, 2);
    private static final Set<Integer> SLAB_MIDDLE = Set.of(3, 4, 5);
    private static final Set<Integer> SLAB_BOTTOM = Set.of(6, 7, 8);
    private static final Set<Integer> STAIRS_LEFT = Set.of(0, 3, 4, 6, 7, 8);
    private static final Set<Integer> STAIRS_RIGHT = Set.of(2, 4, 5, 6, 7, 8);
    private static final Set<Integer> DOOR_LEFT = Set.of(0, 1, 3, 4, 6, 7);
    private static final Set<Integer> DOOR_RIGHT = Set.of(1, 2, 4, 5, 7, 8);
    private static final Set<Integer> TOP_TWO_ROWS = Set.of(0, 1, 2, 3, 4, 5);
    private static final Set<Integer> BOTTOM_TWO_ROWS = Set.of(3, 4, 5, 6, 7, 8);
    private static final Set<Integer> BRUSH = Set.of(1, 4, 7);

    public static Decision analyze(Grid grid) {
        Objects.requireNonNull(grid, "grid");
        List<PatternMatch> matches = new ArrayList<>();
        addAnvilMatch(grid, matches);
        addBrushMatch(grid, matches);
        addToolMatches(grid, matches);
        addMagicImplementMatches(grid, matches);
        addArmorMatches(grid, matches);
        addBookMatch(grid, matches);
        addBlockMatch(grid, matches);

        if (!matches.isEmpty()) {
            int bestEvidence = matches.stream().mapToInt(PatternMatch::evidence).max().orElse(0);
            List<PatternMatch> best = matches.stream()
                    .filter(value -> value.evidence() == bestEvidence)
                    .sorted(Comparator.comparing(value -> value.intent().name()))
                    .toList();

            if (best.size() > 1 || requestedNameConflicts(grid.requestedName(), best.get(0).intent())) {
                Map<Integer, Role> roles = best.size() == 1 ? best.get(0).roles() : Map.of();
                return new Decision(Intent.AMBIGUOUS, Confidence.AMBIGUOUS, "conflicting-patterns",
                        roles, requiredTransfers(grid),
                        "The grid matches multiple intents or conflicts with the requested name. "
                                + "Do not force a tool/armor/block classification; ask the planner to resolve the intent.");
            }

            PatternMatch selected = best.get(0);
            Confidence confidence = selected.evidence() >= 4 ? Confidence.HIGH : Confidence.MEDIUM;
            return new Decision(selected.intent(), confidence, selected.name(), selected.roles(),
                    requiredTransfers(grid),
                    "The nine-slot arrangement and ingredient facts match " + selected.name()
                            + ". This is intent evidence only; the chosen output adapter must still verify the real behavior.");
        }

        Intent requestedMagicIntent = magicIntentForName(grid.requestedName());
        if (requestedMagicIntent != null) {
            return new Decision(Intent.AMBIGUOUS, Confidence.AMBIGUOUS, "magic-pattern-mismatch",
                    rolesForAll(grid, Role.GENERAL_MATERIAL), requiredTransfers(grid),
                    "The requested magic implement does not match a supported focus/shaft arrangement. "
                            + "Do not replace a staff or wand with an ordinary item.");
        }

        Intent requestedBlockIntent = blockIntentForName(grid.requestedName());
        if (requestedBlockIntent != null) {
            return new Decision(Intent.AMBIGUOUS, Confidence.AMBIGUOUS, "block-pattern-mismatch",
                    rolesForAll(grid, Role.BLOCK_MATERIAL), requiredTransfers(grid),
                    "The requested block family does not match a supported arrangement of the actual ingredient slots. "
                            + "Do not substitute a generic block or a different shape.");
        }

        if (hasExplicitFoodEvidence(grid)) {
            return new Decision(Intent.FOOD, Confidence.LOW, "food-components",
                    rolesForAll(grid, Role.GENERAL_MATERIAL), requiredTransfers(grid),
                    "Food-like components were found, but no unambiguous recipe pattern matched.");
        }

        return new Decision(Intent.GENERAL_ITEM, Confidence.LOW, "general-material-composition",
                rolesForAll(grid, Role.GENERAL_MATERIAL), requiredTransfers(grid),
                "No specialized pattern was proven. Keep a general item intent; do not silently relabel it as a tool or armor.");
    }

    private static void addAnvilMatch(Grid grid, List<PatternMatch> matches) {
        if (!grid.occupiedSlots().equals(ANVIL)) return;
        boolean topBlocks = isBlockMaterial(grid.at(0)) && isBlockMaterial(grid.at(1)) && isBlockMaterial(grid.at(2));
        boolean lowerMetal = isMetalMaterial(grid.at(4)) && isMetalMaterial(grid.at(6))
                && isMetalMaterial(grid.at(7)) && isMetalMaterial(grid.at(8));
        if (!topBlocks || !lowerMetal) return;
        Map<Integer, Role> roles = new LinkedHashMap<>();
        for (int slot : List.of(0, 1, 2)) roles.put(slot, Role.ANVIL_BASE_BLOCK);
        for (int slot : List.of(4, 6, 7, 8)) roles.put(slot, Role.ANVIL_METAL_INGOT);
        matches.add(new PatternMatch(Intent.ANVIL_BLOCK, "anvil-workstation", roles, 6));
    }

    private static void addBrushMatch(Grid grid, List<PatternMatch> matches) {
        if (!grid.occupiedSlots().equals(BRUSH)) return;
        SlotFact bristle = grid.at(1);
        SlotFact core = grid.at(4);
        SlotFact handle = grid.at(7);
        boolean bristleEvidence = bristle.hasAnyToken("feather", "brush_bristle", "bristle", "brushfiber");
        if (!bristleEvidence || !isMaterial(core) || !isHandle(handle)) return;
        matches.add(new PatternMatch(Intent.BRUSH, "brush-bristle-core-handle",
                Map.of(1, Role.BRUSH_BRISTLE, 4, Role.BRUSH_CORE, 7, Role.HANDLE), 6));
    }

    private static void addToolMatches(Grid grid, List<PatternMatch> matches) {
        Set<Integer> occupied = grid.occupiedSlots();
        if (occupied.equals(PICKAXE) && isToolHead(grid, List.of(0, 1, 2))
                && hasHandles(grid, 4, 7)) {
            matches.add(tool(Intent.TOOL_PICKAXE, "pickaxe-three-head-two-handle",
                    List.of(0, 1, 2), 5));
        }
        if (occupied.equals(AXE_LEFT) && isToolHead(grid, List.of(0, 1, 3))
                && hasHandles(grid, 4, 7)) {
            matches.add(tool(Intent.TOOL_AXE, "axe-head-left-two-handle", List.of(0, 1, 3), 5));
        }
        if (occupied.equals(AXE_RIGHT) && isToolHead(grid, List.of(1, 2, 5))
                && hasHandles(grid, 4, 7)) {
            matches.add(tool(Intent.TOOL_AXE, "axe-head-right-two-handle", List.of(1, 2, 5), 5));
        }
        if (occupied.equals(SHOVEL) && isToolHead(grid, List.of(1))
                && hasHandles(grid, 4, 7)) {
            matches.add(tool(Intent.TOOL_SHOVEL, "shovel-head-two-handle", List.of(1), 5));
        }
        if ((occupied.equals(HOE_LEFT) || occupied.equals(HOE_RIGHT))
                && isToolHead(grid, occupied.equals(HOE_LEFT) ? List.of(0, 1) : List.of(1, 2))
                && hasHandles(grid, 4, 7)) {
            matches.add(tool(Intent.TOOL_HOE, "hoe-head-two-handle",
                    occupied.equals(HOE_LEFT) ? List.of(0, 1) : List.of(1, 2), 5));
        }
    }

    private static PatternMatch tool(Intent intent, String pattern, List<Integer> heads, int evidence) {
        Map<Integer, Role> roles = new LinkedHashMap<>();
        heads.forEach(slot -> roles.put(slot, Role.TOOL_HEAD_MATERIAL));
        roles.put(4, Role.HANDLE);
        roles.put(7, Role.HANDLE);
        return new PatternMatch(intent, pattern, roles, evidence);
    }

    /**
     * Staff and wand shapes are classified only when the requested output name
     * disambiguates the magic implement and the actual focus/shaft positions
     * match. A detected shape is not proof of its special ability; a registered
     * trusted output/mechanic adapter is still required by Stage1DecisionPlanner.
     */
    private static void addMagicImplementMatches(Grid grid, List<PatternMatch> matches) {
        Intent requested = magicIntentForName(grid.requestedName());
        if (requested == Intent.STAFF && grid.occupiedSlots().equals(STAFF)
                && isFocusMaterial(grid.at(0))
                && isMagicShaft(grid.at(4)) && isMagicShaft(grid.at(8))) {
            matches.add(new PatternMatch(Intent.STAFF, "staff-focus-two-part-shaft",
                    Map.of(0, Role.MAGIC_FOCUS, 4, Role.STAFF_SHAFT, 8, Role.STAFF_SHAFT), 6));
        } else if (requested == Intent.WAND && grid.occupiedSlots().equals(WAND)
                && isFocusMaterial(grid.at(1)) && isMagicShaft(grid.at(4))) {
            matches.add(new PatternMatch(Intent.WAND, "wand-focus-handle",
                    Map.of(1, Role.MAGIC_FOCUS, 4, Role.WAND_HANDLE), 6));
        }
    }

    private static Intent magicIntentForName(String value) {
        String name = normalize(value);
        if (containsNameToken(name, "wand") || containsNameToken(name, "жезл")
                || containsNameToken(name, "палоч")) return Intent.WAND;
        if (containsNameToken(name, "staff") || containsNameToken(name, "stave")
                || containsNameToken(name, "посох")) return Intent.STAFF;
        return null;
    }

    private static boolean isFocusMaterial(SlotFact fact) {
        return !fact.empty() && !isHandle(fact)
                && (isFocus(fact) || isMaterial(fact));
    }

    private static boolean isMagicShaft(SlotFact fact) {
        return isHandle(fact)
                || (!fact.empty() && fact.hasAnyToken(
                        "staff_shaft", "wand_handle", "magic_rod", "pole", "wooden_rod"));
    }

    private static void addArmorMatches(Grid grid, List<PatternMatch> matches) {
        Set<Integer> occupied = grid.occupiedSlots();
        Intent intent = null;
        String pattern = "";
        if (occupied.equals(HELMET)) { intent = Intent.ARMOR_HELMET; pattern = "helmet-shell"; }
        else if (occupied.equals(CHESTPLATE)) { intent = Intent.ARMOR_CHESTPLATE; pattern = "chestplate-shell"; }
        else if (occupied.equals(LEGGINGS)) { intent = Intent.ARMOR_LEGGINGS; pattern = "leggings-shell"; }
        else if (occupied.equals(BOOTS)) { intent = Intent.ARMOR_BOOTS; pattern = "boots-shell"; }
        if (intent == null) return;
        boolean allArmorMaterials = occupied.stream().allMatch(slot -> isArmorMaterial(grid.at(slot)));
        if (!allArmorMaterials) return;
        matches.add(new PatternMatch(intent, pattern,
                rolesFor(grid, occupied, Role.ARMOR_MATERIAL), 5));
    }

    private static void addBookMatch(Grid grid, List<PatternMatch> matches) {
        Set<Integer> occupied = grid.occupiedSlots();
        if (occupied.isEmpty() || !hasExplicitBookName(grid.requestedName())) return;
        boolean bookLike = grid.slots().stream().anyMatch(value -> !value.empty()
                && value.hasAnyToken("book", "paper", "parchment", "leather"));
        boolean enchantments = grid.containsEnchantedSource()
                || grid.slots().stream().anyMatch(value -> !value.empty() && value.hasAnyToken("enchanted_book"));
        if (!bookLike && !enchantments) return;
        Map<Integer, Role> roles = new LinkedHashMap<>();
        for (SlotFact slot : grid.slots()) {
            if (slot.empty()) continue;
            roles.put(slot.slot(), slot.hasEnchantments() || slot.hasAnyToken("enchanted_book")
                    ? Role.ENCHANTMENT_SOURCE : Role.BOOK_BASE);
        }
        matches.add(new PatternMatch(Intent.BOOK, "book-material-or-enchantment-source", roles, 4));
    }

    private static void addBlockMatch(Grid grid, List<PatternMatch> matches) {
        Intent blockIntent = blockIntentForName(grid.requestedName());
        if (blockIntent == null || blockIntent == Intent.ANVIL_BLOCK) return;
        Set<Integer> occupied = grid.occupiedSlots();
        if (occupied.isEmpty() || !matchesBlockPattern(grid, blockIntent)) return;
        matches.add(new PatternMatch(blockIntent,
                "placeable-" + blockIntent.name().toLowerCase(Locale.ROOT),
                blockRoles(grid, blockIntent), blockIntent == Intent.BLOCK ? 3 : 5));
    }

    /**
     * Shape checks are deliberately position-based. Merely putting six blocks
     * into a grid cannot prove that the player requested stairs, a door or a
     * fence. The source template/adapter still must implement the selected
     * geometry on the new AICraft output.
     */
    private static boolean matchesBlockPattern(Grid grid, Intent intent) {
        Set<Integer> occupied = grid.occupiedSlots();
        return switch (intent) {
            case BLOCK -> (occupied.size() == 4 || occupied.size() == 6 || occupied.size() == 9)
                    && allBlockMaterials(grid, occupied);
            case BLOCK_SLAB -> (occupied.equals(SLAB_TOP) || occupied.equals(SLAB_MIDDLE)
                    || occupied.equals(SLAB_BOTTOM)) && allBlockMaterials(grid, occupied);
            case BLOCK_STAIRS -> (occupied.equals(STAIRS_LEFT) || occupied.equals(STAIRS_RIGHT))
                    && allBlockMaterials(grid, occupied);
            case BLOCK_DOOR -> (occupied.equals(DOOR_LEFT) || occupied.equals(DOOR_RIGHT))
                    && allBlockMaterials(grid, occupied);
            case BLOCK_TRAPDOOR, BLOCK_WALL ->
                    (occupied.equals(TOP_TWO_ROWS) || occupied.equals(BOTTOM_TWO_ROWS))
                            && allBlockMaterials(grid, occupied);
            case BLOCK_FENCE -> occupied.equals(TOP_TWO_ROWS)
                    && isBlockMaterial(grid.at(0)) && isHandle(grid.at(1))
                    && isBlockMaterial(grid.at(2)) && isBlockMaterial(grid.at(3))
                    && isHandle(grid.at(4)) && isBlockMaterial(grid.at(5));
            case BLOCK_FENCE_GATE -> occupied.equals(TOP_TWO_ROWS)
                    && isHandle(grid.at(0)) && isBlockMaterial(grid.at(1))
                    && isHandle(grid.at(2)) && isHandle(grid.at(3))
                    && isBlockMaterial(grid.at(4)) && isHandle(grid.at(5));
            case BLOCK_PRESSURE_PLATE -> isTwoAdjacentBlockItems(grid, occupied);
            case BLOCK_BUTTON -> occupied.size() == 1 && allBlockMaterials(grid, occupied);
            case BLOCK_CUSTOM -> matchesCustomBlockPattern(grid, occupied);
            default -> false;
        };
    }

    private static boolean matchesCustomBlockPattern(Grid grid, Set<Integer> occupied) {
        if (occupied.size() < 2 || !allBlockMaterials(grid, occupied)) return false;
        String name = normalize(grid.requestedName());

        if (containsNameToken(name, "pillar") || containsNameToken(name, "column")
                || containsNameToken(name, "obelisk") || containsNameToken(name, "столб")
                || containsNameToken(name, "колонн") || containsNameToken(name, "обелиск")
                || containsNameToken(name, "pipe") || containsNameToken(name, "труб")) {
            return occupied.equals(Set.of(1, 4, 7))
                    || occupied.equals(Set.of(0, 3, 6))
                    || occupied.equals(Set.of(2, 5, 8));
        }
        if (containsNameToken(name, "arch") || containsNameToken(name, "ар")) {
            return occupied.equals(Set.of(0, 1, 2, 3, 5, 6, 7, 8));
        }
        if (containsNameToken(name, "beam") || containsNameToken(name, "балк")) {
            return occupied.equals(Set.of(0, 1, 2))
                    || occupied.equals(Set.of(3, 4, 5))
                    || occupied.equals(Set.of(6, 7, 8))
                    || occupied.equals(Set.of(0, 3, 6))
                    || occupied.equals(Set.of(1, 4, 7))
                    || occupied.equals(Set.of(2, 5, 8));
        }
        if (containsNameToken(name, "panel") || containsNameToken(name, "панел")) {
            return occupied.equals(Set.of(0, 1, 3, 4))
                    || occupied.equals(Set.of(1, 2, 4, 5))
                    || occupied.equals(Set.of(3, 4, 6, 7))
                    || occupied.equals(Set.of(4, 5, 7, 8));
        }
        // Unknown custom shapes are accepted as design intents only when their
        // ingredient blocks form one connected structural group. The adapter
        // must still prove the exact requested geometry on the fresh output.
        return isConnectedBlockLayout(occupied);
    }

    private static boolean isConnectedBlockLayout(Set<Integer> occupied) {
        if (occupied.isEmpty()) return false;
        Set<Integer> reached = new LinkedHashSet<>();
        List<Integer> queue = new ArrayList<>();
        int first = occupied.stream().mapToInt(Integer::intValue).min().orElseThrow();
        queue.add(first);
        reached.add(first);
        for (int cursor = 0; cursor < queue.size(); cursor++) {
            int slot = queue.get(cursor);
            int x = slot % 3;
            int y = slot / 3;
            int[] neighbors = {
                    x > 0 ? slot - 1 : -1,
                    x < 2 ? slot + 1 : -1,
                    y > 0 ? slot - 3 : -1,
                    y < 2 ? slot + 3 : -1
            };
            for (int neighbor : neighbors) {
                if (neighbor >= 0 && occupied.contains(neighbor) && reached.add(neighbor)) {
                    queue.add(neighbor);
                }
            }
        }
        return reached.size() == occupied.size();
    }

    private static boolean isCustomBlockConcept(String value) {
        return containsNameToken(value, "pillar") || containsNameToken(value, "column")
                || containsNameToken(value, "obelisk") || containsNameToken(value, "arch")
                || containsNameToken(value, "beam") || containsNameToken(value, "panel")
                || containsNameToken(value, "ramp") || containsNameToken(value, "slope")
                || containsNameToken(value, "corner") || containsNameToken(value, "frame")
                || containsNameToken(value, "pipe") || containsNameToken(value, "столб")
                || containsNameToken(value, "колонн") || containsNameToken(value, "обелиск")
                || containsNameToken(value, "ар") || containsNameToken(value, "балк")
                || containsNameToken(value, "панел") || containsNameToken(value, "рамп")
                || containsNameToken(value, "скат") || containsNameToken(value, "угол")
                || containsNameToken(value, "рамк") || containsNameToken(value, "труб")
                || containsNameToken(value, "опор");
    }

    private static boolean isTwoAdjacentBlockItems(Grid grid, Set<Integer> occupied) {
        if (occupied.size() != 2 || !allBlockMaterials(grid, occupied)) return false;
        int first = occupied.stream().mapToInt(Integer::intValue).min().orElse(-1);
        int second = occupied.stream().mapToInt(Integer::intValue).max().orElse(-1);
        return second - first == 1 && first / 3 == second / 3;
    }

    private static boolean allBlockMaterials(Grid grid, Set<Integer> occupied) {
        return !occupied.isEmpty() && occupied.stream().allMatch(slot -> isBlockMaterial(grid.at(slot)));
    }

    private static Map<Integer, Role> blockRoles(Grid grid, Intent intent) {
        Map<Integer, Role> roles = new LinkedHashMap<>();
        for (int slot : grid.occupiedSlots().stream().sorted().toList()) {
            boolean connector = (intent == Intent.BLOCK_FENCE && (slot == 1 || slot == 4))
                    || (intent == Intent.BLOCK_FENCE_GATE && (slot == 0 || slot == 2 || slot == 3 || slot == 5));
            roles.put(slot, connector ? Role.BLOCK_CONNECTOR : Role.BLOCK_MATERIAL);
        }
        return roles;
    }

    private static Intent blockIntentForName(String value) {
        String name = normalize(value);
        if (name.isBlank()) return null;
        if (name.contains("anvil") || name.contains("наковальн")) return Intent.ANVIL_BLOCK;
        if (containsNameToken(name, "stairs") || containsNameToken(name, "stair")
                || containsNameToken(name, "ступень") || containsNameToken(name, "лестниц")) {
            return Intent.BLOCK_STAIRS;
        }
        if (containsNameToken(name, "slab") || containsNameToken(name, "плит")) return Intent.BLOCK_SLAB;
        if ((containsNameToken(name, "fence") && containsNameToken(name, "gate"))
                || containsNameToken(name, "ворот")) return Intent.BLOCK_FENCE_GATE;
        if (containsNameToken(name, "fence") || containsNameToken(name, "забор")
                || containsNameToken(name, "огражден")) return Intent.BLOCK_FENCE;
        if (containsNameToken(name, "wall") || containsNameToken(name, "стен")) return Intent.BLOCK_WALL;
        if (containsNameToken(name, "trapdoor") || containsNameToken(name, "люк")) return Intent.BLOCK_TRAPDOOR;
        if (containsNameToken(name, "door") || containsNameToken(name, "двер")) return Intent.BLOCK_DOOR;
        if ((containsNameToken(name, "pressure") && containsNameToken(name, "plate"))
                || containsNameToken(name, "нажимн")) {
            return Intent.BLOCK_PRESSURE_PLATE;
        }
        if (containsNameToken(name, "button") || containsNameToken(name, "кноп")) return Intent.BLOCK_BUTTON;
        if (isCustomBlockConcept(name)) return Intent.BLOCK_CUSTOM;
        if (containsNameToken(name, "block") || containsNameToken(name, "блок")) return Intent.BLOCK;
        return null;
    }

    private static boolean isToolHead(Grid grid, List<Integer> slots) {
        return slots.stream().allMatch(slot -> isMaterial(grid.at(slot)) && !isHandle(grid.at(slot)));
    }

    private static boolean hasHandles(Grid grid, int first, int second) {
        return isHandle(grid.at(first)) && isHandle(grid.at(second));
    }

    private static boolean isHandle(SlotFact fact) {
        return !fact.empty() && fact.hasAnyToken(
                "stick", "rod", "tool_handle", "handle", "shaft", "pole",
                "staff_shaft", "wand_handle", "wooden_rod", "magic_rod");
    }

    private static boolean isFocus(SlotFact fact) {
        return !fact.empty() && fact.hasAnyToken("crystal", "gem", "focus", "pearl", "core", "amethyst");
    }

    private static boolean isMetalMaterial(SlotFact fact) {
        return !fact.empty() && fact.hasAnyToken("ingot", "metal", "alloy", "nugget");
    }

    private static boolean isBlockMaterial(SlotFact fact) {
        return !fact.empty() && (fact.placeableBlockItem || fact.hasAnyToken("block", "storage_block"));
    }

    private static boolean isArmorMaterial(SlotFact fact) {
        return isMaterial(fact) || fact.hasAnyToken("leather", "wool", "cloth", "fabric", "scale");
    }

    private static boolean isMaterial(SlotFact fact) {
        return !fact.empty() && (fact.materialTier() > 0
                || fact.hasAnyToken("ingot", "gem", "crystal", "metal", "alloy", "leather",
                        "feather", "wool", "stone", "wood", "plank", "material", "fiber", "fabric"));
    }

    private static boolean hasBlockMaterial(Grid grid) {
        return grid.slots().stream().anyMatch(value -> !value.empty() && isBlockMaterial(value));
    }

    private static boolean hasExplicitAnvilName(String value) {
        String name = normalize(value);
        return name.contains("anvil") || name.contains("наковальн");
    }

    private static boolean hasExplicitBlockName(String value) {
        Intent intent = blockIntentForName(value);
        return intent != null;
    }

    private static boolean hasExplicitBookName(String value) {
        String name = normalize(value);
        return name.contains("book") || name.contains("книг");
    }

    private static boolean nameMatches(String name, Intent intent) {
        if (name == null || name.isBlank()) return true;
        String value = normalize(name);
        return switch (intent) {
            case BLOCK_SLAB -> containsNameToken(value, "slab") || containsNameToken(value, "плит");
            case BLOCK_STAIRS -> containsNameToken(value, "stair") || containsNameToken(value, "ступень")
                    || containsNameToken(value, "лестниц");
            case BLOCK_FENCE -> containsNameToken(value, "fence") || containsNameToken(value, "забор")
                    || containsNameToken(value, "огражден");
            case BLOCK_WALL -> containsNameToken(value, "wall") || containsNameToken(value, "стен");
            case BLOCK_DOOR -> containsNameToken(value, "door") || containsNameToken(value, "двер");
            case BLOCK_TRAPDOOR -> containsNameToken(value, "trapdoor") || containsNameToken(value, "люк");
            case BLOCK_FENCE_GATE -> (containsNameToken(value, "fence") && containsNameToken(value, "gate"))
                    || containsNameToken(value, "ворот");
            case BLOCK_BUTTON -> containsNameToken(value, "button") || containsNameToken(value, "кноп");
            case BLOCK_PRESSURE_PLATE -> (containsNameToken(value, "pressure") && containsNameToken(value, "plate"))
                    || containsNameToken(value, "нажимн");
            case BLOCK_CUSTOM -> isCustomBlockConcept(value);
            case TOOL_PICKAXE -> containsNameToken(value, "pickaxe") || containsNameToken(value, "кирк");
            case TOOL_AXE -> containsNameToken(value, "axe") || containsNameToken(value, "топор");
            case TOOL_SHOVEL -> containsNameToken(value, "shovel") || containsNameToken(value, "лопат");
            case TOOL_HOE -> containsNameToken(value, "hoe") || containsNameToken(value, "мотыг");
            case STAFF -> magicIntentForName(value) == Intent.STAFF;
            case WAND -> magicIntentForName(value) == Intent.WAND;
            case ARMOR_HELMET -> containsNameToken(value, "helmet") || containsNameToken(value, "шлем");
            case ARMOR_CHESTPLATE -> containsNameToken(value, "chestplate") || containsNameToken(value, "нагруд");
            case ARMOR_LEGGINGS -> containsNameToken(value, "leggings") || containsNameToken(value, "понож");
            case ARMOR_BOOTS -> containsNameToken(value, "boots") || containsNameToken(value, "сапог");
            case BRUSH -> containsNameToken(value, "brush") || containsNameToken(value, "кист");
            case BOOK -> containsNameToken(value, "book") || containsNameToken(value, "книг");
            case BLOCK -> containsNameToken(value, "block") || containsNameToken(value, "блок");
            case ANVIL_BLOCK -> containsNameToken(value, "anvil") || containsNameToken(value, "наковальн");
            case FOOD -> containsNameToken(value, "food") || containsNameToken(value, "еда") || containsNameToken(value, "пищ");
            case ELYTRA -> containsNameToken(value, "elytra") || containsNameToken(value, "элитр") || containsNameToken(value, "крыл");
            case GENERAL_ITEM, AMBIGUOUS -> true;
        };
    }

    private static boolean requestedNameConflicts(String requestedName, Intent intent) {
        if (requestedName == null || requestedName.isBlank()) return false;
        return !nameMatches(requestedName, intent);
    }

    private static boolean hasExplicitFoodEvidence(Grid grid) {
        return grid.slots().stream().anyMatch(value -> !value.empty()
                && value.hasAnyToken("food", "edible", "food_component", "meat", "fruit", "vegetable"));
    }

    private static Map<Integer, Role> rolesForAll(Grid grid, Role role) {
        return rolesFor(grid, grid.occupiedSlots(), role);
    }

    private static Map<Integer, Role> rolesFor(Grid grid, Set<Integer> occupied, Role role) {
        Map<Integer, Role> result = new LinkedHashMap<>();
        occupied.stream().sorted().forEach(slot -> result.put(slot, role));
        return result;
    }

    private static Set<String> requiredTransfers(Grid grid) {
        LinkedHashSet<String> result = new LinkedHashSet<>();
        if (grid.containsEnergySource()) result.add("energy_storage_state");
        if (grid.containsEnchantedSource()) result.add("enchantments");
        for (SlotFact slot : grid.slots()) {
            if (slot.empty()) continue;
            if (slot.hasAnyToken("damage", "durability") || slot.componentKeys().stream()
                    .anyMatch(key -> key.contains("damage"))) result.add("durability_state");
            for (String component : slot.componentKeys()) {
                if (component.contains("container") || component.contains("bundle_contents")) {
                    result.add("contained_item_state");
                }
                if (component.contains("attribute_modifiers")) result.add("attribute_modifiers");
                if (component.contains("custom_data")) result.add("custom_data");
                if (component.contains("potion_contents")) result.add("potion_contents");
                if (component.contains("fireworks")) result.add("firework_effects");
            }
        }
        return Set.copyOf(result);
    }


    /**
     * Deterministic fixtures for Stage 1's recipe-intent contract.
     */
    public static boolean selfTest() {
        Decision mixedPickaxe = analyze(grid("Mixed Alloy Pickaxe",
                slot(0, "example:iron_ingot", false, Set.of("forge:ingots/iron"), Set.of(), Set.of(), false, false, false, "iron", 3),
                slot(1, "example:copper_ingot", false, Set.of("forge:ingots/copper"), Set.of(), Set.of(), false, false, false, "copper", 2),
                slot(2, "minecraft:diamond", false, Set.of("forge:gems/diamond"), Set.of(), Set.of(), false, false, false, "diamond", 4),
                slot(4, "minecraft:stick", false, Set.of("forge:tool_handles"), Set.of(), Set.of(), false, false, false, "wood", 1),
                slot(7, "minecraft:stick", false, Set.of("forge:tool_handles"), Set.of(), Set.of(), false, false, false, "wood", 1)));
        if (mixedPickaxe.intent() != Intent.TOOL_PICKAXE
                || mixedPickaxe.confidence() != Confidence.HIGH
                || mixedPickaxe.ingredientRoles().get(0) != Role.TOOL_HEAD_MATERIAL
                || mixedPickaxe.ingredientRoles().get(4) != Role.HANDLE) return false;

        Decision leftAxe = analyze(grid("Mixed Alloy Axe",
                slot(0, "example:iron_ingot", false, Set.of(), Set.of(), Set.of(), false, false, false, "iron", 3),
                slot(1, "example:copper_ingot", false, Set.of(), Set.of(), Set.of(), false, false, false, "copper", 2),
                slot(3, "minecraft:diamond", false, Set.of(), Set.of(), Set.of(), false, false, false, "diamond", 4),
                slot(4, "minecraft:stick", false, Set.of("forge:tool_handles"), Set.of(), Set.of(), false, false, false, "wood", 1),
                slot(7, "minecraft:stick", false, Set.of("forge:tool_handles"), Set.of(), Set.of(), false, false, false, "wood", 1)));
        if (leftAxe.intent() != Intent.TOOL_AXE
                || leftAxe.ingredientRoles().get(0) != Role.TOOL_HEAD_MATERIAL
                || leftAxe.ingredientRoles().get(4) != Role.HANDLE) return false;

        Decision rightAxe = analyze(grid("Mixed Alloy Axe",
                slot(1, "example:iron_ingot", false, Set.of(), Set.of(), Set.of(), false, false, false, "iron", 3),
                slot(2, "example:copper_ingot", false, Set.of(), Set.of(), Set.of(), false, false, false, "copper", 2),
                slot(5, "minecraft:diamond", false, Set.of(), Set.of(), Set.of(), false, false, false, "diamond", 4),
                slot(4, "minecraft:stick", false, Set.of("forge:tool_handles"), Set.of(), Set.of(), false, false, false, "wood", 1),
                slot(7, "minecraft:stick", false, Set.of("forge:tool_handles"), Set.of(), Set.of(), false, false, false, "wood", 1)));
        if (rightAxe.intent() != Intent.TOOL_AXE
                || rightAxe.ingredientRoles().get(5) != Role.TOOL_HEAD_MATERIAL) return false;

        Decision wrongAxe = analyze(grid("Mixed Alloy Axe",
                slot(0, "example:iron_ingot", false, Set.of(), Set.of(), Set.of(), false, false, false, "iron", 3),
                slot(1, "example:copper_ingot", false, Set.of(), Set.of(), Set.of(), false, false, false, "copper", 2),
                slot(2, "minecraft:diamond", false, Set.of(), Set.of(), Set.of(), false, false, false, "diamond", 4),
                slot(4, "minecraft:stick", false, Set.of(), Set.of(), Set.of(), false, false, false, "wood", 1),
                slot(7, "minecraft:stick", false, Set.of(), Set.of(), Set.of(), false, false, false, "wood", 1)));
        if (wrongAxe.intent() != Intent.AMBIGUOUS
                || !"tool-pattern-mismatch".equals(wrongAxe.matchedPattern())) return false;

        Decision mismatchedName = analyze(grid("Iron Shovel",
                slot(0, "minecraft:iron_ingot", false, Set.of(), Set.of(), Set.of(), false, false, false, "iron", 3),
                slot(1, "minecraft:iron_ingot", false, Set.of(), Set.of(), Set.of(), false, false, false, "iron", 3),
                slot(2, "minecraft:iron_ingot", false, Set.of(), Set.of(), Set.of(), false, false, false, "iron", 3),
                slot(4, "minecraft:stick", false, Set.of(), Set.of(), Set.of(), false, false, false, "wood", 1),
                slot(7, "minecraft:stick", false, Set.of(), Set.of(), Set.of(), false, false, false, "wood", 1)));
        if (mismatchedName.intent() != Intent.AMBIGUOUS) return false;

        Decision staff = analyze(grid("Arcane Staff",
                slot(0, "example:amethyst_crystal", false, Set.of("forge:gems"), Set.of(), Set.of(),
                        false, false, false, "amethyst", 2),
                slot(4, "minecraft:stick", false, Set.of("forge:tool_handles"), Set.of(), Set.of(),
                        false, false, false, "wood", 1),
                slot(8, "example:staff_rod", false, Set.of("forge:rods/wood"), Set.of(), Set.of(),
                        false, false, false, "wood", 1)));
        if (staff.intent() != Intent.STAFF
                || staff.confidence() != Confidence.HIGH
                || staff.ingredientRoles().get(0) != Role.MAGIC_FOCUS
                || staff.ingredientRoles().get(4) != Role.STAFF_SHAFT
                || staff.ingredientRoles().get(8) != Role.STAFF_SHAFT) return false;

        Decision wand = analyze(grid("Amethyst Wand",
                slot(1, "minecraft:amethyst_shard", false, Set.of("forge:gems"), Set.of(), Set.of(),
                        false, false, false, "amethyst", 2),
                slot(4, "minecraft:stick", false, Set.of("forge:wand_handles"), Set.of(), Set.of(),
                        false, false, false, "wood", 1)));
        if (wand.intent() != Intent.WAND
                || wand.confidence() != Confidence.HIGH
                || wand.ingredientRoles().get(1) != Role.MAGIC_FOCUS
                || wand.ingredientRoles().get(4) != Role.WAND_HANDLE) return false;

        Decision incompleteStaff = analyze(grid("Arcane Staff",
                slot(0, "example:amethyst_crystal", false, Set.of("forge:gems"), Set.of(), Set.of(),
                        false, false, false, "amethyst", 2),
                slot(4, "minecraft:stick", false, Set.of("forge:tool_handles"), Set.of(), Set.of(),
                        false, false, false, "wood", 1)));
        if (incompleteStaff.intent() != Intent.AMBIGUOUS
                || !"magic-pattern-mismatch".equals(incompleteStaff.matchedPattern())) return false;

        Decision helmet = analyze(grid("Iron Helmet",
                slot(0, "minecraft:iron_ingot", false, Set.of(), Set.of(), Set.of(), false, false, false, "iron", 3),
                slot(1, "minecraft:iron_ingot", false, Set.of(), Set.of(), Set.of(), false, false, false, "iron", 3),
                slot(2, "minecraft:iron_ingot", false, Set.of(), Set.of(), Set.of(), false, false, false, "iron", 3),
                slot(3, "minecraft:iron_ingot", false, Set.of(), Set.of(), Set.of(), false, false, false, "iron", 3),
                slot(5, "minecraft:iron_ingot", false, Set.of(), Set.of(), Set.of(), false, false, false, "iron", 3)));
        if (helmet.intent() != Intent.ARMOR_HELMET) return false;

        Decision netheriteAnvil = analyze(grid("Netherite Anvil",
                slot(0, "minecraft:netherite_block", false, Set.of("minecraft:storage_blocks"), Set.of(), Set.of(), true, false, false, "netherite", 5),
                slot(1, "minecraft:netherite_block", false, Set.of("minecraft:storage_blocks"), Set.of(), Set.of(), true, false, false, "netherite", 5),
                slot(2, "minecraft:netherite_block", false, Set.of("minecraft:storage_blocks"), Set.of(), Set.of(), true, false, false, "netherite", 5),
                slot(4, "minecraft:netherite_ingot", false, Set.of("forge:ingots/netherite"), Set.of(), Set.of(), false, false, false, "netherite", 5),
                slot(6, "minecraft:netherite_ingot", false, Set.of("forge:ingots/netherite"), Set.of(), Set.of(), false, false, false, "netherite", 5),
                slot(7, "minecraft:netherite_ingot", false, Set.of("forge:ingots/netherite"), Set.of(), Set.of(), false, false, false, "netherite", 5),
                slot(8, "minecraft:netherite_ingot", false, Set.of("forge:ingots/netherite"), Set.of(), Set.of(), false, false, false, "netherite", 5)));
        if (netheriteAnvil.intent() != Intent.ANVIL_BLOCK
                || netheriteAnvil.ingredientRoles().get(0) != Role.ANVIL_BASE_BLOCK
                || netheriteAnvil.ingredientRoles().get(4) != Role.ANVIL_METAL_INGOT) return false;

        Decision brush = analyze(grid("Turquoise Brush",
                slot(1, "minecraft:feather", false, Set.of(), Set.of(), Set.of(), false, false, false, "feather", 1),
                slot(4, "example:turquoise_ingot", false, Set.of("forge:ingots"), Set.of(), Set.of(), false, false, false, "turquoise", 2),
                slot(7, "minecraft:stick", false, Set.of(), Set.of(), Set.of(), false, false, false, "wood", 1)));
        if (brush.intent() != Intent.BRUSH
                || brush.ingredientRoles().get(1) != Role.BRUSH_BRISTLE) return false;

        Decision turquoiseBook = analyze(grid("Turquoise Book",
                slot(4, "minecraft:book", false, Set.of(), Set.of(), Set.of(), false, false, false, "paper", 1),
                slot(5, "example:turquoise_ingot", false, Set.of(), Set.of(), Set.of(), false, false, false, "turquoise", 2)));
        if (turquoiseBook.intent() != Intent.BOOK) return false;

        Decision powered = analyze(grid("Powered Tool",
                slot(0, "example:charged_cell", false, Set.of(), Set.of(), Set.of("example:energy"), false, true, false, "metal", 2),
                slot(4, "example:enchanted_pickaxe", false, Set.of(), Set.of("net.minecraft.world.item.PickaxeItem"),
                        Set.of("minecraft:enchantments"), false, false, true, "iron", 3)));
        if (!powered.requiredStateTransfers().contains("energy_storage_state")
                || !powered.requiredStateTransfers().contains("enchantments")) return false;

        Decision componentState = analyze(grid("Plain Material Token",
                slot(0, "minecraft:stick", false, Set.of(), Set.of(),
                        Set.of("minecraft:attribute_modifiers", "minecraft:custom_data"),
                        false, false, false, "wood", 1)));
        if (!componentState.requiredStateTransfers().contains("attribute_modifiers")
                || !componentState.requiredStateTransfers().contains("custom_data")) return false;

        Decision stairs = analyze(grid("Netherite Stairs",
                slot(0, "minecraft:netherite_block", false, Set.of(), Set.of(), Set.of(), true, false, false, "netherite", 5),
                slot(3, "minecraft:netherite_block", false, Set.of(), Set.of(), Set.of(), true, false, false, "netherite", 5),
                slot(4, "minecraft:netherite_block", false, Set.of(), Set.of(), Set.of(), true, false, false, "netherite", 5),
                slot(6, "minecraft:netherite_block", false, Set.of(), Set.of(), Set.of(), true, false, false, "netherite", 5),
                slot(7, "minecraft:netherite_block", false, Set.of(), Set.of(), Set.of(), true, false, false, "netherite", 5),
                slot(8, "minecraft:netherite_block", false, Set.of(), Set.of(), Set.of(), true, false, false, "netherite", 5)));
        if (stairs.intent() != Intent.BLOCK_STAIRS
                || stairs.ingredientRoles().get(0) != Role.BLOCK_MATERIAL) return false;

        Decision slab = analyze(grid("Turquoise Slab",
                slot(0, "example:turquoise_block", false, Set.of(), Set.of(), Set.of(), true, false, false, "turquoise", 2),
                slot(1, "example:turquoise_block", false, Set.of(), Set.of(), Set.of(), true, false, false, "turquoise", 2),
                slot(2, "example:turquoise_block", false, Set.of(), Set.of(), Set.of(), true, false, false, "turquoise", 2)));
        if (slab.intent() != Intent.BLOCK_SLAB) return false;

        Decision invalidStairs = analyze(grid("Netherite Stairs",
                slot(0, "minecraft:netherite_block", false, Set.of(), Set.of(), Set.of(), true, false, false, "netherite", 5),
                slot(1, "minecraft:netherite_block", false, Set.of(), Set.of(), Set.of(), true, false, false, "netherite", 5),
                slot(2, "minecraft:netherite_block", false, Set.of(), Set.of(), Set.of(), true, false, false, "netherite", 5),
                slot(3, "minecraft:netherite_block", false, Set.of(), Set.of(), Set.of(), true, false, false, "netherite", 5),
                slot(4, "minecraft:netherite_block", false, Set.of(), Set.of(), Set.of(), true, false, false, "netherite", 5),
                slot(5, "minecraft:netherite_block", false, Set.of(), Set.of(), Set.of(), true, false, false, "netherite", 5)));
        if (invalidStairs.intent() != Intent.AMBIGUOUS) return false;

        Decision fence = analyze(grid("Turquoise Fence",
                slot(0, "example:turquoise_block", false, Set.of(), Set.of(), Set.of(), true, false, false, "turquoise", 2),
                slot(1, "minecraft:stick", false, Set.of(), Set.of(), Set.of(), false, false, false, "wood", 1),
                slot(2, "example:turquoise_block", false, Set.of(), Set.of(), Set.of(), true, false, false, "turquoise", 2),
                slot(3, "example:turquoise_block", false, Set.of(), Set.of(), Set.of(), true, false, false, "turquoise", 2),
                slot(4, "minecraft:stick", false, Set.of(), Set.of(), Set.of(), false, false, false, "wood", 1),
                slot(5, "example:turquoise_block", false, Set.of(), Set.of(), Set.of(), true, false, false, "turquoise", 2)));
        if (fence.intent() != Intent.BLOCK_FENCE
                || fence.ingredientRoles().get(1) != Role.BLOCK_CONNECTOR) return false;

        Decision door = analyze(grid("Turquoise Door",
                slot(0, "example:turquoise_block", false, Set.of(), Set.of(), Set.of(), true, false, false, "turquoise", 2),
                slot(1, "example:turquoise_block", false, Set.of(), Set.of(), Set.of(), true, false, false, "turquoise", 2),
                slot(3, "example:turquoise_block", false, Set.of(), Set.of(), Set.of(), true, false, false, "turquoise", 2),
                slot(4, "example:turquoise_block", false, Set.of(), Set.of(), Set.of(), true, false, false, "turquoise", 2),
                slot(6, "example:turquoise_block", false, Set.of(), Set.of(), Set.of(), true, false, false, "turquoise", 2),
                slot(7, "example:turquoise_block", false, Set.of(), Set.of(), Set.of(), true, false, false, "turquoise", 2)));
        if (door.intent() != Intent.BLOCK_DOOR) return false;

        return true;
    }

    private static Grid grid(String name, SlotFact... occupied) {
        SlotFact[] all = new SlotFact[9];
        for (int i = 0; i < all.length; i++) all[i] = new SlotFact(i, "", 0,
                Set.of(), Set.of(), Set.of(), false, false, false, "", 0);
        for (SlotFact fact : occupied) all[fact.slot()] = fact;
        return new Grid(List.of(all), name);
    }

    private static SlotFact slot(int index, String id, boolean blockItem, Set<String> tags,
                                 Set<String> classes, Set<String> components, boolean placeable,
                                 boolean energy, boolean enchanted, String material, int tier) {
        return new SlotFact(index, id, 1, tags, classes, components, placeable,
                energy, enchanted, material, tier);
    }

    private static boolean containsNameToken(String value, String expected) {
        if (value == null || value.isBlank()) return false;
        for (String token : value.split("[^\\p{L}\\p{N}]+")) {
            if (token.equals(expected) || token.startsWith(expected)) return true;
        }
        return false;
    }

    private static Set<String> normalized(Set<String> values) {
        if (values == null || values.isEmpty()) return Set.of();
        LinkedHashSet<String> result = new LinkedHashSet<>();
        for (String value : values) {
            String normalized = normalize(value);
            if (!normalized.isBlank()) result.add(normalized);
        }
        return Set.copyOf(result);
    }

    private static String normalize(String value) {
        if (value == null) return "";
        return Normalizer.normalize(value, Normalizer.Form.NFKC)
                .toLowerCase(Locale.ROOT)
                .replace('ё', 'е')
                .trim();
    }
}
